package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

// Crisp classic Santoni Photon desktop CAD corner radii
private val PhotonShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(3.dp),
    medium = RoundedCornerShape(5.dp),
    large = RoundedCornerShape(6.dp),
    extraLarge = RoundedCornerShape(10.dp),
)

@Composable
fun PhotonStudioTheme(
    themePreset: StudioThemePreset = StudioThemeState.preset,
    content: @Composable () -> Unit,
) {
    if (StudioThemeState.preset != themePreset) {
        StudioThemeState.preset = themePreset
    }
    val t = StudioThemeState.tokens
    val scheme = if (t.isDark) {
        darkColorScheme(
            primary = t.cyan,
            onPrimary = t.onPrimary,
            primaryContainer = t.cyanContainer,
            onPrimaryContainer = t.onSurface,
            secondary = t.magenta,
            onSecondary = t.onPrimary,
            secondaryContainer = t.surfaceVariant,
            onSecondaryContainer = t.onSurface,
            tertiary = t.emerald,
            onTertiary = t.onPrimary,
            background = t.background,
            onBackground = t.onSurface,
            surface = t.surface,
            onSurface = t.onSurface,
            surfaceVariant = t.surfaceVariant,
            onSurfaceVariant = t.onSurfaceMuted,
            surfaceContainerHigh = t.surfaceHigh,
            outline = t.border,
            outlineVariant = t.borderSubtle,
            error = t.rose,
            onError = t.onPrimary,
        )
    } else {
        lightColorScheme(
            primary = t.cyan,
            onPrimary = t.onPrimary,
            primaryContainer = t.cyanContainer,
            onPrimaryContainer = t.onSurface,
            secondary = t.magenta,
            onSecondary = t.onPrimary,
            secondaryContainer = t.surfaceVariant,
            onSecondaryContainer = t.onSurface,
            tertiary = t.emerald,
            onTertiary = t.onPrimary,
            background = t.background,
            onBackground = t.onSurface,
            surface = t.surface,
            onSurface = t.onSurface,
            surfaceVariant = t.surfaceVariant,
            onSurfaceVariant = t.onSurfaceMuted,
            surfaceContainerHigh = t.surfaceHigh,
            outline = t.border,
            outlineVariant = t.borderSubtle,
            error = t.rose,
            onError = t.onPrimary,
        )
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = Typography,
        shapes = PhotonShapes,
        content = content,
    )
}
