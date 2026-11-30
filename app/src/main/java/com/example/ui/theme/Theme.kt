package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HelioGridDarkColorScheme = darkColorScheme(
    primary = SolarAmber,
    onPrimary = OnSolarAmber,
    primaryContainer = SolarAmberContainer,
    onPrimaryContainer = SolarGoldBright,
    secondary = HelioCyan,
    onSecondary = OnHelioCyan,
    secondaryContainer = HelioCyanContainer,
    onSecondaryContainer = HelioCyan,
    tertiary = YieldEmerald,
    onTertiary = MidnightVoid,
    tertiaryContainer = YieldEmeraldContainer,
    onTertiaryContainer = YieldEmerald,
    error = ShadeCrimson,
    onError = CrispWhite,
    errorContainer = ShadeCrimsonContainer,
    onErrorContainer = ShadeCrimson,
    background = MidnightVoid,
    onBackground = CrispWhite,
    surface = DeepObsidian,
    onSurface = CrispWhite,
    surfaceVariant = SlateSurface,
    onSurfaceVariant = SoftSlateText,
    surfaceContainerLow = DeepObsidian,
    surfaceContainer = SlateSurface,
    surfaceContainerHigh = ElevatedSlate,
    outline = PanelOutline,
    outlineVariant = CadGridLine,
)

private val HelioGridShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun HelioGridTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HelioGridDarkColorScheme,
        typography = Typography,
        shapes = HelioGridShapes,
        content = content
    )
}
