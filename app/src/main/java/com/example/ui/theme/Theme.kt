package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CapLensaDarkColorScheme = darkColorScheme(
    primary = ShutterAmber,
    onPrimary = OnShutterAmber,
    primaryContainer = ShutterAmberContainer,
    onPrimaryContainer = ShutterAmberBright,
    secondary = TelemetryEmerald,
    onSecondary = ObsidianBlack,
    secondaryContainer = TelemetryEmeraldContainer,
    onSecondaryContainer = OpticalIce,
    tertiary = CinemaCrimson,
    onTertiary = OpticalIce,
    tertiaryContainer = CinemaCrimsonContainer,
    onTertiaryContainer = OpticalIce,
    background = ObsidianBlack,
    onBackground = OpticalIce,
    surface = CarbonSurface,
    onSurface = OpticalIce,
    surfaceVariant = GunmetalElevated,
    onSurfaceVariant = OpticalMuted,
    outline = SlateOutline,
    outlineVariant = SubtleHairline,
    error = CinemaCrimson,
    onError = OpticalIce
)

@Composable
fun CapLensaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CapLensaDarkColorScheme,
        typography = CapLensaTypography,
        content = content
    )
}
