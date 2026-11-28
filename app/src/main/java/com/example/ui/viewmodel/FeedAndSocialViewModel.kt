package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.NexVerseRepository
import com.example.data.model.ChatMessage
import com.example.data.model.Community
import com.example.data.model.CommunityMember
import com.example.data.model.Conversation
import com.example.data.model.Post
import com.example.data.model.PostComment
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class FeedAndSocialViewModel(
    private val repository: NexVerseRepository,
    private val currentUserId: String
) : ViewModel() {

    val publicPostsState: StateFlow<UiState<List<Post>>> =
        repository.observePublicPosts()
            .toUiStateFlow(viewModelScope, "Failed to load feed")

    val userPostsState: StateFlow<UiState<List<Post>>> =
        repository.observeUserPosts(currentUserId)
            .toUiStateFlow(viewModelScope, "Failed to load your posts")

    val communitiesState: StateFlow<UiState<List<Community>>> =
        repository.observeCommunities()
            .toUiStateFlow(viewModelScope, "Failed to load communities")

    val conversationsState: StateFlow<UiState<List<Conversation>>> =
        repository.observeConversations(currentUserId)
            .toUiStateFlow(viewModelScope, "Failed to load conversations")

    private val _activePostIdForComments = MutableStateFlow<String?>(null)
    val commentsState: StateFlow<UiState<List<PostComment>>> =
        _activePostIdForComments.flatMapLatest { postId ->
            if (postId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else repository.observeComments(postId).toUiStateFlow(viewModelScope, "Failed to load comments")
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    private val _activeCommunityId = MutableStateFlow<String?>(null)
    val communityMembersState: StateFlow<UiState<List<CommunityMember>>> =
        _activeCommunityId.flatMapLatest { commId ->
            if (commId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else repository.observeCommunityMembers(commId).toUiStateFlow(viewModelScope, "Failed to load members")
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    val messagesState: StateFlow<UiState<List<ChatMessage>>> =
        _activeConversationId.flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else repository.observeMessages(convId).toUiStateFlow(viewModelScope, "Failed to load messages")
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _isPublishing = MutableStateFlow(false)
    val isPublishing: StateFlow<Boolean> = _isPublishing.asStateFlow()

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun selectPostForComments(postId: String?) {
        _activePostIdForComments.value = postId
    }

    fun selectCommunity(communityId: String?) {
        _activeCommunityId.value = communityId
    }

    fun selectConversation(conversationId: String?) {
        _activeConversationId.value = conversationId
    }

    fun publishPost(
        authorProfile: UserProfile,
        postType: String,
        caption: String,
        altText: String,
        hashtagsRaw: String,
        mediaBase64: String? = null,
        aiPrompt: String? = null,
        aiModel: String? = null,
        aiGenerated: Boolean = false,
        visibility: String = "PUBLIC",
        communityId: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isPublishing.value = true
            val tags = hashtagsRaw.split(",", " ", "#")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .take(10)
            val res = repository.createPost(
                authorProfile = authorProfile,
                postType = postType,
                caption = caption,
                altText = altText,
                hashtags = tags,
                mediaBase64 = mediaBase64,
                aiPrompt = aiPrompt,
                aiModel = aiModel,
                aiGenerated = aiGenerated,
                visibility = visibility,
                communityId = communityId
            )
            _isPublishing.value = false
            if (res.isSuccess) {
                _feedbackMessage.value = if (visibility == "PRIVATE") "Saved as private draft." else "Published to NEXVERSE!"
                onSuccess()
            } else {
                _feedbackMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to publish post."
            }
        }
    }

    fun editPost(postId: String, caption: String, altText: String, visibility: String) {
        viewModelScope.launch {
            val res = repository.updatePost(postId, caption, altText, visibility)
            _feedbackMessage.value = if (res.isSuccess) "Post updated." else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            val res = repository.deletePost(postId)
            _feedbackMessage.value = if (res.isSuccess) "Post deleted." else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun toggleLike(post: Post, actorName: String) {
        viewModelScope.launch {
            val res = repository.toggleLike(post, actorName)
            if (res.isFailure) {
                _feedbackMessage.value = res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun sharePost(postId: String) {
        viewModelScope.launch {
            repository.incrementShare(postId)
        }
    }

    fun addComment(post: Post, actorProfile: UserProfile, content: String) {
        viewModelScope.launch {
            val res = repository.addComment(post, actorProfile, content)
            if (res.isFailure) {
                _feedbackMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to post comment."
            }
        }
    }

    fun toggleBookmark(post: Post, isBookmarked: Boolean, collectionId: String = "default") {
        viewModelScope.launch {
            val res = if (isBookmarked) {
                repository.removeBookmark(post.id)
            } else {
                repository.saveBookmark(post, collectionId)
            }
            if (res.isSuccess) {
                _feedbackMessage.value = if (isBookmarked) "Removed from bookmarks." else "Saved to bookmarks."
            } else {
                _feedbackMessage.value = res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun createCommunity(
        name: String,
        description: String,
        category: String,
        rulesText: String,
        requiresApproval: Boolean,
        ownerUsername: String
    ) {
        viewModelScope.launch {
            val res = repository.createCommunity(name, description, category, rulesText, requiresApproval, ownerUsername)
            _feedbackMessage.value = if (res.isSuccess) "Community created!" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun joinOrLeaveCommunity(community: Community, username: String, isMember: Boolean) {
        viewModelScope.launch {
            val res = repository.joinOrLeaveCommunity(community, username, isMember)
            if (res.isFailure) {
                _feedbackMessage.value = res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun approveOrPromoteMember(communityId: String, userId: String, role: String, status: String) {
        viewModelScope.launch {
            val res = repository.updateMemberStatus(communityId, userId, role, status)
            if (res.isSuccess) {
                _feedbackMessage.value = "Member updated."
            }
        }
    }

    fun startConversation(myProfile: UserProfile, targetProfile: UserProfile, isFollowingTarget: Boolean) {
        viewModelScope.launch {
            if (myProfile.minorAccount) {
                _feedbackMessage.value = "Direct messaging with unknown users is restricted on under-18 accounts."
                if (!isFollowingTarget) return@launch
            }
            val myName = myProfile.fullName.ifBlank { myProfile.username }
            val targetName = targetProfile.fullName.ifBlank { targetProfile.username }
            val res = repository.startOrGetConversation(myName, targetProfile.userId, targetName)
            if (res.isSuccess) {
                _activeConversationId.value = res.getOrNull()
            } else {
                _feedbackMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Unable to start chat."
            }
        }
    }

    fun sendMessage(conversation: Conversation, text: String, imageBase64: String? = null, senderName: String) {
        viewModelScope.launch {
            val res = repository.sendMessage(conversation, text, imageBase64, senderName)
            if (res.isFailure) {
                _feedbackMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to send message."
            }
        }
    }

    fun deleteMessage(conversationId: String, messageId: String) {
        viewModelScope.launch {
            repository.deleteMessage(conversationId, messageId)
        }
    }

    companion object {
        fun provideFactory(repository: NexVerseRepository, uid: String): ViewModelProvider.Factory = viewModelFactory {
            initializer { FeedAndSocialViewModel(repository, uid) }
        }
    }
}
