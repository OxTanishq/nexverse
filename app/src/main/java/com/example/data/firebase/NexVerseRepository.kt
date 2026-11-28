package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AiCharacter
import com.example.data.model.AiGenerationRecord
import com.example.data.model.AppNotification
import com.example.data.model.BlockedUser
import com.example.data.model.BookmarkCollection
import com.example.data.model.BookmarkItem
import com.example.data.model.ChatMessage
import com.example.data.model.Community
import com.example.data.model.CommunityMember
import com.example.data.model.ContentReport
import com.example.data.model.Conversation
import com.example.data.model.FollowRecord
import com.example.data.model.HiddenPost
import com.example.data.model.ModerationLog
import com.example.data.model.PlatformSettings
import com.example.data.model.Post
import com.example.data.model.PostComment
import com.example.data.model.PrivateUserSettings
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class NexVerseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String, expectedUid: String): Flow<T> =
        this.catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val toLog = fsErr ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- PROFILES & PRIVATE SETTINGS ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "profiles/$userId"
        emitAll(
            db.collection("profiles").document(userId)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.GET, path, uid)
        )
    }

    fun observePublicProfiles(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "profiles"
        emitAll(
            db.collection("profiles")
                .whereEqualTo("privateProfile", false)
                .limit(50)
                .snapshots()
                .map { snap -> snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observePrivateSettings(userId: String): Flow<PrivateUserSettings?> = flow {
        val uid = requireUserId()
        val path = "users/$userId/private/settings"
        emitAll(
            db.collection("users").document(userId).collection("private").document("settings")
                .snapshots()
                .map { it.toObject(PrivateUserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.GET, path, uid)
        )
    }

    suspend fun isUsernameAvailable(username: String, currentUid: String): Result<Boolean> {
        return try {
            requireUserId()
            val clean = username.trim().lowercase()
            require(clean.length in 3..30) { "Username must be between 3 and 30 characters." }
            val query = db.collection("profiles")
                .whereEqualTo("privateProfile", false)
                .whereEqualTo("username", clean)
                .limit(1)
                .get()
                .await()
            val existingOwner = query.documents.firstOrNull()?.id
            Result.success(existingOwner == null || existingOwner == currentUid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "profiles")
            Result.failure(e)
        }
    }

    suspend fun saveInitialProfileAndSettings(
        username: String,
        fullName: String,
        bio: String,
        interests: List<String>,
        privateProfile: Boolean,
        minorAccount: Boolean,
        birthYear: Int,
        avatarBase64: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val email = auth.currentUser?.email.orEmpty()
        return try {
            requireUserId()
            val cleanUsername = username.trim().lowercase()
            require(cleanUsername.length in 3..30 && cleanUsername.matches(Regex("^[a-zA-Z0-9_.]+$"))) {
                "Username must be 3-30 characters (letters, numbers, _, .)."
            }
            require(fullName.trim().length in 1..80) { "Display name is required (max 80 chars)." }

            val isBootstrapAdmin = email.equals("rajuoptif@gmail.com", ignoreCase = true) &&
                (auth.currentUser?.isEmailVerified == true)

            val profileRef = db.collection("profiles").document(uid)
            val existingSnap = profileRef.get().await()
            val profileMap = mutableMapOf<String, Any?>(
                "userId" to uid,
                "username" to cleanUsername,
                "fullName" to fullName.trim().take(80),
                "bio" to bio.trim().take(300),
                "avatarBase64" to avatarBase64?.takeIf { it.length <= 200_000 },
                "coverPreset" to "ORBITAL_VIOLET",
                "interests" to interests.take(10),
                "privateProfile" to if (minorAccount) true else privateProfile,
                "minorAccount" to minorAccount,
                "onboardingCompleted" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (!existingSnap.exists()) {
                profileMap["accountType"] = if (isBootstrapAdmin) "ADMIN" else "HUMAN"
                profileMap["role"] = if (isBootstrapAdmin) "ADMIN" else "USER"
                profileMap["accountStatus"] = "ACTIVE"
                profileMap["verified"] = isBootstrapAdmin
                profileMap["followersCount"] = 0L
                profileMap["followingCount"] = 0L
                profileMap["postsCount"] = 0L
                profileMap["profileViews"] = 0L
                profileMap["createdAt"] = FieldValue.serverTimestamp()
                profileRef.set(profileMap.filterValues { it != null }).await()
            } else {
                profileMap.remove("userId")
                profileMap.remove("coverPreset")
                profileRef.update(profileMap.filterValues { it != null }).await()
            }

            val settingsRef = db.collection("users").document(uid).collection("private").document("settings")
            val existingSettings = settingsRef.get().await()
            val settingsMap = mutableMapOf<String, Any?>(
                "userId" to uid,
                "email" to email.take(200),
                "birthYear" to birthYear.toLong(),
                "allowUnsolicitedDms" to false, // Disabled by default per privacy guidelines
                "notifyLikes" to true,
                "notifyComments" to true,
                "notifyFollows" to true,
                "notifyMessages" to true,
                "notifyAi" to true,
                "themeAccent" to "VIOLET",
                "reducedMotion" to false,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existingSettings.exists()) {
                settingsMap["createdAt"] = FieldValue.serverTimestamp()
                settingsRef.set(settingsMap.filterValues { it != null }).await()
            } else {
                settingsMap.remove("userId")
                settingsRef.update(settingsMap.filterValues { it != null }).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "profiles/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        fullName: String,
        username: String,
        bio: String,
        website: String,
        interests: List<String>,
        privateProfile: Boolean,
        avatarBase64: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            requireUserId()
            val payload = mutableMapOf<String, Any?>(
                "fullName" to fullName.trim().take(80),
                "username" to username.trim().lowercase().take(30),
                "bio" to bio.trim().take(300),
                "website" to website.trim().take(200),
                "interests" to interests.take(10),
                "privateProfile" to privateProfile,
                "avatarBase64" to avatarBase64?.takeIf { it.length <= 200_000 },
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("profiles").document(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "profiles/$uid")
            Result.failure(e)
        }
    }

    suspend fun updatePrivateSettings(
        allowUnsolicitedDms: Boolean,
        notifyLikes: Boolean,
        notifyComments: Boolean,
        notifyFollows: Boolean,
        notifyMessages: Boolean,
        notifyAi: Boolean,
        themeAccent: String,
        reducedMotion: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            requireUserId()
            val payload = mapOf(
                "allowUnsolicitedDms" to allowUnsolicitedDms,
                "notifyLikes" to notifyLikes,
                "notifyComments" to notifyComments,
                "notifyFollows" to notifyFollows,
                "notifyMessages" to notifyMessages,
                "notifyAi" to notifyAi,
                "themeAccent" to themeAccent,
                "reducedMotion" to reducedMotion,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("private").document("settings")
                .update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/private/settings")
            Result.failure(e)
        }
    }

    // --- POSTS & FEED ---

    fun observePublicPosts(): Flow<List<Post>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("posts")
                .whereEqualTo("visibility", "PUBLIC")
                .limit(60)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "posts", uid)
        )
    }

    fun observeUserPosts(targetUserId: String): Flow<List<Post>> = flow {
        val uid = requireUserId()
        val query = if (targetUserId == uid) {
            db.collection("posts").whereEqualTo("userId", uid).limit(50)
        } else {
            db.collection("posts").whereEqualTo("userId", targetUserId).whereEqualTo("visibility", "PUBLIC").limit(50)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "posts", uid)
        )
    }

    suspend fun createPost(
        authorProfile: UserProfile,
        postType: String,
        caption: String,
        altText: String,
        hashtags: List<String>,
        mediaBase64: String? = null,
        aiPrompt: String? = null,
        aiModel: String? = null,
        aiGenerated: Boolean = false,
        visibility: String = "PUBLIC",
        authorType: String = "HUMAN",
        aiCharacterId: String? = null,
        authorNameOverride: String? = null,
        authorUsernameOverride: String? = null,
        communityId: String? = null
    ): Result<String> {
        return try {
            val uid = requireUserId()
            require(caption.trim().length in 1..2000) { "Caption must be 1 to 2000 characters." }
            val postId = UUID.randomUUID().toString()
            val cleanTags = hashtags.map { it.removePrefix("#").trim() }.filter { it.isNotBlank() }.take(10)
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "authorUsername" to (authorUsernameOverride ?: authorProfile.username.ifBlank { "creator" }).take(40),
                "authorName" to (authorNameOverride ?: authorProfile.fullName.ifBlank { "Creator" }).take(80),
                "authorAvatar" to authorProfile.avatarBase64.takeIf { it.isNotBlank() && it.length <= 500 },
                "authorType" to authorType,
                "aiCharacterId" to aiCharacterId?.takeIf { it.isNotBlank() },
                "communityId" to communityId?.takeIf { it.isNotBlank() },
                "postType" to postType,
                "caption" to caption.trim().take(2000),
                "altText" to altText.trim().takeIf { it.isNotBlank() }?.take(500),
                "hashtags" to cleanTags,
                "mediaBase64" to mediaBase64?.takeIf { it.length <= 240_000 },
                "aiPrompt" to aiPrompt?.takeIf { it.isNotBlank() }?.take(1000),
                "aiModel" to aiModel?.takeIf { it.isNotBlank() }?.take(80),
                "aiGenerated" to aiGenerated,
                "visibility" to visibility,
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "sharesCount" to 0L,
                "viewsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            db.collection("posts").document(postId).set(payload).await()
            if (communityId != null && communityId.isNotBlank()) {
                db.collection("communities").document(communityId).update(
                    mapOf(
                        "postsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(postId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "posts")
            Result.failure(e)
        }
    }

    suspend fun updatePost(postId: String, caption: String, altText: String, visibility: String): Result<Unit> {
        return try {
            requireUserId()
            require(caption.trim().length in 1..2000) { "Caption must be 1 to 2000 characters." }
            db.collection("posts").document(postId).update(
                mapOf(
                    "caption" to caption.trim().take(2000),
                    "altText" to altText.trim().take(500),
                    "visibility" to visibility,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "posts/$postId")
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "posts/$postId")
            Result.failure(e)
        }
    }

    suspend fun toggleLike(post: Post, actorName: String): Result<Boolean> {
        return try {
            val uid = requireUserId()
            val likeRef = db.collection("posts").document(post.id).collection("likes").document(uid)
            val existing = likeRef.get().await()
            val likedNow = if (existing.exists()) {
                likeRef.delete().await()
                if (post.likesCount > 0) {
                    db.collection("posts").document(post.id).update(
                        mapOf(
                            "likesCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                false
            } else {
                likeRef.set(
                    mapOf(
                        "userId" to uid,
                        "postId" to post.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("posts").document(post.id).update(
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (post.userId != uid) {
                    sendNotificationInternal(
                        recipientId = post.userId,
                        actorId = uid,
                        actorName = actorName,
                        type = "LIKE",
                        message = "$actorName liked your post",
                        targetId = post.id
                    )
                }
                true
            }
            Result.success(likedNow)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "posts/${post.id}/likes")
            Result.failure(e)
        }
    }

    suspend fun incrementShare(postId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("posts").document(postId).update(
                mapOf(
                    "sharesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "posts/$postId")
            Result.failure(e)
        }
    }

    fun observeComments(postId: String): Flow<List<PostComment>> = flow {
        val uid = requireUserId()
        val path = "posts/$postId/comments"
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun addComment(post: Post, actorProfile: UserProfile, content: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(content.trim().length in 1..1000) { "Comment must be 1 to 1000 characters." }
            val commentId = UUID.randomUUID().toString()
            db.collection("posts").document(post.id).collection("comments").document(commentId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "postId" to post.id,
                        "authorUsername" to actorProfile.username.ifBlank { "creator" },
                        "authorName" to actorProfile.fullName.ifBlank { "Creator" },
                        "authorType" to "HUMAN",
                        "content" to content.trim().take(1000),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            db.collection("posts").document(post.id).update(
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (post.userId != uid) {
                sendNotificationInternal(
                    recipientId = post.userId,
                    actorId = uid,
                    actorName = actorProfile.fullName.ifBlank { actorProfile.username },
                    type = "COMMENT",
                    message = "${actorProfile.fullName.ifBlank { actorProfile.username }} commented on your post",
                    targetId = post.id
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "posts/${post.id}/comments")
            Result.failure(e)
        }
    }

    // --- FOLLOWS, BLOCKS, HIDDEN POSTS ---

    fun observeFollowing(userId: String): Flow<List<FollowRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("follows")
                .whereEqualTo("followerId", userId)
                .snapshots()
                .map { snap -> snap.toObjects(FollowRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, "follows", uid)
        )
    }

    suspend fun toggleFollow(
        targetId: String,
        targetType: String,
        actorName: String
    ): Result<Boolean> {
        return try {
            val uid = requireUserId()
            val followId = "${uid}_${targetId}"
            val followRef = db.collection("follows").document(followId)
            val snap = followRef.get().await()
            val nowFollowing = if (snap.exists()) {
                followRef.delete().await()
                if (targetType == "USER") {
                    db.collection("profiles").document(targetId).update(
                        mapOf("followersCount" to FieldValue.increment(-1L), "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                } else {
                    db.collection("ai_characters").document(targetId).update(
                        mapOf("followersCount" to FieldValue.increment(-1L), "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                }
                false
            } else {
                followRef.set(
                    mapOf(
                        "followerId" to uid,
                        "targetId" to targetId,
                        "targetType" to targetType,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (targetType == "USER") {
                    db.collection("profiles").document(targetId).update(
                        mapOf("followersCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                    if (targetId != uid) {
                        sendNotificationInternal(
                            recipientId = targetId,
                            actorId = uid,
                            actorName = actorName,
                            type = "FOLLOW",
                            message = "$actorName started following you",
                            targetId = uid
                        )
                    }
                } else {
                    db.collection("ai_characters").document(targetId).update(
                        mapOf("followersCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                }
                true
            }
            Result.success(nowFollowing)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "follows")
            Result.failure(e)
        }
    }

    fun observeHiddenPosts(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(userId).collection("hidden_posts")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .logFirestoreErrors(OperationType.LIST, "users/$userId/hidden_posts", uid)
        )
    }

    suspend fun hidePost(postId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("hidden_posts").document(postId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "postId" to postId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "hidden_posts/$postId")
            Result.failure(e)
        }
    }

    fun observeBlockedUsers(userId: String): Flow<List<BlockedUser>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(userId).collection("blocks")
                .snapshots()
                .map { snap -> snap.toObjects(BlockedUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, "users/$userId/blocks", uid)
        )
    }

    suspend fun blockUser(targetUid: String, targetUsername: String, reason: String = "User blocked"): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("blocks").document(targetUid)
                .set(
                    mapOf(
                        "userId" to uid,
                        "blockedUserId" to targetUid,
                        "blockedUsername" to targetUsername.ifBlank { "user" }.take(40),
                        "reason" to reason.take(200),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "blocks/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun unblockUser(targetUid: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("blocks").document(targetUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "blocks/$targetUid")
            Result.failure(e)
        }
    }

    // --- BOOKMARKS & COLLECTIONS ---

    fun observeBookmarkCollections(userId: String): Flow<List<BookmarkCollection>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(userId).collection("bookmark_collections")
                .snapshots()
                .map { snap -> snap.toObjects(BookmarkCollection::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, "users/$userId/bookmark_collections", uid)
        )
    }

    fun observeBookmarks(userId: String): Flow<List<BookmarkItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(userId).collection("bookmarks")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BookmarkItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "users/$userId/bookmarks", uid)
        )
    }

    suspend fun createBookmarkCollection(name: String, description: String = ""): Result<String> {
        return try {
            val uid = requireUserId()
            require(name.trim().length in 1..60) { "Collection name must be 1 to 60 characters." }
            val colId = UUID.randomUUID().toString()
            db.collection("users").document(uid).collection("bookmark_collections").document(colId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "name" to name.trim().take(60),
                        "description" to description.trim().take(200),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(colId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "bookmark_collections")
            Result.failure(e)
        }
    }

    suspend fun renameBookmarkCollection(collectionId: String, newName: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(newName.trim().length in 1..60) { "Collection name must be 1 to 60 characters." }
            db.collection("users").document(uid).collection("bookmark_collections").document(collectionId)
                .update(mapOf("name" to newName.trim().take(60), "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "bookmark_collections/$collectionId")
            Result.failure(e)
        }
    }

    suspend fun deleteBookmarkCollection(collectionId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("bookmark_collections").document(collectionId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "bookmark_collections/$collectionId")
            Result.failure(e)
        }
    }

    suspend fun saveBookmark(post: Post, collectionId: String = "default"): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("bookmarks").document(post.id)
                .set(
                    mapOf(
                        "userId" to uid,
                        "postId" to post.id,
                        "collectionId" to collectionId,
                        "captionSnapshot" to post.caption.take(300),
                        "authorSnapshot" to post.authorName.ifBlank { post.authorUsername }.take(80),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "bookmarks/${post.id}")
            Result.failure(e)
        }
    }

    suspend fun removeBookmark(postId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("bookmarks").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "bookmarks/$postId")
            Result.failure(e)
        }
    }

    // --- AI CHARACTERS & AI GENERATIONS ---

    fun observePublicAiCharacters(): Flow<List<AiCharacter>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("ai_characters")
                .whereEqualTo("publicCharacter", true)
                .limit(50)
                .snapshots()
                .map { snap -> snap.toObjects(AiCharacter::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, "ai_characters", uid)
        )
    }

    fun observeOwnedAiCharacters(userId: String): Flow<List<AiCharacter>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("ai_characters")
                .whereEqualTo("ownerId", userId)
                .snapshots()
                .map { snap -> snap.toObjects(AiCharacter::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, "ai_characters", uid)
        )
    }

    suspend fun createAiCharacter(
        name: String,
        username: String,
        bio: String,
        personality: String,
        category: String,
        language: String,
        interests: List<String>,
        avatarBase64: String?,
        autoPublishApproved: Boolean
    ): Result<String> {
        return try {
            val uid = requireUserId()
            require(name.trim().length in 1..60) { "Character name must be 1 to 60 characters." }
            val cleanHandle = username.trim().lowercase().replace(Regex("[^a-z0-9_.]"), "")
            require(cleanHandle.length in 3..30) { "Character handle must be 3 to 30 valid characters." }
            val charId = UUID.randomUUID().toString()
            val payload = mutableMapOf<String, Any?>(
                "ownerId" to uid,
                "name" to name.trim().take(60),
                "username" to cleanHandle,
                "bio" to bio.trim().ifBlank { "Fictional AI creator on NEXVERSE AI." }.take(300),
                "personality" to personality.trim().ifBlank { "Curious, imaginative, and transparent." }.take(500),
                "category" to category,
                "language" to language.ifBlank { "English" }.take(40),
                "interests" to interests.take(10),
                "avatarBase64" to avatarBase64?.takeIf { it.length <= 200_000 },
                "autoPublishApproved" to autoPublishApproved,
                "publicCharacter" to true,
                "postsCount" to 0L,
                "followersCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("ai_characters").document(charId).set(payload).await()
            Result.success(charId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "ai_characters")
            Result.failure(e)
        }
    }

    fun observeAiGenerations(userId: String): Flow<List<AiGenerationRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(userId).collection("ai_generations")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AiGenerationRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "users/$userId/ai_generations", uid)
        )
    }

    suspend fun saveAiGenerationRecord(
        toolType: String,
        prompt: String,
        style: String?,
        aspectRatio: String?,
        outputText: String?,
        outputImageBase64: String?,
        modelUsed: String,
        status: String = "COMPLETED",
        tokensEstimate: Long = 250L
    ): Result<String> {
        return try {
            val uid = requireUserId()
            val genId = UUID.randomUUID().toString()
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "toolType" to toolType,
                "prompt" to prompt.trim().take(2000),
                "style" to style?.take(60),
                "aspectRatio" to aspectRatio?.take(20),
                "outputText" to outputText?.take(10000),
                "outputImageBase64" to outputImageBase64?.takeIf { it.length <= 240_000 },
                "modelUsed" to modelUsed.take(80),
                "status" to status,
                "tokensEstimate" to tokensEstimate.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("users").document(uid).collection("ai_generations").document(genId)
                .set(payload).await()
            Result.success(genId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "ai_generations")
            Result.failure(e)
        }
    }

    // --- COMMUNITIES ---

    fun observeCommunities(): Flow<List<Community>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("communities")
                .whereEqualTo("active", true)
                .limit(50)
                .snapshots()
                .map { snap -> snap.toObjects(Community::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, "communities", uid)
        )
    }

    fun observeCommunityMembers(communityId: String): Flow<List<CommunityMember>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("communities").document(communityId).collection("members")
                .snapshots()
                .map { snap -> snap.toObjects(CommunityMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, "communities/$communityId/members", uid)
        )
    }

    suspend fun createCommunity(
        name: String,
        description: String,
        category: String,
        rulesText: String,
        requiresApproval: Boolean,
        ownerUsername: String
    ): Result<String> {
        return try {
            val uid = requireUserId()
            require(name.trim().length in 2..80) { "Community name must be 2 to 80 characters." }
            val commId = UUID.randomUUID().toString()
            db.collection("communities").document(commId)
                .set(
                    mapOf(
                        "ownerId" to uid,
                        "name" to name.trim().take(80),
                        "description" to description.trim().ifBlank { "A NexVerse AI creator community." }.take(500),
                        "category" to category.take(50),
                        "rulesText" to rulesText.trim().ifBlank { "1. Respect all creators. 2. Label AI media clearly." }.take(1000),
                        "requiresApproval" to requiresApproval,
                        "active" to true,
                        "membersCount" to 1L,
                        "postsCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            db.collection("communities").document(commId).collection("members").document(uid)
                .set(
                    mapOf(
                        "userId" to uid,
                        "communityId" to commId,
                        "username" to ownerUsername.ifBlank { "owner" }.take(40),
                        "role" to "OWNER",
                        "status" to "APPROVED",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(commId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "communities")
            Result.failure(e)
        }
    }

    suspend fun joinOrLeaveCommunity(community: Community, username: String, isCurrentlyMember: Boolean): Result<Unit> {
        return try {
            val uid = requireUserId()
            val memberRef = db.collection("communities").document(community.id).collection("members").document(uid)
            if (isCurrentlyMember) {
                memberRef.delete().await()
                if (community.membersCount > 0) {
                    db.collection("communities").document(community.id).update(
                        mapOf("membersCount" to FieldValue.increment(-1L), "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                }
            } else {
                val status = if (community.requiresApproval) "PENDING" else "APPROVED"
                memberRef.set(
                    mapOf(
                        "userId" to uid,
                        "communityId" to community.id,
                        "username" to username.ifBlank { "member" }.take(40),
                        "role" to "MEMBER",
                        "status" to status,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("communities").document(community.id).update(
                    mapOf("membersCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "communities/${community.id}/members")
            Result.failure(e)
        }
    }

    suspend fun updateMemberStatus(communityId: String, targetUserId: String, role: String, status: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("communities").document(communityId).collection("members").document(targetUserId)
                .update(mapOf("role" to role, "status" to status)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "communities/$communityId/members/$targetUserId")
            Result.failure(e)
        }
    }

    // --- SAFE MESSAGING ---

    fun observeConversations(userId: String): Flow<List<Conversation>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("conversations")
                .whereArrayContains("participantUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "conversations", uid)
        )
    }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("conversations").document(conversationId).collection("messages")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "conversations/$conversationId/messages", uid)
        )
    }

    suspend fun startOrGetConversation(
        myName: String,
        targetUid: String,
        targetName: String
    ): Result<String> {
        return try {
            val uid = requireUserId()
            require(targetUid != uid) { "Cannot message yourself." }
            val sorted = listOf(uid, targetUid).sorted()
            val convId = "${sorted[0]}_${sorted[1]}"
            val docRef = db.collection("conversations").document(convId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val names = if (sorted[0] == uid) listOf(myName.take(40), targetName.take(40)) else listOf(targetName.take(40), myName.take(40))
                docRef.set(
                    mapOf(
                        "participantUids" to sorted,
                        "participantNames" to names,
                        "lastMessage" to "",
                        "lastSenderId" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "conversations")
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        conversation: Conversation,
        text: String,
        imageBase64: String? = null,
        senderName: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(text.isNotBlank() || !imageBase64.isNullOrBlank()) { "Message cannot be empty." }
            val msgId = UUID.randomUUID().toString()
            val payload = mutableMapOf<String, Any?>(
                "conversationId" to conversation.id,
                "senderId" to uid,
                "participantUids" to conversation.participantUids,
                "text" to text.trim().take(2000),
                "imageBase64" to imageBase64?.takeIf { it.length <= 240_000 },
                "readBy" to listOf(uid),
                "deleted" to false,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("conversations").document(conversation.id).collection("messages").document(msgId)
                .set(payload).await()
            val preview = if (text.isNotBlank()) text.trim().take(120) else "[Image]"
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "lastMessage" to preview,
                    "lastSenderId" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val recipientId = conversation.participantUids.firstOrNull { it != uid }
            if (recipientId != null) {
                sendNotificationInternal(
                    recipientId = recipientId,
                    actorId = uid,
                    actorName = senderName,
                    type = "MESSAGE",
                    message = "New message from $senderName",
                    targetId = conversation.id
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "conversations/${conversation.id}/messages")
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(conversationId: String, messageId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("conversations").document(conversationId).collection("messages").document(messageId)
                .update(mapOf("deleted" to true, "text" to "Message deleted")).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/$messageId")
            Result.failure(e)
        }
    }

    // --- NOTIFICATIONS ---

    fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "users/$userId/notifications", uid)
        )
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("notifications").document(notificationId)
                .update("read", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications/$notificationId")
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(ids: List<String>): Result<Unit> {
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            ids.forEach { id ->
                val ref = db.collection("users").document(uid).collection("notifications").document(id)
                batch.update(ref, "read", true)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications")
            Result.failure(e)
        }
    }

    suspend fun sendNotificationInternal(
        recipientId: String,
        actorId: String,
        actorName: String,
        type: String,
        message: String,
        targetId: String = ""
    ) {
        try {
            val notifId = UUID.randomUUID().toString()
            db.collection("users").document(recipientId).collection("notifications").document(notifId)
                .set(
                    mapOf(
                        "userId" to recipientId,
                        "actorId" to actorId,
                        "actorName" to actorName.ifBlank { "Creator" }.take(80),
                        "type" to type,
                        "message" to message.take(300),
                        "targetId" to targetId.take(128),
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$recipientId/notifications")
        }
    }

    // --- REPORTS & ADMIN MODERATION ---

    suspend fun submitReport(
        targetType: String,
        targetId: String,
        reason: String,
        details: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(reason.isNotBlank()) { "Please choose a reason." }
            val reportId = UUID.randomUUID().toString()
            db.collection("reports").document(reportId)
                .set(
                    mapOf(
                        "reporterId" to uid,
                        "targetType" to targetType,
                        "targetId" to targetId,
                        "reason" to reason.take(120),
                        "details" to details.take(1000),
                        "status" to "OPEN",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "reports")
            Result.failure(e)
        }
    }

    fun observeAllReportsForAdmin(): Flow<List<ContentReport>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("reports")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ContentReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "reports", uid)
        )
    }

    fun observeModerationLogs(): Flow<List<ModerationLog>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("moderation_logs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ModerationLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "moderation_logs", uid)
        )
    }

    suspend fun resolveReportAsAdmin(reportId: String, newStatus: String, resolutionNote: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("reports").document(reportId).update(
                mapOf(
                    "status" to newStatus,
                    "resolutionNote" to resolutionNote.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val logId = UUID.randomUUID().toString()
            db.collection("moderation_logs").document(logId).set(
                mapOf(
                    "adminId" to uid,
                    "action" to "REPORT_$newStatus",
                    "targetType" to "REPORT",
                    "targetId" to reportId,
                    "notes" to resolutionNote.ifBlank { "Updated report status to $newStatus" }.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "reports/$reportId")
            Result.failure(e)
        }
    }

    suspend fun updateAccountStatusAsAdmin(targetUid: String, newStatus: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("profiles").document(targetUid).update(
                mapOf("accountStatus" to newStatus, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            val logId = UUID.randomUUID().toString()
            db.collection("moderation_logs").document(logId).set(
                mapOf(
                    "adminId" to uid,
                    "action" to "ACCOUNT_$newStatus",
                    "targetType" to "USER",
                    "targetId" to targetUid,
                    "notes" to "Account status changed to $newStatus",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "profiles/$targetUid")
            Result.failure(e)
        }
    }

    fun observePlatformSettings(): Flow<PlatformSettings> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("platform_settings").document("global")
                .snapshots()
                .map { it.toObject(PlatformSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: PlatformSettings() }
                .logFirestoreErrors(OperationType.GET, "platform_settings/global", uid)
        )
    }

    suspend fun savePlatformSettingsAsAdmin(
        allowNewRegistrations: Boolean,
        aiStudioEnabled: Boolean,
        maxUploadSizeKb: Long,
        guidelinesSummary: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("platform_settings").document("global").set(
                mapOf(
                    "allowNewRegistrations" to allowNewRegistrations,
                    "aiStudioEnabled" to aiStudioEnabled,
                    "maxUploadSizeKb" to maxUploadSizeKb.coerceIn(50L, 20480L),
                    "communityGuidelinesSummary" to guidelinesSummary.ifBlank { "Respect all creators." }.take(2000),
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "platform_settings/global")
            Result.failure(e)
        }
    }

    suspend fun deleteAccountData(): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("private").document("settings").delete().await()
            db.collection("profiles").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "profiles")
            Result.failure(e)
        }
    }
}
