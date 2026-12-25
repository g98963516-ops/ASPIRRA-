package com.example.ui.screens.publicscreens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.AspirraCard
import com.example.ui.components.AspirraPrimaryButton
import com.example.ui.components.AspirraSubTopBar
import com.example.ui.components.LocalAssetImage
import com.example.ui.theme.AspirraThemeTokens

@Composable
fun PublicInfoScreen(
    pageKey: String,
    onBack: () -> Unit,
    onSubmitSupport: (category: String, message: String, replyEmail: String, onDone: () -> Unit) -> Unit,
) {
    val title = when (pageKey) {
        "about" -> "About ASPIRRA"
        "features" -> "Features"
        "how_it_works" -> "How It Works"
        "founder" -> "Founder"
        "faq" -> "Frequently Asked Questions"
        "support" -> "Contact & Support"
        "privacy" -> "Privacy Policy"
        "terms" -> "Terms & Conditions"
        else -> "ASPIRRA"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AspirraSubTopBar(title = title, subtitle = "Your Preparation. Your Progress.", onBack = onBack)
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (pageKey) {
                "about" -> AboutContent()
                "features" -> FeaturesContent()
                "how_it_works" -> HowItWorksContent()
                "founder" -> FounderContent()
                "faq" -> FaqContent()
                "support" -> SupportContent(onSubmitSupport)
                "privacy" -> PrivacyContent()
                "terms" -> TermsContent()
                else -> AboutContent()
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AboutContent() {
    AspirraCard(modifier = Modifier.fillMaxWidth()) {
        Text("Built for quiet consistency.", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(8.dp))
        Text(
            "ASPIRRA is an independent JEE preparation and student productivity platform designed for Class 9, 10, 11, 12 students, droppers, coaching enrollees, and self-study learners.\n\nWe do not partner with or bias toward any coaching institute. Every chart, percentage, and countdown comes solely from your own study records.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    AspirraCard(modifier = Modifier.fillMaxWidth()) {
        Text("Early-User Invitation", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(6.dp))
        Text(
            "ASPIRRA never displays fake testimonials, invented ratings, or fabricated rank claims. If you are preparing for JEE and want a distraction-free workspace, share your honest feedback through Contact & Support.",
            style = MaterialTheme.typography.bodyMedium,
            color = AspirraThemeTokens.colors.textMuted,
        )
    }
}

@Composable
private fun FeaturesContent() {
    val items = listOf(
        Triple(Icons.Rounded.CalendarMonth, "Smart Study Planner, Homework & Backlog", "Daily and weekly planning, deadlines, priority queues, and monthly calendar view."),
        Triple(Icons.Rounded.MenuBook, "Complete JEE Syllabus & Revision Engine", "Preloaded Physics, Chemistry, and Mathematics chapter map with topic-level progress and revision cycles."),
        Triple(Icons.Rounded.AutoGraph, "Private Tests & Analytics", "Manual JEE Main and JEE Advanced score logs, subject comparison charts, and accuracy tracking."),
        Triple(Icons.Rounded.Timer, "Focus Studio", "Background-safe Pomodoro timer, stopwatch, break tracker, and subject-wise session history."),
        Triple(Icons.Rounded.SelfImprovement, "Relief & Reset Space", "Private mood check-ins, private journal, guided breathing, and grounding exercises."),
        Triple(Icons.Rounded.Shield, "Privacy & Offline Reliability", "Local Room cache, queued updates, JSON data export, and Supabase Row Level Security isolation."),
    )
    items.forEach { (icon, heading, desc) ->
        AspirraCard(modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                Column {
                    Text(heading, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                    Spacer(Modifier.height(4.dp))
                    Text(desc, style = MaterialTheme.typography.bodyMedium, color = AspirraThemeTokens.colors.textMuted)
                }
            }
        }
    }
}

@Composable
private fun HowItWorksContent() {
    val steps = listOf(
        "1. Configure your journey" to "Pick your class, exam track (JEE Main, Advanced, or Both), target year, study mode, and custom/estimated exam dates.",
        "2. Plan your week calmly" to "Add daily study blocks, homework deadlines, and backlog chapters without clutter.",
        "3. Track real progress" to "Log completed topics, focus sessions, mock test scores, and mistakes inside the Error Notebook.",
        "4. Review & reset" to "Check weekly reports, revise due chapters, and take mindful pauses in Relief & Reset Space.",
    )
    steps.forEach { (title, body) ->
        AspirraCard(modifier = Modifier.fillMaxWidth()) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun FounderContent() {
    AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 20.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LocalAssetImage(
                resId = R.drawable.img_founder_avatar,
                contentDescription = "ASPIRRA founder monogram emblem",
                modifier = Modifier.size(72.dp).clip(CircleShape),
            )
            Column {
                Text("Adhiraj", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                Text(
                    "Founder · Student · JEE Aspirant",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "ASPIRRA started from a simple observation while preparing for JEE: students don't need louder streaks, coaching ads, or ten disconnected apps. They need one calm, fast, private instrument built by someone who actually tracks chapters, mocks, backlogs, and revisions every day.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FaqContent() {
    val faqs = listOf(
        "Is ASPIRRA affiliated with any coaching institute?" to "No. ASPIRRA is completely independent and works equally well for ALLEN, Aakash, Physics Wallah, Unacademy, local coaching, hybrid, and self-study students.",
        "Are exam target dates officially verified?" to "No. Because official NTA/IIT dates can change, ASPIRRA clearly labels default dates as estimated and lets you enter your own custom exam dates anytime.",
        "Is my test data or journal ever made public?" to "Never. All test records, error notes, mood check-ins, and personal journals are private by default and isolated to your account.",
        "Can I use ASPIRRA without an internet connection?" to "Yes. Your workspace caches locally using Room Database, so planning, syllabus updates, timer sessions, and tests work offline and queue safely when cloud sync is configured.",
        "Does ASPIRRA require my phone number or date of birth?" to "No. We minimize data collection — only an email address and password are needed for optional Supabase cloud accounts, and Offline Workspace requires none.",
        "Is Relief & Reset Space medical or mental-health treatment?" to "No. It is an optional, private reflection and breathing space designed for study breaks — not professional medical or therapeutic care.",
    )
    var expanded by remember { mutableIntStateOf(0) }
    faqs.forEachIndexed { idx, (q, a) ->
        val open = expanded == idx
        AspirraCard(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
                .clickable { expanded = if (open) -1 else idx },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(q, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onBackground)
                Icon(
                    if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (open) "Collapse answer" else "Expand answer",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            AnimatedVisibility(visible = open) {
                Text(
                    text = a,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AspirraThemeTokens.colors.textMuted,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun SupportContent(
    onSubmitSupport: (category: String, message: String, replyEmail: String, onDone: () -> Unit) -> Unit,
) {
    var category by remember { mutableStateOf("Feedback") }
    var message by remember { mutableStateOf("") }
    var replyEmail by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }

    if (submitted) {
        AspirraCard(modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AspirraThemeTokens.colors.success)
                Column {
                    Text("Message saved", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Your submission is stored locally and queued for sync if cloud backend is connected.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AspirraThemeTokens.colors.textMuted,
                    )
                }
            }
        }
    } else {
        AspirraCard(modifier = Modifier.fillMaxWidth()) {
            Text("Send feedback or report an issue", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Feedback", "Bug Report", "Feature Request").forEach { item ->
                    val selected = category == item
                    Text(
                        text = item,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { category = item }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = replyEmail,
                onValueChange = { replyEmail = it },
                label = { Text("Optional reply email") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                label = { Text("How can we improve ASPIRRA?") },
                minLines = 4,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )
            Spacer(Modifier.height(14.dp))
            AspirraPrimaryButton(
                text = "Submit Message",
                onClick = { onSubmitSupport(category, message, replyEmail) { submitted = true } },
                enabled = message.trim().length >= 5,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PrivacyContent() {
    AspirraCard(modifier = Modifier.fillMaxWidth()) {
        Text("Data Minimization", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Text(
            "ASPIRRA does not require your phone number, home address, or date of birth. All study logs, tests, mood check-ins, and personal journals remain private to your workspace.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    AspirraCard(modifier = Modifier.fillMaxWidth()) {
        Text("Security & Storage", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Text(
            "Cloud authentication uses Supabase Auth with Row Level Security (RLS) so each user can only access rows owned by their authenticated user ID. Plaintext passwords are never stored in this app, and privileged service_role keys are never included in the client.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TermsContent() {
    AspirraCard(modifier = Modifier.fillMaxWidth()) {
        Text("Platform Terms", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Text(
            "ASPIRRA provides personal productivity and study tracking tools. Exam dates labeled as estimated must be verified against official NTA or JEE Advanced announcements. Relief & Reset Space is not medical advice or therapy. You retain ownership of your study records and may export or delete them at any time in Settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
