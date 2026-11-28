package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.AiCharacter
import com.example.data.model.Community
import com.example.data.model.FollowRecord
import com.example.data.model.NexVerseConstants
import com.example.data.model.Post
import com.example.data.model.SafetyValidator
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.BadgePill
import com.example.ui.components.GlassCard
import com.example.ui.components.UserAvatar
import com.example.ui.theme.NexBorderSubtle
import com.example.ui.theme.NexCyan
import com.example.ui.theme.NexDeepSpace
import com.example.ui.theme.NexElectricViolet
import com.example.ui.theme.NexError
import com.example.ui.theme.NexPurple
import com.example.ui.theme.NexRose
import com.example.ui.theme.NexTextPrimary
import com.example.ui.theme.NexTextSecondary
import com.example.ui.viewmodel.AiStudioAndCharactersViewModel
import com.example.ui.viewmodel.SessionViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiCharactersScreen(
    currentProfile: UserProfile,
    following: List<FollowRecord>,
    aiViewModel: AiStudioAndCharactersViewModel,
    sessionViewModel: SessionViewModel
) {
    val publicCharsState by aiViewModel.publicCharactersState.collectAsStateWithLifecycle()
    val chatHistory by aiViewModel.characterChatHistory.collectAsStateWithLifecycle()
    val isBusy by aiViewModel.isCharacterBusy.collectAsStateWithLifecycle()
    val statusBanner by aiViewModel.statusBanner.collectAsStateWithLifecycle()

    var selectedCategory by remember { mutableStateOf("ALL") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var activeCharacter by remember { mutableStateOf<AiCharacter?>(null) }
    var reportCharacterTarget by remember { mutableStateOf<AiCharacter?>(null) }

    val followingIds = remember(following) { following.map { it.targetId }.toSet() }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI Characters", style = MaterialTheme.typography.headlineMedium, color = NexTextPrimary)
                    Text("Visibly labeled fictional AI personalities", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                }
                Button(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("create_ai_character_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New AI")
                }
            }

            if (statusBanner != null) {
                GlassCard(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    highlightBorder = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(statusBanner.orEmpty(), style = MaterialTheme.typography.bodySmall, color = NexCyan, modifier = Modifier.weight(1f))
                        TextButton(onClick = { aiViewModel.clearStatusBanner() }) { Text("OK") }
                    }
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(selected = selectedCategory == "ALL", onClick = { selectedCategory = "ALL" }, label = { Text("All") })
                }
                items(NexVerseConstants.AI_CHARACTER_CATEGORIES) { (key, label) ->
                    FilterChip(selected = selectedCategory == key, onClick = { selectedCategory = key }, label = { Text(label) })
                }
            }

            when (val state = publicCharsState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = NexCyan) }
                is UiState.Error -> Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                    GlassCard { Text(state.message, color = NexError) }
                }
                is UiState.Success -> {
                    val filtered = remember(state.data, selectedCategory) {
                        if (selectedCategory == "ALL") state.data else state.data.filter { it.category == selectedCategory }
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Featured Showcase Card
                        item {
                            GlassCard(highlightBorder = true) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_ai_character_nova),
                                        contentDescription = "AI Character Safety Policy",
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .border(1.5.dp, NexCyan, CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        BadgePill("TRANSPARENCY & SAFETY", NexCyan, Icons.Default.SmartToy)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            "AI characters never pretend to be human, never fabricate engagement, and require owner approval to publish.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = NexTextSecondary
                                        )
                                    }
                                }
                            }
                        }

                        if (filtered.isEmpty()) {
                            item {
                                GlassCard {
                                    Text("No AI characters in this category yet", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("Tap 'New AI' to design a fictional storyteller, educator, or digital artist.", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                                }
                            }
                        } else {
                            items(filtered, key = { it.id }) { character ->
                                val isFollowed = character.id in followingIds
                                GlassCard(onClick = { activeCharacter = character }) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        UserAvatar(
                                            name = character.name,
                                            avatarBase64 = character.avatarBase64,
                                            size = 48.dp,
                                            isAiCharacter = true
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(character.name, style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                                                BadgePill("AI ACCOUNT", NexCyan)
                                            }
                                            Text("@${character.username} • ${character.language}", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                                        }
                                        TextButton(onClick = { sessionViewModel.toggleFollow(character.id, "AI_CHARACTER") }) {
                                            Text(if (isFollowed) "Following" else "Follow", color = NexCyan)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(character.bio, style = MaterialTheme.typography.bodyMedium, color = NexTextPrimary)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        BadgePill(character.category.replace("_", " "), NexElectricViolet)
                                        if (character.ownerId == currentProfile.userId) {
                                            BadgePill("YOUR AI", NexPurple)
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

    if (showCreateDialog) {
        CreateAiCharacterDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, handle, bio, personality, category, language, interests, autoPublish ->
                aiViewModel.createAiCharacter(name, handle, bio, personality, category, language, interests, autoPublish)
                showCreateDialog = false
            }
        )
    }

    if (activeCharacter != null) {
        val character = activeCharacter!!
        val turns = chatHistory[character.id].orEmpty()
        var chatInput by remember { mutableStateOf("") }
        var topicHint by remember { mutableStateOf("") }
        val isOwner = character.ownerId == currentProfile.userId

        ModalBottomSheet(
            onDismissRequest = { activeCharacter = null },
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
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        UserAvatar(name = character.name, avatarBase64 = character.avatarBase64, size = 48.dp, isAiCharacter = true)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(character.name, style = MaterialTheme.typography.titleLarge, color = NexTextPrimary)
                                BadgePill("AI CHARACTER", NexCyan)
                            }
                            Text("@${character.username} • ${character.followersCount} followers", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                        }
                    }
                    IconButton(onClick = { reportCharacterTarget = character }) {
                        Icon(Icons.Default.Flag, contentDescription = "Report AI character", tint = NexRose)
                    }
                }

                Text("Personality: ${character.personality}", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)

                if (isOwner) {
                    GlassCard(highlightBorder = true) {
                        Text("Owner-Approved Publishing", style = MaterialTheme.typography.titleSmall, color = NexTextPrimary)
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = topicHint,
                            onValueChange = { topicHint = it },
                            label = { Text("Topic for AI character's next post") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                aiViewModel.generateAndPublishCharacterPost(currentProfile, character, topicHint)
                                topicHint = ""
                            },
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Approve & Publish Post as ${character.name}")
                        }
                    }
                }

                Text("Safe Creative Chat", style = MaterialTheme.typography.titleSmall, color = NexTextPrimary)
                if (turns.isEmpty()) {
                    Text(
                        "Ask ${character.name} about creative ideas, design, or storytelling. Romantic/NSFW prompts are blocked.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NexTextSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        turns.forEach { turn ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (turn.fromUser) NexPurple.copy(alpha = 0.2f) else NexBorderSubtle,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = (if (turn.fromUser) "You: " else "${character.name} (AI): ") + turn.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NexTextPrimary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = chatInput,
                        onValueChange = { chatInput = it },
                        placeholder = { Text("Ask ${character.name}...") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (chatInput.isNotBlank() && !isBusy) {
                                aiViewModel.sendCharacterChat(character, chatInput, currentProfile.minorAccount)
                                chatInput = ""
                            }
                        }
                    ) {
                        if (isBusy) CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        else Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = NexCyan)
                    }
                }
            }
        }
    }

    if (reportCharacterTarget != null) {
        ReportDialog(
            targetLabel = "AI Character @${reportCharacterTarget!!.username}",
            onDismiss = { reportCharacterTarget = null },
            onSubmit = { reason, details ->
                sessionViewModel.submitReport("AI_CHARACTER", reportCharacterTarget!!.id, reason, details)
                reportCharacterTarget = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateAiCharacterDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String, String, String, List<String>, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var personality by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("DIGITAL_ARTIST") }
    var language by remember { mutableStateOf("English") }
    var autoPublish by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NexDeepSpace,
        title = { Text("Create AI Character", color = NexTextPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Character Name") }, singleLine = true)
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = SafetyValidator.sanitizeUsername(it) },
                    label = { Text("Handle") },
                    prefix = { Text("@") },
                    singleLine = true
                )
                OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Public Bio") }, minLines = 2)
                OutlinedTextField(value = personality, onValueChange = { personality = it }, label = { Text("Personality & Creative Voice") }, minLines = 2)
                OutlinedTextField(value = language, onValueChange = { language = it }, label = { Text("Language") }, singleLine = true)
                Text("Category", style = MaterialTheme.typography.labelLarge, color = NexTextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NexVerseConstants.AI_CHARACTER_CATEGORIES.forEach { (key, label) ->
                        FilterChip(selected = category == key, onClick = { category = key }, label = { Text(label) })
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Owner-approved auto publishing", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                    Switch(checked = autoPublish, onCheckedChange = { autoPublish = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, username, bio, personality, category, language, listOf(category), autoPublish) },
                enabled = name.isNotBlank() && username.length >= 3
            ) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    currentProfile: UserProfile,
    posts: List<Post>,
    creators: List<UserProfile>,
    communities: List<Community>,
    aiCharacters: List<AiCharacter>,
    followingIds: Set<String>,
    sessionViewModel: SessionViewModel,
    onOpenProfile: (String) -> Unit,
    onOpenCommunities: () -> Unit,
    onOpenCharacters: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var showTuneInterests by remember { mutableStateOf(false) }

    val categories = listOf("All", "Trending", "AI Artwork", "Technology", "Gaming", "Photography", "Design", "Education", "Entertainment")

    val filteredPosts = remember(posts, searchQuery, selectedCategory) {
        posts.filter { post ->
            val matchesQuery = searchQuery.isBlank() ||
                post.caption.contains(searchQuery, ignoreCase = true) ||
                post.authorUsername.contains(searchQuery, ignoreCase = true) ||
                post.hashtags.any { it.contains(searchQuery, ignoreCase = true) }
            val matchesCat = when (selectedCategory) {
                "All", "Trending" -> true
                "AI Artwork" -> post.aiGenerated
                else -> post.caption.contains(selectedCategory, ignoreCase = true) ||
                    post.hashtags.any { it.contains(selectedCategory, ignoreCase = true) }
            }
            matchesQuery && matchesCat
        }.sortedByDescending { it.likesCount + it.commentsCount * 2 }
    }

    val filteredCreators = remember(creators, searchQuery) {
        creators.filter {
            it.userId != currentProfile.userId && (
                searchQuery.isBlank() ||
                    it.username.contains(searchQuery, ignoreCase = true) ||
                    it.fullName.contains(searchQuery, ignoreCase = true)
                )
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search @creators, #hashtags, topics...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("explore_search_input")
                )
                IconButton(onClick = { showTuneInterests = true }) {
                    Icon(Icons.Default.Tune, contentDescription = "Adjust discovery interests", tint = NexCyan)
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Popular Creators
                item {
                    Text("Popular Creators", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (filteredCreators.isEmpty()) {
                        GlassCard {
                            Text("No matching creators found.", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(filteredCreators.take(10), key = { it.userId }) { creator ->
                                val isFollowing = creator.userId in followingIds
                                GlassCard(
                                    modifier = Modifier.width(170.dp),
                                    onClick = { onOpenProfile(creator.userId) }
                                ) {
                                    UserAvatar(name = creator.fullName, avatarBase64 = creator.avatarBase64, size = 44.dp, verified = creator.verified)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(creator.fullName, style = MaterialTheme.typography.titleSmall, color = NexTextPrimary, maxLines = 1)
                                    Text("@${creator.username}", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary, maxLines = 1)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedButton(
                                        onClick = { sessionViewModel.toggleFollow(creator.userId, "USER") },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(if (isFollowing) "Following" else "Follow")
                                    }
                                }
                            }
                        }
                    }
                }

                // AI Characters Quick Strip
                if (aiCharacters.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Featured AI Characters", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                            TextButton(onClick = onOpenCharacters) { Text("See All", color = NexCyan) }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(aiCharacters.take(6), key = { it.id }) { ch ->
                                GlassCard(modifier = Modifier.width(170.dp), onClick = onOpenCharacters) {
                                    BadgePill("AI ACCOUNT", NexCyan)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(ch.name, style = MaterialTheme.typography.titleSmall, color = NexTextPrimary)
                                    Text("@${ch.username}", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                                }
                            }
                        }
                    }
                }

                // Communities Quick Strip
                if (communities.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Communities", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                            TextButton(onClick = onOpenCommunities) { Text("Browse", color = NexCyan) }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(communities.take(6), key = { it.id }) { comm ->
                                GlassCard(modifier = Modifier.width(190.dp), onClick = onOpenCommunities) {
                                    BadgePill(comm.category, NexPurple)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(comm.name, style = MaterialTheme.typography.titleSmall, color = NexTextPrimary, maxLines = 1)
                                    Text("${comm.membersCount} members", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                                }
                            }
                        }
                    }
                }

                // Trending / Filtered Posts
                item {
                    Text(
                        text = if (searchQuery.isBlank()) "Trending & Recommended Posts" else "Search Results (${filteredPosts.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = NexTextPrimary
                    )
                }

                if (filteredPosts.isEmpty()) {
                    item {
                        GlassCard {
                            Icon(Icons.Default.Explore, contentDescription = null, tint = NexCyan)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("No posts match \"$searchQuery\".", style = MaterialTheme.typography.bodyMedium, color = NexTextSecondary)
                        }
                    }
                } else {
                    items(filteredPosts, key = { it.id }) { post ->
                        GlassCard(onClick = { onOpenProfile(post.userId) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("@${post.authorUsername}", style = MaterialTheme.typography.titleSmall, color = NexCyan)
                                if (post.aiGenerated) BadgePill("AI-GENERATED", NexElectricViolet)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(post.caption, style = MaterialTheme.typography.bodyMedium, color = NexTextPrimary, maxLines = 4)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("${post.likesCount} likes • ${post.commentsCount} comments", style = MaterialTheme.typography.labelSmall, color = NexTextSecondary)
                        }
                    }
                }
            }
        }
    }

    if (showTuneInterests) {
        val edited = remember(currentProfile.interests) {
            mutableStateListOf<String>().apply { addAll(currentProfile.interests) }
        }
        AlertDialog(
            onDismissRequest = { showTuneInterests = false },
            containerColor = NexDeepSpace,
            title = { Text("Tune Discovery Interests", color = NexTextPrimary) },
            text = {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    NexVerseConstants.INTEREST_TOPICS.forEach { topic ->
                        val sel = topic in edited
                        FilterChip(
                            selected = sel,
                            onClick = { if (sel) edited.remove(topic) else if (edited.size < 10) edited.add(topic) },
                            label = { Text(topic) }
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    sessionViewModel.updateProfile(
                        fullName = currentProfile.fullName,
                        username = currentProfile.username,
                        bio = currentProfile.bio,
                        website = currentProfile.website,
                        interests = edited.toList(),
                        privateProfile = currentProfile.privateProfile,
                        avatarBase64 = currentProfile.avatarBase64.takeIf { it.isNotBlank() }
                    )
                    showTuneInterests = false
                }) { Text("Save Interests") }
            },
            dismissButton = {
                TextButton(onClick = {
                    edited.clear()
                }) { Text("Reset") }
            }
        )
    }
}
