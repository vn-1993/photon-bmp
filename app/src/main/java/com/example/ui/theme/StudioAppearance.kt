package com.example.ui.theme

import android.content.Context
import androidx.compose.ui.graphics.Color

/**
 * Temas visuales personalizables del estudio (claro clásico Photon, oscuro estilo Photoshop,
 * azul medianoche CAD y gris neutro de alto contraste para diseños en blanco y negro).
 */
enum class StudioThemePreset(
    val id: String,
    val label: String,
    val defaultBackdrop: Color,
    val gridMinor: Color,
    val gridMajor: Color,
    val panelTint: Color,
    val isDark: Boolean,
) {
    CLASSIC_LIGHT(
        id = "classic_light",
        label = "Photon Clásico (Claro)",
        defaultBackdrop = Color(0xFFFFFFFF),
        gridMinor = Color(0x1864748B),
        gridMajor = Color(0x280E5CAD),
        panelTint = Color(0xFFECEEF1),
        isDark = false,
    ),
    PHOTOSHOP_DARK(
        id = "photoshop_dark",
        label = "Oscuro Pro (Photoshop)",
        defaultBackdrop = Color(0xFF1E1E1E),
        gridMinor = Color(0x1EFFFFFF),
        gridMajor = Color(0x3238BDF8),
        panelTint = Color(0xFF2B2B2B),
        isDark = true,
    ),
    MIDNIGHT_CAD(
        id = "midnight_cad",
        label = "Medianoche CAD",
        defaultBackdrop = Color(0xFF121824),
        gridMinor = Color(0x1E94A3B8),
        gridMajor = Color(0x3438BDF8),
        panelTint = Color(0xFF1B2434),
        isDark = true,
    ),
    NEUTRAL_GRAY(
        id = "neutral_gray",
        label = "Gris Neutro (Contraste)",
        defaultBackdrop = Color(0xFF565E6B),
        gridMinor = Color(0x22FFFFFF),
        gridMajor = Color(0x38E2E8F0),
        panelTint = Color(0xFF3E4551),
        isDark = true,
    );

    companion object {
        fun fromId(id: String?): StudioThemePreset =
            entries.firstOrNull { it.id == id } ?: CLASSIC_LIGHT
    }
}

enum class CanvasBackdropPreset(
    val id: String,
    val label: String,
    val color: Color?,
) {
    AUTO("auto", "Del tema", null),
    WHITE("white", "Blanco", Color(0xFFFFFFFF)),
    LIGHT_GRAY("light_gray", "Gris suave", Color(0xFFD5DCE4)),
    NEUTRAL_GRAY("neutral_gray", "Gris 50%", Color(0xFF5A6270)),
    CHARCOAL("charcoal", "Carbón", Color(0xFF202226)),
    PURE_BLACK("pure_black", "Negro puro", Color(0xFF0A0C10)),
    SLATE_BLUE("slate_blue", "Azul pizarra", Color(0xFF162234));

    companion object {
        fun fromId(id: String?): CanvasBackdropPreset =
            entries.firstOrNull { it.id == id } ?: AUTO
    }
}

data class StudioAppearanceConfig(
    val theme: StudioThemePreset = StudioThemePreset.CLASSIC_LIGHT,
    val backdrop: CanvasBackdropPreset = CanvasBackdropPreset.AUTO,
    val showDraftingGrid: Boolean = true,
    val showPixelGrid: Boolean = true,
    val keepScreenOn: Boolean = true,
) {
    val effectiveBackdropColor: Color
        get() = backdrop.color ?: theme.defaultBackdrop
}

object AppearancePreferences {
    private const val PREFS_NAME = "photon_appearance_prefs"
    private const val KEY_THEME = "theme_id"
    private const val KEY_BACKDROP = "backdrop_id"
    private const val KEY_DRAFT_GRID = "show_draft_grid"
    private const val KEY_PIXEL_GRID = "show_pixel_grid"
    private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"

    fun load(context: Context): StudioAppearanceConfig {
        val p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return StudioAppearanceConfig(
            theme = StudioThemePreset.fromId(p.getString(KEY_THEME, null)),
            backdrop = CanvasBackdropPreset.fromId(p.getString(KEY_BACKDROP, null)),
            showDraftingGrid = p.getBoolean(KEY_DRAFT_GRID, true),
            showPixelGrid = p.getBoolean(KEY_PIXEL_GRID, true),
            keepScreenOn = p.getBoolean(KEY_KEEP_SCREEN_ON, true),
        )
    }

    fun save(context: Context, config: StudioAppearanceConfig) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME, config.theme.id)
            .putString(KEY_BACKDROP, config.backdrop.id)
            .putBoolean(KEY_DRAFT_GRID, config.showDraftingGrid)
            .putBoolean(KEY_PIXEL_GRID, config.showPixelGrid)
            .putBoolean(KEY_KEEP_SCREEN_ON, config.keepScreenOn)
            .apply()
    }
}
