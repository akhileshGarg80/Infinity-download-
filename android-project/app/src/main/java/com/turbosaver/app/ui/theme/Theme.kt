package com.turbosaver.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val TurboDarkColorScheme = darkColorScheme(
    primary = TurboBlue,
    onPrimary = ObsidianBg,
    secondary = AudioPurple,
    onSecondary = TextPrimary,
    tertiary = SuccessEmerald,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    error = ErrorRose
)

@Composable
fun TurboSaverTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TurboDarkColorScheme,
        typography = TurboTypography,
        content = content
    )
}
