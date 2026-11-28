package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DeskDroidDarkColorScheme = darkColorScheme(
    primary = CyanAccent,
    onPrimary = Color.Black,
    primaryContainer = CyanMuted,
    onPrimaryContainer = IceWhite,
    secondary = WinBlue,
    onSecondary = IceWhite,
    tertiary = EmeraldSuccess,
    error = ShutdownRed,
    onError = IceWhite,
    background = ObsidianBg,
    onBackground = IceWhite,
    surface = ObsidianSurface,
    onSurface = IceWhite,
    surfaceVariant = WinControlFill,
    onSurfaceVariant = CoolGray,
    outline = GlassBorder
)

// Fluent 2 Crisp Desktop Shapes (replaces mobile rounded capsules & pills)
val DeskDroidFluentShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(8.dp)
)

@Composable
fun DeskDroidTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DeskDroidDarkColorScheme,
        typography = DeskDroidTypography,
        shapes = DeskDroidFluentShapes,
        content = content
    )
}
