package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.graphics.BitmapFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.ImageEncodingUtils
import com.example.data.firebase.NexVerseRepository
import com.example.data.model.AppNotification
import com.example.data.model.BlockedUser
import com.example.data.model.BookmarkCollection
import com.example.data.model.BookmarkItem
import com.example.data.model.FollowRecord
import com.example.data.model.PlatformSettings
import com.example.data.model.PrivateUserSettings
import com.example.data.model.SafetyValidator
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

internal fun <T> Flow<T>.toUiStateFlow(
    scope: kotlinx.coroutines.CoroutineScope,
    fallbackMessage: String
): StateFlow<UiState<T>> = this
    .map<T, UiState<T>> { UiState.Success(it) }
    .catch { error ->
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        val root = fsErr ?: error
        emit(UiState.Error(root.localizedMessage ?: fallbackMessage))
    }
    .stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

class SessionViewModel(
    private val repository: NexVerseRepository,
    val currentUserId: String
) : ViewModel() {

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId)
            .toUiStateFlow(viewModelScope, "Failed to load profile")

    val settingsState: StateFlow<UiState<PrivateUserSettings?>> =
        repository.observePrivateSettings(currentUserId)
            .toUiStateFlow(viewModelScope, "Failed to load settings")

    val platformSettings: StateFlow<PlatformSettings> =
        repository.observePlatformSettings()
            .catch { error ->
                if (error is CancellationException) throw error
                emit(PlatformSettings())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PlatformSettings())

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications(currentUserId)
            .toUiStateFlow(viewModelScope, "Failed to load notifications")

    val bookmarkCollectionsState: StateFlow<UiState<List<BookmarkCollection>>> =
        repository.observeBookmarkCollections(currentUserId)
            .toUiStateFlow(viewModelScope, "Failed to load collections")

    val bookmarksState: StateFlow<UiState<List<BookmarkItem>>> =
        repository.observeBookmarks(currentUserId)
            .toUiStateFlow(viewModelScope, "Failed to load bookmarks")

    val followingState: StateFlow<UiState<List<FollowRecord>>> =
        repository.observeFollowing(currentUserId)
            .toUiStateFlow(viewModelScope, "Failed to load following")

    val hiddenPostsState: StateFlow<Set<String>> =
        repository.observeHiddenPosts(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptySet())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val blockedUsersState: StateFlow<List<BlockedUser>> =
        repository.observeBlockedUsers(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val publicProfilesState: StateFlow<UiState<List<UserProfile>>> =
        repository.observePublicProfiles()
            .toUiStateFlow(viewModelScope, "Failed to load creators")

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    fun clearStatus() {
        _statusMessage.value = null
    }

    fun showStatus(msg: String) {
        _statusMessage.value = msg
    }

    fun completeOnboarding(
        username: String,
        fullName: String,
        bio: String,
        birthYear: Int,
        interests: List<String>,
        privateProfile: Boolean,
        avatarBase64: String?,
        suggestedCreatorIds: List<String>
    ) {
        viewModelScope.launch {
            if (!SafetyValidator.isValidBirthYear(birthYear)) {
                _statusMessage.value = "You must be at least 13 years old to create a NexVerse AI account."
                return@launch
            }
            val minor = SafetyValidator.isMinor(birthYear)
            val cleanHandle = SafetyValidator.sanitizeUsername(username)
            if (cleanHandle.length < 3) {
                _statusMessage.value = "Username must be at least 3 characters."
                return@launch
            }
            _isSaving.value = true
            val available = repository.isUsernameAvailable(cleanHandle, currentUserId).getOrDefault(true)
            if (!available) {
                _isSaving.value = false
                _statusMessage.value = "Username @$cleanHandle is already taken. Try another."
                return@launch
            }
            val result = repository.saveInitialProfileAndSettings(
                username = cleanHandle,
                fullName = fullName.ifBlank { cleanHandle },
                bio = bio,
                interests = interests,
                privateProfile = if (minor) true else privateProfile,
                minorAccount = minor,
                birthYear = birthYear,
                avatarBase64 = avatarBase64
            )
            if (result.isSuccess) {
                suggestedCreatorIds.forEach { targetId ->
                    repository.toggleFollow(targetId, "USER", fullName.ifBlank { cleanHandle })
                }
                _statusMessage.value = if (minor) {
                    "Profile created with under-18 privacy protections enabled."
                } else {
                    "Welcome to NEXVERSE AI!"
                }
            } else {
                _statusMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to save profile."
            }
            _isSaving.value = false
        }
    }

    fun updateProfile(
        fullName: String,
        username: String,
        bio: String,
        website: String,
        interests: List<String>,
        privateProfile: Boolean,
        avatarBase64: String?
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val cleanHandle = SafetyValidator.sanitizeUsername(username)
            val available = repository.isUsernameAvailable(cleanHandle, currentUserId).getOrDefault(true)
            if (!available) {
                _isSaving.value = false
                _statusMessage.value = "Username @$cleanHandle is already taken."
                return@launch
            }
            val res = repository.updateProfile(fullName, cleanHandle, bio, website, interests, privateProfile, avatarBase64)
            _isSaving.value = false
            _statusMessage.value = if (res.isSuccess) "Profile updated." else res.exceptionOrNull()?.localizedMessage ?: "Update failed."
        }
    }

    fun updateSettings(
        allowUnsolicitedDms: Boolean,
        notifyLikes: Boolean,
        notifyComments: Boolean,
        notifyFollows: Boolean,
        notifyMessages: Boolean,
        notifyAi: Boolean,
        themeAccent: String,
        reducedMotion: Boolean
    ) {
        viewModelScope.launch {
            val profile = (profileState.value as? UiState.Success)?.data
            val enforcedDms = if (profile?.minorAccount == true) false else allowUnsolicitedDms
            val res = repository.updatePrivateSettings(
                enforcedDms, notifyLikes, notifyComments, notifyFollows, notifyMessages, notifyAi, themeAccent, reducedMotion
            )
            if (res.isFailure) {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update settings."
            } else {
                _statusMessage.value = "Settings saved."
            }
        }
    }

    fun toggleFollow(targetId: String, targetType: String = "USER") {
        viewModelScope.launch {
            val profile = (profileState.value as? UiState.Success)?.data
            val actorName = profile?.fullName?.ifBlank { profile.username } ?: "Creator"
            val res = repository.toggleFollow(targetId, targetType, actorName)
            if (res.isFailure) {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Could not update follow state."
            }
        }
    }

    fun hidePost(postId: String) {
        viewModelScope.launch {
            val res = repository.hidePost(postId)
            _statusMessage.value = if (res.isSuccess) "Post hidden from your feed." else "Could not hide post."
        }
    }

    fun blockUser(targetUid: String, targetUsername: String) {
        viewModelScope.launch {
            val res = repository.blockUser(targetUid, targetUsername)
            _statusMessage.value = if (res.isSuccess) "Blocked @$targetUsername." else "Failed to block user."
        }
    }

    fun unblockUser(targetUid: String) {
        viewModelScope.launch {
            repository.unblockUser(targetUid)
        }
    }

    fun createCollection(name: String) {
        viewModelScope.launch {
            val res = repository.createBookmarkCollection(name)
            _statusMessage.value = if (res.isSuccess) "Collection created." else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun renameCollection(collectionId: String, newName: String) {
        viewModelScope.launch {
            val res = repository.renameBookmarkCollection(collectionId, newName)
            _statusMessage.value = if (res.isSuccess) "Collection renamed." else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun deleteCollection(collectionId: String) {
        viewModelScope.launch {
            repository.deleteBookmarkCollection(collectionId)
        }
    }

    fun removeBookmark(postId: String) {
        viewModelScope.launch {
            repository.removeBookmark(postId)
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }

    fun markAllNotificationsRead(ids: List<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.markAllNotificationsRead(ids)
        }
    }

    fun submitReport(targetType: String, targetId: String, reason: String, details: String) {
        viewModelScope.launch {
            val res = repository.submitReport(targetType, targetId, reason, details)
            _statusMessage.value = if (res.isSuccess) "Report submitted for moderation review." else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun buildExportDataSummary(): String {
        val profile = (profileState.value as? UiState.Success)?.data
        val settings = (settingsState.value as? UiState.Success)?.data
        val bookmarks = (bookmarksState.value as? UiState.Success)?.data.orEmpty()
        return JSONObject().apply {
            put("userId", currentUserId)
            put("username", profile?.username.orEmpty())
            put("fullName", profile?.fullName.orEmpty())
            put("bio", profile?.bio.orEmpty())
            put("email", settings?.email.orEmpty())
            put("privateProfile", profile?.privateProfile ?: false)
            put("bookmarksCount", bookmarks.size)
        }.toString(2)
    }

    fun deleteAccount(onDeleted: () -> Unit) {
        viewModelScope.launch {
            val res = repository.deleteAccountData()
            if (res.isSuccess) {
                onDeleted()
            } else {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Account deletion failed."
            }
        }
    }

    suspend fun encodeUriToBase64(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val cursor = context.contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                val sizeIdx = it.getColumnIndex(OpenableColumns.SIZE)
                if (it.moveToFirst() && sizeIdx >= 0) {
                    val sizeBytes = it.getLong(sizeIdx)
                    if (sizeBytes > 10L * 1024L * 1024L) {
                        return@withContext Result.failure(IllegalArgumentException("Image exceeds 10MB limit."))
                    }
                }
            }
            val stream = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(IllegalArgumentException("Unable to open selected media."))
            val bitmap = stream.use { BitmapFactory.decodeStream(it) }
                ?: return@withContext Result.failure(IllegalArgumentException("Unsupported image format."))
            val base64 = ImageEncodingUtils.bitmapToCompressedBase64(bitmap, maxDim = 540, quality = 70)
            Result.success(base64)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        fun provideFactory(repository: NexVerseRepository, uid: String): ViewModelProvider.Factory = viewModelFactory {
            initializer { SessionViewModel(repository, uid) }
        }
    }
}
