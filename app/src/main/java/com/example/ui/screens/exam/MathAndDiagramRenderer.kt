package com.example.ui.screens.exam

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.AspirraThemeTokens
import com.example.ui.theme.ChemistryColor
import com.example.ui.theme.CoralError
import com.example.ui.theme.MathColor
import com.example.ui.theme.PhysicsColor
import kotlin.math.cos
import kotlin.math.sin

/**
 * Sanitizes untrusted HTML tags / scripts from imported question text and converts
 * common LaTeX / chemistry math tokens into clean Unicode + superscript/subscript AnnotatedString.
 */
fun formatMathRichText(raw: String): AnnotatedString {
    val sanitized = raw
        .replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
        .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("<[^>]+>"), "")
        .replace("&nbsp;", " ")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&amp;", "&")
        .replace("\\frac{", "(")
        .replace("}{", ")/(")
        .replace("\\sqrt{", "√(")
        .replace("\\pi", "π")
        .replace("\\theta", "θ")
        .replace("\\alpha", "α")
        .replace("\\beta", "β")
        .replace("\\gamma", "γ")
        .replace("\\Delta", "Δ")
        .replace("\\delta", "δ")
        .replace("\\mu", "μ")
        .replace("\\Omega", "Ω")
        .replace("\\lambda", "λ")
        .replace("\\sigma", "σ")
        .replace("\\infty", "∞")
        .replace("\\int", "∫")
        .replace("\\sum", "∑")
        .replace("\\Rightarrow", "⇒")
        .replace("\\rightarrow", "→")
        .replace("\\to", "→")
        .replace("\\le", "≤")
        .replace("\\ge", "≥")
        .replace("\\neq", "≠")
        .replace("\\times", "×")
        .replace("\\cdot", "·")
        .replace("\\pm", "±")
        .replace("}", ")")
        .replace(Regex("\\(\\(([^()]+)\\)\\)"), "($1)")
        .trim()

    return buildAnnotatedString {
        var i = 0
        while (i < sanitized.length) {
            val ch = sanitized[i]
            when {
                // Bold **text**
                ch == '*' && i + 1 < sanitized.length && sanitized[i + 1] == '*' -> {
                    val end = sanitized.indexOf("**", i + 2)
                    if (end > i + 2) {
                        val content = sanitized.substring(i + 2, end)
                        val start = length
                        append(content)
                        addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, length)
                        i = end + 2
                    } else {
                        append(ch); i++
                    }
                }
                // Superscript ^{...} or ^token
                ch == '^' && i + 1 < sanitized.length -> {
                    val (token, nextIdx) = readScriptToken(sanitized, i + 1)
                    val start = length
                    append(token)
                    addStyle(
                        SpanStyle(
                            baselineShift = BaselineShift.Superscript,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        start,
                        length,
                    )
                    i = nextIdx
                }
                // Subscript _{...} or _digit/_short (avoid breaking snake_case like word_word inside normal identifiers unless short math token)
                ch == '_' && i + 1 < sanitized.length && sanitized[i + 1] in "0123456789kcemno01({+-r" -> {
                    val (token, nextIdx) = readScriptToken(sanitized, i + 1)
                    if (token.length <= 4) {
                        val start = length
                        append(token)
                        addStyle(
                            SpanStyle(
                                baselineShift = BaselineShift.Subscript,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            start,
                            length,
                        )
                        i = nextIdx
                    } else {
                        append(ch); i++
                    }
                }
                else -> {
                    append(ch)
                    i++
                }
            }
        }
    }
}

private fun readScriptToken(s: String, start: Int): Pair<String, Int> {
    if (s[start] == '{' || s[start] == '(') {
        val close = if (s[start] == '{') '}' else ')'
        val end = s.indexOf(close, start + 1)
        if (end > start + 1) return s.substring(start + 1, end) to (end + 1)
    }
    var j = start
    while (j < s.length && (s[j].isLetterOrDigit() || s[j] in "+-−°")) {
        j++
        if (j - start >= 3) break
    }
    return s.substring(start, j.coerceAtLeast(start + 1)) to j.coerceAtLeast(start + 1)
}

/**
 * Guaranteed-visible rich question stem renderer supporting:
 * - Explicit high-contrast text color (never falls back to invisible black on dark navy)
 * - Superscripts, subscripts, equations, chemical symbols
 * - Markdown pipe tables (`| A | B |`) rendered cleanly
 * - Honest content-error fallback if question text is missing
 */
@Composable
fun QuestionStatementView(
    statement: String,
    questionId: String,
    style: TextStyle,
    textColor: Color = MaterialTheme.colorScheme.onBackground,
    onMissingContent: (() -> Unit)? = null,
) {
    val clean = statement.trim()
    if (clean.isEmpty()) {
        onMissingContent?.invoke()
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = CoralError.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, CoralError.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Rounded.ErrorOutline, contentDescription = "Content missing", tint = CoralError)
                Column {
                    Text(
                        "Question content unavailable",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = CoralError,
                    )
                    Text(
                        "Question ID '$questionId' is missing its statement and has been flagged for admin review.",
                        style = MaterialTheme.typography.bodySmall,
                        color = textColor,
                    )
                }
            }
        }
        return
    }

    val lines = remember(clean) { clean.split("\n") }
    val hasTable = remember(lines) { lines.any { it.trim().startsWith("|") && it.trim().endsWith("|") } }

    if (!hasTable) {
        val formatted = remember(clean) { formatMathRichText(clean) }
        Text(
            text = formatted,
            style = style.copy(color = textColor),
            color = textColor,
            modifier = Modifier.fillMaxWidth(),
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            var idx = 0
            while (idx < lines.size) {
                val line = lines[idx].trim()
                if (line.startsWith("|") && line.endsWith("|")) {
                    val tableRows = mutableListOf<List<String>>()
                    while (idx < lines.size && lines[idx].trim().startsWith("|") && lines[idx].trim().endsWith("|")) {
                        val rowText = lines[idx].trim().removePrefix("|").removeSuffix("|")
                        val cells = rowText.split("|").map { it.trim() }
                        if (!cells.all { it.matches(Regex("^-+$")) }) {
                            tableRows.add(cells)
                        }
                        idx++
                    }
                    if (tableRows.isNotEmpty()) {
                        RichTableCard(rows = tableRows, textColor = textColor)
                    }
                } else {
                    if (line.isNotEmpty()) {
                        Text(
                            text = formatMathRichText(line),
                            style = style.copy(color = textColor),
                            color = textColor,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    idx++
                }
            }
        }
    }
}

@Composable
private fun RichTableCard(rows: List<List<String>>, textColor: Color) {
    val colors = AspirraThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(8.dp)) {
            rows.forEachIndexed { rIdx, cols ->
                Row(
                    modifier = Modifier
                        .background(
                            if (rIdx == 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent,
                            RoundedCornerShape(6.dp),
                        )
                        .padding(vertical = 6.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    cols.forEach { cell ->
                        Text(
                            text = formatMathRichText(cell),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (rIdx == 0) FontWeight.Bold else FontWeight.Normal,
                                color = textColor,
                            ),
                            color = textColor,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Renders verified question diagrams from either:
 * 1. Built-in crisp vector Canvas diagrams (works offline, theme-aware, zero blur!)
 * 2. Verified `https://` image URL loaded safely via Coil AsyncImage
 */
@Composable
fun QuestionDiagramView(
    diagramVectorKey: String,
    diagramImageUrl: String,
    diagramHint: String,
    modifier: Modifier = Modifier,
) {
    val colors = AspirraThemeTokens.colors
    val hasVector = diagramVectorKey.isNotBlank()
    val hasUrl = diagramImageUrl.startsWith("https://")
    if (!hasVector && !hasUrl && diagramHint.isBlank()) return

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (hasVector) {
                BuiltInVectorDiagram(diagramVectorKey)
            } else if (hasUrl) {
                AsyncImage(
                    model = diagramImageUrl,
                    contentDescription = diagramHint.ifBlank { "Question diagram" },
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(170.dp),
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.BrokenImage, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
                    Text(
                        "Diagram reference: $diagramHint",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                    )
                }
            }
            if ((hasVector || hasUrl) && diagramHint.isNotBlank()) {
                Text(
                    diagramHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
            }
        }
    }
}

@Composable
private fun BuiltInVectorDiagram(key: String) {
    val ink = MaterialTheme.colorScheme.onBackground
    val muted = AspirraThemeTokens.colors.textMuted

    when (key) {
        "projectile_45" -> Canvas(modifier = Modifier.fillMaxWidth().height(130.dp)) {
            val w = size.width; val h = size.height
            val baseY = h - 18.dp.toPx()
            val startX = 28.dp.toPx()
            val endX = w - 28.dp.toPx()
            drawLine(muted, Offset(startX, baseY), Offset(endX, baseY), strokeWidth = 2.dp.toPx())
            val path = Path().apply {
                moveTo(startX, baseY)
                quadraticTo((startX + endX) / 2f, 10.dp.toPx(), endX - 18.dp.toPx(), baseY)
            }
            drawPath(path, color = PhysicsColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
            // Height dashed marker
            val midX = (startX + endX - 18.dp.toPx()) / 2f
            val peakY = (baseY + 10.dp.toPx()) / 2f
            drawLine(
                color = muted,
                start = Offset(midX, baseY),
                end = Offset(midX, peakY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
            )
            // Velocity arrow at 45°
            drawLine(CoralError, Offset(startX, baseY), Offset(startX + 42.dp.toPx(), baseY - 42.dp.toPx()), strokeWidth = 3.dp.toPx())
            drawCircle(PhysicsColor, radius = 5.dp.toPx(), center = Offset(startX, baseY))
            drawCircle(PhysicsColor, radius = 5.dp.toPx(), center = Offset(midX, peakY))
        }

        "block_friction" -> Canvas(modifier = Modifier.fillMaxWidth().height(100.dp)) {
            val w = size.width; val h = size.height
            val floorY = h - 22.dp.toPx()
            drawLine(muted, Offset(24.dp.toPx(), floorY), Offset(w - 24.dp.toPx(), floorY), strokeWidth = 2.dp.toPx())
            val bx = w / 2f - 42.dp.toPx(); val bw = 84.dp.toPx(); val bh = 44.dp.toPx()
            drawRect(PhysicsColor.copy(alpha = 0.25f), Offset(bx, floorY - bh), Size(bw, bh))
            drawRect(PhysicsColor, Offset(bx, floorY - bh), Size(bw, bh), style = Stroke(2.5.dp.toPx()))
            // Applied force F right
            drawLine(ChemistryColor, Offset(bx + bw, floorY - bh / 2f), Offset(bx + bw + 56.dp.toPx(), floorY - bh / 2f), strokeWidth = 3.5.dp.toPx())
            // Friction force f_k left
            drawLine(CoralError, Offset(bx, floorY - 6.dp.toPx()), Offset(bx - 42.dp.toPx(), floorY - 6.dp.toPx()), strokeWidth = 3.dp.toPx())
        }

        "series_cap_6_3" -> Canvas(modifier = Modifier.fillMaxWidth().height(105.dp)) {
            val w = size.width; val midY = size.height / 2f
            val x0 = 32.dp.toPx(); val xEnd = w - 32.dp.toPx()
            val c1 = w * 0.36f; val c2 = w * 0.64f
            // Wires
            drawLine(ink, Offset(x0, midY), Offset(c1 - 6.dp.toPx(), midY), strokeWidth = 2.5.dp.toPx())
            drawLine(ink, Offset(c1 + 6.dp.toPx(), midY), Offset(c2 - 6.dp.toPx(), midY), strokeWidth = 2.5.dp.toPx())
            drawLine(ink, Offset(c2 + 6.dp.toPx(), midY), Offset(xEnd, midY), strokeWidth = 2.5.dp.toPx())
            // Capacitor plates
            listOf(c1, c2).forEach { cx ->
                drawLine(PhysicsColor, Offset(cx - 6.dp.toPx(), midY - 22.dp.toPx()), Offset(cx - 6.dp.toPx(), midY + 22.dp.toPx()), strokeWidth = 4.dp.toPx())
                drawLine(PhysicsColor, Offset(cx + 6.dp.toPx(), midY - 22.dp.toPx()), Offset(cx + 6.dp.toPx(), midY + 22.dp.toPx()), strokeWidth = 4.dp.toPx())
            }
            // End terminals
            drawCircle(ChemistryColor, 5.dp.toPx(), Offset(x0, midY))
            drawCircle(CoralError, 5.dp.toPx(), Offset(xEnd, midY))
        }

        "parallel_resistors" -> Canvas(modifier = Modifier.fillMaxWidth().height(115.dp)) {
            val w = size.width; val h = size.height
            val leftX = w * 0.25f; val rightX = w * 0.75f
            val ys = listOf(h * 0.2f, h * 0.5f, h * 0.8f)
            drawLine(ink, Offset(24.dp.toPx(), h * 0.5f), Offset(leftX, h * 0.5f), strokeWidth = 2.5.dp.toPx())
            drawLine(ink, Offset(rightX, h * 0.5f), Offset(w - 24.dp.toPx(), h * 0.5f), strokeWidth = 2.5.dp.toPx())
            drawLine(ink, Offset(leftX, ys.first()), Offset(leftX, ys.last()), strokeWidth = 2.5.dp.toPx())
            drawLine(ink, Offset(rightX, ys.first()), Offset(rightX, ys.last()), strokeWidth = 2.5.dp.toPx())
            ys.forEach { y ->
                val rw = (rightX - leftX) * 0.45f
                val rx = (leftX + rightX - rw) / 2f
                drawLine(ink, Offset(leftX, y), Offset(rx, y), strokeWidth = 2.dp.toPx())
                drawRect(PhysicsColor.copy(alpha = 0.25f), Offset(rx, y - 9.dp.toPx()), Size(rw, 18.dp.toPx()))
                drawRect(PhysicsColor, Offset(rx, y - 9.dp.toPx()), Size(rw, 18.dp.toPx()), style = Stroke(2.dp.toPx()))
                drawLine(ink, Offset(rx + rw, y), Offset(rightX, y), strokeWidth = 2.dp.toPx())
            }
        }

        "convex_lens" -> Canvas(modifier = Modifier.fillMaxWidth().height(115.dp)) {
            val w = size.width; val midY = size.height / 2f; val cx = w / 2f
            drawLine(muted, Offset(20.dp.toPx(), midY), Offset(w - 20.dp.toPx(), midY), strokeWidth = 1.5.dp.toPx())
            val lensPath = Path().apply {
                moveTo(cx, 12.dp.toPx())
                quadraticTo(cx + 16.dp.toPx(), midY, cx, size.height - 12.dp.toPx())
                quadraticTo(cx - 16.dp.toPx(), midY, cx, 12.dp.toPx())
            }
            drawPath(lensPath, PhysicsColor.copy(alpha = 0.25f))
            drawPath(lensPath, PhysicsColor, style = Stroke(2.5.dp.toPx()))
            // Object arrow
            val objX = cx - 72.dp.toPx()
            drawLine(CoralError, Offset(objX, midY), Offset(objX, midY - 28.dp.toPx()), strokeWidth = 3.dp.toPx())
            // Focus dots
            drawCircle(ChemistryColor, 3.5.dp.toPx(), Offset(cx - 48.dp.toPx(), midY))
            drawCircle(ChemistryColor, 3.5.dp.toPx(), Offset(cx + 48.dp.toPx(), midY))
        }

        "bf3_planar" -> Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
            val cx = size.width / 2f; val cy = size.height / 2f; val r = 42.dp.toPx()
            val angles = listOf(-90.0, 30.0, 150.0)
            angles.forEach { deg ->
                val rad = Math.toRadians(deg)
                val end = Offset(cx + (r * cos(rad)).toFloat(), cy + (r * sin(rad)).toFloat())
                drawLine(ink, Offset(cx, cy), end, strokeWidth = 3.dp.toPx())
                drawCircle(ChemistryColor, 12.dp.toPx(), end)
            }
            drawCircle(MathColor, 14.dp.toPx(), Offset(cx, cy))
        }

        "circle_coord" -> Canvas(modifier = Modifier.fillMaxWidth().height(130.dp)) {
            val cx = size.width / 2f; val cy = size.height / 2f; val r = 42.dp.toPx()
            drawLine(muted, Offset(24.dp.toPx(), cy - 16.dp.toPx()), Offset(size.width - 24.dp.toPx(), cy - 16.dp.toPx()), strokeWidth = 1.5.dp.toPx())
            drawLine(muted, Offset(cx - 18.dp.toPx(), 10.dp.toPx()), Offset(cx - 18.dp.toPx(), size.height - 10.dp.toPx()), strokeWidth = 1.5.dp.toPx())
            drawCircle(MathColor.copy(alpha = 0.14f), r, Offset(cx, cy))
            drawCircle(MathColor, r, Offset(cx, cy), style = Stroke(2.5.dp.toPx()))
            drawLine(PhysicsColor, Offset(cx, cy), Offset(cx + r, cy), strokeWidth = 2.5.dp.toPx())
            drawCircle(CoralError, 4.dp.toPx(), Offset(cx, cy))
        }
    }
}
