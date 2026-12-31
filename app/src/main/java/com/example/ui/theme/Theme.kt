package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val AlwaysUsLightColorScheme = lightColorScheme(
    primary = RoseCrimson,
    onPrimary = Color.White,
    primaryContainer = BlushContainer,
    onPrimaryContainer = OnBlushContainer,
    secondary = TerracottaGold,
    onSecondary = Color.White,
    secondaryContainer = WarmPeachContainer,
    onSecondaryContainer = OnWarmPeachContainer,
    tertiary = DustyPlum,
    onTertiary = Color.White,
    tertiaryContainer = DustyPlumContainer,
    onTertiaryContainer = OnDustyPlumContainer,
    background = ParchmentBackground,
    onBackground = EspressoInk,
    surface = CreamSurface,
    onSurface = EspressoInk,
    surfaceVariant = BlushSurfaceVariant,
    onSurfaceVariant = MutedCocoaInk,
    surfaceContainerLow = SoftRoseSurfaceContainer,
    surfaceContainer = BlushSurfaceVariant,
    outline = SoftRoseOutline,
    outlineVariant = SoftRoseOutline.copy(alpha = 0.6f)
)

private val AlwaysUsDarkColorScheme = darkColorScheme(
    primary = DarkRosePrimary,
    onPrimary = DarkOnRosePrimary,
    primaryContainer = DarkRoseContainer,
    onPrimaryContainer = DarkOnRoseContainer,
    secondary = DarkTerracotta,
    onSecondary = DarkOnRosePrimary,
    secondaryContainer = DarkPeachContainer,
    onSecondaryContainer = DarkCreamInk,
    tertiary = DustyPlumContainer,
    onTertiary = OnDustyPlumContainer,
    tertiaryContainer = DarkSurfaceVariant,
    onTertiaryContainer = DarkCreamInk,
    background = DarkBackground,
    onBackground = DarkCreamInk,
    surface = DarkSurface,
    onSurface = DarkCreamInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMutedInk,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutline.copy(alpha = 0.6f)
)

private val AlwaysUsShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AlwaysUsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) AlwaysUsDarkColorScheme else AlwaysUsLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AlwaysUsTypography,
        shapes = AlwaysUsShapes,
        content = content
    )
}
