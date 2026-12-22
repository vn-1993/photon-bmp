package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Classic Santoni Photon Desktop CAD Surface Hierarchy
val StudioBackground = Color(0xFFFFFFFF)
val StudioSurface = Color(0xFFECEEF1)
val StudioSurfaceElevated = Color(0xFFF6F7F9)
val StudioSurfaceVariant = Color(0xFFDFE3E8)
val StudioSurfaceHigh = Color(0xFFD2D8E1)
val StudioGlassHighlight = Color(0xCCFFFFFF)

// Classic Machined CAD Hairline & Bevel Borders
val StudioBorder = Color(0xFFA9B2BE)
val StudioBorderSubtle = Color(0xFFCAD1DA)
val StudioBorderAccent = Color(0xFF1D5FA7)
val PhotonBevelLight = Color(0xFFFFFFFF)
val PhotonBevelDark = Color(0xFF98A2B0)
val PhotonToolInk = Color(0xFF142959)
val PhotonLedGreen = Color(0xFF16A34A)

// Classic Photon CAD Accents (High-Contrast on Light Silver & White)
val PhotonCyan = Color(0xFF0E5CAD)
val PhotonCyanDark = Color(0xFF0A407A)
val PhotonCyanContainer = Color(0xFFD5E8FA)
val PhotonMagenta = Color(0xFF6D28D9)
val PhotonMagentaContainer = Color(0xFFEDE9FE)
val PhotonFuchsia = Color(0xFF9333EA)
val PhotonEmerald = Color(0xFF15803D)
val PhotonEmeraldContainer = Color(0xFFDCFCE7)
val PhotonAmber = Color(0xFFB45309)
val PhotonAmberContainer = Color(0xFFFEF3C7)
val PhotonGold = Color(0xFFB8860B)
val PhotonLime = Color(0xFF4D7C0F)
val PhotonOrange = Color(0xFFC2410C)
val PhotonPink = Color(0xFFBE123C)
val PhotonMint = Color(0xFF0F766E)
val PhotonRose = Color(0xFFC81E1E)
val PhotonRoseContainer = Color(0xFFFEE2E2)

// Crisp Ink Text Hierarchy
val StudioOnSurface = Color(0xFF14181F)
val StudioOnSurfaceMuted = Color(0xFF3F4856)
val StudioOnSurfaceSubtle = Color(0xFF636F80)
val StudioOnPrimary = Color(0xFFFFFFFF)

// Canvas Drafting Grid, Checkerboard & Guide Colors (Visible on White & Knitted BMPs)
val GuideQuarterColor = Color(0x990E5CAD)
val GuideCenterColor = Color(0xD9C81E1E)
val CanvasDotColor = Color(0x3364748B)
val CanvasGridMajorColor = Color(0x280E5CAD)
val CanvasGridMinorColor = Color(0x1864748B)
val CanvasFrameColor = Color(0xCC334155)
val StudioCheckerLight = Color(0xFFF1F5F9)
val StudioCheckerDark = Color(0xFFCBD5E1)

// Classic Silver-Metallic CAD Toolbar Brushes
val CadPanelBrush = Brush.verticalGradient(
    colors = listOf(
        StudioSurfaceElevated,
        StudioSurface,
    ),
)

val CadTabBrush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFFFFFFFF),
        StudioSurface,
    ),
)
