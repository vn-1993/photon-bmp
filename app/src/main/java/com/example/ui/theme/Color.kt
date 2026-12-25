package com.example.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Paleta reactiva completa de la interfaz del estudio.
 * Al cambiar [StudioThemeState.preset], TODOS los paneles, barras, diálogos y menús flotantes
 * se actualizan al instante en toda la aplicación.
 */
data class StudioPaletteTokens(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceVariant: Color,
    val surfaceHigh: Color,
    val glassHighlight: Color,
    val border: Color,
    val borderSubtle: Color,
    val borderAccent: Color,
    val bevelLight: Color,
    val bevelDark: Color,
    val toolInk: Color,
    val cyan: Color,
    val cyanDark: Color,
    val cyanContainer: Color,
    val magenta: Color,
    val magentaContainer: Color,
    val fuchsia: Color,
    val emerald: Color,
    val emeraldContainer: Color,
    val amber: Color,
    val amberContainer: Color,
    val gold: Color,
    val lime: Color,
    val orange: Color,
    val pink: Color,
    val mint: Color,
    val rose: Color,
    val roseContainer: Color,
    val onSurface: Color,
    val onSurfaceMuted: Color,
    val onSurfaceSubtle: Color,
    val onPrimary: Color,
    val tabTop: Color,
    val checkerLight: Color,
    val checkerDark: Color,
    val isDark: Boolean,
)

private val ClassicLightTokens = StudioPaletteTokens(
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFECEEF1),
    surfaceElevated = Color(0xFFF6F7F9),
    surfaceVariant = Color(0xFFDFE3E8),
    surfaceHigh = Color(0xFFD2D8E1),
    glassHighlight = Color(0xCCFFFFFF),
    border = Color(0xFFA9B2BE),
    borderSubtle = Color(0xFFCAD1DA),
    borderAccent = Color(0xFF1D5FA7),
    bevelLight = Color(0xFFFFFFFF),
    bevelDark = Color(0xFF98A2B0),
    toolInk = Color(0xFF142959),
    cyan = Color(0xFF0E5CAD),
    cyanDark = Color(0xFF0A407A),
    cyanContainer = Color(0xFFD5E8FA),
    magenta = Color(0xFF6D28D9),
    magentaContainer = Color(0xFFEDE9FE),
    fuchsia = Color(0xFF9333EA),
    emerald = Color(0xFF15803D),
    emeraldContainer = Color(0xFFDCFCE7),
    amber = Color(0xFFB45309),
    amberContainer = Color(0xFFFEF3C7),
    gold = Color(0xFFB8860B),
    lime = Color(0xFF4D7C0F),
    orange = Color(0xFFC2410C),
    pink = Color(0xFFBE123C),
    mint = Color(0xFF0F766E),
    rose = Color(0xFFC81E1E),
    roseContainer = Color(0xFFFEE2E2),
    onSurface = Color(0xFF14181F),
    onSurfaceMuted = Color(0xFF3F4856),
    onSurfaceSubtle = Color(0xFF636F80),
    onPrimary = Color(0xFFFFFFFF),
    tabTop = Color(0xFFFFFFFF),
    checkerLight = Color(0xFFF1F5F9),
    checkerDark = Color(0xFFCBD5E1),
    isDark = false,
)

private val PhotoshopDarkTokens = StudioPaletteTokens(
    background = Color(0xFF1B1C1F),
    surface = Color(0xFF26272B),
    surfaceElevated = Color(0xFF303238),
    surfaceVariant = Color(0xFF383B42),
    surfaceHigh = Color(0xFF444852),
    glassHighlight = Color(0x33FFFFFF),
    border = Color(0xFF525763),
    borderSubtle = Color(0xFF3F434D),
    borderAccent = Color(0xFF38BDF8),
    bevelLight = Color(0xFF4A4E59),
    bevelDark = Color(0xFF141518),
    toolInk = Color(0xFFE2E8F0),
    cyan = Color(0xFF38BDF8),
    cyanDark = Color(0xFF0284C7),
    cyanContainer = Color(0xFF16354A),
    magenta = Color(0xFFC084FC),
    magentaContainer = Color(0xFF332049),
    fuchsia = Color(0xFFD946EF),
    emerald = Color(0xFF34D399),
    emeraldContainer = Color(0xFF12382B),
    amber = Color(0xFFFBBF24),
    amberContainer = Color(0xFF423110),
    gold = Color(0xFFFACC15),
    lime = Color(0xFFA3E635),
    orange = Color(0xFFFB923C),
    pink = Color(0xFFFB7185),
    mint = Color(0xFF2DD4BF),
    rose = Color(0xFFF87171),
    roseContainer = Color(0xFF471C1F),
    onSurface = Color(0xFFF1F5F9),
    onSurfaceMuted = Color(0xFFCBD5E1),
    onSurfaceSubtle = Color(0xFF94A3B8),
    onPrimary = Color(0xFF0B1118),
    tabTop = Color(0xFF35373E),
    checkerLight = Color(0xFF3A3D45),
    checkerDark = Color(0xFF26282E),
    isDark = true,
)

private val MidnightCadTokens = PhotoshopDarkTokens.copy(
    background = Color(0xFF0F1623),
    surface = Color(0xFF172133),
    surfaceElevated = Color(0xFF1F2C42),
    surfaceVariant = Color(0xFF263650),
    surfaceHigh = Color(0xFF304363),
    border = Color(0xFF3E557A),
    borderSubtle = Color(0xFF2B3D5C),
    bevelLight = Color(0xFF364B6E),
    bevelDark = Color(0xFF0A0F18),
    tabTop = Color(0xFF22314A),
    checkerLight = Color(0xFF25344D),
    checkerDark = Color(0xFF172235),
)

private val NeutralGrayTokens = PhotoshopDarkTokens.copy(
    background = Color(0xFF4E5562),
    surface = Color(0xFF3D434F),
    surfaceElevated = Color(0xFF464D5B),
    surfaceVariant = Color(0xFF555D6D),
    surfaceHigh = Color(0xFF616A7C),
    border = Color(0xFF747E91),
    borderSubtle = Color(0xFF5E6678),
    bevelLight = Color(0xFF6B7487),
    bevelDark = Color(0xFF2E333D),
    cyan = Color(0xFF7DD3FC),
    cyanContainer = Color(0xFF23455C),
    emerald = Color(0xFF6EE7B7),
    emeraldContainer = Color(0xFF1E473A),
    amber = Color(0xFFFCD34D),
    amberContainer = Color(0xFF52411C),
    rose = Color(0xFFFCA5A5),
    roseContainer = Color(0xFF5A2A2E),
    onSurface = Color(0xFFF8FAFC),
    onSurfaceMuted = Color(0xFFE2E8F0),
    onSurfaceSubtle = Color(0xFFCBD5E1),
    tabTop = Color(0xFF515969),
    checkerLight = Color(0xFF646C7C),
    checkerDark = Color(0xFF4A515E),
)

object StudioThemeState {
    var preset: StudioThemePreset by mutableStateOf(StudioThemePreset.CLASSIC_LIGHT)
    val tokens: StudioPaletteTokens
        get() = when (preset) {
            StudioThemePreset.CLASSIC_LIGHT -> ClassicLightTokens
            StudioThemePreset.PHOTOSHOP_DARK -> PhotoshopDarkTokens
            StudioThemePreset.MIDNIGHT_CAD -> MidnightCadTokens
            StudioThemePreset.NEUTRAL_GRAY -> NeutralGrayTokens
        }
}

// Dynamic Theme Surface Hierarchy (Compose Snapshot-observable everywhere!)
val StudioBackground: Color get() = StudioThemeState.tokens.background
val StudioSurface: Color get() = StudioThemeState.tokens.surface
val StudioSurfaceElevated: Color get() = StudioThemeState.tokens.surfaceElevated
val StudioSurfaceVariant: Color get() = StudioThemeState.tokens.surfaceVariant
val StudioSurfaceHigh: Color get() = StudioThemeState.tokens.surfaceHigh
val StudioGlassHighlight: Color get() = StudioThemeState.tokens.glassHighlight

// Dynamic Machined CAD Borders
val StudioBorder: Color get() = StudioThemeState.tokens.border
val StudioBorderSubtle: Color get() = StudioThemeState.tokens.borderSubtle
val StudioBorderAccent: Color get() = StudioThemeState.tokens.borderAccent
val PhotonBevelLight: Color get() = StudioThemeState.tokens.bevelLight
val PhotonBevelDark: Color get() = StudioThemeState.tokens.bevelDark
val PhotonToolInk: Color get() = StudioThemeState.tokens.toolInk
val PhotonLedGreen = Color(0xFF16A34A)

// Dynamic Accents
val PhotonCyan: Color get() = StudioThemeState.tokens.cyan
val PhotonCyanDark: Color get() = StudioThemeState.tokens.cyanDark
val PhotonCyanContainer: Color get() = StudioThemeState.tokens.cyanContainer
val PhotonMagenta: Color get() = StudioThemeState.tokens.magenta
val PhotonMagentaContainer: Color get() = StudioThemeState.tokens.magentaContainer
val PhotonFuchsia: Color get() = StudioThemeState.tokens.fuchsia
val PhotonEmerald: Color get() = StudioThemeState.tokens.emerald
val PhotonEmeraldContainer: Color get() = StudioThemeState.tokens.emeraldContainer
val PhotonAmber: Color get() = StudioThemeState.tokens.amber
val PhotonAmberContainer: Color get() = StudioThemeState.tokens.amberContainer
val PhotonGold: Color get() = StudioThemeState.tokens.gold
val PhotonLime: Color get() = StudioThemeState.tokens.lime
val PhotonOrange: Color get() = StudioThemeState.tokens.orange
val PhotonPink: Color get() = StudioThemeState.tokens.pink
val PhotonMint: Color get() = StudioThemeState.tokens.mint
val PhotonRose: Color get() = StudioThemeState.tokens.rose
val PhotonRoseContainer: Color get() = StudioThemeState.tokens.roseContainer

// Dynamic Ink Text Hierarchy
val StudioOnSurface: Color get() = StudioThemeState.tokens.onSurface
val StudioOnSurfaceMuted: Color get() = StudioThemeState.tokens.onSurfaceMuted
val StudioOnSurfaceSubtle: Color get() = StudioThemeState.tokens.onSurfaceSubtle
val StudioOnPrimary: Color get() = StudioThemeState.tokens.onPrimary

// Canvas Drafting Grid, Checkerboard & Guide Colors
val GuideQuarterColor = Color(0x990E5CAD)
val GuideCenterColor = Color(0xD9C81E1E)
val CanvasDotColor = Color(0x3364748B)
val CanvasGridMajorColor = Color(0x280E5CAD)
val CanvasGridMinorColor = Color(0x1864748B)
val CanvasFrameColor = Color(0xCC334155)
val StudioCheckerLight: Color get() = StudioThemeState.tokens.checkerLight
val StudioCheckerDark: Color get() = StudioThemeState.tokens.checkerDark

// Dynamic CAD Toolbar Brushes
val CadPanelBrush: Brush
    get() = Brush.verticalGradient(
        colors = listOf(
            StudioThemeState.tokens.surfaceElevated,
            StudioThemeState.tokens.surface,
        ),
    )

val CadTabBrush: Brush
    get() = Brush.verticalGradient(
        colors = listOf(
            StudioThemeState.tokens.tabTop,
            StudioThemeState.tokens.surface,
        ),
    )
