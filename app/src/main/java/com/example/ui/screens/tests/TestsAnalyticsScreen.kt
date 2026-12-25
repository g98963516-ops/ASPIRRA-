package com.example.ui.screens.tests

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.TestRecordEntity
import com.example.data.model.ExamType
import com.example.ui.components.AnimatedSegmentBar
import com.example.ui.components.AspirraCard
import com.example.ui.components.EmptyStateView
import com.example.ui.motion.AnimatedProgressBar
import com.example.ui.motion.AspirraMotion
import com.example.ui.theme.AspirraThemeTokens
import com.example.ui.theme.CoralError
import com.example.ui.theme.MonoFontFamily
import com.example.ui.util.DateUtils
import kotlinx.coroutines.launch

@Composable
fun TestsAnalyticsScreen(
    tests: List<TestRecordEntity>,
    onSaveTest: (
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
    ) -> Unit,
    onDeleteTest: (String) -> Unit,
    onOpenTestCentre: () -> Unit = {},
    activeCbtCount: Int = 0,
    onResumeCbt: () -> Unit = {},
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val tab = pagerState.currentPage
    var showAdd by remember { mutableStateOf(false) }

    val completed = remember(tests) { tests.filter { !it.isUpcoming }.sortedBy { it.testDateEpochDay } }
    val upcoming = remember(tests) { tests.filter { it.isUpcoming }.sortedBy { it.testDateEpochDay } }
    val colors = AspirraThemeTokens.colors

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAdd = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("tests_add_fab"),
            ) { Icon(Icons.Rounded.Add, contentDescription = "Log test record") }
        },
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Tests & Analytics", style = MaterialTheme.typography.headlineLarge)
                    Surface(shape = RoundedCornerShape(10.dp), color = colors.success.copy(alpha = 0.14f)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = "Private", tint = colors.success, modifier = Modifier.size(12.dp))
                            Text("Private", style = MaterialTheme.typography.labelSmall, color = colors.success, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                // Launch JEE Main / JEE Advanced CBT Examination Engine
                AspirraCard(
                    modifier = Modifier.fillMaxWidth().testTag("open_test_centre_card"),
                    padding = 14.dp,
                    onClick = if (activeCbtCount > 0) onResumeCbt else onOpenTestCentre,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (activeCbtCount > 0) "Resume Active CBT Exam ($activeCbtCount)" else "JEE Main & Advanced Test Centre",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                if (activeCbtCount > 0) "Original deadline preserved · Tap to continue" else "Full mocks, chapter tests, PYQ library & Improvement",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { onOpenTestCentre() },
                        ) {
                            Text(
                                "Open →",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                AnimatedSegmentBar(
                    options = listOf("Analytics", "History", "Upcoming"),
                    selectedIndex = tab,
                    onSelected = { idx -> scope.launch { pagerState.animateScrollToPage(idx) } },
                )
                Spacer(Modifier.height(12.dp))

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    pageSpacing = 12.dp,
                ) { page ->
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 84.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        when (page) {
                        0 -> {
                            if (completed.isEmpty()) {
                                item {
                                    EmptyStateView(
                                        icon = Icons.Rounded.AutoGraph,
                                        title = "No completed test records yet",
                                        description = "Add JEE Main or JEE Advanced mock scores manually to unlock score trends, accuracy, and subject comparisons. Nothing is ever invented or published.",
                                        actionLabel = "Log First Test",
                                        onAction = { showAdd = true },
                                    )
                                }
                            } else {
                                item {
                                    val avgPct = completed.map {
                                        val tot = it.physicsMarks + it.chemistryMarks + it.mathMarks
                                        val max = (it.physicsMax + it.chemistryMax + it.mathMax).coerceAtLeast(1f)
                                        (tot / max) * 100f
                                    }.average().toFloat()
                                    val totalCorrect = completed.sumOf { it.correctCount }
                                    val totalAttempted = completed.sumOf { it.attemptedQuestions }
                                    val accuracyText = if (totalAttempted > 0) {
                                        "${((totalCorrect.toFloat() / totalAttempted) * 100).toInt()}%"
                                    } else {
                                        "—"
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        AspirraCard(modifier = Modifier.weight(1f), padding = 14.dp) {
                                            Text("Tests Logged", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                                            Text("${completed.size}", style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily))
                                        }
                                        AspirraCard(modifier = Modifier.weight(1f), padding = 14.dp) {
                                            Text("Avg Score", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                                            Text("${avgPct.toInt()}%", style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.primary)
                                        }
                                        AspirraCard(modifier = Modifier.weight(1f), padding = 14.dp) {
                                            Text("Accuracy", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                                            Text(accuracyText, style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily), color = colors.success)
                                        }
                                    }
                                }
                                item {
                                    AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                                        Text("Score Trend (%)", style = MaterialTheme.typography.titleMedium)
                                        Spacer(Modifier.height(12.dp))
                                        ScoreTrendChart(
                                            values = completed.map {
                                                val tot = it.physicsMarks + it.chemistryMarks + it.mathMarks
                                                val max = (it.physicsMax + it.chemistryMax + it.mathMax).coerceAtLeast(1f)
                                                (tot / max).coerceIn(0f, 1f)
                                            },
                                            lineColor = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                item {
                                    val phyAvg = completed.map { (it.physicsMarks / it.physicsMax.coerceAtLeast(1f)).coerceIn(0f, 1f) }.average().toFloat()
                                    val cheAvg = completed.map { (it.chemistryMarks / it.chemistryMax.coerceAtLeast(1f)).coerceIn(0f, 1f) }.average().toFloat()
                                    val matAvg = completed.map { (it.mathMarks / it.mathMax.coerceAtLeast(1f)).coerceIn(0f, 1f) }.average().toFloat()
                                    AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                                        Text("Subject Comparison (Avg %)", style = MaterialTheme.typography.titleMedium)
                                        Spacer(Modifier.height(12.dp))
                                        SubjectCompareBar("Physics", phyAvg, colors.physics)
                                        Spacer(Modifier.height(10.dp))
                                        SubjectCompareBar("Chemistry", cheAvg, colors.chemistry)
                                        Spacer(Modifier.height(10.dp))
                                        SubjectCompareBar("Mathematics", matAvg, colors.math)
                                    }
                                }
                            }
                        }

                        1 -> {
                            if (completed.isEmpty()) {
                                item {
                                    EmptyStateView(
                                        icon = Icons.Rounded.AutoGraph,
                                        title = "No history yet",
                                        description = "Logged tests appear here with subject-wise breakdowns.",
                                        actionLabel = "Log Test",
                                        onAction = { showAdd = true },
                                    )
                                }
                            } else {
                                items(completed.reversed(), key = { it.id }) { test ->
                                    TestRecordCard(test = test, onDelete = { onDeleteTest(test.id) })
                                }
                            }
                        }

                        else -> {
                            if (upcoming.isEmpty()) {
                                item {
                                    EmptyStateView(
                                        icon = Icons.Rounded.AutoGraph,
                                        title = "No upcoming tests scheduled",
                                        description = "Add coaching or self-mock dates so they appear in your Calendar and Overview.",
                                        actionLabel = "Schedule Test",
                                        onAction = { showAdd = true },
                                    )
                                }
                            } else {
                                items(upcoming, key = { it.id }) { test ->
                                    TestRecordCard(test = test, onDelete = { onDeleteTest(test.id) })
                                }
                            }
                        }
                    }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddTestDialog(
            initialUpcoming = tab == 2,
            onDismiss = { showAdd = false },
            onSave = { title, type, day, phy, phyMax, che, cheMax, mat, matMax, att, cor, inc, notes, upc ->
                onSaveTest(title, type, day, phy, phyMax, che, cheMax, mat, matMax, att, cor, inc, notes, upc)
                showAdd = false
            },
        )
    }
}

@Composable
private fun ScoreTrendChart(values: List<Float>, lineColor: Color) {
    val gridColor = AspirraThemeTokens.colors.border
    val progress by animateFloatAsState(1f, tween(700, easing = AspirraMotion.EmphasizedDecelerate), label = "trend")
    Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
        val w = size.width
        val h = size.height
        val pad = 12.dp.toPx()
        // Horizontal guide lines
        listOf(0f, 0.5f, 1f).forEach { frac ->
            val y = pad + (h - 2 * pad) * frac
            drawLine(gridColor.copy(alpha = 0.5f), Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
        }
        if (values.size == 1) {
            val y = pad + (h - 2 * pad) * (1f - values.first())
            drawCircle(lineColor, radius = 6.dp.toPx(), center = Offset(w / 2f, y))
            return@Canvas
        }
        val stepX = (w - 2 * pad) / (values.size - 1).coerceAtLeast(1)
        val path = Path()
        val fillPath = Path()
        values.forEachIndexed { i, v ->
            val x = pad + i * stepX
            val y = pad + (h - 2 * pad) * (1f - v * progress)
            if (i == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, h - pad)
                fillPath.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(pad + (values.size - 1) * stepX, h - pad)
        fillPath.close()
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.28f), Color.Transparent)),
        )
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        values.forEachIndexed { i, v ->
            val x = pad + i * stepX
            val y = pad + (h - 2 * pad) * (1f - v * progress)
            drawCircle(lineColor, radius = 4.5.dp.toPx(), center = Offset(x, y))
        }
    }
}

@Composable
private fun SubjectCompareBar(label: String, value: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily), color = color)
        }
        AnimatedProgressBar(progress = value, fillColor = color, height = 8.dp)
    }
}

@Composable
private fun TestRecordCard(test: TestRecordEntity, onDelete: () -> Unit) {
    val colors = AspirraThemeTokens.colors
    val total = test.physicsMarks + test.chemistryMarks + test.mathMarks
    val maxTotal = test.physicsMax + test.chemistryMax + test.mathMax
    AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 14.dp) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(test.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${test.examType.replace("_", " ")} · ${DateUtils.formatFullDate(test.testDateEpochDay)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
            }
            if (!test.isUpcoming) {
                Text(
                    "${total.toInt()}/${maxTotal.toInt()}",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete test", tint = CoralError.copy(alpha = 0.8f))
            }
        }
        if (!test.isUpcoming) {
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("PHY ${test.physicsMarks.toInt()}/${test.physicsMax.toInt()}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = colors.physics)
                Text("CHE ${test.chemistryMarks.toInt()}/${test.chemistryMax.toInt()}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = colors.chemistry)
                Text("MAT ${test.mathMarks.toInt()}/${test.mathMax.toInt()}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = colors.math)
            }
            if (test.attemptedQuestions > 0) {
                val acc = ((test.correctCount.toFloat() / test.attemptedQuestions) * 100).toInt()
                Spacer(Modifier.height(4.dp))
                Text(
                    "Attempted ${test.attemptedQuestions} · Correct ${test.correctCount} · Wrong ${test.incorrectCount} · Accuracy $acc%",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
            }
        }
    }
}

@Composable
private fun AddTestDialog(
    initialUpcoming: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, Long, Float, Float, Float, Float, Float, Float, Int, Int, Int, String, Boolean) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var examType by remember { mutableStateOf(ExamType.JEE_MAIN.name) }
    var dateIso by remember { mutableStateOf(DateUtils.epochDayToIso(DateUtils.todayEpochDay())) }
    var isUpcoming by remember { mutableStateOf(initialUpcoming) }
    var phy by remember { mutableStateOf("0") }
    var che by remember { mutableStateOf("0") }
    var mat by remember { mutableStateOf("0") }
    var maxEach by remember { mutableStateOf("100") }
    var attempted by remember { mutableStateOf("") }
    var correct by remember { mutableStateOf("") }
    var incorrect by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Test Record") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Test name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(ExamType.JEE_MAIN to "JEE Main", ExamType.JEE_ADVANCED to "JEE Adv").forEach { (et, label) ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    examType = et.name
                                    maxEach = if (et == ExamType.JEE_MAIN) "100" else "60"
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (examType == et.name) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (examType == et.name) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isUpcoming, onCheckedChange = { isUpcoming = it })
                    Text("Mark as upcoming scheduled test", style = MaterialTheme.typography.bodySmall)
                }
                if (!isUpcoming) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = phy, onValueChange = { phy = it }, label = { Text("Phy") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = che, onValueChange = { che = it }, label = { Text("Che") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = mat, onValueChange = { mat = it }, label = { Text("Mat") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = maxEach, onValueChange = { maxEach = it }, label = { Text("Max/subj") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = attempted, onValueChange = { attempted = it.filter(Char::isDigit) }, label = { Text("Att") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = correct, onValueChange = { correct = it.filter(Char::isDigit) }, label = { Text("Cor") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = incorrect, onValueChange = { incorrect = it.filter(Char::isDigit) }, label = { Text("Inc") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = {
                    val m = maxEach.toFloatOrNull() ?: 100f
                    onSave(
                        title,
                        examType,
                        DateUtils.parseIsoDateToEpochDay(dateIso) ?: DateUtils.todayEpochDay(),
                        phy.toFloatOrNull() ?: 0f, m,
                        che.toFloatOrNull() ?: 0f, m,
                        mat.toFloatOrNull() ?: 0f, m,
                        attempted.toIntOrNull() ?: 0,
                        correct.toIntOrNull() ?: 0,
                        incorrect.toIntOrNull() ?: 0,
                        notes,
                        isUpcoming,
                    )
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
