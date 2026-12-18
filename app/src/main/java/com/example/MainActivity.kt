package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.FirebaseAiTutorService
import com.example.ai.configureAppCheck
import com.example.data.CreativeStudentRepository
import com.example.data.NetworkMonitor
import com.example.data.local.CreativeStudentDatabase
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.UserPreferencesRepository
import com.example.ui.screens.AiTeacherScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.theme.CreativeStudentTheme
import com.example.viewmodel.CreativeStudentViewModel

const val ROUTE_HOME = "home"
const val ROUTE_LEARN = "learn"
const val ROUTE_PRACTICE = "practice"
const val ROUTE_PROGRESS = "progress"
const val ROUTE_PROFILE = "profile"
const val ROUTE_AI_TEACHER = "ai_teacher"

data class BottomTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val BOTTOM_TABS = listOf(
    BottomTabItem(ROUTE_HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    BottomTabItem(ROUTE_LEARN, "Learn", Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
    BottomTabItem(ROUTE_PRACTICE, "Practice", Icons.Filled.Quiz, Icons.Outlined.Quiz),
    BottomTabItem(ROUTE_PROGRESS, "Progress", Icons.Filled.BarChart, Icons.Outlined.BarChart),
    BottomTabItem(ROUTE_PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val repository = CreativeStudentRepository(
            db = CreativeStudentDatabase.getInstance(applicationContext),
            preferencesRepository = UserPreferencesRepository(applicationContext),
            aiTutorEngine = FirebaseAiTutorService(),
            networkMonitor = NetworkMonitor(applicationContext)
        )

        setContent {
            val viewModel: CreativeStudentViewModel = viewModel(
                factory = CreativeStudentViewModel.Factory(repository)
            )
            CreativeStudentApp(viewModel = viewModel)
        }
    }
}

@Composable
fun CreativeStudentApp(viewModel: CreativeStudentViewModel) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val useDarkTheme = when (preferences.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    CreativeStudentTheme(darkTheme = useDarkTheme) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME
        val snackbarHostState = remember { SnackbarHostState() }

        val student by viewModel.student.collectAsStateWithLifecycle()
        val topics by viewModel.topics.collectAsStateWithLifecycle()
        val favoriteTopics by viewModel.favoriteTopics.collectAsStateWithLifecycle()
        val downloadedQuizSets by viewModel.downloadedQuizSets.collectAsStateWithLifecycle()
        val notes by viewModel.notes.collectAsStateWithLifecycle()
        val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
        val history by viewModel.learningHistory.collectAsStateWithLifecycle()
        val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
        val analytics by viewModel.analytics.collectAsStateWithLifecycle()
        val lessonState by viewModel.lessonState.collectAsStateWithLifecycle()
        val followUpMessages by viewModel.lessonFollowUpMessages.collectAsStateWithLifecycle()
        val followUpStreaming by viewModel.lessonFollowUpStreaming.collectAsStateWithLifecycle()
        val followUpError by viewModel.lessonFollowUpError.collectAsStateWithLifecycle()
        val quizState by viewModel.quizState.collectAsStateWithLifecycle()
        val quizPrefill by viewModel.quizTopicPrefill.collectAsStateWithLifecycle()
        val teacherChatState by viewModel.teacherChatState.collectAsStateWithLifecycle()
        val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

        LaunchedEffect(snackbarMessage) {
            snackbarMessage?.let { msg ->
                snackbarHostState.showSnackbar(msg)
                viewModel.consumeSnackbar()
            }
        }

        fun navigateToTab(route: String) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        val showNavChrome = currentRoute != ROUTE_AI_TEACHER

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavigationRail = maxWidth >= 600.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (showNavChrome && !useNavigationRail) {
                            NavigationBar(modifier = Modifier.testTag("bottom_navigation_bar")) {
                                BOTTOM_TABS.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab.route) },
                                        modifier = Modifier.testTag("nav_${tab.route}"),
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label, maxLines = 1) }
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
                        if (showNavChrome && useNavigationRail) {
                            NavigationRail(modifier = Modifier.testTag("navigation_rail")) {
                                BOTTOM_TABS.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab.route) },
                                        modifier = Modifier.testTag("nav_${tab.route}"),
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) }
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            NavHost(
                                navController = navController,
                                startDestination = ROUTE_HOME
                            ) {
                                composable(ROUTE_HOME) {
                                    HomeScreen(
                                        student = student,
                                        topics = topics,
                                        searchHistory = searchHistory,
                                        analytics = analytics,
                                        isOnline = viewModel.isOnline(),
                                        defaultDifficulty = preferences.defaultDifficulty,
                                        onSearchAndLearn = { query, diff ->
                                            viewModel.startLearning(query, diff)
                                            navigateToTab(ROUTE_LEARN)
                                        },
                                        onOpenSavedTopic = { topicId ->
                                            viewModel.openSavedLesson(topicId)
                                            navigateToTab(ROUTE_LEARN)
                                        },
                                        onOpenPractice = { topicTitle ->
                                            if (!topicTitle.isNullOrBlank()) {
                                                viewModel.preparePracticeForTopic(topicTitle)
                                            }
                                            navigateToTab(ROUTE_PRACTICE)
                                        },
                                        onOpenAiTeacher = { contextTopic ->
                                            viewModel.openTeacherWithContext(contextTopic, preferences.defaultDifficulty)
                                            navController.navigate(ROUTE_AI_TEACHER)
                                        },
                                        onOpenProfile = { navigateToTab(ROUTE_PROFILE) }
                                    )
                                }

                                composable(ROUTE_LEARN) {
                                    LearnScreen(
                                        lessonState = lessonState,
                                        topics = topics,
                                        followUpMessages = followUpMessages,
                                        followUpStreaming = followUpStreaming,
                                        followUpError = followUpError,
                                        defaultDifficulty = preferences.defaultDifficulty,
                                        isOnline = viewModel.isOnline(),
                                        onStartLearning = { topic, diff, refresh ->
                                            viewModel.startLearning(topic, diff, refresh)
                                        },
                                        onOpenSavedTopic = { viewModel.openSavedLesson(it) },
                                        onCloseLesson = { viewModel.closeLessonToExplorer() },
                                        onToggleFavorite = { id, fav -> viewModel.toggleFavoriteTopic(id, fav) },
                                        onBookmarkSection = { id, title, sec, snippet ->
                                            viewModel.bookmarkSection(id, title, sec, snippet)
                                        },
                                        onSaveNote = { id, topicTitle, title, body ->
                                            viewModel.saveNote(0L, id, topicTitle, title, body)
                                        },
                                        onAskFollowUp = { viewModel.askLessonFollowUp(it) },
                                        onOpenFullAiTeacher = { topicTitle, diff ->
                                            viewModel.openTeacherWithContext(topicTitle, diff)
                                            navController.navigate(ROUTE_AI_TEACHER)
                                        },
                                        onStartPracticeForLesson = { lesson ->
                                            viewModel.preparePracticeForTopic(lesson.topicTitle)
                                            navigateToTab(ROUTE_PRACTICE)
                                        }
                                    )
                                }

                                composable(ROUTE_PRACTICE) {
                                    PracticeScreen(
                                        quizState = quizState,
                                        prefillTopic = quizPrefill,
                                        topics = topics,
                                        downloadedQuizSets = downloadedQuizSets,
                                        isOnline = viewModel.isOnline(),
                                        onGenerateQuiz = { topic, topicId, diff, count, types, offlineOnly ->
                                            viewModel.startPracticeQuiz(
                                                topicTitle = topic,
                                                topicId = topicId,
                                                difficulty = diff,
                                                questionCount = count,
                                                selectedTypes = types,
                                                offlineOnly = offlineOnly
                                            )
                                        },
                                        onUpdateAnswer = { idx, ans -> viewModel.updateQuizAnswer(idx, ans) },
                                        onNavigateQuestion = { viewModel.navigateQuizQuestion(it) },
                                        onSubmitQuiz = { viewModel.submitActiveQuiz() },
                                        onResetToSetup = { viewModel.resetQuizToSetup() },
                                        onReviewTopic = { topicTitle ->
                                            viewModel.startLearning(topicTitle, preferences.defaultDifficulty)
                                            navigateToTab(ROUTE_LEARN)
                                        },
                                        onAskTeacherAboutWeakness = { prompt ->
                                            viewModel.openTeacherWithContext(prompt, preferences.defaultDifficulty)
                                            navController.navigate(ROUTE_AI_TEACHER)
                                            viewModel.sendTeacherChatMessage(prompt)
                                        }
                                    )
                                }

                                composable(ROUTE_PROGRESS) {
                                    ProgressScreen(
                                        analytics = analytics,
                                        onPracticeTopic = { topic ->
                                            viewModel.preparePracticeForTopic(topic)
                                            navigateToTab(ROUTE_PRACTICE)
                                        },
                                        onLearnTopic = { topic ->
                                            viewModel.startLearning(topic, preferences.defaultDifficulty)
                                            navigateToTab(ROUTE_LEARN)
                                        }
                                    )
                                }

                                composable(ROUTE_PROFILE) {
                                    ProfileScreen(
                                        student = student,
                                        preferences = preferences,
                                        notes = notes,
                                        bookmarks = bookmarks,
                                        favoriteTopics = favoriteTopics,
                                        history = history,
                                        onUpdateProfile = { n, g, goal -> viewModel.updateProfile(n, g, goal) },
                                        onSaveNote = { id, tId, tTitle, title, body ->
                                            viewModel.saveNote(id, tId, tTitle, title, body)
                                        },
                                        onDeleteNote = { viewModel.deleteNote(it) },
                                        onOpenSavedTopic = { id ->
                                            viewModel.openSavedLesson(id)
                                            navigateToTab(ROUTE_LEARN)
                                        },
                                        onDeleteBookmark = { viewModel.deleteBookmark(it) },
                                        onClearSearchHistory = { viewModel.clearSearchHistory() },
                                        onSetThemeMode = { viewModel.setThemeMode(it) },
                                        onSetDefaultDifficulty = { viewModel.setDefaultDifficulty(it) },
                                        onSetReminder = { enabled, hr, min ->
                                            viewModel.setReminderSettings(enabled, hr, min)
                                        },
                                        onResetProgress = { viewModel.resetLearningProgress() }
                                    )
                                }

                                composable(ROUTE_AI_TEACHER) {
                                    AiTeacherScreen(
                                        chatState = teacherChatState,
                                        isOnline = viewModel.isOnline(),
                                        onBack = { navController.popBackStack() },
                                        onSendMessage = { viewModel.sendTeacherChatMessage(it) },
                                        onSetDifficulty = { viewModel.setTeacherDifficulty(it) },
                                        onToggleHintMode = { viewModel.toggleTeacherHintMode() },
                                        onClearChat = { viewModel.clearTeacherChat() }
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
