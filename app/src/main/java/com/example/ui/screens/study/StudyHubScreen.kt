package com.example.ui.screens.study

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ExamTargetEntity
import com.example.data.local.RevisionRecordEntity
import com.example.data.local.StudyTaskEntity
import com.example.data.local.TestRecordEntity
import com.example.data.model.Subject
import com.example.data.model.TaskKind
import com.example.data.model.TaskPriority
import com.example.ui.components.AnimatedSegmentBar
import com.example.ui.components.AspirraCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PriorityBadge
import com.example.ui.components.SubjectBadge
import com.example.ui.components.SubjectFilterChips
import com.example.ui.motion.AnimatedProgressBar
import com.example.ui.theme.AspirraThemeTokens
import com.example.ui.theme.CoralError
import com.example.ui.theme.MonoFontFamily
import com.example.ui.util.DateUtils
import kotlinx.coroutines.launch

@Composable
fun StudyHubScreen(
    tasks: List<StudyTaskEntity>,
    revisions: List<RevisionRecordEntity>,
    tests: List<TestRecordEntity>,
    examTargets: List<ExamTargetEntity>,
    onSaveTask: (StudyTaskEntity?, String, String, String, String, Long, Int, String) -> Unit,
    onToggleTask: (StudyTaskEntity) -> Unit,
    onDeleteTask: (String) -> Unit,
    onOpenSyllabus: () -> Unit,
    onOpenRevisions: () -> Unit,
    onOpenErrors: () -> Unit,
    onOpenResources: () -> Unit,
) {
    // Pages 0..3: Planner, Calendar, Homework, Backlog; Page 4: natural swipe gateway into Error Notebook
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 5 })
    val coroutineScope = rememberCoroutineScope()
    val selectedTab = pagerState.currentPage.coerceAtMost(3)
    var subjectFilter by remember { mutableStateOf<String?>(null) }
    var selectedDay by remember { mutableLongStateOf(DateUtils.todayEpochDay()) }
    var showAddDialog by remember { mutableStateOf(false) }

    // Natural swipe from Backlog right-edge into Error Notebook
    LaunchedEffect(pagerState.settledPage) {
        if (pagerState.settledPage == 4) {
            onOpenErrors()
            pagerState.scrollToPage(3)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (pagerState.currentPage < 4) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("study_add_task_fab"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add study task")
                }
            }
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
                    Text(
                        text = "Study Hub",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Swipe to Errors →",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenErrors)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
                Spacer(Modifier.height(10.dp))

                // Quick Links to Syllabus, Revision, Error Notebook, Resources
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudyShortcutChip(Icons.Rounded.Book, "Syllabus", onOpenSyllabus)
                    StudyShortcutChip(Icons.Rounded.HistoryEdu, "Revisions", onOpenRevisions)
                    StudyShortcutChip(Icons.Rounded.ErrorOutline, "Error Notebooks", onOpenErrors)
                    StudyShortcutChip(Icons.Rounded.LibraryBooks, "Resources", onOpenResources)
                }

                Spacer(Modifier.height(12.dp))
                AnimatedSegmentBar(
                    options = listOf("Planner", "Calendar", "Homework", "Backlog"),
                    selectedIndex = selectedTab,
                    onSelected = { idx ->
                        coroutineScope.launch { pagerState.animateScrollToPage(idx) }
                    },
                )
                Spacer(Modifier.height(12.dp))

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    pageSpacing = 12.dp,
                ) { page ->
                    when (page) {
                        0 -> PlannerTabContent(
                            tasks = tasks,
                            selectedDay = selectedDay,
                            onSelectDay = { selectedDay = it },
                            subjectFilter = subjectFilter,
                            onSubjectFilter = { subjectFilter = it },
                            onToggle = onToggleTask,
                            onDelete = onDeleteTask,
                            onAddClick = { showAddDialog = true },
                        )
                        1 -> CalendarTabContent(
                            tasks = tasks,
                            revisions = revisions,
                            tests = tests,
                            examTargets = examTargets,
                            selectedDay = selectedDay,
                            onSelectDay = { selectedDay = it },
                            onToggleTask = onToggleTask,
                        )
                        2 -> KindListTabContent(
                            kind = TaskKind.HOMEWORK.name,
                            emptyTitle = "No homework logged",
                            emptyDesc = "Keep coaching sheets, DPPs, and assignment deadlines neatly organized by subject.",
                            tasks = tasks,
                            subjectFilter = subjectFilter,
                            onSubjectFilter = { subjectFilter = it },
                            onToggle = onToggleTask,
                            onDelete = onDeleteTask,
                            onAdd = { showAddDialog = true },
                        )
                        3 -> KindListTabContent(
                            kind = TaskKind.BACKLOG.name,
                            emptyTitle = "Backlog is clear",
                            emptyDesc = "Track pending lectures, chapters, or skipped assignments by priority. Swipe left again to open your Error Notebooks.",
                            tasks = tasks,
                            subjectFilter = subjectFilter,
                            onSubjectFilter = { subjectFilter = it },
                            onToggle = onToggleTask,
                            onDelete = onDeleteTask,
                            onAdd = { showAddDialog = true },
                        )
                        else -> {
                            // Lightweight transition card shown momentarily while settling into Error Notebook
                            val colors = AspirraThemeTokens.colors
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                colors.physics.copy(alpha = 0.22f),
                                                colors.chemistry.copy(alpha = 0.16f),
                                                colors.math.copy(alpha = 0.22f),
                                            ),
                                        ),
                                    )
                                    .clickable(onClick = onOpenErrors)
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Open Error Notebooks",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp),
                                    )
                                    Text("Opening Error Notebooks…", style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        "Physics · Chemistry · Mathematics",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textMuted,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        val defaultKind = when (selectedTab) {
            2 -> TaskKind.HOMEWORK.name
            3 -> TaskKind.BACKLOG.name
            else -> TaskKind.PLANNER.name
        }
        AddStudyTaskDialog(
            initialKind = defaultKind,
            initialDay = selectedDay,
            onDismiss = { showAddDialog = false },
            onSave = { title, subject, kind, priority, day, mins, notes ->
                onSaveTask(null, title, subject, kind, priority, day, mins, notes)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun StudyShortcutChip(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, AspirraThemeTokens.colors.border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun PlannerTabContent(
    tasks: List<StudyTaskEntity>,
    selectedDay: Long,
    onSelectDay: (Long) -> Unit,
    subjectFilter: String?,
    onSubjectFilter: (String?) -> Unit,
    onToggle: (StudyTaskEntity) -> Unit,
    onDelete: (String) -> Unit,
    onAddClick: () -> Unit,
) {
    val weekDays = remember { DateUtils.weekDaysStarting(DateUtils.todayEpochDay()) }
    val filtered = remember(tasks, selectedDay, subjectFilter) {
        tasks.filter {
            it.scheduledDateEpochDay == selectedDay &&
                (subjectFilter == null || it.subject == subjectFilter)
        }
    }
    val completedCount = filtered.count { it.isCompleted }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                weekDays.forEach { day ->
                    val selected = day == selectedDay
                    val isToday = day == DateUtils.todayEpochDay()
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 58.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectDay(day) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary
                            else if (isToday) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            else AspirraThemeTokens.colors.border,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                DateUtils.formatDayOfWeekShort(day).take(2).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f) else AspirraThemeTokens.colors.textMuted,
                            )
                            Text(
                                DateUtils.formatDayNumber(day),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
        item {
            SubjectFilterChips(selectedSubject = subjectFilter, onSelect = onSubjectFilter)
        }
        if (filtered.isNotEmpty()) {
            item {
                val pct = completedCount.toFloat() / filtered.size
                AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 12.dp) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(DateUtils.formatFullDate(selectedDay), style = MaterialTheme.typography.labelMedium)
                        Text(
                            "$completedCount/${filtered.size} done",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    AnimatedProgressBar(progress = pct, height = 6.dp)
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.EventNote,
                    title = "No tasks on ${DateUtils.formatShortDate(selectedDay)}",
                    description = "Schedule focused study blocks, DPPs, or chapter revisions.",
                    actionLabel = "Add Task",
                    onAction = onAddClick,
                )
            }
        } else {
            items(filtered, key = { it.id }) { task ->
                TaskRowCard(task = task, onToggle = { onToggle(task) }, onDelete = { onDelete(task.id) })
            }
        }
    }
}

@Composable
private fun CalendarTabContent(
    tasks: List<StudyTaskEntity>,
    revisions: List<RevisionRecordEntity>,
    tests: List<TestRecordEntity>,
    examTargets: List<ExamTargetEntity>,
    selectedDay: Long,
    onSelectDay: (Long) -> Unit,
    onToggleTask: (StudyTaskEntity) -> Unit,
) {
    val grid = remember(selectedDay) { DateUtils.monthGridDays(selectedDay) }
    val dayTasks = remember(tasks, selectedDay) { tasks.filter { it.scheduledDateEpochDay == selectedDay } }
    val dayRevisions = remember(revisions, selectedDay) { revisions.filter { it.scheduledDateEpochDay == selectedDay } }
    val dayTests = remember(tests, selectedDay) { tests.filter { it.testDateEpochDay == selectedDay } }
    val dayExams = remember(examTargets, selectedDay) { examTargets.filter { it.targetDateEpochDay == selectedDay } }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(DateUtils.formatMonthYear(selectedDay), style = MaterialTheme.typography.titleMedium)
                    Row {
                        TextButton(onClick = { onSelectDay(selectedDay - 30) }) { Text("Prev") }
                        TextButton(onClick = { onSelectDay(DateUtils.todayEpochDay()) }) { Text("Today") }
                        TextButton(onClick = { onSelectDay(selectedDay + 30) }) { Text("Next") }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                        Text(
                            d,
                            style = MaterialTheme.typography.labelSmall,
                            color = AspirraThemeTokens.colors.textMuted,
                            modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                grid.chunked(7).forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        week.forEach { day ->
                            if (day == null) {
                                Spacer(Modifier.weight(1f).aspectRatio(1f))
                            } else {
                                val selected = day == selectedDay
                                val hasEvents = tasks.any { it.scheduledDateEpochDay == day } ||
                                    tests.any { it.testDateEpochDay == day } ||
                                    revisions.any { it.scheduledDateEpochDay == day } ||
                                    examTargets.any { it.targetDateEpochDay == day }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else androidx.compose.ui.graphics.Color.Transparent,
                                        )
                                        .clickable { onSelectDay(day) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            DateUtils.formatDayNumber(day),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        )
                                        if (hasEvents) {
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (selected) MaterialTheme.colorScheme.onPrimary
                                                        else MaterialTheme.colorScheme.primary,
                                                    ),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Text(
                "Agenda · ${DateUtils.formatFullDate(selectedDay)}",
                style = MaterialTheme.typography.titleMedium,
            )
        }
        if (dayExams.isEmpty() && dayTests.isEmpty() && dayRevisions.isEmpty() && dayTasks.isEmpty()) {
            item {
                AspirraCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "No items scheduled on this date.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AspirraThemeTokens.colors.textMuted,
                    )
                }
            }
        } else {
            dayExams.forEach { exam ->
                item {
                    AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 12.dp) {
                        Text("Exam Target: ${exam.name}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Text(if (exam.isEstimated) "Estimated date" else "Custom date", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            dayTests.forEach { test ->
                item {
                    AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 12.dp) {
                        Text("Test: ${test.title}", style = MaterialTheme.typography.titleSmall)
                        Text(test.examType.replace("_", " "), style = MaterialTheme.typography.labelSmall, color = AspirraThemeTokens.colors.textMuted)
                    }
                }
            }
            dayRevisions.forEach { rev ->
                item {
                    AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 12.dp) {
                        Text("Revision: ${rev.chapterName} (Cycle ${rev.cycleNumber})", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
            items(dayTasks, key = { it.id }) { task ->
                TaskRowCard(task = task, onToggle = { onToggleTask(task) }, onDelete = {})
            }
        }
    }
}

@Composable
private fun KindListTabContent(
    kind: String,
    emptyTitle: String,
    emptyDesc: String,
    tasks: List<StudyTaskEntity>,
    subjectFilter: String?,
    onSubjectFilter: (String?) -> Unit,
    onToggle: (StudyTaskEntity) -> Unit,
    onDelete: (String) -> Unit,
    onAdd: () -> Unit,
) {
    val itemsList = remember(tasks, kind, subjectFilter) {
        tasks.filter { it.kind == kind && (subjectFilter == null || it.subject == subjectFilter) }
            .sortedWith(compareBy<StudyTaskEntity> { it.isCompleted }.thenByDescending {
                runCatching { TaskPriority.valueOf(it.priority).rank }.getOrDefault(1)
            }.thenBy { it.scheduledDateEpochDay })
    }
    val completed = itemsList.count { it.isCompleted }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { SubjectFilterChips(selectedSubject = subjectFilter, onSelect = onSubjectFilter) }
        if (itemsList.isNotEmpty()) {
            item {
                AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 12.dp) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            if (kind == TaskKind.BACKLOG.name) "Backlog Progress" else "Homework Completion",
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Text(
                            "$completed/${itemsList.size}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    AnimatedProgressBar(progress = completed.toFloat() / itemsList.size)
                }
            }
        }
        if (itemsList.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.Assignment,
                    title = emptyTitle,
                    description = emptyDesc,
                    actionLabel = "Add Item",
                    onAction = onAdd,
                )
            }
        } else {
            items(itemsList, key = { it.id }) { task ->
                TaskRowCard(task = task, onToggle = { onToggle(task) }, onDelete = { onDelete(task.id) })
            }
        }
    }
}

@Composable
private fun TaskRowCard(
    task: StudyTaskEntity,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = AspirraThemeTokens.colors
    AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 12.dp, onClick = onToggle) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(
                if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (task.isCompleted) "Completed" else "Pending",
                tint = if (task.isCompleted) colors.success else colors.textMuted,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (task.isCompleted) colors.textMuted else MaterialTheme.colorScheme.onBackground,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    SubjectBadge(task.subject)
                    PriorityBadge(task.priority)
                    Text(
                        "${DateUtils.formatShortDate(task.scheduledDateEpochDay)} · ${task.allocatedMinutes}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete task", tint = CoralError.copy(alpha = 0.8f))
            }
        }
    }
}

@Composable
private fun AddStudyTaskDialog(
    initialKind: String,
    initialDay: Long,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Long, Int, String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf(Subject.PHYSICS.name) }
    var kind by remember { mutableStateOf(initialKind) }
    var priority by remember { mutableStateOf(TaskPriority.MEDIUM.name) }
    var mins by remember { mutableStateOf("60") }
    var dateIso by remember { mutableStateOf(DateUtils.epochDayToIso(initialDay)) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Study Item") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (e.g. Solve Rotational DPP-4)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("task_title_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(Subject.PHYSICS, Subject.CHEMISTRY, Subject.MATHEMATICS).forEach { s ->
                        SelectableMiniChip(s.shortCode, subject == s.name, { subject = s.name }, Modifier.weight(1f))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskKind.entries.forEach { k ->
                        SelectableMiniChip(
                            when (k) { TaskKind.PLANNER -> "Plan"; TaskKind.HOMEWORK -> "HW"; TaskKind.BACKLOG -> "Backlog" },
                            kind == k.name,
                            { kind = k.name },
                            Modifier.weight(1f),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskPriority.entries.forEach { p ->
                        SelectableMiniChip(p.label, priority == p.name, { priority = p.name }, Modifier.weight(1f))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dateIso,
                        onValueChange = { dateIso = it },
                        label = { Text("Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f),
                    )
                    OutlinedTextField(
                        value = mins,
                        onValueChange = { mins = it.filter(Char::isDigit).take(3) },
                        label = { Text("Min") },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f),
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val day = DateUtils.parseIsoDateToEpochDay(dateIso) ?: initialDay
                    onSave(title, subject, kind, priority, day, mins.toIntOrNull() ?: 60, notes)
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("task_save_button"),
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun SelectableMiniChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Surface(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
