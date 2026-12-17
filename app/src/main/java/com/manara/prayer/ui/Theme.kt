package com.manara.prayer.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF0E5A46),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCDEBDD),
    onPrimaryContainer = Color(0xFF052E22),
    secondary = Color(0xFF8A6D1F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF5E7B8),
    onSecondaryContainer = Color(0xFF2B2000),
    background = Color(0xFFF8F7F1),
    onBackground = Color(0xFF1B1C1A),
    surface = Color(0xFFFFFDF7),
    onSurface = Color(0xFF1B1C1A),
    surfaceVariant = Color(0xFFE7E5DC),
    onSurfaceVariant = Color(0xFF494942),
    outline = Color(0xFF7A7A70),
    error = Color(0xFFB3261E)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8FD9BC),
    onPrimary = Color(0xFF00382A),
    primaryContainer = Color(0xFF135240),
    onPrimaryContainer = Color(0xFFB2F1D6),
    secondary = Color(0xFFE2C46B),
    onSecondary = Color(0xFF3B2F00),
    secondaryContainer = Color(0xFF554400),
    onSecondaryContainer = Color(0xFFFFE08B),
    background = Color(0xFF111512),
    onBackground = Color(0xFFE3E3DC),
    surface = Color(0xFF171C18),
    onSurface = Color(0xFFE3E3DC),
    surfaceVariant = Color(0xFF3F4943),
    onSurfaceVariant = Color(0xFFC0C9C2),
    outline = Color(0xFF8A938C),
    error = Color(0xFFF2B8B5)
)

@Composable
fun ManaraTheme(darkMode: String, content: @Composable () -> Unit) {
    val dark = when (darkMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
}
