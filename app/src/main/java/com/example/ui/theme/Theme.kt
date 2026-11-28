package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DeskDroidDarkColorScheme = darkColorScheme(
    primary = CyanAccent,
    onPrimary = ObsidianDeep,
    primaryContainer = CyanMuted,
    onPrimaryContainer = IceWhite,
    secondary = IndigoAccent,
    onSecondary = IceWhite,
    tertiary = EmeraldSuccess,
    error = ShutdownRed,
    onError = IceWhite,
    background = ObsidianBg,
    onBackground = IceWhite,
    surface = ObsidianSurface,
    onSurface = IceWhite,
    surfaceVariant = GlassElevated,
    onSurfaceVariant = CoolGray,
    outline = GlassBorder
)

@Composable
fun DeskDroidTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DeskDroidDarkColorScheme,
        typography = DeskDroidTypography,
        content = content
    )
}
