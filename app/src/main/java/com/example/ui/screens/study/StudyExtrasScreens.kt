package com.example.ui.screens.study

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ErrorRecordEntity
import com.example.data.local.NoteResourceEntity
import com.example.data.local.RevisionRecordEntity
import com.example.data.model.ErrorCategory
import com.example.data.model.ResourceType
import com.example.data.model.Subject
import com.example.ui.components.AspirraCard
import com.example.ui.components.AspirraSubTopBar
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SubjectBadge
import com.example.ui.components.SubjectFilterChips
import com.example.ui.theme.AspirraThemeTokens
import com.example.ui.theme.CoralError
import com.example.ui.util.DateUtils

@Composable
fun RevisionEngineScreen(
    revisions: List<RevisionRecordEntity>,
    onBack: () -> Unit,
    onAdd: (String, String, Long, Int, String) -> Unit,
    onToggle: (RevisionRecordEntity) -> Unit,
    onDelete: (String) -> Unit,
) {
    var showAdd by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf<String?>(null) }
    val filtered = remember(revisions, filter) {
        revisions.filter { filter == null || it.subject == filter }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAdd = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) { Icon(Icons.Rounded.Add, contentDescription = "Schedule revision") }
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AspirraSubTopBar(
                title = "Revision Engine",
                subtitle = "${revisions.count { !it.isCompleted }} upcoming · ${revisions.count { it.isCompleted }} completed",
                onBack = onBack,
            )
            LazyColumn(
                modifier = Modifier.widthIn(max = 840.dp).fillMaxSize().padding(horizontal = 18.dp),
                contentPadding = PaddingValues(bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item { SubjectFilterChips(selectedSubject = filter, onSelect = { filter = it }) }
                if (filtered.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.HistoryEdu,
                            title = "No revisions scheduled",
                            description = "Plan spaced revision cycles (R1, R2, R3) to retain key formulas and concepts.",
                            actionLabel = "Schedule Revision",
                            onAction = { showAdd = true },
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { rev ->
                        AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 14.dp, onClick = { onToggle(rev) }) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(
                                    if (rev.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = "Toggle complete",
                                    tint = if (rev.isCompleted) AspirraThemeTokens.colors.success else AspirraThemeTokens.colors.textMuted,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rev.chapterName, style = MaterialTheme.typography.titleMedium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        SubjectBadge(rev.subject)
                                        Text(
                                            "Cycle ${rev.cycleNumber} · ${DateUtils.formatShortDate(rev.scheduledDateEpochDay)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = AspirraThemeTokens.colors.textMuted,
                                        )
                                    }
                                    if (rev.notes.isNotBlank()) {
                                        Text(rev.notes, style = MaterialTheme.typography.bodySmall, color = AspirraThemeTokens.colors.textMuted)
                                    }
                                }
                                IconButton(onClick = { onDelete(rev.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete revision", tint = CoralError.copy(alpha = 0.8f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var chapter by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf(Subject.PHYSICS.name) }
        var dateIso by remember { mutableStateOf(DateUtils.epochDayToIso(DateUtils.todayEpochDay() + 1)) }
        var cycle by remember { mutableStateOf("1") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Schedule Revision") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = chapter, onValueChange = { chapter = it }, label = { Text("Chapter name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(Subject.PHYSICS, Subject.CHEMISTRY, Subject.MATHEMATICS).forEach { s ->
                            ChipPick(s.shortCode, subject == s.name, { subject = s.name }, Modifier.weight(1f))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.weight(1.3f))
                        OutlinedTextField(value = cycle, onValueChange = { cycle = it.filter(Char::isDigit).take(2) }, label = { Text("Cycle") }, singleLine = true, modifier = Modifier.weight(0.7f))
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Focus points") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(
                    enabled = chapter.isNotBlank(),
                    onClick = {
                        onAdd(subject, chapter, DateUtils.parseIsoDateToEpochDay(dateIso) ?: DateUtils.todayEpochDay(), cycle.toIntOrNull() ?: 1, notes)
                        showAdd = false
                    },
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun NotesResourcesScreen(
    resources: List<NoteResourceEntity>,
    onBack: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit,
    onDelete: (String) -> Unit,
) {
    var showAdd by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf<String?>(null) }

    val filtered = remember(resources, search, filter) {
        resources.filter {
            (filter == null || it.subject == filter) &&
                (search.isBlank() || it.title.contains(search, true) || it.chapterName.contains(search, true) || it.content.contains(search, true))
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAdd = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) { Icon(Icons.Rounded.Add, contentDescription = "Add note or resource") }
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AspirraSubTopBar(title = "Notes & Resources", subtitle = "${resources.size} saved items", onBack = onBack)
            LazyColumn(
                modifier = Modifier.widthIn(max = 840.dp).fillMaxSize().padding(horizontal = 18.dp),
                contentPadding = PaddingValues(bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search chapters, formulas, notes…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    )
                }
                item { SubjectFilterChips(selectedSubject = filter, onSelect = { filter = it }) }
                if (filtered.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.LibraryBooks,
                            title = "No saved notes yet",
                            description = "Save concise formula sheets, chapter notes, and trusted study links in one searchable place.",
                            actionLabel = "Add Note",
                            onAction = { showAdd = true },
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { item ->
                        AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 14.dp) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    SubjectBadge(item.subject)
                                    Text(
                                        runCatching { ResourceType.valueOf(item.resourceType).label }.getOrDefault("Note"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AspirraThemeTokens.colors.textMuted,
                                    )
                                }
                                IconButton(onClick = { onDelete(item.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete note", tint = CoralError.copy(alpha = 0.8f))
                                }
                            }
                            Text(item.chapterName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                            if (item.content.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(item.content, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (item.linkUrl.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(item.linkUrl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var subject by remember { mutableStateOf(Subject.PHYSICS.name) }
        var type by remember { mutableStateOf(ResourceType.NOTE.name) }
        var chapter by remember { mutableStateOf("") }
        var title by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Save Note / Resource") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(Subject.PHYSICS, Subject.CHEMISTRY, Subject.MATHEMATICS).forEach { s ->
                            ChipPick(s.shortCode, subject == s.name, { subject = s.name }, Modifier.weight(1f))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(ResourceType.NOTE, ResourceType.FORMULA, ResourceType.LINK).forEach { t ->
                            ChipPick(t.label.substringBefore(" "), type == t.name, { type = t.name }, Modifier.weight(1f))
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = chapter, onValueChange = { chapter = it }, label = { Text("Chapter") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Notes / summary") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Optional https:// link") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(enabled = title.isNotBlank(), onClick = { onSave(subject, chapter, title, content, type, url); showAdd = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ChipPick(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Surface(
        modifier = modifier
            .heightIn(min = 38.dp)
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
