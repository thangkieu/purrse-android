@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.thangkieu.purrse.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// The prototype's warm paper look: teal for Purrse, coral for spending.
private val Teal = Color(0xFF0F766E)
private val Coral = Color(0xFFB4461F)

private val Light = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCDEBE6),
    onPrimaryContainer = Color(0xFF00201C),
    secondary = Color(0xFF5E5A52),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6E1D7),
    onSecondaryContainer = Color(0xFF1C1B19),
    tertiary = Coral,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDBCF),
    onTertiaryContainer = Color(0xFF3A0B00),
    background = Color(0xFFF7F5F0),
    onBackground = Color(0xFF1C1B19),
    surface = Color(0xFFF7F5F0),
    onSurface = Color(0xFF1C1B19),
    surfaceVariant = Color(0xFFE6E1D7),
    onSurfaceVariant = Color(0xFF5E5A52),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF3F0EA),
    surfaceContainer = Color(0xFFF0ECE4),
    surfaceContainerHigh = Color(0xFFEFEBE3),
    surfaceContainerHighest = Color(0xFFE6E1D7),
    outline = Color(0xFFCFCAC0),
    outlineVariant = Color(0xFFDDD8CE),
    error = Color(0xFFB3261E),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF7FD4C8),
    onPrimary = Color(0xFF003731),
    primaryContainer = Color(0xFF0B5A54),
    onPrimaryContainer = Color(0xFFCDEBE6),
    secondary = Color(0xFFCCC5B9),
    secondaryContainer = Color(0xFF4A463F),
    onSecondaryContainer = Color(0xFFE6E1D7),
    tertiary = Color(0xFFFFB59C),
    tertiaryContainer = Color(0xFF7A2E10),
    onTertiaryContainer = Color(0xFFFFDBCF),
    background = Color(0xFF161512),
    onBackground = Color(0xFFE9E4DA),
    surface = Color(0xFF161512),
    onSurface = Color(0xFFE9E4DA),
    surfaceVariant = Color(0xFF4A463F),
    onSurfaceVariant = Color(0xFFCCC5B9),
    surfaceContainerLowest = Color(0xFF110F0D),
    surfaceContainerLow = Color(0xFF1E1C19),
    surfaceContainer = Color(0xFF22201D),
    surfaceContainerHigh = Color(0xFF2C2A26),
    surfaceContainerHighest = Color(0xFF373430),
    outline = Color(0xFF959086),
    outlineVariant = Color(0xFF4A463F),
)

/** [theme] is "light", "dark" or "system", from Settings. */
@Composable
fun PurrseTheme(theme: String = "light", content: @Composable () -> Unit) {
    val dark = when (theme) {
        "dark" -> true
        "system" -> isSystemInDarkTheme()
        else -> false
    }
    MaterialExpressiveTheme(
        colorScheme = if (dark) Dark else Light,
        motionScheme = MotionScheme.expressive(),
        content = content,
    )
}

fun parseColor(hex: String): Color = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Teal)

fun Color.toHex(): String {
    val argb = android.graphics.Color.argb((alpha * 255).toInt(), (red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt())
    return String.format("#%06X", 0xFFFFFF and argb)
}
