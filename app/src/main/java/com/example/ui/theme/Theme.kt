package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemePreference {
    DARK,
    LIGHT,
    SYSTEM
}

private val FmDarkColorScheme = darkColorScheme(
    primary = PitchEmerald,
    onPrimary = Color(0xFF002116),
    primaryContainer = PitchEmeraldContainer,
    onPrimaryContainer = OnPitchEmeraldContainer,
    secondary = TacticalCyan,
    onSecondary = Color(0xFF002438),
    secondaryContainer = TacticalCyanContainer,
    onSecondaryContainer = OnTacticalCyanContainer,
    tertiary = ModifiedAmber,
    onTertiary = Color(0xFF281800),
    tertiaryContainer = ModifiedAmberContainer,
    onTertiaryContainer = OnModifiedAmberContainer,
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorCrimsonContainer,
    onErrorContainer = OnErrorCrimsonContainer,
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = ObsidianSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant
)

private val FmLightColorScheme = lightColorScheme(
    primary = PitchEmeraldLight,
    onPrimary = Color.White,
    primaryContainer = PitchEmeraldContainerLight,
    onPrimaryContainer = OnPitchEmeraldContainerLight,
    secondary = TacticalCyanLight,
    onSecondary = Color.White,
    secondaryContainer = TacticalCyanContainerLight,
    onSecondaryContainer = OnTacticalCyanContainerLight,
    tertiary = ModifiedAmberLight,
    onTertiary = Color.White,
    tertiaryContainer = ModifiedAmberContainerLight,
    onTertiaryContainer = OnModifiedAmberContainerLight,
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = SlateBgLight,
    onBackground = TextPrimaryLight,
    surface = SlateSurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SlateSurfaceHighLight,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLow = SlateSurfaceLight,
    surfaceContainer = SlateSurfaceHighLight,
    outline = SlateOutlineLight
)

val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun Fm21EditorTheme(
    themePreference: ThemePreference = ThemePreference.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themePreference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) FmDarkColorScheme else FmLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
