package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class OqibBerExtendedColors(
    val warning: Color,
    val warningContainer: Color,
    val frostedSurface: Color,
    val borderLine: Color,
    val isDark: Boolean,
)

val LocalExtendedColors = staticCompositionLocalOf {
    OqibBerExtendedColors(
        warning = WarmAmberLight,
        warningContainer = WarmAmberContainerLight,
        frostedSurface = SageSurfaceLight.copy(alpha = 0.90f),
        borderLine = SageLineLight,
        isDark = false,
    )
}

private val LightColorScheme = lightColorScheme(
    primary = ForestAccentLight,
    onPrimary = ForestOnAccentLight,
    primaryContainer = ForestContainerLight,
    onPrimaryContainer = ForestOnContainerLight,
    secondary = SageMuteLight,
    onSecondary = Color.White,
    secondaryContainer = SageSurfaceVariantLight,
    onSecondaryContainer = SageInkLight,
    tertiary = WarmAmberLight,
    onTertiary = Color.White,
    tertiaryContainer = WarmAmberContainerLight,
    onTertiaryContainer = WarmAmberLight,
    background = SageBgLight,
    onBackground = SageInkLight,
    surface = SageSurfaceLight,
    onSurface = SageInkLight,
    surfaceVariant = SageSurfaceVariantLight,
    onSurfaceVariant = SageMuteLight,
    outline = SageLineLight,
    outlineVariant = SageLineLight.copy(alpha = 0.6f),
)

private val DarkColorScheme = darkColorScheme(
    primary = ForestAccentDark,
    onPrimary = ForestOnAccentDark,
    primaryContainer = ForestContainerDark,
    onPrimaryContainer = ForestOnContainerDark,
    secondary = SageMuteDark,
    onSecondary = SageBgDark,
    secondaryContainer = SageSurfaceVariantDark,
    onSecondaryContainer = SageInkDark,
    tertiary = WarmAmberDark,
    onTertiary = SageBgDark,
    tertiaryContainer = WarmAmberContainerDark,
    onTertiaryContainer = WarmAmberDark,
    background = SageBgDark,
    onBackground = SageInkDark,
    surface = SageSurfaceDark,
    onSurface = SageInkDark,
    surfaceVariant = SageSurfaceVariantDark,
    onSurfaceVariant = SageMuteDark,
    outline = SageLineDark,
    outlineVariant = SageLineDark.copy(alpha = 0.6f),
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
)

@Composable
fun OqibBerTheme(
    themePreference: Int = 0, // 0 = System, 1 = Light, 2 = Dark
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themePreference) {
        1 -> false
        2 -> true
        else -> systemDark
    }

    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
    val extendedColors = if (useDark) {
        OqibBerExtendedColors(
            warning = WarmAmberDark,
            warningContainer = WarmAmberContainerDark,
            frostedSurface = SageSurfaceDark.copy(alpha = 0.88f),
            borderLine = SageLineDark,
            isDark = true,
        )
    } else {
        OqibBerExtendedColors(
            warning = WarmAmberLight,
            warningContainer = WarmAmberContainerLight,
            frostedSurface = SageSurfaceLight.copy(alpha = 0.90f),
            borderLine = SageLineLight,
            isDark = false,
        )
    }

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
