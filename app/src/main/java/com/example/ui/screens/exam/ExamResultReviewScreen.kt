package com.example.ui.screens.exam

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.exam.ExamScoringAndSelectionEngine
import com.example.data.local.ExamAnswerEntity
import com.example.data.local.ExamQuestionAnswerEntity
import com.example.data.local.ExamQuestionEntity
import com.example.data.model.ErrorCategory
import com.example.ui.components.AnimatedSegmentBar
import com.example.ui.components.AspirraCard
import com.example.ui.components.AspirraSubTopBar
import com.example.ui.exam.ReviewUiState
import com.example.ui.motion.AnimatedProgressBar
import com.example.ui.theme.AspirraThemeTokens
import com.example.ui.theme.ChemistryColor
import com.example.ui.theme.CoralError
import com.example.ui.theme.MathColor
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PhysicsColor
import com.example.ui.util.DateUtils

@Composable
fun ExamResultReviewScreen(
    reviewState: ReviewUiState,
    onBack: () -> Unit,
    onAddToErrorNotebook: (
        subject: String,
        chapterName: String,
        topicName: String,
        category: String,
        questionRef: String,
        studentMistake: String,
        correctSolution: String,
        revisionSuggestion: String,
    ) -> Unit,
    onOpenPairedPaper: ((String) -> Unit)? = null,
    pairedPaperId: String? = null,
) {
    val result = reviewState.result
    val colors = AspirraThemeTokens.colors
    var tab by remember { mutableStateOf(0) } // 0 = Summary, 1 = Solutions & Review
    var notebookTarget by remember { mutableStateOf<Triple<ExamQuestionEntity, ExamAnswerEntity, ExamQuestionAnswerEntity>?>(null) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
        AspirraSubTopBar(
            title = result?.title ?: "Exam Report",
            subtitle = if (result != null) {
                "${result.examType.replace("_", " ")} · ${if (result.autoSubmitted) "Auto-Submitted on Expiry" else "Submitted"}"
            } else "Loading…",
            onBack = onBack,
        )

        if (result == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No submitted report found.", color = colors.textMuted)
            }
            return@Column
        }

        val subjects = remember(result.subjectBreakdownJson) { ExamScoringAndSelectionEngine.decodeSubjects(result.subjectBreakdownJson) }
        val chapters = remember(result.chapterBreakdownJson) { ExamScoringAndSelectionEngine.decodeChapters(result.chapterBreakdownJson) }

        LazyColumn(
            modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                AnimatedSegmentBar(
                    options = listOf("Score Summary", "Solutions (${reviewState.items.size})"),
                    selectedIndex = tab,
                    onSelected = { tab = it },
                )
            }

            if (pairedPaperId != null && onOpenPairedPaper != null) {
                item {
                    AspirraCard(
                        modifier = Modifier.fillMaxWidth(),
                        padding = 14.dp,
                        onClick = { onOpenPairedPaper(pairedPaperId) },
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Compulsory Paper 2 Ready", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                Text("Open your queued JEE Advanced Paper 2 simulation.", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                            }
                            Text("Start →", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (tab == 0) {
                item {
                    AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 18.dp) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("Total Score", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                                Text(
                                    "${result.totalScore} / ${result.maxMarks.toInt()}",
                                    style = MaterialTheme.typography.headlineLarge.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${result.percentage}%", style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily), color = colors.success)
                                Text("Accuracy ${result.accuracy}%", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            MiniStat("Correct", "${result.correctCount}", colors.success)
                            MiniStat("Wrong", "${result.incorrectCount}", CoralError)
                            MiniStat("Partial", "${result.partialCount}", colors.warning)
                            MiniStat("Skipped", "${result.unattemptedCount}", colors.textMuted)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(15.dp))
                            Text(
                                "Time ${DateUtils.formatSecondsTimer(result.totalTimeSeconds)} · Avg ${result.avgQuestionTimeSeconds.toInt()}s/Q · Syllabus ${result.syllabusVersionId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                            )
                        }
                    }
                }

                item {
                    AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                        Text("Subject-Wise Breakdown", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))
                        subjects.forEach { s ->
                            val accent = when (s.subject) { "PHYSICS" -> PhysicsColor; "CHEMISTRY" -> ChemistryColor; else -> MathColor }
                            val frac = if (s.maxMarks > 0f) (s.score / s.maxMarks).coerceIn(0f, 1f) else 0f
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(s.subject.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${s.score}/${s.maxMarks.toInt()}  (✓${s.correct} ✗${s.incorrect} ◐${s.partial} —${s.unattempted})",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = accent,
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                AnimatedProgressBar(progress = frac, fillColor = accent, height = 7.dp)
                            }
                        }
                    }
                }

                if (chapters.isNotEmpty()) {
                    item {
                        AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                            Text("Chapter-Wise Performance", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            chapters.forEach { ch ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ch.chapterName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                        Text("${ch.subject.take(3)} · Avg ${ch.totalTimeSeconds}s", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                                    }
                                    Text(
                                        "✓${ch.correct} ✗${ch.incorrect} · ${ch.score}m",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(reviewState.items) { idx, triple ->
                    val (q, ans, key) = triple
                    val statusColor = when {
                        ans.responseText.isBlank() -> colors.textMuted
                        ans.isCorrect == true -> colors.success
                        ans.marksAwarded > 0f -> colors.warning
                        else -> CoralError
                    }
                    val statusIcon = when {
                        ans.responseText.isBlank() -> Icons.Rounded.RemoveCircleOutline
                        ans.isCorrect == true -> Icons.Rounded.CheckCircle
                        else -> Icons.Rounded.Cancel
                    }
                    AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 14.dp) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(statusIcon, contentDescription = null, tint = statusColor, modifier = Modifier.size(18.dp))
                                Text("Q${idx + 1} · ${q.subject.take(3)} · ${q.chapterName}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                "${if (ans.marksAwarded > 0) "+" else ""}${ans.marksAwarded}m · ${ans.timeSpentSeconds}s",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = statusColor,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            ExamScoringAndSelectionEngine.buildExamMetadataHeader(q),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                        )
                        Spacer(Modifier.height(6.dp))
                        QuestionStatementView(
                            statement = q.statement,
                            questionId = q.id,
                            style = MaterialTheme.typography.bodyMedium,
                            textColor = MaterialTheme.colorScheme.onSurface,
                        )
                        if (q.diagramVectorKey.isNotBlank() || q.diagramImageUrl.isNotBlank() || q.diagramHint.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            QuestionDiagramView(
                                diagramVectorKey = q.diagramVectorKey,
                                diagramImageUrl = q.diagramImageUrl,
                                diagramHint = q.diagramHint,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Your Response: ${ans.responseText.ifBlank { "Unattempted" }}   |   Correct Answer: ${key.correctAnswer}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            color = statusColor,
                        )
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Verified Solution (${key.verifiedBy})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = formatMathRichText(key.solutionText),
                                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        if (ans.isCorrect != true) {
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { notebookTarget = triple },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Add to ${q.subject.lowercase().replaceFirstChar { it.uppercase() }} Error Notebook")
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
    }

    notebookTarget?.let { (q, ans, key) ->
        var chosenCategory by remember(q.id) { mutableStateOf(ErrorCategory.CONCEPTUAL.name) }
        var mistakeNote by remember(q.id) {
            mutableStateOf("Answered '${ans.responseText.ifBlank { "Unattempted" }}' instead of '${key.correctAnswer}'.")
        }
        var suggestion by remember(q.id) { mutableStateOf("Revisit ${q.chapterName} — ${q.topicName}.") }

        AlertDialog(
            onDismissRequest = { notebookTarget = null },
            title = { Text("Add to Error Notebook") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Subject: ${q.subject} · Classify the mistake yourself based on evidence (never auto-assumed):",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            ErrorCategory.CONCEPTUAL to "Concept",
                            ErrorCategory.CALCULATION to "Calc",
                            ErrorCategory.SILLY to "Silly",
                        ).forEach { (cat, label) ->
                            val sel = chosenCategory == cat.name
                            Surface(
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(10.dp)).clickable { chosenCategory = cat.name },
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                    OutlinedTextField(value = mistakeNote, onValueChange = { mistakeNote = it }, label = { Text("What went wrong") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = suggestion, onValueChange = { suggestion = it }, label = { Text("Revision action") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onAddToErrorNotebook(
                        q.subject,
                        q.chapterName,
                        q.topicName,
                        chosenCategory,
                        "${q.id}: ${q.statement.take(80)}",
                        mistakeNote,
                        "Correct Answer: ${key.correctAnswer}\n${key.solutionText}",
                        suggestion,
                    )
                    notebookTarget = null
                }) { Text("Save to Notebook") }
            },
            dismissButton = { TextButton(onClick = { notebookTarget = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun MiniStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily), color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = AspirraThemeTokens.colors.textMuted)
    }
}
