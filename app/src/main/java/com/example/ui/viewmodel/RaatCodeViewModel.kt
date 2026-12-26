package com.example.ui.viewmodel

import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.RaatCodeAiService
import com.example.data.AiTutorUiState
import com.example.data.DailyLog
import com.example.data.DateUtils
import com.example.data.FocusMode
import com.example.data.FunnySound
import com.example.data.HackathonEvent
import com.example.data.PythonQuizBank
import com.example.data.QuizHistoryItem
import com.example.data.QuizQuestion
import com.example.data.RaatCodeRepository
import com.example.data.StreakCalculator
import com.example.data.StreakStats
import com.example.data.StudyCategory
import com.example.data.StudyRoom
import com.example.data.StudyRoomMemberEntry
import com.example.data.StudyTopic
import com.example.data.UiState
import com.example.data.UserPreferences
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TimerUiState(
    val running: Boolean = false,
    val elapsedSeconds: Long = 0L,
    val focusMode: FocusMode = FocusMode.NIGHT_2H,
    val pomodoroIsBreak: Boolean = false,
    val pomodoroSecondsLeft: Long = FocusMode.NIGHT_2H.focusSeconds
)

data class AlarmOverlayState(
    val active: Boolean = false,
    val sound: FunnySound = FunnySound.BOING,
    val quiz: QuizQuestion = PythonQuizBank.questions.first()
)

class RaatCodeViewModel(
    private val repository: RaatCodeRepository,
    private val currentUserId: String,
    private val onPlayEffect: (FunnySound) -> Unit = {},
    private val onPlayAchievement: (FunnySound) -> Unit = {},
    private val onPlayWrongAnswer: (FunnySound) -> Unit = {},
    private val onPlayFocusStart: () -> Unit = {},
    private val onStartAlarmLoop: (FunnySound) -> Unit = {},
    private val onStopAlarm: () -> Unit = {},
    private val onToggleAmbientRain: () -> Boolean = { false },
    private val onReleaseSounds: () -> Unit = {},
    private val currentUserDisplayName: String = "Coder"
) : ViewModel() {

    private fun <T> safeUiStateFlow(
        source: kotlinx.coroutines.flow.Flow<T>,
        fallbackMessage: String
    ): StateFlow<UiState<T>> = source
        .map<T, UiState<T>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, fallbackMessage, rootError)
            emit(UiState.Error(rootError.message ?: fallbackMessage))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val preferencesState: StateFlow<UiState<UserPreferences?>> =
        safeUiStateFlow(repository.observePreferences(currentUserId), "Failed to load preferences")

    val dailyLogsState: StateFlow<UiState<List<DailyLog>>> =
        safeUiStateFlow(repository.observeDailyLogs(currentUserId), "Failed to load study logs")

    val categoriesState: StateFlow<UiState<List<StudyCategory>>> =
        safeUiStateFlow(repository.observeCategories(currentUserId), "Failed to load categories")

    val topicsState: StateFlow<UiState<List<StudyTopic>>> =
        safeUiStateFlow(repository.observeTopics(currentUserId), "Failed to load topics")

    val eventsState: StateFlow<UiState<List<HackathonEvent>>> =
        safeUiStateFlow(repository.observeEvents(currentUserId), "Failed to load events")

    val quizHistoryState: StateFlow<UiState<List<QuizHistoryItem>>> =
        safeUiStateFlow(repository.observeQuizHistory(currentUserId), "Failed to load quiz history")

    val studyRoomsState: StateFlow<UiState<List<StudyRoom>>> =
        safeUiStateFlow(repository.observeStudyRooms(currentUserId), "Failed to load study rooms")

    val streakStats: StateFlow<StreakStats> = combine(dailyLogsState, preferencesState) { logsUi, prefsUi ->
        val logs = (logsUi as? UiState.Success)?.data ?: emptyList()
        val prefs = (prefsUi as? UiState.Success)?.data
        StreakCalculator.compute(logs, prefs)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = StreakCalculator.compute(emptyList(), null)
    )

    private val _timerState = MutableStateFlow(TimerUiState())
    val timerState: StateFlow<TimerUiState> = _timerState.asStateFlow()

    private val _alarmOverlay = MutableStateFlow(AlarmOverlayState())
    val alarmOverlay: StateFlow<AlarmOverlayState> = _alarmOverlay.asStateFlow()

    private val _aiTutorState = MutableStateFlow<AiTutorUiState>(AiTutorUiState.Idle)
    val aiTutorState: StateFlow<AiTutorUiState> = _aiTutorState.asStateFlow()

    private val _aiQuizLoading = MutableStateFlow(false)
    val aiQuizLoading: StateFlow<Boolean> = _aiQuizLoading.asStateFlow()

    private val _keepScreenOn = MutableStateFlow(false)
    val keepScreenOn: StateFlow<Boolean> = _keepScreenOn.asStateFlow()

    private val _ambientRainOn = MutableStateFlow(false)
    val ambientRainOn: StateFlow<Boolean> = _ambientRainOn.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _seedingDone = MutableStateFlow(false)
    val seedingDone: StateFlow<Boolean> = _seedingDone.asStateFlow()

    private var timerJob: Job? = null
    private var tutorJob: Job? = null
    private var accumulatedSecondsBeforeRun: Long = 0L
    private var runStartRealtimeMs: Long = 0L
    private var pomoPhaseElapsedBeforeRun: Long = 0L
    private var lastHandledNudgeToken: String = ""

    init {
        viewModelScope.launch {
            repository.ensureSeeded(currentUserId)
                .onFailure {
                    _snackbarMessage.value = "Initial syllabus sync failed: ${it.localizedMessage}"
                }
            _seedingDone.value = true
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun toggleTimer() {
        if (_timerState.value.running) {
            pauseTimer()
        } else {
            startTimer()
        }
    }

    fun setFocusMode(mode: FocusMode) {
        pomoPhaseElapsedBeforeRun = 0L
        val cur = _timerState.value
        _timerState.value = cur.copy(
            focusMode = mode,
            pomodoroIsBreak = false,
            pomodoroSecondsLeft = mode.focusSeconds
        )
        _snackbarMessage.value = when (mode) {
            FocusMode.NIGHT_2H -> "Night 2h Free Mode active"
            FocusMode.POMO_25_5 -> "Pomodoro 25/5 Focus Mode ready!"
            FocusMode.POMO_50_10 -> "Deep Work 50/10 Mode ready!"
        }
    }

    fun toggleKeepScreenOn() {
        val next = !_keepScreenOn.value
        _keepScreenOn.value = next
        _snackbarMessage.value = if (next) "Screen awake rahegi during focus!" else "Normal screen timeout restored"
    }

    fun toggleAmbientRain() {
        val active = onToggleAmbientRain()
        _ambientRainOn.value = active
        _snackbarMessage.value = if (active) "Ambient rain / lo-fi ON" else "Ambient rain OFF"
    }

    fun startTimer() {
        if (_timerState.value.running) return
        runStartRealtimeMs = SystemClock.elapsedRealtime()
        accumulatedSecondsBeforeRun = _timerState.value.elapsedSeconds
        val cur = _timerState.value
        val curPhaseDur = if (cur.pomodoroIsBreak) cur.focusMode.breakSeconds else cur.focusMode.focusSeconds
        pomoPhaseElapsedBeforeRun = (curPhaseDur - cur.pomodoroSecondsLeft).coerceAtLeast(0L)
        _timerState.value = cur.copy(running = true)
        onPlayFocusStart()
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                val delta = (SystemClock.elapsedRealtime() - runStartRealtimeMs) / 1000L
                val stateNow = _timerState.value
                val nextElapsed = accumulatedSecondsBeforeRun + delta
                val mode = stateNow.focusMode
                if (mode != FocusMode.NIGHT_2H) {
                    val phaseDuration = if (stateNow.pomodoroIsBreak) mode.breakSeconds else mode.focusSeconds
                    val phaseElapsed = pomoPhaseElapsedBeforeRun + delta
                    if (phaseElapsed >= phaseDuration) {
                        val nextIsBreak = !stateNow.pomodoroIsBreak
                        val nextDur = if (nextIsBreak) mode.breakSeconds else mode.focusSeconds
                        runStartRealtimeMs = SystemClock.elapsedRealtime()
                        accumulatedSecondsBeforeRun = nextElapsed
                        pomoPhaseElapsedBeforeRun = 0L
                        _timerState.value = stateNow.copy(
                            elapsedSeconds = nextElapsed,
                            pomodoroIsBreak = nextIsBreak,
                            pomodoroSecondsLeft = nextDur
                        )
                        if (nextIsBreak) {
                            onPlayAchievement(FunnySound.GIGGLE)
                            _snackbarMessage.value = "Focus block done! Chhota break le lo!"
                        } else {
                            onPlayAchievement(FunnySound.SQUEAK)
                            _snackbarMessage.value = "Break khatam! Wapas code pe!"
                        }
                    } else {
                        _timerState.value = stateNow.copy(
                            elapsedSeconds = nextElapsed,
                            pomodoroSecondsLeft = (phaseDuration - phaseElapsed).coerceAtLeast(0L)
                        )
                    }
                } else {
                    _timerState.value = stateNow.copy(
                        elapsedSeconds = nextElapsed,
                        pomodoroSecondsLeft = (mode.focusSeconds - nextElapsed).coerceAtLeast(0L)
                    )
                }
                delay(1000L)
            }
        }
    }

    fun pauseTimer() {
        timerJob?.cancel()
        timerJob = null
        val cur = _timerState.value
        if (cur.running) {
            val delta = (SystemClock.elapsedRealtime() - runStartRealtimeMs) / 1000L
            accumulatedSecondsBeforeRun += delta
            pomoPhaseElapsedBeforeRun += delta
            _timerState.value = cur.copy(
                running = false,
                elapsedSeconds = accumulatedSecondsBeforeRun
            )
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        timerJob = null
        accumulatedSecondsBeforeRun = 0L
        pomoPhaseElapsedBeforeRun = 0L
        val mode = _timerState.value.focusMode
        _timerState.value = TimerUiState(
            running = false,
            elapsedSeconds = 0L,
            focusMode = mode,
            pomodoroIsBreak = false,
            pomodoroSecondsLeft = mode.focusSeconds
        )
    }

    fun saveCurrentSession() {
        pauseTimer()
        val elapsedMin = ((_timerState.value.elapsedSeconds + 59L) / 60L).toInt().coerceAtLeast(0)
        if (elapsedMin <= 0) {
            _snackbarMessage.value = "Pehle kam se kam 1 minute timer chalao ya Quick Log use karo!"
            return
        }
        val stats = streakStats.value
        val alreadyMetGoal = stats.todayStudiedMinutes >= stats.todayTargetMinutes
        val crossesGoal = !alreadyMetGoal && (stats.todayStudiedMinutes + elapsedMin) >= stats.todayTargetMinutes
        viewModelScope.launch {
            repository.logStudyMinutes(
                userId = currentUserId,
                dateKey = DateUtils.todayKey(),
                addMinutes = elapsedMin,
                targetMinutes = stats.todayTargetMinutes,
                penaltyActive = stats.missedYesterday
            ).onSuccess {
                resetTimer()
                if (crossesGoal) {
                    onPlayAchievement(FunnySound.HORN)
                    _snackbarMessage.value = "Goal Poora! ${elapsedMin} min save — streak safe hai!"
                } else {
                    onPlayAchievement(FunnySound.GIGGLE)
                    _snackbarMessage.value = "${elapsedMin} min save ho gaye! Keep coding!"
                }
            }.onFailure {
                _snackbarMessage.value = "Session save failed: ${it.localizedMessage}"
            }
        }
    }

    fun quickLogMinutes(minutes: Int) {
        val stats = streakStats.value
        val alreadyMetGoal = stats.todayStudiedMinutes >= stats.todayTargetMinutes
        val crossesGoal = !alreadyMetGoal && (stats.todayStudiedMinutes + minutes) >= stats.todayTargetMinutes
        viewModelScope.launch {
            repository.logStudyMinutes(
                userId = currentUserId,
                dateKey = DateUtils.todayKey(),
                addMinutes = minutes,
                targetMinutes = stats.todayTargetMinutes,
                penaltyActive = stats.missedYesterday
            ).onSuccess {
                if (crossesGoal) {
                    onPlayAchievement(FunnySound.HORN)
                    _snackbarMessage.value = "Goal achieved! +${DateUtils.formatMinutesCompact(minutes)} logged!"
                } else {
                    onPlayAchievement(FunnySound.SQUEAK)
                    _snackbarMessage.value = "+${DateUtils.formatMinutesCompact(minutes)} aaj ke progress mein add ho gaya!"
                }
            }.onFailure {
                _snackbarMessage.value = "Log failed: ${it.localizedMessage}"
            }
        }
    }

    fun updateAlarmSettings(hour: Int, minute: Int, enabled: Boolean, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateAlarmSettings(currentUserId, hour, minute, enabled)
                .onSuccess {
                    onSaved()
                    _snackbarMessage.value = if (enabled) {
                        "Alarm set for ${DateUtils.formatAlarmTime(hour, minute)}"
                    } else {
                        "Alarm band kar diya gaya"
                    }
                }
                .onFailure {
                    _snackbarMessage.value = "Alarm update failed: ${it.localizedMessage}"
                }
        }
    }

    fun selectFunnySound(sound: FunnySound, preview: Boolean = true) {
        if (preview) {
            onPlayEffect(sound)
        }
        viewModelScope.launch {
            repository.updateSelectedSound(currentUserId, sound)
                .onSuccess {
                    _snackbarMessage.value = "Alarm sound: ${sound.displayName} (${sound.hindiLabel})"
                }
                .onFailure {
                    _snackbarMessage.value = "Sound save failed: ${it.localizedMessage}"
                }
        }
    }

    fun togglePenaltyTestOverride(enabled: Boolean) {
        viewModelScope.launch {
            repository.updatePenaltyTestOverride(currentUserId, enabled)
                .onSuccess {
                    _snackbarMessage.value = if (enabled) {
                        "4-Hour Catch-up Penalty Mode ON!"
                    } else {
                        "Normal 2-Hour Night Goal restored"
                    }
                }
                .onFailure {
                    _snackbarMessage.value = "Update failed: ${it.localizedMessage}"
                }
        }
    }

    fun triggerAlarmOverlay(overrideSound: FunnySound? = null) {
        val currentPrefs = (preferencesState.value as? UiState.Success)?.data
        val sound = overrideSound ?: FunnySound.fromRaw(currentPrefs?.selectedSound)
        _alarmOverlay.value = AlarmOverlayState(
            active = true,
            sound = sound,
            quiz = PythonQuizBank.randomAlarmQuiz()
        )
        onStartAlarmLoop(sound)
    }

    fun refreshAlarmQuiz() {
        val cur = _alarmOverlay.value
        _alarmOverlay.value = cur.copy(
            quiz = PythonQuizBank.randomAlarmQuiz(excludeId = cur.quiz.id)
        )
    }

    fun dismissAlarmOverlay(snoozed: Boolean) {
        onStopAlarm()
        _alarmOverlay.value = _alarmOverlay.value.copy(active = false)
        if (snoozed) {
            onPlayWrongAnswer(FunnySound.RONA)
            _snackbarMessage.value = "5 min snooze mila! Agli baar seedha padhai!"
        } else {
            onPlayAchievement(FunnySound.HORN)
            _snackbarMessage.value = "Shabash! Quiz pass hua, alarm band — ab padhai shuru!"
        }
    }

    fun addCustomCategory(name: String, colorHex: String) {
        val existingCount = (categoriesState.value as? UiState.Success)?.data?.size ?: 5
        viewModelScope.launch {
            repository.addCustomCategory(currentUserId, name, colorHex, existingCount.toLong() + 1L)
                .onSuccess { _snackbarMessage.value = "Category '$name' add ho gayi!" }
                .onFailure { _snackbarMessage.value = "Category add failed: ${it.localizedMessage}" }
        }
    }

    fun deleteCustomCategory(category: StudyCategory) {
        val topics = (topicsState.value as? UiState.Success)?.data
            ?.filter { it.categoryId == category.id } ?: emptyList()
        viewModelScope.launch {
            repository.deleteCustomCategory(currentUserId, category.id, topics)
                .onSuccess { _snackbarMessage.value = "Category '${category.name}' delete ho gayi" }
                .onFailure { _snackbarMessage.value = "Delete failed: ${it.localizedMessage}" }
        }
    }

    fun addTopic(title: String, category: StudyCategory, dayNumber: Int, notes: String) {
        val existingCount = (topicsState.value as? UiState.Success)?.data?.size ?: 0
        viewModelScope.launch {
            repository.addTopic(currentUserId, title, category, dayNumber, notes, existingCount.toLong() + 10L)
                .onSuccess { _snackbarMessage.value = "Topic add ho gaya!" }
                .onFailure { _snackbarMessage.value = "Topic add failed: ${it.localizedMessage}" }
        }
    }

    fun addTopicsBatch(items: List<Pair<String, Int>>, category: StudyCategory, notes: String) {
        val existingCount = (topicsState.value as? UiState.Success)?.data?.size ?: 0
        val startSort = existingCount.toLong() + 10L
        viewModelScope.launch {
            repository.addTopicsBatch(currentUserId, items, category, notes, startSort)
                .onSuccess { count ->
                    if (count > 1) {
                        onPlayAchievement(FunnySound.SQUEAK)
                        _snackbarMessage.value = "$count topics ek saath add ho gaye!"
                    } else {
                        _snackbarMessage.value = "Topic add ho gaya!"
                    }
                }
                .onFailure { _snackbarMessage.value = "Topics add failed: ${it.localizedMessage}" }
        }
    }

    fun markTopicCompleted(topic: StudyTopic, completed: Boolean, quizPassed: Boolean) {
        viewModelScope.launch {
            repository.setTopicCompleted(currentUserId, topic.id, completed, quizPassed)
                .onSuccess {
                    if (completed) {
                        if (quizPassed) {
                            onPlayAchievement(FunnySound.HORN)
                        } else {
                            onPlayAchievement(FunnySound.GIGGLE)
                        }
                        _snackbarMessage.value = "Completed: ${topic.title}"
                    }
                }
                .onFailure {
                    _snackbarMessage.value = "Update failed: ${it.localizedMessage}"
                }
        }
    }

    fun deleteTopic(topic: StudyTopic) {
        viewModelScope.launch {
            repository.deleteTopic(currentUserId, topic.id)
                .onSuccess { _snackbarMessage.value = "Topic delete ho gaya" }
                .onFailure { _snackbarMessage.value = "Delete failed: ${it.localizedMessage}" }
        }
    }

    fun addEvent(name: String, eventDate: String, eventLink: String, imageRef: String, notes: String) {
        viewModelScope.launch {
            repository.addEvent(currentUserId, name, eventDate, eventLink, imageRef, notes)
                .onSuccess { _snackbarMessage.value = "Event reminder save ho gaya!" }
                .onFailure { _snackbarMessage.value = "Event save failed: ${it.localizedMessage}" }
        }
    }

    fun deleteEvent(event: HackathonEvent) {
        viewModelScope.launch {
            repository.deleteEvent(currentUserId, event.id)
                .onSuccess { _snackbarMessage.value = "Event delete ho gaya" }
                .onFailure { _snackbarMessage.value = "Delete failed: ${it.localizedMessage}" }
        }
    }

    fun saveTopicDetails(topic: StudyTopic, notes: String, codeSnippet: String, resourceLink: String) {
        viewModelScope.launch {
            repository.updateTopicDetails(currentUserId, topic.id, notes, codeSnippet, resourceLink)
                .onSuccess { _snackbarMessage.value = "Notes & snippet save ho gaye!" }
                .onFailure { _snackbarMessage.value = "Save failed: ${it.localizedMessage}" }
        }
    }

    fun recordQuizAttempt(quiz: QuizQuestion, selectedIndex: Int, correct: Boolean, source: String) {
        viewModelScope.launch {
            repository.recordQuizAttempt(currentUserId, quiz, selectedIndex, correct, source)
                .onFailure { Log.w(TAG, "Quiz history log failed", it) }
        }
    }

    fun markQuizHistoryMastered(recordId: String, selectedIndex: Int) {
        viewModelScope.launch {
            repository.markQuizHistoryMastered(currentUserId, recordId, selectedIndex)
                .onSuccess {
                    onPlayAchievement(FunnySound.GIGGLE)
                    _snackbarMessage.value = "Revision mastered! Shabash!"
                }
                .onFailure { _snackbarMessage.value = "Update failed: ${it.localizedMessage}" }
        }
    }

    fun askAiTutor(topicTitle: String, doubt: String) {
        tutorJob?.cancel()
        _aiTutorState.value = AiTutorUiState.Loading
        tutorJob = viewModelScope.launch {
            try {
                var latestText = ""
                RaatCodeAiService.explainTopicStream(topicTitle, doubt).collect { cumulative ->
                    if (cumulative.isNotBlank()) {
                        latestText = cumulative
                        _aiTutorState.value = AiTutorUiState.Streaming(topicTitle, cumulative)
                    }
                }
                if (latestText.isNotBlank()) {
                    _aiTutorState.value = AiTutorUiState.Success(topicTitle, latestText)
                } else {
                    _aiTutorState.value = AiTutorUiState.Error("AI tutor se response empty aaya.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI tutor failed", e)
                _aiTutorState.value = AiTutorUiState.Error(
                    e.localizedMessage ?: "AI Tutor unavailable hai. Thodi der baad try karo."
                )
            }
        }
    }

    fun clearAiTutor() {
        tutorJob?.cancel()
        tutorJob = null
        _aiTutorState.value = AiTutorUiState.Idle
    }

    fun generateAiQuiz(topicHint: String, dayNumber: Int = 0, onResult: (QuizQuestion) -> Unit) {
        if (_aiQuizLoading.value) return
        _aiQuizLoading.value = true
        viewModelScope.launch {
            try {
                RaatCodeAiService.generateQuizQuestion(topicHint, dayNumber)
                    .onSuccess { quiz ->
                        onPlayAchievement(FunnySound.SQUEAK)
                        onResult(quiz)
                    }
                    .onFailure { err ->
                        Log.e(TAG, "AI quiz generation failed", err)
                        _snackbarMessage.value = "AI Quiz error: ${err.localizedMessage ?: "Retry karo"}"
                    }
            } finally {
                _aiQuizLoading.value = false
            }
        }
    }

    fun generateAiAlarmQuiz() {
        generateAiQuiz(topicHint = "Python loops, dicts, lists, or functions", dayNumber = 15) { fresh ->
            _alarmOverlay.value = _alarmOverlay.value.copy(quiz = fresh)
        }
    }

    private fun buildMyRoomEntry(): StudyRoomMemberEntry {
        val stats = streakStats.value
        val topics = (topicsState.value as? UiState.Success)?.data.orEmpty()
        val pythonDone = topics.count { it.categoryId == "python" && it.completed }.toLong()
        return StudyRoomMemberEntry(
            displayName = currentUserDisplayName.ifBlank { "Coder" },
            todayMinutes = stats.todayStudiedMinutes.toLong(),
            streakDays = stats.currentStreak.toLong(),
            pythonDone = pythonDone,
            updatedAtMs = System.currentTimeMillis()
        )
    }

    fun createStudyRoom(name: String) {
        viewModelScope.launch {
            repository.createStudyRoom(currentUserId, name, buildMyRoomEntry())
                .onSuccess { code ->
                    onPlayAchievement(FunnySound.GIGGLE)
                    _snackbarMessage.value = "Study Room ready! Invite Code: $code"
                }
                .onFailure { _snackbarMessage.value = "Room create failed: ${it.localizedMessage}" }
        }
    }

    fun joinStudyRoom(code: String) {
        viewModelScope.launch {
            repository.joinStudyRoom(currentUserId, code, buildMyRoomEntry())
                .onSuccess { roomName ->
                    onPlayAchievement(FunnySound.HORN)
                    _snackbarMessage.value = "Joined '$roomName'!"
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Join failed" }
        }
    }

    fun syncMyStatsToRooms() {
        val rooms = (studyRoomsState.value as? UiState.Success)?.data.orEmpty()
        if (rooms.isEmpty()) {
            _snackbarMessage.value = "Pehle koi Study Room join ya create karo!"
            return
        }
        val entry = buildMyRoomEntry()
        viewModelScope.launch {
            var ok = 0
            rooms.forEach { room ->
                val id = room.code.ifBlank { room.id }
                if (repository.syncMyRoomEntry(currentUserId, id, entry).isSuccess) {
                    ok++
                }
            }
            _snackbarMessage.value = if (ok > 0) "Leaderboard stats synced!" else "Sync failed"
        }
    }

    fun sendRoomNudge(room: StudyRoom, targetUid: String, sound: FunnySound) {
        val roomId = room.code.ifBlank { room.id }
        viewModelScope.launch {
            repository.sendRoomNudge(currentUserId, roomId, targetUid, currentUserDisplayName, sound)
                .onSuccess {
                    onPlayEffect(sound)
                    _snackbarMessage.value = "${sound.displayName} nudge bhej diya!"
                }
                .onFailure { _snackbarMessage.value = "Nudge failed: ${it.localizedMessage}" }
        }
    }

    fun leaveStudyRoom(room: StudyRoom) {
        viewModelScope.launch {
            repository.leaveStudyRoom(currentUserId, room)
                .onSuccess { _snackbarMessage.value = "Room '${room.name}' chhod diya." }
                .onFailure { _snackbarMessage.value = "Leave failed: ${it.localizedMessage}" }
        }
    }

    fun handleIncomingNudges(rooms: List<StudyRoom>) {
        val hit = rooms.firstOrNull { room ->
            room.nudgeToken.isNotBlank() &&
                room.nudgeToken != lastHandledNudgeToken &&
                room.nudgeTargetUid == currentUserId
        } ?: return
        lastHandledNudgeToken = hit.nudgeToken
        val sound = FunnySound.fromRaw(hit.nudgeSound)
        onPlayEffect(sound)
        _snackbarMessage.value = "${hit.nudgeSenderName} ne '${hit.name}' mein ${sound.displayName} nudge bheja! Padhai kar!"
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        tutorJob?.cancel()
        onReleaseSounds()
    }

    private companion object {
        const val TAG = "RaatCodeVM"
    }
}
