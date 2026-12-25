package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PolySabongDarkColors = darkColorScheme(
    primary = ArenaGold,
    onPrimary = TwilightBase,
    primaryContainer = ArenaGoldDeep,
    onPrimaryContainer = TextPrimary,
    secondary = CyberCyan,
    onSecondary = TwilightBase,
    secondaryContainer = CyberCyanDark,
    onSecondaryContainer = TextPrimary,
    tertiary = RoosterCrimson,
    onTertiary = TextPrimary,
    tertiaryContainer = RoosterCrimsonDark,
    onTertiaryContainer = TextPrimary,
    background = TwilightBase,
    onBackground = TextPrimary,
    surface = TwilightSurface,
    onSurface = TextPrimary,
    surfaceVariant = TwilightSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    outline = TwilightOutline,
    error = HealthRed,
    onError = TextPrimary
)

private val ArcadeShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PolySabongTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PolySabongDarkColors,
        typography = AppTypography,
        shapes = ArcadeShapes,
        content = content
    )
}
