package com.cursorcontrol.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Ink = Color(0xFF111111)
private val Paper = Color(0xFFF7F4EF)
private val Accent = Color(0xFF2F6FED)
private val Mist = Color(0xFFE8E2D8)

private val LightColors = lightColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    secondary = Ink,
    onSecondary = Color.White,
    background = Paper,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Mist,
    onSurfaceVariant = Color(0xFF4A463F),
    error = Color(0xFFB3261E),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8AB4FF),
    onPrimary = Color(0xFF002D6F),
    secondary = Color(0xFFE8E2D8),
    onSecondary = Color(0xFF1C1B19),
    background = Color(0xFF121212),
    onBackground = Color(0xFFF2EFEA),
    surface = Color(0xFF1C1C1C),
    onSurface = Color(0xFFF2EFEA),
    surfaceVariant = Color(0xFF2A2A2A),
    onSurfaceVariant = Color(0xFFC9C3B8),
    error = Color(0xFFFFB4AB),
)

@Composable
fun CursorControlTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
