package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.model.AppNotification
import com.example.data.model.BookmarkCollection
import com.example.data.model.BookmarkItem
import com.example.data.model.Community
import com.example.data.model.NexVerseConstants
import com.example.data.model.Post
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.BadgePill
import com.example.ui.components.GlassCard
import com.example.ui.components.UserAvatar
import com.example.ui.theme.NexCyan
import com.example.ui.theme.NexDeepSpace
import com.example.ui.theme.NexError
import com.example.ui.theme.NexPurple
import com.example.ui.theme.NexRose
import com.example.ui.theme.NexSuccess
import com.example.ui.theme.NexTextPrimary
import com.example.ui.theme.NexTextSecondary
import com.example.ui.viewmodel.FeedAndSocialViewModel
import com.example.ui.viewmodel.SessionViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CommunitiesScreen(
    currentProfile: UserProfile,
    allPosts: List<Post>,
    feedViewModel: FeedAndSocialViewModel,
    sessionViewModel: SessionViewModel
) {
    val communitiesState by feedViewModel.communitiesState.collectAsStateWithLifecycle()
    val membersState by feedViewModel.communityMembersState.collectAsStateWithLifecycle()

    var selectedCategory by remember { mutableStateOf("All") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var activeCommunity by remember { mutableStateOf<Community?>(null) }
    var reportCommunityTarget by remember { mutableStateOf<Community?>(null) }

    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Communities", style = MaterialTheme.typography.headlineMedium, color = NexTextPrimary)
                    Text("Interest-based moderated creator hubs", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                }
                Button(onClick = { showCreateDialog = true }, modifier = Modifier.testTag("create_community_btn")) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Create")
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(selected = selectedCategory == "All", onClick = { selectedCategory = "All" }, label = { Text("All") })
                }
                items(NexVerseConstants.COMMUNITY_CATEGORIES) { cat ->
                    FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat) })
                }
            }

            when (val state = communitiesState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = NexCyan) }
                is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp)) { GlassCard { Text(state.message, color = NexError) } }
                is UiState.Success -> {
                    val filtered = remember(state.data, selectedCategory) {
                        if (selectedCategory == "All") state.data else state.data.filter { it.category == selectedCategory }
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (filtered.isEmpty()) {
                            item {
                                GlassCard {
                                    Icon(Icons.Default.Groups, contentDescription = null, tint = NexCyan)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("No communities in this category yet", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                                    Text("Launch the first community for your craft or interest.", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                                }
                            }
                        } else {
                            items(filtered, key = { it.id }) { comm ->
                                GlassCard(onClick = {
                                    feedViewModel.selectCommunity(comm.id)
                                    activeCommunity = comm
                                }) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BadgePill(comm.category, NexPurple)
                                        if (comm.requiresApproval) BadgePill("APPROVAL REQUIRED", NexCyan)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(comm.name, style = MaterialTheme.typography.titleLarge, color = NexTextPrimary)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(comm.description, style = MaterialTheme.typography.bodyMedium, color = NexTextSecondary)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("${comm.membersCount} members • ${comm.postsCount} posts", style = MaterialTheme.typography.labelMedium, color = NexCyan)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(NexVerseConstants.COMMUNITY_CATEGORIES.first()) }
        var rules by remember { mutableStateOf("1. Be respectful. 2. Label AI creations clearly.") }
        var requiresApproval by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = NexDeepSpace,
            title = { Text("Create Community", color = NexTextPrimary) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Community Name") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, minLines = 2)
                    OutlinedTextField(value = rules, onValueChange = { rules = it }, label = { Text("Community Rules") }, minLines = 2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NexVerseConstants.COMMUNITY_CATEGORIES.forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Require membership approval", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                        Switch(checked = requiresApproval, onCheckedChange = { requiresApproval = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        feedViewModel.createCommunity(name, desc, category, rules, requiresApproval, currentProfile.username)
                        showCreateDialog = false
                    },
                    enabled = name.trim().length >= 2
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (activeCommunity != null) {
        val comm = activeCommunity!!
        val members = (membersState as? UiState.Success)?.data.orEmpty()
        val myMembership = members.firstOrNull { it.userId == currentProfile.userId }
        val isOwnerOrMod = comm.ownerId == currentProfile.userId || myMembership?.role == "MODERATOR"
        val communityPosts = remember(allPosts, comm.id) { allPosts.filter { it.communityId == comm.id } }

        ModalBottomSheet(
            onDismissRequest = {
                activeCommunity = null
                feedViewModel.selectCommunity(null)
            },
            containerColor = NexDeepSpace
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        BadgePill(comm.category, NexPurple)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(comm.name, style = MaterialTheme.typography.headlineMedium, color = NexTextPrimary)
                    }
                    IconButton(onClick = { reportCommunityTarget = comm }) {
                        Icon(Icons.Default.Flag, contentDescription = "Report community", tint = NexRose)
                    }
                }
                Text(comm.description, style = MaterialTheme.typography.bodyMedium, color = NexTextSecondary)
                GlassCard {
                    Text("Rules", style = MaterialTheme.typography.titleSmall, color = NexTextPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(comm.rulesText, style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                }
                Button(
                    onClick = {
                        feedViewModel.joinOrLeaveCommunity(comm, currentProfile.username, myMembership != null)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        when {
                            myMembership == null -> if (comm.requiresApproval) "Request to Join" else "Join Community"
                            myMembership.status == "PENDING" -> "Pending Approval (Tap to Cancel)"
                            else -> "Leave Community"
                        }
                    )
                }

                Text("Members (${members.size})", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                members.forEach { m ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("@${m.username} • ${m.role} (${m.status})", style = MaterialTheme.typography.bodySmall, color = NexTextPrimary)
                        if (isOwnerOrMod && m.userId != currentProfile.userId) {
                            Row {
                                if (m.status == "PENDING") {
                                    TextButton(onClick = { feedViewModel.approveOrPromoteMember(comm.id, m.userId, "MEMBER", "APPROVED") }) {
                                        Text("Approve", color = NexSuccess)
                                    }
                                } else if (m.role == "MEMBER") {
                                    TextButton(onClick = { feedViewModel.approveOrPromoteMember(comm.id, m.userId, "MODERATOR", "APPROVED") }) {
                                        Text("Make Mod", color = NexCyan)
                                    }
                                }
                            }
                        }
                    }
                }

                Text("Community Feed (${communityPosts.size})", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                if (communityPosts.isEmpty()) {
                    Text("No posts in this community yet. Select this community when creating a post!", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                } else {
                    communityPosts.forEach { post ->
                        GlassCard {
                            Text("@${post.authorUsername}", style = MaterialTheme.typography.titleSmall, color = NexCyan)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(post.caption, style = MaterialTheme.typography.bodyMedium, color = NexTextPrimary)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (reportCommunityTarget != null) {
        ReportDialog(
            targetLabel = reportCommunityTarget!!.name,
            onDismiss = { reportCommunityTarget = null },
            onSubmit = { reason, details ->
                sessionViewModel.submitReport("COMMUNITY", reportCommunityTarget!!.id, reason, details)
                reportCommunityTarget = null
            }
        )
    }
}

@Composable
fun MessagesScreen(
    currentProfile: UserProfile,
    creators: List<UserProfile>,
    followingIds: Set<String>,
    blockedUserIds: Set<String>,
    feedViewModel: FeedAndSocialViewModel,
    sessionViewModel: SessionViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val conversationsState by feedViewModel.conversationsState.collectAsStateWithLifecycle()
    val activeConversationId by feedViewModel.activeConversationId.collectAsStateWithLifecycle()
    val messagesState by feedViewModel.messagesState.collectAsStateWithLifecycle()

    var showNewChatDialog by remember { mutableStateOf(false) }
    var messageText by remember { mutableStateOf("") }
    var pendingImageBase64 by remember { mutableStateOf<String?>(null) }
    var reportConversationId by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                sessionViewModel.encodeUriToBase64(context, uri).onSuccess { pendingImageBase64 = it }
            }
        }
    }

    val conversations = (conversationsState as? UiState.Success)?.data.orEmpty()
    val activeConv = conversations.firstOrNull { it.id == activeConversationId }

    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxSize().padding(bottom = 84.dp)) {
            if (activeConv == null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Messages", style = MaterialTheme.typography.headlineMedium, color = NexTextPrimary)
                        Text("Server-enforced private 1-to-1 conversations", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                    }
                    Button(onClick = { showNewChatDialog = true }, modifier = Modifier.testTag("new_dm_btn")) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Chat")
                    }
                }

                if (currentProfile.minorAccount) {
                    GlassCard(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = NexCyan)
                            Text("Age-safe messaging active: only followed creators can start chats.", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                        }
                    }
                }

                when (val state = conversationsState) {
                    is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = NexCyan) }
                    is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp)) { GlassCard { Text(state.message, color = NexError) } }
                    is UiState.Success -> {
                        if (state.data.isEmpty()) {
                            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                                GlassCard {
                                    Text("No conversations yet", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                                    Text("Connect with an approved creator via 'New Chat'. Unsolicited DMs are disabled by default.", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                                }
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(state.data, key = { it.id }) { conv ->
                                    val otherName = conv.participantNames.firstOrNull {
                                        !it.equals(currentProfile.fullName, ignoreCase = true)
                                    } ?: "Creator"
                                    GlassCard(onClick = { feedViewModel.selectConversation(conv.id) }) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            UserAvatar(name = otherName, size = 44.dp)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(otherName, style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                                                Text(
                                                    conv.lastMessage.ifBlank { "Tap to send a message" },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = NexTextSecondary,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val otherUid = activeConv.participantUids.firstOrNull { it != currentProfile.userId }.orEmpty()
                val otherName = activeConv.participantNames.firstOrNull {
                    !it.equals(currentProfile.fullName, ignoreCase = true)
                } ?: "Creator"

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { feedViewModel.selectConversation(null) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to inbox", tint = NexTextPrimary)
                        }
                        UserAvatar(name = otherName, size = 34.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(otherName, style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                    }
                    Row {
                        IconButton(onClick = {
                            if (otherUid.isNotBlank()) {
                                sessionViewModel.blockUser(otherUid, otherName)
                                feedViewModel.selectConversation(null)
                            }
                        }) {
                            Icon(Icons.Default.Block, contentDescription = "Block user", tint = NexTextSecondary)
                        }
                        IconButton(onClick = { reportConversationId = activeConv.id }) {
                            Icon(Icons.Default.Flag, contentDescription = "Report conversation", tint = NexRose)
                        }
                    }
                }

                val messages = (messagesState as? UiState.Success)?.data.orEmpty()
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        val isMe = msg.senderId == currentProfile.userId
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isMe) NexPurple.copy(alpha = 0.28f) else NexDeepSpace,
                                modifier = Modifier.widthIn(max = 280.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    val img = remember(msg.imageBase64) { ImageEncodingUtils.decodeBase64ToBitmap(msg.imageBase64) }
                                    if (img != null && !msg.deleted) {
                                        Image(
                                            bitmap = img.asImageBitmap(),
                                            contentDescription = "Shared image",
                                            modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(10.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (msg.deleted) NexTextSecondary else NexTextPrimary
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (isMe && !msg.deleted) {
                                            IconButton(
                                                onClick = { feedViewModel.deleteMessage(activeConv.id, msg.id) },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete message", tint = NexTextSecondary, modifier = Modifier.size(14.dp))
                                            }
                                        }
                                        Icon(Icons.Default.DoneAll, contentDescription = "Sent", tint = NexCyan, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Attach image", tint = if (pendingImageBase64 != null) NexCyan else NexTextSecondary)
                    }
                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it.take(2000) },
                        placeholder = { Text("Write a safe message...") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    IconButton(onClick = {
                        if (messageText.isNotBlank() || pendingImageBase64 != null) {
                            feedViewModel.sendMessage(
                                conversation = activeConv,
                                text = messageText,
                                imageBase64 = pendingImageBase64,
                                senderName = currentProfile.fullName.ifBlank { currentProfile.username }
                            )
                            messageText = ""
                            pendingImageBase64 = null
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message", tint = NexCyan)
                    }
                }
            }
        }
    }

    if (showNewChatDialog) {
        val eligible = creators.filter {
            it.userId != currentProfile.userId && it.userId !in blockedUserIds
        }
        AlertDialog(
            onDismissRequest = { showNewChatDialog = false },
            containerColor = NexDeepSpace,
            title = { Text("Start Approved Chat", color = NexTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (eligible.isEmpty()) {
                        Text("No public creators available yet.", color = NexTextSecondary)
                    } else {
                        eligible.take(10).forEach { target ->
                            TextButton(
                                onClick = {
                                    feedViewModel.startConversation(
                                        myProfile = currentProfile,
                                        targetProfile = target,
                                        isFollowingTarget = target.userId in followingIds
                                    )
                                    showNewChatDialog = false
                                }
                            ) {
                                Text("${target.fullName} (@${target.username})", color = NexTextPrimary)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showNewChatDialog = false }) { Text("Close") } }
        )
    }

    if (reportConversationId != null) {
        ReportDialog(
            targetLabel = "Conversation",
            onDismiss = { reportConversationId = null },
            onSubmit = { reason, details ->
                sessionViewModel.submitReport("CONVERSATION", reportConversationId!!, reason, details)
                reportConversationId = null
            }
        )
    }
}

@Composable
fun NotificationsScreen(
    notificationsState: UiState<List<AppNotification>>,
    sessionViewModel: SessionViewModel
) {
    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxSize()) {
            val itemsList = (notificationsState as? UiState.Success)?.data.orEmpty()
            val unreadIds = remember(itemsList) { itemsList.filter { !it.read }.map { it.id } }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Notifications", style = MaterialTheme.typography.headlineMedium, color = NexTextPrimary)
                    Text("${unreadIds.size} unread updates", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                }
                if (unreadIds.isNotEmpty()) {
                    TextButton(onClick = { sessionViewModel.markAllNotificationsRead(unreadIds) }) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NexCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Mark all read", color = NexCyan)
                    }
                }
            }

            when (notificationsState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = NexCyan) }
                is UiState.Error -> Box(Modifier.padding(16.dp)) { GlassCard { Text(notificationsState.message, color = NexError) } }
                is UiState.Success -> {
                    if (itemsList.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            GlassCard {
                                Icon(Icons.Default.Notifications, contentDescription = null, tint = NexCyan)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("All caught up", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                                Text("Follows, likes, comments, messages, and AI completions appear here.", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(itemsList, key = { it.id }) { notif ->
                                GlassCard(
                                    highlightBorder = !notif.read,
                                    onClick = { if (!notif.read) sessionViewModel.markNotificationRead(notif.id) }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            if (!notif.read) {
                                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(NexCyan))
                                                Spacer(modifier = Modifier.width(8.dp))
                                            }
                                            Column {
                                                BadgePill(notif.type, NexPurple)
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(notif.message, style = MaterialTheme.typography.bodyMedium, color = NexTextPrimary)
                                            }
                                        }
                                        if (!notif.read) {
                                            Text("Tap", style = MaterialTheme.typography.labelSmall, color = NexCyan)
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
}

@Composable
fun BookmarksScreen(
    collections: List<BookmarkCollection>,
    bookmarks: List<BookmarkItem>,
    sessionViewModel: SessionViewModel
) {
    var search by remember { mutableStateOf("") }
    var selectedCollectionId by remember { mutableStateOf("ALL") }
    var showCreateCollection by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<BookmarkCollection?>(null) }

    val filtered = remember(bookmarks, search, selectedCollectionId) {
        bookmarks.filter { item ->
            val matchCol = selectedCollectionId == "ALL" || item.collectionId == selectedCollectionId
            val matchSearch = search.isBlank() ||
                item.captionSnapshot.contains(search, ignoreCase = true) ||
                item.authorSnapshot.contains(search, ignoreCase = true)
            matchCol && matchSearch
        }
    }

    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Private Bookmarks", style = MaterialTheme.typography.headlineMedium, color = NexTextPrimary)
                    Text("Strictly private saved posts & collections", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                }
                OutlinedButton(onClick = { showCreateCollection = true }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Collection")
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search saved posts...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(selected = selectedCollectionId == "ALL", onClick = { selectedCollectionId = "ALL" }, label = { Text("All (${bookmarks.size})") })
                }
                items(collections, key = { it.id }) { col ->
                    FilterChip(
                        selected = selectedCollectionId == col.id,
                        onClick = { selectedCollectionId = col.id },
                        label = { Text(col.name) },
                        trailingIcon = {
                            IconButton(onClick = { renameTarget = col }, modifier = Modifier.size(18.dp)) {
                                Icon(Icons.Default.Edit, contentDescription = "Rename collection", modifier = Modifier.size(14.dp))
                            }
                        }
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filtered.isEmpty()) {
                    item {
                        GlassCard {
                            Text("No saved posts found", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                            Text("Tap the bookmark icon on any feed post to save it privately here.", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { bm ->
                        GlassCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bm.authorSnapshot, style = MaterialTheme.typography.titleSmall, color = NexCyan)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(bm.captionSnapshot, style = MaterialTheme.typography.bodyMedium, color = NexTextPrimary)
                                }
                                IconButton(onClick = { sessionViewModel.removeBookmark(bm.postId) }) {
                                    Icon(Icons.Default.BookmarkRemove, contentDescription = "Remove bookmark", tint = NexRose)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateCollection) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateCollection = false },
            containerColor = NexDeepSpace,
            title = { Text("New Private Collection", color = NexTextPrimary) },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Collection Name") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    sessionViewModel.createCollection(name)
                    showCreateCollection = false
                }, enabled = name.isNotBlank()) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateCollection = false }) { Text("Cancel") } }
        )
    }

    if (renameTarget != null) {
        val col = renameTarget!!
        var newName by remember { mutableStateOf(col.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = NexDeepSpace,
            title = { Text("Manage Collection", color = NexTextPrimary) },
            text = { OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Collection Name") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    sessionViewModel.renameCollection(col.id, newName)
                    renameTarget = null
                }, enabled = newName.isNotBlank()) { Text("Rename") }
            },
            dismissButton = {
                TextButton(onClick = {
                    sessionViewModel.deleteCollection(col.id)
                    if (selectedCollectionId == col.id) selectedCollectionId = "ALL"
                    renameTarget = null
                }) { Text("Delete", color = NexError) }
            }
        )
    }
}
