package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ads.AdMobBannerBar
import com.example.ads.AdMobManager
import com.example.ads.InterstitialAdController
import com.example.data.FirestoreRepository
import com.example.data.NewsArticle
import com.example.data.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.findActivity
import com.example.ui.auth.signOutUser
import com.example.notifications.NewsCheckWorker
import com.example.notifications.NewsNotificationHelper
import com.example.notifications.NotificationPrefs
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MentorScreen
import com.example.ui.screens.NewsScreen
import com.example.ui.screens.PyqScreen
import com.example.ui.screens.SavedProfileScreen
import com.example.ui.theme.AntiqueGoldSoft
import com.example.ui.theme.InkNavy
import com.example.ui.theme.NitiPathTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

private const val AI_SESSION_LIMIT_SECONDS = 600
private const val AI_TIMER_PREFS = "nitipath_ai_timer"
private const val QUIZ_STATS_PREFS = "nitipath_quiz_stats"

private enum class AppTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY("today", R.string.nav_today, Icons.Filled.Home, Icons.Outlined.Home),
    PYQ("pyq", R.string.nav_pyq, Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
    NEWS("news", R.string.nav_news, Icons.Filled.Newspaper, Icons.Outlined.Newspaper),
    MENTOR("mentor", R.string.nav_mentor, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    SAVED("saved", R.string.nav_saved, Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder)
}

class MainActivity : ComponentActivity() {
    private val openNewsTrigger = androidx.compose.runtime.mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        // Initialize Google Mobile Ads (AdMob) SDK safely
        AdMobManager.initialize(this)

        // Ensure PIB & Current Affairs notification channels exist
        NewsNotificationHelper.ensureChannels(this)

        if (intent?.getStringExtra(NewsNotificationHelper.EXTRA_OPEN_TAB) == NewsNotificationHelper.TAB_NEWS) {
            openNewsTrigger.intValue += 1
        }

        enableEdgeToEdge()
        setContent {
            NitiPathTheme {
                AppContent(openNewsTrigger = openNewsTrigger.intValue)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getStringExtra(NewsNotificationHelper.EXTRA_OPEN_TAB) == NewsNotificationHelper.TAB_NEWS) {
            openNewsTrigger.intValue += 1
        }
    }
}

@Composable
fun AppContent(openNewsTrigger: Int = 0) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val user = currentUser!!
        val uid = user.uid
        key(uid) {
            AuthenticatedShell(
                uid = uid,
                userEmail = user.email.orEmpty(),
                userName = user.displayName.orEmpty(),
                openNewsTrigger = openNewsTrigger
            )
        }
    }
}

@Composable
private fun AuthenticatedShell(
    uid: String,
    userEmail: String,
    userName: String,
    openNewsTrigger: Int = 0
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val interstitialController = remember(context) {
        InterstitialAdController(context.applicationContext).also { it.preload() }
    }

    val viewModel: MainViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                MainViewModel(
                    uid = uid,
                    firestoreRepository = FirestoreRepository(context.applicationContext)
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val attemptsState by viewModel.attemptsState.collectAsStateWithLifecycle()
    val bookmarksState by viewModel.bookmarksState.collectAsStateWithLifecycle()
    val articles by viewModel.newsArticles.collectAsStateWithLifecycle()
    val isNewsLive by viewModel.isNewsLive.collectAsStateWithLifecycle()
    val isNewsLoading by viewModel.isNewsLoading.collectAsStateWithLifecycle()
    val selectedLanguage by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val translations by viewModel.translations.collectAsStateWithLifecycle()
    val examBriefs by viewModel.examBriefs.collectAsStateWithLifecycle()
    val sessionSelections by viewModel.sessionSelections.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isMentorBusy by viewModel.isMentorBusy.collectAsStateWithLifecycle()
    val mentorTrigger by viewModel.pendingMentorTabTrigger.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val bookmarks = (bookmarksState as? UiState.Success)?.data.orEmpty()
    val attempts = (attemptsState as? UiState.Success)?.data.orEmpty()
    val bookmarkedIds = remember(bookmarks) { bookmarks.map { it.id }.toSet() }

    val mergedAnswers = remember(attempts, sessionSelections) {
        val dbMap = attempts.associate { it.questionId to it.selectedOption.toInt() }
        dbMap + sessionSelections
    }

    var currentTab by remember { mutableStateOf(AppTab.TODAY) }
    var selectedArticle by remember { mutableStateOf<NewsArticle?>(null) }
    var lastMentorTrigger by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    val timerPrefs = remember(context) {
        context.getSharedPreferences(AI_TIMER_PREFS, Context.MODE_PRIVATE)
    }
    val timerKey = "remaining_sec_$uid"
    var aiRemainingSeconds by remember(uid) {
        mutableIntStateOf(timerPrefs.getInt(timerKey, AI_SESSION_LIMIT_SECONDS).coerceIn(0, AI_SESSION_LIMIT_SECONDS))
    }
    var adUnlockStatus by remember { mutableStateOf<String?>(null) }
    val isAiLocked = aiRemainingSeconds <= 0

    val quizPrefs = remember(context) {
        context.getSharedPreferences(QUIZ_STATS_PREFS, Context.MODE_PRIVATE)
    }
    val bestQuizKey = "best_score_$uid"
    val completedQuizKey = "completed_count_$uid"
    var bestQuizPercent by remember(uid) {
        mutableIntStateOf(quizPrefs.getInt(bestQuizKey, 0).coerceIn(0, 100))
    }
    var quizzesCompleted by remember(uid) {
        mutableIntStateOf(quizPrefs.getInt(completedQuizKey, 0).coerceAtLeast(0))
    }

    // Important PIB & News Notifications state
    var notificationsGranted by remember {
        mutableStateOf(NewsNotificationHelper.hasNotificationPermission(context))
    }
    var pibAlertsEnabled by remember { mutableStateOf(NotificationPrefs.isPibEnabled(context)) }
    var newsAlertsEnabled by remember { mutableStateOf(NotificationPrefs.isNewsEnabled(context)) }
    var lastOpenNewsTrigger by remember { mutableIntStateOf(0) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = granted && NewsNotificationHelper.hasNotificationPermission(context)
        if (granted && NotificationPrefs.isAnyAlertEnabled(context)) {
            NewsCheckWorker.schedulePeriodicChecks(context)
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !notificationsGranted &&
            !NotificationPrefs.wasPermissionPrompted(context)
        ) {
            NotificationPrefs.markPermissionPrompted(context)
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (notificationsGranted && NotificationPrefs.isAnyAlertEnabled(context)) {
            NewsCheckWorker.schedulePeriodicChecks(context)
        }
    }

    // Open News tab when launched from a PIB or Current Affairs notification
    LaunchedEffect(openNewsTrigger) {
        if (openNewsTrigger > lastOpenNewsTrigger) {
            lastOpenNewsTrigger = openNewsTrigger
            currentTab = AppTab.NEWS
        }
    }

    // Seed baseline or notify newly fetched important live RSS items
    LaunchedEffect(articles, isNewsLive) {
        if (isNewsLive && articles.isNotEmpty()) {
            NewsNotificationHelper.notifyNewImportantArticles(context, articles)
        }
    }

    // Preload interstitial proactively when student is running low on AI time
    LaunchedEffect(aiRemainingSeconds) {
        if (aiRemainingSeconds <= 30) {
            interstitialController.preload()
        }
    }

    // Active 1-second timer while the student uses the Ask AI tab
    LaunchedEffect(currentTab, isAiLocked) {
        if (currentTab == AppTab.MENTOR && !isAiLocked) {
            while (aiRemainingSeconds > 0) {
                delay(1000L)
                aiRemainingSeconds -= 1
                if (aiRemainingSeconds % 5 == 0 || aiRemainingSeconds == 0) {
                    timerPrefs.edit().putInt(timerKey, aiRemainingSeconds).apply()
                }
            }
            // Session hit 10 minutes — automatically show 1 ad if ready
            interstitialController.showForAiUnlock(
                activity = context.findActivity(),
                onUnlocked = {
                    aiRemainingSeconds = AI_SESSION_LIMIT_SECONDS
                    timerPrefs.edit().putInt(timerKey, AI_SESSION_LIMIT_SECONDS).apply()
                    adUnlockStatus = null
                },
                onUnavailable = {
                    adUnlockStatus = interstitialController.lastFailureReasonMessage()
                }
            )
        }
    }

    val requireAiUnlocked: (() -> Unit) -> Unit = { action ->
        if (isAiLocked) {
            currentTab = AppTab.MENTOR
            interstitialController.preload()
        } else {
            action()
        }
    }

    LaunchedEffect(mentorTrigger) {
        if (mentorTrigger > lastMentorTrigger) {
            lastMentorTrigger = mentorTrigger
            currentTab = AppTab.MENTOR
        }
    }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    BackHandler(enabled = currentTab != AppTab.TODAY && selectedArticle == null) {
        currentTab = AppTab.TODAY
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    Column {
                        AdMobBannerBar()
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = InkNavy,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = AntiqueGoldSoft
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.route}")
                                )
                            }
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
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag("rail_${tab.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    Crossfade(targetState = currentTab, label = "tab_crossfade") { tab ->
                        when (tab) {
                            AppTab.TODAY -> {
                                val dailyAnswered = viewModel.dailyDrillQuestions.count { mergedAnswers.containsKey(it.id) }
                                HomeScreen(
                                    profile = profile,
                                    selectedLanguage = selectedLanguage,
                                    dailyQuestion = viewModel.dailyDrillQuestions.first(),
                                    dailyAnsweredCount = dailyAnswered,
                                    articles = articles,
                                    isNewsLive = isNewsLive,
                                    isNewsLoading = isNewsLoading,
                                    bookmarkedIds = bookmarkedIds,
                                    onSelectLanguage = { viewModel.setLanguage(it) },
                                    onStartDailyDrill = { currentTab = AppTab.PYQ },
                                    onOpenNewsTab = { currentTab = AppTab.NEWS },
                                    onOpenArticle = { article ->
                                        selectedArticle = article
                                        currentTab = AppTab.NEWS
                                    },
                                    onToggleBookmarkArticle = { a, saved -> viewModel.toggleArticleBookmark(a, saved) },
                                    onOpenMentorTab = { currentTab = AppTab.MENTOR },
                                    onRefreshNews = { viewModel.refreshNews() }
                                )
                            }

                            AppTab.PYQ -> {
                                PyqScreen(
                                    dailyQuestions = viewModel.dailyDrillQuestions,
                                    selectedAnswers = mergedAnswers,
                                    selectedLanguage = selectedLanguage,
                                    translations = translations,
                                    bookmarkedIds = bookmarkedIds,
                                    bestScorePercent = bestQuizPercent,
                                    quizzesCompleted = quizzesCompleted,
                                    onSelectLanguage = { viewModel.setLanguage(it) },
                                    onAnswerQuestion = { q, opt ->
                                        val beforeCount = viewModel.dailyDrillQuestions.count { mergedAnswers.containsKey(it.id) }
                                        viewModel.answerQuestion(q, opt)
                                        val isDailyQuestion = viewModel.dailyDrillQuestions.any { it.id == q.id }
                                        val wasAnswered = mergedAnswers.containsKey(q.id)
                                        if (isDailyQuestion && !wasAnswered && beforeCount + 1 == viewModel.dailyDrillQuestions.size) {
                                            interstitialController.showIfReady(context.findActivity())
                                        }
                                    },
                                    onTranslateQuestion = { q -> requireAiUnlocked { viewModel.translateQuestion(q) } },
                                    onToggleBookmark = { q, saved -> viewModel.toggleQuestionBookmark(q, saved) },
                                    onAskMentorWhy = { q ->
                                        requireAiUnlocked {
                                            viewModel.askMentor(
                                                "Explain this UPSC ${q.year} Prelims (${q.subject}) question clearly, why option ${('A' + q.correctIndex)} is right, and eliminate the wrong options:\n\n${q.prompt}",
                                                switchToTab = true
                                            )
                                        }
                                    },
                                    onQuizCompleted = { summary ->
                                        val newCompleted = quizzesCompleted + 1
                                        val newBest = maxOf(bestQuizPercent, summary.accuracyPercent)
                                        quizzesCompleted = newCompleted
                                        bestQuizPercent = newBest
                                        quizPrefs.edit()
                                            .putInt(completedQuizKey, newCompleted)
                                            .putInt(bestQuizKey, newBest)
                                            .apply()
                                        interstitialController.showIfReady(context.findActivity())
                                    }
                                )
                            }

                            AppTab.NEWS -> {
                                NewsScreen(
                                    articles = articles,
                                    isNewsLive = isNewsLive,
                                    isNewsLoading = isNewsLoading,
                                    selectedLanguage = selectedLanguage,
                                    translations = translations,
                                    examBriefs = examBriefs,
                                    bookmarkedIds = bookmarkedIds,
                                    selectedArticle = selectedArticle,
                                    onSelectArticle = { selectedArticle = it },
                                    onSelectLanguage = { viewModel.setLanguage(it) },
                                    onRefresh = { viewModel.refreshNews() },
                                    onTranslateArticle = { a -> requireAiUnlocked { viewModel.translateArticle(a) } },
                                    onGenerateBrief = { a -> requireAiUnlocked { viewModel.generateArticleBrief(a) } },
                                    onToggleBookmark = { a, saved -> viewModel.toggleArticleBookmark(a, saved) }
                                )
                            }

                            AppTab.MENTOR -> {
                                MentorScreen(
                                    messages = chatMessages,
                                    isBusy = isMentorBusy,
                                    selectedLanguage = selectedLanguage,
                                    aiRemainingSeconds = aiRemainingSeconds,
                                    isAiLocked = isAiLocked,
                                    adUnlockStatus = adUnlockStatus,
                                    onSelectLanguage = { viewModel.setLanguage(it) },
                                    onSendQuestion = { q -> requireAiUnlocked { viewModel.askMentor(q) } },
                                    onTranslateMessage = { id -> requireAiUnlocked { viewModel.translateChatMessage(id) } },
                                    onWatchAdToUnlock = {
                                        adUnlockStatus = null
                                        interstitialController.showForAiUnlock(
                                            activity = context.findActivity(),
                                            onUnlocked = {
                                                aiRemainingSeconds = AI_SESSION_LIMIT_SECONDS
                                                timerPrefs.edit().putInt(timerKey, AI_SESSION_LIMIT_SECONDS).apply()
                                                adUnlockStatus = null
                                            },
                                            onUnavailable = {
                                                adUnlockStatus = interstitialController.lastFailureReasonMessage()
                                            }
                                        )
                                    },
                                    onFallbackUnlock = {
                                        interstitialController.preload()
                                        adUnlockStatus = null
                                    },
                                    onOpenNetworkSettings = {
                                        try {
                                            context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
                                        } catch (_: Exception) {
                                            try {
                                                context.startActivity(Intent(Settings.ACTION_SETTINGS))
                                            } catch (_: Exception) {
                                                // Ignore if no settings activity exists
                                            }
                                        }
                                    }
                                )
                            }

                            AppTab.SAVED -> {
                                SavedProfileScreen(
                                    profile = profile,
                                    userEmail = userEmail,
                                    userName = userName,
                                    selectedLanguage = selectedLanguage,
                                    bookmarks = bookmarks,
                                    onSelectLanguage = { viewModel.setLanguage(it) },
                                    onSelectTargetYear = { viewModel.setTargetYear(it) },
                                    onDeleteBookmark = { id -> viewModel.removeBookmarkById(id) },
                                    onSignOut = {
                                        signOutUser(
                                            credentialManager = credentialManager,
                                            scope = scope
                                        )
                                    },
                                    notificationsGranted = notificationsGranted,
                                    pibAlertsEnabled = pibAlertsEnabled,
                                    newsAlertsEnabled = newsAlertsEnabled,
                                    onTogglePibAlerts = { enabled ->
                                        pibAlertsEnabled = enabled
                                        NotificationPrefs.setPibEnabled(context, enabled)
                                        if (NotificationPrefs.isAnyAlertEnabled(context) && notificationsGranted) {
                                            NewsCheckWorker.schedulePeriodicChecks(context)
                                        } else if (!NotificationPrefs.isAnyAlertEnabled(context)) {
                                            NewsCheckWorker.cancelChecks(context)
                                        }
                                    },
                                    onToggleNewsAlerts = { enabled ->
                                        newsAlertsEnabled = enabled
                                        NotificationPrefs.setNewsEnabled(context, enabled)
                                        if (NotificationPrefs.isAnyAlertEnabled(context) && notificationsGranted) {
                                            NewsCheckWorker.schedulePeriodicChecks(context)
                                        } else if (!NotificationPrefs.isAnyAlertEnabled(context)) {
                                            NewsCheckWorker.cancelChecks(context)
                                        }
                                    },
                                    onRequestNotificationPermission = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            try {
                                                context.startActivity(
                                                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                    }
                                                )
                                            } catch (_: Exception) {
                                            }
                                        }
                                    },
                                    onSendTestNotification = {
                                        if (!NewsNotificationHelper.hasNotificationPermission(context)) {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                        } else {
                                            val posted = NewsNotificationHelper.sendTestAlert(context)
                                            if (posted) {
                                                android.widget.Toast.makeText(
                                                    context,
                                                    "Test PIB alert sent!",
                                                    android.widget.Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
