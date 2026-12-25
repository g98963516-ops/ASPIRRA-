package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * Globally bundled Inter font assets (400, 500, 600, 700) — Apache/OFL licensed.
 * Zero reliance on downloadable fonts or proprietary Apple SF Pro files.
 */
val InterFontFamily = FontFamily(
    Font(R.font.inter_400, FontWeight.Normal),
    Font(R.font.inter_500, FontWeight.Medium),
    Font(R.font.inter_600, FontWeight.SemiBold),
    Font(R.font.inter_700, FontWeight.Bold),
)

/**
 * Locally bundled Noto Sans Devanagari for crisp Hindi fallback rendering across API 24–37.
 */
val DevanagariFontFamily = FontFamily(
    Font(R.font.noto_devanagari_400, FontWeight.Normal),
    Font(R.font.noto_devanagari_400, FontWeight.Medium),
    Font(R.font.noto_devanagari_600, FontWeight.SemiBold),
    Font(R.font.noto_devanagari_600, FontWeight.Bold),
)

/**
 * Alias retained for existing references; uses Inter with tabular numerals for clean iOS-inspired consistency.
 */
val DisplayFontFamily: FontFamily = InterFontFamily
val BodyFontFamily: FontFamily = InterFontFamily
val MonoFontFamily: FontFamily = InterFontFamily

private val BilingualLocales = LocaleList("en-IN,hi-IN,en-US")

/**
 * Selects bundled Devanagari font family if the text contains Hindi/Devanagari codepoints,
 * otherwise uses bundled Inter.
 */
fun fontFamilyForText(text: String): FontFamily {
    val hasDevanagari = text.any { it in '\u0900'..'\u097F' }
    return if (hasDevanagari) DevanagariFontFamily else InterFontFamily
}

/**
 * Helper to apply tabular numerals (tnum) to numeric readouts, timers, countdowns, and scores.
 */
fun TextStyle.tabular(): TextStyle = this.copy(
    fontFamily = InterFontFamily,
    fontFeatureSettings = "tnum",
)

val AspirraTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.9).sp,
        localeList = BilingualLocales,
    ),
    displayMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.7).sp,
        localeList = BilingualLocales,
    ),
    headlineLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.5).sp,
        localeList = BilingualLocales,
    ),
    headlineMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.35).sp,
        localeList = BilingualLocales,
    ),
    titleLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.25).sp,
        localeList = BilingualLocales,
    ),
    titleMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.15).sp,
        localeList = BilingualLocales,
    ),
    titleSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        letterSpacing = (-0.05).sp,
        localeList = BilingualLocales,
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.05).sp,
        localeList = BilingualLocales,
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.5.sp,
        letterSpacing = 0.sp,
        localeList = BilingualLocales,
    ),
    bodySmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.5.sp,
        letterSpacing = 0.05.sp,
        localeList = BilingualLocales,
    ),
    labelLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp,
        localeList = BilingualLocales,
    ),
    labelMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp,
        localeList = BilingualLocales,
    ),
    labelSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.25.sp,
        localeList = BilingualLocales,
    ),
)
