package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val SkylineDarkColorScheme = darkColorScheme(
    primary = SolarAmber,
    onPrimary = CanyonVoid,
    secondary = SkyCyan,
    onSecondary = CanyonVoid,
    tertiary = ShieldEmerald,
    error = HostileCoral,
    onError = CanyonVoid,
    background = CanyonVoid,
    onBackground = SandTextPrimary,
    surface = CanyonSurface,
    onSurface = SandTextPrimary,
    surfaceVariant = CanyonSurfaceHigh,
    onSurfaceVariant = SandTextSecondary,
    outline = CanyonBorder,
)

@Composable
fun SkylineRaiderTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = SkylineDarkColorScheme,
        typography = Typography,
        content = content,
    )
}
