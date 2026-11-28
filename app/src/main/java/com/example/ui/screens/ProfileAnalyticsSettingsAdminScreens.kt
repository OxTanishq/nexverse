package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.BlockedUser
import com.example.data.model.ContentReport
import com.example.data.model.NexVerseConstants
import com.example.data.model.PlatformSettings
import com.example.data.model.Post
import com.example.data.model.PrivateUserSettings
import com.example.data.model.RankedPost
import com.example.data.model.SafetyValidator
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.BadgePill
import com.example.ui.components.GlassCard
import com.example.ui.components.PostCard
import com.example.ui.components.UserAvatar
import com.example.ui.theme.NexBorderSubtle
import com.example.ui.theme.NexCyan
import com.example.ui.theme.NexDeepSpace
import com.example.ui.theme.NexElectricViolet
import com.example.ui.theme.NexError
import com.example.ui.theme.NexObsidian
import com.example.ui.theme.NexPurple
import com.example.ui.theme.NexRose
import com.example.ui.theme.NexSuccess
import com.example.ui.theme.NexTextPrimary
import com.example.ui.theme.NexTextSecondary
import com.example.ui.theme.NexWarning
import com.example.ui.theme.ThemeAccent
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.FeedAndSocialViewModel
import com.example.ui.viewmodel.SessionViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    currentProfile: UserProfile,
    viewedProfile: UserProfile,
    posts: List<Post>,
    isFollowing: Boolean,
    bookmarkedPostIds: Set<String>,
    sessionViewModel: SessionViewModel,
    feedViewModel: FeedAndSocialViewModel,
    onBack: (() -> Unit)? = null,
    onOpenAnalytics: () -> Unit,
    onOpenSettings: () -> Unit,
    onStartMessage: (UserProfile) -> Unit
) {
    val isOwnProfile = currentProfile.userId == viewedProfile.userId
    val uriHandler = LocalUriHandler.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var likedLocalSet by remember { mutableStateOf(setOf<String>()) }

    val profilePosts = remember(posts, viewedProfile.userId) {
        posts.filter { it.userId == viewedProfile.userId }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }
    val displayedPosts = remember(profilePosts, selectedTab) {
        when (selectedTab) {
            1 -> profilePosts.filter { it.mediaBase64.isNotBlank() || it.postType == "IMAGE" || it.postType == "AI_IMAGE" }
            2 -> profilePosts.filter { it.aiGenerated }
            else -> profilePosts
        }
    }

    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (onBack != null) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NexTextPrimary)
                        }
                        Text("@${viewedProfile.username}", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                    }
                }
            }

            item {
                GlassCard(highlightBorder = true, cornerRadius = 22.dp) {
                    // Banner
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(NexPurple.copy(alpha = 0.55f), NexCyan.copy(alpha = 0.45f), NexObsidian)
                                )
                            )
                    ) {
                        Row(
                            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (viewedProfile.role == "ADMIN") {
                                BadgePill("ADMIN", NexCyan, Icons.Default.AdminPanelSettings)
                            }
                            if (viewedProfile.privateProfile) {
                                BadgePill("PRIVATE", NexElectricViolet, Icons.Default.Lock)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        UserAvatar(
                            name = viewedProfile.fullName.ifBlank { viewedProfile.username },
                            avatarBase64 = viewedProfile.avatarBase64,
                            size = 68.dp,
                            isAiCharacter = viewedProfile.accountType == "AI_CHARACTER",
                            verified = viewedProfile.verified
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = viewedProfile.fullName.ifBlank { viewedProfile.username },
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = NexTextPrimary
                                )
                                if (viewedProfile.verified) {
                                    Icon(Icons.Default.Verified, contentDescription = "Verified", tint = NexElectricViolet, modifier = Modifier.size(18.dp))
                                }
                            }
                            Text("@${viewedProfile.username}", style = MaterialTheme.typography.bodyMedium, color = NexCyan)
                        }
                    }

                    if (viewedProfile.bio.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(viewedProfile.bio, style = MaterialTheme.typography.bodyMedium, color = NexTextPrimary)
                    }

                    if (viewedProfile.website.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(
                            onClick = {
                                val raw = viewedProfile.website.trim()
                                val safeUrl = if (raw.startsWith("https://") || raw.startsWith("http://")) raw else "https://$raw"
                                runCatching { uriHandler.openUri(safeUrl) }
                            },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(Icons.Default.Link, contentDescription = null, tint = NexCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(viewedProfile.website, color = NexCyan, style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ProfileStatMetric("Posts", profilePosts.size.toString())
                        ProfileStatMetric("Followers", viewedProfile.followersCount.toString())
                        ProfileStatMetric("Following", viewedProfile.followingCount.toString())
                        ProfileStatMetric("Views", viewedProfile.profileViews.toString())
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    if (isOwnProfile) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showEditDialog = true },
                                modifier = Modifier.testTag("edit_profile_btn")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Edit Profile")
                            }
                            OutlinedButton(
                                onClick = onOpenAnalytics,
                                modifier = Modifier.testTag("open_analytics_btn")
                            ) {
                                Icon(Icons.Default.Analytics, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Analytics")
                            }
                            OutlinedButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("open_settings_btn")
                            ) {
                                Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Settings")
                            }
                        }
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(onClick = { sessionViewModel.toggleFollow(viewedProfile.userId, "USER") }) {
                                Text(if (isFollowing) "Following" else "Follow")
                            }
                            OutlinedButton(onClick = { onStartMessage(viewedProfile) }) {
                                Icon(Icons.Default.Mail, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Message")
                            }
                            OutlinedButton(onClick = {
                                sessionViewModel.blockUser(viewedProfile.userId, viewedProfile.username)
                                onBack?.invoke()
                            }) {
                                Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Block")
                            }
                            TextButton(onClick = { showReportDialog = true }) {
                                Icon(Icons.Default.Flag, contentDescription = null, tint = NexRose, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Report", color = NexRose)
                            }
                        }
                    }
                }
            }

            item {
                PrimaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = NexDeepSpace.copy(alpha = 0.7f),
                    contentColor = NexCyan
                ) {
                    listOf("Posts", "Media", "AI Creations", "About").forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(label, style = MaterialTheme.typography.labelLarge) }
                        )
                    }
                }
            }

            if (selectedTab == 3) {
                item {
                    GlassCard {
                        Text("Creator Interests", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                        Spacer(modifier = Modifier.height(8.dp))
                        if (viewedProfile.interests.isEmpty()) {
                            Text("No interests selected yet.", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                        } else {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                viewedProfile.interests.forEach { BadgePill(it, NexCyan) }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Account Status: ${viewedProfile.accountStatus} • Type: ${viewedProfile.accountType}",
                            style = MaterialTheme.typography.bodySmall,
                            color = NexTextSecondary
                        )
                    }
                }
            } else if (displayedPosts.isEmpty()) {
                item {
                    GlassCard {
                        Text("No posts in this tab yet", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                        Text(
                            if (isOwnProfile) "Share an update or generate artwork in AI Studio!" else "This creator hasn't published here yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NexTextSecondary
                        )
                    }
                }
            } else {
                items(displayedPosts, key = { it.id }) { post ->
                    PostCard(
                        rankedPost = RankedPost(post, 1.0, if (post.visibility == "PRIVATE") "Private Draft" else "Profile"),
                        isLiked = post.id in likedLocalSet,
                        isBookmarked = post.id in bookmarkedPostIds,
                        isFollowing = isFollowing,
                        isOwnPost = post.userId == currentProfile.userId,
                        onLike = {
                            likedLocalSet = if (post.id in likedLocalSet) likedLocalSet - post.id else likedLocalSet + post.id
                            feedViewModel.toggleLike(post, currentProfile.fullName.ifBlank { currentProfile.username })
                        },
                        onComment = {},
                        onShare = {
                            feedViewModel.sharePost(post.id)
                            sessionViewModel.showStatus("Post link shared!")
                        },
                        onBookmark = { feedViewModel.toggleBookmark(post, post.id in bookmarkedPostIds) },
                        onFollow = { sessionViewModel.toggleFollow(post.userId, "USER") },
                        onAuthorClick = {},
                        onHide = { sessionViewModel.hidePost(post.id) },
                        onBlock = { sessionViewModel.blockUser(post.userId, post.authorUsername) },
                        onReport = { showReportDialog = true },
                        onEdit = {},
                        onDelete = { feedViewModel.deletePost(post.id) }
                    )
                }
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            profile = currentProfile,
            sessionViewModel = sessionViewModel,
            onDismiss = { showEditDialog = false }
        )
    }

    if (showReportDialog) {
        ReportDialog(
            targetLabel = "@${viewedProfile.username}",
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                sessionViewModel.submitReport("USER", viewedProfile.userId, reason, details)
                showReportDialog = false
            }
        )
    }
}

@Composable
private fun ProfileStatMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = NexTextPrimary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = NexTextSecondary)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    sessionViewModel: SessionViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var fullName by remember { mutableStateOf(profile.fullName) }
    var username by remember { mutableStateOf(profile.username) }
    var bio by remember { mutableStateOf(profile.bio) }
    var website by remember { mutableStateOf(profile.website) }
    var privateProfile by remember { mutableStateOf(profile.privateProfile) }
    var avatarBase64 by remember { mutableStateOf<String?>(profile.avatarBase64.ifBlank { null }) }
    val selectedInterests = remember { mutableStateListOf<String>().apply { addAll(profile.interests) } }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                sessionViewModel.encodeUriToBase64(context, uri).onSuccess { avatarBase64 = it }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NexDeepSpace,
        title = { Text("Edit Profile", color = NexTextPrimary) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(name = fullName, avatarBase64 = avatarBase64.orEmpty(), size = 54.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Change Photo")
                    }
                }
                OutlinedTextField(value = fullName, onValueChange = { fullName = it.take(80) }, label = { Text("Full Name") }, singleLine = true)
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = SafetyValidator.sanitizeUsername(it) },
                    label = { Text("Username") },
                    prefix = { Text("@") },
                    singleLine = true
                )
                OutlinedTextField(value = bio, onValueChange = { bio = it.take(300) }, label = { Text("Bio") }, minLines = 2)
                OutlinedTextField(value = website, onValueChange = { website = it.take(120) }, label = { Text("Website URL") }, singleLine = true)
                Text("Interests", style = MaterialTheme.typography.labelLarge, color = NexTextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NexVerseConstants.INTEREST_TOPICS.forEach { topic ->
                        val sel = topic in selectedInterests
                        FilterChip(
                            selected = sel,
                            onClick = { if (sel) selectedInterests.remove(topic) else if (selectedInterests.size < 10) selectedInterests.add(topic) },
                            label = { Text(topic) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (profile.minorAccount) "Private (Locked for Under-18)" else "Private Profile", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                    Switch(checked = if (profile.minorAccount) true else privateProfile, onCheckedChange = { if (!profile.minorAccount) privateProfile = it }, enabled = !profile.minorAccount)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    sessionViewModel.updateProfile(
                        fullName = fullName,
                        username = username,
                        bio = bio,
                        website = website,
                        interests = selectedInterests.toList(),
                        privateProfile = if (profile.minorAccount) true else privateProfile,
                        avatarBase64 = avatarBase64
                    )
                    onDismiss()
                },
                enabled = fullName.isNotBlank() && username.length >= 3
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreatorAnalyticsScreen(
    currentProfile: UserProfile,
    userPosts: List<Post>,
    onBack: () -> Unit
) {
    var rangeDays by remember { mutableIntStateOf(30) } // 7, 30, 0 (All)
    val nowMs = remember { System.currentTimeMillis() }
    val filteredPosts = remember(userPosts, rangeDays) {
        if (rangeDays == 0) userPosts
        else {
            val cutoff = nowMs - rangeDays * 86_400_000L
            userPosts.filter { (it.createdAt?.toDate()?.time ?: nowMs) >= cutoff }
        }
    }

    val totalLikes = filteredPosts.sumOf { it.likesCount }
    val totalComments = filteredPosts.sumOf { it.commentsCount }
    val totalShares = filteredPosts.sumOf { it.sharesCount }
    val aiPostsCount = filteredPosts.count { it.aiGenerated }
    val estimatedReach = totalLikes * 12L + totalComments * 18L + totalShares * 25L + filteredPosts.size * 15L
    val topPosts = remember(filteredPosts) {
        filteredPosts.sortedByDescending { it.likesCount + it.commentsCount + it.sharesCount }.take(5)
    }

    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NexTextPrimary)
                }
                Column {
                    Text("Creator Analytics", style = MaterialTheme.typography.headlineMedium, color = NexTextPrimary)
                    Text("Transparent engagement & reach metrics", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = rangeDays == 7, onClick = { rangeDays = 7 }, label = { Text("7 Days") })
                FilterChip(selected = rangeDays == 30, onClick = { rangeDays = 30 }, label = { Text("30 Days") })
                FilterChip(selected = rangeDays == 0, onClick = { rangeDays = 0 }, label = { Text("All Time") })
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassCard(modifier = Modifier.weight(1f)) {
                    Text("Verified Views", style = MaterialTheme.typography.labelMedium, color = NexTextSecondary)
                    Text(currentProfile.profileViews.toString(), style = MaterialTheme.typography.headlineSmall, color = NexCyan)
                    Text("Profile visits", style = MaterialTheme.typography.labelSmall, color = NexTextSecondary)
                }
                GlassCard(modifier = Modifier.weight(1f)) {
                    Text("Estimated Reach", style = MaterialTheme.typography.labelMedium, color = NexTextSecondary)
                    Text(estimatedReach.toString(), style = MaterialTheme.typography.headlineSmall, color = NexElectricViolet)
                    Text("Estimated metric", style = MaterialTheme.typography.labelSmall, color = NexTextSecondary)
                }
            }

            GlassCard {
                Text("Real Interaction Breakdown", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    ProfileStatMetric("Posts", filteredPosts.size.toString())
                    ProfileStatMetric("Likes", totalLikes.toString())
                    ProfileStatMetric("Comments", totalComments.toString())
                    ProfileStatMetric("Shares", totalShares.toString())
                    ProfileStatMetric("AI Works", aiPostsCount.toString())
                }
            }

            GlassCard {
                Text("Top Performing Posts", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                if (topPosts.isEmpty()) {
                    Text("Publish posts in this date window to view engagement performance.", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                } else {
                    val maxScore = topPosts.maxOf { (it.likesCount + it.commentsCount + it.sharesCount).coerceAtLeast(1L) }.toFloat()
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .padding(vertical = 8.dp)
                    ) {
                        val barSlot = size.width / topPosts.size
                        val barWidth = (barSlot * 0.52f).coerceAtLeast(16f)
                        topPosts.forEachIndexed { idx, post ->
                            val total = (post.likesCount + post.commentsCount + post.sharesCount).toFloat()
                            val heightFraction = (total / maxScore).coerceIn(0.08f, 1f)
                            val barH = size.height * heightFraction
                            val x = idx * barSlot + (barSlot - barWidth) / 2f
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    if (post.aiGenerated) listOf(NexCyan, NexPurple)
                                    else listOf(NexElectricViolet, NexPurple)
                                ),
                                topLeft = Offset(x, size.height - barH),
                                size = Size(barWidth, barH),
                                cornerRadius = CornerRadius(10f, 10f)
                            )
                        }
                    }
                    topPosts.forEachIndexed { idx, post ->
                        val interactions = post.likesCount + post.commentsCount + post.sharesCount
                        Text(
                            text = "${idx + 1}. ${post.caption.take(46)} ($interactions interactions)",
                            style = MaterialTheme.typography.bodySmall,
                            color = NexTextSecondary
                        )
                    }
                }
            }

            GlassCard {
                Text("Audience Interests", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (currentProfile.interests.isEmpty()) {
                        Text("Select interests in Edit Profile to personalize creator insights.", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                    } else {
                        currentProfile.interests.forEach { BadgePill(it, NexPurple) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsAndPrivacyScreen(
    currentProfile: UserProfile,
    settings: PrivateUserSettings,
    blockedUsers: List<BlockedUser>,
    isAdminUser: Boolean,
    sessionViewModel: SessionViewModel,
    onOpenAdminDashboard: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    var allowDms by remember(settings.allowUnsolicitedDms) { mutableStateOf(settings.allowUnsolicitedDms) }
    var notifyLikes by remember(settings.notifyLikes) { mutableStateOf(settings.notifyLikes) }
    var notifyComments by remember(settings.notifyComments) { mutableStateOf(settings.notifyComments) }
    var notifyFollows by remember(settings.notifyFollows) { mutableStateOf(settings.notifyFollows) }
    var notifyMessages by remember(settings.notifyMessages) { mutableStateOf(settings.notifyMessages) }
    var notifyAi by remember(settings.notifyAi) { mutableStateOf(settings.notifyAi) }
    var themeAccent by remember(settings.themeAccent) { mutableStateOf(settings.themeAccent) }
    var reducedMotion by remember(settings.reducedMotion) { mutableStateOf(settings.reducedMotion) }

    var exportJsonPreview by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var legalDialogTitle by remember { mutableStateOf<String?>(null) }

    val persist: () -> Unit = {
        sessionViewModel.updateSettings(
            allowUnsolicitedDms = if (currentProfile.minorAccount) false else allowDms,
            notifyLikes = notifyLikes,
            notifyComments = notifyComments,
            notifyFollows = notifyFollows,
            notifyMessages = notifyMessages,
            notifyAi = notifyAi,
            themeAccent = themeAccent,
            reducedMotion = reducedMotion
        )
    }

    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NexTextPrimary)
                }
                Text("Settings, Privacy & Help", style = MaterialTheme.typography.headlineMedium, color = NexTextPrimary)
            }

            if (isAdminUser || currentProfile.role == "ADMIN") {
                GlassCard(highlightBorder = true, onClick = onOpenAdminDashboard) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = NexCyan)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Admin Moderation Dashboard", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                                Text("Review reports, manage accounts & AI Studio controls", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                            }
                        }
                        BadgePill("ADMIN", NexCyan)
                    }
                }
            }

            // Theme & Motion
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Palette, contentDescription = null, tint = NexElectricViolet)
                    Text("Appearance & Accessibility", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                }
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeAccent.entries.forEach { accent ->
                        FilterChip(
                            selected = themeAccent == accent.name,
                            onClick = {
                                themeAccent = accent.name
                                persist()
                            },
                            label = { Text(accent.label) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                SettingToggleRow("Reduced Motion", "Minimize background and orbital animations", reducedMotion) {
                    reducedMotion = it
                    persist()
                }
            }

            // Privacy & Messaging
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = NexCyan)
                    Text("Privacy & Messaging Controls", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                }
                Spacer(modifier = Modifier.height(8.dp))
                SettingToggleRow(
                    title = "Allow Unsolicited DMs",
                    subtitle = if (currentProfile.minorAccount) "Disabled automatically for under-18 safety" else "Allow non-followers to start direct messages",
                    checked = if (currentProfile.minorAccount) false else allowDms,
                    enabled = !currentProfile.minorAccount
                ) {
                    allowDms = it
                    persist()
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text("Blocked Accounts (${blockedUsers.size})", style = MaterialTheme.typography.labelLarge, color = NexTextSecondary)
                if (blockedUsers.isEmpty()) {
                    Text("No blocked creators.", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                } else {
                    blockedUsers.forEach { blocked ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("@${blocked.blockedUsername}", style = MaterialTheme.typography.bodyMedium, color = NexTextPrimary)
                            TextButton(onClick = { sessionViewModel.unblockUser(blocked.blockedUserId) }) {
                                Text("Unblock", color = NexCyan)
                            }
                        }
                    }
                }
            }

            // Notifications
            GlassCard {
                Text("Notification Preferences", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                SettingToggleRow("Likes", "Notify when creators like your posts", notifyLikes) { notifyLikes = it; persist() }
                SettingToggleRow("Comments", "Notify on replies and comments", notifyComments) { notifyComments = it; persist() }
                SettingToggleRow("Follows", "Notify on new followers", notifyFollows) { notifyFollows = it; persist() }
                SettingToggleRow("Messages", "Notify on new direct messages", notifyMessages) { notifyMessages = it; persist() }
                SettingToggleRow("AI Studio Updates", "Notify when AI tasks complete", notifyAi) { notifyAi = it; persist() }
            }

            // Help Center & Legal
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.HelpOutline, contentDescription = null, tint = NexCyan)
                    Text("Help Center & Legal", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Need assistance? AI Characters are visibly labeled and owner-approved. Under-18 accounts automatically lock private profile and unsolicited DMs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NexTextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { legalDialogTitle = "Community Guidelines" }) { Text("Guidelines") }
                    OutlinedButton(onClick = { legalDialogTitle = "Privacy Policy" }) { Text("Privacy Policy") }
                    OutlinedButton(onClick = { legalDialogTitle = "Terms of Service" }) { Text("Terms") }
                }
            }

            // Account Data & Sign Out
            GlassCard {
                Text("Account & Data", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { exportJsonPreview = sessionViewModel.buildExportDataSummary() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export Data")
                    }
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NexError)
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Account")
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth().testTag("sign_out_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = NexDeepSpace, contentColor = NexTextPrimary)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }
    }

    if (exportJsonPreview != null) {
        AlertDialog(
            onDismissRequest = { exportJsonPreview = null },
            containerColor = NexDeepSpace,
            title = { Text("Account Data Summary (JSON)", color = NexTextPrimary) },
            text = { Text(exportJsonPreview!!, style = MaterialTheme.typography.bodySmall, color = NexCyan) },
            confirmButton = { TextButton(onClick = { exportJsonPreview = null }) { Text("Close") } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = NexDeepSpace,
            title = { Text("Delete Account Data?", color = NexError) },
            text = { Text("This marks your profile deleted and permanently removes your private settings, bookmarks, and blocklists.", color = NexTextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        sessionViewModel.deleteAccount { onSignOut() }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NexError)
                ) { Text("Confirm Delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }

    if (legalDialogTitle != null) {
        PolicyInfoDialog(title = legalDialogTitle!!, onDismiss = { legalDialogTitle = null })
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = NexTextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    platformSettings: PlatformSettings,
    publicProfiles: List<UserProfile>,
    publicPosts: List<Post>,
    adminViewModel: AdminViewModel,
    onBack: () -> Unit
) {
    val reportsState by adminViewModel.reportsState.collectAsStateWithLifecycle()
    val logsState by adminViewModel.moderationLogsState.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var userSearch by remember { mutableStateOf("") }
    var reportActionTarget by remember { mutableStateOf<Pair<ContentReport, String>?>(null) }

    var allowRegistrations by remember(platformSettings.allowNewRegistrations) { mutableStateOf(platformSettings.allowNewRegistrations) }
    var aiStudioEnabled by remember(platformSettings.aiStudioEnabled) { mutableStateOf(platformSettings.aiStudioEnabled) }
    var maxUploadText by remember(platformSettings.maxUploadSizeKb) { mutableStateOf(platformSettings.maxUploadSizeKb.toString()) }
    var guidelines by remember(platformSettings.communityGuidelinesSummary) { mutableStateOf(platformSettings.communityGuidelinesSummary) }

    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NexTextPrimary)
                }
                Column {
                    Text("Admin Moderation Center", style = MaterialTheme.typography.headlineSmall, color = NexTextPrimary)
                    Text("Zero-trust governance & safety operations", style = MaterialTheme.typography.bodySmall, color = NexCyan)
                }
            }

            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = NexDeepSpace.copy(alpha = 0.7f),
                contentColor = NexCyan
            ) {
                listOf("Overview", "Users", "Reports", "AI & Config", "Audit").forEachIndexed { idx, label ->
                    Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(label) })
                }
            }

            when (selectedTab) {
                0 -> {
                    val reports = (reportsState as? UiState.Success)?.data.orEmpty()
                    val openReports = reports.count { it.status == "OPEN" }
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (reportsState is UiState.Error) {
                            GlassCard(highlightBorder = true) {
                                Text("Admin Verification Notice", style = MaterialTheme.typography.titleMedium, color = NexWarning)
                                Text(
                                    (reportsState as UiState.Error).message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NexTextSecondary
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassCard(modifier = Modifier.weight(1f)) {
                                Text("Public Creators", style = MaterialTheme.typography.labelMedium, color = NexTextSecondary)
                                Text(publicProfiles.size.toString(), style = MaterialTheme.typography.headlineMedium, color = NexCyan)
                            }
                            GlassCard(modifier = Modifier.weight(1f)) {
                                Text("Public Posts", style = MaterialTheme.typography.labelMedium, color = NexTextSecondary)
                                Text(publicPosts.size.toString(), style = MaterialTheme.typography.headlineMedium, color = NexElectricViolet)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassCard(modifier = Modifier.weight(1f)) {
                                Text("Open Reports", style = MaterialTheme.typography.labelMedium, color = NexTextSecondary)
                                Text(openReports.toString(), style = MaterialTheme.typography.headlineMedium, color = if (openReports > 0) NexRose else NexSuccess)
                            }
                            GlassCard(modifier = Modifier.weight(1f)) {
                                Text("AI Studio", style = MaterialTheme.typography.labelMedium, color = NexTextSecondary)
                                Text(if (platformSettings.aiStudioEnabled) "ONLINE" else "PAUSED", style = MaterialTheme.typography.headlineSmall, color = NexCyan)
                            }
                        }
                    }
                }
                1 -> {
                    val filtered = remember(publicProfiles, userSearch) {
                        publicProfiles.filter {
                            userSearch.isBlank() || it.username.contains(userSearch, ignoreCase = true) || it.fullName.contains(userSearch, ignoreCase = true)
                        }
                    }
                    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        OutlinedTextField(
                            value = userSearch,
                            onValueChange = { userSearch = it },
                            placeholder = { Text("Filter creators...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 84.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filtered, key = { it.userId }) { user ->
                                GlassCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${user.fullName} (@${user.username})", style = MaterialTheme.typography.titleSmall, color = NexTextPrimary)
                                            Text("Role: ${user.role} • Status: ${user.accountStatus}", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { adminViewModel.setAccountStatus(user.userId, "ACTIVE") }) { Text("Active") }
                                        OutlinedButton(onClick = { adminViewModel.setAccountStatus(user.userId, "RESTRICTED") }) { Text("Restrict") }
                                        OutlinedButton(
                                            onClick = { adminViewModel.setAccountStatus(user.userId, "SUSPENDED") },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NexError)
                                        ) { Text("Suspend") }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    when (val state = reportsState) {
                        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = NexCyan) }
                        is UiState.Error -> Box(Modifier.padding(16.dp)) { GlassCard { Text(state.message, color = NexError) } }
                        is UiState.Success -> {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (state.data.isEmpty()) {
                                    item {
                                        GlassCard {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NexSuccess)
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text("Moderation queue is clear", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                                        }
                                    }
                                } else {
                                    items(state.data, key = { it.id }) { report ->
                                        GlassCard {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                BadgePill(report.targetType, NexPurple)
                                                BadgePill(report.status, if (report.status == "OPEN") NexRose else NexSuccess)
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(report.reason, style = MaterialTheme.typography.titleSmall, color = NexTextPrimary)
                                            if (report.details.isNotBlank()) {
                                                Text(report.details, style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                                            }
                                            Text("Target ID: ${report.targetId}", style = MaterialTheme.typography.labelSmall, color = NexTextSecondary)
                                            if (report.status == "OPEN") {
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Button(onClick = { reportActionTarget = report to "RESOLVED" }) { Text("Resolve") }
                                                    OutlinedButton(onClick = { reportActionTarget = report to "DISMISSED" }) { Text("Dismiss") }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GlassCard {
                            Text("Platform & AI Controls", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                            Spacer(modifier = Modifier.height(8.dp))
                            SettingToggleRow("Allow New Registrations", "Permit new accounts to onboard", allowRegistrations) { allowRegistrations = it }
                            SettingToggleRow("Enable AI Studio", "Control platform-wide Gemini generation tools", aiStudioEnabled) { aiStudioEnabled = it }
                            OutlinedTextField(
                                value = maxUploadText,
                                onValueChange = { maxUploadText = it.filter { ch -> ch.isDigit() }.take(4) },
                                label = { Text("Max Media Payload (KB)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = guidelines,
                                onValueChange = { guidelines = it.take(500) },
                                label = { Text("Community Guidelines Summary") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    adminViewModel.savePlatformSettings(
                                        allowRegistrations = allowRegistrations,
                                        aiStudioEnabled = aiStudioEnabled,
                                        maxUploadSizeKb = maxUploadText.toLongOrNull()?.coerceIn(50L, 1000L) ?: 200L,
                                        guidelinesSummary = guidelines
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Save Platform Configuration") }
                        }
                    }
                }
                4 -> {
                    when (val state = logsState) {
                        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = NexCyan) }
                        is UiState.Error -> Box(Modifier.padding(16.dp)) { GlassCard { Text(state.message, color = NexError) } }
                        is UiState.Success -> {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(state.data, key = { it.id }) { log ->
                                    GlassCard {
                                        BadgePill(log.action, NexCyan)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("${log.targetType}: ${log.targetId}", style = MaterialTheme.typography.titleSmall, color = NexTextPrimary)
                                        if (log.notes.isNotBlank()) {
                                            Text(log.notes, style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (reportActionTarget != null) {
        val (report, nextStatus) = reportActionTarget!!
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reportActionTarget = null },
            containerColor = NexDeepSpace,
            title = { Text("Mark Report $nextStatus", color = NexTextPrimary) },
            text = {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text("Resolution Note") },
                    minLines = 2
                )
            },
            confirmButton = {
                Button(onClick = {
                    adminViewModel.resolveReport(report.id, nextStatus, note.ifBlank { "Reviewed by moderator" })
                    reportActionTarget = null
                }) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { reportActionTarget = null }) { Text("Cancel") } }
        )
    }
}
