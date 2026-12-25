package com.example.ui.motion

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay

object AspirraMotion {
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val StandardEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    val SnappySpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    val GentleSpring = spring<Float>(
        dampingRatio = 0.80f,
        stiffness = Spring.StiffnessLow,
    )

    val ScreenSpring = spring<androidx.compose.ui.unit.IntOffset>(
        dampingRatio = 0.86f,
        stiffness = 380f,
    )

    val PageTurnSpring = spring<Float>(
        dampingRatio = 0.82f,
        stiffness = 320f,
    )

    val PressSpring = spring<Float>(
        dampingRatio = 0.65f,
        stiffness = Spring.StiffnessMedium,
    )

    const val ScreenDuration = 280
    const val CardStaggerDelay = 40L
}

/**
 * Tactile press-scale micro-interaction respecting Android reduced-motion settings.
 */
fun Modifier.aspirraPressEffect(pressed: Boolean): Modifier = composed {
    val reduced = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) 0.968f else 1f,
        animationSpec = AspirraMotion.PressSpring,
        label = "pressScale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (pressed && !reduced) 0.92f else 1f,
        animationSpec = tween(120),
        label = "pressAlpha",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
        this.alpha = alpha
    }
}

/**
 * Lightweight page-turn transform for HorizontalPager items without expensive 3D blur passes.
 */
fun Modifier.notebookPageTurnEffect(pageOffset: Float, reducedMotion: Boolean): Modifier = this.graphicsLayer {
    if (reducedMotion) return@graphicsLayer
    val clamped = pageOffset.coerceIn(-1f, 1f)
    val absOff = kotlin.math.abs(clamped)
    val scale = 1f - (absOff * 0.055f)
    scaleX = scale
    scaleY = scale
    alpha = (1f - absOff * 0.28f).coerceIn(0.65f, 1f)
    rotationY = clamped * -9f
    cameraDistance = 14f * density
    translationX = clamped * size.width * 0.04f
}

/**
 * Smooth entrance reveal staggered by index, respecting reduced-motion preferences.
 */
@Composable
fun AspirraEntrance(
    index: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reduced = LocalReducedMotion.current
    var visible by remember { mutableStateOf(reduced) }
    LaunchedEffect(reduced) {
        if (!reduced) {
            delay((index.coerceAtMost(8)) * AspirraMotion.CardStaggerDelay)
            visible = true
        }
    }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (reduced) {
            fadeIn(tween(1))
        } else {
            fadeIn(tween(240, easing = AspirraMotion.EmphasizedDecelerate)) +
                slideInVertically(
                    animationSpec = tween(280, easing = AspirraMotion.EmphasizedDecelerate),
                    initialOffsetY = { (it * 0.10f).toInt().coerceAtMost(44) },
                )
        },
        exit = fadeOut(tween(150)),
    ) {
        content()
    }
}

/**
 * Animated circular progress ring built with lightweight Compose Canvas.
 */
@Composable
fun AnimatedProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 88.dp,
    strokeWidth: Dp = 8.dp,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    indicatorColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable () -> Unit = {},
) {
    val reduced = LocalReducedMotion.current
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = if (reduced) tween(1) else tween(700, easing = AspirraMotion.EmphasizedDecelerate),
        label = "ringProgress",
    )
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            if (animatedProgress > 0.005f) {
                drawArc(
                    color = indicatorColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }
        content()
    }
}

/**
 * Smooth animated horizontal progress bar.
 */
@Composable
fun AnimatedProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 7.dp,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    fillColor: Color = MaterialTheme.colorScheme.primary,
) {
    val reduced = LocalReducedMotion.current
    val clamped = progress.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = clamped,
        animationSpec = if (reduced) tween(1) else tween(550, easing = AspirraMotion.EmphasizedDecelerate),
        label = "barProgress",
    )
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50)),
    ) {
        drawRect(color = trackColor)
        val fillWidth = size.width * animated
        if (fillWidth > 0f) {
            drawRoundRect(
                color = fillColor,
                size = Size(fillWidth, size.height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f),
            )
        }
    }
}

/**
 * Refined loading shimmer skeleton.
 */
@Composable
fun ShimmerSkeleton(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
) {
    val reduced = LocalReducedMotion.current
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlight = MaterialTheme.colorScheme.surfaceContainerHighest
    if (reduced) {
        Box(modifier = modifier.clip(RoundedCornerShape(cornerRadius)).background(base))
        return
    }
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translate by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerOffset",
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    colors = listOf(base, highlight, base),
                    start = Offset(translate, 0f),
                    end = Offset(translate + 260f, 120f),
                ),
            ),
    )
}

/**
 * Drawn checkmark animation for completed states.
 */
@Composable
fun AnimatedSuccessCheck(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
) {
    val reduced = LocalReducedMotion.current
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(reduced) {
        if (!reduced) {
            progress.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
        }
    }
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val p = progress.value
        val path = Path().apply {
            val sx = w * 0.22f
            val sy = h * 0.52f
            val mx = w * 0.43f
            val my = h * 0.72f
            val ex = w * 0.78f
            val ey = h * 0.30f
            moveTo(sx, sy)
            if (p <= 0.45f) {
                val t = (p / 0.45f).coerceIn(0f, 1f)
                lineTo(sx + (mx - sx) * t, sy + (my - sy) * t)
            } else {
                lineTo(mx, my)
                val t = ((p - 0.45f) / 0.55f).coerceIn(0f, 1f)
                lineTo(mx + (ex - mx) * t, my + (ey - my) * t)
            }
        }
        drawPath(path = path, color = color, style = stroke)
    }
}

/**
 * Subtle hover/press wrapper for cards requiring tactile responsiveness.
 */
fun Modifier.subtleTapScale(onTap: (() -> Unit)? = null): Modifier = composed {
    if (onTap == null) return@composed this
    var pressed by remember { mutableStateOf(false) }
    this
        .aspirraPressEffect(pressed)
        .pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    pressed = true
                    tryAwaitRelease()
                    pressed = false
                },
                onTap = { onTap() },
            )
        }
}
