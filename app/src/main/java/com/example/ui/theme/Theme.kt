package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ObsidianColorScheme = darkColorScheme(
    primary = PureWhite,
    onPrimary = PureBlack,
    primaryContainer = ObsidianSurfaceHigh,
    onPrimaryContainer = InkPrimary,
    secondary = SignalEmerald,
    onSecondary = PureBlack,
    secondaryContainer = SignalEmeraldDim,
    onSecondaryContainer = SignalEmerald,
    tertiary = SignalAmber,
    onTertiary = PureBlack,
    tertiaryContainer = SignalAmberDim,
    onTertiaryContainer = SignalAmber,
    background = ObsidianBg,
    onBackground = InkPrimary,
    surface = ObsidianSurface,
    onSurface = InkPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianBorderStrong,
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorderStrong,
    error = SignalCoral,
    onError = PureWhite,
    errorContainer = SignalCoralDim,
    onErrorContainer = SignalCoral
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FRRemindTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ObsidianColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
