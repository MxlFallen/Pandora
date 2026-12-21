package com.pandora.app.sit.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val PandoraColorScheme = darkColorScheme(
    primary = PandoraGold,
    onPrimary = PandoraBackground,
    primaryContainer = PandoraBronze,
    onPrimaryContainer = PandoraTextPrimary,
    secondary = PandoraGoldAged,
    onSecondary = PandoraBackground,
    secondaryContainer = PandoraSurfaceElevated,
    onSecondaryContainer = PandoraTextPrimary,
    tertiary = PandoraGoldLight,
    onTertiary = PandoraBackground,
    background = PandoraBackground,
    onBackground = PandoraTextPrimary,
    surface = PandoraSurface,
    onSurface = PandoraTextPrimary,
    surfaceVariant = PandoraSurfaceDark,
    onSurfaceVariant = PandoraTextSecondary,
    surfaceTint = PandoraGold,
    error = PandoraError,
    onError = PandoraBackground,
    outline = PandoraBorder,
    outlineVariant = PandoraSurfaceElevated,
    scrim = Color.Black.copy(alpha = 0.7f)
)

@Composable
fun PandoraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PandoraColorScheme,
        typography = PandoraTypography,
        content = content
    )
}
