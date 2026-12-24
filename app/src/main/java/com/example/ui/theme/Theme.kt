package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val IbosLightColorScheme = lightColorScheme(
    primary = Obsidian,
    onPrimary = SurfaceWhite,
    primaryContainer = MutedSurface,
    onPrimaryContainer = JetBlack,
    secondary = SecondaryText,
    onSecondary = SurfaceWhite,
    secondaryContainer = EmeraldBg,
    onSecondaryContainer = Emerald,
    tertiary = Amber,
    onTertiary = SurfaceWhite,
    tertiaryContainer = AmberBg,
    onTertiaryContainer = Amber,
    background = AppBackground,
    onBackground = JetBlack,
    surface = SurfaceWhite,
    onSurface = JetBlack,
    surfaceVariant = MutedSurface,
    onSurfaceVariant = MutedText,
    outline = BorderHairline,
    outlineVariant = BorderHairline,
    error = Rose,
    onError = SurfaceWhite,
    errorContainer = RoseBg,
    onErrorContainer = Rose
)

val IbosShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun IbosTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = IbosLightColorScheme,
        typography = IbosTypography,
        shapes = IbosShapes,
        content = content
    )
}
