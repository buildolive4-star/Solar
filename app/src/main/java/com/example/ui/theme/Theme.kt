package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HelioGridLightColorScheme = lightColorScheme(
    primary = SolarOrange,
    onPrimary = PureWhiteSurface,
    primaryContainer = SolarWarmSoft,
    onPrimaryContainer = SolarOrange,
    secondary = SkyBluePrimary,
    onSecondary = PureWhiteSurface,
    secondaryContainer = SkyBlueSoft,
    onSecondaryContainer = SkyBluePrimary,
    tertiary = SavingsGreen,
    onTertiary = PureWhiteSurface,
    tertiaryContainer = SavingsGreenSoft,
    onTertiaryContainer = SavingsGreen,
    error = AlertRed,
    onError = PureWhiteSurface,
    errorContainer = AlertRedSoft,
    onErrorContainer = AlertRed,
    background = DaylightBackground,
    onBackground = InkDark,
    surface = PureWhiteSurface,
    onSurface = InkDark,
    surfaceVariant = SoftCloudSurface,
    onSurfaceVariant = InkMuted,
    surfaceContainerLow = PureWhiteSurface,
    surfaceContainer = SoftCloudSurface,
    surfaceContainerHigh = CrispDivider,
    outline = SubtleBorder,
    outlineVariant = CrispDivider,
)

private val HelioGridShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun HelioGridTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HelioGridLightColorScheme,
        typography = Typography,
        shapes = HelioGridShapes,
        content = content
    )
}
