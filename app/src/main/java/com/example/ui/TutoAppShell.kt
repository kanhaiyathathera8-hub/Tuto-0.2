package com.example.ui

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.model.EnglishLevel
import com.example.data.model.LearningModuleType
import com.example.data.model.TutorMemoryContext
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.TutoAiRepository
import com.example.data.repository.TutoFirestoreRepository
import com.example.ui.auth.signOutUser
import com.example.ui.components.TutoAmbientBackground
import com.example.ui.screens.AiTutorScreen
import com.example.ui.screens.DailyPracticeScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GrammarCheckerScreen
import com.example.ui.screens.LearnHubScreen
import com.example.ui.screens.LessonDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudyStudioScreen
import com.example.ui.screens.TestsScreen
import com.example.ui.screens.VoiceTutorScreen
import com.example.ui.screens.VocabularyScreen
import com.example.ui.state.UiState
import com.example.ui.theme.TutoTheme
import com.example.ui.viewmodel.TutoAiViewModel
import com.example.ui.viewmodel.TutoMainViewModel
import com.example.voice.VoiceAudioController
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

object TutoRoutes {
    const val DASHBOARD = "dashboard"
    const val AI_TUTOR = "ai_tutor"
    const val VOICE_TUTOR = "voice_tutor"
    const val LEARN_HUB = "learn_hub"
    const val PROFILE = "profile"
    const val GRAMMAR = "grammar_checker"
    const val VOCABULARY = "vocabulary"
    const val TESTS = "tests"
    const val PROGRESS = "progress"
    const val SETTINGS = "settings"
    const val DAILY_PRACTICE = "daily_practice"
    const val STUDY_STUDIO = "study_studio"
    const val LESSON = "lesson/{moduleId}?topic={topic}"

    fun lessonRoute(moduleId: String, topic: String? = null): String =
        if (topic.isNullOrBlank()) "lesson/$moduleId"
        else "lesson/$moduleId?topic=${Uri.encode(topic)}"
}

private data class BottomTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val PRIMARY_TABS = listOf(
    BottomTab(TutoRoutes.DASHBOARD, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "tab_dashboard"),
    BottomTab(TutoRoutes.AI_TUTOR, "AI Tutor", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "tab_ai_tutor"),
    BottomTab(TutoRoutes.VOICE_TUTOR, "Voice", Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq, "tab_voice"),
    BottomTab(TutoRoutes.LEARN_HUB, "Learn", Icons.Rounded.School, Icons.Outlined.School, "tab_learn"),
    BottomTab(TutoRoutes.PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.Person, "tab_profile")
)

@Composable
fun TutoAppShell(
    currentUserId: String,
    displayName: String?,
    email: String?,
    photoUrl: String?,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val mainViewModel: TutoMainViewModel = viewModel(
        key = "main_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                val fsRepo = TutoFirestoreRepository(db)
                val prefsRepo = UserPreferencesRepository(app)
                TutoMainViewModel(fsRepo, prefsRepo, currentUserId, displayName, email)
            }
        }
    )

    val aiViewModel: TutoAiViewModel = viewModel(
        key = "ai_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                val fsRepo = TutoFirestoreRepository(db)
                val aiRepo = TutoAiRepository()
                TutoAiViewModel(aiRepo, fsRepo, currentUserId)
            }
        }
    )

    val voiceController = remember(context) { VoiceAudioController(context) }
    DisposableEffect(voiceController) {
        onDispose { voiceController.release() }
    }

    val settings by mainViewModel.userSettings.collectAsStateWithLifecycle()
    val profileState by mainViewModel.userProfile.collectAsStateWithLifecycle()
    val chatSessionsState by mainViewModel.chatSessions.collectAsStateWithLifecycle()
    val vocabState by mainViewModel.vocabulary.collectAsStateWithLifecycle()
    val testResultsState by mainViewModel.testResults.collectAsStateWithLifecycle()
    val lessonProgressState by mainViewModel.lessonProgress.collectAsStateWithLifecycle()
    val actionFeedback by mainViewModel.actionFeedback.collectAsStateWithLifecycle()

    val chatMessages by aiViewModel.chatMessages.collectAsStateWithLifecycle()
    val activeSessionId by aiViewModel.activeSessionId.collectAsStateWithLifecycle()
    val streamingReply by aiViewModel.streamingReply.collectAsStateWithLifecycle()
    val isChatLoading by aiViewModel.isChatLoading.collectAsStateWithLifecycle()
    val chatError by aiViewModel.chatError.collectAsStateWithLifecycle()
    val voiceTurns by aiViewModel.voiceTurns.collectAsStateWithLifecycle()
    val voiceState by aiViewModel.voiceState.collectAsStateWithLifecycle()
    val grammarState by aiViewModel.grammarState.collectAsStateWithLifecycle()
    val generatedVocabState by aiViewModel.generatedVocabState.collectAsStateWithLifecycle()
    val lessonState by aiViewModel.lessonState.collectAsStateWithLifecycle()
    val practiceFeedbackState by aiViewModel.practiceFeedbackState.collectAsStateWithLifecycle()
    val quizState by aiViewModel.quizState.collectAsStateWithLifecycle()
    val dailyPracticeState by aiViewModel.dailyPracticeState.collectAsStateWithLifecycle()
    val dailyEvalState by aiViewModel.dailyEvalState.collectAsStateWithLifecycle()

    LaunchedEffect(settings.speechRate) {
        voiceController.setSpeechRate(settings.speechRate)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionFeedback) {
        val msg = actionFeedback
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            mainViewModel.clearActionFeedback()
        }
    }

    val profile = (profileState as? UiState.Success)?.data
    val studentLevel = EnglishLevel.fromRaw(profile?.level)
    val vocabList = (vocabState as? UiState.Success)?.data.orEmpty()
    val testList = (testResultsState as? UiState.Success)?.data.orEmpty()
    val chatList = (chatSessionsState as? UiState.Success)?.data.orEmpty()
    val lessonList = (lessonProgressState as? UiState.Success)?.data.orEmpty()
    val tutorMemory = remember(vocabList, testList) {
        val latest = testList.firstOrNull()
        val quizSummary = if (latest != null) {
            "${latest.topic} (${latest.percentage}%)"
        } else ""
        TutorMemoryContext(
            vocabCount = vocabList.size,
            masteredVocabCount = vocabList.count { it.mastered },
            recentQuizSummary = quizSummary
        )
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showTopLevelNav = PRIMARY_TABS.any { it.route == currentRoute }

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun handleSignOut() {
        voiceController.stopSpeaking()
        voiceController.stopListening()
        signOutUser(credentialManager, scope, onSignOutComplete = onSignedOut)
    }

    TutoTheme(darkTheme = settings.darkTheme) {
        TutoAmbientBackground {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideScreen = maxWidth >= 600.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (isWideScreen && showTopLevelNav) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                        ) {
                            Spacer(Modifier.weight(0.2f))
                            PRIMARY_TABS.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag(tab.testTag),
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.secondary,
                                        selectedTextColor = MaterialTheme.colorScheme.secondary,
                                        indicatorColor = MaterialTheme.colorScheme.secondaryContainer
                                    )
                                )
                            }
                            Spacer(Modifier.weight(1f))
                        }
                    }

                    Scaffold(
                        modifier = Modifier.weight(1f),
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        bottomBar = {
                            if (!isWideScreen && showTopLevelNav) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                                ) {
                                    PRIMARY_TABS.forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateTopTab(tab.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = { Text(tab.label, maxLines = 1) },
                                            modifier = Modifier.testTag(tab.testTag),
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.secondary,
                                                selectedTextColor = MaterialTheme.colorScheme.secondary,
                                                indicatorColor = MaterialTheme.colorScheme.secondaryContainer
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = TutoRoutes.DASHBOARD
                            ) {
                                composable(TutoRoutes.DASHBOARD) {
                                    DashboardScreen(
                                        profileState = profileState,
                                        vocabState = vocabState,
                                        testResultsState = testResultsState,
                                        lessonProgressState = lessonProgressState,
                                        photoUrl = photoUrl,
                                        onOpenAiTutor = { navigateTopTab(TutoRoutes.AI_TUTOR) },
                                        onOpenVoiceTutor = { navigateTopTab(TutoRoutes.VOICE_TUTOR) },
                                        onOpenGrammarChecker = { navController.navigate(TutoRoutes.GRAMMAR) },
                                        onOpenVocabulary = { navController.navigate(TutoRoutes.VOCABULARY) },
                                        onOpenDailyPractice = { navController.navigate(TutoRoutes.DAILY_PRACTICE) },
                                        onOpenTests = { navController.navigate(TutoRoutes.TESTS) },
                                        onOpenUpBoard = {
                                            navController.navigate(TutoRoutes.lessonRoute(LearningModuleType.UP_BOARD_10.id))
                                        },
                                        onOpenStudyStudio = { navController.navigate(TutoRoutes.STUDY_STUDIO) },
                                        onOpenProgress = { navController.navigate(TutoRoutes.PROGRESS) }
                                    )
                                }

                                composable(TutoRoutes.AI_TUTOR) {
                                    AiTutorScreen(
                                        messages = chatMessages,
                                        sessionsState = chatSessionsState,
                                        activeSessionId = activeSessionId,
                                        streamingReply = streamingReply,
                                        isLoading = isChatLoading,
                                        errorMessage = chatError,
                                        userProfile = profile,
                                        explanationMode = settings.explanationMode,
                                        onSendMessage = { msg ->
                                            aiViewModel.sendChatMessage(msg, profile, settings.explanationMode, tutorMemory)
                                        },
                                        onNewChat = { aiViewModel.startNewChat() },
                                        onSelectSession = { id -> aiViewModel.selectChatSession(id) },
                                        onDeleteSession = { id ->
                                            if (id == activeSessionId) aiViewModel.startNewChat()
                                            mainViewModel.deleteChatSession(id)
                                        },
                                        onSpeakText = { txt -> voiceController.speakEnglish(txt) },
                                        onCopiedFeedback = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        }
                                    )
                                }

                                composable(TutoRoutes.VOICE_TUTOR) {
                                    VoiceTutorScreen(
                                        voiceController = voiceController,
                                        voiceTurns = voiceTurns,
                                        voiceState = voiceState,
                                        studentLevel = studentLevel,
                                        autoSpeak = settings.autoSpeakVoiceReplies,
                                        speakHindi = settings.speakHindiExplanations,
                                        onSubmitTranscript = { spoken, onReplyReady ->
                                            aiViewModel.submitVoiceTranscript(spoken, studentLevel, onReplyReady)
                                        },
                                        onClearConversation = { aiViewModel.clearVoiceConversation() }
                                    )
                                }

                                composable(TutoRoutes.LEARN_HUB) {
                                    LearnHubScreen(
                                        lessonProgressState = lessonProgressState,
                                        onOpenModule = { module ->
                                            navController.navigate(TutoRoutes.lessonRoute(module.id))
                                        },
                                        onOpenGrammarChecker = { navController.navigate(TutoRoutes.GRAMMAR) },
                                        onOpenVocabulary = { navController.navigate(TutoRoutes.VOCABULARY) },
                                        onOpenTests = { navController.navigate(TutoRoutes.TESTS) },
                                        onOpenDailyPractice = { navController.navigate(TutoRoutes.DAILY_PRACTICE) },
                                        onOpenStudyStudio = { navController.navigate(TutoRoutes.STUDY_STUDIO) }
                                    )
                                }

                                composable(TutoRoutes.PROFILE) {
                                    ProfileScreen(
                                        profileState = profileState,
                                        photoUrl = photoUrl,
                                        onUpdateLevelAndGoal = { lvl, goal ->
                                            mainViewModel.updateLevelAndGoal(lvl, goal)
                                        },
                                        onOpenProgress = { navController.navigate(TutoRoutes.PROGRESS) },
                                        onOpenStudyStudio = { navController.navigate(TutoRoutes.STUDY_STUDIO) },
                                        onOpenSettings = { navController.navigate(TutoRoutes.SETTINGS) },
                                        onSignOut = ::handleSignOut
                                    )
                                }

                                composable(TutoRoutes.GRAMMAR) {
                                    GrammarCheckerScreen(
                                        grammarState = grammarState,
                                        onAnalyze = { text -> aiViewModel.checkGrammar(text, studentLevel) },
                                        onSpeakText = { txt -> voiceController.speakEnglish(txt) },
                                        onCopiedFeedback = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(TutoRoutes.VOCABULARY) {
                                    VocabularyScreen(
                                        savedVocabState = vocabState,
                                        generatedVocabState = generatedVocabState,
                                        defaultLevel = studentLevel,
                                        onGenerateVocab = { topic, lvl -> aiViewModel.generateVocabulary(topic, lvl) },
                                        onSaveGeneratedWord = { item, lvl -> mainViewModel.saveVocabItem(item, lvl) },
                                        onAddCustomWord = { w, en, hi, ex, lvl ->
                                            mainViewModel.addCustomVocab(w, en, hi, ex, lvl)
                                        },
                                        onToggleMastered = { id, mastered -> mainViewModel.toggleWordMastered(id, mastered) },
                                        onDeleteWord = { id -> mainViewModel.deleteWord(id) },
                                        onSpeakWord = { txt -> voiceController.speakEnglish(txt) },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(TutoRoutes.TESTS) {
                                    TestsScreen(
                                        quizState = quizState,
                                        testResultsState = testResultsState,
                                        defaultLevel = studentLevel,
                                        onGenerateQuiz = { topic, lvl, count ->
                                            aiViewModel.generateQuiz(topic, lvl, count)
                                        },
                                        onSaveResult = { topic, lvl, score, total, pct, weak ->
                                            mainViewModel.saveTestResult(topic, lvl, score, total, pct, weak)
                                        },
                                        onResetQuiz = { aiViewModel.resetQuiz() },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(TutoRoutes.PROGRESS) {
                                    ProgressScreen(
                                        profileState = profileState,
                                        vocabState = vocabState,
                                        testResultsState = testResultsState,
                                        lessonProgressState = lessonProgressState,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(TutoRoutes.SETTINGS) {
                                    SettingsScreen(
                                        settings = settings,
                                        onToggleDarkTheme = mainViewModel::setDarkTheme,
                                        onSelectExplanationMode = mainViewModel::setExplanationMode,
                                        onChangeSpeechRate = mainViewModel::setSpeechRate,
                                        onToggleAutoSpeak = mainViewModel::setAutoSpeakVoiceReplies,
                                        onToggleSpeakHindi = mainViewModel::setSpeakHindiExplanations,
                                        onToggleDailyReminder = mainViewModel::setDailyReminderEnabled,
                                        onSignOut = ::handleSignOut,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(TutoRoutes.DAILY_PRACTICE) {
                                    DailyPracticeScreen(
                                        profile = profile,
                                        dailyPackState = dailyPracticeState,
                                        evalState = dailyEvalState,
                                        onLoadPack = { lvl, weak, force ->
                                            aiViewModel.loadDailyPracticePack(lvl, weak, force)
                                        },
                                        onEvaluateTranslation = { prompt, attempt, lvl ->
                                            aiViewModel.evaluateDailyPractice(prompt, attempt, lvl)
                                        },
                                        onSaveWordOfDay = { item, lvl ->
                                            mainViewModel.saveVocabItem(item, lvl)
                                        },
                                        onSpeakText = { txt -> voiceController.speakEnglish(txt) },
                                        onOpenVoiceTutor = { navigateTopTab(TutoRoutes.VOICE_TUTOR) },
                                        onOpenDailyQuiz = {
                                            aiViewModel.generateQuiz("Mixed English", studentLevel, 5)
                                            navController.navigate(TutoRoutes.TESTS)
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(TutoRoutes.STUDY_STUDIO) {
                                    StudyStudioScreen(
                                        profile = profile,
                                        customTopics = settings.customStudyTopics,
                                        chatSessionCount = chatList.size,
                                        vocabCount = vocabList.size,
                                        testCount = testList.size,
                                        completedLessonsCount = lessonList.count { it.completed },
                                        onAddCustomTopic = mainViewModel::addCustomTopic,
                                        onRemoveCustomTopic = mainViewModel::removeCustomTopic,
                                        onLaunchTopicLesson = { topic ->
                                            navController.navigate(
                                                TutoRoutes.lessonRoute(LearningModuleType.UP_BOARD_10.id, topic)
                                            )
                                        },
                                        onLaunchTopicQuiz = { topic ->
                                            aiViewModel.generateQuiz(topic, studentLevel, 5)
                                            navController.navigate(TutoRoutes.TESTS)
                                        },
                                        onOpenUpBoard = {
                                            navController.navigate(TutoRoutes.lessonRoute(LearningModuleType.UP_BOARD_10.id))
                                        },
                                        onOpenVocabulary = { navController.navigate(TutoRoutes.VOCABULARY) },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(
                                    route = TutoRoutes.LESSON,
                                    arguments = listOf(
                                        navArgument("moduleId") { type = NavType.StringType },
                                        navArgument("topic") {
                                            type = NavType.StringType
                                            nullable = true
                                            defaultValue = null
                                        }
                                    )
                                ) { backStackEntry ->
                                    val modId = backStackEntry.arguments?.getString("moduleId")
                                    val initialTopic = backStackEntry.arguments?.getString("topic")
                                    val module = LearningModuleType.entries.firstOrNull { it.id == modId }
                                        ?: LearningModuleType.BEGINNER
                                    LessonDetailScreen(
                                        module = module,
                                        lessonState = lessonState,
                                        practiceFeedbackState = practiceFeedbackState,
                                        onGenerateLesson = { m, lvl, topic -> aiViewModel.loadLesson(m, lvl, topic) },
                                        onEvaluatePractice = { p, ans, lvl -> aiViewModel.evaluatePractice(p, ans, lvl) },
                                        onCompleteLesson = { mId, title, lvl, score ->
                                            mainViewModel.completeLesson(mId, title, lvl, score)
                                        },
                                        onSpeakText = { txt -> voiceController.speakEnglish(txt) },
                                        onBack = { navController.popBackStack() },
                                        initialTopic = initialTopic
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
