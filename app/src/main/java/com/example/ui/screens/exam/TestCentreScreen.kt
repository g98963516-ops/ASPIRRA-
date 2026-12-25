package com.example.ui.screens.exam

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.exam.ExamBlueprintCatalog
import com.example.data.exam.ExamScoringAndSelectionEngine
import com.example.data.exam.ExamStartRequest
import com.example.data.exam.OfficialSyllabusCatalog
import com.example.data.local.ExamQuestionEntity
import com.example.data.local.ExamResultEntity
import com.example.data.local.ExamSessionEntity
import com.example.data.local.ExamSyllabusChapterEntity
import com.example.data.local.ExamSyllabusVersionEntity
import com.example.ui.components.AnimatedSegmentBar
import com.example.ui.components.AspirraCard
import com.example.ui.components.AspirraPrimaryButton
import com.example.ui.components.AspirraSubTopBar
import com.example.ui.theme.AspirraThemeTokens
import com.example.ui.theme.ChemistryColor
import com.example.ui.theme.MathColor
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PhysicsColor

private data class ModeOption(val code: String, val label: String)

private val EXAM_MODES = listOf(
    ModeOption("FULL_MOCK", "Full Mock"),
    ModeOption("SUBJECT_ONLY", "Subject-Only"),
    ModeOption("MULTI_SUBJECT", "Multi-Subject"),
    ModeOption("CHAPTER_WISE", "Chapter-Wise"),
    ModeOption("MULTI_CHAPTER", "Multi-Chapter"),
    ModeOption("PYQ_PRACTICE", "PYQ Practice"),
    ModeOption("CUSTOM_PRACTICE", "Custom Practice"),
)

@Composable
fun TestCentreScreen(
    syllabusVersions: List<ExamSyllabusVersionEntity>,
    chapters: List<ExamSyllabusChapterEntity>,
    questions: List<ExamQuestionEntity>,
    activeSessions: List<ExamSessionEntity>,
    results: List<ExamResultEntity>,
    statusMessage: String?,
    onDismissMessage: () -> Unit,
    onBack: (() -> Unit)? = null,
    onStartExam: (ExamStartRequest) -> Unit,
    onResumeSession: (String) -> Unit,
    onOpenResult: (String) -> Unit,
    onOpenPyqLibrary: () -> Unit,
    onOpenImprovement: () -> Unit,
    onOpenAdmin: () -> Unit,
    verifiedAnswerIds: Set<String> = emptySet(),
) {
    val colors = AspirraThemeTokens.colors
    var examType by remember { mutableStateOf("JEE_MAIN") }
    var selectedMode by remember { mutableStateOf("FULL_MOCK") }
    var selectedSubjects by remember { mutableStateOf(setOf("PHYSICS", "CHEMISTRY", "MATHEMATICS")) }
    var classFilter by remember { mutableStateOf("ALL") } // ALL, CLASS_11, CLASS_12
    var selectedChapterIds by remember { mutableStateOf(setOf<String>()) }
    var paperNumber by remember { mutableIntStateOf(1) }
    var pairBothPapers by remember { mutableStateOf(true) }
    var showChapterPicker by remember { mutableStateOf(false) }
    var customTitle by remember { mutableStateOf("") }

    val activeVersion = remember(syllabusVersions, examType) {
        syllabusVersions.firstOrNull { it.examType == examType && it.isActive }
    }
    val examChapters = remember(chapters, examType, selectedSubjects, classFilter) {
        chapters.filter { ch ->
            ch.examType == examType &&
                ch.subject in selectedSubjects &&
                (classFilter == "ALL" || ch.internalClassLevel == classFilter)
        }
    }
    val verifiedQuestions = remember(questions, verifiedAnswerIds) {
        val idsOrNull = verifiedAnswerIds.ifEmpty { null }
        questions.filter { q ->
            val hasKey = idsOrNull == null || q.id in idsOrNull
            ExamScoringAndSelectionEngine.validateQuestionCompleteness(q, hasKey)
        }
    }
    val coverage = remember(questions, verifiedAnswerIds) {
        ExamScoringAndSelectionEngine.computeCoverage(questions, verifiedAnswerIds.ifEmpty { null })
    }
    val qCountByChapter = remember(verifiedQuestions) {
        verifiedQuestions.groupingBy { it.chapterId }.eachCount()
    }
    val isChapterMode = selectedMode in setOf("CHAPTER_WISE", "MULTI_CHAPTER", "CUSTOM_PRACTICE")
    val matchingCount = remember(verifiedQuestions, examType, selectedSubjects, selectedChapterIds, isChapterMode, selectedMode) {
        verifiedQuestions.count { q ->
            val subjOk = q.subject in selectedSubjects
            val examOk = q.examType == "BOTH" || q.examType == examType
            val chOk = !isChapterMode || selectedChapterIds.isEmpty() || q.chapterId in selectedChapterIds
            val contentOk = selectedMode != "PYQ_PRACTICE" || q.contentKind == "LICENSED_PYQ"
            subjOk && examOk && chOk && contentOk
        }
    }

    val blueprintPreviewSections = remember(examType, selectedSubjects, paperNumber) {
        val ordered = listOf("PHYSICS", "CHEMISTRY", "MATHEMATICS").filter { it in selectedSubjects }
        if (examType == "JEE_MAIN") ExamBlueprintCatalog.buildJeeMainSectionsForSubjects(ordered)
        else ExamBlueprintCatalog.buildJeeAdvancedSections(ordered, paperNumber)
    }
    val targetCount = blueprintPreviewSections.sumOf { it.questionCount }
    val isOfficialMainModeBlocked = examType == "JEE_MAIN" && (
        (selectedMode == "FULL_MOCK" && !coverage.isMainFullMockReady) ||
            ((selectedMode == "SUBJECT_ONLY" || selectedMode == "MULTI_SUBJECT") &&
                selectedSubjects.any { coverage.isMainSubjectReady[it] != true })
        )
    val targetDuration = when {
        examType == "JEE_MAIN" && selectedSubjects.size == 3 && selectedMode == "FULL_MOCK" -> 180
        examType == "JEE_MAIN" && selectedSubjects.size == 1 && selectedMode == "SUBJECT_ONLY" -> 60
        examType == "JEE_MAIN" && selectedSubjects.size == 2 && selectedMode == "MULTI_SUBJECT" -> 120
        examType == "JEE_ADVANCED" && (selectedMode == "FULL_MOCK" || selectedMode == "SUBJECT_ONLY") -> 180
        else -> (matchingCount * 3).coerceIn(15, 180)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
        if (onBack != null) {
            AspirraSubTopBar(
                title = "JEE Test Centre",
                subtitle = "Official Pattern CBT Simulator",
                onBack = onBack,
            )
        }

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (onBack == null) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("JEE Test Centre", style = MaterialTheme.typography.headlineLarge)
                            Text(
                                "JEE Main 2027 & JEE Advanced CBT",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        ) {
                            Text(
                                "LIVE CBT",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            // Status / Feedback banner
            if (!statusMessage.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.warning.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth().clickable { onDismissMessage() },
                    ) {
                        Text(
                            "$statusMessage  (Tap to dismiss)",
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }

            // Active / Unfinished Exam Resume Banner
            if (activeSessions.isNotEmpty()) {
                item {
                    val active = activeSessions.first()
                    AspirraCard(
                        modifier = Modifier.fillMaxWidth(),
                        padding = 14.dp,
                        onClick = { onResumeSession(active.id) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = colors.warning, modifier = Modifier.size(28.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Unfinished Exam Ready to Resume", style = MaterialTheme.typography.labelSmall, color = colors.warning, fontWeight = FontWeight.Bold)
                                Text(active.title, style = MaterialTheme.typography.titleSmall)
                                Text("Paper ${active.paperNumber} · Original timer preserved", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primary,
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                                    Text("Resume", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary)
                                }
                            }
                        }
                    }
                }
            }

            // Quick Module Shortcuts: PYQ Library, Improvement Centre, Admin CMS
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuickHubChip(Icons.Rounded.LibraryBooks, "PYQ Library", Modifier.weight(1f), onOpenPyqLibrary)
                    QuickHubChip(Icons.Rounded.TrendingUp, "Improvement", Modifier.weight(1f), onOpenImprovement)
                    QuickHubChip(Icons.Rounded.AdminPanelSettings, "Admin CMS", Modifier.weight(1f), onOpenAdmin)
                }
            }

            // Examination Mode Toggle
            item {
                AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                    Text("1. Examination Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(10.dp))
                    AnimatedSegmentBar(
                        options = listOf("JEE Main (2027)", "JEE Advanced"),
                        selectedIndex = if (examType == "JEE_MAIN") 0 else 1,
                        onSelected = { idx ->
                            examType = if (idx == 0) "JEE_MAIN" else "JEE_ADVANCED"
                            selectedChapterIds = emptySet()
                            paperNumber = 1
                        },
                    )
                    if (activeVersion != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Syllabus v${activeVersion.versionCode} · Verified ${activeVersion.lastVerifiedDate} · ${activeVersion.officialSourceUrl.removePrefix("https://")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                        )
                    }

                    if (examType == "JEE_ADVANCED") {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Compulsory Both-Paper Full Simulation", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text("Queues Paper 1 (180m) and Paper 2 (180m)", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            }
                            Switch(checked = pairBothPapers, onCheckedChange = { pairBothPapers = it })
                        }
                        if (!pairBothPapers) {
                            Spacer(Modifier.height(8.dp))
                            AnimatedSegmentBar(
                                options = listOf("Paper 1 (180m)", "Paper 2 (180m)"),
                                selectedIndex = paperNumber - 1,
                                onSelected = { paperNumber = it + 1 },
                            )
                        }
                    }
                }
            }

            // Test Type & Subject Selector
            item {
                AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                    Text("2. Test Format", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        EXAM_MODES.forEach { m ->
                            val active = selectedMode == m.code
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        selectedMode = m.code
                                        if (m.code == "FULL_MOCK") {
                                            selectedSubjects = setOf("PHYSICS", "CHEMISTRY", "MATHEMATICS")
                                            selectedChapterIds = emptySet()
                                        } else if (m.code == "SUBJECT_ONLY" && selectedSubjects.size > 1) {
                                            selectedSubjects = setOf(selectedSubjects.first())
                                        } else if (m.code in setOf("CHAPTER_WISE", "MULTI_CHAPTER", "CUSTOM_PRACTICE")) {
                                            showChapterPicker = true
                                        }
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        m.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text("3. Subjects (Select 1, 2, or All 3)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            Triple("PHYSICS", "Physics", PhysicsColor),
                            Triple("CHEMISTRY", "Chemistry", ChemistryColor),
                            Triple("MATHEMATICS", "Maths", MathColor),
                        ).forEach { (code, label, accent) ->
                            val checked = code in selectedSubjects
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        selectedSubjects = when {
                                            selectedMode == "SUBJECT_ONLY" -> setOf(code)
                                            checked && selectedSubjects.size > 1 -> selectedSubjects - code
                                            else -> selectedSubjects + code
                                        }
                                        selectedChapterIds = emptySet()
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (checked) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.5.dp, if (checked) accent else Color.Transparent),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = label,
                                        tint = if (checked) accent else colors.textMuted,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.size(5.dp))
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (checked) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text("4. Class Classification (Internal Mapping)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Class 11 / 12 grouping is an internal study convenience — not an official NTA classification.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                    )
                    Spacer(Modifier.height(8.dp))
                    AnimatedSegmentBar(
                        options = listOf("Entire Syllabus", "Class 11", "Class 12"),
                        selectedIndex = when (classFilter) { "CLASS_11" -> 1; "CLASS_12" -> 2; else -> 0 },
                        onSelected = { idx ->
                            classFilter = when (idx) { 1 -> "CLASS_11"; 2 -> "CLASS_12"; else -> "ALL" }
                        },
                    )
                }
            }

            // Expandable Multi-Chapter Picker
            item {
                AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { showChapterPicker = !showChapterPicker },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("5. Chapters & Subtopics Filter", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (selectedChapterIds.isEmpty()) "All ${examChapters.size} units eligible" else "${selectedChapterIds.size} selected (strict filter)",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selectedChapterIds.isEmpty()) colors.textMuted else MaterialTheme.colorScheme.primary,
                            )
                        }
                        Icon(
                            if (showChapterPicker) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Toggle chapters",
                        )
                    }

                    AnimatedVisibility(visible = showChapterPicker) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    "Select All",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.clickable {
                                        selectedChapterIds = examChapters.map { it.id }.toSet()
                                    }.padding(vertical = 4.dp),
                                )
                                Text(
                                    "Clear Selection",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textMuted,
                                    modifier = Modifier.clickable { selectedChapterIds = emptySet() }.padding(vertical = 4.dp),
                                )
                            }
                            examChapters.forEach { ch ->
                                val isSel = ch.id in selectedChapterIds
                                val qCount = qCountByChapter[ch.id] ?: 0
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            selectedChapterIds = if (isSel) selectedChapterIds - ch.id else selectedChapterIds + ch.id
                                        }
                                        .padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = isSel,
                                        onCheckedChange = {
                                            selectedChapterIds = if (it) selectedChapterIds + ch.id else selectedChapterIds - ch.id
                                        },
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${ch.subject.take(3)} · ${ch.unitName}: ${ch.chapterName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        Text(
                                            "${ch.internalClassLevel.replace("_", " ")} · ${qCount} verified Q${if (qCount == 1) "" else "s"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (qCount > 0) colors.success else colors.textMuted,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Blueprint Summary & Launch
            item {
                AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                    Text("Blueprint Preview & Launch", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = customTitle,
                        onValueChange = { customTitle = it },
                        label = { Text("Custom test title (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        BlueprintStat("Blueprint Target", "$targetCount Qs", MaterialTheme.colorScheme.primary)
                        BlueprintStat("Available Verified", "$matchingCount Qs", if (matchingCount > 0) colors.success else colors.warning)
                        BlueprintStat("Auto-Timer", "$targetDuration min", colors.textMuted)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (examType == "JEE_MAIN") {
                            "Marking: +4 Correct · −1 Incorrect · 0 Unattempted. Each subject: 20 Single-Correct MCQ + 5 Numerical."
                        } else {
                            "Variable Advanced-style blueprint: Single-Correct (+3/−1), Multi-Correct (+4/−2 with +1 partial), Numerical (+4/0) & Matching (+3/−1)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                    )
                    if (examType == "JEE_MAIN") {
                        Spacer(Modifier.height(10.dp))
                        val isFullReady = coverage.isMainFullMockReady
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = (if (isFullReady) colors.success else colors.warning).copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, (if (isFullReady) colors.success else colors.warning).copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth().testTag("main_mock_readiness_card"),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    if (isFullReady) "JEE Main Full Mock: READY (75/75)"
                                    else "JEE Main Full Mock: NOT READY (${coverage.mainTotalAvailable}/75)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isFullReady) colors.success else colors.warning,
                                )
                                Text(
                                    coverage.mainSubjectDeficitSummary(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (!isFullReady) {
                                    Text(
                                        "Official 75-question mock launch is locked until all 20 MCQ + 5 Numerical per subject exist as unique verified questions. ASPIRRA never duplicates or fabricates filler items.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted,
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    "JEE Advanced Bank Coverage (${coverage.advCompatibleValid} valid unique Qs)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    "Single: ${coverage.advFormatCounts["SINGLE_CORRECT"] ?: 0} · Multi: ${coverage.advFormatCounts["MULTIPLE_CORRECT"] ?: 0} · Num: ${coverage.advFormatCounts["NUMERICAL"] ?: 0} · Match: ${coverage.advFormatCounts["MATCHING"] ?: 0}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = colors.textMuted,
                                )
                            }
                        }
                    }

                    if (selectedMode == "PYQ_PRACTICE" && matchingCount == 0) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "No licensed PYQs imported yet. Open PYQ Library for official NTA / IIT source links & verified Original Practice mode.",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.warning,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    AspirraPrimaryButton(
                        text = when {
                            selectedMode == "PYQ_PRACTICE" && matchingCount == 0 -> "Open Official PYQ Library"
                            isOfficialMainModeBlocked -> "Full Mock Locked (${matchingCount}/$targetCount Ready) · Switch to Practice"
                            else -> "Start Timed CBT Exam ($matchingCount Qs)"
                        },
                        onClick = {
                            when {
                                selectedMode == "PYQ_PRACTICE" && matchingCount == 0 -> onOpenPyqLibrary()
                                isOfficialMainModeBlocked -> {
                                    // Honest switch: launch explicitly labeled Custom Practice, never pretending it's a 75-Q mock
                                    selectedMode = "CUSTOM_PRACTICE"
                                    val title = customTitle.trim().ifBlank { "JEE Main Custom Practice ($matchingCount Qs)" }
                                    onStartExam(
                                        ExamStartRequest(
                                            title = title,
                                            examType = examType,
                                            mode = "CUSTOM_PRACTICE",
                                            selectedSubjects = selectedSubjects.toList(),
                                            selectedChapterIds = selectedChapterIds,
                                            useAllChaptersForSelectedSubjects = !isChapterMode || selectedChapterIds.isEmpty(),
                                            paperNumber = 1,
                                            contentFilter = "ALL",
                                            createPairedPaper2 = false,
                                        ),
                                    )
                                }
                                else -> {
                                    val title = customTitle.trim().ifBlank {
                                        "${if (examType == "JEE_MAIN") "JEE Main" else "JEE Adv"} · ${EXAM_MODES.first { it.code == selectedMode }.label}"
                                    }
                                    onStartExam(
                                        ExamStartRequest(
                                            title = title,
                                            examType = examType,
                                            mode = selectedMode,
                                            selectedSubjects = selectedSubjects.toList(),
                                            selectedChapterIds = selectedChapterIds,
                                            useAllChaptersForSelectedSubjects = !isChapterMode || selectedChapterIds.isEmpty(),
                                            paperNumber = if (examType == "JEE_ADVANCED" && pairBothPapers) 1 else paperNumber,
                                            contentFilter = if (selectedMode == "PYQ_PRACTICE") "LICENSED_PYQ" else "ALL",
                                            createPairedPaper2 = examType == "JEE_ADVANCED" && pairBothPapers && selectedMode == "FULL_MOCK",
                                        ),
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("start_cbt_exam_button"),
                    )
                    if (isOfficialMainModeBlocked) {
                        Spacer(Modifier.height(6.dp))
                        androidx.compose.material3.OutlinedButton(
                            onClick = onOpenAdmin,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Text("View Full 75-Q Coverage Matrix")
                        }
                    }
                }
            }

            // Recent CBT Completed Results quick access
            if (results.isNotEmpty()) {
                item {
                    Text("Recent CBT Reports", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                items(results.take(5).size) { idx ->
                    val r = results[idx]
                    AspirraCard(
                        modifier = Modifier.fillMaxWidth(),
                        padding = 12.dp,
                        onClick = { onOpenResult(r.sessionId) },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Assignment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text(r.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${r.examType.replace("_", " ")} · ${r.syllabusVersionId} · Acc ${r.accuracy.toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted,
                                    )
                                }
                            }
                            Text(
                                "${r.totalScore}/${r.maxMarks.toInt()}",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(28.dp)) }
        }
    }
    }
}

@Composable
private fun QuickHubChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier.heightIn(min = 52.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, AspirraThemeTokens.colors.border),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun BlueprintStat(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily), color = valueColor)
        Text(label, style = MaterialTheme.typography.labelSmall, color = AspirraThemeTokens.colors.textMuted)
    }
}
