package com.example.data.exam

import com.example.data.local.ErrorRecordEntity
import com.example.data.local.ExamResultEntity
import kotlin.math.roundToInt

data class ChapterPerfStat(
    val chapterId: String,
    val chapterName: String,
    val subject: String,
    val correct: Int,
    val incorrect: Int,
    val unattempted: Int,
    val accuracyPct: Float,
    val avgTimeSec: Float,
)

data class ImprovementSummary(
    val hasEnoughData: Boolean,
    val totalTestsTaken: Int,
    val latestScorePct: Float,
    val previousScorePct: Float?,
    val scoreDeltaPct: Float?,
    val latestAccuracyPct: Float,
    val previousAccuracyPct: Float?,
    val accuracyDeltaPct: Float?,
    val latestAvgTimeSec: Float,
    val previousAvgTimeSec: Float?,
    val strongChapters: List<ChapterPerfStat>,
    val weakChapters: List<ChapterPerfStat>,
    val topicsNeedingRevision: List<TopicScoreBreakdown>,
    val subjectTrends: Map<String, List<Float>>,
    val resolvedErrors: Int,
    val unresolvedErrors: Int,
    val repeatedMistakeCategories: Map<String, Int>,
)

/**
 * Computes actionable Improvement Centre insights strictly from REAL stored exam results
 * and Error Notebook entries. Never fabricates ranks, percentiles, or deltas.
 */
object ExamImprovementEngine {

    fun compute(
        results: List<ExamResultEntity>,
        errorRecords: List<ErrorRecordEntity>,
    ): ImprovementSummary {
        val sorted = results.sortedBy { it.submittedAtWallMs }
        val resolved = errorRecords.count { it.isResolved || it.revisionStatus == "RESOLVED" }
        val unresolved = errorRecords.size - resolved
        val repeatedByCat = errorRecords
            .filter { it.repeatCount > 1 || it.category == "REPEATED" }
            .groupingBy { it.category }
            .eachCount()

        if (sorted.isEmpty()) {
            return ImprovementSummary(
                hasEnoughData = false,
                totalTestsTaken = 0,
                latestScorePct = 0f,
                previousScorePct = null,
                scoreDeltaPct = null,
                latestAccuracyPct = 0f,
                previousAccuracyPct = null,
                accuracyDeltaPct = null,
                latestAvgTimeSec = 0f,
                previousAvgTimeSec = null,
                strongChapters = emptyList(),
                weakChapters = emptyList(),
                topicsNeedingRevision = emptyList(),
                subjectTrends = emptyMap(),
                resolvedErrors = resolved,
                unresolvedErrors = unresolved,
                repeatedMistakeCategories = repeatedByCat,
            )
        }

        val latest = sorted.last()
        val prev = sorted.getOrNull(sorted.size - 2)

        val chapterAgg = mutableMapOf<String, MutableList<ChapterScoreBreakdown>>()
        val topicAgg = mutableMapOf<String, MutableList<TopicScoreBreakdown>>()
        val subjectTrends = mutableMapOf<String, MutableList<Float>>()

        sorted.forEach { res ->
            ExamScoringAndSelectionEngine.decodeChapters(res.chapterBreakdownJson).forEach { ch ->
                chapterAgg.getOrPut(ch.chapterId) { mutableListOf() }.add(ch)
            }
            ExamScoringAndSelectionEngine.decodeTopics(res.topicBreakdownJson).forEach { tp ->
                topicAgg.getOrPut("${tp.subject}|${tp.chapterName}|${tp.topicName}") { mutableListOf() }.add(tp)
            }
            ExamScoringAndSelectionEngine.decodeSubjects(res.subjectBreakdownJson).forEach { sub ->
                val pct = if (sub.maxMarks > 0f) ((sub.score / sub.maxMarks) * 100f) else 0f
                subjectTrends.getOrPut(sub.subject) { mutableListOf() }.add((pct * 10f).roundToInt() / 10f)
            }
        }

        val chapterStats = chapterAgg.entries.mapNotNull { (chId, items) ->
            val first = items.first()
            val c = items.sumOf { it.correct }
            val inc = items.sumOf { it.incorrect }
            val un = items.sumOf { it.unattempted }
            val att = c + inc
            val timeSum = items.sumOf { it.totalTimeSeconds }
            val qCount = (c + inc + un).coerceAtLeast(1)
            if (att == 0 && un == 0) return@mapNotNull null
            ChapterPerfStat(
                chapterId = chId,
                chapterName = first.chapterName,
                subject = first.subject,
                correct = c,
                incorrect = inc,
                unattempted = un,
                accuracyPct = if (att > 0) ((c.toFloat() / att) * 1000f).roundToInt() / 10f else 0f,
                avgTimeSec = timeSum.toFloat() / qCount,
            )
        }

        val strong = chapterStats
            .filter { (it.correct + it.incorrect) >= 1 && it.accuracyPct >= 70f }
            .sortedByDescending { it.accuracyPct }
            .take(5)

        val weak = chapterStats
            .filter { (it.incorrect > 0) || ((it.correct + it.incorrect) >= 1 && it.accuracyPct < 60f) }
            .sortedWith(compareBy<ChapterPerfStat> { it.accuracyPct }.thenByDescending { it.incorrect })
            .take(6)

        val revisionTopics = topicAgg.values.map { list ->
            val f = list.first()
            TopicScoreBreakdown(
                topicName = f.topicName,
                chapterName = f.chapterName,
                subject = f.subject,
                correct = list.sumOf { it.correct },
                incorrect = list.sumOf { it.incorrect },
                unattempted = list.sumOf { it.unattempted },
            )
        }.filter { it.incorrect > 0 }
            .sortedByDescending { it.incorrect }
            .take(8)

        return ImprovementSummary(
            hasEnoughData = true,
            totalTestsTaken = sorted.size,
            latestScorePct = latest.percentage,
            previousScorePct = prev?.percentage,
            scoreDeltaPct = prev?.let { ((latest.percentage - it.percentage) * 10f).roundToInt() / 10f },
            latestAccuracyPct = latest.accuracy,
            previousAccuracyPct = prev?.accuracy,
            accuracyDeltaPct = prev?.let { ((latest.accuracy - it.accuracy) * 10f).roundToInt() / 10f },
            latestAvgTimeSec = latest.avgQuestionTimeSeconds,
            previousAvgTimeSec = prev?.avgQuestionTimeSeconds,
            strongChapters = strong,
            weakChapters = weak,
            topicsNeedingRevision = revisionTopics,
            subjectTrends = subjectTrends,
            resolvedErrors = resolved,
            unresolvedErrors = unresolved,
            repeatedMistakeCategories = repeatedByCat,
        )
    }
}
