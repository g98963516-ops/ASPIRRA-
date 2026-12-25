package com.example.ui.screens.exam

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.exam.ExamImprovementEngine
import com.example.data.exam.ExamStartRequest
import com.example.data.local.ErrorRecordEntity
import com.example.data.local.ExamResultEntity
import com.example.ui.components.AspirraCard
import com.example.ui.components.AspirraPrimaryButton
import com.example.ui.components.AspirraSubTopBar
import com.example.ui.components.EmptyStateView
import com.example.ui.motion.AnimatedProgressBar
import com.example.ui.theme.AspirraThemeTokens
import com.example.ui.theme.CoralError
import com.example.ui.theme.MonoFontFamily

@Composable
fun ImprovementCentreScreen(
    results: List<ExamResultEntity>,
    errorRecords: List<ErrorRecordEntity>,
    onBack: () -> Unit,
    onLaunchCustomPractice: (ExamStartRequest) -> Unit,
) {
    val summary = remember(results, errorRecords) { ExamImprovementEngine.compute(results, errorRecords) }
    val colors = AspirraThemeTokens.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AspirraSubTopBar(
            title = "Improvement Centre",
            subtitle = "Strictly derived from real test history",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!summary.hasEnoughData) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.TrendingUp,
                        title = "Not enough test data yet",
                        description = "Complete at least one timed test in the Test Centre to unlock strong/weak chapter analysis, speed comparisons, and targeted Custom Practice recommendations. ASPIRRA never invents scores, ranks, or percentiles.",
                        actionLabel = "Back to Test Centre",
                        onAction = onBack,
                    )
                }
            } else {
                item {
                    AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                        Text("Previous vs Latest Comparison", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Latest Score", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                                Text("${summary.latestScorePct}%", style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.primary)
                                Text(
                                    summary.scoreDeltaPct?.let { d -> "Δ ${if (d >= 0) "+" else ""}$d% vs prev" } ?: "First completed test",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if ((summary.scoreDeltaPct ?: 0f) >= 0f) colors.success else CoralError,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Accuracy", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                                Text("${summary.latestAccuracyPct}%", style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily), color = colors.success)
                                Text(
                                    "Avg ${summary.latestAvgTimeSec.toInt()}s / Q",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                )
                            }
                        }
                    }
                }

                // Error Notebook integration snapshot
                item {
                    AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                        Text("Error Notebook Status", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        val totalErr = (summary.resolvedErrors + summary.unresolvedErrors).coerceAtLeast(1)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Resolved: ${summary.resolvedErrors}", style = MaterialTheme.typography.bodySmall, color = colors.success)
                            Text("Unresolved: ${summary.unresolvedErrors}", style = MaterialTheme.typography.bodySmall, color = colors.warning)
                        }
                        Spacer(Modifier.height(6.dp))
                        AnimatedProgressBar(
                            progress = summary.resolvedErrors.toFloat() / totalErr,
                            fillColor = colors.success,
                            height = 8.dp,
                        )
                        if (summary.repeatedMistakeCategories.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Repeated categories: " + summary.repeatedMistakeCategories.entries.joinToString(" · ") { "${it.key} (${it.value})" },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                            )
                        }
                    }
                }

                // Weak Chapters + One-Tap Custom Practice Launch
                if (summary.weakChapters.isNotEmpty()) {
                    item {
                        AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                            Text("Chapters Needing More Practice", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            summary.weakChapters.forEach { ch ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("${ch.subject.take(3)} · ${ch.chapterName}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    Text("${ch.accuracyPct.toInt()}% (✗${ch.incorrect})", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = CoralError)
                                }
                                Spacer(Modifier.height(4.dp))
                            }
                            Spacer(Modifier.height(10.dp))
                            AspirraPrimaryButton(
                                text = "Launch Weak-Chapter Custom Practice",
                                onClick = {
                                    val subjects = summary.weakChapters.map { it.subject }.distinct()
                                    val chIds = summary.weakChapters.map { it.chapterId }.toSet()
                                    onLaunchCustomPractice(
                                        ExamStartRequest(
                                            title = "Custom Practice · Weak Chapters",
                                            examType = "JEE_MAIN",
                                            mode = "CUSTOM_PRACTICE",
                                            selectedSubjects = subjects,
                                            selectedChapterIds = chIds,
                                            useAllChaptersForSelectedSubjects = false,
                                        ),
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                // Strong Chapters
                if (summary.strongChapters.isNotEmpty()) {
                    item {
                        AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                            Text("Strong Chapters (Keep Steady)", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            summary.strongChapters.forEach { ch ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${ch.subject.take(3)} · ${ch.chapterName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                    Text("${ch.accuracyPct.toInt()}% acc", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = colors.success)
                                }
                                Spacer(Modifier.height(4.dp))
                            }
                        }
                    }
                }

                // Topics Needing Revision
                if (summary.topicsNeedingRevision.isNotEmpty()) {
                    item {
                        AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                            Text("Topics to Revise Next", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            summary.topicsNeedingRevision.forEach { t ->
                                Text(
                                    "• ${t.topicName} (${t.chapterName}) — ${t.incorrect} miss${if (t.incorrect == 1) "" else "es"}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Spacer(Modifier.height(4.dp))
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
