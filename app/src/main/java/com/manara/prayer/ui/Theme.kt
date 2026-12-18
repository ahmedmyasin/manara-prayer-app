package com.manara.prayer.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.manara.prayer.R

val ManaraHeroTop = Color(0xFF125C47)
val ManaraHeroBottom = Color(0xFF04261D)
val ManaraHeroOn = Color(0xFFF2FFF9)
val ManaraGold = Color(0xFFE9C46A)

val ManaraFont = FontFamily(
    Font(R.font.tajawal_regular, FontWeight.Normal),
    Font(R.font.tajawal_medium, FontWeight.Medium),
    Font(R.font.tajawal_bold, FontWeight.Bold)
)

private fun manaraTypography(): Typography {
    val base = Typography()
    return base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = ManaraFont),
        displayMedium = base.displayMedium.copy(fontFamily = ManaraFont),
        displaySmall = base.displaySmall.copy(fontFamily = ManaraFont),
        headlineLarge = base.headlineLarge.copy(fontFamily = ManaraFont),
        headlineMedium = base.headlineMedium.copy(fontFamily = ManaraFont),
        headlineSmall = base.headlineSmall.copy(fontFamily = ManaraFont),
        titleLarge = base.titleLarge.copy(fontFamily = ManaraFont),
        titleMedium = base.titleMedium.copy(fontFamily = ManaraFont),
        titleSmall = base.titleSmall.copy(fontFamily = ManaraFont),
        bodyLarge = base.bodyLarge.copy(fontFamily = ManaraFont),
        bodyMedium = base.bodyMedium.copy(fontFamily = ManaraFont),
        bodySmall = base.bodySmall.copy(fontFamily = ManaraFont),
        labelLarge = base.labelLarge.copy(fontFamily = ManaraFont),
        labelMedium = base.labelMedium.copy(fontFamily = ManaraFont),
        labelSmall = base.labelSmall.copy(fontFamily = ManaraFont)
    )
}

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
    surfaceVariant = Color(0xFFE1E8DF),
    onSurfaceVariant = Color(0xFF44514A),
    surfaceDim = Color(0xFFDCE5DA),
    surfaceBright = Color(0xFFFFFBF5),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F8F2),
    surfaceContainer = Color(0xFFF1F4ED),
    surfaceContainerHigh = Color(0xFFEBF0E8),
    surfaceContainerHighest = Color(0xFFE5EBE3),
    outline = Color(0xFF717B72),
    outlineVariant = Color(0xFFC5CFC4),
    error = Color(0xFFB3261E)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8FD9BC),
    onPrimary = Color(0xFF00382A),
    primaryContainer = Color(0xFF135240),
    onPrimaryContainer = Color(0xFFB2F1D6),
    secondary = Color(0xFFE7C06A),
    onSecondary = Color(0xFF3B2F00),
    secondaryContainer = Color(0xFF554400),
    onSecondaryContainer = Color(0xFFFFE08B),
    background = Color(0xFF0B1411),
    onBackground = Color(0xFFE3E7E1),
    surface = Color(0xFF0E1915),
    onSurface = Color(0xFFE3E7E1),
    surfaceVariant = Color(0xFF24382F),
    onSurfaceVariant = Color(0xFFB9CCC1),
    surfaceDim = Color(0xFF0B1411),
    surfaceBright = Color(0xFF1E2F28),
    surfaceContainerLowest = Color(0xFF081010),
    surfaceContainerLow = Color(0xFF101C17),
    surfaceContainer = Color(0xFF14221C),
    surfaceContainerHigh = Color(0xFF1A2A23),
    surfaceContainerHighest = Color(0xFF21352D),
    outline = Color(0xFF83968B),
    outlineVariant = Color(0xFF2C4439),
    error = Color(0xFFF2B8B5)
)

@Composable
fun ManaraTheme(darkMode: String, content: @Composable () -> Unit) {
    val dark = when (darkMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = manaraTypography(),
        content = content
    )
}
