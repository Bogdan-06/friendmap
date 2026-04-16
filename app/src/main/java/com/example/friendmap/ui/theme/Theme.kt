package com.example.friendmap.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = ElectricBlueDark,
    onPrimary = ElectricBlueOnDark,
    primaryContainer = ElectricBlueContainerDark,
    onPrimaryContainer = ElectricBlueOnContainerDark,
    secondary = PulseGreenDark,
    onSecondary = PulseGreenOnDark,
    secondaryContainer = PulseGreenContainerDark,
    onSecondaryContainer = PulseGreenOnContainerDark,
    tertiary = SunsetPeachDark,
    onTertiary = SunsetPeachOnDark,
    tertiaryContainer = SunsetPeachContainerDark,
    onTertiaryContainer = SunsetPeachOnContainerDark,
    background = CloudBackgroundDark,
    onBackground = CloudOnBackgroundDark,
    surface = CloudSurfaceDark,
    onSurface = CloudOnSurfaceDark,
    surfaceVariant = CloudSurfaceVariantDark,
    onSurfaceVariant = CloudOnSurfaceVariantDark,
    outline = CloudOutlineDark
)

private val LightColorScheme = lightColorScheme(
    primary = ElectricBlue,
    onPrimary = ElectricBlueOn,
    primaryContainer = ElectricBlueContainer,
    onPrimaryContainer = ElectricBlueOnContainer,
    secondary = PulseGreen,
    onSecondary = PulseGreenOn,
    secondaryContainer = PulseGreenContainer,
    onSecondaryContainer = PulseGreenOnContainer,
    tertiary = SunsetPeach,
    onTertiary = SunsetPeachOn,
    tertiaryContainer = SunsetPeachContainer,
    onTertiaryContainer = SunsetPeachOnContainer,
    background = CloudBackground,
    onBackground = CloudOnBackground,
    surface = CloudSurface,
    onSurface = CloudOnSurface,
    surfaceVariant = CloudSurfaceVariant,
    onSurfaceVariant = CloudOnSurfaceVariant,
    outline = CloudOutline
)

@Composable
fun FriendMapTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content
    )
}
