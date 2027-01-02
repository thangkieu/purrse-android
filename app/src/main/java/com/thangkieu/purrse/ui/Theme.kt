@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.thangkieu.purrse.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp

// Purrse's warm paper look. The accent is the user's pick in Settings; everything on it is white.
private val Teal = Color(0xFF0F766E)

/** Accents dark enough for white text on top. */
val AccentChoices = listOf(
    "#0F766E" to "Teal", "#1565C0" to "Blue", "#3949AB" to "Indigo", "#6A1B9A" to "Purple",
    "#AD1457" to "Pink", "#C62828" to "Red", "#B45309" to "Amber", "#2E7D32" to "Green", "#37474F" to "Slate",
)

/** Colours for money: red going out, green coming in. */
data class MoneyColors(val out: Color, val into: Color)

val LocalMoneyColors = staticCompositionLocalOf { MoneyColors(Color(0xFFC62828), Color(0xFF2E7D32)) }
val LocalIsDark = staticCompositionLocalOf { false }

private fun mix(a: Color, b: Color, t: Float) = Color(
    red = a.red + (b.red - a.red) * t, green = a.green + (b.green - a.green) * t, blue = a.blue + (b.blue - a.blue) * t, alpha = 1f,
)

private fun lightScheme(accent: Color) = lightColorScheme(
    primary = accent,
    onPrimary = Color.White,
    primaryContainer = accent,
    onPrimaryContainer = Color.White,
    inversePrimary = mix(accent, Color.White, 0.5f),
    secondary = Color(0xFF5E5A52),
    onSecondary = Color.White,
    secondaryContainer = mix(accent, Color.White, 0.84f),
    onSecondaryContainer = mix(accent, Color.Black, 0.45f),
    tertiary = Color(0xFFB4461F),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDBCF),
    onTertiaryContainer = Color(0xFF3A0B00),
    // A light tint of the accent behind everything, with white cards on top (round 6).
    background = mix(accent, Color.White, 0.95f),
    onBackground = Color(0xFF1C1B19),
    surface = mix(accent, Color.White, 0.95f),
    onSurface = Color(0xFF1C1B19),
    surfaceVariant = Color(0xFFE8E4DC),
    onSurfaceVariant = Color(0xFF5E5A52),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = mix(accent, Color.White, 0.95f),
    surfaceContainer = mix(accent, Color.White, 0.91f),
    surfaceContainerHigh = mix(accent, Color.White, 0.88f),
    surfaceContainerHighest = mix(accent, Color.White, 0.85f),
    outline = Color(0xFFBDB7AC),
    outlineVariant = Color(0xFFE3DED5),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

private fun darkScheme(accent: Color) = darkColorScheme(
    primary = mix(accent, Color.White, 0.15f),
    onPrimary = Color.White,
    primaryContainer = accent,
    onPrimaryContainer = Color.White,
    secondary = Color(0xFFCCC5B9),
    onSecondary = Color(0xFF1C1B19),
    secondaryContainer = mix(accent, Color(0xFF161512), 0.55f),
    onSecondaryContainer = Color.White,
    tertiary = Color(0xFFFFB59C),
    tertiaryContainer = Color(0xFF7A2E10),
    onTertiaryContainer = Color(0xFFFFDBCF),
    background = Color(0xFF161512),
    onBackground = Color(0xFFE9E4DA),
    surface = Color(0xFF161512),
    onSurface = Color(0xFFE9E4DA),
    surfaceVariant = Color(0xFF4A463F),
    onSurfaceVariant = Color(0xFFCCC5B9),
    surfaceContainerLowest = Color(0xFF221F1C),
    surfaceContainerLow = Color(0xFF1E1C19),
    surfaceContainer = Color(0xFF282522),
    surfaceContainerHigh = Color(0xFF2F2C28),
    surfaceContainerHighest = Color(0xFF3A3632),
    outline = Color(0xFF959086),
    outlineVariant = Color(0xFF3F3B36),
)

/**
 * Purrse's own sizes, taken from the prototype, in place of Material's defaults: smaller titles,
 * 15 sp body text and 13 sp secondary lines, so the screens look like the design. Lines sit a little apart
 * (about 1.5 times the text size for body text), because Jay found them too close.
 */
private fun ts(size: Int, weight: androidx.compose.ui.text.font.FontWeight, line: Int, spacing: Float = 0f) = androidx.compose.ui.text.TextStyle(
    fontSize = size.sp, fontWeight = weight, lineHeight = line.sp, letterSpacing = spacing.sp,
)

private val W4 = androidx.compose.ui.text.font.FontWeight.Normal
private val W5 = androidx.compose.ui.text.font.FontWeight.Medium
private val W6 = androidx.compose.ui.text.font.FontWeight.SemiBold

val PurrseType = androidx.compose.material3.Typography(
    displaySmall = ts(32, W6, 40),
    headlineLarge = ts(30, W6, 36),
    headlineMedium = ts(28, W6, 34),
    headlineSmall = ts(24, W6, 30),
    titleLarge = ts(20, W6, 28),
    titleMedium = ts(16, W6, 24),
    titleSmall = ts(14, W6, 22),
    bodyLarge = ts(15, W4, 24),
    bodyMedium = ts(14, W4, 22),
    bodySmall = ts(13, W4, 20),
    labelLarge = ts(14, W6, 22),
    labelMedium = ts(12, W5, 18),
    labelSmall = ts(11, W5, 16),
)

/** [theme] is "light", "dark" or "system", and [accent] a hex colour, both from Settings. */
@Composable
fun PurrseTheme(theme: String = "light", accent: String = "#0F766E", content: @Composable () -> Unit) {
    val dark = when (theme) {
        "dark" -> true
        "system" -> isSystemInDarkTheme()
        else -> false
    }
    val a = parseColor(accent)
    val money = if (dark) MoneyColors(Color(0xFFFF8A80), Color(0xFF81C784)) else MoneyColors(Color(0xFFC62828), Color(0xFF2E7D32))
    CompositionLocalProvider(LocalMoneyColors provides money, LocalIsDark provides dark) {
        MaterialExpressiveTheme(
            colorScheme = if (dark) darkScheme(a) else lightScheme(a),
            motionScheme = MotionScheme.expressive(),
            typography = PurrseType,
            content = content,
        )
    }
}

fun parseColor(hex: String): Color = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Teal)

fun Color.toHex(): String {
    val argb = android.graphics.Color.argb((alpha * 255).toInt(), (red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt())
    return String.format("#%06X", 0xFFFFFF and argb)
}
