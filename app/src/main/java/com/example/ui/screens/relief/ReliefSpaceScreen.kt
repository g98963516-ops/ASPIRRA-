package com.example.ui.screens.relief

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.JournalEntryEntity
import com.example.data.local.MoodEntryEntity
import com.example.data.model.MoodType
import com.example.ui.components.AspirraCard
import com.example.ui.components.AspirraPrimaryButton
import com.example.ui.components.AspirraSecondaryButton
import com.example.ui.components.AspirraSubTopBar
import com.example.ui.components.LocalAssetImage
import com.example.ui.theme.AspirraThemeTokens
import com.example.ui.theme.CoralError
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.util.DateUtils
import kotlinx.coroutines.delay

@Composable
fun ReliefSpaceScreen(
    moods: List<MoodEntryEntity>,
    journals: List<JournalEntryEntity>,
    onBack: () -> Unit,
    onLogMood: (String, String) -> Unit,
    onSaveJournal: (String, String) -> Unit,
    onDeleteJournal: (String) -> Unit,
) {
    val colors = AspirraThemeTokens.colors
    val reduced = LocalReducedMotion.current
    var breathingActive by remember { mutableStateOf(false) }
    var breathPhase by remember { mutableStateOf("Tap Start to begin") }

    var selectedMood by remember { mutableStateOf(MoodType.STEADY.name) }
    var moodNote by remember { mutableStateOf("") }
    var moodSaved by remember { mutableStateOf(false) }

    val prompts = remember {
        listOf(
            "What is one concept I understood better today?",
            "What feels heavy right now that I can set down until tomorrow?",
            "What is the smallest next step I actually need to take?",
            "Write a calm note to your future self before the next test.",
        )
    }
    var promptIdx by remember { mutableIntStateOf(0) }
    var journalBody by remember { mutableStateOf("") }

    val groundingChecks = remember { mutableStateListOf(false, false, false, false, false) }
    val groundingItems = listOf(
        "5 things you can see around your desk",
        "4 things you can physically feel",
        "3 quiet sounds you can hear",
        "2 slow breaths in through your nose",
        "1 reminder: one exam day doesn't define you",
    )

    LaunchedEffect(breathingActive) {
        if (!breathingActive) {
            breathPhase = "Tap Start to begin"
            return@LaunchedEffect
        }
        while (breathingActive) {
            breathPhase = "Breathe in… (4s)"
            delay(4000)
            breathPhase = "Hold gently… (4s)"
            delay(4000)
            breathPhase = "Exhale slowly… (6s)"
            delay(6000)
        }
    }

    val infinite = rememberInfiniteTransition(label = "breath")
    val orbScale by infinite.animateFloat(
        initialValue = 0.78f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(4500, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "orbScale",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AspirraSubTopBar(
            title = "Relief & Reset Space",
            subtitle = "Private, quiet pause",
            onBack = onBack,
            trailing = {
                Icon(
                    Icons.Rounded.Lock,
                    contentDescription = "Private space",
                    tint = colors.success,
                    modifier = Modifier.padding(end = 14.dp).size(18.dp),
                )
            },
        )
        LazyColumn(
            modifier = Modifier.widthIn(max = 840.dp).fillMaxSize().padding(horizontal = 18.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Serene Header Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 7f)
                        .clip(RoundedCornerShape(22.dp)),
                ) {
                    LocalAssetImage(
                        resId = R.drawable.img_relief_backdrop,
                        contentDescription = "Calm twilight hills backdrop",
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xD80B1220)))),
                    )
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                        Text("Step back. Catch your breath.", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text(
                            "Everything here stays private to your account. No feeds, no public chats.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1),
                        )
                    }
                }
            }

            // Guided Breathing
            item {
                AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 18.dp) {
                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Guided Breathing (4-4-6)", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(16.dp))
                        Box(modifier = Modifier.size(136.dp), contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .size(128.dp)
                                    .graphicsLayer {
                                        val s = if (breathingActive && !reduced) orbScale else 0.85f
                                        scaleX = s
                                        scaleY = s
                                    }
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                            )
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(breathPhase, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(12.dp))
                        AspirraPrimaryButton(
                            text = if (breathingActive) "Pause Breathing" else "Start Breathing",
                            onClick = { breathingActive = !breathingActive },
                        )
                    }
                }
            }

            // Mood Check-In
            item {
                AspirraCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Private Mood Check-In", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MoodType.entries.forEach { m ->
                            val selected = selectedMood == m.name
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .clip(CircleShape)
                                    .clickable { selectedMood = m.name; moodSaved = false },
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else colors.border),
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
                                    Text(m.label, style = MaterialTheme.typography.labelMedium, color = if (selected) MaterialTheme.colorScheme.primary else colors.textMuted)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = moodNote,
                        onValueChange = { moodNote = it; moodSaved = false },
                        label = { Text("Short note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    AspirraSecondaryButton(
                        text = if (moodSaved) "Check-in saved" else "Save Check-In",
                        onClick = {
                            onLogMood(selectedMood, moodNote)
                            moodNote = ""
                            moodSaved = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (moods.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Last check-in: ${runCatching { MoodType.valueOf(moods.first().mood).label }.getOrDefault(moods.first().mood)} · ${DateUtils.formatTimestamp(moods.first().createdAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                        )
                    }
                }
            }

            // Grounding Checklist
            item {
                AspirraCard(modifier = Modifier.fillMaxWidth()) {
                    Text("5-4-3-2-1 Grounding Reset", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    groundingItems.forEachIndexed { idx, line ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { groundingChecks[idx] = !groundingChecks[idx] }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                if (groundingChecks[idx]) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (groundingChecks[idx]) colors.success else colors.textMuted,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(line, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            // Private Journal
            item {
                AspirraCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Private Journal", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Next prompt",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { promptIdx = (promptIdx + 1) % prompts.size }.padding(4.dp),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(prompts[promptIdx], style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = journalBody,
                        onValueChange = { journalBody = it },
                        label = { Text("Write freely — only you can see this") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    AspirraPrimaryButton(
                        text = "Save Private Entry",
                        enabled = journalBody.isNotBlank(),
                        onClick = {
                            onSaveJournal(prompts[promptIdx], journalBody)
                            journalBody = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            items(journals.take(15), key = { it.id }) { entry ->
                AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 14.dp) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(DateUtils.formatTimestamp(entry.createdAt), style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        IconButton(onClick = { onDeleteJournal(entry.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete journal entry", tint = CoralError.copy(alpha = 0.8f))
                        }
                    }
                    if (entry.prompt.isNotBlank()) {
                        Text(entry.prompt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(4.dp))
                    }
                    Text(entry.body, style = MaterialTheme.typography.bodyMedium)
                }
            }

            // Important disclaimer
            item {
                Text(
                    "Note: Relief & Reset Space is a personal study-break and reflection tool. It is not medical advice, therapy, or mental-health treatment.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}
