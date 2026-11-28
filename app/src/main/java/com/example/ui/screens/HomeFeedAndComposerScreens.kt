package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.firebase.ImageEncodingUtils
import com.example.data.model.BookmarkCollection
import com.example.data.model.BookmarkItem
import com.example.data.model.Community
import com.example.data.model.FeedRankingEngine
import com.example.data.model.FollowRecord
import com.example.data.model.Post
import com.example.data.model.PostComment
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.BadgePill
import com.example.ui.components.GlassCard
import com.example.ui.components.PostCard
import com.example.ui.components.SkeletonFeedCard
import com.example.ui.theme.NexBorderSubtle
import com.example.ui.theme.NexCyan
import com.example.ui.theme.NexDeepSpace
import com.example.ui.theme.NexPurple
import com.example.ui.theme.NexTextPrimary
import com.example.ui.theme.NexTextSecondary
import com.example.ui.viewmodel.FeedAndSocialViewModel
import com.example.ui.viewmodel.SessionViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeFeedScreen(
    currentProfile: UserProfile,
    following: List<FollowRecord>,
    bookmarks: List<BookmarkItem>,
    collections: List<BookmarkCollection>,
    hiddenPostIds: Set<String>,
    blockedUserIds: Set<String>,
    feedViewModel: FeedAndSocialViewModel,
    sessionViewModel: SessionViewModel,
    onOpenCreatePost: () -> Unit,
    onOpenAiStudio: () -> Unit,
    onOpenProfile: (String) -> Unit
) {
    val postsState by feedViewModel.publicPostsState.collectAsStateWithLifecycle()
    val commentsState by feedViewModel.commentsState.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0: For You, 1: Following, 2: Discover
    var chronological by remember { mutableStateOf(false) }
    var likedLocalSet by remember { mutableStateOf(setOf<String>()) }
    var commentSheetPost by remember { mutableStateOf<Post?>(null) }
    var editPostTarget by remember { mutableStateOf<Post?>(null) }
    var reportPostTarget by remember { mutableStateOf<Post?>(null) }
    var bookmarkTargetPost by remember { mutableStateOf<Post?>(null) }
    var refreshTick by remember { mutableIntStateOf(0) }

    val followingIds = remember(following) { following.map { it.targetId }.toSet() }
    val bookmarkedPostIds = remember(bookmarks) { bookmarks.map { it.postId }.toSet() }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxSize()) {
            // Feed Tabs
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = NexDeepSpace.copy(alpha = 0.7f),
                contentColor = NexCyan
            ) {
                listOf("For You", "Following", "Discover").forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label, style = MaterialTheme.typography.titleSmall) }
                    )
                }
            }

            // Controls bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = chronological,
                    onClick = { chronological = !chronological },
                    label = { Text(if (chronological) "Latest" else "Smart Ranked") },
                    leadingIcon = {
                        Icon(
                            imageVector = if (chronological) Icons.Default.Schedule else Icons.Default.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
                Row {
                    IconButton(onClick = { refreshTick++ }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh feed", tint = NexTextSecondary)
                    }
                    TextButton(onClick = onOpenAiStudio) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = NexCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("AI Studio", color = NexCyan)
                    }
                }
            }

            when (val state = postsState) {
                is UiState.Loading -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(3) { SkeletonFeedCard() }
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        GlassCard {
                            Text("Unable to load feed", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(state.message, style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                        }
                    }
                }
                is UiState.Success -> {
                    val ranked = remember(
                        state.data, selectedTab, followingIds, hiddenPostIds, blockedUserIds, chronological, currentProfile.interests, refreshTick
                    ) {
                        val base = when (selectedTab) {
                            1 -> state.data.filter { it.userId in followingIds || it.aiCharacterId in followingIds }
                            2 -> state.data.filter { it.aiGenerated || it.likesCount >= 0 }
                            else -> state.data
                        }
                        FeedRankingEngine.rankPosts(
                            posts = base,
                            userInterests = currentProfile.interests,
                            followingIds = followingIds,
                            hiddenPostIds = hiddenPostIds,
                            blockedUserIds = blockedUserIds,
                            minorAccount = currentProfile.minorAccount,
                            chronological = chronological
                        )
                    }

                    if (ranked.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            GlassCard(highlightBorder = true) {
                                Icon(Icons.Default.DynamicFeed, contentDescription = null, tint = NexCyan, modifier = Modifier.size(36.dp))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = if (selectedTab == 1) "No posts from followed creators yet" else "Be the first to spark the feed",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NexTextPrimary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Publish a post, generate artwork in AI Studio, or follow creators in Explore.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NexTextSecondary
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(onClick = onOpenCreatePost, modifier = Modifier.testTag("empty_create_post_btn")) {
                                    Text("Create First Post")
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(ranked, key = { it.post.id }) { item ->
                                val post = item.post
                                val isLiked = post.id in likedLocalSet
                                val isBookmarked = post.id in bookmarkedPostIds
                                val targetFollowId = if (post.authorType == "AI_CHARACTER" && post.aiCharacterId.isNotBlank()) {
                                    post.aiCharacterId
                                } else post.userId
                                val isFollowing = targetFollowId in followingIds
                                val isOwn = post.userId == currentProfile.userId

                                PostCard(
                                    rankedPost = item,
                                    isLiked = isLiked,
                                    isBookmarked = isBookmarked,
                                    isFollowing = isFollowing,
                                    isOwnPost = isOwn,
                                    onLike = {
                                        likedLocalSet = if (isLiked) likedLocalSet - post.id else likedLocalSet + post.id
                                        feedViewModel.toggleLike(post, currentProfile.fullName.ifBlank { currentProfile.username })
                                    },
                                    onComment = {
                                        feedViewModel.selectPostForComments(post.id)
                                        commentSheetPost = post
                                    },
                                    onShare = {
                                        feedViewModel.sharePost(post.id)
                                        sessionViewModel.showStatus("Share recorded for @${post.authorUsername}'s post.")
                                    },
                                    onBookmark = {
                                        if (isBookmarked) {
                                            feedViewModel.toggleBookmark(post, true)
                                        } else if (collections.isEmpty()) {
                                            feedViewModel.toggleBookmark(post, false, "default")
                                        } else {
                                            bookmarkTargetPost = post
                                        }
                                    },
                                    onFollow = {
                                        val type = if (post.authorType == "AI_CHARACTER") "AI_CHARACTER" else "USER"
                                        sessionViewModel.toggleFollow(targetFollowId, type)
                                    },
                                    onAuthorClick = { onOpenProfile(post.userId) },
                                    onHide = { sessionViewModel.hidePost(post.id) },
                                    onBlock = { sessionViewModel.blockUser(post.userId, post.authorUsername) },
                                    onReport = { reportPostTarget = post },
                                    onEdit = { editPostTarget = post },
                                    onDelete = { feedViewModel.deletePost(post.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Comments Sheet
    if (commentSheetPost != null) {
        val target = commentSheetPost!!
        var commentText by remember { mutableStateOf("") }
        ModalBottomSheet(
            onDismissRequest = {
                commentSheetPost = null
                feedViewModel.selectPostForComments(null)
            },
            containerColor = NexDeepSpace
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text("Comments", style = MaterialTheme.typography.titleLarge, color = NexTextPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                when (val cState = commentsState) {
                    is UiState.Loading -> CircularProgressIndicator()
                    is UiState.Error -> Text(cState.message, color = NexTextSecondary)
                    is UiState.Success -> {
                        if (cState.data.isEmpty()) {
                            Text("No comments yet. Start the conversation.", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                        } else {
                            LazyColumn(
                                modifier = Modifier.heightIn(max = 280.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(cState.data, key = { it.id }) { comment ->
                                    CommentItemRow(comment)
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it.take(1000) },
                        placeholder = { Text("Add a thoughtful comment...") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (commentText.isNotBlank()) {
                                feedViewModel.addComment(target, currentProfile, commentText)
                                commentText = ""
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send comment", tint = NexCyan)
                    }
                }
            }
        }
    }

    // Edit Post Dialog
    if (editPostTarget != null) {
        val post = editPostTarget!!
        var caption by remember { mutableStateOf(post.caption) }
        var altText by remember { mutableStateOf(post.altText) }
        var visibility by remember { mutableStateOf(post.visibility) }
        AlertDialog(
            onDismissRequest = { editPostTarget = null },
            containerColor = NexDeepSpace,
            title = { Text("Edit Post", color = NexTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = caption, onValueChange = { caption = it }, label = { Text("Caption") }, minLines = 3)
                    OutlinedTextField(value = altText, onValueChange = { altText = it }, label = { Text("Accessibility Alt-Text") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("PUBLIC", "FOLLOWERS", "PRIVATE").forEach { vis ->
                            FilterChip(selected = visibility == vis, onClick = { visibility = vis }, label = { Text(vis) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    feedViewModel.editPost(post.id, caption, altText, visibility)
                    editPostTarget = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editPostTarget = null }) { Text("Cancel") }
            }
        )
    }

    // Report Dialog
    if (reportPostTarget != null) {
        ReportDialog(
            targetLabel = "Post by @${reportPostTarget!!.authorUsername}",
            onDismiss = { reportPostTarget = null },
            onSubmit = { reason, details ->
                sessionViewModel.submitReport("POST", reportPostTarget!!.id, reason, details)
                reportPostTarget = null
            }
        )
    }

    // Bookmark Collection Picker
    if (bookmarkTargetPost != null) {
        val post = bookmarkTargetPost!!
        AlertDialog(
            onDismissRequest = { bookmarkTargetPost = null },
            containerColor = NexDeepSpace,
            title = { Text("Save to Collection", color = NexTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        feedViewModel.toggleBookmark(post, false, "default")
                        bookmarkTargetPost = null
                    }) { Text("All Saved Items", color = NexCyan) }
                    collections.forEach { col ->
                        TextButton(onClick = {
                            feedViewModel.toggleBookmark(post, false, col.id)
                            bookmarkTargetPost = null
                        }) { Text(col.name, color = NexTextPrimary) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { bookmarkTargetPost = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CommentItemRow(comment: PostComment) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, NexBorderSubtle, RoundedCornerShape(12.dp))
            .padding(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(comment.authorName, style = MaterialTheme.typography.titleSmall, color = NexTextPrimary)
            Text("@${comment.authorUsername}", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(comment.content, style = MaterialTheme.typography.bodyMedium, color = NexTextPrimary)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreatePostSheet(
    currentProfile: UserProfile,
    communities: List<Community>,
    feedViewModel: FeedAndSocialViewModel,
    sessionViewModel: SessionViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isPublishing by feedViewModel.isPublishing.collectAsStateWithLifecycle()

    var postType by remember { mutableStateOf("TEXT") }
    var caption by remember { mutableStateOf("") }
    var hashtagsRaw by remember { mutableStateOf("") }
    var altText by remember { mutableStateOf("") }
    var visibility by remember { mutableStateOf("PUBLIC") }
    var selectedCommunityId by remember { mutableStateOf<String?>(null) }
    var mediaBase64 by remember { mutableStateOf<String?>(null) }
    var showPreview by remember { mutableStateOf(false) }
    var isProcessingImage by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingImage = true
                sessionViewModel.encodeUriToBase64(context, uri).onSuccess {
                    mediaBase64 = it
                    postType = "IMAGE"
                }.onFailure {
                    sessionViewModel.showStatus(it.localizedMessage ?: "Could not load selected image.")
                }
                isProcessingImage = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NexDeepSpace,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Create Post", style = MaterialTheme.typography.titleLarge, color = NexTextPrimary)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close composer", tint = NexTextSecondary)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isPublishing || isProcessingImage) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("TEXT" to "Text", "IMAGE" to "Image", "VIDEO_CONCEPT" to "Video Concept", "SHOWCASE_3D" to "3D Showcase").forEach { (key, label) ->
                        FilterChip(
                            selected = postType == key,
                            onClick = { postType = key },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it.take(2000) },
                    label = { Text("Write your caption or idea...") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("post_caption_input")
                )

                OutlinedTextField(
                    value = hashtagsRaw,
                    onValueChange = { hashtagsRaw = it },
                    label = { Text("Hashtags (e.g. #AIArt #Design)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = altText,
                    onValueChange = { altText = it.take(500) },
                    label = { Text("Accessibility description (alt-text)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (mediaBase64 == null) "Attach Photo (Photo Picker)" else "Change Attached Photo")
                }

                val decodedPreview = remember(mediaBase64) {
                    mediaBase64?.let { ImageEncodingUtils.decodeBase64ToBitmap(it) }
                }
                if (decodedPreview != null) {
                    Image(
                        bitmap = decodedPreview.asImageBitmap(),
                        contentDescription = "Selected media preview",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                }

                Text("Audience", style = MaterialTheme.typography.labelLarge, color = NexTextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PUBLIC" to "Public", "FOLLOWERS" to "Followers", "PRIVATE" to "Save Draft").forEach { (vis, label) ->
                        FilterChip(selected = visibility == vis, onClick = { visibility = vis }, label = { Text(label) })
                    }
                }

                if (communities.isNotEmpty()) {
                    Text("Optional Community", style = MaterialTheme.typography.labelLarge, color = NexTextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = selectedCommunityId == null,
                            onClick = { selectedCommunityId = null },
                            label = { Text("Main Feed") }
                        )
                        communities.take(4).forEach { comm ->
                            FilterChip(
                                selected = selectedCommunityId == comm.id,
                                onClick = { selectedCommunityId = comm.id },
                                label = { Text(comm.name) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Preview Post", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                    Switch(checked = showPreview, onCheckedChange = { showPreview = it })
                }

                if (showPreview && caption.isNotBlank()) {
                    GlassCard(highlightBorder = true) {
                        BadgePill(postType, NexPurple)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(caption, style = MaterialTheme.typography.bodyMedium, color = NexTextPrimary)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    feedViewModel.publishPost(
                        authorProfile = currentProfile,
                        postType = postType,
                        caption = caption,
                        altText = altText,
                        hashtagsRaw = hashtagsRaw,
                        mediaBase64 = mediaBase64,
                        aiGenerated = postType == "SHOWCASE_3D",
                        visibility = visibility,
                        communityId = selectedCommunityId,
                        onSuccess = onDismiss
                    )
                },
                enabled = !isPublishing && caption.isNotBlank(),
                modifier = Modifier.testTag("publish_post_button")
            ) {
                Text(if (visibility == "PRIVATE") "Save Draft" else "Publish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun ReportDialog(
    targetLabel: String,
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit
) {
    var selectedReason by remember { mutableStateOf("Misleading AI / Impersonation") }
    var details by remember { mutableStateOf("") }
    val reasons = listOf(
        "Misleading AI / Impersonation",
        "Harassment or Abuse",
        "Spam or Scam",
        "Unsafe Content",
        "Privacy Violation"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NexDeepSpace,
        title = { Text("Report $targetLabel", color = NexTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                reasons.forEach { reason ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedReason = reason }
                            .padding(vertical = 6.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (selectedReason == reason) "● $reason" else "○ $reason",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (selectedReason == reason) NexCyan else NexTextSecondary
                        )
                    }
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it.take(500) },
                    label = { Text("Additional context (optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(selectedReason, details) }) { Text("Submit Report") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
