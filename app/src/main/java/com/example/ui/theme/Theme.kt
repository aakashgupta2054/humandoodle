package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DoodleLightColorScheme = lightColorScheme(
    primary = PitchTurfDeep,
    onPrimary = ChalkWhite,
    primaryContainer = PitchTurfLight,
    onPrimaryContainer = InkBlack,
    secondary = BoundaryGold,
    onSecondary = InkBlack,
    secondaryContainer = PaperWarm,
    onSecondaryContainer = InkBlack,
    tertiary = CricketBallRed,
    onTertiary = ChalkWhite,
    background = PaperCream,
    onBackground = InkBlack,
    surface = PaperCream,
    onSurface = InkBlack,
    surfaceVariant = PaperWarm,
    onSurfaceVariant = InkMuted,
    outline = InkBlack,
    error = WicketCrimson,
    onError = ChalkWhite
)

@Composable
fun DoodleCricketTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DoodleLightColorScheme,
        typography = DoodleTypography,
        content = content
    )
}
