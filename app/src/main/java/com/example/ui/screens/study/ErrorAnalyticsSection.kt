package com.example.ui.screens.study

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ErrorRecordEntity
import com.example.data.model.ErrorCategory
import com.example.ui.components.AspirraCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SubjectBadge
import com.example.ui.motion.AnimatedProgressBar
import com.example.ui.motion.AnimatedProgressRing
import com.example.ui.motion.AspirraMotion
import com.example.ui.theme.AspirraThemeTokens
import com.example.ui.theme.CoralError
import com.example.ui.theme.fontFamilyForText
import com.example.ui.theme.tabular
import com.example.ui.util.DateUtils

data class ComputedErrorAnalytics(
    val totalCount: Int,
    val openCount: Int,
    val reviewedCount: Int,
    val resolvedCount: Int,
    val repeatedRecords: List<ErrorRecordEntity>,
    val totalOccurrences: Int,
    val bySubject: Map<String, Int>,
    val byCategory: Map<String, Int>,
    val topChapters: List<Pair<String, Int>>,
    val weeklyCounts: List<Pair<String, Int>>,
)

fun computeErrorAnalytics(
    errors: List<ErrorRecordEntity>,
    todayEpochDay: Long = DateUtils.todayEpochDay(),
): ComputedErrorAnalytics {
    val resolved = errors.count { it.isResolved || it.revisionStatus == "RESOLVED" }
    val reviewed = errors.count { !it.isResolved && it.revisionStatus == "REVIEWED" }
    val open = (errors.size - resolved - reviewed).coerceAtLeast(0)
    val repeated = errors
        .filter { it.repeatCount > 1 || it.category == ErrorCategory.REPEATED.name }
        .sortedByDescending { it.repeatCount }

    val bySubject = mapOf(
        "PHYSICS" to errors.count { it.subject == "PHYSICS" },
        "CHEMISTRY" to errors.count { it.subject == "CHEMISTRY" },
        "MATHEMATICS" to errors.count { it.subject == "MATHEMATICS" },
    )
    val byCategory = ErrorCategory.entries.associate { cat ->
        cat.name to errors.count { it.category == cat.name }
    }
    val topChapters = errors
        .groupBy { "${it.subject}::${it.chapterName.ifBlank { "General" }}" }
        .map { (key, list) -> key to list.size }
        .sortedByDescending { it.second }
        .take(6)

    // Last 7 days trend computed strictly from actual createdAt timestamps
    val days = (6 downTo 0).map { todayEpochDay - it }
    val weekly = days.map { day ->
        val count = errors.count { DateUtils.millisToEpochDay(it.createdAt) == day }
        DateUtils.formatDayOfWeekShort(day).take(2) to count
    }

    return ComputedErrorAnalytics(
        totalCount = errors.size,
        openCount = open,
        reviewedCount = reviewed,
        resolvedCount = resolved,
        repeatedRecords = repeated,
        totalOccurrences = errors.sumOf { it.repeatCount.coerceAtLeast(1) },
        bySubject = bySubject,
        byCategory = byCategory,
        topChapters = topChapters,
        weeklyCounts = weekly,
    )
}

@Composable
fun ErrorAnalyticsView(
    errors: List<ErrorRecordEntity>,
    modifier: Modifier = Modifier,
) {
    val colors = AspirraThemeTokens.colors
    val analytics = remember(errors) { computeErrorAnalytics(errors) }

    if (errors.isEmpty()) {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 84.dp),
        ) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.AutoGraph,
                    title = "No error analytics yet",
                    description = "Record actual mistakes inside your Physics, Chemistry, or Mathematics notebooks to see genuine chapter, category, and trend analytics. ASPIRRA never guesses mistakes from total test scores.",
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // KPI Summary Trio
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AnalyticsKpiCard("Logged", analytics.totalCount.toString(), "${analytics.totalOccurrences} total hits", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                AnalyticsKpiCard("Open", analytics.openCount.toString(), "${analytics.reviewedCount} reviewed", colors.warning, Modifier.weight(1f))
                AnalyticsKpiCard("Resolved", analytics.resolvedCount.toString(), "${analytics.repeatedRecords.size} repeated", colors.success, Modifier.weight(1f))
            }
        }

        // Resolved vs Unresolved Ring
        item {
            val resolvedRatio = analytics.resolvedCount.toFloat() / analytics.totalCount.coerceAtLeast(1)
            AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    AnimatedProgressRing(
                        progress = resolvedRatio,
                        size = 86.dp,
                        strokeWidth = 9.dp,
                        trackColor = CoralError.copy(alpha = 0.2f),
                        indicatorColor = colors.success,
                    ) {
                        Text(
                            "${(resolvedRatio * 100).toInt()}%",
                            style = MaterialTheme.typography.titleMedium.tabular(),
                            color = colors.success,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                        Text("Resolved vs Unresolved", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${analytics.resolvedCount} resolved · ${analytics.reviewedCount} reviewed · ${analytics.openCount} still open",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                        )
                        Text(
                            "Computed strictly from your notebook records.",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                        )
                    }
                }
            }
        }

        // Errors by Subject (Physics Blue, Chemistry Green, Mathematics Purple)
        item {
            val maxSub = analytics.bySubject.values.maxOrNull()?.coerceAtLeast(1) ?: 1
            AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                Text("Errors by Subject", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                SubjectMetricRow("Physics", analytics.bySubject["PHYSICS"] ?: 0, maxSub, colors.physics)
                Spacer(Modifier.height(10.dp))
                SubjectMetricRow("Chemistry", analytics.bySubject["CHEMISTRY"] ?: 0, maxSub, colors.chemistry)
                Spacer(Modifier.height(10.dp))
                SubjectMetricRow("Mathematics", analytics.bySubject["MATHEMATICS"] ?: 0, maxSub, colors.math)
            }
        }

        // Error Categories
        item {
            val maxCat = analytics.byCategory.values.maxOrNull()?.coerceAtLeast(1) ?: 1
            AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                Text("Mistake Categories", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                ErrorCategory.entries.forEach { cat ->
                    val count = analytics.byCategory[cat.name] ?: 0
                    val tint = when (cat) {
                        ErrorCategory.CONCEPTUAL -> colors.physics
                        ErrorCategory.CALCULATION -> colors.warning
                        ErrorCategory.SILLY -> colors.math
                        ErrorCategory.REPEATED -> CoralError
                    }
                    SubjectMetricRow(cat.label, count, maxCat, tint)
                    Spacer(Modifier.height(8.dp))
                }
            }
        }

        // Errors by Chapter
        if (analytics.topChapters.isNotEmpty()) {
            item {
                val maxCh = analytics.topChapters.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
                AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                    Text("Top Chapters to Revisit", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    analytics.topChapters.forEach { (key, count) ->
                        val parts = key.split("::")
                        val subj = parts.getOrNull(0) ?: "PHYSICS"
                        val chap = parts.getOrNull(1) ?: "General"
                        val tint = when (subj) {
                            "CHEMISTRY" -> colors.chemistry
                            "MATHEMATICS" -> colors.math
                            else -> colors.physics
                        }
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    SubjectBadge(subj)
                                    Text(
                                        chap,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = fontFamilyForText(chap)),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    "$count",
                                    style = MaterialTheme.typography.labelLarge.tabular(),
                                    color = tint,
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            AnimatedProgressBar(
                                progress = count.toFloat() / maxCh,
                                height = 5.dp,
                                fillColor = tint,
                            )
                        }
                    }
                }
            }
        }

        // Progress Over Time (Last 7 days logged count)
        item {
            AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                Text("Logged Over Last 7 Days", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                val maxDay = (analytics.weeklyCounts.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1).toFloat()
                val progress by animateFloatAsState(1f, tween(550, easing = AspirraMotion.EmphasizedDecelerate), label = "errBars")
                val track = MaterialTheme.colorScheme.surfaceContainerHighest
                val primary = MaterialTheme.colorScheme.primary
                Canvas(modifier = Modifier.fillMaxWidth().height(100.dp)) {
                    val count = analytics.weeklyCounts.size
                    val gap = 10.dp.toPx()
                    val barW = (size.width - gap * (count - 1)) / count
                    analytics.weeklyCounts.forEachIndexed { idx, (_, v) ->
                        val x = idx * (barW + gap)
                        drawRoundRect(track, Offset(x, 0f), Size(barW, size.height), CornerRadius(6.dp.toPx(), 6.dp.toPx()))
                        val h = (v / maxDay) * size.height * progress
                        if (h > 2f) {
                            drawRoundRect(primary, Offset(x, size.height - h), Size(barW, h), CornerRadius(6.dp.toPx(), 6.dp.toPx()))
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    analytics.weeklyCounts.forEach { (label, cnt) ->
                        Text(
                            "$label\n$cnt",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = colors.textMuted,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Repeated Mistakes Spotlight
        if (analytics.repeatedRecords.isNotEmpty()) {
            item {
                AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                    Text("Repeated Mistakes Spotlight", style = MaterialTheme.typography.titleMedium, color = CoralError)
                    Spacer(Modifier.height(8.dp))
                    analytics.repeatedRecords.take(5).forEach { rec ->
                        val text = rec.studentMistake.ifBlank { rec.summary }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SubjectBadge(rec.subject)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    rec.chapterName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = fontFamilyForText(rec.chapterName)),
                                    color = colors.textMuted,
                                )
                                Text(
                                    text,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = fontFamilyForText(text)),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                "×${rec.repeatCount}",
                                style = MaterialTheme.typography.labelLarge.tabular(),
                                color = CoralError,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsKpiCard(
    label: String,
    value: String,
    hint: String,
    accent: Color,
    modifier: Modifier,
) {
    AspirraCard(modifier = modifier, padding = 12.dp) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = AspirraThemeTokens.colors.textMuted)
        Spacer(Modifier.height(3.dp))
        Text(value, style = MaterialTheme.typography.headlineMedium.tabular(), color = accent)
        Text(hint, style = MaterialTheme.typography.labelSmall, color = AspirraThemeTokens.colors.textMuted, maxLines = 1)
    }
}

@Composable
private fun SubjectMetricRow(label: String, count: Int, max: Int, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(
                "$count",
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = color,
                fontWeight = FontWeight.SemiBold,
            )
        }
        AnimatedProgressBar(progress = count.toFloat() / max.coerceAtLeast(1), fillColor = color, height = 7.dp)
    }
}
