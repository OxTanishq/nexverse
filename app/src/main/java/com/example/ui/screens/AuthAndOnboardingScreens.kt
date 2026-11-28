package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.firebase.onGoogleSignInClicked
import com.example.data.model.NexVerseConstants
import com.example.data.model.SafetyValidator
import com.example.data.model.UserProfile
import com.example.ui.components.AmbientAuroraBackground
import com.example.ui.components.BadgePill
import com.example.ui.components.GlassCard
import com.example.ui.components.NexVerseOrbitalLogo
import com.example.ui.components.UserAvatar
import com.example.ui.theme.NexBorderSubtle
import com.example.ui.theme.NexCyan
import com.example.ui.theme.NexDeepSpace
import com.example.ui.theme.NexElectricViolet
import com.example.ui.theme.NexError
import com.example.ui.theme.NexObsidian
import com.example.ui.theme.NexPurple
import com.example.ui.theme.NexTextPrimary
import com.example.ui.theme.NexTextSecondary
import com.example.ui.viewmodel.SessionViewModel
import kotlinx.coroutines.launch

@Composable
fun AuthLandingScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var policyDialogTitle by remember { mutableStateOf<String?>(null) }
    val scrollState = rememberScrollState()

    val triggerSignIn: () -> Unit = {
        isLoading = true
        authError = null
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isLoading = false
                authError = msg
            },
            scope = scope,
            onAuthCancelled = { isLoading = false }
        )
    }

    AmbientAuroraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NexVerseOrbitalLogo(symbolSize = 34.dp, showWordmark = true)
                    BadgePill("Create. Connect. Imagine.", NexCyan)
                }

                // Hero Card
                GlassCard(highlightBorder = true, cornerRadius = 24.dp) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(16.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_orbital),
                            contentDescription = "NEXVERSE AI orbital universe",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, NexObsidian.copy(alpha = 0.85f))
                                    )
                                )
                        )
                        BadgePill(
                            text = "HUMAN + AI CREATORS",
                            accentColor = NexElectricViolet,
                            icon = Icons.Default.AutoAwesome,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.hero_headline),
                        style = MaterialTheme.typography.displayMedium,
                        color = NexTextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.hero_subheading),
                        style = MaterialTheme.typography.bodyLarge,
                        color = NexTextSecondary
                    )
                    Spacer(modifier = Modifier.height(18.dp))

                    if (authError != null) {
                        Surface(
                            color = NexError.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                        ) {
                            Text(
                                text = authError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = NexError,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Button(
                        onClick = triggerSignIn,
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("google_sign_in_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NexPurple,
                            contentColor = NexTextPrimary
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = NexTextPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.RocketLaunch, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Sign in with Google",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = triggerSignIn,
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("explore_nexverse_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Explore NEXVERSE • Create Your Account", color = NexCyan)
                    }
                }

                // Feature Showcases
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.img_ai_studio_banner),
                            contentDescription = "AI Studio Preview",
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text("AI Studio Workspace", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Generate artwork, avatars, captions, video storyboards, and interactive 3D concepts powered by Firebase AI Logic.",
                                style = MaterialTheme.typography.bodySmall,
                                color = NexTextSecondary
                            )
                        }
                    }
                }

                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.img_ai_character_nova),
                            contentDescription = "AI Character Preview",
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, NexCyan, CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("AI Characters", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                                BadgePill("TRANSPARENT AI", NexCyan, Icons.Default.SmartToy)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Design fictional AI personalities with explicit owner publishing controls and visible AI badges.",
                                style = MaterialTheme.typography.bodySmall,
                                color = NexTextSecondary
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassCard(modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Groups, contentDescription = null, tint = NexElectricViolet)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Communities", style = MaterialTheme.typography.titleSmall, color = NexTextPrimary)
                        Text("Join moderated hubs for AI art, tech, and design.", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                    }
                    GlassCard(modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = NexCyan)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Safety First", style = MaterialTheme.typography.titleSmall, color = NexTextPrimary)
                        Text("Zero-trust Firestore rules & under-18 protections.", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                    }
                }

                // Footer & Policies
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    TextButton(onClick = { policyDialogTitle = "Community Guidelines" }) {
                        Text("Guidelines", color = NexTextSecondary)
                    }
                    TextButton(onClick = { policyDialogTitle = "Privacy Policy" }) {
                        Text("Privacy", color = NexTextSecondary)
                    }
                    TextButton(onClick = { policyDialogTitle = "Terms of Service" }) {
                        Text("Terms", color = NexTextSecondary)
                    }
                }
            }
        }
    }

    if (policyDialogTitle != null) {
        PolicyInfoDialog(title = policyDialogTitle!!, onDismiss = { policyDialogTitle = null })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    defaultName: String,
    sessionViewModel: SessionViewModel,
    suggestedCreators: List<UserProfile>,
    isSaving: Boolean,
    statusMessage: String?,
    onClearStatus: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var fullName by remember { mutableStateOf(defaultName.ifBlank { "" }) }
    var username by remember { mutableStateOf(SafetyValidator.sanitizeUsername(defaultName.ifBlank { "creator" })) }
    var bio by remember { mutableStateOf("") }
    var birthYearText by remember { mutableStateOf("2000") }
    var privateProfile by remember { mutableStateOf(false) }
    var acceptedTerms by remember { mutableStateOf(true) }
    var avatarBase64 by remember { mutableStateOf<String?>(null) }
    val selectedInterests = remember { mutableStateListOf("AI & Technology", "Digital Art") }
    val selectedFollows = remember { mutableStateListOf<String>() }

    val birthYear = birthYearText.toIntOrNull() ?: 2000
    val isMinor = SafetyValidator.isMinor(birthYear)

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                sessionViewModel.encodeUriToBase64(context, uri).onSuccess {
                    avatarBase64 = it
                }.onFailure {
                    sessionViewModel.showStatus(it.localizedMessage ?: "Could not load image.")
                }
            }
        }
    }

    AmbientAuroraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                NexVerseOrbitalLogo(symbolSize = 28.dp)
                Text("Personalize Your Identity", style = MaterialTheme.typography.headlineLarge, color = NexTextPrimary)
                Text("Set up your NexVerse profile, interests, and safety preferences.", style = MaterialTheme.typography.bodyMedium, color = NexTextSecondary)

                if (statusMessage != null) {
                    GlassCard(highlightBorder = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(statusMessage, style = MaterialTheme.typography.bodySmall, color = NexCyan, modifier = Modifier.weight(1f))
                            TextButton(onClick = onClearStatus) { Text("OK") }
                        }
                    }
                }

                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        UserAvatar(name = fullName.ifBlank { "NX" }, avatarBase64 = avatarBase64.orEmpty(), size = 64.dp)
                        Spacer(modifier = Modifier.width(16.dp))
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        ) {
                            Icon(Icons.Default.PhotoCamera, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Choose Avatar")
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("onboarding_fullname")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = SafetyValidator.sanitizeUsername(it) },
                        label = { Text("Unique Username") },
                        prefix = { Text("@") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("onboarding_username")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it.take(300) },
                        label = { Text("Creator Biography") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = birthYearText,
                        onValueChange = { birthYearText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Birth Year (for age-appropriate safety)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (isMinor) {
                        Spacer(modifier = Modifier.height(8.dp))
                        BadgePill(
                            text = "Under-18 Safety Defaults Active: Private profile & restricted DMs",
                            accentColor = NexCyan,
                            icon = Icons.Default.Lock
                        )
                    }
                }

                GlassCard {
                    Text("Select Interests", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NexVerseConstants.INTEREST_TOPICS.forEach { topic ->
                            val selected = topic in selectedInterests
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (selected) selectedInterests.remove(topic)
                                    else if (selectedInterests.size < 10) selectedInterests.add(topic)
                                },
                                label = { Text(topic) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NexPurple.copy(alpha = 0.25f),
                                    selectedLabelColor = NexTextPrimary
                                )
                            )
                        }
                    }
                }

                if (suggestedCreators.isNotEmpty()) {
                    GlassCard {
                        Text("Suggested Creators", style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                        Spacer(modifier = Modifier.height(8.dp))
                        suggestedCreators.take(4).forEach { creator ->
                            val isSel = creator.userId in selectedFollows
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    UserAvatar(name = creator.fullName, avatarBase64 = creator.avatarBase64, size = 36.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(creator.fullName, style = MaterialTheme.typography.titleSmall, color = NexTextPrimary)
                                        Text("@${creator.username}", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                                    }
                                }
                                TextButton(onClick = {
                                    if (isSel) selectedFollows.remove(creator.userId) else selectedFollows.add(creator.userId)
                                }) {
                                    Text(if (isSel) "Following" else "Follow", color = NexCyan)
                                }
                            }
                        }
                    }
                }

                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Private Profile", style = MaterialTheme.typography.titleSmall, color = NexTextPrimary)
                            Text("Required automatically for accounts under 18.", style = MaterialTheme.typography.bodySmall, color = NexTextSecondary)
                        }
                        Switch(
                            checked = if (isMinor) true else privateProfile,
                            onCheckedChange = { if (!isMinor) privateProfile = it },
                            enabled = !isMinor
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { acceptedTerms = !acceptedTerms }
                    ) {
                        Checkbox(checked = acceptedTerms, onCheckedChange = { acceptedTerms = it })
                        Text(
                            "I agree to NEXVERSE AI Community Guidelines and transparent AI labeling rules.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NexTextSecondary
                        )
                    }
                }

                Button(
                    onClick = {
                        sessionViewModel.completeOnboarding(
                            username = username,
                            fullName = fullName,
                            bio = bio,
                            birthYear = birthYear,
                            interests = selectedInterests.toList(),
                            privateProfile = privateProfile,
                            avatarBase64 = avatarBase64,
                            suggestedCreatorIds = selectedFollows.toList()
                        )
                    },
                    enabled = !isSaving && acceptedTerms && username.length >= 3 && fullName.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("complete_onboarding_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = NexTextPrimary, strokeWidth = 2.dp)
                    } else {
                        Text("Enter NEXVERSE Feed", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun PolicyInfoDialog(title: String, onDismiss: () -> Unit) {
    val body = when (title) {
        "Community Guidelines" -> "1. Label all AI-generated artwork and fictional AI characters clearly.\n2. Never impersonate real humans or inflate metrics.\n3. Respect age-safety boundaries: no romantic or adult AI companionship.\n4. Report spam, harassment, or unsafe content for moderation review."
        "Privacy Policy" -> "NEXVERSE AI stores public creator profiles separately from private settings and PII. Private bookmarks, hidden posts, blocks, and direct messages are protected by server-side Firestore security rules. You can export your summary data or delete your account at any time in Settings."
        else -> "By using NEXVERSE AI, you agree to create responsibly, respect intellectual property, and follow platform safety guidelines. AI features powered by Firebase AI Logic are subject to usage limits and safety filters."
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NexDeepSpace,
        title = { Text(title, style = MaterialTheme.typography.titleLarge, color = NexTextPrimary) },
        text = { Text(body, style = MaterialTheme.typography.bodyMedium, color = NexTextSecondary) },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = NexCyan) }
        }
    )
}
