package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val EmbyDarkColorScheme = darkColorScheme(
    primary = EmbyEmerald,
    onPrimary = ObsidianBackground,
    primaryContainer = EmbyEmeraldContainer,
    onPrimaryContainer = EmbyEmerald,
    secondary = EmbySapphire,
    onSecondary = ObsidianBackground,
    secondaryContainer = EmbySapphireContainer,
    onSecondaryContainer = EmbySapphire,
    tertiary = DolbyViolet,
    onTertiary = ObsidianBackground,
    background = ObsidianBackground,
    onBackground = CinemaTextPrimary,
    surface = ObsidianSurface,
    onSurface = CinemaTextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = CinemaTextSecondary,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = ErrorCoral,
    onError = ObsidianBackground,
    errorContainer = ErrorCoralContainer,
    onErrorContainer = ErrorCoral,
)

private val EmbyLightColorScheme = lightColorScheme(
    primary = LightEmeraldPrimary,
    onPrimary = LightSurface,
    primaryContainer = LightEmeraldContainer,
    onPrimaryContainer = LightEmeraldPrimary,
    secondary = LightSapphireSecondary,
    onSecondary = LightSurface,
    secondaryContainer = LightSapphireContainer,
    onSecondaryContainer = LightSapphireSecondary,
    tertiary = DolbyViolet,
    onTertiary = LightSurface,
    background = LightCanvas,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightCanvas,
    surfaceContainer = LightSurfaceElevated,
    surfaceContainerHigh = LightSurfaceHighest,
    surfaceContainerHighest = LightSurfaceHighest,
    outline = LightOutline,
    outlineVariant = LightSurfaceHighest,
    error = ErrorCoral,
    onError = LightSurface,
)

val EmbyFlowShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

@Composable
fun EmbyFlowTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) EmbyDarkColorScheme else EmbyLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = EmbyFlowTypography,
        shapes = EmbyFlowShapes,
        content = content
    )
}
