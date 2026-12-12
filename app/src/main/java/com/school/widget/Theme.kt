package com.school.widget

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF5A67),
    onPrimary = Color(0xFF3A0008),
    primaryContainer = Color(0xFF4A1A26),
    onPrimaryContainer = Color(0xFFFFD9DC),
    secondary = Color(0xFF9FB0FF),
    onSecondary = Color(0xFF111A4D),
    background = Color(0xFF0D0F17),
    onBackground = Color(0xFFECEFF7),
    surface = Color(0xFF171B27),
    onSurface = Color(0xFFECEFF7),
    surfaceVariant = Color(0xFF212737),
    onSurfaceVariant = Color(0xFFA2ABC0),
    outline = Color(0xFF3A4156)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFFE5243B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDADD),
    onPrimaryContainer = Color(0xFF410008),
    secondary = Color(0xFF3F51B5),
    onSecondary = Color.White,
    background = Color(0xFFF3F4FA),
    onBackground = Color(0xFF14171F),
    surface = Color.White,
    onSurface = Color(0xFF14171F),
    surfaceVariant = Color(0xFFE6E9F3),
    onSurfaceVariant = Color(0xFF586177),
    outline = Color(0xFFB8BFD1)
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}
