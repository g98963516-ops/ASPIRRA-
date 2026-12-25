package com.example.data.exam

import com.example.data.local.ExamAnswerEntity
import com.example.data.local.ExamQuestionAnswerEntity
import com.example.data.local.ExamQuestionEntity
import com.example.data.local.ExamResultEntity
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Active CBT question representation — STRICTLY excludes correctAnswer and solutionText
 * so answers can never leak into the active exam UI or state.
 */
data class CbtQuestionView(
    val index: Int,
    val question: ExamQuestionEntity,
    val sectionLabel: String,
    val sectionFormat: String,
    val options: List<Pair<String, String>>,
    val matchingLeft: List<Pair<String, String>>,
    val matchingRight: List<Pair<String, String>>,
)

data class SubjectScoreBreakdown(
    val subject: String,
    val score: Float,
    val maxMarks: Float,
    val correct: Int,
    val incorrect: Int,
    val partial: Int,
    val unattempted: Int,
)

data class ChapterScoreBreakdown(
    val chapterId: String,
    val chapterName: String,
    val subject: String,
    val correct: Int,
    val incorrect: Int,
    val unattempted: Int,
    val score: Float,
    val maxMarks: Float,
    val totalTimeSeconds: Long,
)

data class TopicScoreBreakdown(
    val topicName: String,
    val chapterName: String,
    val subject: String,
    val correct: Int,
    val incorrect: Int,
    val unattempted: Int,
)

data class AssembledTestPlan(
    val questions: List<ExamQuestionEntity>,
    val sectionLabelsByQuestionId: Map<String, String>,
    val expectedQuestionCount: Int,
    val isShortageAdjusted: Boolean,
    val isOfficialFullSimulation: Boolean,
)

data class GradedQuestionOutcome(
    val questionId: String,
    val responseText: String,
    val isCorrect: Boolean?,
    val isPartial: Boolean,
    val marksAwarded: Float,
)

data class GradedExamResult(
    val result: ExamResultEntity,
    val updatedAnswers: List<ExamAnswerEntity>,
)

data class SectionCoverage(
    val subject: String,
    val format: String,
    val available: Int,
    val required: Int,
) {
    val isReady: Boolean get() = available >= required
    val deficit: Int get() = (required - available).coerceAtLeast(0)
}

data class QuestionBankCoverage(
    val totalRecords: Int,
    val totalValid: Int,
    val incompleteOrFlaggedCount: Int,
    val mainCompatibleValid: Int,
    val advCompatibleValid: Int,
    val officialPyqCount: Int,
    val originalPracticeCount: Int,
    val draftOrUnverifiedCount: Int,
    val rejectedCount: Int,
    val mainSectionCoverages: List<SectionCoverage>,
    val isMainFullMockReady: Boolean,
    val isMainSubjectReady: Map<String, Boolean>,
    val advFormatCounts: Map<String, Int>,
    val byYearCounts: Map<String, Int>,
    val byChapterCounts: Map<String, Int>,
) {
    val mainTotalRequired: Int get() = 75
    val mainTotalAvailable: Int get() = mainSectionCoverages.sumOf { it.available.coerceAtMost(it.required) }
    fun mainSubjectDeficitSummary(): String = listOf("PHYSICS", "CHEMISTRY", "MATHEMATICS").joinToString(" · ") { subj ->
        val secs = mainSectionCoverages.filter { it.subject == subj }
        val avail = secs.sumOf { it.available.coerceAtMost(it.required) }
        val req = secs.sumOf { it.required }
        val mcq = secs.firstOrNull { it.format == "SINGLE_CORRECT" }
        val num = secs.firstOrNull { it.format == "NUMERICAL" }
        "${subj.take(3)} $avail/$req (MCQ ${mcq?.available ?: 0}/20, Num ${num?.available ?: 0}/5)"
    }
}

/**
 * Pure Kotlin engine handling:
 * 1. Strict chapter/subject/blueprint question assembly (never picks unselected chapters!)
 * 2. Exact JEE Main (+4/-1/0) and versioned JEE Advanced (single, multiple+partial, numerical, matching) grading
 * 3. Question bank completeness validation & honest 75-Q readiness coverage reporting
 * 4. Tamper-resistant monotonic deadline calculation
 */
object ExamScoringAndSelectionEngine {

    /**
     * Validates that a question is complete, unflagged, published, verified, and has a valid answer key.
     * Prevents blank stems, empty MCQ options, or unverified drafts from entering any scored CBT exam.
     */
    fun validateQuestionCompleteness(
        question: ExamQuestionEntity,
        hasVerifiedAnswerKey: Boolean,
    ): Boolean {
        if (!question.isPublished) return false
        if (question.verificationStatus != "VERIFIED") return false
        if (question.contentErrorFlag) return false
        if (question.statement.isBlank()) return false
        if (!hasVerifiedAnswerKey) return false
        return when (question.format) {
            "SINGLE_CORRECT", "MULTIPLE_CORRECT" -> {
                val opts = parseOptionPairs(question.optionsJson)
                opts.size >= 2 && opts.all { it.first.isNotBlank() && it.second.isNotBlank() }
            }
            "MATCHING" -> {
                val left = parseOptionPairs(question.matchingLeftJson)
                val right = parseOptionPairs(question.matchingRightJson)
                left.isNotEmpty() && right.isNotEmpty()
            }
            "NUMERICAL" -> true
            else -> false
        }
    }

    /**
     * Builds an honest metadata badge above a question stem.
     * NEVER invents missing year, session, date, shift, or paper metadata.
     */
    fun buildExamMetadataHeader(q: ExamQuestionEntity): String {
        if (q.contentKind == "LICENSED_PYQ") {
            val parts = mutableListOf<String>()
            val examLabel = when (q.examType) {
                "JEE_MAIN" -> "JEE MAIN"
                "JEE_ADVANCED" -> "JEE ADVANCED"
                else -> "JEE"
            }
            if (q.pyqYear.isNotBlank()) parts.add("$examLabel ${q.pyqYear}") else parts.add("$examLabel PYQ")
            if (q.pyqSession.isNotBlank()) parts.add(q.pyqSession.uppercase())
            if (q.pyqDate.isNotBlank()) parts.add(q.pyqDate.uppercase())
            if (q.pyqShift.isNotBlank()) parts.add(q.pyqShift.uppercase())
            if (q.pyqPaper > 0) parts.add("PAPER ${q.pyqPaper}")
            return parts.joinToString(" · ")
        }
        return when (q.contentKind) {
            "ORIGINAL_PRACTICE" -> "ORIGINAL PRACTICE · ASPIRRA VERIFIED"
            "AI_GENERATED_PRACTICE" -> "AI PRACTICE (${q.verificationStatus})"
            else -> "UNVERIFIED IMPORT (${q.verificationStatus})"
        }
    }

    /**
     * Computes exact, honest coverage metrics for JEE Main Paper 1 (75 Qs: 3 × [20 MCQ + 5 Num])
     * and JEE Advanced format coverage.
     */
    fun computeCoverage(
        questions: List<ExamQuestionEntity>,
        verifiedAnswerQuestionIds: Set<String>?,
    ): QuestionBankCoverage {
        fun isValid(q: ExamQuestionEntity): Boolean {
            val hasKey = verifiedAnswerQuestionIds == null || q.id in verifiedAnswerQuestionIds
            return validateQuestionCompleteness(q, hasKey)
        }

        val valid = questions.filter { isValid(it) }.distinctBy { it.id }
        val mainValid = valid.filter { it.examType == "BOTH" || it.examType == "JEE_MAIN" }
        val advValid = valid.filter { it.examType == "BOTH" || it.examType == "JEE_ADVANCED" }

        val mainSections = listOf("PHYSICS", "CHEMISTRY", "MATHEMATICS").flatMap { subj ->
            listOf(
                SectionCoverage(
                    subject = subj,
                    format = "SINGLE_CORRECT",
                    available = mainValid.count { it.subject == subj && it.format == "SINGLE_CORRECT" },
                    required = 20,
                ),
                SectionCoverage(
                    subject = subj,
                    format = "NUMERICAL",
                    available = mainValid.count { it.subject == subj && it.format == "NUMERICAL" },
                    required = 5,
                ),
            )
        }

        val isMainSubjectReady = listOf("PHYSICS", "CHEMISTRY", "MATHEMATICS").associateWith { subj ->
            mainSections.filter { it.subject == subj }.all { it.isReady }
        }
        val isMainFullMockReady = mainSections.all { it.isReady }

        val advFormats = advValid.groupingBy { it.format }.eachCount()
        val byYear = valid.filter { it.pyqYear.isNotBlank() }.groupingBy { it.pyqYear }.eachCount()
        val byChapter = valid.groupingBy { it.chapterId }.eachCount()

        return QuestionBankCoverage(
            totalRecords = questions.size,
            totalValid = valid.size,
            incompleteOrFlaggedCount = questions.count { it.contentErrorFlag || it.statement.isBlank() },
            mainCompatibleValid = mainValid.size,
            advCompatibleValid = advValid.size,
            officialPyqCount = valid.count { it.contentKind == "LICENSED_PYQ" },
            originalPracticeCount = valid.count { it.contentKind == "ORIGINAL_PRACTICE" },
            draftOrUnverifiedCount = questions.count { it.verificationStatus != "VERIFIED" && it.verificationStatus != "REJECTED" },
            rejectedCount = questions.count { it.verificationStatus == "REJECTED" },
            mainSectionCoverages = mainSections,
            isMainFullMockReady = isMainFullMockReady,
            isMainSubjectReady = isMainSubjectReady,
            advFormatCounts = advFormats,
            byYearCounts = byYear,
            byChapterCounts = byChapter,
        )
    }

    fun parseOptionPairs(json: String): List<Pair<String, String>> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            o.getString("key") to o.getString("text")
        }
    }.getOrDefault(emptyList())

    fun assembleTest(
        examType: String,
        mode: String,
        selectedSubjects: List<String>,
        selectedChapterIds: Set<String>,
        useAllChaptersForSelectedSubjects: Boolean,
        sections: List<ExamSectionBlueprint>,
        availableVerifiedQuestions: List<ExamQuestionEntity>,
        recentlyUsedQuestionIds: Set<String>,
        verifiedAnswerQuestionIds: Set<String>,
        contentFilter: String = "ALL", // ALL, ORIGINAL_PRACTICE, LICENSED_PYQ
        randomSeed: Long = System.currentTimeMillis(),
    ): AssembledTestPlan {
        val rng = kotlin.random.Random(randomSeed)
        val expectedTotal = sections.sumOf { it.questionCount }
        val normalizedSubjects = selectedSubjects.map { it.uppercase() }.toSet()

        // Step 1-4 & 8: Filter strictly by completeness, subject, chapter, exam compatibility, content kind, and verified answer key
        val eligible = availableVerifiedQuestions
            .distinctBy { it.id }
            .filter { q ->
                validateQuestionCompleteness(q, q.id in verifiedAnswerQuestionIds) &&
                    q.subject.uppercase() in normalizedSubjects &&
                    (useAllChaptersForSelectedSubjects || selectedChapterIds.isEmpty() || q.chapterId in selectedChapterIds) &&
                    (q.examType == "BOTH" || q.examType == examType) &&
                    (contentFilter == "ALL" || q.contentKind == contentFilter)
            }

        val usedIds = mutableSetOf<String>()
        val selected = mutableListOf<ExamQuestionEntity>()
        val sectionLabels = mutableMapOf<String, String>()

        if (mode == "CHAPTER_WISE" || mode == "MULTI_CHAPTER" || mode == "CUSTOM_PRACTICE") {
            // Preserve subject grouping and section structure strictly inside selected chapters
            sections.forEach { sec ->
                val secPool = eligible
                    .filter { it.subject == sec.subject && it.format == sec.format && it.id !in usedIds }
                    .let { pool ->
                        val fresh = pool.filter { it.id !in recentlyUsedQuestionIds }.shuffled(rng)
                        val recent = pool.filter { it.id in recentlyUsedQuestionIds }.shuffled(rng)
                        fresh + recent
                    }
                val take = secPool.take(sec.questionCount)
                take.forEach { q ->
                    usedIds.add(q.id)
                    selected.add(q)
                    sectionLabels[q.id] = sec.label
                }
            }
            // If blueprint format slots had fewer matches, add remaining eligible questions from selected chapters without duplicates
            val leftovers = eligible.filter { it.id !in usedIds }.shuffled(rng)
            leftovers.forEach { q ->
                usedIds.add(q.id)
                selected.add(q)
                sectionLabels[q.id] = when (q.format) {
                    "NUMERICAL" -> "Numerical"
                    "MULTIPLE_CORRECT" -> "Multi Correct"
                    "MATCHING" -> "Match List"
                    else -> "Single Correct"
                }
            }
        } else {
            // Strict blueprint assembly (Full Mock / Subject-Only / Multi-Subject)
            sections.forEach { sec ->
                val pool = eligible
                    .filter { it.subject == sec.subject && it.format == sec.format && it.id !in usedIds }
                    .let { p ->
                        val fresh = p.filter { it.id !in recentlyUsedQuestionIds }.shuffled(rng)
                        val recent = p.filter { it.id in recentlyUsedQuestionIds }.shuffled(rng)
                        fresh + recent
                    }
                pool.take(sec.questionCount).forEach { q ->
                    usedIds.add(q.id)
                    selected.add(q)
                    sectionLabels[q.id] = sec.label
                }
            }
        }

        // Order consistently by Subject (Physics, Chemistry, Mathematics) while keeping shuffled order inside each section
        val subjectRank = mapOf("PHYSICS" to 0, "CHEMISTRY" to 1, "MATHEMATICS" to 2)
        val ordered = selected.sortedBy { subjectRank[it.subject] ?: 9 }

        val phyOk = ordered.count { it.subject == "PHYSICS" && it.format == "SINGLE_CORRECT" } == 20 &&
            ordered.count { it.subject == "PHYSICS" && it.format == "NUMERICAL" } == 5
        val cheOk = ordered.count { it.subject == "CHEMISTRY" && it.format == "SINGLE_CORRECT" } == 20 &&
            ordered.count { it.subject == "CHEMISTRY" && it.format == "NUMERICAL" } == 5
        val matOk = ordered.count { it.subject == "MATHEMATICS" && it.format == "SINGLE_CORRECT" } == 20 &&
            ordered.count { it.subject == "MATHEMATICS" && it.format == "NUMERICAL" } == 5

        val isOfficialFull = examType == "JEE_MAIN" &&
            mode == "FULL_MOCK" &&
            normalizedSubjects.size == 3 &&
            ordered.size == 75 &&
            ordered.map { it.id }.toSet().size == 75 &&
            phyOk && cheOk && matOk

        return AssembledTestPlan(
            questions = ordered,
            sectionLabelsByQuestionId = sectionLabels,
            expectedQuestionCount = expectedTotal,
            isShortageAdjusted = ordered.size < expectedTotal,
            isOfficialFullSimulation = isOfficialFull,
        )
    }

    /**
     * Validates and scores one question strictly following its configured marking scheme.
     * Supports:
     * - SINGLE_CORRECT (+pos / neg / unattempted)
     * - MULTIPLE_CORRECT (with optional JEE Advanced +1 partial marking rule)
     * - NUMERICAL (integer or decimal tolerance validation)
     * - MATCHING (exact mapping string e.g. "A-2,B-1,C-4,D-3")
     */
    fun gradeQuestion(
        question: ExamQuestionEntity,
        answerKey: ExamQuestionAnswerEntity,
        rawResponse: String,
    ): GradedQuestionOutcome {
        val response = rawResponse.trim()
        if (response.isEmpty()) {
            return GradedQuestionOutcome(
                questionId = question.id,
                responseText = "",
                isCorrect = null,
                isPartial = false,
                marksAwarded = question.unattemptedMarks,
            )
        }

        return when (question.format) {
            "SINGLE_CORRECT" -> {
                val ok = response.equals(answerKey.correctAnswer.trim(), ignoreCase = true)
                GradedQuestionOutcome(
                    questionId = question.id,
                    responseText = response,
                    isCorrect = ok,
                    isPartial = false,
                    marksAwarded = if (ok) question.positiveMarks else question.negativeMarks,
                )
            }

            "MULTIPLE_CORRECT" -> {
                val expectedSet = answerKey.correctAnswer.split(",")
                    .map { it.trim().uppercase() }.filter { it.isNotEmpty() }.toSet()
                val chosenSet = response.split(",")
                    .map { it.trim().uppercase() }.filter { it.isNotEmpty() }.toSet()
                if (chosenSet.isEmpty()) {
                    GradedQuestionOutcome(question.id, "", null, false, question.unattemptedMarks)
                } else if (chosenSet == expectedSet) {
                    GradedQuestionOutcome(question.id, chosenSet.sorted().joinToString(","), true, false, question.positiveMarks)
                } else {
                    val hasWrongChoice = chosenSet.any { it !in expectedSet }
                    if (!hasWrongChoice && question.partialMarkingRule == "JEE_ADV_PLUS1_PER_CORRECT") {
                        // JEE Advanced standard partial rule: +1 for each correct option chosen when NO wrong option is picked
                        val partialMarks = chosenSet.size.toFloat().coerceAtMost(question.positiveMarks)
                        GradedQuestionOutcome(question.id, chosenSet.sorted().joinToString(","), false, true, partialMarks)
                    } else {
                        GradedQuestionOutcome(question.id, chosenSet.sorted().joinToString(","), false, false, question.negativeMarks)
                    }
                }
            }

            "NUMERICAL" -> {
                val userNum = response.toDoubleOrNull()
                val expectedNum = answerKey.numericalValue ?: answerKey.correctAnswer.toDoubleOrNull()
                if (userNum == null || expectedNum == null) {
                    GradedQuestionOutcome(question.id, response, false, false, question.negativeMarks)
                } else {
                    val tol = answerKey.numericalTolerance.coerceAtLeast(1e-6)
                    val ok = abs(userNum - expectedNum) <= tol
                    GradedQuestionOutcome(
                        questionId = question.id,
                        responseText = response,
                        isCorrect = ok,
                        isPartial = false,
                        marksAwarded = if (ok) question.positiveMarks else question.negativeMarks,
                    )
                }
            }

            "MATCHING" -> {
                val normExpected = normalizeMatching(answerKey.correctAnswer)
                val normUser = normalizeMatching(response)
                val ok = normExpected.isNotEmpty() && normUser == normExpected
                GradedQuestionOutcome(
                    questionId = question.id,
                    responseText = normUser.entries.sortedBy { it.key }.joinToString(",") { "${it.key}-${it.value}" },
                    isCorrect = ok,
                    isPartial = false,
                    marksAwarded = if (ok) question.positiveMarks else question.negativeMarks,
                )
            }

            else -> GradedQuestionOutcome(question.id, response, false, false, question.negativeMarks)
        }
    }

    private fun normalizeMatching(raw: String): Map<String, String> = raw.split(",")
        .mapNotNull { token ->
            val parts = token.trim().split("-")
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                parts[0].trim().uppercase() to parts[1].trim().uppercase()
            } else {
                null
            }
        }.toMap()

    fun gradeExam(
        sessionId: String,
        userId: String,
        title: String,
        examType: String,
        mode: String,
        blueprintId: String,
        syllabusVersionId: String,
        paperNumber: Int,
        questions: List<ExamQuestionEntity>,
        answersByQuestionId: Map<String, ExamAnswerEntity>,
        answerKeysByQuestionId: Map<String, ExamQuestionAnswerEntity>,
        submittedAtWallMs: Long,
        autoSubmitted: Boolean,
    ): GradedExamResult {
        var totalScore = 0f
        var maxMarks = 0f
        var correctCount = 0
        var incorrectCount = 0
        var partialCount = 0
        var unattemptedCount = 0
        var totalTimeSeconds = 0L

        val subjectMap = mutableMapOf<String, MutableList<Pair<ExamQuestionEntity, GradedQuestionOutcome>>>()
        val chapterMap = mutableMapOf<String, MutableList<Triple<ExamQuestionEntity, GradedQuestionOutcome, Long>>>()
        val topicMap = mutableMapOf<String, MutableList<Pair<ExamQuestionEntity, GradedQuestionOutcome>>>()
        val updatedAnswers = mutableListOf<ExamAnswerEntity>()

        questions.forEach { q ->
            val saved = answersByQuestionId[q.id] ?: ExamAnswerEntity(sessionId = sessionId, questionId = q.id)
            val key = answerKeysByQuestionId[q.id]
            maxMarks += q.positiveMarks
            totalTimeSeconds += saved.timeSpentSeconds.coerceAtLeast(0L)

            val outcome = if (key != null) {
                gradeQuestion(q, key, saved.responseText)
            } else {
                GradedQuestionOutcome(q.id, saved.responseText, null, false, 0f)
            }

            totalScore += outcome.marksAwarded
            when {
                outcome.responseText.isEmpty() -> unattemptedCount++
                outcome.isCorrect == true -> correctCount++
                outcome.isPartial -> partialCount++
                else -> incorrectCount++
            }

            updatedAnswers.add(
                saved.copy(
                    responseText = outcome.responseText,
                    isCorrect = outcome.isCorrect,
                    marksAwarded = outcome.marksAwarded,
                    updatedAt = submittedAtWallMs,
                ),
            )
            subjectMap.getOrPut(q.subject) { mutableListOf() }.add(q to outcome)
            chapterMap.getOrPut(q.chapterId) { mutableListOf() }.add(Triple(q, outcome, saved.timeSpentSeconds))
            val topicKey = "${q.subject}|${q.chapterName}|${q.topicName}"
            topicMap.getOrPut(topicKey) { mutableListOf() }.add(q to outcome)
        }

        val attempted = correctCount + incorrectCount + partialCount
        val safeMax = maxMarks.coerceAtLeast(1f)
        val pct = ((totalScore / safeMax) * 100f).coerceIn(-100f, 100f)
        val acc = if (attempted > 0) ((correctCount.toFloat() / attempted) * 100f) else 0f
        val avgTime = if (questions.isNotEmpty()) totalTimeSeconds.toFloat() / questions.size else 0f

        val subjectBreakdowns = subjectMap.entries.map { (subj, list) ->
            SubjectScoreBreakdown(
                subject = subj,
                score = list.sumOf { it.second.marksAwarded.toDouble() }.toFloat(),
                maxMarks = list.sumOf { it.first.positiveMarks.toDouble() }.toFloat(),
                correct = list.count { it.second.isCorrect == true },
                incorrect = list.count { it.second.responseText.isNotEmpty() && it.second.isCorrect == false && !it.second.isPartial },
                partial = list.count { it.second.isPartial },
                unattempted = list.count { it.second.responseText.isEmpty() },
            )
        }

        val chapterBreakdowns = chapterMap.entries.map { (chId, list) ->
            val first = list.first().first
            ChapterScoreBreakdown(
                chapterId = chId,
                chapterName = first.chapterName,
                subject = first.subject,
                correct = list.count { it.second.isCorrect == true },
                incorrect = list.count { it.second.responseText.isNotEmpty() && it.second.isCorrect == false && !it.second.isPartial },
                unattempted = list.count { it.second.responseText.isEmpty() },
                score = list.sumOf { it.second.marksAwarded.toDouble() }.toFloat(),
                maxMarks = list.sumOf { it.first.positiveMarks.toDouble() }.toFloat(),
                totalTimeSeconds = list.sumOf { it.third },
            )
        }

        val topicBreakdowns = topicMap.entries.map { (_, list) ->
            val first = list.first().first
            TopicScoreBreakdown(
                topicName = first.topicName.ifBlank { first.chapterName },
                chapterName = first.chapterName,
                subject = first.subject,
                correct = list.count { it.second.isCorrect == true },
                incorrect = list.count { it.second.responseText.isNotEmpty() && it.second.isCorrect == false && !it.second.isPartial },
                unattempted = list.count { it.second.responseText.isEmpty() },
            )
        }

        val result = ExamResultEntity(
            sessionId = sessionId,
            userId = userId,
            title = title,
            examType = examType,
            mode = mode,
            blueprintId = blueprintId,
            syllabusVersionId = syllabusVersionId,
            paperNumber = paperNumber,
            totalScore = (totalScore * 100f).roundToInt() / 100f,
            maxMarks = maxMarks,
            percentage = (pct * 10f).roundToInt() / 10f,
            accuracy = (acc * 10f).roundToInt() / 10f,
            totalQuestions = questions.size,
            attemptedCount = attempted,
            correctCount = correctCount,
            incorrectCount = incorrectCount,
            unattemptedCount = unattemptedCount,
            partialCount = partialCount,
            totalTimeSeconds = totalTimeSeconds,
            avgQuestionTimeSeconds = avgTime,
            subjectBreakdownJson = encodeSubjects(subjectBreakdowns),
            chapterBreakdownJson = encodeChapters(chapterBreakdowns),
            topicBreakdownJson = encodeTopics(topicBreakdowns),
            submittedAtWallMs = submittedAtWallMs,
            autoSubmitted = autoSubmitted,
        )
        return GradedExamResult(result = result, updatedAnswers = updatedAnswers)
    }

    /**
     * Tamper-resistant remaining time calculation:
     * Uses the STRICTER (smaller) remaining time between:
     * - Monotonic elapsed duration since start/anchor (immune to backwards wall-clock changes)
     * - Authoritative wall-clock deadline minus current wall time (catches app killed across time)
     */
    fun computeRemainingSeconds(
        durationSeconds: Long,
        accumulatedElapsedSec: Long,
        anchorRealtimeMs: Long,
        nowRealtimeMs: Long,
        deadlineWallMs: Long,
        nowWallMs: Long,
    ): Long {
        val runDelta = if (anchorRealtimeMs > 0L && nowRealtimeMs >= anchorRealtimeMs) {
            (nowRealtimeMs - anchorRealtimeMs) / 1000L
        } else {
            0L
        }
        val byMonotonic = (durationSeconds - (accumulatedElapsedSec + runDelta)).coerceAtLeast(0L)
        val byDeadline = ((deadlineWallMs - nowWallMs) / 1000L).coerceAtLeast(0L)
        return minOf(byMonotonic, byDeadline)
    }

    private fun encodeSubjects(items: List<SubjectScoreBreakdown>): String = JSONArray().apply {
        items.forEach {
            put(JSONObject().apply {
                put("subject", it.subject); put("score", it.score.toDouble()); put("maxMarks", it.maxMarks.toDouble())
                put("correct", it.correct); put("incorrect", it.incorrect); put("partial", it.partial); put("unattempted", it.unattempted)
            })
        }
    }.toString()

    fun decodeSubjects(json: String): List<SubjectScoreBreakdown> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            SubjectScoreBreakdown(
                o.getString("subject"), o.getDouble("score").toFloat(), o.getDouble("maxMarks").toFloat(),
                o.getInt("correct"), o.getInt("incorrect"), o.optInt("partial", 0), o.getInt("unattempted"),
            )
        }
    }.getOrDefault(emptyList())

    private fun encodeChapters(items: List<ChapterScoreBreakdown>): String = JSONArray().apply {
        items.forEach {
            put(JSONObject().apply {
                put("chapterId", it.chapterId); put("chapterName", it.chapterName); put("subject", it.subject)
                put("correct", it.correct); put("incorrect", it.incorrect); put("unattempted", it.unattempted)
                put("score", it.score.toDouble()); put("maxMarks", it.maxMarks.toDouble()); put("totalTimeSeconds", it.totalTimeSeconds)
            })
        }
    }.toString()

    fun decodeChapters(json: String): List<ChapterScoreBreakdown> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            ChapterScoreBreakdown(
                o.getString("chapterId"), o.getString("chapterName"), o.getString("subject"),
                o.getInt("correct"), o.getInt("incorrect"), o.getInt("unattempted"),
                o.getDouble("score").toFloat(), o.getDouble("maxMarks").toFloat(), o.optLong("totalTimeSeconds", 0L),
            )
        }
    }.getOrDefault(emptyList())

    private fun encodeTopics(items: List<TopicScoreBreakdown>): String = JSONArray().apply {
        items.forEach {
            put(JSONObject().apply {
                put("topicName", it.topicName); put("chapterName", it.chapterName); put("subject", it.subject)
                put("correct", it.correct); put("incorrect", it.incorrect); put("unattempted", it.unattempted)
            })
        }
    }.toString()

    fun decodeTopics(json: String): List<TopicScoreBreakdown> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            TopicScoreBreakdown(
                o.getString("topicName"), o.getString("chapterName"), o.getString("subject"),
                o.getInt("correct"), o.getInt("incorrect"), o.getInt("unattempted"),
            )
        }
    }.getOrDefault(emptyList())

    /**
     * Validates a numeric entry string against JEE numerical formatting rules.
     */
    fun isValidNumericalInput(input: String, validationRule: String): Boolean {
        val clean = input.trim()
        if (clean.isEmpty()) return true
        return when (validationRule) {
            "INTEGER" -> Regex("^-?\\d+$").matches(clean)
            else -> Regex("^-?\\d+(\\.\\d{0,4})?$").matches(clean)
        }
    }
}
