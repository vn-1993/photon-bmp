package dev.frijol.photonbmp.desktop

import com.formdev.flatlaf.FlatDarkLaf
import com.formdev.flatlaf.FlatLaf
import com.formdev.flatlaf.FlatLightLaf
import java.awt.BorderLayout
import java.awt.Color
import java.awt.Component
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Font
import java.awt.Frame
import java.awt.GridLayout
import java.io.File
import java.util.Properties
import javax.swing.BorderFactory
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.ButtonGroup
import javax.swing.JCheckBox
import javax.swing.JComboBox
import javax.swing.JDialog
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.JRadioButton
import javax.swing.SwingUtilities
import javax.swing.UIManager

/**
 * Temas visuales del estudio Windows (idénticos a los 4 presets de Android):
 * Medianoche CAD, Oscuro Pro (Photoshop), Photon Clásico (Claro) y Gris Neutro.
 */
enum class DesktopThemePreset(
    val id: String,
    val label: String,
    val isDark: Boolean,
) {
    MIDNIGHT_CAD("midnight_cad", "Medianoche CAD", true),
    PHOTOSHOP_DARK("photoshop_dark", "Oscuro Pro (Photoshop)", true),
    CLASSIC_LIGHT("classic_light", "Photon Clásico (Claro)", false),
    NEUTRAL_GRAY("neutral_gray", "Gris Neutro (Contraste)", true);

    companion object {
        fun fromId(id: String?): DesktopThemePreset =
            entries.firstOrNull { it.id == id } ?: MIDNIGHT_CAD
    }
}

enum class DesktopCanvasBackdrop(
    val id: String,
    val label: String,
    val color: Color?,
) {
    AUTO("auto", "Del tema", null),
    WHITE("white", "Blanco", Color(255, 255, 255)),
    LIGHT_GRAY("light_gray", "Gris suave", Color(213, 220, 228)),
    NEUTRAL_GRAY("neutral_gray", "Gris 50%", Color(90, 98, 112)),
    CHARCOAL("charcoal", "Carbón", Color(32, 34, 38)),
    PURE_BLACK("pure_black", "Negro puro", Color(10, 12, 16)),
    SLATE_BLUE("slate_blue", "Azul pizarra", Color(22, 34, 52));

    companion object {
        fun fromId(id: String?): DesktopCanvasBackdrop =
            entries.firstOrNull { it.id == id } ?: AUTO
    }
}

data class DesktopThemeColors(
    val bg: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentBg: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val canvasBg: Color,
    val rulerBg: Color,
    val rulerFg: Color,
    val isDark: Boolean,
) {
    fun effectiveCanvasBg(backdrop: DesktopCanvasBackdrop): Color = backdrop.color ?: canvasBg
}

object DesktopThemeManager {

    var currentPreset: DesktopThemePreset = DesktopThemePreset.MIDNIGHT_CAD
        private set

    var currentBackdrop: DesktopCanvasBackdrop = DesktopCanvasBackdrop.AUTO
        private set

    val colors: DesktopThemeColors
        get() = colorsFor(currentPreset)

    val effectiveCanvasBg: Color
        get() = colors.effectiveCanvasBg(currentBackdrop)

    fun colorsFor(preset: DesktopThemePreset): DesktopThemeColors = when (preset) {
        DesktopThemePreset.MIDNIGHT_CAD -> DesktopThemeColors(
            bg = Color(0x12, 0x18, 0x24),
            surface = Color(0x1B, 0x24, 0x34),
            surfaceElevated = Color(0x24, 0x30, 0x46),
            border = Color(0x34, 0x42, 0x5A),
            textPrimary = Color(0xF1, 0xF5, 0xF9),
            textMuted = Color(0x94, 0xA3, 0xB8),
            accent = Color(0x38, 0xBD, 0xF8),
            accentBg = Color(0x02, 0x84, 0xC7),
            success = Color(0x10, 0xB9, 0x81),
            warning = Color(0xF5, 0x9E, 0x0B),
            danger = Color(0xEF, 0x44, 0x44),
            canvasBg = Color(0x12, 0x18, 0x24),
            rulerBg = Color(0x16, 0x1E, 0x2E),
            rulerFg = Color(0x94, 0xA3, 0xB8),
            isDark = true,
        )
        DesktopThemePreset.PHOTOSHOP_DARK -> DesktopThemeColors(
            bg = Color(0x1E, 0x1E, 0x1E),
            surface = Color(0x2B, 0x2B, 0x2B),
            surfaceElevated = Color(0x38, 0x38, 0x38),
            border = Color(0x48, 0x48, 0x48),
            textPrimary = Color(0xF0, 0xF0, 0xF0),
            textMuted = Color(0xA8, 0xA8, 0xA8),
            accent = Color(0x38, 0xBD, 0xF8),
            accentBg = Color(0x0B, 0x6F, 0xA4),
            success = Color(0x22, 0xC5, 0x5E),
            warning = Color(0xFB, 0xBF, 0x24),
            danger = Color(0xF8, 0x71, 0x71),
            canvasBg = Color(0x1E, 0x1E, 0x1E),
            rulerBg = Color(0x25, 0x25, 0x25),
            rulerFg = Color(0xB0, 0xB0, 0xB0),
            isDark = true,
        )
        DesktopThemePreset.CLASSIC_LIGHT -> DesktopThemeColors(
            bg = Color(0xE2, 0xE7, 0xEE),
            surface = Color(0xEC, 0xEE, 0xF1),
            surfaceElevated = Color(0xF7, 0xF9, 0xFC),
            border = Color(0xB8, 0xC4, 0xD4),
            textPrimary = Color(0x0F, 0x17, 0x2A),
            textMuted = Color(0x47, 0x55, 0x69),
            accent = Color(0x02, 0x84, 0xC7),
            accentBg = Color(0x02, 0x84, 0xC7),
            success = Color(0x05, 0x96, 0x69),
            warning = Color(0xD9, 0x77, 0x06),
            danger = Color(0xDC, 0x26, 0x26),
            canvasBg = Color(0xDC, 0xE2, 0xEA),
            rulerBg = Color(0xE6, 0xEA, 0xF0),
            rulerFg = Color(0x33, 0x41, 0x55),
            isDark = false,
        )
        DesktopThemePreset.NEUTRAL_GRAY -> DesktopThemeColors(
            bg = Color(0x3E, 0x45, 0x51),
            surface = Color(0x47, 0x4F, 0x5D),
            surfaceElevated = Color(0x52, 0x5B, 0x6B),
            border = Color(0x64, 0x6F, 0x82),
            textPrimary = Color(0xF8, 0xFA, 0xFC),
            textMuted = Color(0xCB, 0xD5, 0xE1),
            accent = Color(0x38, 0xBD, 0xF8),
            accentBg = Color(0x02, 0x84, 0xC7),
            success = Color(0x34, 0xD3, 0x99),
            warning = Color(0xFB, 0xBF, 0x24),
            danger = Color(0xF8, 0x71, 0x71),
            canvasBg = Color(0x56, 0x5E, 0x6B),
            rulerBg = Color(0x3A, 0x41, 0x4D),
            rulerFg = Color(0xE2, 0xE8, 0xF0),
            isDark = true,
        )
    }

    fun apply(preset: DesktopThemePreset, backdrop: DesktopCanvasBackdrop = currentBackdrop, frame: Component? = null) {
        currentPreset = preset
        currentBackdrop = backdrop
        val c = colorsFor(preset)
        runCatching {
            if (preset.isDark) FlatDarkLaf.setup() else FlatLightLaf.setup()
            UIManager.put("Component.arc", 8)
            UIManager.put("Button.arc", 8)
            UIManager.put("TextComponent.arc", 6)
            UIManager.put("ScrollBar.thumbArc", 999)
            UIManager.put("ScrollBar.width", 10)
            UIManager.put("ScrollBar.showButtons", false)
            UIManager.put("TabbedPane.showTabSeparators", true)
            UIManager.put("TitlePane.unifiedBackground", true)
            UIManager.put("Component.focusWidth", 1)
            UIManager.put("Panel.background", c.surface)
            UIManager.put("OptionPane.background", c.surface)
            UIManager.put("OptionPane.messageForeground", c.textPrimary)
            UIManager.put("Label.foreground", c.textPrimary)
            UIManager.put("CheckBox.foreground", c.textPrimary)
            UIManager.put("RadioButton.foreground", c.textPrimary)
            UIManager.put("TabbedPane.background", c.surface)
            UIManager.put("TabbedPane.foreground", c.textPrimary)
            UIManager.put("MenuBar.background", c.surface)
            UIManager.put("MenuBar.foreground", c.textPrimary)
            UIManager.put("Menu.foreground", c.textPrimary)
            UIManager.put("MenuItem.foreground", c.textPrimary)
            UIManager.put("PopupMenu.background", c.surfaceElevated)
            UIManager.put("PopupMenu.borderColor", c.border)
            UIManager.put("ToolTip.background", c.surfaceElevated)
            UIManager.put("ToolTip.foreground", c.textPrimary)
            UIManager.put("ScrollPane.background", c.surface)
            UIManager.put("Viewport.background", c.surface)
            UIManager.put("Spinner.background", c.surfaceElevated)
            UIManager.put("ComboBox.background", c.surfaceElevated)
            UIManager.put("TextField.background", c.surfaceElevated)
            UIManager.put("SplitPane.background", c.bg)
            if (frame != null) {
                SwingUtilities.updateComponentTreeUI(frame)
                FlatLaf.updateUI()
            }
        }
    }
}

data class DesktopPrefsData(
    val theme: DesktopThemePreset = DesktopThemePreset.MIDNIGHT_CAD,
    val backdrop: DesktopCanvasBackdrop = DesktopCanvasBackdrop.AUTO,
    val language: DesktopLanguage = DesktopLanguage.SYSTEM,
    val showGuides: Boolean = true,
    val showPixelGrid: Boolean = true,
    val showRulers: Boolean = true,
    val loupeEnabled: Boolean = true,
    val lastDir: String? = null,
    val recentFiles: List<String> = emptyList(),
)

object DesktopPreferences {
    private val defaultFile = File(File(System.getProperty("user.home")), ".photon-bmp/desktop-prefs.properties")
    var prefsFile: File = defaultFile

    fun load(): DesktopPrefsData {
        val props = Properties()
        if (prefsFile.exists()) {
            runCatching { prefsFile.inputStream().use { props.load(it) } }
        }
        val recents = props.getProperty("recentFiles", "")
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() && File(it).exists() }
            .distinct()
            .take(24)
        return DesktopPrefsData(
            theme = DesktopThemePreset.fromId(props.getProperty("theme")),
            backdrop = DesktopCanvasBackdrop.fromId(props.getProperty("backdrop")),
            language = DesktopLanguage.fromCode(props.getProperty("language")),
            showGuides = props.getProperty("showGuides", "true").toBoolean(),
            showPixelGrid = props.getProperty("showPixelGrid", "true").toBoolean(),
            showRulers = props.getProperty("showRulers", "true").toBoolean(),
            loupeEnabled = props.getProperty("loupeEnabled", "true").toBoolean(),
            lastDir = props.getProperty("lastDir")?.takeIf { it.isNotBlank() },
            recentFiles = recents,
        )
    }

    fun save(data: DesktopPrefsData) {
        runCatching {
            prefsFile.parentFile?.mkdirs()
            val props = Properties()
            props.setProperty("theme", data.theme.id)
            props.setProperty("backdrop", data.backdrop.id)
            props.setProperty("language", data.language.code)
            props.setProperty("showGuides", data.showGuides.toString())
            props.setProperty("showPixelGrid", data.showPixelGrid.toString())
            props.setProperty("showRulers", data.showRulers.toString())
            props.setProperty("loupeEnabled", data.loupeEnabled.toString())
            props.setProperty("lastDir", data.lastDir.orEmpty())
            props.setProperty("recentFiles", data.recentFiles.distinct().take(24).joinToString("\n"))
            prefsFile.outputStream().use { props.store(it, "Photon BMP Desktop Preferences") }
        }
    }

    fun pushRecentFile(current: DesktopPrefsData, file: File): DesktopPrefsData {
        val path = file.absolutePath
        val updated = (listOf(path) + current.recentFiles.filterNot { it.equals(path, ignoreCase = true) }).take(24)
        return current.copy(recentFiles = updated, lastDir = file.parentFile?.absolutePath ?: current.lastDir)
            .also { save(it) }
    }
}

/**
 * Diálogo modal de Apariencia y Tema para Windows Desktop con vista previa en vivo.
 */
class DesktopAppearanceDialog(
    owner: Frame,
    initialTheme: DesktopThemePreset,
    initialBackdrop: DesktopCanvasBackdrop,
    initialShowRulers: Boolean,
    initialShowGuides: Boolean,
    initialShowPixelGrid: Boolean,
    initialLoupe: Boolean,
    private val onApply: (
        theme: DesktopThemePreset,
        backdrop: DesktopCanvasBackdrop,
        showRulers: Boolean,
        showGuides: Boolean,
        showPixelGrid: Boolean,
        loupeEnabled: Boolean,
    ) -> Unit,
) : JDialog(owner, dtr("Apariencia y Tema"), true) {

    private var selectedTheme = initialTheme
    private var selectedBackdrop = initialBackdrop

    init {
        val tc = DesktopThemeManager.colors
        setSize(480, 440)
        isResizable = false
        setLocationRelativeTo(owner)
        layout = BorderLayout()
        contentPane.background = tc.bg

        val header = JPanel(BorderLayout()).apply {
            background = tc.surface
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, tc.border),
                BorderFactory.createEmptyBorder(12, 16, 12, 16),
            )
            add(JLabel(dtr("Apariencia y Tema"), DesktopIcons.action(DesktopActionIcon.THEME, 18, tc.accent), JLabel.LEFT).apply {
                foreground = tc.textPrimary
                font = Font("Segoe UI", Font.BOLD, 15)
                iconTextGap = 8
            }, BorderLayout.WEST)
        }
        add(header, BorderLayout.NORTH)

        val body = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            background = tc.bg
            border = BorderFactory.createEmptyBorder(14, 18, 10, 18)
        }

        body.add(JLabel(dtr("Tema de la interfaz")).apply {
            foreground = tc.accent; font = Font("Segoe UI", Font.BOLD, 12); alignmentX = LEFT_ALIGNMENT
        })
        body.add(Box.createVerticalStrut(6))

        val themeGrid = JPanel(GridLayout(2, 2, 8, 8)).apply { isOpaque = false; alignmentX = LEFT_ALIGNMENT; maximumSize = Dimension(444, 96) }
        val group = ButtonGroup()
        for (preset in DesktopThemePreset.entries) {
            val pc = DesktopThemeManager.colorsFor(preset)
            val card = JPanel(BorderLayout(6, 0)).apply {
                background = pc.surface
                border = BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(if (preset == selectedTheme) tc.accent else pc.border, if (preset == selectedTheme) 2 else 1),
                    BorderFactory.createEmptyBorder(6, 8, 6, 8),
                )
            }
            val rb = JRadioButton(dtr(preset.label), preset == selectedTheme).apply {
                isOpaque = false
                foreground = pc.textPrimary
                font = Font("Segoe UI", Font.BOLD, 11)
                addActionListener { selectedTheme = preset }
            }
            val chip = JPanel().apply {
                background = pc.accent
                preferredSize = Dimension(14, 24)
            }
            group.add(rb)
            card.add(rb, BorderLayout.CENTER)
            card.add(chip, BorderLayout.EAST)
            themeGrid.add(card)
        }
        body.add(themeGrid)
        body.add(Box.createVerticalStrut(14))

        body.add(JLabel(dtr("Fondo alrededor del lienzo")).apply {
            foreground = tc.accent; font = Font("Segoe UI", Font.BOLD, 12); alignmentX = LEFT_ALIGNMENT
        })
        body.add(Box.createVerticalStrut(6))
        val backdropCombo = JComboBox(DesktopCanvasBackdrop.entries.map { dtr(it.label) }.toTypedArray()).apply {
            selectedIndex = DesktopCanvasBackdrop.entries.indexOf(initialBackdrop).coerceAtLeast(0)
            maximumSize = Dimension(444, 30)
            alignmentX = LEFT_ALIGNMENT
            addActionListener {
                selectedBackdrop = DesktopCanvasBackdrop.entries[selectedIndex]
            }
        }
        body.add(backdropCombo)
        body.add(Box.createVerticalStrut(14))

        body.add(JLabel(dtr("Ayudas visuales del lienzo")).apply {
            foreground = tc.accent; font = Font("Segoe UI", Font.BOLD, 12); alignmentX = LEFT_ALIGNMENT
        })
        body.add(Box.createVerticalStrut(6))

        val rulersChk = JCheckBox(dtr("Reglas graduadas (Agujas / Pasadas)"), initialShowRulers).apply {
            isOpaque = false; foreground = tc.textPrimary; alignmentX = LEFT_ALIGNMENT
        }
        val guidesChk = JCheckBox(dtr("Guías Santoni (centro 50% y cuartos 25%/75%)"), initialShowGuides).apply {
            isOpaque = false; foreground = tc.textPrimary; alignmentX = LEFT_ALIGNMENT
        }
        val gridChk = JCheckBox(dtr("Cuadrícula de píxeles al acercar (≥550%)"), initialShowPixelGrid).apply {
            isOpaque = false; foreground = tc.textPrimary; alignmentX = LEFT_ALIGNMENT
        }
        val loupeChk = JCheckBox(dtr("Lupa de precisión al dibujar / gotero"), initialLoupe).apply {
            isOpaque = false; foreground = tc.textPrimary; alignmentX = LEFT_ALIGNMENT
        }
        body.add(rulersChk); body.add(guidesChk); body.add(gridChk); body.add(loupeChk)
        body.add(Box.createVerticalGlue())
        add(body, BorderLayout.CENTER)

        val footer = JPanel(FlowLayout(FlowLayout.RIGHT, 8, 10)).apply {
            background = tc.surface
            border = BorderFactory.createMatteBorder(1, 0, 0, 0, tc.border)
        }
        val cancelBtn = FlatButton(dtr("Cancelar"), bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
            addActionListener { dispose() }
        }
        val applyBtn = FlatButton(dtr("Aplicar"), bg = tc.accentBg, fg = Color.WHITE, borderColor = tc.accent).apply {
            addActionListener {
                onApply(selectedTheme, selectedBackdrop, rulersChk.isSelected, guidesChk.isSelected, gridChk.isSelected, loupeChk.isSelected)
                dispose()
            }
        }
        footer.add(cancelBtn)
        footer.add(applyBtn)
        add(footer, BorderLayout.SOUTH)
    }
}
