package com.example.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ErrorRecordEntity
import com.example.data.local.ExamTargetEntity
import com.example.data.local.GoalEntity
import com.example.data.local.HabitCompletionEntity
import com.example.data.local.HabitEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.MoodEntryEntity
import com.example.data.local.NoteResourceEntity
import com.example.data.local.NotificationItemEntity
import com.example.data.local.RevisionRecordEntity
import com.example.data.local.StudySessionEntity
import com.example.data.local.StudyTaskEntity
import com.example.data.local.SyllabusChapterEntity
import com.example.data.local.TestRecordEntity
import com.example.data.local.UserProfileEntity
import com.example.data.model.SyncState
import com.example.data.preferences.UserPrefs
import com.example.data.remote.RemoteResult
import com.example.data.repository.AspirraRepository
import com.example.ui.theme.ThemePreference
import com.example.ui.util.DateUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class FocusTimerMode { POMODORO, STOPWATCH, BREAK }

data class FocusTimerState(
    val mode: FocusTimerMode = FocusTimerMode.POMODORO,
    val subject: String = "PHYSICS",
    val targetMinutes: Int = 45,
    val breakMinutes: Int = 10,
    val isRunning: Boolean = false,
    val elapsedSeconds: Long = 0L,
    val anchorRealtimeMs: Long = 0L,
    val accumulatedSecondsBeforeRun: Long = 0L,
    val sessionStartedWallMs: Long = 0L,
    val completedBannerVisible: Boolean = false,
)

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class AspirraViewModel(application: Application) : AndroidViewModel(application) {
    val repository = AspirraRepository(application)

    val prefs: StateFlow<UserPrefs> = repository.prefsFlow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        UserPrefs(),
    )

    val isSupabaseConfigured: Boolean
        get() = repository.supabaseClient.isConfigured

    val syncState: StateFlow<SyncState> = repository.syncState

    private val activeUserIdFlow = prefs.map { it.activeUserId }.distinctUntilChanged()

    val profile: StateFlow<UserProfileEntity?> = activeUserIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(null) else repository.observeProfile(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val examTargets: StateFlow<List<ExamTargetEntity>> = activeUserIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(emptyList()) else repository.observeExamTargets(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<StudyTaskEntity>> = activeUserIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(emptyList()) else repository.observeTasks(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syllabus: StateFlow<List<SyllabusChapterEntity>> = activeUserIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(emptyList()) else repository.observeSyllabus(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val revisions: StateFlow<List<RevisionRecordEntity>> = activeUserIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(emptyList()) else repository.observeRevisions(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val errors: StateFlow<List<ErrorRecordEntity>> = activeUserIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(emptyList()) else repository.observeErrors(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val resources: StateFlow<List<NoteResourceEntity>> = activeUserIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(emptyList()) else repository.observeResources(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tests: StateFlow<List<TestRecordEntity>> = activeUserIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(emptyList()) else repository.observeTests(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessions: StateFlow<List<StudySessionEntity>> = activeUserIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(emptyList()) else repository.observeSessions(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val habits: StateFlow<List<HabitEntity>> = activeUserIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(emptyList()) else repository.observeHabits(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val habitCompletions: StateFlow<List<HabitCompletionEntity>> = activeUserIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(emptyList()) else repository.observeHabitCompletions(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val goals: StateFlow<List<GoalEntity>> = activeUserIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(emptyList()) else repository.observeGoals(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val moods: StateFlow<List<MoodEntryEntity>> = activeUserIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(emptyList()) else repository.observeMoods(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val journals: StateFlow<List<JournalEntryEntity>> = activeUserIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(emptyList()) else repository.observeJournals(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationItemEntity>> = activeUserIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(emptyList()) else repository.observeNotifications(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingSyncCount: StateFlow<Int> = repository.observePendingSync()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _authState = MutableStateFlow(AuthUiState())
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _focusState = MutableStateFlow(FocusTimerState())
    val focusState: StateFlow<FocusTimerState> = _focusState.asStateFlow()

    private val _exportedJson = MutableStateFlow<String?>(null)
    val exportedJson: StateFlow<String?> = _exportedJson.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            activeUserIdFlow.collect { uid ->
                if (uid.isNotBlank()) repository.ensureSeededForUser(uid)
            }
        }
    }

    private fun currentUid(): String = prefs.value.activeUserId.ifBlank { "local_user" }

    fun clearAuthMessages() {
        _authState.value = AuthUiState()
    }

    fun enterOfflineWorkspace(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.enterOfflineWorkspace()
            onDone()
        }
    }

    fun signIn(email: String, password: String, onSuccess: () -> Unit) {
        val cleanEmail = email.trim()
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            _authState.value = AuthUiState(errorMessage = "Please enter a valid email address.")
            return
        }
        if (password.length < 6) {
            _authState.value = AuthUiState(errorMessage = "Password must be at least 6 characters.")
            return
        }
        viewModelScope.launch {
            _authState.value = AuthUiState(isLoading = true)
            when (val res = repository.signInWithSupabase(cleanEmail, password)) {
                is RemoteResult.Success -> {
                    _authState.value = AuthUiState()
                    onSuccess()
                }
                is RemoteResult.Failure -> {
                    _authState.value = AuthUiState(errorMessage = res.message)
                }
            }
        }
    }

    fun register(fullName: String, email: String, password: String, confirm: String, onSuccess: () -> Unit) {
        if (fullName.trim().length < 2) {
            _authState.value = AuthUiState(errorMessage = "Please enter your name.")
            return
        }
        if (!email.trim().contains("@") || !email.trim().contains(".")) {
            _authState.value = AuthUiState(errorMessage = "Please enter a valid email address.")
            return
        }
        if (password.length < 8) {
            _authState.value = AuthUiState(errorMessage = "Use at least 8 characters for your password.")
            return
        }
        if (password != confirm) {
            _authState.value = AuthUiState(errorMessage = "Passwords do not match.")
            return
        }
        viewModelScope.launch {
            _authState.value = AuthUiState(isLoading = true)
            when (val res = repository.registerWithSupabase(fullName, email, password)) {
                is RemoteResult.Success -> {
                    if (res.data == "VERIFY_EMAIL") {
                        _authState.value = AuthUiState(
                            infoMessage = "Verification link sent to your email. Confirm it, then sign in.",
                        )
                    } else {
                        _authState.value = AuthUiState()
                        onSuccess()
                    }
                }
                is RemoteResult.Failure -> {
                    _authState.value = AuthUiState(errorMessage = res.message)
                }
            }
        }
    }

    fun recoverPassword(email: String) {
        if (!email.trim().contains("@")) {
            _authState.value = AuthUiState(errorMessage = "Please enter a valid email address.")
            return
        }
        viewModelScope.launch {
            _authState.value = AuthUiState(isLoading = true)
            when (val res = repository.recoverPassword(email)) {
                is RemoteResult.Success -> _authState.value = AuthUiState(
                    infoMessage = "If an account exists for that email, a password reset link has been sent.",
                )
                is RemoteResult.Failure -> _authState.value = AuthUiState(errorMessage = res.message)
            }
        }
    }

    fun signOut(onDone: () -> Unit) {
        viewModelScope.launch {
            stopTimerOnly()
            repository.signOut()
            onDone()
        }
    }

    fun completeOnboarding(
        displayName: String,
        studentClass: String,
        examType: String,
        targetYear: String,
        studyMode: String,
        institute: String,
        targets: List<ExamTargetEntity>,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val uid = currentUid()
            val existing = profile.value ?: UserProfileEntity(id = uid)
            val updated = existing.copy(
                id = uid,
                displayName = displayName.trim().ifBlank { "Aspirant" },
                studentClass = studentClass,
                examType = examType,
                targetYear = targetYear,
                studyMode = studyMode,
                institute = institute,
                onboardingCompleted = true,
            )
            val ownedTargets = targets.map { it.copy(userId = uid) }
            repository.saveProfileAndOnboarding(updated, ownedTargets)
            onDone()
        }
    }

    fun updateProfile(
        displayName: String,
        studentClass: String,
        examType: String,
        targetYear: String,
        studyMode: String,
        institute: String,
    ) {
        viewModelScope.launch {
            val uid = currentUid()
            val base = profile.value ?: UserProfileEntity(id = uid)
            repository.updateProfile(
                base.copy(
                    displayName = displayName.trim().ifBlank { "Aspirant" },
                    studentClass = studentClass,
                    examType = examType,
                    targetYear = targetYear,
                    studyMode = studyMode,
                    institute = institute,
                ),
            )
        }
    }

    fun addOrUpdateExamTarget(name: String, examType: String, epochDay: Long, isEstimated: Boolean) {
        viewModelScope.launch {
            repository.upsertExamTarget(
                ExamTargetEntity(
                    userId = currentUid(),
                    name = name.trim(),
                    examType = examType,
                    targetDateEpochDay = epochDay,
                    isEstimated = isEstimated,
                ),
            )
        }
    }

    fun deleteExamTarget(id: String) = viewModelScope.launch {
        repository.deleteExamTarget(id, currentUid())
    }

    // Study Tasks (Planner, Homework, Backlog)
    fun saveTask(
        existing: StudyTaskEntity? = null,
        title: String,
        subject: String,
        kind: String,
        priority: String,
        scheduledDateEpochDay: Long,
        allocatedMinutes: Int,
        notes: String = "",
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val task = (existing ?: StudyTaskEntity(
                userId = currentUid(),
                title = title.trim(),
                scheduledDateEpochDay = scheduledDateEpochDay,
            )).copy(
                title = title.trim(),
                subject = subject,
                kind = kind,
                priority = priority,
                scheduledDateEpochDay = scheduledDateEpochDay,
                allocatedMinutes = allocatedMinutes.coerceIn(5, 600),
                notes = notes.trim(),
            )
            repository.upsertTask(task)
        }
    }

    fun toggleTaskCompleted(task: StudyTaskEntity) = viewModelScope.launch {
        repository.upsertTask(task.copy(isCompleted = !task.isCompleted))
    }

    fun deleteTask(id: String) = viewModelScope.launch {
        repository.deleteTask(id, currentUid())
    }

    // Syllabus
    fun updateChapterTopics(chapter: SyllabusChapterEntity, newCompleted: Int) = viewModelScope.launch {
        val clamped = newCompleted.coerceIn(0, chapter.totalTopics)
        repository.updateChapter(chapter.copy(completedTopics = clamped))
    }

    fun setChapterStatus(chapter: SyllabusChapterEntity, status: String) = viewModelScope.launch {
        val topics = when (status) {
            "COMPLETED" -> chapter.totalTopics
            "NOT_STARTED" -> 0
            else -> if (chapter.completedTopics == 0 || chapter.completedTopics >= chapter.totalTopics) 1 else chapter.completedTopics
        }
        repository.updateChapter(chapter.copy(completedTopics = topics, status = status))
    }

    fun toggleChapterRevisionFlag(chapter: SyllabusChapterEntity) = viewModelScope.launch {
        val next = !chapter.isRevisionDue
        repository.updateChapter(chapter.copy(isRevisionDue = next))
        if (next) {
            repository.upsertRevision(
                RevisionRecordEntity(
                    userId = currentUid(),
                    subject = chapter.subject,
                    chapterName = chapter.chapterName,
                    scheduledDateEpochDay = DateUtils.todayEpochDay() + 1,
                    cycleNumber = 1,
                ),
            )
        }
    }

    // Revisions
    fun addRevision(subject: String, chapterName: String, dateEpochDay: Long, cycle: Int, notes: String) {
        if (chapterName.isBlank()) return
        viewModelScope.launch {
            repository.upsertRevision(
                RevisionRecordEntity(
                    userId = currentUid(),
                    subject = subject,
                    chapterName = chapterName.trim(),
                    scheduledDateEpochDay = dateEpochDay,
                    cycleNumber = cycle.coerceAtLeast(1),
                    notes = notes.trim(),
                ),
            )
        }
    }

    fun toggleRevisionCompleted(record: RevisionRecordEntity) = viewModelScope.launch {
        val done = !record.isCompleted
        repository.upsertRevision(
            record.copy(isCompleted = done, completedAt = if (done) System.currentTimeMillis() else null),
        )
    }

    fun deleteRevision(id: String) = viewModelScope.launch {
        repository.deleteRevision(id, currentUid())
    }

    // Errors
    fun saveError(
        existing: ErrorRecordEntity? = null,
        subject: String,
        chapterName: String,
        topicName: String,
        category: String,
        questionRef: String,
        studentMistake: String,
        correctSolution: String,
        revisionSuggestion: String,
        revisionStatus: String = "OPEN",
        repeatCount: Int = existing?.repeatCount ?: 1,
    ) {
        val cleanMistake = studentMistake.trim()
        if (cleanMistake.isBlank()) return
        val normalizedStatus = revisionStatus.uppercase().takeIf { it in setOf("OPEN", "REVIEWED", "RESOLVED") } ?: "OPEN"
        viewModelScope.launch {
            val base = existing ?: ErrorRecordEntity(
                userId = currentUid(),
                subject = subject,
                chapterName = chapterName.trim().ifBlank { "General" },
                summary = cleanMistake,
            )
            repository.upsertError(
                base.copy(
                    subject = subject,
                    chapterName = chapterName.trim().ifBlank { "General" },
                    topicName = topicName.trim(),
                    category = category,
                    summary = cleanMistake,
                    questionRef = questionRef.trim(),
                    studentMistake = cleanMistake,
                    correctionNote = correctSolution.trim(),
                    revisionSuggestion = revisionSuggestion.trim(),
                    revisionStatus = normalizedStatus,
                    isResolved = normalizedStatus == "RESOLVED",
                    repeatCount = repeatCount.coerceAtLeast(1),
                ),
            )
        }
    }

    fun setErrorRevisionStatus(record: ErrorRecordEntity, status: String) = viewModelScope.launch {
        val safeStatus = status.uppercase().takeIf { it in setOf("OPEN", "REVIEWED", "RESOLVED") } ?: "OPEN"
        repository.upsertError(
            record.copy(
                revisionStatus = safeStatus,
                isResolved = safeStatus == "RESOLVED",
            ),
        )
    }

    fun toggleErrorResolved(record: ErrorRecordEntity) = viewModelScope.launch {
        val nextResolved = !record.isResolved
        repository.upsertError(
            record.copy(
                isResolved = nextResolved,
                revisionStatus = if (nextResolved) "RESOLVED" else "OPEN",
            ),
        )
    }

    fun incrementErrorRepeat(record: ErrorRecordEntity) = viewModelScope.launch {
        repository.upsertError(
            record.copy(
                repeatCount = record.repeatCount + 1,
                category = "REPEATED",
                revisionStatus = "OPEN",
                isResolved = false,
            ),
        )
    }

    fun deleteError(id: String) = viewModelScope.launch {
        repository.deleteError(id, currentUid())
    }

    // Notes & Resources
    fun saveResource(
        subject: String,
        chapterName: String,
        title: String,
        content: String,
        type: String,
        linkUrl: String,
    ) {
        if (title.isBlank()) return
        val safeUrl = linkUrl.trim().let {
            if (it.isEmpty() || it.startsWith("https://") || it.startsWith("http://")) it else ""
        }
        viewModelScope.launch {
            repository.upsertResource(
                NoteResourceEntity(
                    userId = currentUid(),
                    subject = subject,
                    chapterName = chapterName.trim().ifBlank { "General" },
                    title = title.trim(),
                    content = content.trim(),
                    resourceType = type,
                    linkUrl = safeUrl,
                ),
            )
        }
    }

    fun deleteResource(id: String) = viewModelScope.launch {
        repository.deleteResource(id, currentUid())
    }

    // Tests
    fun saveTest(
        title: String,
        examType: String,
        dateEpochDay: Long,
        physics: Float,
        physicsMax: Float,
        chemistry: Float,
        chemistryMax: Float,
        math: Float,
        mathMax: Float,
        attempted: Int,
        correct: Int,
        incorrect: Int,
        notes: String,
        isUpcoming: Boolean,
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.upsertTest(
                TestRecordEntity(
                    userId = currentUid(),
                    title = title.trim(),
                    examType = examType,
                    testDateEpochDay = dateEpochDay,
                    physicsMarks = physics,
                    physicsMax = physicsMax.coerceAtLeast(1f),
                    chemistryMarks = chemistry,
                    chemistryMax = chemistryMax.coerceAtLeast(1f),
                    mathMarks = math,
                    mathMax = mathMax.coerceAtLeast(1f),
                    attemptedQuestions = attempted.coerceAtLeast(0),
                    correctCount = correct.coerceAtLeast(0),
                    incorrectCount = incorrect.coerceAtLeast(0),
                    notes = notes.trim(),
                    isPrivate = true,
                    isUpcoming = isUpcoming,
                ),
            )
        }
    }

    fun deleteTest(id: String) = viewModelScope.launch {
        repository.deleteTest(id, currentUid())
    }

    // Focus Studio Timer (anchored to elapsedRealtime so backgrounding stays accurate)
    fun setFocusMode(mode: FocusTimerMode) {
        if (_focusState.value.isRunning) return
        _focusState.update {
            it.copy(
                mode = mode,
                elapsedSeconds = 0L,
                accumulatedSecondsBeforeRun = 0L,
                completedBannerVisible = false,
            )
        }
    }

    fun setFocusSubject(subject: String) {
        _focusState.update { it.copy(subject = subject) }
    }

    fun setFocusDuration(minutes: Int) {
        if (_focusState.value.isRunning) return
        _focusState.update {
            val safe = minutes.coerceIn(5, 180)
            if (it.mode == FocusTimerMode.BREAK) it.copy(breakMinutes = safe.coerceAtMost(60), elapsedSeconds = 0L, accumulatedSecondsBeforeRun = 0L)
            else it.copy(targetMinutes = safe, elapsedSeconds = 0L, accumulatedSecondsBeforeRun = 0L)
        }
    }

    fun startOrPauseTimer() {
        val current = _focusState.value
        if (current.isRunning) {
            val deltaSec = ((SystemClock.elapsedRealtime() - current.anchorRealtimeMs) / 1000L).coerceAtLeast(0L)
            val total = current.accumulatedSecondsBeforeRun + deltaSec
            timerJob?.cancel()
            _focusState.update {
                it.copy(isRunning = false, elapsedSeconds = total, accumulatedSecondsBeforeRun = total)
            }
        } else {
            val nowElapsed = SystemClock.elapsedRealtime()
            val startWall = if (current.sessionStartedWallMs == 0L) System.currentTimeMillis() else current.sessionStartedWallMs
            _focusState.update {
                it.copy(
                    isRunning = true,
                    anchorRealtimeMs = nowElapsed,
                    sessionStartedWallMs = startWall,
                    completedBannerVisible = false,
                )
            }
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (true) {
                    delay(500L)
                    val s = _focusState.value
                    if (!s.isRunning) break
                    val total = s.accumulatedSecondsBeforeRun + ((SystemClock.elapsedRealtime() - s.anchorRealtimeMs) / 1000L).coerceAtLeast(0L)
                    val limitSeconds = when (s.mode) {
                        FocusTimerMode.POMODORO -> s.targetMinutes * 60L
                        FocusTimerMode.BREAK -> s.breakMinutes * 60L
                        FocusTimerMode.STOPWATCH -> Long.MAX_VALUE
                    }
                    if (total >= limitSeconds && s.mode != FocusTimerMode.STOPWATCH) {
                        _focusState.update {
                            it.copy(
                                isRunning = false,
                                elapsedSeconds = limitSeconds,
                                accumulatedSecondsBeforeRun = 0L,
                                completedBannerVisible = true,
                            )
                        }
                        persistSession(s.subject, s.mode, limitSeconds.toInt(), s.sessionStartedWallMs)
                        break
                    } else {
                        _focusState.update { it.copy(elapsedSeconds = total) }
                    }
                }
            }
        }
    }

    fun finishAndSaveTimerSession() {
        val s = _focusState.value
        val total = if (s.isRunning) {
            s.accumulatedSecondsBeforeRun + ((SystemClock.elapsedRealtime() - s.anchorRealtimeMs) / 1000L).coerceAtLeast(0L)
        } else {
            s.elapsedSeconds
        }
        stopTimerOnly()
        if (total >= 10L) {
            viewModelScope.launch {
                persistSession(s.subject, s.mode, total.toInt(), s.sessionStartedWallMs.takeIf { it > 0L } ?: System.currentTimeMillis())
                _focusState.update { it.copy(completedBannerVisible = true) }
            }
        }
    }

    fun resetTimer() {
        stopTimerOnly()
    }

    private fun stopTimerOnly() {
        timerJob?.cancel()
        _focusState.update {
            it.copy(
                isRunning = false,
                elapsedSeconds = 0L,
                accumulatedSecondsBeforeRun = 0L,
                sessionStartedWallMs = 0L,
            )
        }
    }

    private suspend fun persistSession(subject: String, mode: FocusTimerMode, durationSec: Int, startedWall: Long) {
        val now = System.currentTimeMillis()
        repository.recordSession(
            StudySessionEntity(
                userId = currentUid(),
                subject = if (mode == FocusTimerMode.BREAK) "GENERAL" else subject,
                mode = when (mode) {
                    FocusTimerMode.POMODORO -> "FOCUS"
                    FocusTimerMode.STOPWATCH -> "STOPWATCH"
                    FocusTimerMode.BREAK -> "BREAK"
                },
                durationSeconds = durationSec,
                startedAt = startedWall,
                endedAt = now,
                dateEpochDay = DateUtils.todayEpochDay(),
            ),
        )
    }

    fun deleteSession(id: String) = viewModelScope.launch {
        repository.deleteSession(id, currentUid())
    }

    // Habits & Goals
    fun addHabit(title: String, subjectHint: String, targetDaysPerWeek: Int) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.upsertHabit(
                HabitEntity(
                    userId = currentUid(),
                    title = title.trim(),
                    subjectHint = subjectHint,
                    targetDaysPerWeek = targetDaysPerWeek.coerceIn(1, 7),
                ),
            )
        }
    }

    fun deleteHabit(id: String) = viewModelScope.launch {
        repository.deleteHabit(id, currentUid())
    }

    fun toggleHabitToday(habitId: String, epochDay: Long, currentlyDone: Boolean) = viewModelScope.launch {
        repository.toggleHabitCompletion(currentUid(), habitId, epochDay, currentlyDone)
    }

    fun addGoal(title: String, scope: String, subject: String, targetValue: Int, unit: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.upsertGoal(
                GoalEntity(
                    userId = currentUid(),
                    title = title.trim(),
                    scope = scope,
                    subject = subject,
                    targetValue = targetValue.coerceAtLeast(1),
                    currentValue = 0,
                    unitLabel = unit.trim().ifBlank { "units" },
                ),
            )
        }
    }

    fun stepGoalProgress(goal: GoalEntity, delta: Int) = viewModelScope.launch {
        val next = (goal.currentValue + delta).coerceIn(0, goal.targetValue)
        repository.upsertGoal(goal.copy(currentValue = next, isCompleted = next >= goal.targetValue))
    }

    fun deleteGoal(id: String) = viewModelScope.launch {
        repository.deleteGoal(id, currentUid())
    }

    // Relief & Reset Space (private)
    fun logMood(mood: String, note: String) = viewModelScope.launch {
        repository.recordMood(currentUid(), mood, note)
    }

    fun saveJournal(prompt: String, body: String) {
        if (body.isBlank()) return
        viewModelScope.launch {
            repository.saveJournal(currentUid(), prompt, body)
        }
    }

    fun deleteJournal(id: String) = viewModelScope.launch {
        repository.deleteJournal(id, currentUid())
    }

    // Notifications & Support
    fun markAllNotificationsRead() = viewModelScope.launch {
        repository.markAllNotificationsRead(currentUid())
    }

    fun updateReminderPrefs(study: Boolean, homework: Boolean, revision: Boolean, test: Boolean, goal: Boolean) {
        viewModelScope.launch {
            repository.prefsRepository.updateReminderPrefs(study, homework, revision, test, goal)
        }
    }

    fun submitFeedback(category: String, message: String, replyEmail: String, onDone: () -> Unit) {
        if (message.trim().length < 5) return
        viewModelScope.launch {
            repository.submitFeedback(currentUid(), category, message, replyEmail)
            onDone()
        }
    }

    // Theme, Accessibility, Sync, Export & Delete
    fun setTheme(theme: ThemePreference) = viewModelScope.launch {
        repository.setTheme(theme)
    }

    fun setReducedMotion(enabled: Boolean) = viewModelScope.launch {
        repository.setReducedMotion(enabled)
    }

    fun triggerSyncNow() = viewModelScope.launch {
        repository.flushSyncQueue()
    }

    fun exportData() = viewModelScope.launch {
        _exportedJson.value = repository.exportUserDataAsJson(currentUid())
    }

    fun clearExportedJson() {
        _exportedJson.value = null
    }

    fun deleteAccountAndData(onDone: () -> Unit) = viewModelScope.launch {
        stopTimerOnly()
        repository.deleteAllUserData(currentUid())
        onDone()
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}
