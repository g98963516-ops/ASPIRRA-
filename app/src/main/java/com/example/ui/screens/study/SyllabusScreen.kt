package com.example.ui.screens.study

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.SyllabusChapterEntity
import com.example.ui.components.AnimatedSegmentBar
import com.example.ui.components.AspirraCard
import com.example.ui.components.AspirraSubTopBar
import com.example.ui.components.subjectAccentColor
import com.example.ui.motion.AnimatedProgressBar
import com.example.ui.theme.AspirraThemeTokens
import com.example.ui.theme.MonoFontFamily

@Composable
fun SyllabusScreen(
    chapters: List<SyllabusChapterEntity>,
    onBack: () -> Unit,
    onUpdateTopics: (SyllabusChapterEntity, Int) -> Unit,
    onToggleRevision: (SyllabusChapterEntity) -> Unit,
) {
    var selectedSubjectIndex by remember { mutableIntStateOf(0) }
    val subjects = listOf("PHYSICS" to "Physics", "CHEMISTRY" to "Chemistry", "MATHEMATICS" to "Mathematics")
    val currentKey = subjects[selectedSubjectIndex].first
    val filtered = remember(chapters, currentKey) { chapters.filter { it.subject == currentKey } }
    val totalTopics = filtered.sumOf { it.totalTopics }.coerceAtLeast(1)
    val doneTopics = filtered.sumOf { it.completedTopics }
    val pct = (doneTopics.toFloat() / totalTopics).coerceIn(0f, 1f)
    val accent = subjectAccentColor(currentKey)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AspirraSubTopBar(
            title = "Syllabus Tracker",
            subtitle = "${filtered.count { it.status == "COMPLETED" }} of ${filtered.size} chapters complete",
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
                .padding(horizontal = 18.dp),
        ) {
            AnimatedSegmentBar(
                options = subjects.map { it.second },
                selectedIndex = selectedSubjectIndex,
                onSelected = { selectedSubjectIndex = it },
            )
            Spacer(Modifier.height(12.dp))
            AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${subjects[selectedSubjectIndex].second} Progress", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${(pct * 100).toInt()}% ($doneTopics/$totalTopics topics)",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                        color = accent,
                    )
                }
                Spacer(Modifier.height(8.dp))
                AnimatedProgressBar(progress = pct, fillColor = accent)
            }
            Spacer(Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.id }) { chapter ->
                    val cpct = chapter.completedTopics.toFloat() / chapter.totalTopics.coerceAtLeast(1)
                    AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    chapter.unitName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    chapter.chapterName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                            IconButton(onClick = { onToggleRevision(chapter) }) {
                                Icon(
                                    if (chapter.isRevisionDue) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = "Schedule revision",
                                    tint = if (chapter.isRevisionDue) MaterialTheme.colorScheme.primary else AspirraThemeTokens.colors.textMuted,
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        AnimatedProgressBar(progress = cpct, fillColor = accent, height = 6.dp)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = when (chapter.status) {
                                    "COMPLETED" -> "Completed"
                                    "IN_PROGRESS" -> "In Progress"
                                    else -> "Not Started"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (chapter.status == "COMPLETED") AspirraThemeTokens.colors.success else AspirraThemeTokens.colors.textMuted,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onUpdateTopics(chapter, chapter.completedTopics - 1) },
                                    enabled = chapter.completedTopics > 0,
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease completed topics")
                                }
                                Text(
                                    "${chapter.completedTopics}/${chapter.totalTopics}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                )
                                IconButton(
                                    onClick = { onUpdateTopics(chapter, chapter.completedTopics + 1) },
                                    enabled = chapter.completedTopics < chapter.totalTopics,
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Increase completed topics")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
