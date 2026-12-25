package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val AnimeloopDarkColorScheme = darkColorScheme(
    primary = LoopOrange,
    onPrimary = Color.White,
    primaryContainer = LoopOrangeContainer,
    onPrimaryContainer = LoopOrangeBright,
    secondary = LoopPurple,
    onSecondary = Color.White,
    secondaryContainer = LoopPurpleContainer,
    onSecondaryContainer = LoopPurpleBright,
    tertiary = LoopTeal,
    onTertiary = LoopVoid,
    background = LoopVoid,
    onBackground = LoopTextPrimary,
    surface = LoopSurface,
    onSurface = LoopTextPrimary,
    surfaceVariant = LoopSurfaceRaised,
    onSurfaceVariant = LoopTextSecondary,
    surfaceContainerLowest = LoopSurfaceLowest,
    surfaceContainerLow = LoopSurface,
    surfaceContainer = LoopSurfaceRaised,
    surfaceContainerHigh = LoopSurfaceHighest,
    surfaceContainerHighest = Color(0xFF2D2D42),
    outline = LoopOutline,
    outlineVariant = LoopOutlineSubtle,
    error = LoopRose,
    onError = LoopVoid
)

val AnimeloopShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AnimeloopTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AnimeloopDarkColorScheme,
        typography = Typography,
        shapes = AnimeloopShapes,
        content = content
    )
}
