package com.example.data.exam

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
import com.example.data.local.TestRecordEntity
import com.example.ui.util.DateUtils
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ExamStartRequest(
    val title: String,
    val examType: String, // JEE_MAIN, JEE_ADVANCED
    val mode: String, // FULL_MOCK, SUBJECT_ONLY, MULTI_SUBJECT, CHAPTER_WISE, MULTI_CHAPTER, PYQ_PRACTICE, CUSTOM_PRACTICE
    val selectedSubjects: List<String>,
    val selectedChapterIds: Set<String>,
    val useAllChaptersForSelectedSubjects: Boolean,
    val paperNumber: Int = 1, // 1 or 2 (Advanced)
    val blueprintId: String? = null,
    val customDurationMinutes: Int? = null,
    val contentFilter: String = "ALL",
    val createPairedPaper2: Boolean = false,
)

data class ExamStartOutcome(
    val session: ExamSessionEntity,
    val questionCount: Int,
    val expectedCount: Int,
    val isShortageAdjusted: Boolean,
    val pairedPaper2Id: String? = null,
)

class ExamRepository(private val db: AspirraDatabase) {
    private val examDao = db.examEngineDao()
    private val analyticsDao = db.analyticsFocusDao()

    fun observeSyllabusVersions(): Flow<List<ExamSyllabusVersionEntity>> = examDao.observeSyllabusVersions()
    fun observeAllSyllabusChapters(): Flow<List<ExamSyllabusChapterEntity>> = examDao.observeAllSyllabusChapters()
    fun observeBlueprints(): Flow<List<ExamBlueprintEntity>> = examDao.observeBlueprints()
    fun observeAllQuestions(): Flow<List<ExamQuestionEntity>> = examDao.observeAllQuestions()
    fun observePyqSources(): Flow<List<PyqSourceRecordEntity>> = examDao.observePyqSources()
    fun observeSessions(userId: String): Flow<List<ExamSessionEntity>> = examDao.observeSessionsForUser(userId)
    fun observeActiveSessions(userId: String): Flow<List<ExamSessionEntity>> = examDao.observeActiveSessions(userId)
    fun observeAnswers(sessionId: String): Flow<List<ExamAnswerEntity>> = examDao.observeAnswersForSession(sessionId)
    fun observeResults(userId: String): Flow<List<ExamResultEntity>> = examDao.observeResultsForUser(userId)
    fun observeAuditLogs(): Flow<List<ExamAuditLogEntity>> = examDao.observeAuditLogs()

    suspend fun ensureSeeded() {
        if (examDao.countSyllabusVersions() == 0) {
            examDao.upsertSyllabusVersions(OfficialSyllabusCatalog.buildVersions())
        }
        if (examDao.countSyllabusChapters() == 0) {
            examDao.upsertSyllabusChapters(OfficialSyllabusCatalog.buildAllChapters())
        }
        if (examDao.countBlueprints() == 0) {
            examDao.upsertBlueprints(ExamBlueprintCatalog.buildDefaultBlueprints())
        }
        val seedBundles = OriginalQuestionBank.buildSeedBundles()
        if (examDao.countQuestions() == 0) {
            examDao.upsertQuestions(seedBundles.map { it.question })
            examDao.upsertQuestionAnswers(seedBundles.map { it.answer })
        } else {
            // Non-destructive upgrade: insert newly added verified orig_* questions AND patch diagramVectorKey/hint
            // on existing seeded rows without wiping user bookmarks, sessions, or history.
            val seedById = seedBundles.associateBy { it.question.id }
            val existingById = examDao.getQuestionsByIds(seedById.keys.toList()).associateBy { it.id }

            val missingBundles = seedBundles.filter { it.question.id !in existingById }
            if (missingBundles.isNotEmpty()) {
                examDao.upsertQuestions(missingBundles.map { it.question })
                examDao.upsertQuestionAnswers(missingBundles.map { it.answer })
            }

            val patches = existingById.values.mapNotNull { cur ->
                val seed = seedById[cur.id]?.question ?: return@mapNotNull null
                if (cur.diagramVectorKey.isBlank() && seed.diagramVectorKey.isNotBlank()) {
                    cur.copy(
                        diagramVectorKey = seed.diagramVectorKey,
                        diagramHint = seed.diagramHint,
                    )
                } else null
            }
            if (patches.isNotEmpty()) {
                examDao.upsertQuestions(patches)
            }
        }
        if (examDao.countPyqSources() == 0) {
            examDao.upsertPyqSources(OriginalQuestionBank.buildOfficialPyqSources())
        }
    }

    suspend fun createAndStartExam(
        userId: String,
        req: ExamStartRequest,
        nowWallMs: Long,
        nowRealtimeMs: Long,
    ): Result<ExamStartOutcome> {
        ensureSeeded()
        val orderedSubjects = listOf("PHYSICS", "CHEMISTRY", "MATHEMATICS").filter { it in req.selectedSubjects }
        if (orderedSubjects.isEmpty()) {
            return Result.failure(IllegalArgumentException("Select at least one subject."))
        }

        val sections = when (req.examType) {
            "JEE_MAIN" -> ExamBlueprintCatalog.buildJeeMainSectionsForSubjects(orderedSubjects)
            else -> ExamBlueprintCatalog.buildJeeAdvancedSections(orderedSubjects, paperNumber = req.paperNumber)
        }
        val syllabusVersionId = if (req.examType == "JEE_ADVANCED") {
            OfficialSyllabusCatalog.JEE_ADV_VERSION_ID
        } else {
            OfficialSyllabusCatalog.JEE_MAIN_VERSION_ID
        }
        val bpId = req.blueprintId ?: when {
            req.examType == "JEE_MAIN" -> ExamBlueprintCatalog.JEE_MAIN_2027_FULL_ID
            req.paperNumber == 2 -> ExamBlueprintCatalog.JEE_ADV_2026_P2_ID
            else -> ExamBlueprintCatalog.JEE_ADV_2026_P1_ID
        }

        val allPublished = examDao.getPublishedVerifiedQuestions()
        val allAnswerIds = examDao.getAnswersByQuestionIds(allPublished.map { it.id }).map { it.questionId }.toSet()
        val recentSessions = examDao.getAllSessionsOnce(userId).takeLast(3)
        val recentlyUsed = recentSessions.flatMap { decodeIdList(it.questionIdsJson) }.toSet()

        val assembled = ExamScoringAndSelectionEngine.assembleTest(
            examType = req.examType,
            mode = req.mode,
            selectedSubjects = orderedSubjects,
            selectedChapterIds = req.selectedChapterIds,
            useAllChaptersForSelectedSubjects = req.useAllChaptersForSelectedSubjects,
            sections = sections,
            availableVerifiedQuestions = allPublished,
            recentlyUsedQuestionIds = recentlyUsed,
            verifiedAnswerQuestionIds = allAnswerIds,
            contentFilter = req.contentFilter,
        )

        if (assembled.questions.isEmpty()) {
            return Result.failure(
                IllegalStateException(
                    "No verified complete questions match the selected subject, chapter, and content filter yet. Broaden your chapters or review coverage in Content Registry.",
                ),
            )
        }

        // Strict JEE Main Blueprint Readiness Gating — NEVER silently launch 27 Qs as a 75-Q Full Mock!
        if (req.examType == "JEE_MAIN" && req.mode == "FULL_MOCK") {
            if (!assembled.isOfficialFullSimulation) {
                val cov = ExamScoringAndSelectionEngine.computeCoverage(allPublished, allAnswerIds)
                return Result.failure(
                    IllegalStateException(
                        "JEE Main Full Mock NOT READY (${assembled.questions.size}/75 valid unique questions). " +
                            "Required: 20 MCQ + 5 Numerical per subject. Current: ${cov.mainSubjectDeficitSummary()}. " +
                            "Select Custom Practice to practice the available questions honestly without pretending it is a full mock.",
                    ),
                )
            }
        }
        if (req.examType == "JEE_MAIN" && (req.mode == "SUBJECT_ONLY" || req.mode == "MULTI_SUBJECT")) {
            if (assembled.isShortageAdjusted) {
                val reqCount = assembled.expectedQuestionCount
                return Result.failure(
                    IllegalStateException(
                        "Official ${req.mode.replace("_", " ")} paper NOT READY (${assembled.questions.size}/$reqCount valid unique questions). " +
                            "Use Custom Practice or Chapter-Wise Practice to practice available verified questions honestly.",
                    ),
                )
            }
        }

        val durationMinutes = req.customDurationMinutes?.coerceIn(5, 240) ?: when {
            req.examType == "JEE_MAIN" && req.mode == "FULL_MOCK" && orderedSubjects.size == 3 -> 180
            req.examType == "JEE_MAIN" && orderedSubjects.size == 1 && req.mode == "SUBJECT_ONLY" -> 60
            req.examType == "JEE_MAIN" && orderedSubjects.size == 2 && req.mode == "MULTI_SUBJECT" -> 120
            req.examType == "JEE_ADVANCED" && (req.mode == "FULL_MOCK" || req.mode == "SUBJECT_ONLY") -> 180
            else -> (assembled.questions.size * 3).coerceIn(10, 180)
        }
        val durationSec = durationMinutes * 60L
        val sessionId = UUID.randomUUID().toString()
        val pairedId = if (req.createPairedPaper2 && req.examType == "JEE_ADVANCED" && req.paperNumber == 1) {
            UUID.randomUUID().toString()
        } else {
            null
        }

        val metaJson = JSONArray().apply {
            assembled.questions.forEach { q ->
                put(JSONObject().apply {
                    put("questionId", q.id)
                    put("sectionLabel", assembled.sectionLabelsByQuestionId[q.id] ?: q.format)
                    put("format", q.format)
                    put("subject", q.subject)
                })
            }
        }.toString()

        val session = ExamSessionEntity(
            id = sessionId,
            userId = userId,
            title = req.title.ifBlank { "${req.examType.replace("_", " ")} · ${req.mode.replace("_", " ")}" },
            examType = req.examType,
            mode = req.mode,
            blueprintId = bpId,
            syllabusVersionId = syllabusVersionId,
            paperNumber = req.paperNumber,
            pairedSessionId = pairedId,
            selectedSubjectsCsv = orderedSubjects.joinToString(","),
            selectedChapterIdsCsv = req.selectedChapterIds.joinToString(","),
            questionIdsJson = encodeIdList(assembled.questions.map { it.id }),
            questionMetaJson = metaJson,
            durationSeconds = durationSec,
            startedAtWallMs = nowWallMs,
            deadlineWallMs = nowWallMs + durationSec * 1000L,
            anchorRealtimeMs = nowRealtimeMs,
            accumulatedElapsedSec = 0L,
            currentQuestionIndex = 0,
            status = "IN_PROGRESS",
            isOfficialFullSimulation = assembled.isOfficialFullSimulation,
            isShortageAdjusted = assembled.isShortageAdjusted,
            expectedQuestionCount = assembled.expectedQuestionCount,
            updatedAt = nowWallMs,
        )
        examDao.upsertSession(session)

        // Initialize clean answer rows WITHOUT any answer key exposure
        val initialAnswers = assembled.questions.mapIndexed { idx, q ->
            ExamAnswerEntity(
                sessionId = sessionId,
                questionId = q.id,
                responseText = "",
                paletteState = if (idx == 0) "NOT_ANSWERED" else "NOT_VISITED",
                timeSpentSeconds = 0L,
                isCorrect = null,
                marksAwarded = 0f,
                updatedAt = nowWallMs,
            )
        }
        examDao.upsertAnswers(initialAnswers)

        // If full JEE Advanced 2-paper simulation, create Paper 2 session cleanly queued
        if (pairedId != null) {
            val p2Sections = ExamBlueprintCatalog.buildJeeAdvancedSections(orderedSubjects, paperNumber = 2)
            val p2Assembled = ExamScoringAndSelectionEngine.assembleTest(
                examType = "JEE_ADVANCED",
                mode = req.mode,
                selectedSubjects = orderedSubjects,
                selectedChapterIds = req.selectedChapterIds,
                useAllChaptersForSelectedSubjects = req.useAllChaptersForSelectedSubjects,
                sections = p2Sections,
                availableVerifiedQuestions = allPublished,
                recentlyUsedQuestionIds = recentlyUsed + assembled.questions.map { it.id }.toSet(),
                verifiedAnswerQuestionIds = allAnswerIds,
                contentFilter = req.contentFilter,
            )
            if (p2Assembled.questions.isNotEmpty()) {
                val p2Meta = JSONArray().apply {
                    p2Assembled.questions.forEach { q ->
                        put(JSONObject().apply {
                            put("questionId", q.id)
                            put("sectionLabel", p2Assembled.sectionLabelsByQuestionId[q.id] ?: q.format)
                            put("format", q.format)
                            put("subject", q.subject)
                        })
                    }
                }.toString()
                val p2DurationSec = 180L * 60L
                val p2Session = ExamSessionEntity(
                    id = pairedId,
                    userId = userId,
                    title = "${req.title} (Paper 2)",
                    examType = "JEE_ADVANCED",
                    mode = req.mode,
                    blueprintId = ExamBlueprintCatalog.JEE_ADV_2026_P2_ID,
                    syllabusVersionId = syllabusVersionId,
                    paperNumber = 2,
                    pairedSessionId = sessionId,
                    selectedSubjectsCsv = orderedSubjects.joinToString(","),
                    selectedChapterIdsCsv = req.selectedChapterIds.joinToString(","),
                    questionIdsJson = encodeIdList(p2Assembled.questions.map { it.id }),
                    questionMetaJson = p2Meta,
                    durationSeconds = p2DurationSec,
                    startedAtWallMs = nowWallMs,
                    deadlineWallMs = nowWallMs + p2DurationSec * 1000L,
                    anchorRealtimeMs = 0L, // Starts when student opens Paper 2
                    accumulatedElapsedSec = 0L,
                    currentQuestionIndex = 0,
                    status = "IN_PROGRESS",
                    isOfficialFullSimulation = false,
                    isShortageAdjusted = p2Assembled.isShortageAdjusted,
                    expectedQuestionCount = p2Assembled.expectedQuestionCount,
                    updatedAt = nowWallMs,
                )
                examDao.upsertSession(p2Session)
                examDao.upsertAnswers(p2Assembled.questions.mapIndexed { idx, q ->
                    ExamAnswerEntity(pairedId, q.id, "", if (idx == 0) "NOT_ANSWERED" else "NOT_VISITED", 0L, null, 0f, nowWallMs)
                })
            }
        }

        return Result.success(
            ExamStartOutcome(
                session = session,
                questionCount = assembled.questions.size,
                expectedCount = assembled.expectedQuestionCount,
                isShortageAdjusted = assembled.isShortageAdjusted,
                pairedPaper2Id = pairedId,
            ),
        )
    }

    /**
     * Loads active CBT questions ONLY — never reads exam_question_answers!
     */
    suspend fun loadActiveCbtQuestions(session: ExamSessionEntity): List<CbtQuestionView> {
        val ids = decodeIdList(session.questionIdsJson)
        val byId = examDao.getQuestionsByIds(ids).associateBy { it.id }
        val metaMap = decodeSectionMeta(session.questionMetaJson)
        return ids.mapIndexedNotNull { idx, id ->
            val q = byId[id] ?: return@mapIndexedNotNull null
            CbtQuestionView(
                index = idx,
                question = q,
                sectionLabel = metaMap[id] ?: q.format.replace("_", " "),
                sectionFormat = q.format,
                options = ExamScoringAndSelectionEngine.parseOptionPairs(q.optionsJson),
                matchingLeft = ExamScoringAndSelectionEngine.parseOptionPairs(q.matchingLeftJson),
                matchingRight = ExamScoringAndSelectionEngine.parseOptionPairs(q.matchingRightJson),
            )
        }
    }

    /**
     * Post-submission review ONLY: fetches answer keys & solutions ONLY if session is SUBMITTED / AUTO_SUBMITTED.
     */
    suspend fun loadPostSubmitReview(
        sessionId: String,
        userId: String,
    ): List<Triple<ExamQuestionEntity, ExamAnswerEntity, ExamQuestionAnswerEntity>> {
        val session = examDao.getSessionOnce(sessionId, userId) ?: return emptyList()
        if (session.status == "IN_PROGRESS") return emptyList() // Strict guard against pre-submit leak
        val ids = decodeIdList(session.questionIdsJson)
        val qById = examDao.getQuestionsByIds(ids).associateBy { it.id }
        val aById = examDao.getAnswersForSessionOnce(sessionId).associateBy { it.questionId }
        val kById = examDao.getAnswersByQuestionIds(ids).associateBy { it.questionId }
        return ids.mapNotNull { id ->
            val q = qById[id] ?: return@mapNotNull null
            val a = aById[id] ?: ExamAnswerEntity(sessionId, id)
            val k = kById[id] ?: return@mapNotNull null
            Triple(q, a, k)
        }
    }

    suspend fun saveAnswerAndState(
        session: ExamSessionEntity,
        answer: ExamAnswerEntity,
        currentIndex: Int,
        nowWallMs: Long,
        nowRealtimeMs: Long,
        isLeavingForeground: Boolean = false,
    ): ExamSessionEntity {
        examDao.upsertAnswer(answer.copy(updatedAt = nowWallMs))
        val runDelta = if (session.anchorRealtimeMs > 0L && nowRealtimeMs >= session.anchorRealtimeMs) {
            (nowRealtimeMs - session.anchorRealtimeMs) / 1000L
        } else {
            0L
        }
        val updatedSession = session.copy(
            currentQuestionIndex = currentIndex.coerceAtLeast(0),
            accumulatedElapsedSec = session.accumulatedElapsedSec + runDelta,
            anchorRealtimeMs = if (isLeavingForeground) 0L else nowRealtimeMs,
            updatedAt = nowWallMs,
        )
        examDao.upsertSession(updatedSession)
        return updatedSession
    }

    suspend fun submitExam(
        sessionId: String,
        userId: String,
        nowWallMs: Long,
        autoSubmitted: Boolean,
    ): ExamResultEntity? {
        val session = examDao.getSessionOnce(sessionId, userId) ?: return null
        if (session.status != "IN_PROGRESS") {
            return examDao.getResultOnce(sessionId, userId)
        }
        val ids = decodeIdList(session.questionIdsJson)
        val questions = examDao.getQuestionsByIds(ids).let { list ->
            val map = list.associateBy { it.id }
            ids.mapNotNull { map[it] }
        }
        val savedAnswers = examDao.getAnswersForSessionOnce(sessionId).associateBy { it.questionId }
        val answerKeys = examDao.getAnswersByQuestionIds(ids).associateBy { it.questionId }

        val graded = ExamScoringAndSelectionEngine.gradeExam(
            sessionId = sessionId,
            userId = userId,
            title = session.title,
            examType = session.examType,
            mode = session.mode,
            blueprintId = session.blueprintId,
            syllabusVersionId = session.syllabusVersionId,
            paperNumber = session.paperNumber,
            questions = questions,
            answersByQuestionId = savedAnswers,
            answerKeysByQuestionId = answerKeys,
            submittedAtWallMs = nowWallMs,
            autoSubmitted = autoSubmitted,
        )

        examDao.upsertAnswers(graded.updatedAnswers)
        examDao.insertResultImmutable(graded.result)
        examDao.upsertSession(
            session.copy(
                status = if (autoSubmitted) "AUTO_SUBMITTED" else "SUBMITTED",
                submittedAtWallMs = nowWallMs,
                anchorRealtimeMs = 0L,
                updatedAt = nowWallMs,
            ),
        )

        // Sync lightweight summary into legacy TestRecordEntity so Overview/Reports stay unified
        val subjects = ExamScoringAndSelectionEngine.decodeSubjects(graded.result.subjectBreakdownJson)
        val phy = subjects.find { it.subject == "PHYSICS" }
        val che = subjects.find { it.subject == "CHEMISTRY" }
        val mat = subjects.find { it.subject == "MATHEMATICS" }
        analyticsDao.upsertTest(
            TestRecordEntity(
                id = "cbt_${session.id}",
                userId = userId,
                title = session.title,
                examType = session.examType,
                testDateEpochDay = DateUtils.todayEpochDay(),
                physicsMarks = phy?.score ?: 0f,
                physicsMax = (phy?.maxMarks ?: 1f).coerceAtLeast(1f),
                chemistryMarks = che?.score ?: 0f,
                chemistryMax = (che?.maxMarks ?: 1f).coerceAtLeast(1f),
                mathMarks = mat?.score ?: 0f,
                mathMax = (mat?.maxMarks ?: 1f).coerceAtLeast(1f),
                attemptedQuestions = graded.result.attemptedCount,
                correctCount = graded.result.correctCount,
                incorrectCount = graded.result.incorrectCount,
                notes = "CBT Simulator · Blueprint: ${session.blueprintId} · Syllabus: ${session.syllabusVersionId}",
                isPrivate = true,
                isUpcoming = false,
                updatedAt = nowWallMs,
            ),
        )

        return graded.result
    }

    suspend fun toggleBookmark(questionId: String, current: Boolean) {
        examDao.setQuestionBookmarked(questionId, !current)
    }

    /**
     * Flags a question missing its statement/content and records an audit trail entry for admin correction.
     */
    suspend fun logMissingContentError(actorId: String, questionId: String) {
        val existing = examDao.getQuestionOnce(questionId)
        if (existing != null && !existing.contentErrorFlag) {
            examDao.upsertQuestion(existing.copy(contentErrorFlag = true, updatedAt = System.currentTimeMillis()))
        }
        examDao.insertAuditLog(
            ExamAuditLogEntity(
                actorId = actorId,
                action = "CONTENT_ERROR_EMPTY_STATEMENT",
                targetId = questionId,
                summary = "Question '$questionId' rendered with empty/missing statement and was flagged for admin correction.",
            ),
        )
    }

    /**
     * Practice-viewer only helper: loads a single question's answer key & solution ONLY when the student
     * explicitly clicks "Check Answer" in untimed in-app Practice Mode.
     * NEVER call this from active scored CBT exams.
     */
    suspend fun getPracticeAnswerOnDemand(questionId: String): ExamQuestionAnswerEntity? {
        return examDao.getAnswerOnce(questionId)
    }

    suspend fun getVerifiedAnswerIdSet(): Set<String> {
        val allPublished = examDao.getPublishedVerifiedQuestions()
        if (allPublished.isEmpty()) return emptySet()
        return examDao.getAnswersByQuestionIds(allPublished.map { it.id }).map { it.questionId }.toSet()
    }

    suspend fun addAdminQuestion(
        actorId: String,
        question: ExamQuestionEntity,
        answer: ExamQuestionAnswerEntity,
    ) {
        examDao.upsertQuestion(question)
        examDao.upsertQuestionAnswer(answer)
        examDao.insertAuditLog(
            ExamAuditLogEntity(
                actorId = actorId,
                action = "QUESTION_ADDED",
                targetId = question.id,
                summary = "Added ${question.subject} ${question.format} (${question.contentKind}, ${question.verificationStatus}) in ${question.chapterName}",
            ),
        )
    }

    suspend fun setQuestionPublishedAndVerified(
        actorId: String,
        question: ExamQuestionEntity,
        verified: Boolean,
        published: Boolean,
    ) {
        examDao.upsertQuestion(
            question.copy(
                verificationStatus = if (verified) "VERIFIED" else "DRAFT",
                isPublished = published && verified,
                updatedAt = System.currentTimeMillis(),
            ),
        )
        examDao.insertAuditLog(
            ExamAuditLogEntity(
                actorId = actorId,
                action = if (verified) "QUESTION_VERIFIED" else "QUESTION_UNPUBLISHED",
                targetId = question.id,
                summary = "${if (verified) "Verified" else "Set draft"} & published=${published && verified} for ${question.id}",
            ),
        )
    }

    suspend fun deleteQuestion(actorId: String, questionId: String) {
        examDao.deleteQuestion(questionId)
        examDao.deleteQuestionAnswer(questionId)
        examDao.insertAuditLog(
            ExamAuditLogEntity(
                actorId = actorId,
                action = "QUESTION_DELETED",
                targetId = questionId,
                summary = "Removed question $questionId from bank",
            ),
        )
    }

    suspend fun recordSyllabusVerified(actorId: String, version: ExamSyllabusVersionEntity, verifiedDate: String) {
        examDao.upsertSyllabusVersion(version.copy(lastVerifiedDate = verifiedDate))
        examDao.insertAuditLog(
            ExamAuditLogEntity(
                actorId = actorId,
                action = "SYLLABUS_VERIFIED",
                targetId = version.id,
                summary = "Verified ${version.title} (${version.versionCode}) on $verifiedDate",
            ),
        )
    }

    fun encodeIdList(ids: List<String>): String = JSONArray().apply { ids.forEach { put(it) } }.toString()

    fun decodeIdList(json: String): List<String> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).map { arr.getString(it) }
    }.getOrDefault(emptyList())

    private fun decodeSectionMeta(json: String): Map<String, String> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).associate { i ->
            val o = arr.getJSONObject(i)
            o.getString("questionId") to o.optString("sectionLabel", "")
        }
    }.getOrDefault(emptyMap())
}
