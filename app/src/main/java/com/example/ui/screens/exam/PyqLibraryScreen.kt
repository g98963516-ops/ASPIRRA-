package com.example.ui.screens.exam

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.exam.ExamScoringAndSelectionEngine
import com.example.data.local.ExamQuestionAnswerEntity
import com.example.data.local.ExamQuestionEntity
import com.example.data.local.PyqSourceRecordEntity
import com.example.data.model.ErrorCategory
import com.example.ui.components.AnimatedSegmentBar
import com.example.ui.components.AspirraCard
import com.example.ui.components.AspirraSubTopBar
import com.example.ui.theme.AspirraThemeTokens
import com.example.ui.theme.ChemistryColor
import com.example.ui.theme.CoralError
import com.example.ui.theme.MathColor
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PhysicsColor

/**
 * Complete in-app PYQ & Verified Question Practice Library.
 * Supports multi-filter browsing, transparent copyright/availability status, and a dedicated
 * one-question-at-a-time in-app Practice Viewer with on-demand answer reveal, palette, bookmarking,
 * and one-tap Error Notebook integration.
 */
@Composable
fun PyqLibraryScreen(
    pyqSources: List<PyqSourceRecordEntity>,
    questions: List<ExamQuestionEntity>,
    onToggleBookmark: (String, Boolean) -> Unit,
    onBack: () -> Unit,
    revealedAnswers: Map<String, ExamQuestionAnswerEntity> = emptyMap(),
    onRequestRevealAnswer: (String) -> Unit = {},
    onMissingContent: (String) -> Unit = {},
    onAddToErrorNotebook: (
        subject: String,
        chapterName: String,
        topicName: String,
        category: String,
        questionRef: String,
        studentMistake: String,
        correctSolution: String,
        revisionSuggestion: String,
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
) {
    val context = LocalContext.current
    val colors = AspirraThemeTokens.colors
    var tab by remember { mutableIntStateOf(0) } // 0=Practice Bank, 1=Official PYQs, 2=Saved, 3=Source Status

    // Multi-filter state
    var examFilter by remember { mutableStateOf("ALL") }
    var subjectFilter by remember { mutableStateOf("ALL") }
    var classFilter by remember { mutableStateOf("ALL") }
    var formatFilter by remember { mutableStateOf("ALL") }
    var difficultyFilter by remember { mutableStateOf("ALL") }
    var yearFilter by remember { mutableStateOf("ALL") }
    var chapterQuery by remember { mutableStateOf("") }

    // Dedicated in-app Practice Viewer state (list + starting index)
    var practiceSet by remember { mutableStateOf<List<ExamQuestionEntity>?>(null) }
    var practiceStartIdx by remember { mutableIntStateOf(0) }

    if (practiceSet != null && practiceSet!!.isNotEmpty()) {
        BackHandler { practiceSet = null }
        PracticeQuestionViewer(
            questions = practiceSet!!,
            initialIndex = practiceStartIdx,
            revealedAnswers = revealedAnswers,
            onToggleBookmark = onToggleBookmark,
            onRequestRevealAnswer = onRequestRevealAnswer,
            onMissingContent = onMissingContent,
            onAddToErrorNotebook = onAddToErrorNotebook,
            onExit = { practiceSet = null },
        )
        return
    }

    val originalBank = remember(questions) { questions.filter { it.contentKind == "ORIGINAL_PRACTICE" && it.isPublished && it.verificationStatus == "VERIFIED" } }
    val licensedPyqs = remember(questions) { questions.filter { it.contentKind == "LICENSED_PYQ" && it.isPublished && it.verificationStatus == "VERIFIED" } }
    val bookmarked = remember(questions) { questions.filter { it.isBookmarked } }
    val availableYears = remember(questions) { listOf("ALL") + questions.mapNotNull { it.pyqYear.takeIf(String::isNotBlank) }.distinct().sortedDescending() }

    val baseList = when (tab) {
        0 -> originalBank
        1 -> licensedPyqs
        2 -> bookmarked
        else -> emptyList()
    }
    val filteredList = remember(baseList, examFilter, subjectFilter, classFilter, formatFilter, difficultyFilter, yearFilter, chapterQuery) {
        val qLower = chapterQuery.trim().lowercase()
        baseList.filter { q ->
            (examFilter == "ALL" || q.examType == "BOTH" || q.examType == examFilter) &&
                (subjectFilter == "ALL" || q.subject == subjectFilter) &&
                (classFilter == "ALL" || q.internalClassLevel == classFilter) &&
                (formatFilter == "ALL" || q.format == formatFilter) &&
                (difficultyFilter == "ALL" || q.difficulty == difficultyFilter) &&
                (yearFilter == "ALL" || q.pyqYear == yearFilter) &&
                (qLower.isEmpty() || q.chapterName.lowercase().contains(qLower) || q.topicName.lowercase().contains(qLower) || q.statement.lowercase().contains(qLower))
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            AspirraSubTopBar(
                title = "PYQ & Practice Library",
                subtitle = "Verified Original: ${originalBank.size} · Licensed PYQs: ${licensedPyqs.size}",
                onBack = onBack,
            )

            LazyColumn(
                modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    AnimatedSegmentBar(
                        options = listOf("Practice (${originalBank.size})", "PYQs (${licensedPyqs.size})", "Saved (${bookmarked.size})", "Sources"),
                        selectedIndex = tab,
                        onSelected = { tab = it },
                    )
                }

                if (tab == 3) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text(
                                    "Availability & Rights Status: ASPIRRA displays full question text in-app ONLY for ASPIRRA original questions (${originalBank.size}) and PYQs with confirmed redistribution permission (${licensedPyqs.size}). External NTA/IIT portals below are listed strictly as reference links until redistribution rights are confirmed.",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                    itemsIndexed(pyqSources, key = { _, s -> s.id }) { _, src ->
                        AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 14.dp) {
                            Text(src.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${src.examType.replace("_", " ")} · ${src.year} · ${src.sessionLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text("Attribution: ${src.attribution}", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                            Text("Status: ${src.permissionStatus.replace("_", " ")} · In-App Hosted: ${src.verifiedQuestionCount}", style = MaterialTheme.typography.labelSmall, color = colors.warning)
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    if (src.officialUrl.startsWith("https://")) {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(src.officialUrl)))
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Open External Official Portal")
                            }
                        }
                    }
                } else {
                    // Compact Filter Controls
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = chapterQuery,
                                onValueChange = { chapterQuery = it },
                                label = { Text("Search chapter, topic, or keyword") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            FilterChipRow("Exam", listOf("ALL", "JEE_MAIN", "JEE_ADVANCED"), examFilter) { examFilter = it }
                            FilterChipRow("Subject", listOf("ALL", "PHYSICS", "CHEMISTRY", "MATHEMATICS"), subjectFilter) { subjectFilter = it }
                            FilterChipRow("Class", listOf("ALL", "CLASS_11", "CLASS_12"), classFilter) { classFilter = it }
                            FilterChipRow("Format", listOf("ALL", "SINGLE_CORRECT", "MULTIPLE_CORRECT", "NUMERICAL", "MATCHING"), formatFilter) { formatFilter = it }
                            FilterChipRow("Diff", listOf("ALL", "EASY", "MEDIUM", "HARD"), difficultyFilter) { difficultyFilter = it }
                            if (availableYears.size > 1) {
                                FilterChipRow("Year", availableYears, yearFilter) { yearFilter = it }
                            }
                        }
                    }

                    if (filteredList.isNotEmpty()) {
                        item {
                            Button(
                                onClick = { practiceStartIdx = 0; practiceSet = filteredList },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("start_inapp_practice_button"),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Practice ${filteredList.size} Question(s) In-App")
                            }
                        }
                        itemsIndexed(filteredList, key = { _, q -> q.id }) { idx, q ->
                            val accent = when (q.subject) {
                                "PHYSICS" -> PhysicsColor
                                "CHEMISTRY" -> ChemistryColor
                                else -> MathColor
                            }
                            AspirraCard(
                                modifier = Modifier.fillMaxWidth(),
                                padding = 14.dp,
                                onClick = { practiceStartIdx = idx; practiceSet = filteredList },
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            ExamScoringAndSelectionEngine.buildExamMetadataHeader(q),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textMuted,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            "${q.subject} · ${q.chapterName} · ${q.difficulty}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    IconButton(onClick = { onToggleBookmark(q.id, q.isBookmarked) }) {
                                        Icon(
                                            if (q.isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                            contentDescription = "Toggle bookmark",
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                QuestionStatementView(
                                    statement = q.statement,
                                    questionId = q.id,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textColor = MaterialTheme.colorScheme.onSurface,
                                    onMissingContent = { onMissingContent(q.id) },
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Tap to open in-app Practice Viewer →",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    } else {
                        item {
                            AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 20.dp) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        when (tab) {
                                            1 -> "0 licensed official PYQs imported yet"
                                            2 -> "No saved questions match your filters"
                                            else -> "No matching questions for these filters"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        when (tab) {
                                            1 -> "Redistribution permission for NTA/IIT past paper text has not been confirmed yet. Use 'Practice (${originalBank.size})' for full in-app question practice, or check 'Sources' for official portal status."
                                            else -> "Try clearing one or more filters above."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textMuted,
                                    )
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun FilterChipRow(label: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("$label:", style = MaterialTheme.typography.labelSmall, color = AspirraThemeTokens.colors.textMuted)
        options.forEach { opt ->
            val active = opt == selected
            Surface(
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelect(opt) },
                shape = RoundedCornerShape(10.dp),
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                    Text(
                        opt.replace("JEE_", "").replace("_", " "),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PracticeQuestionViewer(
    questions: List<ExamQuestionEntity>,
    initialIndex: Int,
    revealedAnswers: Map<String, ExamQuestionAnswerEntity>,
    onToggleBookmark: (String, Boolean) -> Unit,
    onRequestRevealAnswer: (String) -> Unit,
    onMissingContent: (String) -> Unit,
    onAddToErrorNotebook: (String, String, String, String, String, String, String, String) -> Unit,
    onExit: () -> Unit,
) {
    val colors = AspirraThemeTokens.colors
    var currentIdx by remember { mutableIntStateOf(initialIndex.coerceIn(0, questions.lastIndex)) }
    var responses by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var markedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showPalette by remember { mutableStateOf(false) }
    var showSummary by remember { mutableStateOf(false) }
    var notebookTarget by remember { mutableStateOf<Pair<ExamQuestionEntity, ExamQuestionAnswerEntity?>?>(null) }

    val q = questions[currentIdx]
    val resp = responses[q.id] ?: ""
    val revealed = revealedAnswers[q.id]
    val options = remember(q.id, q.optionsJson) { ExamScoringAndSelectionEngine.parseOptionPairs(q.optionsJson) }
    val matchLeft = remember(q.id, q.matchingLeftJson) { ExamScoringAndSelectionEngine.parseOptionPairs(q.matchingLeftJson) }
    val matchRight = remember(q.id, q.matchingRightJson) { ExamScoringAndSelectionEngine.parseOptionPairs(q.matchingRightJson) }
    val accent = when (q.subject) {
        "PHYSICS" -> PhysicsColor
        "CHEMISTRY" -> ChemistryColor
        else -> MathColor
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Practice Header
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = onExit) { Text("Done") }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("In-App Practice", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Q${currentIdx + 1} of ${questions.size} · Untimed", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    }
                    Row {
                        IconButton(onClick = { onToggleBookmark(q.id, q.isBookmarked) }) {
                            Icon(
                                if (q.isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = "Bookmark question",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(onClick = { showPalette = true }) {
                            Icon(Icons.Rounded.GridView, contentDescription = "Open practice palette")
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "prac_${q.id}") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, colors.border),
                        ) {
                            Text(
                                ExamScoringAndSelectionEngine.buildExamMetadataHeader(q),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Text(
                            "${q.subject} · ${q.chapterName}" + if (q.topicName.isNotBlank()) " · ${q.topicName}" else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                            fontWeight = FontWeight.Bold,
                        )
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
                                    style = MaterialTheme.typography.bodyLarge,
                                    textColor = MaterialTheme.colorScheme.onBackground,
                                    onMissingContent = { onMissingContent(q.id) },
                                )
                            }
                        }
                        QuestionDiagramView(q.diagramVectorKey, q.diagramImageUrl, q.diagramHint)

                        // Interactive Input Surface
                        when (q.format) {
                            "SINGLE_CORRECT" -> options.forEach { (k, t) ->
                                val sel = resp.equals(k, ignoreCase = true)
                                Surface(
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).clip(RoundedCornerShape(12.dp)).clickable {
                                        responses = responses + (q.id to k)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (sel) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.5.dp, if (sel) accent else colors.border),
                                ) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Icon(if (sel) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked, contentDescription = null, tint = if (sel) accent else colors.textMuted)
                                        Text(formatMathRichText("($k)  $t"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                            "MULTIPLE_CORRECT" -> {
                                val selSet = resp.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
                                options.forEach { (k, t) ->
                                    val checked = k in selSet
                                    Surface(
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).clip(RoundedCornerShape(12.dp)).clickable {
                                            val next = if (checked) selSet - k else selSet + k
                                            responses = responses + (q.id to next.sorted().joinToString(","))
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (checked) MathColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
                                        border = BorderStroke(1.5.dp, if (checked) MathColor else colors.border),
                                    ) {
                                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Icon(if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank, contentDescription = null, tint = if (checked) MathColor else colors.textMuted)
                                            Text(formatMathRichText("($k)  $t"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }
                            "NUMERICAL" -> OutlinedTextField(
                                value = resp,
                                onValueChange = { if (ExamScoringAndSelectionEngine.isValidNumericalInput(it, q.answerValidationRule)) responses = responses + (q.id to it) },
                                label = { Text("Enter numerical answer") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            "MATCHING" -> {
                                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("List-I", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = accent)
                                        matchLeft.forEach { (k, v) -> Text("$k. $v", style = MaterialTheme.typography.bodySmall) }
                                        Spacer(Modifier.height(4.dp))
                                        Text("List-II", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MathColor)
                                        matchRight.forEach { (k, v) -> Text("$k. $v", style = MaterialTheme.typography.bodySmall) }
                                    }
                                }
                                OutlinedTextField(
                                    value = resp,
                                    onValueChange = { responses = responses + (q.id to it) },
                                    label = { Text("Mapping (e.g. A-2,B-1,C-4,D-3)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        // Reveal Answer ONLY on explicit student request
                        if (revealed == null) {
                            OutlinedButton(
                                onClick = { onRequestRevealAnswer(q.id) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("practice_reveal_answer_button"),
                            ) {
                                Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Check Answer & Reveal Solution")
                            }
                        } else {
                            val outcome = ExamScoringAndSelectionEngine.gradeQuestion(q, revealed, resp)
                            val resColor = when {
                                resp.isBlank() -> MaterialTheme.colorScheme.primary
                                outcome.isCorrect == true -> colors.success
                                outcome.isPartial -> colors.warning
                                else -> CoralError
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = resColor.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, resColor.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        when {
                                            resp.isBlank() -> "Correct Answer: ${revealed.correctAnswer}"
                                            outcome.isCorrect == true -> "Correct! Answer: ${revealed.correctAnswer}"
                                            outcome.isPartial -> "Partially Correct (+${outcome.marksAwarded}m). Full Answer: ${revealed.correctAnswer}"
                                            else -> "Incorrect (Your answer: $resp). Correct: ${revealed.correctAnswer}"
                                        },
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                        color = resColor,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = formatMathRichText(revealed.solutionText),
                                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { notebookTarget = q to revealed },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add to ${q.subject.lowercase().replaceFirstChar { it.uppercase() }} Error Notebook")
                            }
                        }
                    }
                }
            }

            // Bottom Practice Controls
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { responses = responses - q.id }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Icon(Icons.Rounded.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Clear")
                        }
                        val marked = q.id in markedIds
                        OutlinedButton(
                            onClick = { markedIds = if (marked) markedIds - q.id else markedIds + q.id },
                            modifier = Modifier.weight(1.2f).heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = if (marked) MathColor else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (marked) "Marked" else "Mark Review")
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { if (currentIdx > 0) currentIdx-- },
                            enabled = currentIdx > 0,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Prev")
                        }
                        Button(
                            onClick = { if (currentIdx < questions.lastIndex) currentIdx++ else showSummary = true },
                            modifier = Modifier.weight(1.3f).heightIn(min = 48.dp),
                        ) {
                            Text(if (currentIdx < questions.lastIndex) "Next" else "Submit Practice")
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
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                Text("Practice Palette", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 48.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(questions) { idx, item ->
                        val answered = !responses[item.id].isNullOrBlank()
                        val marked = item.id in markedIds
                        val bg = when {
                            answered && marked -> PhysicsColor
                            marked -> MathColor
                            answered -> colors.success
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                        Surface(
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).clickable { currentIdx = idx; showPalette = false },
                            shape = RoundedCornerShape(10.dp),
                            color = bg,
                            border = if (idx == currentIdx) BorderStroke(2.dp, MaterialTheme.colorScheme.onBackground) else null,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("${idx + 1}", style = MaterialTheme.typography.labelMedium, color = if (answered || marked) Color.White else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }

    if (showSummary) {
        val attempted = responses.values.count { it.isNotBlank() }
        AlertDialog(
            onDismissRequest = { showSummary = false },
            title = { Text("Practice Session Summary") },
            text = { Text("Attempted: $attempted of ${questions.size} · Marked for Review: ${markedIds.size}.\n(Untimed practice — does not alter scored CBT history.)") },
            confirmButton = { TextButton(onClick = { showSummary = false; onExit() }) { Text("Finish Practice") } },
            dismissButton = { TextButton(onClick = { showSummary = false }) { Text("Keep Practicing") } },
        )
    }

    notebookTarget?.let { (itemQ, key) ->
        var cat by remember(itemQ.id) { mutableStateOf(ErrorCategory.CONCEPTUAL.name) }
        var mistake by remember(itemQ.id) { mutableStateOf("Practice mistake on ${itemQ.chapterName} (${itemQ.topicName}).") }
        AlertDialog(
            onDismissRequest = { notebookTarget = null },
            title = { Text("Add to Error Notebook") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(ErrorCategory.CONCEPTUAL to "Concept", ErrorCategory.CALCULATION to "Calc", ErrorCategory.SILLY to "Silly").forEach { (c, lbl) ->
                            val sel = cat == c.name
                            Surface(
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(10.dp)).clickable { cat = c.name },
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Box(contentAlignment = Alignment.Center) { Text(lbl, style = MaterialTheme.typography.labelSmall, color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface) }
                            }
                        }
                    }
                    OutlinedTextField(value = mistake, onValueChange = { mistake = it }, label = { Text("What went wrong") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onAddToErrorNotebook(
                        itemQ.subject,
                        itemQ.chapterName,
                        itemQ.topicName,
                        cat,
                        "${itemQ.id}: ${itemQ.statement.take(80)}",
                        mistake,
                        "Answer: ${key?.correctAnswer.orEmpty()}\n${key?.solutionText.orEmpty()}",
                        "Revise ${itemQ.chapterName} — ${itemQ.topicName}.",
                    )
                    notebookTarget = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { notebookTarget = null }) { Text("Cancel") } },
        )
    }
}
