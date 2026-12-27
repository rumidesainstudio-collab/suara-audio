package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val StudioDarkColorScheme = darkColorScheme(
    primary = StudioViolet,
    onPrimary = Color.White,
    primaryContainer = StudioVioletContainer,
    onPrimaryContainer = StudioVioletBright,
    secondary = StudioCyan,
    onSecondary = Color(0xFF061B22),
    secondaryContainer = StudioCyanContainer,
    onSecondaryContainer = StudioCyan,
    tertiary = StudioEmerald,
    onTertiary = Color(0xFF042018),
    tertiaryContainer = StudioEmeraldContainer,
    onTertiaryContainer = StudioEmerald,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = StudioSurface,
    onSurface = TextPrimary,
    surfaceVariant = StudioSurfaceRaised,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = StudioSurfaceRaised,
    surfaceContainerHigh = StudioSurfaceElevated,
    surfaceContainerHighest = Color(0xFF282D3F),
    outline = StudioHairline,
    outlineVariant = Color(0xFF1E2231),
    error = StudioCoral,
    onError = Color(0xFF2D0610),
    errorContainer = StudioCoralContainer,
    onErrorContainer = StudioCoral
)

val StudioShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SuaraStudioTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StudioDarkColorScheme,
        typography = StudioTypography,
        shapes = StudioShapes,
        content = content
    )
}
