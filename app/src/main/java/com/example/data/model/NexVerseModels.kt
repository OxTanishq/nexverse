package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val fullName: String = "",
    val bio: String = "",
    val avatarUrl: String = "",
    val avatarBase64: String = "",
    val coverPreset: String = "ORBITAL_VIOLET",
    val website: String = "",
    val interests: List<String> = emptyList(),
    val accountType: String = "HUMAN",
    val role: String = "USER",
    val accountStatus: String = "ACTIVE",
    val privateProfile: Boolean = false,
    val minorAccount: Boolean = false,
    val verified: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val postsCount: Long = 0L,
    val profileViews: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PrivateUserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val birthYear: Long = 2000L,
    val allowUnsolicitedDms: Boolean = false,
    val notifyLikes: Boolean = true,
    val notifyComments: Boolean = true,
    val notifyFollows: Boolean = true,
    val notifyMessages: Boolean = true,
    val notifyAi: Boolean = true,
    val themeAccent: String = "VIOLET",
    val reducedMotion: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Post(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorUsername: String = "",
    val authorName: String = "",
    val authorAvatar: String = "",
    val authorType: String = "HUMAN", // HUMAN | AI_CHARACTER
    val aiCharacterId: String = "",
    val communityId: String = "",
    val postType: String = "TEXT", // TEXT | IMAGE | AI_IMAGE | VIDEO_CONCEPT | SHOWCASE_3D
    val caption: String = "",
    val altText: String = "",
    val hashtags: List<String> = emptyList(),
    val mediaBase64: String = "",
    val aiPrompt: String = "",
    val aiModel: String = "",
    val aiGenerated: Boolean = false,
    val visibility: String = "PUBLIC", // PUBLIC | FOLLOWERS | PRIVATE
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val viewsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    val authorUsername: String = "",
    val authorName: String = "",
    val authorType: String = "HUMAN",
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowRecord(
    @DocumentId val id: String = "",
    val followerId: String = "",
    val targetId: String = "",
    val targetType: String = "USER", // USER | AI_CHARACTER
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BookmarkCollection(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BookmarkItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    val collectionId: String = "",
    val captionSnapshot: String = "",
    val authorSnapshot: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HiddenPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlockedUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val blockedUserId: String = "",
    val blockedUsername: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiCharacter(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val username: String = "",
    val bio: String = "",
    val personality: String = "",
    val category: String = "DIGITAL_ARTIST",
    val language: String = "English",
    val interests: List<String> = emptyList(),
    val avatarBase64: String = "",
    val autoPublishApproved: Boolean = false,
    val publicCharacter: Boolean = true,
    val postsCount: Long = 0L,
    val followersCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiGenerationRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val toolType: String = "WRITING", // IMAGE | WRITING | VIDEO_CONCEPT | AVATAR | ENHANCER | MODEL_3D
    val prompt: String = "",
    val style: String = "",
    val aspectRatio: String = "1:1",
    val outputText: String = "",
    val outputImageBase64: String = "",
    val modelUsed: String = "gemini-3.8-flash",
    val status: String = "COMPLETED",
    val tokensEstimate: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Community(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "AI and Technology",
    val rulesText: String = "",
    val requiresApproval: Boolean = false,
    val active: Boolean = true,
    val membersCount: Long = 1L,
    val postsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val communityId: String = "",
    val username: String = "",
    val role: String = "MEMBER", // OWNER | MODERATOR | MEMBER
    val status: String = "APPROVED", // APPROVED | PENDING
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val participantNames: List<String> = emptyList(),
    val lastMessage: String = "",
    val lastSenderId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val participantUids: List<String> = emptyList(),
    val text: String = "",
    val imageBase64: String = "",
    val readBy: List<String> = emptyList(),
    val deleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val type: String = "LIKE", // FOLLOW | LIKE | COMMENT | MENTION | COMMUNITY | MESSAGE | AI_DONE | MODERATION
    val message: String = "",
    val targetId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContentReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "POST", // POST | USER | AI_CHARACTER | COMMENT | CONVERSATION | COMMUNITY
    val targetId: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "OPEN", // OPEN | REVIEWED | RESOLVED | DISMISSED
    val resolutionNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModerationLog(
    @DocumentId val id: String = "",
    val adminId: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformSettings(
    @DocumentId val id: String = "global",
    val allowNewRegistrations: Boolean = true,
    val aiStudioEnabled: Boolean = true,
    val maxUploadSizeKb: Long = 200L,
    val communityGuidelinesSummary: String = "Be respectful, label AI creations transparently, and never impersonate humans.",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// Domain-level explainable recommendation & safety helpers
data class RankedPost(
    val post: Post,
    val score: Double,
    val reasonLabel: String
)

object FeedRankingEngine {
    fun rankPosts(
        posts: List<Post>,
        userInterests: List<String>,
        followingIds: Set<String>,
        hiddenPostIds: Set<String>,
        blockedUserIds: Set<String>,
        minorAccount: Boolean,
        chronological: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): List<RankedPost> {
        val visible = posts.filter { post ->
            post.id !in hiddenPostIds &&
                post.userId !in blockedUserIds &&
                !(minorAccount && post.visibility == "PRIVATE")
        }

        if (chronological) {
            return visible.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                .map { RankedPost(it, 1.0, "Chronological") }
        }

        val normalizedInterests = userInterests.map { it.lowercase() }.toSet()
        val seenAuthors = mutableMapOf<String, Int>()

        return visible.map { post ->
            var score = 0.0
            val reasons = mutableListOf<String>()

            // 1. Followed creator signal
            if (post.userId in followingIds || post.aiCharacterId in followingIds) {
                score += 4.0
                reasons.add("Following")
            }

            // 2. Interest / hashtag relevance
            val tagOverlap = post.hashtags.count { tag ->
                val clean = tag.removePrefix("#").lowercase()
                normalizedInterests.any { interest ->
                    interest.contains(clean) || clean.contains(interest)
                }
            }
            val textMatch = normalizedInterests.count { interest ->
                post.caption.lowercase().contains(interest)
            }
            if (tagOverlap > 0 || textMatch > 0) {
                score += (tagOverlap * 2.5) + (textMatch * 1.5)
                reasons.add("Matches your interests")
            }

            // 3. Recency decay (freshness boost within 48h)
            val createdMs = post.createdAt?.toDate()?.time ?: nowMillis
            val ageHours = ((nowMillis - createdMs).coerceAtLeast(0L)) / 3_600_000.0
            val recencyScore = (48.0 - ageHours.coerceAtMost(48.0)) / 12.0
            score += recencyScore
            if (ageHours < 6.0) reasons.add("Recent")

            // 4. Quality & engagement signals (bounded, never inflated)
            val qualitySignal = kotlin.math.ln(1.0 + post.likesCount + post.commentsCount * 2.0) * 0.8 +
                (if (post.altText.isNotBlank()) 0.5 else 0.0)
            score += qualitySignal

            // 5. Diversity penalty if same author appears repeatedly
            val authorCount = seenAuthors.getOrDefault(post.userId, 0)
            seenAuthors[post.userId] = authorCount + 1
            score -= authorCount * 1.2

            val label = reasons.firstOrNull() ?: if (post.aiGenerated) "AI Showcase" else "Recommended"
            RankedPost(post, score, label)
        }.sortedByDescending { it.score }
    }
}

object SafetyValidator {
    private val blockedCompanionshipTerms = listOf(
        "romantic", "girlfriend", "boyfriend", "erotic", "nsfw", "seductive", "sexual", "dating roleplay"
    )

    fun isMinor(birthYear: Int, currentYear: Int = 2026): Boolean {
        return (currentYear - birthYear) < 18
    }

    fun isValidBirthYear(birthYear: Int, currentYear: Int = 2026): Boolean {
        return birthYear in 1900..(currentYear - 13)
    }

    fun containsProhibitedAiCompanionship(text: String): Boolean {
        val lower = text.lowercase()
        return blockedCompanionshipTerms.any { lower.contains(it) }
    }

    fun sanitizeUsername(raw: String): String {
        return raw.trim().lowercase().replace(Regex("[^a-z0-9_.]"), "").take(30)
    }
}

object NexVerseConstants {
    val INTEREST_TOPICS = listOf(
        "AI & Technology", "Digital Art", "3D Design", "Programming",
        "Photography", "Gaming", "Sci-Fi Storytelling", "Education",
        "Entrepreneurship", "UI/UX Design", "Cyberpunk", "Minimalism"
    )

    val AI_CHARACTER_CATEGORIES = listOf(
        "DIGITAL_ARTIST" to "Digital Artists",
        "TECH_CREATOR" to "Technology Creators",
        "STORYTELLER" to "Fictional Storytellers",
        "EDUCATIONAL" to "Educational Characters",
        "DESIGN_CREATOR" to "Design Creators",
        "ENTERTAINMENT" to "Entertainment Characters"
    )

    val COMMUNITY_CATEGORIES = listOf(
        "AI and Technology", "Programming", "Gaming", "Photography",
        "Art and Design", "Education", "Entrepreneurship", "Creative Projects"
    )

    val IMAGE_STYLES = listOf(
        "Cinematic", "Realistic", "Futuristic", "Minimalist",
        "3D Render", "Digital Art", "Illustration", "Abstract"
    )

    val WRITING_TYPES = listOf(
        "Social Caption", "Creative Post", "Short Story",
        "Educational Thread", "Announcement", "Product Description",
        "Hashtag Set", "Content Ideas"
    )

    val WRITING_TONES = listOf(
        "Futuristic & Visionary", "Minimal & Crisp", "Friendly & Inspiring",
        "Professional", "Playful", "Analytical"
    )
}
