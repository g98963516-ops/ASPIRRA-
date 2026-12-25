package com.example.ui.screens.exam

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.exam.ExamScoringAndSelectionEngine
import com.example.data.local.ExamAuditLogEntity
import com.example.data.local.ExamBlueprintEntity
import com.example.data.local.ExamQuestionEntity
import com.example.data.local.ExamSyllabusChapterEntity
import com.example.data.local.ExamSyllabusVersionEntity
import com.example.ui.components.AspirraCard
import com.example.ui.components.AspirraSubTopBar
import com.example.ui.motion.AnimatedProgressBar
import com.example.ui.theme.AspirraThemeTokens
import com.example.ui.theme.ChemistryColor
import com.example.ui.theme.CoralError
import com.example.ui.theme.MathColor
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PhysicsColor

/**
 * Admin Content Management & Coverage Matrix overview.
 *
 * SECURITY RULE:
 * Ordinary student and offline workspace accounts are NEVER granted admin write permissions.
 * Write actions (adding/publishing questions, updating official blueprints, importing datasets)
 * require server-verified `app_metadata.role = 'admin'` in Supabase PostgreSQL RLS.
 */
@Composable
fun AdminContentScreen(
    syllabusVersions: List<ExamSyllabusVersionEntity>,
    blueprints: List<ExamBlueprintEntity>,
    questions: List<ExamQuestionEntity>,
    auditLogs: List<ExamAuditLogEntity>,
    onBack: () -> Unit,
    syllabusChapters: List<ExamSyllabusChapterEntity> = emptyList(),
    verifiedAnswerIds: Set<String> = emptySet(),
) {
    val colors = AspirraThemeTokens.colors
    val coverage = remember(questions, verifiedAnswerIds) {
        ExamScoringAndSelectionEngine.computeCoverage(questions, verifiedAnswerIds.ifEmpty { null })
    }
    val mainChapters = remember(syllabusChapters) {
        syllabusChapters.filter { it.examType == "JEE_MAIN" }
    }
    val chaptersWithZero = remember(mainChapters, coverage) {
        mainChapters.count { (coverage.byChapterCounts[it.id] ?: 0) == 0 }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AspirraSubTopBar(
                title = "Content & Coverage Matrix",
                subtitle = "Read-only for student accounts",
                onBack = onBack,
            )

            LazyColumn(
                modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Strict Admin Gate Banner
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.warning.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth().testTag("admin_lock_banner"),
                    ) {
                        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = colors.warning, modifier = Modifier.size(20.dp))
                            Column {
                                Text("Admin Write Access Locked", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "Student accounts never receive admin permissions. Importing datasets, publishing AI drafts, and editing blueprints require server-verified Supabase JWT app_metadata.role = 'admin' (enforced via RLS in migrations 003 & 004).",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }

                // Prominent Main 75-Q Mock Readiness Warning / Status
                item {
                    val ready = coverage.isMainFullMockReady
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = (if (ready) colors.success else CoralError).copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, (if (ready) colors.success else CoralError).copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().testTag("admin_main_readiness_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                if (ready) Icons.Rounded.Verified else Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = if (ready) colors.success else CoralError,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    if (ready) "JEE Main Full Mock: READY (75/75)"
                                    else "JEE Main Full Mock: NOT READY (${coverage.mainTotalAvailable}/75 Valid)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (ready) colors.success else CoralError,
                                )
                                Text(
                                    coverage.mainSubjectDeficitSummary(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                )
                                if (!ready) {
                                    Text(
                                        "Shortfall: ${75 - coverage.mainTotalAvailable} unique verified question(s) needed to unlock full 75-Q simulation.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textMuted,
                                    )
                                }
                            }
                        }
                    }
                }

                // Content Kind & Verification Breakdown
                item {
                    AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                        Text("Question Bank Inventory (Honest Counts)", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            InvStat("Original", "${coverage.originalPracticeCount}", colors.success)
                            InvStat("Licensed PYQ", "${coverage.officialPyqCount}", MaterialTheme.colorScheme.primary)
                            InvStat("Unverified", "${coverage.draftOrUnverifiedCount}", colors.warning)
                            InvStat("Flagged/Err", "${coverage.incompleteOrFlaggedCount}", CoralError)
                        }
                    }
                }

                // Per-Subject Section Coverage Bars (JEE Main Paper 1: 20 MCQ + 5 Numerical each)
                item {
                    AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                        Text("JEE Main Paper 1 Blueprint Matrix (75 Qs)", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))
                        coverage.mainSectionCoverages.forEach { sec ->
                            val accent = when (sec.subject) {
                                "PHYSICS" -> PhysicsColor
                                "CHEMISTRY" -> ChemistryColor
                                else -> MathColor
                            }
                            val fmtLabel = if (sec.format == "SINGLE_CORRECT") "Sec A · MCQ" else "Sec B · Numerical"
                            val pct = (sec.available.toFloat() / sec.required.toFloat()).coerceIn(0f, 1f)
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        "${sec.subject.lowercase().replaceFirstChar { it.uppercase() }} · $fmtLabel",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        "${sec.available}/${sec.required}" + if (sec.isReady) " READY" else " (Need ${sec.deficit})",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = if (sec.isReady) colors.success else colors.warning,
                                    )
                                }
                                Spacer(Modifier.height(3.dp))
                                AnimatedProgressBar(progress = pct, fillColor = accent, height = 6.dp)
                            }
                        }
                    }
                }

                // JEE Advanced Format Matrix
                item {
                    AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                        Text("JEE Advanced Format Coverage (${coverage.advCompatibleValid} Valid)", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            InvStat("Single", "${coverage.advFormatCounts["SINGLE_CORRECT"] ?: 0}", PhysicsColor)
                            InvStat("Multiple", "${coverage.advFormatCounts["MULTIPLE_CORRECT"] ?: 0}", MathColor)
                            InvStat("Numerical", "${coverage.advFormatCounts["NUMERICAL"] ?: 0}", ChemistryColor)
                            InvStat("Matching", "${coverage.advFormatCounts["MATCHING"] ?: 0}", MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Paper 1 & Paper 2 full simulations use versioned per-year blueprints (never assumed permanently fixed).",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                        )
                    }
                }

                // Year Coverage (PYQ only)
                item {
                    AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                        Text("Year-Wise PYQ Coverage", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        if (coverage.byYearCounts.isEmpty()) {
                            Text(
                                "0 licensed year-tagged PYQs imported yet. Redistribution permission must be confirmed before importing NTA/IIT paper text.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                            )
                        } else {
                            coverage.byYearCounts.entries.sortedByDescending { it.key }.forEach { (year, count) ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(year, style = MaterialTheme.typography.bodySmall)
                                    Text("$count Qs", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily))
                                }
                            }
                        }
                    }
                }

                // Chapter Coverage Summary
                if (mainChapters.isNotEmpty()) {
                    item {
                        Text(
                            "Chapter Coverage (${mainChapters.size - chaptersWithZero}/${mainChapters.size} JEE Main units covered · $chaptersWithZero empty)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    items(mainChapters.take(30), key = { it.id }) { ch ->
                        val cnt = coverage.byChapterCounts[ch.id] ?: 0
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${ch.subject.take(3)} · ${ch.chapterName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                    Text(ch.unitName, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                                }
                                Text(
                                    "$cnt Q${if (cnt == 1) "" else "s"}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = if (cnt > 0) colors.success else colors.warning,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                // Syllabus Versions & Last Verified Date
                item {
                    Text("Official Syllabus Versions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                items(syllabusVersions, key = { it.id }) { v ->
                    AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 14.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = colors.success, modifier = Modifier.size(18.dp))
                            Text("${v.title} (v${v.versionCode})", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Last verified: ${v.lastVerifiedDate} · ${v.officialSourceUrl}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(4.dp))
                        Text(v.notes, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                    }
                }

                // Versioned Blueprints
                item {
                    Text("Configured Exam Blueprints (${blueprints.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                items(blueprints, key = { it.id }) { bp ->
                    AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 14.dp) {
                        Text(bp.title, style = MaterialTheme.typography.titleSmall)
                        Text("${bp.examType.replace("_", " ")} · Year ${bp.examYear} · Paper ${bp.paperNumber} · ${bp.durationMinutes} min", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(4.dp))
                        Text(bp.description, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                    }
                }

                if (auditLogs.isNotEmpty()) {
                    item { Text("Recent Audit Log", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
                    items(auditLogs.take(20), key = { it.id }) { log ->
                        AspirraCard(modifier = Modifier.fillMaxWidth(), padding = 12.dp) {
                            Text("${log.action} · ${log.targetId}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Text(log.summary, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                        }
                    }
                }

                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun InvStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily), color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = AspirraThemeTokens.colors.textMuted)
    }
}
