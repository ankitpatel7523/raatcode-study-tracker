package com.example

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.ai.configureAppCheck
import com.example.alarm.SoundEffectManager
import com.example.alarm.StudyAlarmScheduler
import com.example.data.FunnySound
import com.example.data.RaatCodeRepository
import com.example.data.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutFromApp
import com.example.ui.screens.AlarmRingingOverlay
import com.example.ui.screens.AlarmSoundsScreen
import com.example.ui.screens.EventsScreen
import com.example.ui.screens.StatsShareScreen
import com.example.ui.screens.SyllabusScreen
import com.example.ui.screens.TimerScreen
import com.example.ui.theme.RaatCodeTheme
import com.example.ui.viewmodel.RaatCodeViewModel
import com.example.widget.RaatCodeWidgetProvider
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    TIMER("Timer", Icons.Rounded.Timer, Icons.Outlined.Timer, "nav_timer"),
    SYLLABUS("Syllabus", Icons.Rounded.MenuBook, Icons.Outlined.MenuBook, "nav_syllabus"),
    ALARM("Alarm", Icons.Rounded.Alarm, Icons.Outlined.Alarm, "nav_alarm"),
    STATS("Stats", Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_stats"),
    EVENTS("Events", Icons.Rounded.Event, Icons.Outlined.Event, "nav_events")
}

class MainActivity : ComponentActivity() {

    private var pendingAlarmSound by mutableStateOf<FunnySound?>(null)
    private var openAlarmTriggerCount by mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)
        StudyAlarmScheduler.ensureNotificationChannel(this)
        handleAlarmIntent(intent)
        enableEdgeToEdge()
        setContent {
            RaatCodeTheme(darkTheme = true) {
                RaatCodeRoot(
                    pendingAlarmSound = pendingAlarmSound,
                    openAlarmTriggerCount = openAlarmTriggerCount,
                    onConsumeAlarmTrigger = { pendingAlarmSound = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAlarmIntent(intent)
    }

    private fun handleAlarmIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(StudyAlarmScheduler.EXTRA_OPEN_ALARM_QUIZ, false) == true) {
            val soundName = intent.getStringExtra(StudyAlarmScheduler.EXTRA_SOUND_NAME)
            pendingAlarmSound = FunnySound.fromRaw(soundName)
            openAlarmTriggerCount++
            intent.removeExtra(StudyAlarmScheduler.EXTRA_OPEN_ALARM_QUIZ)
        }
    }
}

@Composable
private fun RaatCodeRoot(
    pendingAlarmSound: FunnySound?,
    openAlarmTriggerCount: Int,
    onConsumeAlarmTrigger: () -> Unit
) {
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
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            RaatCodeAuthenticatedApp(
                currentUserId = uid,
                userEmail = user.email,
                userDisplayName = user.displayName ?: user.email?.substringBefore("@") ?: "Coder",
                pendingAlarmSound = pendingAlarmSound,
                openAlarmTriggerCount = openAlarmTriggerCount,
                onConsumeAlarmTrigger = onConsumeAlarmTrigger
            )
        }
    }
}

@Composable
private fun RaatCodeAuthenticatedApp(
    currentUserId: String,
    userEmail: String?,
    userDisplayName: String,
    pendingAlarmSound: FunnySound?,
    openAlarmTriggerCount: Int,
    onConsumeAlarmTrigger: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: RaatCodeViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                RaatCodeViewModel(
                    repository = RaatCodeRepository(db, Firebase.auth),
                    currentUserId = currentUserId,
                    onPlayEffect = { sound -> SoundEffectManager.playEffect(app, sound) },
                    onPlayAchievement = { sound -> SoundEffectManager.playAchievement(app, sound) },
                    onPlayWrongAnswer = { sound -> SoundEffectManager.playWrongAnswer(app, sound) },
                    onPlayFocusStart = { SoundEffectManager.playFocusStart(app) },
                    onStartAlarmLoop = { sound -> SoundEffectManager.startAlarmLoop(app, sound) },
                    onStopAlarm = { SoundEffectManager.stopAlarm() },
                    onToggleAmbientRain = { SoundEffectManager.toggleAmbientRain(app) },
                    onReleaseSounds = { SoundEffectManager.releaseAll() },
                    currentUserDisplayName = userDisplayName
                )
            }
        }
    )

    val preferencesUi by viewModel.preferencesState.collectAsStateWithLifecycle()
    val categoriesUi by viewModel.categoriesState.collectAsStateWithLifecycle()
    val topicsUi by viewModel.topicsState.collectAsStateWithLifecycle()
    val eventsUi by viewModel.eventsState.collectAsStateWithLifecycle()
    val quizHistoryUi by viewModel.quizHistoryState.collectAsStateWithLifecycle()
    val studyRoomsUi by viewModel.studyRoomsState.collectAsStateWithLifecycle()
    val stats by viewModel.streakStats.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val alarmOverlay by viewModel.alarmOverlay.collectAsStateWithLifecycle()
    val aiTutorState by viewModel.aiTutorState.collectAsStateWithLifecycle()
    val aiQuizLoading by viewModel.aiQuizLoading.collectAsStateWithLifecycle()
    val keepScreenOn by viewModel.keepScreenOn.collectAsStateWithLifecycle()
    val ambientRainOn by viewModel.ambientRainOn.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val seedingDone by viewModel.seedingDone.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(AppTab.TIMER) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    val unlockedBadgeCount = stats.badges.count { it.unlocked }
    LaunchedEffect(unlockedBadgeCount) {
        if (SoundEffectManager.checkBadgeUnlock(unlockedBadgeCount)) {
            val newestBadge = stats.badges.lastOrNull { it.unlocked }
            SoundEffectManager.playAchievement(context, FunnySound.HORN)
            if (newestBadge != null) {
                viewModel.showMessage("Badge Unlocked: ${newestBadge.days} Din — ${newestBadge.title}!")
            }
        }
    }

    DisposableEffect(currentUserId) {
        SoundEffectManager.resetBadgeTracker()
        onDispose {
            SoundEffectManager.resetBadgeTracker()
        }
    }

    LaunchedEffect(openAlarmTriggerCount) {
        if (pendingAlarmSound != null && openAlarmTriggerCount > 0) {
            viewModel.triggerAlarmOverlay(pendingAlarmSound)
            onConsumeAlarmTrigger()
        }
    }

    // Back from secondary tabs returns to Timer home
    BackHandler(enabled = currentTab != AppTab.TIMER && !alarmOverlay.active) {
        currentTab = AppTab.TIMER
    }

    val preferences = (preferencesUi as? UiState.Success)?.data
    val categories = (categoriesUi as? UiState.Success)?.data.orEmpty()
    val topics = (topicsUi as? UiState.Success)?.data.orEmpty()
    val events = (eventsUi as? UiState.Success)?.data.orEmpty()
    val quizHistory = (quizHistoryUi as? UiState.Success)?.data.orEmpty()
    val studyRooms = (studyRoomsUi as? UiState.Success)?.data.orEmpty()

    // Keep screen awake during Focus Lock sessions
    DisposableEffect(context, keepScreenOn) {
        val window = (context as? Activity)?.window
        if (keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Update Home Screen Widget whenever streak/study progress/topics change
    LaunchedEffect(stats.currentStreak, stats.todayStudiedMinutes, stats.todayTargetMinutes, stats.missedYesterday, topics) {
        val pythonDone = topics.count { it.categoryId == "python" && it.completed }
        val pythonTotal = topics.count { it.categoryId == "python" }.coerceAtLeast(60)
        RaatCodeWidgetProvider.updateWidget(
            context = context,
            streakDays = stats.currentStreak,
            studiedMinutes = stats.todayStudiedMinutes,
            targetMinutes = stats.todayTargetMinutes,
            pythonDone = pythonDone,
            pythonTotal = pythonTotal,
            penaltyActive = stats.missedYesterday
        )
    }

    // Schedule 3-day & 1-day pre-reminders for upcoming hackathons/events
    LaunchedEffect(events) {
        events.forEach { evt ->
            StudyAlarmScheduler.scheduleEventPreReminders(
                context = context,
                eventId = evt.id,
                eventName = evt.name,
                eventDateKey = evt.eventDate
            )
        }
    }

    // Handle incoming funny friend nudges in study rooms
    LaunchedEffect(studyRooms) {
        viewModel.handleIncomingNudges(studyRooms)
    }

    // Ensure daily alarm is scheduled once preferences load
    LaunchedEffect(preferences?.alarmHour, preferences?.alarmMinute, preferences?.alarmEnabled, preferences?.selectedSound) {
        if (preferences != null) {
            if (preferences.alarmEnabled) {
                StudyAlarmScheduler.scheduleDailyAlarm(
                    context = context,
                    hour = preferences.alarmHour.toInt(),
                    minute = preferences.alarmMinute.toInt(),
                    sound = FunnySound.fromRaw(preferences.selectedSound)
                )
            } else {
                StudyAlarmScheduler.cancelDailyAlarm(context)
            }
        }
    }

    if (alarmOverlay.active) {
        AlarmRingingOverlay(
            state = alarmOverlay,
            aiQuizLoading = aiQuizLoading,
            onRefreshQuiz = { viewModel.refreshAlarmQuiz() },
            onGenerateAiQuiz = { viewModel.generateAiAlarmQuiz() },
            onQuizAttempt = { selectedIdx, correct ->
                viewModel.recordQuizAttempt(
                    quiz = alarmOverlay.quiz,
                    selectedIndex = selectedIdx,
                    correct = correct,
                    source = "ALARM"
                )
            },
            onSolvedDismiss = { viewModel.dismissAlarmOverlay(snoozed = false) },
            onSnoozeCaught = {
                StudyAlarmScheduler.scheduleSnoozeAlarm(context, alarmOverlay.sound, minutes = 5)
                viewModel.dismissAlarmOverlay(snoozed = true)
            }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag(tab.testTag),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (!seedingDone && topics.isEmpty() && categories.isEmpty()) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "60-day Python syllabus taiyaar ho raha hai...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 12.dp)
                            )
                        }
                    } else {
                        when (currentTab) {
                            AppTab.TIMER -> TimerScreen(
                                timerState = timerState,
                                stats = stats,
                                preferences = preferences,
                                topics = topics,
                                keepScreenOn = keepScreenOn,
                                ambientRainOn = ambientRainOn,
                                onSelectFocusMode = { mode -> viewModel.setFocusMode(mode) },
                                onToggleKeepScreenOn = { viewModel.toggleKeepScreenOn() },
                                onToggleAmbientRain = { viewModel.toggleAmbientRain() },
                                onToggleTimer = { viewModel.toggleTimer() },
                                onResetTimer = { viewModel.resetTimer() },
                                onSaveSession = { viewModel.saveCurrentSession() },
                                onQuickLogMinutes = { mins -> viewModel.quickLogMinutes(mins) },
                                onTriggerAlarmPreview = { viewModel.triggerAlarmOverlay() },
                                onOpenAlarmTab = { currentTab = AppTab.ALARM }
                            )

                            AppTab.SYLLABUS -> SyllabusScreen(
                                categories = categories,
                                topics = topics,
                                quizHistory = quizHistory,
                                aiTutorState = aiTutorState,
                                aiQuizLoading = aiQuizLoading,
                                onAddCategory = { name, hex -> viewModel.addCustomCategory(name, hex) },
                                onDeleteCategory = { cat -> viewModel.deleteCustomCategory(cat) },
                                onAddTopic = { title, cat, day, notes -> viewModel.addTopic(title, cat, day, notes) },
                                onAddTopicsBatch = { items, cat, notes ->
                                    viewModel.addTopicsBatch(items, cat, notes)
                                },
                                onToggleTopicCompleted = { topic, done, passed ->
                                    viewModel.markTopicCompleted(topic, done, passed)
                                },
                                onDeleteTopic = { topic -> viewModel.deleteTopic(topic) },
                                onSaveTopicDetails = { topic, notes, snippet, link ->
                                    viewModel.saveTopicDetails(topic, notes, snippet, link)
                                },
                                onRecordQuizAttempt = { quiz, idx, ok, source ->
                                    viewModel.recordQuizAttempt(quiz, idx, ok, source)
                                },
                                onMarkQuizMastered = { recordId, idx ->
                                    viewModel.markQuizHistoryMastered(recordId, idx)
                                },
                                onAskAiTutor = { title, doubt -> viewModel.askAiTutor(title, doubt) },
                                onClearAiTutor = { viewModel.clearAiTutor() },
                                onGenerateAiQuiz = { hint, day, onRes ->
                                    viewModel.generateAiQuiz(hint, day, onRes)
                                },
                                onShowMessage = { msg -> viewModel.showMessage(msg) }
                            )

                            AppTab.ALARM -> AlarmSoundsScreen(
                                preferences = preferences,
                                onSaveAlarm = { h, m, enabled -> viewModel.updateAlarmSettings(h, m, enabled) },
                                onSelectSound = { sound -> viewModel.selectFunnySound(sound, preview = true) },
                                onTogglePenaltyTest = { enabled -> viewModel.togglePenaltyTestOverride(enabled) },
                                onTriggerAlarmNow = { viewModel.triggerAlarmOverlay() }
                            )

                            AppTab.STATS -> StatsShareScreen(
                                stats = stats,
                                topics = topics,
                                quizHistory = quizHistory,
                                studyRooms = studyRooms,
                                currentUserId = currentUserId,
                                userEmail = userEmail,
                                onCreateRoom = { name -> viewModel.createStudyRoom(name) },
                                onJoinRoom = { code -> viewModel.joinStudyRoom(code) },
                                onSyncMyStats = { viewModel.syncMyStatsToRooms() },
                                onSendNudge = { room, targetUid, sound ->
                                    viewModel.sendRoomNudge(room, targetUid, sound)
                                },
                                onLeaveRoom = { room -> viewModel.leaveStudyRoom(room) },
                                onShowMessage = { msg -> viewModel.showMessage(msg) },
                                onSignOut = {
                                    signOutFromApp(credentialManager, scope)
                                }
                            )

                            AppTab.EVENTS -> EventsScreen(
                                events = events,
                                onAddEvent = { name, date, link, img, notes ->
                                    viewModel.addEvent(name, date, link, img, notes)
                                },
                                onDeleteEvent = { evt ->
                                    StudyAlarmScheduler.cancelEventPreReminders(context, evt.id)
                                    viewModel.deleteEvent(evt)
                                },
                                onShowMessage = { msg -> viewModel.showMessage(msg) }
                            )
                        }
                    }
                }
            }
        }
    }
}
