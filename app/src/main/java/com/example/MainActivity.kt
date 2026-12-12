package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.LogoStorageManager
import com.example.core.VoiceController
import com.example.core.configureAppCheck
import com.example.core.performGoogleSignOut
import com.example.data.model.AiFeature
import com.example.data.model.AppLanguage
import com.example.data.model.DarkModeStyle
import com.example.data.model.DataUiState
import com.example.data.repository.NexoraAiRepository
import com.example.data.repository.NexoraFirestoreRepository
import com.example.ui.components.NexoraAmbientBackground
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AiCreatorScreen
import com.example.ui.screens.AiSearchScreen
import com.example.ui.screens.AiToolsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PhotoStudioScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.StudiosHubScreen
import com.example.ui.screens.VideoStudioScreen
import com.example.ui.screens.VoiceAssistantScreen
import com.example.ui.screens.YouTubeResearchScreen
import com.example.ui.theme.NexoraCyanGlow
import com.example.ui.theme.NexoraElectricBlue
import com.example.ui.theme.NexoraTheme
import com.example.ui.viewmodel.NexoraMainViewModel
import com.example.ui.viewmodel.StudiosViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object NexoraRoutes {
    const val HOME = "home"
    const val CHAT = "chat"
    const val STUDIOS = "studios"
    const val PROFILE = "profile"
    const val VOICE = "voice_assistant"
    const val SEARCH = "ai_search"
    const val PHOTO_STUDIO = "photo_studio"
    const val VIDEO_STUDIO = "video_studio"
    const val YOUTUBE_RESEARCH = "youtube_research"
    const val AI_CREATOR = "ai_creator"
    const val AI_TOOLS = "ai_tools"
    const val ADMIN = "admin_console"
}

private data class TopLevelDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TOP_LEVEL_DESTINATIONS = listOf(
    TopLevelDestination(NexoraRoutes.HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    TopLevelDestination(NexoraRoutes.CHAT, R.string.nav_chat, Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    TopLevelDestination(NexoraRoutes.STUDIOS, R.string.nav_studios, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    TopLevelDestination(NexoraRoutes.PROFILE, R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or ViewModel
        configureAppCheck(this, intent)

        // STEP 2: Initialize local custom logo store & edge-to-edge dark system bars
        LogoStorageManager.initialize(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            NexoraRootApp()
        }
    }
}

@Composable
private fun NexoraRootApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        NexoraTheme {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        }
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedNexoraApp(currentUserId = uid)
        }
    }
}

@Composable
private fun AuthenticatedNexoraApp(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val voiceController = remember(context) { VoiceController(context) }
    DisposableEffect(voiceController) {
        onDispose { voiceController.release() }
    }

    val mainViewModel: NexoraMainViewModel = viewModel(
        key = "main_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                NexoraMainViewModel(
                    firestoreRepository = NexoraFirestoreRepository(db),
                    aiRepository = NexoraAiRepository(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val studiosViewModel: StudiosViewModel = viewModel(
        key = "studios_$currentUserId",
        factory = viewModelFactory {
            initializer {
                StudiosViewModel(aiRepository = NexoraAiRepository())
            }
        }
    )

    val profileState by mainViewModel.userProfile.collectAsStateWithLifecycle()
    val branding by mainViewModel.appBranding.collectAsStateWithLifecycle()
    val sessionsState by mainViewModel.chatSessions.collectAsStateWithLifecycle()
    val activeMessages by mainViewModel.activeChatMessages.collectAsStateWithLifecycle()
    val chatUiState by mainViewModel.chatUiState.collectAsStateWithLifecycle()
    val isAdmin by mainViewModel.isAdmin.collectAsStateWithLifecycle()
    val adminUsersState by mainViewModel.adminUsers.collectAsStateWithLifecycle()
    val adminBanner by mainViewModel.adminBannerMessage.collectAsStateWithLifecycle()

    val profile = (profileState as? DataUiState.Success)?.data
    val language = AppLanguage.fromCode(profile?.preferredLanguage)
    val darkModeStyle = DarkModeStyle.fromCode(profile?.darkModeStyle)
    val autoSpeak = profile?.voiceAutoSpeak ?: true

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: NexoraRoutes.HOME

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateToFeature(feature: AiFeature) {
        when (feature) {
            AiFeature.ASSISTANT -> navigateTopLevel(NexoraRoutes.CHAT)
            AiFeature.VOICE -> navController.navigate(NexoraRoutes.VOICE)
            AiFeature.SEARCH -> navController.navigate(NexoraRoutes.SEARCH)
            AiFeature.PHOTO_STUDIO -> navController.navigate(NexoraRoutes.PHOTO_STUDIO)
            AiFeature.VIDEO_STUDIO -> navController.navigate(NexoraRoutes.VIDEO_STUDIO)
            AiFeature.YOUTUBE_RESEARCH -> navController.navigate(NexoraRoutes.YOUTUBE_RESEARCH)
            AiFeature.AI_CREATOR -> navController.navigate(NexoraRoutes.AI_CREATOR)
            AiFeature.AI_TOOLS -> navController.navigate(NexoraRoutes.AI_TOOLS)
        }
    }

    fun cycleLanguage() {
        val all = AppLanguage.entries
        val next = all[(all.indexOf(language) + 1) % all.size]
        mainViewModel.updateLanguage(next)
    }

    val isTopLevelRoute = TOP_LEVEL_DESTINATIONS.any { it.route == currentRoute }

    NexoraTheme(amoledBlack = darkModeStyle == DarkModeStyle.AMOLED) {
        NexoraAmbientBackground {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        if (!useNavRail && isTopLevelRoute) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                tonalElevation = 0.dp
                            ) {
                                TOP_LEVEL_DESTINATIONS.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    val label = stringResource(dest.labelRes)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = label
                                            )
                                        },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = NexoraCyanGlow,
                                            selectedTextColor = NexoraCyanGlow,
                                            indicatorColor = NexoraElectricBlue.copy(alpha = 0.2f),
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag("nav_${dest.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavRail && isTopLevelRoute) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                            ) {
                                TOP_LEVEL_DESTINATIONS.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    val label = stringResource(dest.labelRes)
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = label
                                            )
                                        },
                                        label = { Text(label) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = NexoraCyanGlow,
                                            selectedTextColor = NexoraCyanGlow,
                                            indicatorColor = NexoraElectricBlue.copy(alpha = 0.2f)
                                        )
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            NavHost(
                                navController = navController,
                                startDestination = NexoraRoutes.HOME
                            ) {
                                composable(NexoraRoutes.HOME) {
                                    HomeScreen(
                                        branding = branding,
                                        language = language,
                                        isAdmin = isAdmin,
                                        voiceController = voiceController,
                                        onQuickPromptSubmit = { prompt ->
                                            navigateTopLevel(NexoraRoutes.CHAT)
                                            mainViewModel.sendChatMessage(prompt)
                                        },
                                        onFeatureClick = { navigateToFeature(it) },
                                        onOpenAdmin = { navController.navigate(NexoraRoutes.ADMIN) },
                                        onCycleLanguage = { cycleLanguage() }
                                    )
                                }

                                composable(NexoraRoutes.CHAT) {
                                    ChatScreen(
                                        appName = branding.appName,
                                        language = language,
                                        chatState = chatUiState,
                                        messages = activeMessages,
                                        sessionsState = sessionsState,
                                        voiceController = voiceController,
                                        onSendMessage = { mainViewModel.sendChatMessage(it) },
                                        onSelectSession = { mainViewModel.selectChat(it) },
                                        onNewChat = { mainViewModel.startNewChat() },
                                        onDeleteSession = { mainViewModel.deleteChatSession(it) },
                                        onCycleLanguage = { cycleLanguage() },
                                        onClearError = { mainViewModel.clearChatError() }
                                    )
                                }

                                composable(NexoraRoutes.STUDIOS) {
                                    StudiosHubScreen(
                                        onFeatureClick = { navigateToFeature(it) }
                                    )
                                }

                                composable(NexoraRoutes.PROFILE) {
                                    ProfileSettingsScreen(
                                        profileState = profileState,
                                        sessionsState = sessionsState,
                                        branding = branding,
                                        isAdmin = isAdmin,
                                        onUpdateDisplayName = { mainViewModel.updateDisplayName(it) },
                                        onLanguageChange = { mainViewModel.updateLanguage(it) },
                                        onDarkModeChange = { mainViewModel.updateDarkModeStyle(it) },
                                        onVoiceAutoSpeakChange = { mainViewModel.updateVoiceAutoSpeak(it) },
                                        onOpenChatHistory = { navigateTopLevel(NexoraRoutes.CHAT) },
                                        onOpenAdminConsole = { navController.navigate(NexoraRoutes.ADMIN) },
                                        onSignOut = {
                                            voiceController.stopListening()
                                            voiceController.stopSpeaking()
                                            performGoogleSignOut(credentialManager, scope)
                                        }
                                    )
                                }

                                composable(NexoraRoutes.VOICE) {
                                    VoiceAssistantScreen(
                                        language = language,
                                        autoSpeak = autoSpeak,
                                        chatState = chatUiState,
                                        voiceController = voiceController,
                                        onLanguageChange = { mainViewModel.updateLanguage(it) },
                                        onAutoSpeakChange = { mainViewModel.updateVoiceAutoSpeak(it) },
                                        onSubmitVoiceQuery = { spoken ->
                                            mainViewModel.sendChatMessage(
                                                prompt = spoken,
                                                featureMode = "voice",
                                                voiceFriendly = true
                                            )
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(NexoraRoutes.SEARCH) {
                                    AiSearchScreen(
                                        language = language,
                                        studiosViewModel = studiosViewModel,
                                        voiceController = voiceController,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(NexoraRoutes.PHOTO_STUDIO) {
                                    PhotoStudioScreen(
                                        language = language,
                                        studiosViewModel = studiosViewModel,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(NexoraRoutes.VIDEO_STUDIO) {
                                    VideoStudioScreen(
                                        language = language,
                                        studiosViewModel = studiosViewModel,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(NexoraRoutes.YOUTUBE_RESEARCH) {
                                    YouTubeResearchScreen(
                                        language = language,
                                        studiosViewModel = studiosViewModel,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(NexoraRoutes.AI_CREATOR) {
                                    AiCreatorScreen(
                                        language = language,
                                        studiosViewModel = studiosViewModel,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(NexoraRoutes.AI_TOOLS) {
                                    AiToolsScreen(
                                        language = language,
                                        studiosViewModel = studiosViewModel,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(NexoraRoutes.ADMIN) {
                                    AdminScreen(
                                        isAdmin = isAdmin,
                                        branding = branding,
                                        adminUsersState = adminUsersState,
                                        bannerMessage = adminBanner,
                                        onSaveBranding = { name, tag, welcome, owner, title, bio ->
                                            mainViewModel.saveAdminBranding(name, tag, welcome, owner, title, bio)
                                        },
                                        onToggleUserStatus = { mainViewModel.toggleUserStatusByAdmin(it) },
                                        onDismissBanner = { mainViewModel.clearAdminBanner() },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
