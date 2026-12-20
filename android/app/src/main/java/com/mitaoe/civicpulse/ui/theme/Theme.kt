package com.mitaoe.civicpulse.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val CivicPulseLightColorScheme = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = SurfaceWhite,
    secondary = AccentBlue,
    onSecondary = DarkNavy,
    background = BackgroundSlate,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = BackgroundSlate,
    onSurfaceVariant = TextSecondary,
    error = ErrorRed,
    onError = SurfaceWhite,
    outline = BorderSubtle
)

@Composable
fun CivicPulseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CivicPulseLightColorScheme,
        typography = CivicPulseTypography,
        content = content
    )
}
