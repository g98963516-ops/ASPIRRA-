package com.example.ui.screens.publicscreens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.example.data.local.ExamTargetEntity
import com.example.data.model.ExamType
import com.example.data.model.InstituteOption
import com.example.data.model.StudentClass
import com.example.data.model.StudyMode
import com.example.ui.components.AspirraCard
import com.example.ui.components.AspirraPrimaryButton
import com.example.ui.components.AspirraSecondaryButton
import com.example.ui.components.LocalAssetImage
import com.example.ui.motion.AnimatedProgressBar
import com.example.ui.motion.AspirraMotion
import com.example.ui.theme.AspirraThemeTokens
import com.example.ui.util.DateUtils

@Composable
fun OnboardingScreen(
    initialName: String,
    onComplete: (
        displayName: String,
        studentClass: String,
        examType: String,
        targetYear: String,
        studyMode: String,
        institute: String,
        targets: List<ExamTargetEntity>,
    ) -> Unit,
) {
    var step by remember { mutableIntStateOf(0) }
    var displayName by remember { mutableStateOf(initialName.takeIf { it != "Aspirant" }.orEmpty()) }
    var studentClass by remember { mutableStateOf(StudentClass.CLASS_11.name) }
    var examType by remember { mutableStateOf(ExamType.BOTH.name) }
    var targetYear by remember { mutableStateOf("2027") }
    var customYear by remember { mutableStateOf("") }
    var studyMode by remember { mutableStateOf(StudyMode.SELF_STUDY.name) }
    var institute by remember { mutableStateOf(InstituteOption.PRIVATE.name) }
    var mainDateIso by remember { mutableStateOf("${targetYear}-01-22") }
    var advDateIso by remember { mutableStateOf("${targetYear}-05-18") }
    var isEstimatedMain by remember { mutableStateOf(true) }
    var isEstimatedAdv by remember { mutableStateOf(true) }

    val totalSteps = 4

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Setup ${step + 1} of $totalSteps",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "ASPIRRA",
                    style = MaterialTheme.typography.labelMedium,
                    color = AspirraThemeTokens.colors.textMuted,
                )
            }
            Spacer(Modifier.height(10.dp))
            AnimatedProgressBar(progress = (step + 1f) / totalSteps)
            Spacer(Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val dir = if (targetState > initialState) 1 else -1
                        (fadeIn(tween(240, easing = AspirraMotion.EmphasizedDecelerate)) +
                            slideInHorizontally(tween(260)) { dir * it / 4 }) togetherWith
                            (fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { -dir * it / 4 })
                    },
                    label = "onboardingStep",
                ) { currentStep ->
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        when (currentStep) {
                            0 -> {
                                LocalAssetImage(
                                    resId = R.drawable.img_onboarding_art,
                                    contentDescription = "Minimal geometric preparation illustration",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(20.dp)),
                                )
                                Text("Tell us about you", style = MaterialTheme.typography.headlineLarge)
                                Text(
                                    "Your workspace adapts to your class and target track. Nothing unnecessary is collected.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AspirraThemeTokens.colors.textMuted,
                                )
                                OutlinedTextField(
                                    value = displayName,
                                    onValueChange = { displayName = it },
                                    label = { Text("Preferred name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                )
                                Text("Current Class", style = MaterialTheme.typography.titleSmall)
                                OptionGrid(
                                    options = StudentClass.entries.map { it.name to it.label },
                                    selectedKey = studentClass,
                                    onSelect = { studentClass = it },
                                )
                            }

                            1 -> {
                                Text("Exam & Target Year", style = MaterialTheme.typography.headlineLarge)
                                Text(
                                    "Choose your primary JEE focus and target year.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AspirraThemeTokens.colors.textMuted,
                                )
                                Text("Target Exam", style = MaterialTheme.typography.titleSmall)
                                OptionGrid(
                                    options = ExamType.entries.map { it.name to it.label },
                                    selectedKey = examType,
                                    onSelect = { examType = it },
                                    columns = 1,
                                )
                                Text("Target Year", style = MaterialTheme.typography.titleSmall)
                                val years = listOf("2027", "2028", "2029", "2030", "2031", "Custom")
                                OptionGrid(
                                    options = years.map { it to it },
                                    selectedKey = targetYear,
                                    onSelect = {
                                        targetYear = it
                                        if (it != "Custom") {
                                            mainDateIso = "$it-01-22"
                                            advDateIso = "$it-05-18"
                                        }
                                    },
                                    columns = 3,
                                )
                                if (targetYear == "Custom") {
                                    OutlinedTextField(
                                        value = customYear,
                                        onValueChange = { customYear = it.filter(Char::isDigit).take(4) },
                                        label = { Text("Enter target year (e.g. 2032)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                }
                            }

                            2 -> {
                                Text("Study Mode & Coaching", style = MaterialTheme.typography.headlineLarge)
                                Text(
                                    "ASPIRRA is completely independent of any institute. This is only for personal organization.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AspirraThemeTokens.colors.textMuted,
                                )
                                Text("How do you study?", style = MaterialTheme.typography.titleSmall)
                                OptionGrid(
                                    options = StudyMode.entries.map { it.name to it.label },
                                    selectedKey = studyMode,
                                    onSelect = { studyMode = it },
                                )
                                Text("Institute (optional)", style = MaterialTheme.typography.titleSmall)
                                OptionGrid(
                                    options = InstituteOption.entries.map { it.name to it.label },
                                    selectedKey = institute,
                                    onSelect = { institute = it },
                                )
                            }

                            3 -> {
                                Text("Exam Target Dates", style = MaterialTheme.typography.headlineLarge)
                                Text(
                                    "Dates below are estimated placeholders, not officially verified NTA/IIT schedules. Edit them anytime.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AspirraThemeTokens.colors.textMuted,
                                )
                                if (examType == ExamType.JEE_MAIN.name || examType == ExamType.BOTH.name) {
                                    AspirraCard(modifier = Modifier.fillMaxWidth()) {
                                        Text("JEE Main Target (YYYY-MM-DD)", style = MaterialTheme.typography.titleSmall)
                                        Spacer(Modifier.height(8.dp))
                                        OutlinedTextField(
                                            value = mainDateIso,
                                            onValueChange = { mainDateIso = it },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Checkbox(checked = isEstimatedMain, onCheckedChange = { isEstimatedMain = it })
                                            Text("Label as Estimated Date", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                                if (examType == ExamType.JEE_ADVANCED.name || examType == ExamType.BOTH.name) {
                                    AspirraCard(modifier = Modifier.fillMaxWidth()) {
                                        Text("JEE Advanced Target (YYYY-MM-DD)", style = MaterialTheme.typography.titleSmall)
                                        Spacer(Modifier.height(8.dp))
                                        OutlinedTextField(
                                            value = advDateIso,
                                            onValueChange = { advDateIso = it },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Checkbox(checked = isEstimatedAdv, onCheckedChange = { isEstimatedAdv = it })
                                            Text("Label as Estimated Date", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (step > 0) {
                    AspirraSecondaryButton(
                        text = "Back",
                        onClick = { step -= 1 },
                        modifier = Modifier.weight(1f),
                    )
                }
                AspirraPrimaryButton(
                    text = if (step < totalSteps - 1) "Continue" else "Launch Workspace",
                    onClick = {
                        if (step < totalSteps - 1) {
                            step += 1
                        } else {
                            val resolvedYear = if (targetYear == "Custom" && customYear.length == 4) customYear else if (targetYear == "Custom") "2028" else targetYear
                            val targets = buildList {
                                if (examType == ExamType.JEE_MAIN.name || examType == ExamType.BOTH.name) {
                                    val day = DateUtils.parseIsoDateToEpochDay(mainDateIso)
                                        ?: (DateUtils.todayEpochDay() + 180)
                                    add(
                                        ExamTargetEntity(
                                            name = "JEE Main $resolvedYear",
                                            examType = ExamType.JEE_MAIN.name,
                                            targetDateEpochDay = day,
                                            isEstimated = isEstimatedMain,
                                        ),
                                    )
                                }
                                if (examType == ExamType.JEE_ADVANCED.name || examType == ExamType.BOTH.name) {
                                    val day = DateUtils.parseIsoDateToEpochDay(advDateIso)
                                        ?: (DateUtils.todayEpochDay() + 300)
                                    add(
                                        ExamTargetEntity(
                                            name = "JEE Advanced $resolvedYear",
                                            examType = ExamType.JEE_ADVANCED.name,
                                            targetDateEpochDay = day,
                                            isEstimated = isEstimatedAdv,
                                        ),
                                    )
                                }
                            }
                            onComplete(
                                displayName,
                                studentClass,
                                examType,
                                resolvedYear,
                                studyMode,
                                institute,
                                targets,
                            )
                        }
                    },
                    modifier = Modifier.weight(1.4f),
                    testTag = "onboarding_next_button",
                )
            }
        }
    }
}

@Composable
private fun OptionGrid(
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    columns: Int = 2,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.chunked(columns).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (key, label) ->
                    val selected = key == selectedKey
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelect(key) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else AspirraThemeTokens.colors.border,
                        ),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            )
                        }
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
