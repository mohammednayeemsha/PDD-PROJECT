package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.AppPreferences
import com.example.core.SettingsStore
import com.example.core.ThemeMode
import com.example.supabase.LocalWorkspaceStore
import com.example.supabase.SupabaseRepository
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AnalysisResultScreen
import com.example.ui.screens.CredibilityExplanationScreen
import com.example.ui.screens.EvidenceAndSourcesScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.ImageAnalyzerScreen
import com.example.ui.screens.NewsMapScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SavedReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TextAnalyzerScreen
import com.example.ui.screens.UrlAnalyzerScreen
import com.example.ui.theme.FakeNewsDetectorTheme
import com.example.viewmodel.MainViewModel

object AppRoutes {
    const val ROUTE_DASHBOARD = "dashboard"
    const val ROUTE_TEXT_ANALYZER = "text_analyzer"
    const val ROUTE_URL_ANALYZER = "url_analyzer"
    const val ROUTE_IMAGE_ANALYZER = "image_analyzer"
    const val ROUTE_ANALYSIS_RESULT = "analysis_result"
    const val ROUTE_CREDIBILITY_EXPLANATION = "credibility_explanation"
    const val ROUTE_EVIDENCE_SOURCES = "evidence_sources"
    const val ROUTE_NEWS_MAP = "news_map"
    const val ROUTE_HISTORY = "history"
    const val ROUTE_SAVED_REPORTS = "saved_reports"
    const val ROUTE_AI_ASSISTANT = "ai_assistant"
    const val ROUTE_PROFILE = "profile"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_ADMIN = "admin"
}

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

private val TOP_LEVEL_DESTINATIONS = listOf(
    TopLevelDestination(AppRoutes.ROUTE_DASHBOARD, "Home", Icons.Default.Dashboard, "nav_home"),
    TopLevelDestination(AppRoutes.ROUTE_NEWS_MAP, "Map", Icons.Default.Map, "nav_map"),
    TopLevelDestination(AppRoutes.ROUTE_HISTORY, "History", Icons.Default.History, "nav_history"),
    TopLevelDestination(AppRoutes.ROUTE_AI_ASSISTANT, "Assistant", Icons.Default.AutoAwesome, "nav_assistant")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FakeNewsDetectorAppRoot()
        }
    }
}

@Composable
fun FakeNewsDetectorAppRoot() {
    val context = LocalContext.current
    val settingsStore = remember(context) { SettingsStore(context.applicationContext) }
    val localStore = remember(context) { LocalWorkspaceStore(context.applicationContext) }

    val preferences by settingsStore.preferences.collectAsStateWithLifecycle(initialValue = AppPreferences())

    val useDarkTheme = when (preferences.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    var splashComplete by rememberSaveable { mutableStateOf(false) }

    FakeNewsDetectorTheme(darkTheme = useDarkTheme) {
        Surface(modifier = Modifier.fillMaxSize()) {
            if (!splashComplete) {
                SplashScreen(onFinished = { splashComplete = true })
            } else {
                MainAppShell(
                    localStore = localStore,
                    settingsStore = settingsStore
                )
            }
        }
    }
}

@Composable
private fun MainAppShell(
    localStore: LocalWorkspaceStore,
    settingsStore: SettingsStore
) {
    val viewModel: MainViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                MainViewModel(
                    repository = SupabaseRepository(localStore),
                    settingsStore = settingsStore
                )
            }
        }
    )

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val analysesState by viewModel.analysesState.collectAsStateWithLifecycle()
    val regionalReportsState by viewModel.regionalReportsState.collectAsStateWithLifecycle()
    val userFeedbackState by viewModel.userFeedbackState.collectAsStateWithLifecycle()
    val adminUsersState by viewModel.adminUsersState.collectAsStateWithLifecycle()
    val adminAnalysesState by viewModel.adminAnalysesState.collectAsStateWithLifecycle()
    val adminFeedbackState by viewModel.adminFeedbackState.collectAsStateWithLifecycle()
    val analysisRunState by viewModel.analysisRunState.collectAsStateWithLifecycle()
    val selectedAnalysis by viewModel.selectedAnalysis.collectAsStateWithLifecycle()
    val selectedMlSignal by viewModel.selectedMlSignal.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val isChatSending by viewModel.isChatSending.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        if (!statusBanner.isNullOrBlank()) {
            snackbarHostState.showSnackbar(statusBanner!!)
            viewModel.clearStatusBanner()
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isTopLevelRoute = TOP_LEVEL_DESTINATIONS.any { it.route == currentRoute }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp && isTopLevelRoute
        val showBottomBar = maxWidth < 600.dp && isTopLevelRoute

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar {
                        TOP_LEVEL_DESTINATIONS.forEach { dest ->
                            NavigationBarItem(
                                selected = currentRoute == dest.route,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { scaffoldPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(scaffoldPadding)
            ) {
                if (useNavRail) {
                    NavigationRail {
                        TOP_LEVEL_DESTINATIONS.forEach { dest ->
                            NavigationRailItem(
                                selected = currentRoute == dest.route,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppRoutes.ROUTE_DASHBOARD,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(AppRoutes.ROUTE_DASHBOARD) {
                        HomeDashboardScreen(
                            profileState = profileState,
                            analysesState = analysesState,
                            isAdmin = isAdmin,
                            onOpenTextAnalyzer = { navController.navigate(AppRoutes.ROUTE_TEXT_ANALYZER) },
                            onOpenUrlAnalyzer = { navController.navigate(AppRoutes.ROUTE_URL_ANALYZER) },
                            onOpenImageAnalyzer = { navController.navigate(AppRoutes.ROUTE_IMAGE_ANALYZER) },
                            onOpenSavedReports = { navController.navigate(AppRoutes.ROUTE_SAVED_REPORTS) },
                            onOpenMap = { navigateTopLevel(AppRoutes.ROUTE_NEWS_MAP) },
                            onOpenAssistant = { navigateTopLevel(AppRoutes.ROUTE_AI_ASSISTANT) },
                            onOpenProfile = { navController.navigate(AppRoutes.ROUTE_PROFILE) },
                            onOpenSettings = { navController.navigate(AppRoutes.ROUTE_SETTINGS) },
                            onOpenAdmin = { navController.navigate(AppRoutes.ROUTE_ADMIN) },
                            onSelectAnalysis = { analysis ->
                                viewModel.selectAnalysis(analysis)
                                navController.navigate(AppRoutes.ROUTE_ANALYSIS_RESULT)
                            },
                            onToggleSave = { viewModel.toggleBookmark(it) }
                        )
                    }

                    composable(AppRoutes.ROUTE_TEXT_ANALYZER) {
                        TextAnalyzerScreen(
                            defaultRegion = preferences.defaultRegion,
                            runState = analysisRunState,
                            onBack = { navController.popBackStack() },
                            onResetError = { viewModel.resetAnalysisRunState() },
                            onAnalyze = { text, region ->
                                viewModel.analyzeText(text, region) {
                                    navController.navigate(AppRoutes.ROUTE_ANALYSIS_RESULT)
                                }
                            }
                        )
                    }

                    composable(AppRoutes.ROUTE_URL_ANALYZER) {
                        UrlAnalyzerScreen(
                            defaultRegion = preferences.defaultRegion,
                            runState = analysisRunState,
                            onBack = { navController.popBackStack() },
                            onResetError = { viewModel.resetAnalysisRunState() },
                            onAnalyze = { url, region ->
                                viewModel.analyzeUrl(url, region) {
                                    navController.navigate(AppRoutes.ROUTE_ANALYSIS_RESULT)
                                }
                            }
                        )
                    }

                    composable(AppRoutes.ROUTE_IMAGE_ANALYZER) {
                        ImageAnalyzerScreen(
                            defaultRegion = preferences.defaultRegion,
                            runState = analysisRunState,
                            onBack = { navController.popBackStack() },
                            onResetError = { viewModel.resetAnalysisRunState() },
                            onAnalyze = { bitmap, note, region ->
                                viewModel.analyzeImage(bitmap, note, region) {
                                    navController.navigate(AppRoutes.ROUTE_ANALYSIS_RESULT)
                                }
                            }
                        )
                    }

                    composable(AppRoutes.ROUTE_ANALYSIS_RESULT) {
                        AnalysisResultScreen(
                            analysis = selectedAnalysis,
                            showMlBreakdown = preferences.showMlSignalBreakdown,
                            defaultRegion = preferences.defaultRegion,
                            onBack = { navController.popBackStack() },
                            onOpenExplanation = { navController.navigate(AppRoutes.ROUTE_CREDIBILITY_EXPLANATION) },
                            onOpenEvidenceSources = { navController.navigate(AppRoutes.ROUTE_EVIDENCE_SOURCES) },
                            onToggleSave = { viewModel.toggleBookmark(it) },
                            onShareToMap = { analysis, region ->
                                viewModel.shareAnalysisToRegionalMap(analysis, region)
                            },
                            onSubmitFeedback = { analysisId, rating, cat, comment ->
                                viewModel.submitFeedback(analysisId, rating, cat, comment)
                            }
                        )
                    }

                    composable(AppRoutes.ROUTE_CREDIBILITY_EXPLANATION) {
                        CredibilityExplanationScreen(
                            analysis = selectedAnalysis,
                            mlSignal = selectedMlSignal,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(AppRoutes.ROUTE_EVIDENCE_SOURCES) {
                        EvidenceAndSourcesScreen(
                            analysis = selectedAnalysis,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(AppRoutes.ROUTE_NEWS_MAP) {
                        NewsMapScreen(
                            reportsState = regionalReportsState,
                            onOpenTextAnalyzer = { navController.navigate(AppRoutes.ROUTE_TEXT_ANALYZER) }
                        )
                    }

                    composable(AppRoutes.ROUTE_HISTORY) {
                        HistoryScreen(
                            analysesState = analysesState,
                            onSelectAnalysis = { analysis ->
                                viewModel.selectAnalysis(analysis)
                                navController.navigate(AppRoutes.ROUTE_ANALYSIS_RESULT)
                            },
                            onToggleSave = { viewModel.toggleBookmark(it) },
                            onDeleteAnalysis = { viewModel.deleteAnalysis(it) },
                            onOpenTextAnalyzer = { navController.navigate(AppRoutes.ROUTE_TEXT_ANALYZER) }
                        )
                    }

                    composable(AppRoutes.ROUTE_SAVED_REPORTS) {
                        SavedReportsScreen(
                            analysesState = analysesState,
                            onBack = { navController.popBackStack() },
                            onSelectAnalysis = { analysis ->
                                viewModel.selectAnalysis(analysis)
                                navController.navigate(AppRoutes.ROUTE_ANALYSIS_RESULT)
                            },
                            onToggleSave = { viewModel.toggleBookmark(it) },
                            onOpenTextAnalyzer = { navController.navigate(AppRoutes.ROUTE_TEXT_ANALYZER) }
                        )
                    }

                    composable(AppRoutes.ROUTE_AI_ASSISTANT) {
                        AiAssistantScreen(
                            messages = chatMessages,
                            streamingReply = streamingReply,
                            isSending = isChatSending,
                            chatError = chatError,
                            onSendMessage = { viewModel.sendChatMessage(it) },
                            onClearChat = { viewModel.clearChat() }
                        )
                    }

                    composable(AppRoutes.ROUTE_PROFILE) {
                        ProfileScreen(
                            profileState = profileState,
                            feedbackState = userFeedbackState,
                            isAdmin = isAdmin,
                            onBack = { navController.popBackStack() },
                            onUpdateProfile = { name, region -> viewModel.updateProfile(name, region) },
                            onSubmitFeedback = { id, rating, cat, comment ->
                                viewModel.submitFeedback(id, rating, cat, comment)
                            },
                            onOpenAdmin = { navController.navigate(AppRoutes.ROUTE_ADMIN) },
                            onDeleteAllData = { viewModel.deleteAllMyUserData() }
                        )
                    }

                    composable(AppRoutes.ROUTE_SETTINGS) {
                        SettingsScreen(
                            preferences = preferences,
                            isAdmin = isAdmin,
                            onBack = { navController.popBackStack() },
                            onThemeModeChange = { viewModel.setThemeMode(it) },
                            onDefaultRegionChange = { viewModel.setDefaultRegion(it) },
                            onShowMlToggle = { viewModel.setShowMlBreakdown(it) },
                            onAutoSaveToggle = { viewModel.setAutoSave(it) },
                            onOpenAdmin = { navController.navigate(AppRoutes.ROUTE_ADMIN) }
                        )
                    }

                    composable(AppRoutes.ROUTE_ADMIN) {
                        AdminDashboardScreen(
                            isAdmin = isAdmin,
                            usersState = adminUsersState,
                            analysesState = adminAnalysesState,
                            feedbackState = adminFeedbackState,
                            onBack = { navController.popBackStack() },
                            onUpdateModeration = { id, status -> viewModel.updateAdminModeration(id, status) },
                            onUpdateFeedbackStatus = { id, status -> viewModel.updateAdminFeedbackStatus(id, status) }
                        )
                    }
                }
            }
        }
    }
}
