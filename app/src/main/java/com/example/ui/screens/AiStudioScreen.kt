package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VideoCameraBack
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.firebase.ImageEncodingUtils
import com.example.data.model.NexVerseConstants
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.BadgePill
import com.example.ui.components.GlassCard
import com.example.ui.components.Interactive3DOrbitalPreview
import com.example.ui.theme.NexBorderSubtle
import com.example.ui.theme.NexCyan
import com.example.ui.theme.NexElectricViolet
import com.example.ui.theme.NexError
import com.example.ui.theme.NexPurple
import com.example.ui.theme.NexSuccess
import com.example.ui.theme.NexTextPrimary
import com.example.ui.theme.NexTextSecondary
import com.example.ui.viewmodel.AiStudioAndCharactersViewModel
import com.example.ui.viewmodel.AiStudioTaskState
import com.example.ui.viewmodel.FeedAndSocialViewModel
import com.example.ui.viewmodel.SessionViewModel
import kotlinx.coroutines.launch

private data class StudioTab(val label: String, val icon: ImageVector)

@Composable
fun AiStudioScreen(
    currentProfile: UserProfile,
    aiStudioEnabled: Boolean,
    aiViewModel: AiStudioAndCharactersViewModel,
    feedViewModel: FeedAndSocialViewModel,
    sessionViewModel: SessionViewModel,
    onNavigateToFeed: () -> Unit
) {
    val tabs = remember {
        listOf(
            StudioTab("Image", Icons.Default.Brush),
            StudioTab("Writer", Icons.Default.EditNote),
            StudioTab("Enhancer", Icons.Default.Tune),
            StudioTab("Avatar", Icons.Default.Face),
            StudioTab("Video", Icons.Default.VideoCameraBack),
            StudioTab("3D", Icons.Default.ViewInAr),
            StudioTab("History", Icons.Default.History)
        )
    }
    var selectedTab by remember { mutableIntStateOf(0) }
    val statusBanner by aiViewModel.statusBanner.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 96.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Studio Header Banner
            GlassCard(highlightBorder = true) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ai_studio_banner),
                        contentDescription = "NEXVERSE AI Studio banner",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp)
                    ) {
                        BadgePill("FIREBASE AI LOGIC • APP CHECK SECURED", NexCyan, Icons.Default.AutoAwesome)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("NEXVERSE AI Studio", style = MaterialTheme.typography.headlineMedium, color = NexTextPrimary)
                    }
                }
            }

            if (!aiStudioEnabled) {
                GlassCard {
                    Text("AI Studio is currently paused by platform administrators.", color = NexError)
                }
                return@Column
            }

            if (statusBanner != null) {
                GlassCard(highlightBorder = true) {
                    Text(statusBanner.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = NexSuccess)
                }
            }

            // Tool selector rail
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                itemsIndexed(tabs) { idx, tab ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(tab.label) },
                        leadingIcon = { Icon(tab.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("studio_tab_${tab.label.lowercase()}")
                    )
                }
            }

            when (selectedTab) {
                0 -> ImageGeneratorTool(currentProfile, aiViewModel, onNavigateToFeed)
                1 -> WritingAssistantTool(currentProfile, aiViewModel, feedViewModel, onNavigateToFeed)
                2 -> ContentEnhancerTool(aiViewModel)
                3 -> AvatarStudioTool(currentProfile, aiViewModel, sessionViewModel)
                4 -> VideoStudioTool(aiViewModel)
                5 -> Model3DStudioTool(currentProfile, aiViewModel, onNavigateToFeed)
                6 -> AiGenerationHistoryTool(aiViewModel)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImageGeneratorTool(
    currentProfile: UserProfile,
    aiViewModel: AiStudioAndCharactersViewModel,
    onNavigateToFeed: () -> Unit
) {
    val state by aiViewModel.imageGenState.collectAsStateWithLifecycle()
    var prompt by remember { mutableStateOf("") }
    var style by remember { mutableStateOf("Futuristic") }
    var aspectRatio by remember { mutableStateOf("1:1") }
    var publishCaption by remember { mutableStateOf("") }

    GlassCard {
        Text("AI Image Generator (Nano Banana 2.1)", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it.take(1000) },
            label = { Text("Describe the visual scene...") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth().testTag("ai_image_prompt_input")
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text("Creative Style", style = MaterialTheme.typography.labelLarge, color = NexTextSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NexVerseConstants.IMAGE_STYLES.forEach { s ->
                FilterChip(selected = style == s, onClick = { style = s }, label = { Text(s) })
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text("Aspect Ratio", style = MaterialTheme.typography.labelLarge, color = NexTextSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("1:1", "16:9").forEach { ar ->
                FilterChip(selected = aspectRatio == ar, onClick = { aspectRatio = ar }, label = { Text(ar) })
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = { aiViewModel.generateImage(prompt, style, aspectRatio) },
            enabled = state !is AiStudioTaskState.Loading && prompt.isNotBlank(),
            modifier = Modifier.fillMaxWidth().testTag("ai_generate_image_btn")
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (state is AiStudioTaskState.Success) "Regenerate Image" else "Generate Image")
        }
    }

    when (val s = state) {
        is AiStudioTaskState.Loading -> {
            GlassCard {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = NexCyan)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Synthesizing artwork with Gemini Nano Banana (30–60s)...", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                }
            }
        }
        is AiStudioTaskState.Error -> {
            GlassCard {
                Text("Generation Error", style = MaterialTheme.typography.titleSmall, color = NexError)
                Spacer(modifier = Modifier.height(4.dp))
                Text(s.message, style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
            }
        }
        is AiStudioTaskState.Success -> {
            GlassCard(highlightBorder = true) {
                BadgePill("AI-GENERATED • NANO BANANA 2.1", NexElectricViolet)
                Spacer(modifier = Modifier.height(10.dp))
                Image(
                    bitmap = s.data.asImageBitmap(),
                    contentDescription = "Generated AI image",
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.FillWidth
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = publishCaption,
                    onValueChange = { publishCaption = it },
                    label = { Text("Caption for Feed (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { aiViewModel.generateImage(prompt, style, aspectRatio) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Regenerate")
                    }
                    Button(
                        onClick = {
                            aiViewModel.publishGeneratedBitmapToFeed(
                                authorProfile = currentProfile,
                                bitmap = s.data,
                                prompt = prompt,
                                caption = publishCaption,
                                style = style,
                                onPublished = onNavigateToFeed
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Publish, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Publish")
                    }
                }
            }
        }
        else -> Unit
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WritingAssistantTool(
    currentProfile: UserProfile,
    aiViewModel: AiStudioAndCharactersViewModel,
    feedViewModel: FeedAndSocialViewModel,
    onNavigateToFeed: () -> Unit
) {
    val state by aiViewModel.writingState.collectAsStateWithLifecycle()
    var writingType by remember { mutableStateOf(NexVerseConstants.WRITING_TYPES.first()) }
    var tone by remember { mutableStateOf(NexVerseConstants.WRITING_TONES.first()) }
    var topic by remember { mutableStateOf("") }

    GlassCard {
        Text("AI Writing Assistant (Gemini 3.8 Flash)", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
        Spacer(modifier = Modifier.height(10.dp))
        Text("Format", style = MaterialTheme.typography.labelLarge, color = NexTextSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NexVerseConstants.WRITING_TYPES.forEach { t ->
                FilterChip(selected = writingType == t, onClick = { writingType = t }, label = { Text(t) })
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text("Tone", style = MaterialTheme.typography.labelLarge, color = NexTextSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NexVerseConstants.WRITING_TONES.forEach { tn ->
                FilterChip(selected = tone == tn, onClick = { tone = tn }, label = { Text(tn) })
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = topic,
            onValueChange = { topic = it.take(1000) },
            label = { Text("Topic, prompt, or key points...") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth().testTag("ai_writer_topic_input")
        )
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = { aiViewModel.streamWriting(writingType, topic, tone) },
            enabled = state !is AiStudioTaskState.Loading && topic.isNotBlank(),
            modifier = Modifier.fillMaxWidth().testTag("ai_writer_generate_btn")
        ) {
            Icon(Icons.Default.EditNote, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Generate with Streaming")
        }
    }

    when (val s = state) {
        is AiStudioTaskState.Loading -> GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = NexCyan)
                Text("Streaming response from Gemini 3.8 Flash...", color = NexTextSecondary)
            }
        }
        is AiStudioTaskState.Streaming -> GlassCard(highlightBorder = true) {
            BadgePill("STREAMING LIVE", NexCyan)
            Spacer(modifier = Modifier.height(8.dp))
            Text(s.text, style = MaterialTheme.typography.bodyLarge, color = NexTextPrimary)
        }
        is AiStudioTaskState.Success -> GlassCard(highlightBorder = true) {
            BadgePill("AI-GENERATED DRAFT", NexPurple)
            Spacer(modifier = Modifier.height(8.dp))
            Text(s.data, style = MaterialTheme.typography.bodyLarge, color = NexTextPrimary)
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    feedViewModel.publishPost(
                        authorProfile = currentProfile,
                        postType = "TEXT",
                        caption = s.data,
                        altText = "",
                        hashtagsRaw = "NexVerseAI",
                        aiPrompt = topic,
                        aiModel = "gemini-3.8-flash",
                        aiGenerated = true,
                        visibility = "PUBLIC",
                        onSuccess = onNavigateToFeed
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Publish, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Publish Draft to Feed")
            }
        }
        is AiStudioTaskState.Error -> GlassCard {
            Text(s.message, color = NexError, style = MaterialTheme.typography.bodyMedium)
        }
        else -> Unit
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContentEnhancerTool(aiViewModel: AiStudioAndCharactersViewModel) {
    val state by aiViewModel.enhancerState.collectAsStateWithLifecycle()
    val modes = listOf("Improve Caption", "Rewrite", "Fix Grammar", "Alternative Headlines", "Translate", "Accessibility Alt-Text")
    var mode by remember { mutableStateOf(modes.first()) }
    var sourceText by remember { mutableStateOf("") }
    var targetLanguage by remember { mutableStateOf("Spanish") }

    GlassCard {
        Text("AI Content Enhancer", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            modes.forEach { m ->
                FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m) })
            }
        }
        if (mode == "Translate") {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = targetLanguage,
                onValueChange = { targetLanguage = it },
                label = { Text("Target Language") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = sourceText,
            onValueChange = { sourceText = it.take(2000) },
            label = { Text("Paste caption, draft, or image context...") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = { aiViewModel.enhanceContent(mode, sourceText, targetLanguage) },
            enabled = state !is AiStudioTaskState.Loading && sourceText.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Enhance Content")
        }
    }

    when (val s = state) {
        is AiStudioTaskState.Loading -> GlassCard { CircularProgressIndicator(color = NexCyan) }
        is AiStudioTaskState.Success -> GlassCard(highlightBorder = true) {
            BadgePill("ENHANCED OUTPUT", NexCyan)
            Spacer(modifier = Modifier.height(8.dp))
            Text(s.data, style = MaterialTheme.typography.bodyLarge, color = NexTextPrimary)
        }
        is AiStudioTaskState.Error -> GlassCard { Text(s.message, color = NexError) }
        else -> Unit
    }
}

@Composable
private fun AvatarStudioTool(
    currentProfile: UserProfile,
    aiViewModel: AiStudioAndCharactersViewModel,
    sessionViewModel: SessionViewModel
) {
    val state by aiViewModel.avatarGenState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var desc by remember { mutableStateOf("") }
    var clothing by remember { mutableStateOf("Minimalist cyberpunk jacket") }
    var background by remember { mutableStateOf("Deep obsidian studio with violet rim light") }

    GlassCard {
        Text("AI Avatar Studio", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = desc,
            onValueChange = { desc = it },
            label = { Text("Appearance & style description") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = clothing,
            onValueChange = { clothing = it },
            label = { Text("Clothing / Accessories") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = background,
            onValueChange = { background = it },
            label = { Text("Backdrop Environment") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = { aiViewModel.generateAvatar(desc, clothing, background) },
            enabled = state !is AiStudioTaskState.Loading && desc.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Design AI Avatar")
        }
    }

    when (val s = state) {
        is AiStudioTaskState.Loading -> GlassCard {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                CircularProgressIndicator(color = NexCyan)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Rendering avatar portrait (30–60s)...", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
            }
        }
        is AiStudioTaskState.Success -> GlassCard(highlightBorder = true) {
            Image(
                bitmap = s.data.asImageBitmap(),
                contentDescription = "Generated AI avatar",
                modifier = Modifier
                    .size(200.dp)
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(24.dp))
                    .border(2.dp, NexCyan, RoundedCornerShape(24.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    scope.launch {
                        val b64 = ImageEncodingUtils.bitmapToCompressedBase64(s.data, maxDim = 320, quality = 70)
                        sessionViewModel.updateProfile(
                            fullName = currentProfile.fullName,
                            username = currentProfile.username,
                            bio = currentProfile.bio,
                            website = currentProfile.website,
                            interests = currentProfile.interests,
                            privateProfile = currentProfile.privateProfile,
                            avatarBase64 = b64
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Set as Profile Avatar")
            }
        }
        is AiStudioTaskState.Error -> GlassCard { Text(s.message, color = NexError) }
        else -> Unit
    }
}

@Composable
private fun VideoStudioTool(aiViewModel: AiStudioAndCharactersViewModel) {
    val context = LocalContext.current
    val state by aiViewModel.videoStoryboardState.collectAsStateWithLifecycle()
    var prompt by remember { mutableStateOf("") }
    var aspectRatio by remember { mutableStateOf("16:9") }
    var refBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            context.contentResolver.openInputStream(uri)?.use {
                refBitmap = BitmapFactory.decodeStream(it)
            }
        }
    }

    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("AI Video Studio", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
            BadgePill("STORYBOARD ENGINE", NexCyan)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            "Synthesizes shot-by-shot text-to-video & image-to-video storyboards with Gemini 3.8 Flash. Direct MP4 rendering activates when an external video generation provider is connected.",
            style = MaterialTheme.typography.bodySmall,
            color = NexTextSecondary
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            label = { Text("Describe the motion, scene, and pacing...") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("16:9", "9:16", "1:1").forEach { ar ->
                FilterChip(selected = aspectRatio == ar, onClick = { aspectRatio = ar }, label = { Text(ar) })
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.PhotoLibrary, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (refBitmap == null) "Optional Reference Frame (Image-to-Video)" else "Reference Frame Attached ✓")
        }
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = { aiViewModel.generateVideoStoryboard(prompt, aspectRatio, refBitmap) },
            enabled = state !is AiStudioTaskState.Loading && prompt.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Generate Video Concept")
        }
    }

    when (val s = state) {
        is AiStudioTaskState.Loading -> GlassCard { CircularProgressIndicator(color = NexCyan) }
        is AiStudioTaskState.Success -> GlassCard(highlightBorder = true) {
            Text(s.data.title, style = MaterialTheme.typography.titleLarge, color = NexTextPrimary)
            Spacer(modifier = Modifier.height(4.dp))
            BadgePill("${s.data.aspectRatio} • ${s.data.durationSeconds}s", NexElectricViolet)
            Spacer(modifier = Modifier.height(8.dp))
            Text(s.data.logline, style = MaterialTheme.typography.bodyMedium, color = NexTextPrimary)
            Spacer(modifier = Modifier.height(10.dp))
            s.data.scenes.forEachIndexed { idx, shot ->
                Text("Shot ${idx + 1}: $shot", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                Spacer(modifier = Modifier.height(4.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text("Camera: ${s.data.cameraDirections}", style = MaterialTheme.typography.labelMedium, color = NexCyan)
        }
        is AiStudioTaskState.Error -> GlassCard { Text(s.message, color = NexError) }
        else -> Unit
    }
}

@Composable
private fun Model3DStudioTool(
    currentProfile: UserProfile,
    aiViewModel: AiStudioAndCharactersViewModel,
    onNavigateToFeed: () -> Unit
) {
    val state by aiViewModel.model3DState.collectAsStateWithLifecycle()
    var prompt by remember { mutableStateOf("") }

    GlassCard {
        Text("AI 3D Studio", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            "Synthesize 3D geometry & material specs with Gemini 3.8 Flash and inspect them in an interactive touch-rotatable 3D wireframe viewer.",
            style = MaterialTheme.typography.bodySmall,
            color = NexTextSecondary
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            label = { Text("Describe the 3D object or sculpture...") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = { aiViewModel.generate3DBlueprint(prompt) },
            enabled = state !is AiStudioTaskState.Loading && prompt.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Synthesize 3D Showcase")
        }
    }

    when (val s = state) {
        is AiStudioTaskState.Loading -> GlassCard { CircularProgressIndicator(color = NexCyan) }
        is AiStudioTaskState.Success -> GlassCard(highlightBorder = true) {
            Interactive3DOrbitalPreview(
                objectName = s.data.objectName,
                geometryStyle = s.data.geometryStyle,
                primaryHex = s.data.primaryColorHex,
                accentHex = s.data.accentColorHex
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text("${s.data.objectName} • ${s.data.vertexComplexity}", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(s.data.materialNotes, style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Motion: ${s.data.animationHint}", style = MaterialTheme.typography.labelMedium, color = NexCyan)
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = { aiViewModel.publish3DShowcaseToFeed(currentProfile, s.data, prompt, onNavigateToFeed) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Publish, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Publish 3D Showcase")
            }
        }
        is AiStudioTaskState.Error -> GlassCard { Text(s.message, color = NexError) }
        else -> Unit
    }
}

@Composable
private fun AiGenerationHistoryTool(aiViewModel: AiStudioAndCharactersViewModel) {
    val historyState by aiViewModel.historyState.collectAsStateWithLifecycle()
    when (val state = historyState) {
        is UiState.Loading -> GlassCard { CircularProgressIndicator(color = NexCyan) }
        is UiState.Error -> GlassCard { Text(state.message, color = NexError) }
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                GlassCard {
                    Text("No AI generations yet", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                    Text("Your generated images, drafts, storyboards, and 3D specs appear here.", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                }
            } else {
                state.data.forEach { rec ->
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BadgePill(rec.toolType, NexPurple)
                            Text("${rec.modelUsed} • ~${rec.tokensEstimate} tok", style = MaterialTheme.typography.labelSmall, color = NexTextSecondary)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(rec.prompt, style = MaterialTheme.typography.titleSmall, color = NexTextPrimary)
                        if (rec.outputText.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(rec.outputText.take(240), style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                        }
                        val bmp = remember(rec.outputImageBase64) {
                            ImageEncodingUtils.decodeBase64ToBitmap(rec.outputImageBase64)
                        }
                        if (bmp != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "History preview",
                                modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
            }
        }
    }
}
