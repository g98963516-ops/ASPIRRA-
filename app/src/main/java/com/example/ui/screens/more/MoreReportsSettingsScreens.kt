package com.example.ui.screens.more

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.NotificationItemEntity
import com.example.data.local.RevisionRecordEntity
import com.example.data.local.StudySessionEntity
import com.example.data.local.StudyTaskEntity
import com.example.data.local.SyllabusChapterEntity
import com.example.data.local.TestRecordEntity
import com.example.data.local.UserProfileEntity
import com.example.data.model.SyncState
import com.example.data.preferences.UserPrefs
import com.example.ui.components.AnimatedSegmentBar
import com.example.ui.components.AspirraCard
import com.example.ui.components.AspirraPrimaryButton
import com.example.ui.components.AspirraSecondaryButton
import com.example.ui.components.AspirraSubTopBar
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SyncStatusPill
import com.example.ui.motion.AnimatedProgressBar
import com.example.ui.theme.AspirraThemeTokens
import com.example.ui.theme.CoralError
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ThemePreference
import com.example.ui.util.DateUtils

@Composable
fun MoreHubScreen(
    profile: UserProfileEntity?,
    syncState: SyncState,
    unreadNotifications: Int,
    onNavigate: (String) -> Unit,
    onOpenPublicPage: (String) -> Unit,
) {
    val colors = AspirraThemeTokens.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 840.dp).fillMaxSize().padding(horizontal = 18.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text("Explore & Tools", style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(8.dp))
                AspirraCard(modifier = Modifier.fillMaxWidth(), onClick = { onNavigate("settings") }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile?.displayName?.ifBlank { "Aspirant" } ?: "Aspirant", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${profile?.examType?.replace("_", " ") ?: "JEE"} · Target ${profile?.targetYear ?: "2027"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                            )
                        }
                        SyncStatusPill(syncState = syncState, onClick = { onNavigate("settings") })
                    }
                }
            }

            item {
                Text("Preparation Modules", style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
                Spacer(Modifier.height(4.dp))
                AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 6.dp) {
                    MoreRow(Icons.Rounded.Assessment, "JEE Test Centre (CBT)", "JEE Main 2027 & Advanced simulator") { onNavigate("exam_centre") }
                    MoreRow(Icons.Rounded.Book, "Syllabus Tracker", "Physics, Chemistry & Maths chapters") { onNavigate("syllabus") }
                    MoreRow(Icons.Rounded.HistoryEdu, "Revision Engine", "Spaced revision cycles & history") { onNavigate("revisions") }
                    MoreRow(Icons.Rounded.ErrorOutline, "Error Notebook", "Mistake patterns & fixes") { onNavigate("errors") }
                    MoreRow(Icons.Rounded.LibraryBooks, "PYQ & Question Library", "Official portals & verified practice") { onNavigate("exam_pyq") }
                    MoreRow(Icons.Rounded.LibraryBooks, "Notes & Resources", "Chapter-wise notes & formulas") { onNavigate("resources") }
                    MoreRow(Icons.Rounded.Flag, "Habits & Goals", "Daily streaks & milestones") { onNavigate("habits") }
                    MoreRow(Icons.Rounded.SelfImprovement, "Relief & Reset Space", "Private journal & breathing") { onNavigate("relief") }
                }
            }

            item {
                Text("Insights & Preferences", style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
                Spacer(Modifier.height(4.dp))
                AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 6.dp) {
                    MoreRow(Icons.Rounded.Assessment, "Reports & Analytics", "Daily, weekly & syllabus reports") { onNavigate("reports") }
                    MoreRow(
                        Icons.Rounded.Notifications,
                        "Notifications",
                        if (unreadNotifications > 0) "$unreadNotifications unread" else "Reminder preferences",
                    ) { onNavigate("notifications") }
                    MoreRow(Icons.Rounded.Settings, "Settings & Account", "Theme, export, sync & privacy") { onNavigate("settings") }
                }
            }

            item {
                Text("ASPIRRA Public Pages", style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
                Spacer(Modifier.height(4.dp))
                AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 6.dp) {
                    MoreRow(Icons.Rounded.Info, "About ASPIRRA", "Independent JEE platform") { onOpenPublicPage("about") }
                    MoreRow(Icons.Rounded.Person, "Founder", "Adhiraj · Student · JEE Aspirant") { onOpenPublicPage("founder") }
                    MoreRow(Icons.Rounded.HelpOutline, "FAQ & Support", "Answers & feedback form") { onOpenPublicPage("faq") }
                    MoreRow(Icons.Rounded.Shield, "Privacy & Terms", "How we protect student data") { onOpenPublicPage("privacy") }
                }
            }
        }
    }
}

@Composable
private fun MoreRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = AspirraThemeTokens.colors.textMuted)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = AspirraThemeTokens.colors.textMuted)
    }
}

@Composable
fun ReportsScreen(
    tasks: List<StudyTaskEntity>,
    sessions: List<StudySessionEntity>,
    syllabus: List<SyllabusChapterEntity>,
    revisions: List<RevisionRecordEntity>,
    tests: List<TestRecordEntity>,
    onBack: () -> Unit,
) {
    val colors = AspirraThemeTokens.colors
    val today = remember { DateUtils.todayEpochDay() }
    val weekDays = remember(today) { (6 downTo 0).map { today - it } }
    val weeklyMinutes = remember(sessions, weekDays) {
        weekDays.map { d -> sessions.filter { it.dateEpochDay == d && it.mode != "BREAK" }.sumOf { it.durationSeconds } / 60 }
    }
    val totalWeekMin = weeklyMinutes.sum()
    val todayMin = weeklyMinutes.lastOrNull() ?: 0
    val completedTasksToday = tasks.count { it.scheduledDateEpochDay == today && it.isCompleted }
    val completedRevisions = revisions.count { it.isCompleted }
    val completedTests = tests.filter { !it.isUpcoming }

    val totalTopics = syllabus.sumOf { it.totalTopics }.coerceAtLeast(1)
    val doneTopics = syllabus.sumOf { it.completedTopics }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AspirraSubTopBar(title = "Reports", subtitle = "Calculated from your real records", onBack = onBack)
        LazyColumn(
            modifier = Modifier.widthIn(max = 840.dp).fillMaxSize().padding(horizontal = 18.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AspirraCard(modifier = Modifier.weight(1f), padding = 14.dp) {
                        Text("Today", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        Text(DateUtils.formatDurationMinutes(todayMin), style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.primary)
                        Text("$completedTasksToday tasks done", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    }
                    AspirraCard(modifier = Modifier.weight(1f), padding = 14.dp) {
                        Text("Last 7 Days", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        Text(DateUtils.formatDurationMinutes(totalWeekMin), style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily), color = colors.success)
                        Text("${sessions.count { it.dateEpochDay >= today - 6 }} sessions", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    }
                }
            }
            item {
                AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                    Text("Weekly Study Time (minutes)", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    WeeklyBarsChart(values = weeklyMinutes, labels = weekDays.map { DateUtils.formatDayOfWeekShort(it).take(1) })
                }
            }
            item {
                AspirraCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Syllabus Report", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "$doneTopics of $totalTopics topics completed (${(doneTopics * 100) / totalTopics}%)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                    Spacer(Modifier.height(10.dp))
                    AnimatedProgressBar(progress = doneTopics.toFloat() / totalTopics)
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AspirraCard(modifier = Modifier.weight(1f), padding = 14.dp) {
                        Text("Revisions Done", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        Text("$completedRevisions", style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily))
                    }
                    AspirraCard(modifier = Modifier.weight(1f), padding = 14.dp) {
                        Text("Tests Logged", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        Text("${completedTests.size}", style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily))
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyBarsChart(values: List<Int>, labels: List<String>) {
    val maxVal = (values.maxOrNull() ?: 60).coerceAtLeast(30).toFloat()
    val primary = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    Column {
        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
            val count = values.size.coerceAtLeast(1)
            val gap = 10.dp.toPx()
            val barW = (size.width - gap * (count - 1)) / count
            values.forEachIndexed { idx, v ->
                val x = idx * (barW + gap)
                drawRoundRect(
                    color = track,
                    topLeft = Offset(x, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                )
                val fillH = (v / maxVal) * size.height
                if (fillH > 2f) {
                    drawRoundRect(
                        color = primary,
                        topLeft = Offset(x, size.height - fillH),
                        size = Size(barW, fillH),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            labels.forEachIndexed { i, lbl ->
                Text(
                    "$lbl\n${values[i]}m",
                    style = MaterialTheme.typography.labelSmall,
                    color = AspirraThemeTokens.colors.textMuted,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    prefs: UserPrefs,
    items: List<NotificationItemEntity>,
    onBack: () -> Unit,
    onUpdatePrefs: (Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onMarkAllRead: () -> Unit,
) {
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* handled gracefully */ }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AspirraSubTopBar(
            title = "Notifications",
            subtitle = "Zero spam — only what you enable",
            onBack = onBack,
            trailing = {
                if (items.any { !it.isRead }) {
                    TextButton(onClick = onMarkAllRead) { Text("Mark read") }
                }
            },
        )
        LazyColumn(
            modifier = Modifier.widthIn(max = 840.dp).fillMaxSize().padding(horizontal = 18.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                AspirraCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Reminder Categories", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    ToggleRow("Study Reminders", prefs.studyRemindersEnabled) {
                        onUpdatePrefs(it, prefs.homeworkRemindersEnabled, prefs.revisionRemindersEnabled, prefs.testRemindersEnabled, prefs.goalRemindersEnabled)
                    }
                    ToggleRow("Homework Deadlines", prefs.homeworkRemindersEnabled) {
                        onUpdatePrefs(prefs.studyRemindersEnabled, it, prefs.revisionRemindersEnabled, prefs.testRemindersEnabled, prefs.goalRemindersEnabled)
                    }
                    ToggleRow("Revision Cycles", prefs.revisionRemindersEnabled) {
                        onUpdatePrefs(prefs.studyRemindersEnabled, prefs.homeworkRemindersEnabled, it, prefs.testRemindersEnabled, prefs.goalRemindersEnabled)
                    }
                    ToggleRow("Upcoming Tests", prefs.testRemindersEnabled) {
                        onUpdatePrefs(prefs.studyRemindersEnabled, prefs.homeworkRemindersEnabled, prefs.revisionRemindersEnabled, it, prefs.goalRemindersEnabled)
                    }
                    ToggleRow("Daily & Weekly Goals", prefs.goalRemindersEnabled) {
                        onUpdatePrefs(prefs.studyRemindersEnabled, prefs.homeworkRemindersEnabled, prefs.revisionRemindersEnabled, prefs.testRemindersEnabled, it)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Spacer(Modifier.height(8.dp))
                        AspirraSecondaryButton(
                            text = "Grant Android Notification Permission",
                            onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            item { Text("Activity Feed", style = MaterialTheme.typography.titleMedium) }
            if (items.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.Notifications,
                        title = "You're all caught up",
                        description = "Important workspace milestones and reminders appear here.",
                    )
                }
            } else {
                items(items, key = { it.id }) { n ->
                    AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 14.dp) {
                        Text(n.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(n.message, style = MaterialTheme.typography.bodySmall, color = AspirraThemeTokens.colors.textMuted)
                        Text(DateUtils.formatTimestamp(n.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    prefs: UserPrefs,
    profile: UserProfileEntity?,
    syncState: SyncState,
    pendingSyncCount: Int,
    isSupabaseConfigured: Boolean,
    exportedJson: String?,
    onBack: () -> Unit,
    onSetTheme: (ThemePreference) -> Unit,
    onSetReducedMotion: (Boolean) -> Unit,
    onUpdateProfile: (String, String, String, String, String, String) -> Unit,
    onSyncNow: () -> Unit,
    onExportData: () -> Unit,
    onClearExport: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
) {
    val context = LocalContext.current
    val colors = AspirraThemeTokens.colors
    var showEditProfile by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AspirraSubTopBar(title = "Settings & Account", onBack = onBack)
        LazyColumn(
            modifier = Modifier.widthIn(max = 840.dp).fillMaxSize().padding(horizontal = 18.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Appearance
            item {
                AspirraCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Appearance & Motion", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    AnimatedSegmentBar(
                        options = ThemePreference.entries.map { it.label },
                        selectedIndex = prefs.themePreference.ordinal,
                        onSelected = { onSetTheme(ThemePreference.entries[it]) },
                    )
                    Spacer(Modifier.height(8.dp))
                    ToggleRow("Reduced Motion", prefs.reducedMotion, onSetReducedMotion)
                }
            }

            // Profile
            item {
                AspirraCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Academic Profile", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text("Name: ${profile?.displayName ?: "Aspirant"}", style = MaterialTheme.typography.bodyMedium)
                    if (!profile?.email.isNullOrBlank()) {
                        Text("Email: ${profile?.email}", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                    }
                    Text(
                        "${profile?.studentClass?.replace("_", " ") ?: "CLASS 11"} · ${profile?.examType?.replace("_", " ") ?: "BOTH"} · Target ${profile?.targetYear ?: "2027"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                    )
                    Spacer(Modifier.height(10.dp))
                    AspirraSecondaryButton(text = "Edit Profile", onClick = { showEditProfile = true }, modifier = Modifier.fillMaxWidth())
                }
            }

            // Sync & Reliability
            item {
                AspirraCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Cloud Sync & Reliability", style = MaterialTheme.typography.titleMedium)
                        SyncStatusPill(syncState = syncState, onClick = onSyncNow)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        when {
                            !isSupabaseConfigured -> "Supabase keys are not set in AI Studio Secrets yet. Data is safely persisted on this device in Room Database."
                            prefs.isOfflineWorkspace -> "You are using Offline Workspace. Sign in with a Supabase account to sync across devices."
                            pendingSyncCount > 0 -> "$pendingSyncCount update(s) queued to sync safely."
                            else -> "All changes are synced securely under Row Level Security."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                    )
                    Spacer(Modifier.height(10.dp))
                    AspirraSecondaryButton(
                        text = "Retry Sync Now",
                        icon = Icons.Rounded.CloudSync,
                        onClick = onSyncNow,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Data Export & Privacy
            item {
                AspirraCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Privacy & Data Ownership", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    AspirraSecondaryButton(
                        text = "Export My Data (JSON)",
                        icon = Icons.Rounded.Download,
                        onClick = onExportData,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    AspirraSecondaryButton(
                        text = "Sign Out",
                        icon = Icons.Rounded.Logout,
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = CoralError)
                        Spacer(Modifier.padding(4.dp))
                        Text("Delete Account & All Local Data", color = CoralError)
                    }
                }
            }
        }
    }

    if (showEditProfile) {
        var name by remember { mutableStateOf(profile?.displayName.orEmpty()) }
        var year by remember { mutableStateOf(profile?.targetYear ?: "2027") }
        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = year, onValueChange = { year = it.filter(Char::isDigit).take(4) }, label = { Text("Target year") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateProfile(
                        name,
                        profile?.studentClass ?: "CLASS_11",
                        profile?.examType ?: "BOTH",
                        year.ifBlank { "2027" },
                        profile?.studyMode ?: "SELF_STUDY",
                        profile?.institute ?: "PRIVATE",
                    )
                    showEditProfile = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditProfile = false }) { Text("Cancel") } },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete all data?") },
            text = { Text("This permanently deletes your local ASPIRRA profile, tasks, syllabus progress, test records, notes, and private journals on this device.") },
            confirmButton = {
                TextButton(onClick = { showDeleteConfirm = false; onDeleteAccount() }) {
                    Text("Delete Permanently", color = CoralError)
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } },
        )
    }

    if (exportedJson != null) {
        AlertDialog(
            onDismissRequest = onClearExport,
            title = { Text("Data Export Ready") },
            text = {
                Text(
                    exportedJson.take(600) + if (exportedJson.length > 600) "\n…" else "",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_SUBJECT, "ASPIRRA Data Export")
                        putExtra(Intent.EXTRA_TEXT, exportedJson)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share ASPIRRA export"))
                    onClearExport()
                }) { Text("Share JSON") }
            },
            dismissButton = { TextButton(onClick = onClearExport) { Text("Close") } },
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
