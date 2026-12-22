package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PhotonLightColorScheme = lightColorScheme(
    primary = PhotonCyan,
    onPrimary = StudioOnPrimary,
    primaryContainer = PhotonCyanContainer,
    onPrimaryContainer = StudioOnSurface,
    secondary = PhotonMagenta,
    onSecondary = StudioOnPrimary,
    secondaryContainer = StudioSurfaceVariant,
    onSecondaryContainer = StudioOnSurface,
    tertiary = PhotonEmerald,
    onTertiary = StudioOnPrimary,
    background = StudioBackground,
    onBackground = StudioOnSurface,
    surface = StudioSurface,
    onSurface = StudioOnSurface,
    surfaceVariant = StudioSurfaceVariant,
    onSurfaceVariant = StudioOnSurfaceMuted,
    surfaceContainerHigh = StudioSurfaceHigh,
    outline = StudioBorder,
    outlineVariant = StudioBorderSubtle,
    error = PhotonRose,
    onError = StudioOnPrimary,
)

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
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = PhotonLightColorScheme,
        typography = Typography,
        shapes = PhotonShapes,
        content = content,
    )
}
