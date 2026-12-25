package com.example.ui.exam

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.exam.CbtQuestionView
import com.example.data.exam.ExamImprovementEngine
import com.example.data.exam.ExamRepository
import com.example.data.exam.ExamScoringAndSelectionEngine
import com.example.data.exam.ExamStartRequest
import com.example.data.local.AspirraDatabase
import com.example.data.local.ExamAnswerEntity
import com.example.data.local.ExamAuditLogEntity
import com.example.data.local.ExamBlueprintEntity
import com.example.data.local.ExamQuestionAnswerEntity
import com.example.data.local.ExamQuestionEntity
import com.example.data.local.ExamResultEntity
import com.example.data.local.ExamSessionEntity
import com.example.data.local.ExamSyllabusChapterEntity
import com.example.data.local.ExamSyllabusVersionEntity
import com.example.data.local.PyqSourceRecordEntity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class ActiveCbtUiState(
    val session: ExamSessionEntity? = null,
    val questions: List<CbtQuestionView> = emptyList(),
    val answersByQuestionId: Map<String, ExamAnswerEntity> = emptyMap(),
    val currentIndex: Int = 0,
    val remainingSeconds: Long = 0L,
    val questionEnteredRealtimeMs: Long = 0L,
    val isSubmitting: Boolean = false,
    val shortageNotice: String? = null,
)

data class ReviewUiState(
    val result: ExamResultEntity? = null,
    val items: List<Triple<ExamQuestionEntity, ExamAnswerEntity, ExamQuestionAnswerEntity>> = emptyList(),
    val isLoading: Boolean = false,
)

@kotlinx.coroutines.ExperimentalCoroutinesApi
class ExamViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AspirraDatabase.getInstance(application)
    val repo = ExamRepository(db)

    private val userIdFlow = MutableStateFlow("local_user")

    fun bindUserId(userId: String) {
        val safe = userId.ifBlank { "local_user" }
        if (userIdFlow.value != safe) {
            userIdFlow.value = safe
        }
    }

    val syllabusVersions: StateFlow<List<ExamSyllabusVersionEntity>> = repo.observeSyllabusVersions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syllabusChapters: StateFlow<List<ExamSyllabusChapterEntity>> = repo.observeAllSyllabusChapters()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val blueprints: StateFlow<List<ExamBlueprintEntity>> = repo.observeBlueprints()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allQuestions: StateFlow<List<ExamQuestionEntity>> = repo.observeAllQuestions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pyqSources: StateFlow<List<PyqSourceRecordEntity>> = repo.observePyqSources()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<ExamAuditLogEntity>> = repo.observeAuditLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeSessions: StateFlow<List<ExamSessionEntity>> = userIdFlow
        .flatMapLatest { uid -> repo.observeActiveSessions(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSessions: StateFlow<List<ExamSessionEntity>> = userIdFlow
        .flatMapLatest { uid -> repo.observeSessions(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val examResults: StateFlow<List<ExamResultEntity>> = userIdFlow
        .flatMapLatest { uid -> repo.observeResults(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _cbtState = MutableStateFlow(ActiveCbtUiState())
    val cbtState: StateFlow<ActiveCbtUiState> = _cbtState.asStateFlow()

    private val _reviewState = MutableStateFlow(ReviewUiState())
    val reviewState: StateFlow<ReviewUiState> = _reviewState.asStateFlow()

    private val _verifiedAnswerIds = MutableStateFlow<Set<String>>(emptySet())
    val verifiedAnswerIds: StateFlow<Set<String>> = _verifiedAnswerIds.asStateFlow()

    // Untimed Practice Mode ONLY — never populated or read during an active scored CBT session
    private val _practiceRevealedAnswers = MutableStateFlow<Map<String, ExamQuestionAnswerEntity>>(emptyMap())
    val practiceRevealedAnswers: StateFlow<Map<String, ExamQuestionAnswerEntity>> = _practiceRevealedAnswers.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
            _verifiedAnswerIds.value = repo.getVerifiedAnswerIdSet()
        }
    }

    fun refreshVerifiedAnswerIds() = viewModelScope.launch {
        _verifiedAnswerIds.value = repo.getVerifiedAnswerIdSet()
    }

    fun logMissingContentError(questionId: String) = viewModelScope.launch {
        repo.logMissingContentError(userIdFlow.value, questionId)
    }

    fun loadPracticeAnswerOnDemand(questionId: String) = viewModelScope.launch {
        // Strict safety guard: never reveal an answer key if that question belongs to the currently active CBT exam
        val activeSessionIds = _cbtState.value.questions.map { it.question.id }.toSet()
        if (_cbtState.value.session?.status == "IN_PROGRESS" && questionId in activeSessionIds) {
            _message.value = "Solutions stay locked while this question is in your active scored exam."
            return@launch
        }
        val ans = repo.getPracticeAnswerOnDemand(questionId)
        if (ans != null) {
            _practiceRevealedAnswers.update { it + (questionId to ans) }
        }
    }

    fun clearMessage() {
        _message.value = null
    }

    fun startNewExam(
        request: ExamStartRequest,
        onStarted: (String) -> Unit,
    ) {
        viewModelScope.launch {
            val uid = userIdFlow.value
            val nowWall = System.currentTimeMillis()
            val nowRt = SystemClock.elapsedRealtime()
            repo.createAndStartExam(uid, request, nowWall, nowRt)
                .onSuccess { outcome ->
                    val notice = if (outcome.isShortageAdjusted) {
                        "Verified bank currently has ${outcome.questionCount} matching question(s) for this blueprint target (${outcome.expectedCount}). Starting honestly with those verified questions."
                    } else null
                    openSession(outcome.session.id, notice = notice, onReady = { onStarted(outcome.session.id) })
                }
                .onFailure { err ->
                    _message.value = err.message ?: "Unable to assemble test."
                }
        }
    }

    fun openSession(
        sessionId: String,
        notice: String? = null,
        onReady: (() -> Unit)? = null,
    ) {
        viewModelScope.launch {
            val uid = userIdFlow.value
            val session = db.examEngineDao().getSessionOnce(sessionId, uid) ?: return@launch
            if (session.status != "IN_PROGRESS") {
                openReview(sessionId)
                return@launch
            }
            val nowWall = System.currentTimeMillis()
            val nowRt = SystemClock.elapsedRealtime()
            val remaining = ExamScoringAndSelectionEngine.computeRemainingSeconds(
                durationSeconds = session.durationSeconds,
                accumulatedElapsedSec = session.accumulatedElapsedSec,
                anchorRealtimeMs = session.anchorRealtimeMs,
                nowRealtimeMs = nowRt,
                deadlineWallMs = session.deadlineWallMs,
                nowWallMs = nowWall,
            )
            if (remaining <= 0L) {
                val res = repo.submitExam(sessionId, uid, nowWall, autoSubmitted = true)
                if (res != null) {
                    _message.value = "Time expired. Your saved answers were automatically submitted."
                    openReview(sessionId)
                }
                return@launch
            }

            // Re-anchor monotonic clock cleanly on resume without resetting total elapsed time
            val anchored = session.copy(anchorRealtimeMs = nowRt, updatedAt = nowWall)
            db.examEngineDao().upsertSession(anchored)

            val questions = repo.loadActiveCbtQuestions(anchored)
            val savedAnswers = db.examEngineDao().getAnswersForSessionOnce(sessionId).associateBy { it.questionId }
            val startIdx = anchored.currentQuestionIndex.coerceIn(0, (questions.size - 1).coerceAtLeast(0))

            _cbtState.value = ActiveCbtUiState(
                session = anchored,
                questions = questions,
                answersByQuestionId = savedAnswers,
                currentIndex = startIdx,
                remainingSeconds = remaining,
                questionEnteredRealtimeMs = nowRt,
                isSubmitting = false,
                shortageNotice = notice,
            )
            startCountdownLoop()
            onReady?.invoke()
        }
    }

    private fun startCountdownLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(500L)
                val st = _cbtState.value
                val sess = st.session ?: break
                if (sess.status != "IN_PROGRESS" || st.isSubmitting) break
                val remaining = ExamScoringAndSelectionEngine.computeRemainingSeconds(
                    durationSeconds = sess.durationSeconds,
                    accumulatedElapsedSec = sess.accumulatedElapsedSec,
                    anchorRealtimeMs = sess.anchorRealtimeMs,
                    nowRealtimeMs = SystemClock.elapsedRealtime(),
                    deadlineWallMs = sess.deadlineWallMs,
                    nowWallMs = System.currentTimeMillis(),
                )
                if (remaining <= 0L) {
                    _cbtState.update { it.copy(remainingSeconds = 0L) }
                    submitActiveExam(autoSubmitted = true)
                    break
                } else {
                    _cbtState.update { it.copy(remainingSeconds = remaining) }
                }
            }
        }
    }

    fun dismissShortageNotice() {
        _cbtState.update { it.copy(shortageNotice = null) }
    }

    private fun currentQuestionElapsedDelta(st: ActiveCbtUiState): Long {
        val now = SystemClock.elapsedRealtime()
        return if (st.questionEnteredRealtimeMs > 0L && now >= st.questionEnteredRealtimeMs) {
            ((now - st.questionEnteredRealtimeMs) / 1000L).coerceAtMost(3600L)
        } else 0L
    }

    fun selectOrUpdateResponse(newResponse: String) {
        val st = _cbtState.value
        val q = st.questions.getOrNull(st.currentIndex) ?: return
        val sess = st.session ?: return
        if (!ExamScoringAndSelectionEngine.isValidNumericalInput(newResponse, q.question.answerValidationRule) && q.sectionFormat == "NUMERICAL") {
            return
        }
        val prev = st.answersByQuestionId[q.question.id] ?: ExamAnswerEntity(sess.id, q.question.id)
        val delta = currentQuestionElapsedDelta(st)
        val nextState = when {
            newResponse.isBlank() && prev.paletteState == "ANSWERED_MARKED" -> "MARKED_REVIEW"
            newResponse.isBlank() -> "NOT_ANSWERED"
            prev.paletteState == "MARKED_REVIEW" || prev.paletteState == "ANSWERED_MARKED" -> "ANSWERED_MARKED"
            else -> "ANSWERED"
        }
        val updated = prev.copy(
            responseText = newResponse,
            paletteState = nextState,
            timeSpentSeconds = prev.timeSpentSeconds + delta,
        )
        val nowRt = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        _cbtState.update {
            it.copy(
                answersByQuestionId = it.answersByQuestionId + (q.question.id to updated),
                questionEnteredRealtimeMs = nowRt,
            )
        }
        viewModelScope.launch {
            val savedSess = repo.saveAnswerAndState(sess, updated, st.currentIndex, nowWall, nowRt)
            _cbtState.update { it.copy(session = savedSess) }
        }
    }

    fun toggleMarkForReview() {
        val st = _cbtState.value
        val q = st.questions.getOrNull(st.currentIndex) ?: return
        val sess = st.session ?: return
        val prev = st.answersByQuestionId[q.question.id] ?: ExamAnswerEntity(sess.id, q.question.id)
        val nextState = when (prev.paletteState) {
            "MARKED_REVIEW" -> "NOT_ANSWERED"
            "ANSWERED_MARKED" -> "ANSWERED"
            "ANSWERED" -> "ANSWERED_MARKED"
            else -> if (prev.responseText.isNotBlank()) "ANSWERED_MARKED" else "MARKED_REVIEW"
        }
        val delta = currentQuestionElapsedDelta(st)
        val updated = prev.copy(paletteState = nextState, timeSpentSeconds = prev.timeSpentSeconds + delta)
        val nowRt = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        _cbtState.update {
            it.copy(
                answersByQuestionId = it.answersByQuestionId + (q.question.id to updated),
                questionEnteredRealtimeMs = nowRt,
            )
        }
        viewModelScope.launch {
            val savedSess = repo.saveAnswerAndState(sess, updated, st.currentIndex, nowWall, nowRt)
            _cbtState.update { it.copy(session = savedSess) }
        }
    }

    fun clearCurrentResponse() {
        val st = _cbtState.value
        val q = st.questions.getOrNull(st.currentIndex) ?: return
        val sess = st.session ?: return
        val prev = st.answersByQuestionId[q.question.id] ?: ExamAnswerEntity(sess.id, q.question.id)
        val nextState = if (prev.paletteState == "ANSWERED_MARKED") "MARKED_REVIEW" else "NOT_ANSWERED"
        val updated = prev.copy(responseText = "", paletteState = nextState)
        val nowRt = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        _cbtState.update {
            it.copy(
                answersByQuestionId = it.answersByQuestionId + (q.question.id to updated),
                questionEnteredRealtimeMs = nowRt,
            )
        }
        viewModelScope.launch {
            val savedSess = repo.saveAnswerAndState(sess, updated, st.currentIndex, nowWall, nowRt)
            _cbtState.update { it.copy(session = savedSess) }
        }
    }

    fun jumpToQuestion(targetIndex: Int) {
        val st = _cbtState.value
        val sess = st.session ?: return
        val safeTarget = targetIndex.coerceIn(0, (st.questions.size - 1).coerceAtLeast(0))
        val prevQ = st.questions.getOrNull(st.currentIndex)
        val nowRt = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        val updatedMap = st.answersByQuestionId.toMutableMap()

        if (prevQ != null) {
            val prevAns = updatedMap[prevQ.question.id] ?: ExamAnswerEntity(sess.id, prevQ.question.id)
            val flushed = prevAns.copy(
                paletteState = if (prevAns.paletteState == "NOT_VISITED") "NOT_ANSWERED" else prevAns.paletteState,
                timeSpentSeconds = prevAns.timeSpentSeconds + currentQuestionElapsedDelta(st),
            )
            updatedMap[prevQ.question.id] = flushed
            viewModelScope.launch {
                val savedSess = repo.saveAnswerAndState(sess, flushed, safeTarget, nowWall, nowRt)
                _cbtState.update { it.copy(session = savedSess) }
            }
        }
        val targetQ = st.questions.getOrNull(safeTarget)
        if (targetQ != null) {
            val targetAns = updatedMap[targetQ.question.id] ?: ExamAnswerEntity(sess.id, targetQ.question.id)
            if (targetAns.paletteState == "NOT_VISITED") {
                val visited = targetAns.copy(paletteState = "NOT_ANSWERED")
                updatedMap[targetQ.question.id] = visited
                viewModelScope.launch { db.examEngineDao().upsertAnswer(visited) }
            }
        }
        _cbtState.update {
            it.copy(
                currentIndex = safeTarget,
                answersByQuestionId = updatedMap,
                questionEnteredRealtimeMs = nowRt,
            )
        }
    }

    fun saveAndExitToBackground(isLeavingForeground: Boolean = true, onDone: (() -> Unit)? = null) {
        val st = _cbtState.value
        val sess = st.session ?: run { onDone?.invoke(); return }
        if (sess.status != "IN_PROGRESS") { onDone?.invoke(); return }
        val prevQ = st.questions.getOrNull(st.currentIndex)
        val nowRt = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        viewModelScope.launch {
            if (prevQ != null) {
                val prevAns = st.answersByQuestionId[prevQ.question.id] ?: ExamAnswerEntity(sess.id, prevQ.question.id)
                val flushed = prevAns.copy(timeSpentSeconds = prevAns.timeSpentSeconds + currentQuestionElapsedDelta(st))
                repo.saveAnswerAndState(sess, flushed, st.currentIndex, nowWall, nowRt, isLeavingForeground = isLeavingForeground)
            }
            if (isLeavingForeground) {
                timerJob?.cancel()
            }
            onDone?.invoke()
        }
    }

    fun submitActiveExam(autoSubmitted: Boolean = false, onSubmitted: ((String) -> Unit)? = null) {
        val st = _cbtState.value
        val sess = st.session ?: return
        if (st.isSubmitting) return
        timerJob?.cancel()
        _cbtState.update { it.copy(isSubmitting = true) }

        val prevQ = st.questions.getOrNull(st.currentIndex)
        val nowRt = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        viewModelScope.launch {
            if (prevQ != null) {
                val prevAns = st.answersByQuestionId[prevQ.question.id] ?: ExamAnswerEntity(sess.id, prevQ.question.id)
                val flushed = prevAns.copy(timeSpentSeconds = prevAns.timeSpentSeconds + currentQuestionElapsedDelta(st))
                repo.saveAnswerAndState(sess, flushed, st.currentIndex, nowWall, nowRt, isLeavingForeground = true)
            }
            val result = repo.submitExam(sess.id, userIdFlow.value, nowWall, autoSubmitted)
            _cbtState.value = ActiveCbtUiState()
            if (result != null) {
                openReview(result.sessionId)
                onSubmitted?.invoke(result.sessionId)
            } else {
                _message.value = "Could not finalize exam submission."
            }
        }
    }

    fun openReview(sessionId: String) {
        viewModelScope.launch {
            _reviewState.value = ReviewUiState(isLoading = true)
            val uid = userIdFlow.value
            val result = db.examEngineDao().getResultOnce(sessionId, uid)
            val reviewItems = repo.loadPostSubmitReview(sessionId, uid)
            _reviewState.value = ReviewUiState(result = result, items = reviewItems, isLoading = false)
        }
    }

    fun clearReview() {
        _reviewState.value = ReviewUiState()
    }

    fun toggleBookmark(questionId: String, current: Boolean) = viewModelScope.launch {
        repo.toggleBookmark(questionId, current)
    }

    // Admin Content Management Actions (strictly gated in UI & backend RLS)
    fun addAdminQuestion(
        examType: String,
        subject: String,
        classLevel: String,
        chapterId: String,
        chapterName: String,
        topicName: String,
        difficulty: String,
        format: String,
        statement: String,
        optionsJson: String,
        correctAnswer: String,
        solutionText: String,
        contentKind: String,
        sourceName: String,
        sourceUrl: String,
        permissionStatus: String,
        verifyImmediately: Boolean,
    ) = viewModelScope.launch {
        if (statement.isBlank() || correctAnswer.isBlank()) return@launch
        val id = "adm_${UUID.randomUUID().toString().take(8)}"
        val q = ExamQuestionEntity(
            id = id,
            syllabusVersionId = if (examType == "JEE_ADVANCED") com.example.data.exam.OfficialSyllabusCatalog.JEE_ADV_VERSION_ID else com.example.data.exam.OfficialSyllabusCatalog.JEE_MAIN_VERSION_ID,
            examType = examType,
            subject = subject,
            internalClassLevel = classLevel,
            chapterId = chapterId,
            chapterName = chapterName,
            topicName = topicName.trim(),
            difficulty = difficulty,
            format = format,
            statement = statement.trim(),
            optionsJson = optionsJson,
            positiveMarks = if (examType == "JEE_ADVANCED" && format != "MULTIPLE_CORRECT" && format != "NUMERICAL") 3f else 4f,
            negativeMarks = when {
                examType == "JEE_ADVANCED" && format == "MULTIPLE_CORRECT" -> -2f
                examType == "JEE_ADVANCED" && format == "NUMERICAL" -> 0f
                else -> -1f
            },
            partialMarkingRule = if (examType == "JEE_ADVANCED" && format == "MULTIPLE_CORRECT") "JEE_ADV_PLUS1_PER_CORRECT" else "NONE",
            contentKind = contentKind,
            sourceName = sourceName.trim().ifBlank { "ASPIRRA Admin Verified Entry" },
            sourceUrl = sourceUrl.trim().takeIf { it.startsWith("https://") } ?: "",
            permissionStatus = permissionStatus,
            verificationStatus = if (verifyImmediately) "VERIFIED" else "DRAFT",
            isPublished = verifyImmediately,
        )
        val ans = ExamQuestionAnswerEntity(
            questionId = id,
            correctAnswer = correctAnswer.trim(),
            numericalValue = correctAnswer.trim().toDoubleOrNull(),
            numericalTolerance = if (format == "NUMERICAL") 0.01 else 0.0,
            solutionText = solutionText.trim().ifBlank { "Solution pending review." },
            verifiedBy = userIdFlow.value,
        )
        repo.addAdminQuestion(userIdFlow.value, q, ans)
        _message.value = "Question saved (${if (verifyImmediately) "Verified & Published" else "Draft"})."
    }

    fun toggleQuestionPublish(q: ExamQuestionEntity) = viewModelScope.launch {
        val next = !q.isPublished
        repo.setQuestionPublishedAndVerified(userIdFlow.value, q, verified = next, published = next)
    }

    fun deleteAdminQuestion(questionId: String) = viewModelScope.launch {
        repo.deleteQuestion(userIdFlow.value, questionId)
    }

    fun markSyllabusVerifiedToday(version: ExamSyllabusVersionEntity, date: String) = viewModelScope.launch {
        repo.recordSyllabusVerified(userIdFlow.value, version, date)
        _message.value = "Recorded verification date ($date) for ${version.title}."
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}
