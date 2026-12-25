package com.example.ui.screens.exam

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.data.exam.CbtQuestionView
import com.example.data.exam.ExamScoringAndSelectionEngine
import com.example.data.local.ExamAnswerEntity
import com.example.ui.exam.ActiveCbtUiState
import com.example.ui.theme.AspirraThemeTokens
import com.example.ui.theme.ChemistryColor
import com.example.ui.theme.CoralError
import com.example.ui.theme.MathColor
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PhysicsColor
import com.example.ui.util.DateUtils

/**
 * Distraction-free JEE Computer-Based Test (CBT) interface.
 *
 * SECURITY GUARANTEE:
 * Receives [ActiveCbtUiState] which contains ONLY prompts, options, and saved user responses.
 * Correct answers, solutions, and correctness indicators are NEVER passed into or rendered here.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CbtExamScreen(
    state: ActiveCbtUiState,
    onSelectResponse: (String) -> Unit,
    onClearResponse: () -> Unit,
    onToggleMarkForReview: () -> Unit,
    onJumpToQuestion: (Int) -> Unit,
    onSaveAndExit: () -> Unit,
    onLifecyclePause: () -> Unit,
    onLifecycleResume: () -> Unit,
    onSubmitExam: () -> Unit,
    onMissingContent: (String) -> Unit = {},
) {
    val session = state.session ?: return
    val currentQ = state.questions.getOrNull(state.currentIndex) ?: return
    val currentAns = state.answersByQuestionId[currentQ.question.id] ?: ExamAnswerEntity(session.id, currentQ.question.id)
    val colors = AspirraThemeTokens.colors

    var showPalette by remember { mutableStateOf(false) }
    var showSubmitConfirm by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var fontScale by remember { mutableFloatStateOf(1f) }

    // Auto-save on backgrounding & re-anchor monotonic countdown when genuinely returning from background
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasPaused by remember(session.id) { mutableStateOf(false) }
    DisposableEffect(lifecycleOwner, session.id) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    hasPaused = true
                    onLifecyclePause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (hasPaused) {
                        hasPaused = false
                        onLifecycleResume()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler { showExitConfirm = true }

    val timerColor = when {
        state.remainingSeconds <= 120L -> CoralError
        state.remainingSeconds <= 600L -> colors.warning
        else -> MaterialTheme.colorScheme.primary
    }

    val subjectsPresent = remember(state.questions) {
        state.questions.map { it.question.subject }.distinct()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
        // Fixed distraction-free examination header with tamper-resistant countdown timer
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = { showExitConfirm = true }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Save and exit exam")
                }
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "${if (session.examType == "JEE_MAIN") "JEE Main" else "JEE Adv"} · P${session.paperNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = timerColor.copy(alpha = 0.14f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = "Remaining time", tint = timerColor, modifier = Modifier.size(15.dp))
                            Text(
                                DateUtils.formatSecondsTimer(state.remainingSeconds),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                color = timerColor,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                TextButton(
                    onClick = { showSubmitConfirm = true },
                    modifier = Modifier.testTag("cbt_submit_button"),
                ) {
                    Text("Submit", color = CoralError, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Honest shortage notice banner if bank had fewer items than full blueprint
        if (!state.shortageNotice.isNullOrBlank()) {
            Surface(
                color = colors.warning.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    state.shortageNotice,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }

        // Subject jump tabs + Font zoom + Palette button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                subjectsPresent.forEach { subj ->
                    val isActive = currentQ.question.subject == subj
                    val accent = when (subj) { "PHYSICS" -> PhysicsColor; "CHEMISTRY" -> ChemistryColor; else -> MathColor }
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                val firstIdx = state.questions.indexOfFirst { it.question.subject == subj }
                                if (firstIdx >= 0) onJumpToQuestion(firstIdx)
                            },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isActive) accent else MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                            Text(
                                subj.take(3),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "A−",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.clickable { fontScale = (fontScale - 0.1f).coerceAtLeast(0.85f) }.padding(8.dp),
                )
                Text(
                    "A+",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.clickable { fontScale = (fontScale + 0.1f).coerceAtLeast(0.85f).coerceAtMost(1.35f) }.padding(8.dp),
                )
                IconButton(onClick = { showPalette = true }, modifier = Modifier.testTag("cbt_palette_button")) {
                    Icon(Icons.Rounded.GridView, contentDescription = "Open question palette")
                }
            }
        }

        // Scrollable Question Body
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "q_stem_${currentQ.question.id}") {
                // Single Column root inside item{} prevents sibling stacking/layout bugs
                val q = currentQ.question
                val metaHeader = remember(q.id, q.contentKind, q.pyqYear, q.pyqSession, q.pyqDate, q.pyqShift) {
                    ExamScoringAndSelectionEngine.buildExamMetadataHeader(q)
                }
                val subjectAccent = when (q.subject) {
                    "PHYSICS" -> PhysicsColor
                    "CHEMISTRY" -> ChemistryColor
                    else -> MathColor
                }
                var flaggedOnce by remember(q.id) { mutableStateOf(false) }

                Column(
                    modifier = Modifier.fillMaxWidth().testTag("cbt_question_stem_container"),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // 4. Question number, section & exact marking scheme
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Q${state.currentIndex + 1} of ${state.questions.size} · ${currentQ.sectionLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Text(
                                "+${q.positiveMarks.toInt()} / ${q.negativeMarks.toInt()}" +
                                    if (q.partialMarkingRule == "JEE_ADV_PLUS1_PER_CORRECT") " (Partial +1)" else "",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    // 5. Exam / Year / Session / Shift / Source label (never fabricated)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (q.contentKind == "LICENSED_PYQ") subjectAccent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, if (q.contentKind == "LICENSED_PYQ") subjectAccent.copy(alpha = 0.4f) else colors.border),
                    ) {
                        Text(
                            metaHeader,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (q.contentKind == "LICENSED_PYQ") subjectAccent else colors.textMuted,
                        )
                    }

                    // 6. Chapter & Topic label
                    Text(
                        "${q.subject} · ${q.chapterName}" + if (q.topicName.isNotBlank()) " · ${q.topicName}" else "",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = subjectAccent,
                    )

                    Spacer(Modifier.height(2.dp))

                    // 7. Complete Question Statement (guaranteed high-contrast visible, math/table aware)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                            QuestionStatementView(
                                statement = q.statement,
                                questionId = q.id,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = (16.5f * fontScale).sp,
                                    lineHeight = (25f * fontScale).sp,
                                ),
                                textColor = MaterialTheme.colorScheme.onBackground,
                                onMissingContent = {
                                    if (!flaggedOnce) {
                                        flaggedOnce = true
                                        onMissingContent(q.id)
                                    }
                                },
                            )
                        }
                    }

                    // 8. Diagram / Image if present
                    QuestionDiagramView(
                        diagramVectorKey = q.diagramVectorKey,
                        diagramImageUrl = q.diagramImageUrl,
                        diagramHint = q.diagramHint,
                    )
                }
            }

            // Format-specific interactive answer surface
            item {
                when (currentQ.sectionFormat) {
                    "SINGLE_CORRECT" -> SingleCorrectInput(
                        options = currentQ.options,
                        selectedKey = currentAns.responseText,
                        fontScale = fontScale,
                        onSelect = onSelectResponse,
                    )

                    "MULTIPLE_CORRECT" -> MultipleCorrectInput(
                        options = currentQ.options,
                        responseCsv = currentAns.responseText,
                        fontScale = fontScale,
                        partialRule = currentQ.question.partialMarkingRule,
                        onChangeCsv = onSelectResponse,
                    )

                    "NUMERICAL" -> NumericalInput(
                        value = currentAns.responseText,
                        validationRule = currentQ.question.answerValidationRule,
                        onChange = onSelectResponse,
                    )

                    "MATCHING" -> MatchingInput(
                        left = currentQ.matchingLeft,
                        right = currentQ.matchingRight,
                        responseCsv = currentAns.responseText,
                        onChangeCsv = onSelectResponse,
                    )
                }
            }
        }

        // Fixed Distraction-Free Action Bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onClearResponse,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear", style = MaterialTheme.typography.labelMedium)
                    }
                    val isMarked = currentAns.paletteState == "MARKED_REVIEW" || currentAns.paletteState == "ANSWERED_MARKED"
                    OutlinedButton(
                        onClick = onToggleMarkForReview,
                        modifier = Modifier.weight(1.2f).heightIn(min = 48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (isMarked) MathColor else MaterialTheme.colorScheme.onBackground,
                        ),
                    ) {
                        Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isMarked) "Marked" else "Mark Review", style = MaterialTheme.typography.labelMedium)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { if (state.currentIndex > 0) onJumpToQuestion(state.currentIndex - 1) },
                        enabled = state.currentIndex > 0,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Prev")
                    }
                    Button(
                        onClick = {
                            if (state.currentIndex < state.questions.lastIndex) {
                                onJumpToQuestion(state.currentIndex + 1)
                            } else {
                                showSubmitConfirm = true
                            }
                        },
                        modifier = Modifier.weight(1.3f).heightIn(min = 48.dp).testTag("cbt_save_next_button"),
                    ) {
                        Text(if (state.currentIndex < state.questions.lastIndex) "Save & Next" else "Review & Submit")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
    }

    if (showPalette) {
        ModalBottomSheet(onDismissRequest = { showPalette = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)) {
                Text("Question Palette", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PaletteLegend("Answered", colors.success)
                    PaletteLegend("Ans+Review", PhysicsColor)
                    PaletteLegend("Not Ans", CoralError)
                    PaletteLegend("Review", MathColor)
                    PaletteLegend("Unvisited", colors.textMuted)
                }
                Spacer(Modifier.height(12.dp))
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 48.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.questions) { qv ->
                        val ans = state.answersByQuestionId[qv.question.id]
                        val pState = ans?.paletteState ?: "NOT_VISITED"
                        val bg = when (pState) {
                            "ANSWERED" -> colors.success
                            "ANSWERED_MARKED" -> PhysicsColor
                            "MARKED_REVIEW" -> MathColor
                            "NOT_ANSWERED" -> CoralError
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                        val fg = if (pState == "NOT_VISITED") MaterialTheme.colorScheme.onSurface else Color.White
                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onJumpToQuestion(qv.index)
                                    showPalette = false
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = bg,
                            border = if (qv.index == state.currentIndex) BorderStroke(2.dp, MaterialTheme.colorScheme.onBackground) else null,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("${qv.index + 1}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = fg)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showSubmitConfirm) {
        val answeredCount = state.answersByQuestionId.values.count { it.responseText.isNotBlank() }
        val unattemptedCount = (state.questions.size - answeredCount).coerceAtLeast(0)
        AlertDialog(
            onDismissRequest = { showSubmitConfirm = false },
            title = { Text("Submit Examination?") },
            text = {
                Text("Answered: $answeredCount · Unattempted: $unattemptedCount.\nAfter submitting, the test is locked and solutions will be unlocked.")
            },
            confirmButton = {
                TextButton(
                    onClick = { showSubmitConfirm = false; onSubmitExam() },
                    modifier = Modifier.testTag("confirm_submit_exam_button"),
                ) { Text("Submit Final", color = CoralError, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showSubmitConfirm = false }) { Text("Continue Test") } },
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("Save & Exit Exam?") },
            text = {
                Text("All saved answers and question state are preserved. The countdown continues from its original deadline—resuming will not restart the timer.")
            },
            confirmButton = {
                TextButton(onClick = { showExitConfirm = false; onSaveAndExit() }) {
                    Text("Save & Exit")
                }
            },
            dismissButton = { TextButton(onClick = { showExitConfirm = false }) { Text("Stay") } },
        )
    }
}

@Composable
private fun SingleCorrectInput(
    options: List<Pair<String, String>>,
    selectedKey: String,
    fontScale: Float,
    onSelect: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Select ONE option:", style = MaterialTheme.typography.labelSmall, color = AspirraThemeTokens.colors.textMuted)
        options.forEach { (key, text) ->
            val selected = selectedKey.equals(key, ignoreCase = true)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelect(key) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.5.dp, if (selected) MaterialTheme.colorScheme.primary else AspirraThemeTokens.colors.border),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        if (selected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = "Option $key",
                        tint = if (selected) MaterialTheme.colorScheme.primary else AspirraThemeTokens.colors.textMuted,
                    )
                    val richText = remember(text) { formatMathRichText("($key)  $text") }
                    Text(
                        text = richText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = (15f * fontScale).sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun MultipleCorrectInput(
    options: List<Pair<String, String>>,
    responseCsv: String,
    fontScale: Float,
    partialRule: String,
    onChangeCsv: (String) -> Unit,
) {
    val selectedSet = remember(responseCsv) {
        responseCsv.split(",").map { it.trim().uppercase() }.filter { it.isNotEmpty() }.toSet()
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            if (partialRule == "JEE_ADV_PLUS1_PER_CORRECT") "Select ONE OR MORE options (+1 partial per correct if no wrong chosen):"
            else "Select ONE OR MORE options:",
            style = MaterialTheme.typography.labelSmall,
            color = AspirraThemeTokens.colors.textMuted,
        )
        options.forEach { (key, text) ->
            val checked = key.uppercase() in selectedSet
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        val next = if (checked) selectedSet - key.uppercase() else selectedSet + key.uppercase()
                        onChangeCsv(next.sorted().joinToString(","))
                    },
                shape = RoundedCornerShape(14.dp),
                color = if (checked) MathColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.5.dp, if (checked) MathColor else AspirraThemeTokens.colors.border),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                        contentDescription = "Option $key",
                        tint = if (checked) MathColor else AspirraThemeTokens.colors.textMuted,
                    )
                    val richText = remember(text) { formatMathRichText("($key)  $text") }
                    Text(
                        text = richText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = (15f * fontScale).sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun NumericalInput(
    value: String,
    validationRule: String,
    onChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            if (validationRule == "INTEGER") "Enter integer numerical answer:" else "Enter numerical answer (decimal allowed):",
            style = MaterialTheme.typography.labelSmall,
            color = AspirraThemeTokens.colors.textMuted,
        )
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            label = { Text("Your Numerical Value") },
            keyboardOptions = KeyboardOptions(
                keyboardType = if (validationRule == "INTEGER") KeyboardType.Number else KeyboardType.Decimal,
            ),
            textStyle = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily),
            modifier = Modifier.fillMaxWidth().testTag("cbt_numerical_input"),
        )
        // Dedicated quick numeric keypad (convenient inside CBT)
        val keys = listOf(
            listOf("7", "8", "9"),
            listOf("4", "5", "6"),
            listOf("1", "2", "3"),
            listOf("-", "0", if (validationRule == "INTEGER") "DEL" else "."),
        )
        keys.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { k ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                val next = when (k) {
                                    "DEL" -> if (value.isNotEmpty()) value.dropLast(1) else ""
                                    "-" -> if (value.startsWith("-")) value.removePrefix("-") else "-$value"
                                    else -> value + k
                                }
                                onChange(next)
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, AspirraThemeTokens.colors.border),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(k, style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily))
                        }
                    }
                }
            }
        }
        if (validationRule != "INTEGER") {
            OutlinedButton(
                onClick = { if (value.isNotEmpty()) onChange(value.dropLast(1)) },
                modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp),
            ) { Text("Backspace") }
        }
    }
}

@Composable
private fun MatchingInput(
    left: List<Pair<String, String>>,
    right: List<Pair<String, String>>,
    responseCsv: String,
    onChangeCsv: (String) -> Unit,
) {
    val currentMap = remember(responseCsv) {
        responseCsv.split(",").mapNotNull { t ->
            val p = t.split("-")
            if (p.size == 2 && p[0].isNotBlank() && p[1].isNotBlank()) p[0].trim() to p[1].trim() else null
        }.toMap()
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("List-I", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                left.forEach { (k, v) -> Text("$k. $v", style = MaterialTheme.typography.bodySmall) }
                Spacer(Modifier.height(6.dp))
                Text("List-II", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MathColor)
                right.forEach { (k, v) -> Text("$k. $v", style = MaterialTheme.typography.bodySmall) }
            }
        }
        Text("Select match for each List-I item:", style = MaterialTheme.typography.labelSmall, color = AspirraThemeTokens.colors.textMuted)
        left.forEach { (lk, _) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("$lk →", style = MaterialTheme.typography.titleSmall, modifier = Modifier.width(34.dp))
                right.forEach { (rk, _) ->
                    val chosen = currentMap[lk] == rk
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                val next = currentMap.toMutableMap()
                                next[lk] = rk
                                val encoded = next.entries.sortedBy { it.key }.joinToString(",") { "${it.key}-${it.value}" }
                                onChangeCsv(encoded)
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(rk, color = if (chosen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaletteLegend(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = AspirraThemeTokens.colors.textMuted)
    }
}
