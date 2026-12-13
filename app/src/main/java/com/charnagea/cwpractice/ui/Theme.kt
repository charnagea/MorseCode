package com.charnagea.cwpractice.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Amber = Color(0xFFFFB300)
private val AmberDark = Color(0xFF8A5A00)

private val DarkColors = darkColorScheme(
    primary = Amber,
    onPrimary = Color(0xFF2A1A00),
    primaryContainer = Color(0xFF4A3300),
    onPrimaryContainer = Color(0xFFFFDDA6),
    secondary = Color(0xFF7FD4C1),
    background = Color(0xFF101418),
    onBackground = Color(0xFFE2E2E6),
    surface = Color(0xFF101418),
    onSurface = Color(0xFFE2E2E6),
    surfaceVariant = Color(0xFF262B31),
    onSurfaceVariant = Color(0xFFB9C0C8),
    surfaceContainer = Color(0xFF1A1F24),
    surfaceContainerHigh = Color(0xFF22272D),
)

private val LightColors = lightColorScheme(
    primary = AmberDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDDA6),
    onPrimaryContainer = Color(0xFF2A1A00),
    secondary = Color(0xFF006B5B),
    surfaceVariant = Color(0xFFE6E2DA),
)

val CorrectGreen = Color(0xFF43A047)

@Composable
fun CwTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}
