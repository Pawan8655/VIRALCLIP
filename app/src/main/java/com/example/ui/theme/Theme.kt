package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ViralClipDarkColorScheme = darkColorScheme(
    primary = ViralCrimson,
    onPrimary = InkOnAccent,
    primaryContainer = ViralCrimsonSoft,
    onPrimaryContainer = ViralCrimsonLight,
    secondary = ElectricViolet,
    onSecondary = InkOnAccent,
    secondaryContainer = ElectricVioletSoft,
    onSecondaryContainer = ElectricVioletLight,
    tertiary = NeonEmerald,
    onTertiary = ObsidianBase,
    tertiaryContainer = NeonEmeraldSoft,
    onTertiaryContainer = NeonEmerald,
    background = ObsidianBase,
    onBackground = InkPrimary,
    surface = ObsidianSurface,
    onSurface = InkPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ObsidianBase,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianElevated,
    surfaceContainerHighest = ObsidianBorder,
    outline = ObsidianBorder,
    outlineVariant = Color(0xFF1F263B),
    error = Color(0xFFFF5266),
    onError = InkOnAccent,
    errorContainer = Color(0xFF47141C),
    onErrorContainer = Color(0xFFFFB3BD)
)

private val ViralClipShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ViralClipTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ViralClipDarkColorScheme,
        typography = ViralClipTypography,
        shapes = ViralClipShapes,
        content = content
    )
}
