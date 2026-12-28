package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val EditFlowDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ElectricCyanDark,
    primaryContainer = ElectricCyanContainer,
    onPrimaryContainer = OnElectricCyanContainer,
    secondary = IrisViolet,
    onSecondary = Color.White,
    secondaryContainer = IrisVioletContainer,
    onSecondaryContainer = OnIrisVioletContainer,
    tertiary = SignalCoral,
    onTertiary = Color.White,
    tertiaryContainer = SignalCoralContainer,
    onTertiaryContainer = Color(0xFFFFD6DF),
    background = StudioBg,
    onBackground = TextPrimary,
    surface = StudioSurface,
    onSurface = TextPrimary,
    surfaceVariant = StudioSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = StudioBg,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = StudioSurfaceHigh,
    surfaceContainerHigh = StudioSurfaceHighest,
    outline = StudioBorder,
    outlineVariant = Color(0xFF1F2638),
    error = Color(0xFFFF6B81),
    onError = Color(0xFF33000B)
)

private val EditFlowShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EditFlowTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = EditFlowDarkColorScheme,
        typography = EditFlowTypography,
        shapes = EditFlowShapes,
        content = content
    )
}
