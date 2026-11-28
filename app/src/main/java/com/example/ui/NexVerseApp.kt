package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.firebase.FirebaseAiLogicService
import com.example.data.firebase.NexVerseRepository
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.signOut
import com.example.data.model.PrivateUserSettings
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.AmbientAuroraBackground
import com.example.ui.components.GlassCard
import com.example.ui.components.NexVerseOrbitalLogo
import com.example.ui.components.UserAvatar
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AiCharactersScreen
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.AuthLandingScreen
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.CommunitiesScreen
import com.example.ui.screens.CreatePostSheet
import com.example.ui.screens.CreatorAnalyticsScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsAndPrivacyScreen
import com.example.ui.theme.NexCyan
import com.example.ui.theme.NexDeepSpace
import com.example.ui.theme.NexError
import com.example.ui.theme.NexObsidian
import com.example.ui.theme.NexPurple
import com.example.ui.theme.NexTextPrimary
import com.example.ui.theme.NexTextSecondary
import com.example.ui.theme.NexVerseTheme
import com.example.ui.theme.ThemeAccent
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.AiStudioAndCharactersViewModel
import com.example.ui.viewmodel.FeedAndSocialViewModel
import com.example.ui.viewmodel.SessionViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

enum class NexRoute(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Default.Home),
    EXPLORE("Explore", Icons.Default.Explore),
    AI_STUDIO("AI Studio", Icons.Default.AutoAwesome),
    CHARACTERS("Characters", Icons.Default.SmartToy),
    COMMUNITIES("Communities", Icons.Default.Groups),
    MESSAGES("Messages", Icons.Default.Mail),
    NOTIFICATIONS("Alerts", Icons.Default.Notifications),
    BOOKMARKS("Bookmarks", Icons.Default.Bookmark),
    PROFILE("Profile", Icons.Default.Person),
    ANALYTICS("Analytics", Icons.Default.Analytics),
    SETTINGS("Settings", Icons.Default.Settings),
    ADMIN("Admin", Icons.Default.AdminPanelSettings)
}

@Composable
fun NexVerseApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val currentUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    var autoSignInFinished by remember { mutableStateOf(Firebase.auth.currentUser != null) }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { autoSignInFinished = true },
                onUnauthenticated = { autoSignInFinished = true },
                scope = scope
            )
        } else {
            autoSignInFinished = true
        }
    }

    val uid = currentUser?.uid
    if (uid == null) {
        NexVerseTheme {
            if (!autoSignInFinished) {
                AmbientAuroraBackground {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            NexVerseOrbitalLogo(symbolSize = 52.dp)
                            CircularProgressIndicator(color = NexCyan)
                        }
                    }
                }
            } else {
                AuthLandingScreen(onAuthSuccess = {})
            }
        }
    } else {
        key(uid) {
            AuthenticatedNexVerseRoot(
                uid = uid,
                defaultDisplayName = currentUser?.displayName.orEmpty(),
                userEmail = currentUser?.email.orEmpty(),
                isEmailVerified = currentUser?.isEmailVerified == true,
                onSignOut = {
                    signOut(credentialManager = credentialManager, scope = scope)
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedNexVerseRoot(
    uid: String,
    defaultDisplayName: String,
    userEmail: String,
    isEmailVerified: Boolean,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val repository = remember(uid) { NexVerseRepository(context.applicationContext) }
    val aiService = remember(uid) { FirebaseAiLogicService() }

    val sessionViewModel: SessionViewModel = viewModel(
        key = "session_$uid",
        factory = SessionViewModel.provideFactory(repository, uid)
    )
    val feedViewModel: FeedAndSocialViewModel = viewModel(
        key = "feed_$uid",
        factory = FeedAndSocialViewModel.provideFactory(repository, uid)
    )
    val aiViewModel: AiStudioAndCharactersViewModel = viewModel(
        key = "ai_$uid",
        factory = AiStudioAndCharactersViewModel.provideFactory(aiService, repository, uid)
    )
    val adminViewModel: AdminViewModel = viewModel(
        key = "admin_$uid",
        factory = AdminViewModel.provideFactory(repository)
    )

    val profileState by sessionViewModel.profileState.collectAsStateWithLifecycle()
    val settingsState by sessionViewModel.settingsState.collectAsStateWithLifecycle()
    val platformSettings by sessionViewModel.platformSettings.collectAsStateWithLifecycle()
    val notificationsState by sessionViewModel.notificationsState.collectAsStateWithLifecycle()
    val collectionsState by sessionViewModel.bookmarkCollectionsState.collectAsStateWithLifecycle()
    val bookmarksState by sessionViewModel.bookmarksState.collectAsStateWithLifecycle()
    val followingState by sessionViewModel.followingState.collectAsStateWithLifecycle()
    val hiddenPosts by sessionViewModel.hiddenPostsState.collectAsStateWithLifecycle()
    val blockedUsers by sessionViewModel.blockedUsersState.collectAsStateWithLifecycle()
    val publicProfilesState by sessionViewModel.publicProfilesState.collectAsStateWithLifecycle()
    val isSavingSession by sessionViewModel.isSaving.collectAsStateWithLifecycle()
    val sessionStatus by sessionViewModel.statusMessage.collectAsStateWithLifecycle()

    val publicPostsState by feedViewModel.publicPostsState.collectAsStateWithLifecycle()
    val userPostsState by feedViewModel.userPostsState.collectAsStateWithLifecycle()
    val communitiesState by feedViewModel.communitiesState.collectAsStateWithLifecycle()
    val feedFeedback by feedViewModel.feedbackMessage.collectAsStateWithLifecycle()

    val publicCharactersState by aiViewModel.publicCharactersState.collectAsStateWithLifecycle()
    val aiStatus by aiViewModel.statusBanner.collectAsStateWithLifecycle()
    val adminFeedback by adminViewModel.adminFeedback.collectAsStateWithLifecycle()

    val settings = (settingsState as? UiState.Success)?.data ?: PrivateUserSettings()
    val themeAccent = remember(settings.themeAccent) {
        ThemeAccent.entries.firstOrNull { it.name == settings.themeAccent } ?: ThemeAccent.VIOLET
    }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(sessionStatus) {
        if (sessionStatus != null) {
            snackbarHostState.showSnackbar(sessionStatus!!)
            sessionViewModel.clearStatus()
        }
    }
    LaunchedEffect(feedFeedback) {
        if (feedFeedback != null) {
            snackbarHostState.showSnackbar(feedFeedback!!)
            feedViewModel.clearFeedback()
        }
    }
    LaunchedEffect(aiStatus) {
        if (aiStatus != null) {
            snackbarHostState.showSnackbar(aiStatus!!)
            aiViewModel.clearStatusBanner()
        }
    }
    LaunchedEffect(adminFeedback) {
        if (adminFeedback != null) {
            snackbarHostState.showSnackbar(adminFeedback!!)
            adminViewModel.clearFeedback()
        }
    }

    NexVerseTheme(accent = themeAccent, reducedMotion = settings.reducedMotion) {
        when (val pState = profileState) {
            is UiState.Loading -> {
                AmbientAuroraBackground {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            NexVerseOrbitalLogo(symbolSize = 48.dp)
                            CircularProgressIndicator(color = NexCyan)
                        }
                    }
                }
            }
            is UiState.Error -> {
                AmbientAuroraBackground {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        GlassCard(highlightBorder = true) {
                            Text("Session Error", style = MaterialTheme.typography.titleLarge, color = NexError)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(pState.message, style = MaterialTheme.typography.bodyMedium, color = NexTextSecondary)
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(onClick = onSignOut) { Text("Sign Out") }
                        }
                    }
                }
            }
            is UiState.Success -> {
                val currentProfile = pState.data
                val publicProfiles = (publicProfilesState as? UiState.Success)?.data.orEmpty()

                if (currentProfile == null || !currentProfile.onboardingCompleted) {
                    OnboardingScreen(
                        defaultName = defaultDisplayName,
                        sessionViewModel = sessionViewModel,
                        suggestedCreators = publicProfiles.filter { it.userId != uid },
                        isSaving = isSavingSession,
                        statusMessage = sessionStatus,
                        onClearStatus = { sessionViewModel.clearStatus() }
                    )
                } else {
                    val isAdmin = currentProfile.role == "ADMIN" ||
                        (userEmail.equals("rajuoptif@gmail.com", ignoreCase = true) && isEmailVerified)

                    val following = (followingState as? UiState.Success)?.data.orEmpty()
                    val followingIds = remember(following) { following.map { it.targetId }.toSet() }
                    val bookmarks = (bookmarksState as? UiState.Success)?.data.orEmpty()
                    val bookmarkedPostIds = remember(bookmarks) { bookmarks.map { it.postId }.toSet() }
                    val collections = (collectionsState as? UiState.Success)?.data.orEmpty()
                    val blockedIds = remember(blockedUsers) { blockedUsers.map { it.blockedUserId }.toSet() }
                    val allPublicPosts = (publicPostsState as? UiState.Success)?.data.orEmpty()
                    val myPosts = (userPostsState as? UiState.Success)?.data.orEmpty()
                    val communities = (communitiesState as? UiState.Success)?.data.orEmpty()
                    val aiCharacters = (publicCharactersState as? UiState.Success)?.data.orEmpty()
                    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
                    val unreadNotifications = remember(notifications) { notifications.count { !it.read } }

                    var currentRoute by remember { mutableStateOf(NexRoute.HOME) }
                    var viewedProfileId by remember { mutableStateOf<String?>(null) }
                    var showComposer by remember { mutableStateOf(false) }
                    var showHubSheet by remember { mutableStateOf(false) }

                    BackHandler(enabled = viewedProfileId != null || currentRoute != NexRoute.HOME) {
                        if (viewedProfileId != null) {
                            viewedProfileId = null
                        } else {
                            currentRoute = NexRoute.HOME
                        }
                    }

                    val openProfile: (String) -> Unit = { targetId ->
                        if (targetId == currentProfile.userId) {
                            viewedProfileId = null
                            currentRoute = NexRoute.PROFILE
                        } else {
                            viewedProfileId = targetId
                            currentRoute = NexRoute.PROFILE
                        }
                    }

                    val cycleTheme: () -> Unit = {
                        val entries = ThemeAccent.entries
                        val next = entries[(entries.indexOf(themeAccent) + 1) % entries.size]
                        sessionViewModel.updateSettings(
                            allowUnsolicitedDms = settings.allowUnsolicitedDms,
                            notifyLikes = settings.notifyLikes,
                            notifyComments = settings.notifyComments,
                            notifyFollows = settings.notifyFollows,
                            notifyMessages = settings.notifyMessages,
                            notifyAi = settings.notifyAi,
                            themeAccent = next.name,
                            reducedMotion = settings.reducedMotion
                        )
                    }

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val isWide = maxWidth >= 600.dp

                        Scaffold(
                            containerColor = Color.Transparent,
                            contentWindowInsets = WindowInsets.navigationBars,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            topBar = {
                                TopAppBar(
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = NexObsidian.copy(alpha = 0.88f),
                                        titleContentColor = NexTextPrimary
                                    ),
                                    title = {
                                        Row(
                                            modifier = Modifier.clickable {
                                                viewedProfileId = null
                                                currentRoute = NexRoute.HOME
                                            },
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            NexVerseOrbitalLogo(symbolSize = 28.dp, showWordmark = true)
                                        }
                                    },
                                    actions = {
                                        IconButton(
                                            onClick = {
                                                viewedProfileId = null
                                                currentRoute = NexRoute.EXPLORE
                                            },
                                            modifier = Modifier.testTag("topbar_search_btn")
                                        ) {
                                            Icon(Icons.Default.Search, contentDescription = "Search NEXVERSE", tint = NexTextPrimary)
                                        }
                                        IconButton(
                                            onClick = { showComposer = true },
                                            modifier = Modifier.testTag("topbar_create_btn")
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "Create post", tint = NexCyan)
                                        }
                                        IconButton(
                                            onClick = {
                                                viewedProfileId = null
                                                currentRoute = NexRoute.NOTIFICATIONS
                                            },
                                            modifier = Modifier.testTag("topbar_notifications_btn")
                                        ) {
                                            BadgedBox(
                                                badge = {
                                                    if (unreadNotifications > 0) {
                                                        Badge(containerColor = NexCyan, contentColor = NexObsidian) {
                                                            Text(unreadNotifications.coerceAtMost(99).toString())
                                                        }
                                                    }
                                                }
                                            ) {
                                                Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = NexTextPrimary)
                                            }
                                        }
                                        IconButton(
                                            onClick = cycleTheme,
                                            modifier = Modifier.testTag("topbar_theme_btn")
                                        ) {
                                            Icon(Icons.Default.Palette, contentDescription = "Switch accent theme", tint = MaterialTheme.colorScheme.primary)
                                        }
                                        IconButton(
                                            onClick = {
                                                viewedProfileId = null
                                                currentRoute = NexRoute.PROFILE
                                            },
                                            modifier = Modifier.testTag("topbar_profile_btn")
                                        ) {
                                            UserAvatar(
                                                name = currentProfile.fullName.ifBlank { currentProfile.username },
                                                avatarBase64 = currentProfile.avatarBase64,
                                                size = 30.dp,
                                                verified = currentProfile.verified
                                            )
                                        }
                                    }
                                )
                            },
                            bottomBar = {
                                if (!isWide) {
                                    NavigationBar(containerColor = NexDeepSpace) {
                                        val compactItems = listOf(
                                            NexRoute.HOME,
                                            NexRoute.EXPLORE,
                                            NexRoute.AI_STUDIO,
                                            NexRoute.CHARACTERS
                                        )
                                        compactItems.forEach { route ->
                                            val selected = currentRoute == route && viewedProfileId == null
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = {
                                                    viewedProfileId = null
                                                    currentRoute = route
                                                },
                                                icon = { Icon(route.icon, contentDescription = route.label) },
                                                label = { Text(route.label, maxLines = 1) },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = NexCyan,
                                                    selectedTextColor = NexCyan,
                                                    indicatorColor = NexPurple.copy(alpha = 0.25f),
                                                    unselectedIconColor = NexTextSecondary,
                                                    unselectedTextColor = NexTextSecondary
                                                ),
                                                modifier = Modifier.testTag("nav_${route.name.lowercase()}")
                                            )
                                        }
                                        NavigationBarItem(
                                            selected = currentRoute !in compactItems,
                                            onClick = { showHubSheet = true },
                                            icon = { Icon(Icons.Default.Apps, contentDescription = "Hub") },
                                            label = { Text("Hub", maxLines = 1) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = NexCyan,
                                                selectedTextColor = NexCyan,
                                                indicatorColor = NexPurple.copy(alpha = 0.25f),
                                                unselectedIconColor = NexTextSecondary,
                                                unselectedTextColor = NexTextSecondary
                                            ),
                                            modifier = Modifier.testTag("nav_hub")
                                        )
                                    }
                                }
                            }
                        ) { innerPadding ->
                            AmbientAuroraBackground(modifier = Modifier.padding(innerPadding)) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    if (isWide) {
                                        NavigationRail(
                                            containerColor = NexDeepSpace.copy(alpha = 0.92f),
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .verticalScroll(rememberScrollState())
                                                .padding(vertical = 8.dp),
                                            header = {
                                                FloatingActionButton(
                                                    onClick = { showComposer = true },
                                                    containerColor = NexPurple,
                                                    contentColor = NexTextPrimary
                                                ) {
                                                    Icon(Icons.Default.Add, contentDescription = "Create post")
                                                }
                                            }
                                        ) {
                                            val railRoutes = buildList {
                                                add(NexRoute.HOME)
                                                add(NexRoute.EXPLORE)
                                                add(NexRoute.AI_STUDIO)
                                                add(NexRoute.CHARACTERS)
                                                add(NexRoute.COMMUNITIES)
                                                add(NexRoute.MESSAGES)
                                                add(NexRoute.NOTIFICATIONS)
                                                add(NexRoute.BOOKMARKS)
                                                add(NexRoute.PROFILE)
                                                add(NexRoute.ANALYTICS)
                                                add(NexRoute.SETTINGS)
                                                if (isAdmin) add(NexRoute.ADMIN)
                                            }
                                            railRoutes.forEach { route ->
                                                val selected = currentRoute == route
                                                NavigationRailItem(
                                                    selected = selected,
                                                    onClick = {
                                                        viewedProfileId = null
                                                        currentRoute = route
                                                    },
                                                    icon = { Icon(route.icon, contentDescription = route.label) },
                                                    label = { Text(route.label) },
                                                    colors = NavigationRailItemDefaults.colors(
                                                        selectedIconColor = NexCyan,
                                                        selectedTextColor = NexCyan,
                                                        indicatorColor = NexPurple.copy(alpha = 0.25f),
                                                        unselectedIconColor = NexTextSecondary,
                                                        unselectedTextColor = NexTextSecondary
                                                    )
                                                )
                                            }
                                        }
                                    }

                                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                        Crossfade(targetState = currentRoute to viewedProfileId, label = "routeTransition") { (route, targetUid) ->
                                            when (route) {
                                                NexRoute.HOME -> HomeFeedScreen(
                                                    currentProfile = currentProfile,
                                                    following = following,
                                                    bookmarks = bookmarks,
                                                    collections = collections,
                                                    hiddenPostIds = hiddenPosts,
                                                    blockedUserIds = blockedIds,
                                                    feedViewModel = feedViewModel,
                                                    sessionViewModel = sessionViewModel,
                                                    onOpenCreatePost = { showComposer = true },
                                                    onOpenAiStudio = { currentRoute = NexRoute.AI_STUDIO },
                                                    onOpenProfile = openProfile
                                                )
                                                NexRoute.EXPLORE -> ExploreScreen(
                                                    currentProfile = currentProfile,
                                                    posts = allPublicPosts.filter { it.userId !in blockedIds && it.id !in hiddenPosts },
                                                    creators = publicProfiles,
                                                    communities = communities,
                                                    aiCharacters = aiCharacters,
                                                    followingIds = followingIds,
                                                    sessionViewModel = sessionViewModel,
                                                    onOpenProfile = openProfile,
                                                    onOpenCommunities = { currentRoute = NexRoute.COMMUNITIES },
                                                    onOpenCharacters = { currentRoute = NexRoute.CHARACTERS }
                                                )
                                                NexRoute.AI_STUDIO -> AiStudioScreen(
                                                    currentProfile = currentProfile,
                                                    aiStudioEnabled = platformSettings.aiStudioEnabled,
                                                    aiViewModel = aiViewModel,
                                                    feedViewModel = feedViewModel,
                                                    sessionViewModel = sessionViewModel,
                                                    onNavigateToFeed = { currentRoute = NexRoute.HOME }
                                                )
                                                NexRoute.CHARACTERS -> AiCharactersScreen(
                                                    currentProfile = currentProfile,
                                                    following = following,
                                                    aiViewModel = aiViewModel,
                                                    sessionViewModel = sessionViewModel
                                                )
                                                NexRoute.COMMUNITIES -> CommunitiesScreen(
                                                    currentProfile = currentProfile,
                                                    allPosts = allPublicPosts,
                                                    feedViewModel = feedViewModel,
                                                    sessionViewModel = sessionViewModel
                                                )
                                                NexRoute.MESSAGES -> MessagesScreen(
                                                    currentProfile = currentProfile,
                                                    creators = publicProfiles,
                                                    followingIds = followingIds,
                                                    blockedUserIds = blockedIds,
                                                    feedViewModel = feedViewModel,
                                                    sessionViewModel = sessionViewModel
                                                )
                                                NexRoute.NOTIFICATIONS -> NotificationsScreen(
                                                    notificationsState = notificationsState,
                                                    sessionViewModel = sessionViewModel
                                                )
                                                NexRoute.BOOKMARKS -> BookmarksScreen(
                                                    collections = collections,
                                                    bookmarks = bookmarks,
                                                    sessionViewModel = sessionViewModel
                                                )
                                                NexRoute.PROFILE -> {
                                                    val targetProfile = if (targetUid == null) {
                                                        currentProfile
                                                    } else {
                                                        publicProfiles.firstOrNull { it.userId == targetUid }
                                                            ?: UserProfile(userId = targetUid, username = "creator", fullName = "Creator")
                                                    }
                                                    val combinedPosts = remember(myPosts, allPublicPosts, targetProfile.userId) {
                                                        if (targetProfile.userId == currentProfile.userId) myPosts
                                                        else allPublicPosts.filter { it.userId == targetProfile.userId }
                                                    }
                                                    ProfileScreen(
                                                        currentProfile = currentProfile,
                                                        viewedProfile = targetProfile,
                                                        posts = combinedPosts,
                                                        isFollowing = targetProfile.userId in followingIds,
                                                        bookmarkedPostIds = bookmarkedPostIds,
                                                        sessionViewModel = sessionViewModel,
                                                        feedViewModel = feedViewModel,
                                                        onBack = if (targetUid != null) { { viewedProfileId = null } } else null,
                                                        onOpenAnalytics = { currentRoute = NexRoute.ANALYTICS },
                                                        onOpenSettings = { currentRoute = NexRoute.SETTINGS },
                                                        onStartMessage = { target ->
                                                            feedViewModel.startConversation(
                                                                myProfile = currentProfile,
                                                                targetProfile = target,
                                                                isFollowingTarget = target.userId in followingIds
                                                            )
                                                            viewedProfileId = null
                                                            currentRoute = NexRoute.MESSAGES
                                                        }
                                                    )
                                                }
                                                NexRoute.ANALYTICS -> CreatorAnalyticsScreen(
                                                    currentProfile = currentProfile,
                                                    userPosts = myPosts,
                                                    onBack = { currentRoute = NexRoute.PROFILE }
                                                )
                                                NexRoute.SETTINGS -> SettingsAndPrivacyScreen(
                                                    currentProfile = currentProfile,
                                                    settings = settings,
                                                    blockedUsers = blockedUsers,
                                                    isAdminUser = isAdmin,
                                                    sessionViewModel = sessionViewModel,
                                                    onOpenAdminDashboard = { currentRoute = NexRoute.ADMIN },
                                                    onSignOut = onSignOut,
                                                    onBack = { currentRoute = NexRoute.PROFILE }
                                                )
                                                NexRoute.ADMIN -> AdminDashboardScreen(
                                                    platformSettings = platformSettings,
                                                    publicProfiles = publicProfiles,
                                                    publicPosts = allPublicPosts,
                                                    adminViewModel = adminViewModel,
                                                    onBack = { currentRoute = NexRoute.SETTINGS }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (showComposer) {
                            CreatePostSheet(
                                currentProfile = currentProfile,
                                communities = communities,
                                feedViewModel = feedViewModel,
                                sessionViewModel = sessionViewModel,
                                onDismiss = { showComposer = false }
                            )
                        }

                        if (showHubSheet) {
                            ModalBottomSheet(
                                onDismissRequest = { showHubSheet = false },
                                containerColor = NexDeepSpace
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 20.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("NEXVERSE Hub", style = MaterialTheme.typography.headlineSmall, color = NexTextPrimary)
                                    val hubRoutes = buildList {
                                        add(NexRoute.COMMUNITIES)
                                        add(NexRoute.MESSAGES)
                                        add(NexRoute.NOTIFICATIONS)
                                        add(NexRoute.BOOKMARKS)
                                        add(NexRoute.PROFILE)
                                        add(NexRoute.ANALYTICS)
                                        add(NexRoute.SETTINGS)
                                        if (isAdmin) add(NexRoute.ADMIN)
                                    }
                                    hubRoutes.forEach { route ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (currentRoute == route) NexPurple.copy(alpha = 0.22f) else NexObsidian.copy(alpha = 0.6f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    viewedProfileId = null
                                                    currentRoute = route
                                                    showHubSheet = false
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(route.icon, contentDescription = null, tint = NexCyan)
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    Text(route.label, style = MaterialTheme.typography.titleMedium, color = NexTextPrimary)
                                                }
                                                if (route == NexRoute.NOTIFICATIONS && unreadNotifications > 0) {
                                                    Badge(containerColor = NexCyan, contentColor = NexObsidian) {
                                                        Text(unreadNotifications.toString())
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = NexObsidian.copy(alpha = 0.6f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                showHubSheet = false
                                                onSignOut()
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = NexError)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text("Sign Out", style = MaterialTheme.typography.titleMedium, color = NexError)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(24.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
