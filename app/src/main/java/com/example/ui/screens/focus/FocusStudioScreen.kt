package com.example.ui.screens.focus

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.StudySessionEntity
import com.example.data.model.Subject
import com.example.ui.FocusTimerMode
import com.example.ui.FocusTimerState
import com.example.ui.components.AnimatedSegmentBar
import com.example.ui.components.AspirraCard
import com.example.ui.components.AspirraPrimaryButton
import com.example.ui.components.AspirraSecondaryButton
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SubjectBadge
import com.example.ui.components.subjectAccentColor
import com.example.ui.motion.AnimatedProgressRing
import com.example.ui.motion.AnimatedSuccessCheck
import com.example.ui.theme.AspirraThemeTokens
import com.example.ui.theme.CoralError
import com.example.ui.theme.MonoFontFamily
import com.example.ui.util.DateUtils

@Composable
fun FocusStudioScreen(
    timerState: FocusTimerState,
    sessions: List<StudySessionEntity>,
    onSetMode: (FocusTimerMode) -> Unit,
    onSetSubject: (String) -> Unit,
    onSetDuration: (Int) -> Unit,
    onPlayPause: () -> Unit,
    onFinishSave: () -> Unit,
    onReset: () -> Unit,
    onDeleteSession: (String) -> Unit,
) {
    val colors = AspirraThemeTokens.colors
    val today = remember { DateUtils.todayEpochDay() }
    val todayFocusMinutes = remember(sessions, today) {
        sessions.filter { it.dateEpochDay == today && it.mode != "BREAK" }.sumOf { it.durationSeconds } / 60
    }
    val todayBreakMinutes = remember(sessions, today) {
        sessions.filter { it.dateEpochDay == today && it.mode == "BREAK" }.sumOf { it.durationSeconds } / 60
    }

    val totalTargetSec = when (timerState.mode) {
        FocusTimerMode.POMODORO -> timerState.targetMinutes * 60L
        FocusTimerMode.BREAK -> timerState.breakMinutes * 60L
        FocusTimerMode.STOPWATCH -> 0L
    }
    val displaySeconds = if (timerState.mode == FocusTimerMode.STOPWATCH) {
        timerState.elapsedSeconds
    } else {
        (totalTargetSec - timerState.elapsedSeconds).coerceAtLeast(0L)
    }
    val ringProgress = when (timerState.mode) {
        FocusTimerMode.STOPWATCH -> ((timerState.elapsedSeconds % 3600) / 3600f)
        else -> if (totalTargetSec > 0) (timerState.elapsedSeconds.toFloat() / totalTargetSec) else 0f
    }
    val activeAccent = if (timerState.mode == FocusTimerMode.BREAK) colors.success else subjectAccentColor(timerState.subject)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 840.dp).fillMaxSize().padding(horizontal = 18.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text("Focus Studio", style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Accurate elapsed-time tracking that stays consistent across app backgrounding.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
            }
            item {
                AnimatedSegmentBar(
                    options = listOf("Focus Timer", "Stopwatch", "Break"),
                    selectedIndex = timerState.mode.ordinal,
                    onSelected = { onSetMode(FocusTimerMode.entries[it]) },
                )
            }
            item {
                AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 20.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (timerState.mode != FocusTimerMode.BREAK) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(Subject.PHYSICS, Subject.CHEMISTRY, Subject.MATHEMATICS).forEach { s ->
                                    val selected = timerState.subject == s.name
                                    val acc = subjectAccentColor(s.name)
                                    Surface(
                                        modifier = Modifier
                                            .heightIn(min = 38.dp)
                                            .clip(CircleShape)
                                            .clickable { onSetSubject(s.name) },
                                        shape = CircleShape,
                                        color = if (selected) acc.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, if (selected) acc else colors.border),
                                    ) {
                                        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                                            Text(s.shortCode, style = MaterialTheme.typography.labelMedium, color = if (selected) acc else colors.textMuted, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(18.dp))
                        }

                        AnimatedProgressRing(
                            progress = ringProgress,
                            size = 216.dp,
                            strokeWidth = 12.dp,
                            indicatorColor = activeAccent,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = DateUtils.formatSecondsTimer(displaySeconds),
                                    style = MaterialTheme.typography.displayLarge.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Text(
                                    text = when {
                                        timerState.isRunning -> "ACTIVE"
                                        timerState.elapsedSeconds > 0 -> "PAUSED"
                                        timerState.mode == FocusTimerMode.BREAK -> "RESET BREAK"
                                        else -> "READY"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = activeAccent,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        AnimatedVisibility(visible = timerState.completedBannerVisible) {
                            Row(
                                modifier = Modifier.padding(top = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AnimatedSuccessCheck(color = colors.success, size = 22.dp)
                                Text("Session recorded!", style = MaterialTheme.typography.labelLarge, color = colors.success)
                            }
                        }

                        if (timerState.mode != FocusTimerMode.STOPWATCH && !timerState.isRunning) {
                            Spacer(Modifier.height(16.dp))
                            val presets = if (timerState.mode == FocusTimerMode.BREAK) listOf(5, 10, 15, 20) else listOf(25, 45, 60, 90)
                            val activePreset = if (timerState.mode == FocusTimerMode.BREAK) timerState.breakMinutes else timerState.targetMinutes
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                presets.forEach { m ->
                                    val selected = activePreset == m
                                    Surface(
                                        modifier = Modifier
                                            .heightIn(min = 38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onSetDuration(m) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) activeAccent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, if (selected) activeAccent else colors.border),
                                    ) {
                                        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                                            Text("${m}m", style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily), color = if (selected) activeAccent else colors.textMuted)
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(20.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = onReset, enabled = timerState.elapsedSeconds > 0 || timerState.isRunning) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer")
                            }
                            AspirraPrimaryButton(
                                text = if (timerState.isRunning) "Pause" else "Start",
                                icon = if (timerState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                onClick = onPlayPause,
                                modifier = Modifier.weight(1f),
                                testTag = "focus_start_pause_button",
                            )
                            AspirraSecondaryButton(
                                text = "Save",
                                icon = Icons.Rounded.Check,
                                onClick = onFinishSave,
                                enabled = timerState.elapsedSeconds >= 10L,
                            )
                        }
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AspirraCard(modifier = Modifier.weight(1f), padding = 14.dp) {
                        Text("Study Today", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        Text(DateUtils.formatDurationMinutes(todayFocusMinutes), style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.primary)
                    }
                    AspirraCard(modifier = Modifier.weight(1f), padding = 14.dp) {
                        Text("Breaks Today", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        Text(DateUtils.formatDurationMinutes(todayBreakMinutes), style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily), color = colors.success)
                    }
                }
            }

            item {
                Text("Session History", style = MaterialTheme.typography.titleLarge)
            }

            if (sessions.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.Timer,
                        title = "No sessions recorded yet",
                        description = "Complete a focus block or stopwatch session and tap Save to build your study log.",
                    )
                }
            } else {
                items(sessions.take(25), key = { it.id }) { s ->
                    AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 12.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SubjectBadge(s.subject)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${s.mode.lowercase().replaceFirstChar(Char::uppercase)} · ${DateUtils.formatSecondsTimer(s.durationSeconds.toLong())}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                )
                                Text(DateUtils.formatTimestamp(s.startedAt), style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            }
                            IconButton(onClick = { onDeleteSession(s.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete session", tint = CoralError.copy(alpha = 0.8f))
                            }
                        }
                    }
                }
            }
        }
    }
}
