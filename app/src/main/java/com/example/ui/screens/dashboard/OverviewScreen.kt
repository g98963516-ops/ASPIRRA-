package com.example.ui.screens.dashboard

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ExamTargetEntity
import com.example.data.local.RevisionRecordEntity
import com.example.data.local.StudySessionEntity
import com.example.data.local.StudyTaskEntity
import com.example.data.local.SyllabusChapterEntity
import com.example.data.local.TestRecordEntity
import com.example.data.local.UserProfileEntity
import com.example.data.model.SyncState
import com.example.ui.components.AspirraCard
import com.example.ui.components.PriorityBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.SubjectBadge
import com.example.ui.components.SyncStatusPill
import com.example.ui.motion.AnimatedProgressBar
import com.example.ui.motion.AnimatedProgressRing
import com.example.ui.motion.AspirraEntrance
import com.example.ui.theme.AspirraThemeTokens
import com.example.ui.theme.MonoFontFamily
import com.example.ui.util.DateUtils
import kotlinx.coroutines.delay

@Composable
fun OverviewScreen(
    profile: UserProfileEntity?,
    examTargets: List<ExamTargetEntity>,
    tasks: List<StudyTaskEntity>,
    syllabus: List<SyllabusChapterEntity>,
    revisions: List<RevisionRecordEntity>,
    tests: List<TestRecordEntity>,
    sessions: List<StudySessionEntity>,
    syncState: SyncState,
    unreadNotifications: Int,
    dailyGoalMinutes: Int,
    onToggleTask: (StudyTaskEntity) -> Unit,
    onOpenStudy: () -> Unit,
    onOpenSyllabus: () -> Unit,
    onOpenRevisions: () -> Unit,
    onOpenTests: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenErrors: () -> Unit,
    onOpenRelief: () -> Unit,
    onOpenNotifications: () -> Unit,
    onSyncTap: () -> Unit,
) {
    val colors = AspirraThemeTokens.colors
    val today = remember { DateUtils.todayEpochDay() }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val todayTasks = remember(tasks, today) {
        tasks.filter { it.scheduledDateEpochDay == today }
    }
    val completedToday = todayTasks.count { it.isCompleted }
    val completionRatio = if (todayTasks.isEmpty()) 0f else completedToday.toFloat() / todayTasks.size.toFloat()

    val pendingHomework = remember(tasks) { tasks.count { it.kind == "HOMEWORK" && !it.isCompleted } }
    val pendingBacklog = remember(tasks) { tasks.count { it.kind == "BACKLOG" && !it.isCompleted } }

    val studyMinutesToday = remember(sessions, today) {
        sessions.filter { it.dateEpochDay == today && it.mode != "BREAK" }.sumOf { it.durationSeconds } / 60
    }

    val totalTopics = syllabus.sumOf { it.totalTopics }.coerceAtLeast(1)
    val doneTopics = syllabus.sumOf { it.completedTopics }
    val syllabusPct = (doneTopics.toFloat() / totalTopics.toFloat()).coerceIn(0f, 1f)

    val upcomingRevisions = remember(revisions, today) {
        revisions.filter { !it.isCompleted && it.scheduledDateEpochDay <= today + 3 }.take(3)
    }
    val upcomingTests = remember(tests, today) {
        tests.filter { it.isUpcoming || it.testDateEpochDay >= today }.sortedBy { it.testDateEpochDay }.take(2)
    }
    val latestCompletedTest = remember(tests) {
        tests.filter { !it.isUpcoming }.maxByOrNull { it.testDateEpochDay }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top Greeting & Live Clock Header
            item {
                AspirraEntrance(index = 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${DateUtils.greetingForHour()}, ${profile?.displayName?.ifBlank { "Aspirant" } ?: "Aspirant"}",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${DateUtils.formatFullDate(today)} · ${DateUtils.formatCurrentClock(nowMillis)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SyncStatusPill(syncState = syncState, onClick = onSyncTap)
                            IconButton(onClick = onOpenNotifications) {
                                Box {
                                    Icon(
                                        Icons.Rounded.Notifications,
                                        contentDescription = "Notifications",
                                        tint = MaterialTheme.colorScheme.onBackground,
                                    )
                                    if (unreadNotifications > 0) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Hero Progress Ring + Study Time + Exam Countdowns
            item {
                AspirraEntrance(index = 1) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.linearGradient(
                                    if (colors.isDark) {
                                        listOf(Color(0xFF132240), Color(0xFF0E172A))
                                    } else {
                                        listOf(Color(0xFF1D4ED8), Color(0xFF1E3A8A))
                                    },
                                ),
                            )
                            .padding(20.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            AnimatedProgressRing(
                                progress = completionRatio,
                                size = 94.dp,
                                strokeWidth = 9.dp,
                                trackColor = Color.White.copy(alpha = 0.16f),
                                indicatorColor = Color(0xFF60A5FA),
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${(completionRatio * 100).toInt()}%",
                                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "TODAY",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.7f),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (todayTasks.isEmpty()) "Ready to plan today" else "$completedToday of ${todayTasks.size} targets done",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                )
                                Text(
                                    text = "Studied ${DateUtils.formatDurationMinutes(studyMinutesToday)} of ${DateUtils.formatDurationMinutes(dailyGoalMinutes)} daily goal",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.8f),
                                )
                                AnimatedProgressBar(
                                    progress = (studyMinutesToday.toFloat() / dailyGoalMinutes.coerceAtLeast(1)).coerceIn(0f, 1f),
                                    height = 6.dp,
                                    trackColor = Color.White.copy(alpha = 0.18f),
                                    fillColor = Color(0xFF93C5FD),
                                )
                            }
                        }
                    }
                }
            }

            // Exam Target Countdowns
            if (examTargets.isNotEmpty()) {
                item {
                    AspirraEntrance(index = 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            examTargets.forEach { target ->
                                val days = DateUtils.daysUntil(target.targetDateEpochDay)
                                AspirraCard(
                                    modifier = Modifier.width(205.dp),
                                    padding = 14.dp,
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = target.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = if (days >= 0) "$days days" else "Passed",
                                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${DateUtils.formatShortDate(target.targetDateEpochDay)} · ${if (target.isEstimated) "Estimated" else "Custom"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Key Stat Trio
            item {
                AspirraEntrance(index = 3) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatMiniCard("Homework", pendingHomework.toString(), "pending", onOpenStudy, Modifier.weight(1f))
                        StatMiniCard("Backlog", pendingBacklog.toString(), "items", onOpenStudy, Modifier.weight(1f))
                        StatMiniCard("Syllabus", "${(syllabusPct * 100).toInt()}%", "$doneTopics/$totalTopics", onOpenSyllabus, Modifier.weight(1f))
                    }
                }
            }

            // Quick Actions
            item {
                SectionHeader(title = "Quick Actions")
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickActionTile(Icons.Rounded.AddTask, "Plan", onOpenStudy)
                    QuickActionTile(Icons.Rounded.Timer, "Focus", onOpenFocus)
                    QuickActionTile(Icons.Rounded.AutoGraph, "Log Test", onOpenTests)
                    QuickActionTile(Icons.Rounded.Refresh, "Revise", onOpenRevisions)
                    QuickActionTile(Icons.Rounded.ErrorOutline, "Errors", onOpenErrors)
                    QuickActionTile(Icons.Rounded.SelfImprovement, "Reset", onOpenRelief)
                }
            }

            // Today's Targets
            item {
                SectionHeader(
                    title = "Today's Targets",
                    subtitle = if (todayTasks.isEmpty()) "No tasks scheduled for today yet" else "${todayTasks.size} scheduled items",
                    actionLabel = "Open Planner",
                    onAction = onOpenStudy,
                )
                Spacer(Modifier.height(8.dp))
                if (todayTasks.isEmpty()) {
                    AspirraCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenStudy) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.AddTask, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Add your first study target", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Plan Physics, Chemistry, or Maths blocks for today.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted,
                                )
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        todayTasks.take(5).forEach { task ->
                            AspirraCard(
                                modifier = Modifier.fillMaxWidth(),
                                padding = 12.dp,
                                onClick = { onToggleTask(task) },
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(
                                        if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = if (task.isCompleted) "Completed" else "Mark complete",
                                        tint = if (task.isCompleted) colors.success else colors.textMuted,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (task.isCompleted) colors.textMuted else MaterialTheme.colorScheme.onBackground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            SubjectBadge(task.subject)
                                            PriorityBadge(task.priority)
                                            Text(
                                                "${task.allocatedMinutes}m",
                                                style = MaterialTheme.typography.labelSmall,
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

            // Syllabus Overview Card
            item {
                AspirraCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenSyllabus) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Book, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Syllabus Progress", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            "${(syllabusPct * 100).toInt()}%",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    listOf("PHYSICS" to "Physics", "CHEMISTRY" to "Chemistry", "MATHEMATICS" to "Mathematics").forEach { (key, label) ->
                        val items = syllabus.filter { it.subject == key }
                        val t = items.sumOf { it.totalTopics }.coerceAtLeast(1)
                        val d = items.sumOf { it.completedTopics }
                        val pct = (d.toFloat() / t).coerceIn(0f, 1f)
                        val barColor = when (key) {
                            "PHYSICS" -> colors.physics
                            "CHEMISTRY" -> colors.chemistry
                            else -> colors.math
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(88.dp))
                            AnimatedProgressBar(progress = pct, modifier = Modifier.weight(1f), fillColor = barColor, height = 6.dp)
                            Text(
                                "${(pct * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = colors.textMuted,
                                modifier = Modifier.width(34.dp),
                            )
                        }
                    }
                }
            }

            // Recent Test Performance & Upcoming Tests
            item {
                SectionHeader(
                    title = "Tests Snapshot",
                    actionLabel = "View Analytics",
                    onAction = onOpenTests,
                )
                Spacer(Modifier.height(8.dp))
                AspirraCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenTests) {
                    if (latestCompletedTest != null) {
                        val total = latestCompletedTest.physicsMarks + latestCompletedTest.chemistryMarks + latestCompletedTest.mathMarks
                        val maxTotal = latestCompletedTest.physicsMax + latestCompletedTest.chemistryMax + latestCompletedTest.mathMax
                        Text("Latest: ${latestCompletedTest.title}", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${total.toInt()} / ${maxTotal.toInt()} marks · ${DateUtils.formatShortDate(latestCompletedTest.testDateEpochDay)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    } else if (upcomingTests.isNotEmpty()) {
                        val next = upcomingTests.first()
                        Text("Upcoming: ${next.title}", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Scheduled for ${DateUtils.formatFullDate(next.testDateEpochDay)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                        )
                    } else {
                        Text("No test records yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Log JEE Main or JEE Advanced practice tests manually. Scores stay private by default.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                        )
                    }
                }
            }

            // Revision Reminders
            if (upcomingRevisions.isNotEmpty()) {
                item {
                    SectionHeader(title = "Revision Reminders", actionLabel = "All", onAction = onOpenRevisions)
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        upcomingRevisions.forEach { rev ->
                            AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 12.dp, onClick = onOpenRevisions) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Rounded.HistoryEdu, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rev.chapterName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Cycle ${rev.cycleNumber} · Due ${DateUtils.formatShortDate(rev.scheduledDateEpochDay)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textMuted,
                                        )
                                    }
                                    SubjectBadge(rev.subject)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniCard(label: String, value: String, hint: String, onClick: () -> Unit, modifier: Modifier) {
    AspirraCard(modifier = modifier, padding = 12.dp, cornerRadius = 16.dp, onClick = onClick) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = AspirraThemeTokens.colors.textMuted)
        Spacer(Modifier.height(4.dp))
        Text(
            value,
            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(hint, style = MaterialTheme.typography.labelSmall, color = AspirraThemeTokens.colors.textMuted)
    }
}

@Composable
private fun QuickActionTile(icon: ImageVector, label: String, onClick: () -> Unit) {
    AspirraCard(
        modifier = Modifier.width(86.dp),
        padding = 10.dp,
        cornerRadius = 16.dp,
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
