package com.example.ui.screens.habits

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.GoalEntity
import com.example.data.local.HabitCompletionEntity
import com.example.data.local.HabitEntity
import com.example.data.model.GoalScope
import com.example.ui.components.AnimatedSegmentBar
import com.example.ui.components.AspirraCard
import com.example.ui.components.AspirraSubTopBar
import com.example.ui.components.EmptyStateView
import com.example.ui.motion.AnimatedProgressBar
import com.example.ui.theme.AspirraThemeTokens
import com.example.ui.theme.CoralError
import com.example.ui.theme.MonoFontFamily
import com.example.ui.util.DateUtils
import kotlinx.coroutines.launch

@Composable
fun HabitsGoalsScreen(
    habits: List<HabitEntity>,
    completions: List<HabitCompletionEntity>,
    goals: List<GoalEntity>,
    onBack: () -> Unit,
    onAddHabit: (String, String, Int) -> Unit,
    onToggleHabit: (String, Long, Boolean) -> Unit,
    onDeleteHabit: (String) -> Unit,
    onAddGoal: (String, String, String, Int, String) -> Unit,
    onStepGoal: (GoalEntity, Int) -> Unit,
    onDeleteGoal: (String) -> Unit,
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val scope = rememberCoroutineScope()
    val tab = pagerState.currentPage
    var showAdd by remember { mutableStateOf(false) }
    val today = remember { DateUtils.todayEpochDay() }
    val colors = AspirraThemeTokens.colors

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAdd = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) { Icon(Icons.Rounded.Add, contentDescription = if (tab == 0) "Add habit" else "Add goal") }
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AspirraSubTopBar(
                title = "Habits & Goals",
                subtitle = "Steady progress, zero guilt",
                onBack = onBack,
            )
            Column(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize().padding(horizontal = 18.dp)) {
                AnimatedSegmentBar(
                    options = listOf("Habits", "Goals"),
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
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (page == 0) {
                        if (habits.isEmpty()) {
                            item {
                                EmptyStateView(
                                    icon = Icons.Rounded.LocalFireDepartment,
                                    title = "Build calm study habits",
                                    description = "Track daily routines like morning formula recall, error review, or sleep wind-down.",
                                    actionLabel = "Add Habit",
                                    onAction = { showAdd = true },
                                )
                            }
                        } else {
                            items(habits, key = { it.id }) { habit ->
                                val habitDays = completions.filter { it.habitId == habit.id }.map { it.dateEpochDay }.toSet()
                                val doneToday = habitDays.contains(today)
                                val streak = calculateStreak(habitDays, today)
                                AspirraCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    padding = 14.dp,
                                    onClick = { onToggleHabit(habit.id, today, doneToday) },
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Icon(
                                            if (doneToday) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = if (doneToday) "Completed today" else "Mark done today",
                                            tint = if (doneToday) colors.success else colors.textMuted,
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(habit.title, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                if (streak > 0) "$streak day streak · Target ${habit.targetDaysPerWeek}d/wk" else "Target ${habit.targetDaysPerWeek}d/wk · Start fresh anytime",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textMuted,
                                            )
                                        }
                                        IconButton(onClick = { onDeleteHabit(habit.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete habit", tint = CoralError.copy(alpha = 0.8f))
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        if (goals.isEmpty()) {
                            item {
                                EmptyStateView(
                                    icon = Icons.Rounded.Flag,
                                    title = "No goals set yet",
                                    description = "Define realistic daily, weekly, or long-term milestones and update progress at your own pace.",
                                    actionLabel = "Add Goal",
                                    onAction = { showAdd = true },
                                )
                            }
                        } else {
                            items(goals, key = { it.id }) { goal ->
                                val pct = goal.currentValue.toFloat() / goal.targetValue.coerceAtLeast(1)
                                AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 14.dp) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                runCatching { GoalScope.valueOf(goal.scope).label }.getOrDefault(goal.scope).uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Text(goal.title, style = MaterialTheme.typography.titleMedium)
                                        }
                                        IconButton(onClick = { onDeleteGoal(goal.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete goal", tint = CoralError.copy(alpha = 0.8f))
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    AnimatedProgressBar(progress = pct, fillColor = if (goal.isCompleted) colors.success else MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.height(6.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            "${goal.currentValue} / ${goal.targetValue} ${goal.unitLabel}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                            color = if (goal.isCompleted) colors.success else colors.textMuted,
                                        )
                                        Row {
                                            IconButton(onClick = { onStepGoal(goal, -1) }, enabled = goal.currentValue > 0) {
                                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease progress")
                                            }
                                            IconButton(onClick = { onStepGoal(goal, 1) }, enabled = goal.currentValue < goal.targetValue) {
                                                Icon(Icons.Rounded.Add, contentDescription = "Increase progress")
                                            }
                                        }
                                    }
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
        if (tab == 0) {
            var title by remember { mutableStateOf("") }
            var days by remember { mutableStateOf("7") }
            AlertDialog(
                onDismissRequest = { showAdd = false },
                title = { Text("Add Habit") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Habit (e.g. 20m formula revision)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = days, onValueChange = { days = it.filter(Char::isDigit).take(1) }, label = { Text("Target days per week (1-7)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    TextButton(enabled = title.isNotBlank(), onClick = { onAddHabit(title, "GENERAL", days.toIntOrNull() ?: 7); showAdd = false }) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
            )
        } else {
            var title by remember { mutableStateOf("") }
            var scope by remember { mutableStateOf(GoalScope.WEEKLY.name) }
            var target by remember { mutableStateOf("10") }
            var unit by remember { mutableStateOf("chapters") }
            AlertDialog(
                onDismissRequest = { showAdd = false },
                title = { Text("Add Goal") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Goal title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            GoalScope.entries.forEach { gs ->
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { scope = gs.name },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (scope == gs.name) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(gs.label, style = MaterialTheme.typography.labelSmall, color = if (scope == gs.name) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = target, onValueChange = { target = it.filter(Char::isDigit).take(4) }, label = { Text("Target") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                    }
                },
                confirmButton = {
                    TextButton(enabled = title.isNotBlank(), onClick = { onAddGoal(title, scope, "GENERAL", target.toIntOrNull() ?: 1, unit); showAdd = false }) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
            )
        }
    }
}

private fun calculateStreak(days: Set<Long>, today: Long): Int {
    if (days.isEmpty()) return 0
    var cursor = if (days.contains(today)) today else today - 1
    var streak = 0
    while (days.contains(cursor)) {
        streak++
        cursor--
    }
    return streak
}
