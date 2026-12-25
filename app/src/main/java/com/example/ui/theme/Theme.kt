package com.example.ui.theme

import android.app.Activity
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class AspirraExtendedColors(
    val border: Color,
    val borderSubtle: Color,
    val cardElevated: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val physics: Color,
    val chemistry: Color,
    val math: Color,
    val textMuted: Color,
    val isDark: Boolean,
)

private val DarkExtendedColors = AspirraExtendedColors(
    border = GraphiteBorderDark,
    borderSubtle = Color(0xFF1A263D),
    cardElevated = MidnightNavyHigh,
    success = EmeraldSuccess,
    successContainer = EmeraldTintDark,
    warning = AmberWarning,
    warningContainer = AmberTintDark,
    physics = PhysicsColor,
    chemistry = ChemistryColor,
    math = MathColor,
    textMuted = Slate400,
    isDark = true,
)

private val LightExtendedColors = AspirraExtendedColors(
    border = GraphiteBorderLight,
    borderSubtle = Color(0xFFEDF2F7),
    cardElevated = CrispWhite,
    success = Color(0xFF059669),
    successContainer = EmeraldTintLight,
    warning = Color(0xFFD97706),
    warningContainer = AmberTintLight,
    physics = PhysicsColorLight,
    chemistry = ChemistryColorLight,
    math = MathColorLight,
    textMuted = Slate500,
    isDark = false,
)

val LocalAspirraColors = staticCompositionLocalOf { DarkExtendedColors }
val LocalReducedMotion = staticCompositionLocalOf { false }

private val AspirraDarkColorScheme = darkColorScheme(
    primary = ElectricBlueBright,
    onPrimary = CrispWhite,
    primaryContainer = ElectricBlueTintDark,
    onPrimaryContainer = ElectricBlueSoft,
    secondary = Slate300,
    onSecondary = MidnightNavy,
    secondaryContainer = MidnightNavyHigh,
    onSecondaryContainer = CrispWhite,
    tertiary = ChemistryColor,
    onTertiary = MidnightNavy,
    background = MidnightNavy,
    onBackground = CrispWhite,
    surface = MidnightNavy,
    onSurface = CrispWhite,
    surfaceVariant = MidnightNavyElevated,
    onSurfaceVariant = Slate300,
    surfaceContainerLowest = Color(0xFF070C17),
    surfaceContainerLow = DeepGraphite,
    surfaceContainer = MidnightNavyElevated,
    surfaceContainerHigh = MidnightNavyHigh,
    surfaceContainerHighest = MidnightNavyHighest,
    outline = GraphiteBorderDark,
    outlineVariant = Color(0xFF1A263D),
    error = CoralError,
    onError = CrispWhite,
    errorContainer = CoralTintDark,
    onErrorContainer = Color(0xFFFCA5A5),
)

private val AspirraLightColorScheme = lightColorScheme(
    primary = ElectricBlue,
    onPrimary = CrispWhite,
    primaryContainer = ElectricBlueTintLight,
    onPrimaryContainer = ElectricBlueDark,
    secondary = Slate700,
    onSecondary = CrispWhite,
    secondaryContainer = SurfaceMutedLight,
    onSecondaryContainer = Slate900,
    tertiary = ChemistryColorLight,
    onTertiary = CrispWhite,
    background = SoftCanvasLight,
    onBackground = Slate900,
    surface = SoftCanvasLight,
    onSurface = Slate900,
    surfaceVariant = SurfaceMutedLight,
    onSurfaceVariant = Slate600,
    surfaceContainerLowest = CrispWhite,
    surfaceContainerLow = Color(0xFFFAFBFD),
    surfaceContainer = CrispWhite,
    surfaceContainerHigh = SurfaceMutedLight,
    surfaceContainerHighest = SurfaceHighLight,
    outline = Slate300,
    outlineVariant = GraphiteBorderLight,
    error = CoralError,
    onError = CrispWhite,
    errorContainer = CoralTintLight,
    onErrorContainer = Color(0xFFB91C1C),
)

val AspirraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

enum class ThemePreference(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System"),
}

@Composable
private fun animateScheme(target: ColorScheme, reducedMotion: Boolean): ColorScheme {
    if (reducedMotion) return target
    val spec = tween<Color>(durationMillis = 260)
    val bg by animateColorAsState(target.background, spec, label = "bg")
    val surf by animateColorAsState(target.surface, spec, label = "surf")
    val surfCont by animateColorAsState(target.surfaceContainer, spec, label = "surfCont")
    val onBg by animateColorAsState(target.onBackground, spec, label = "onBg")
    val onSurf by animateColorAsState(target.onSurface, spec, label = "onSurf")
    val primary by animateColorAsState(target.primary, spec, label = "primary")
    val primaryCont by animateColorAsState(target.primaryContainer, spec, label = "primaryCont")
    val outline by animateColorAsState(target.outline, spec, label = "outline")
    return target.copy(
        background = bg,
        surface = surf,
        surfaceContainer = surfCont,
        onBackground = onBg,
        onSurface = onSurf,
        primary = primary,
        primaryContainer = primaryCont,
        outline = outline,
    )
}

@Composable
fun AspirraTheme(
    themePreference: ThemePreference = ThemePreference.DARK,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val systemReducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
    val effectiveReducedMotion = reducedMotion || systemReducedMotion

    val darkTheme = when (themePreference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }
    val rawScheme = if (darkTheme) AspirraDarkColorScheme else AspirraLightColorScheme
    val colorScheme = animateScheme(rawScheme, effectiveReducedMotion)
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalAspirraColors provides extendedColors,
        LocalReducedMotion provides effectiveReducedMotion,
        LocalContentColor provides colorScheme.onBackground,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AspirraTypography,
            shapes = AspirraShapes,
            content = content,
        )
    }
}

object AspirraThemeTokens {
    val colors: AspirraExtendedColors
        @Composable get() = LocalAspirraColors.current
}
