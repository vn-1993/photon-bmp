package dev.frijol.photonbmp.desktop

import java.awt.BorderLayout
import java.awt.CardLayout
import java.awt.Color
import java.awt.Dimension
import java.awt.FileDialog
import java.awt.FlowLayout
import java.awt.Font
import java.awt.GridLayout
import java.awt.Image
import java.awt.KeyboardFocusManager
import java.awt.datatransfer.DataFlavor
import java.awt.dnd.DnDConstants
import java.awt.dnd.DropTarget
import java.awt.dnd.DropTargetAdapter
import java.awt.dnd.DropTargetDropEvent
import java.awt.event.ComponentAdapter
import java.awt.event.ComponentEvent
import java.awt.event.KeyEvent
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import javax.swing.BorderFactory
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.ImageIcon
import javax.swing.JCheckBoxMenuItem
import javax.swing.JComboBox
import javax.swing.JComponent
import javax.swing.JDialog
import javax.swing.JFrame
import javax.swing.JLabel
import javax.swing.JMenu
import javax.swing.JMenuBar
import javax.swing.JMenuItem
import javax.swing.JOptionPane
import javax.swing.JPanel
import javax.swing.JPopupMenu
import javax.swing.JProgressBar
import javax.swing.JSpinner
import javax.swing.JTextField
import javax.swing.KeyStroke
import javax.swing.SpinnerNumberModel
import javax.swing.SwingUtilities
import javax.swing.SwingWorker
import javax.swing.text.JTextComponent
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.system.exitProcess

/**
 * Punto de entrada de **Photon BMP · Windows Desktop Studio (.exe)**:
 * Estación CAD profesional de 8 bits (ZERO anti-aliasing) con FlatLaf, 4 temas, 9 idiomas,
 * 13 herramientas vectoriales/píxel, capas, PowerTRACE, Patterns, Perfección, Refinar Bordes,
 * Contorno interactivo, Conversión BMP, Minimapa navegador y atajos completos de PC.
 */
fun main(args: Array<String>) {
    val prefs = DesktopPreferences.load()
    DesktopI18n.currentLanguage = prefs.language
    DesktopThemeManager.apply(prefs.theme, prefs.backdrop)
    SwingUtilities.invokeLater {
        val frame = PhotonDesktopFrame(prefs)
        frame.isVisible = true
        args.firstOrNull()?.let { path ->
            val f = File(path)
            if (f.exists() && f.isFile) frame.loadFileSmart(f)
        }
    }
}

private data class HistorySnapshot(
    val label: String,
    val width: Int,
    val height: Int,
    val baseIdx: ByteArray,
    val objects: List<DesktopVectorObject>,
    val selectedIds: Set<Int>,
)

class PhotonDesktopFrame(private var prefs: DesktopPrefsData = DesktopPreferences.load()) :
    JFrame("Photon BMP · Santoni CAD Studio (${DesktopUpdateManager.currentVersionName})"),
    DesktopCanvasHost,
    DesktopDockCallbacks {

    private var fileName = "lienzo_santoni"
    override var canvasW = 1440
    override var canvasH = 4360
    override var palette = DesktopPalette.buildMasterPalette(null)
    override var baseIdx = ByteArray(canvasW * canvasH) { 11.toByte() }
    override var backingImage: BufferedImage = DesktopBmpCodec.indicesToBufferedImage(baseIdx, canvasW, canvasH, palette)

    override var objects: List<DesktopVectorObject> = emptyList()
    override var selectedIds: Set<Int> = emptySet()
    override var areaSelection: DesktopAreaSelectionRect? = null
    override var pickingAreaBgColor: Boolean = false
    override var pickingDoubleMirrorColor: Boolean = false
    override var doubleMirrorSides: DesktopDoubleMirrorSides = DesktopDoubleMirrorSides.BOTH
    private var doubleMirrorAsLayer: Boolean = false
    override var doubleMirrorYRange: Pair<Int, Int>? = null
    override var activeTool: DesktopTool = DesktopTool.SELECT
    override var activeColorIdx = 3 // Rojo
    override var secondaryColorIdx = 4 // Amarillo limón
    override var paletteMode = DesktopPaletteMode.TOP2
    override var strokeWidth = 4
    override var filled = true
    override var snapAngle = false
    override var mirrorMode = DesktopMirrorMode.NONE
    override var showRulers = prefs.showRulers
    override var showGuides = prefs.showGuides
    override var showPixelGrid = prefs.showPixelGrid
    override var loupeEnabled = prefs.loupeEnabled
    override var spaceHeld = false
    override val protectedColors = LinkedHashSet<Int>()

    private val patternContainers = mutableListOf<DesktopPatternContainer>()
    private val stitchPatterns = mutableListOf<DesktopStitchPattern>()
    private var activePattern: DesktopStitchPattern? = null
    override val activePatternFill: DesktopPatternFillSpec?
        get() = activePattern?.let { DesktopPatternFillSpec(it, activeColorIdx, secondaryColorIdx, false) }

    private var nextObjId = 1
    private var nextGroupId = 1
    private var clipboardObjects: List<DesktopVectorObject> = emptyList()
    private var lastDir: File? = prefs.lastDir?.let { File(it) }?.takeIf { it.isDirectory }
    private var dirty = false
    private var lastStats = DesktopCropEngine.analyzeCourseColors(baseIdx, canvasW, canvasH)

    // Historial Copy-on-Write (vectores comparten baseIdx sin duplicar MBs)
    private val history = ArrayList<HistorySnapshot>()
    private var historyPos = -1

    private val cards = CardLayout()
    private val rootCards = JPanel(cards)
    private val homePanel: DesktopHomePanel
    private val canvasPanel: DesktopCanvasPanel
    private val rightDock: DesktopRightDockPanel
    private val leftRail = JPanel()
    private val topChrome = JPanel()
    private val row1Bar = JPanel(FlowLayout(FlowLayout.LEFT, 4, 4))
    private val row2Bar = JPanel(FlowLayout(FlowLayout.LEFT, 5, 3))
    private val bottomBar = JPanel(BorderLayout(8, 0))
    private val statusLabel = JLabel(dtr("Listo"))
    private val badgesLabel = JLabel("")
    private val zoomBtn = FlatButton("25%", bg = Color(42, 54, 74), cornerRadius = 6)
    private val statsLabel = JLabel("")
    private val cursorSwatch = JPanel().apply { preferredSize = Dimension(14, 14) }
    private val coordsLabel = JLabel("1440×4360 | X:0, Y:0")
    private val toolButtons = LinkedHashMap<DesktopTool, FlatButton>()
    private val studioPanel = JPanel(BorderLayout())
    private var menuBarRef = JMenuBar()

    init {
        val loadedPats = DesktopPatternStore.load()
        patternContainers.addAll(loadedPats.first)
        stitchPatterns.addAll(loadedPats.second)

        defaultCloseOperation = DO_NOTHING_ON_CLOSE
        setSize(1360, 860)
        minimumSize = Dimension(720, 520)
        setLocationRelativeTo(null)
        loadAppImage()?.let { iconImage = it }

        addWindowListener(object : WindowAdapter() {
            override fun windowClosing(e: WindowEvent?) = confirmExit()
        })

        canvasPanel = DesktopCanvasPanel(this)
        rightDock = DesktopRightDockPanel(this)
        homePanel = DesktopHomePanel(
            onOpenLocalFileObject = { file -> loadFileSmart(file) },
            onNewCanvas = { showNewCanvasDialog() },
            onOpenLocalFile = { showOpenFileDialog() },
            onBackToStudio = { showStudio() },
            onShowAndroidQr = { DesktopQrDialog(this).isVisible = true },
            onBatchCompress = { DesktopBatchCompressDialog(this).isVisible = true },
            onEdgeCleanupClick = { showStudio(); openCleanupDialog(DesktopCleanupMode.DEJAG) },
            onConvertClick = { showConvertDialogFromPicker(DesktopConvertDialog.Mode.BASE_CONVERSION) },
            onVectorizeClick = { openVectorizePicker() },
            onPerfectionClick = { showStudio(); openPerfectionDialog() },
            onThemeClick = { openAppearanceDialog() },
            onLanguageClick = { openLanguageDialog() },
            onCloudStorageClick = { openCloudStorageDialog() },
            getRecentFiles = { prefs.recentFiles.map { File(it) }.filter { it.exists() } },
        )

        pushHistory("Lienzo inicial")
        buildStudioUi()

        rootCards.add(homePanel, "HOME")
        rootCards.add(studioPanel, "STUDIO")
        contentPane = rootCards
        jMenuBar = menuBarRef
        cards.show(rootCards, "HOME")

        addComponentListener(object : ComponentAdapter() {
            override fun componentResized(e: ComponentEvent?) {
                val narrow = height > width || width < 780
                rightDock.preferredSize = Dimension(if (narrow) 190 else 246, height)
                studioPanel.revalidate()
            }
        })

        installGlobalShortcuts()
        installDragAndDrop()
        refreshChromeThemeAndLanguage()
        checkForUpdates(manual = false)
    }

    private fun buildStudioUi() {
        studioPanel.removeAll()
        topChrome.layout = BoxLayout(topChrome, BoxLayout.Y_AXIS)
        topChrome.add(row1Bar)
        topChrome.add(row2Bar)

        studioPanel.add(topChrome, BorderLayout.NORTH)
        studioPanel.add(leftRail, BorderLayout.WEST)
        studioPanel.add(canvasPanel, BorderLayout.CENTER)
        studioPanel.add(rightDock, BorderLayout.EAST)

        val statusRight = JPanel(FlowLayout(FlowLayout.RIGHT, 8, 2)).apply { isOpaque = false }
        zoomBtn.margin = java.awt.Insets(2, 7, 2, 7)
        zoomBtn.font = Font("Consolas", Font.BOLD, 11)
        zoomBtn.addActionListener { showZoomMenu() }
        statusRight.add(badgesLabel)
        statusRight.add(zoomBtn)
        statusRight.add(statsLabel)
        statusRight.add(cursorSwatch)
        statusRight.add(coordsLabel)
        bottomBar.border = BorderFactory.createEmptyBorder(3, 10, 3, 10)
        bottomBar.add(statusLabel, BorderLayout.WEST)
        bottomBar.add(statusRight, BorderLayout.EAST)
        studioPanel.add(bottomBar, BorderLayout.SOUTH)
    }

    private fun refreshChromeThemeAndLanguage() {
        val tc = DesktopThemeManager.colors
        applyComponentOrientation(DesktopI18n.orientation())
        studioPanel.background = tc.bg
        topChrome.background = tc.surface
        row1Bar.background = tc.surface
        row1Bar.border = BorderFactory.createMatteBorder(0, 0, 1, 0, tc.border)
        row2Bar.background = tc.bg
        row2Bar.border = BorderFactory.createMatteBorder(0, 0, 1, 0, tc.border)
        leftRail.background = tc.surface
        leftRail.border = BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 0, 1, tc.border),
            BorderFactory.createEmptyBorder(6, 6, 6, 6),
        )
        bottomBar.background = tc.surface
        bottomBar.border = BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, tc.border),
            BorderFactory.createEmptyBorder(3, 10, 3, 10),
        )
        statusLabel.foreground = tc.textMuted
        badgesLabel.foreground = tc.warning
        badgesLabel.font = Font("Segoe UI", Font.BOLD, 11)
        statsLabel.foreground = tc.success
        statsLabel.font = Font("Consolas", Font.BOLD, 11)
        coordsLabel.foreground = tc.accent
        coordsLabel.font = Font("Consolas", Font.BOLD, 11)
        zoomBtn.fillColor = tc.surfaceElevated
        zoomBtn.foreground = tc.textPrimary
        zoomBtn.strokeColor = tc.border

        rebuildMenuBar()
        rebuildRow1Toolbar()
        rebuildRow2PropertyBar()
        rebuildLeftToolRail()
        updateBadgesAndStats()
        canvasPanel.background = DesktopThemeManager.effectiveCanvasBg
        canvasPanel.repaint()
        rightDock.refreshAll()
        homePanel.applyThemeAndLanguage()
        studioPanel.revalidate(); studioPanel.repaint()
    }

    private fun rebuildMenuBar() {
        val mb = JMenuBar()
        fun menu(title: String, build: JMenu.() -> Unit): JMenu = JMenu(dtr(title)).apply(build)
        fun JMenu.item(label: String, ks: String? = null, fn: () -> Unit) {
            add(JMenuItem(label).apply {
                if (ks != null) accelerator = KeyStroke.getKeyStroke(ks)
                addActionListener { fn() }
            })
        }
        fun JMenu.toggle(label: String, checked: Boolean, fn: (Boolean) -> Unit) {
            add(JCheckBoxMenuItem(label, checked).apply { addActionListener { fn(isSelected) } })
        }

        mb.add(menu("Archivo") {
            item(dtr("Inicio") + " / Galería") { homePanel.setStudioOpen(true); cards.show(rootCards, "HOME") }
            item(dtr("Nuevo lienzo"), "ctrl N") { showNewCanvasDialog() }
            item(dtr("Abrir") + "…", "ctrl O") { showOpenFileDialog() }
            item(dtr("Convertir a BMP") + "…") { showConvertDialogFromPicker(DesktopConvertDialog.Mode.BASE_CONVERSION) }
            item(dtr("Importar encima") + "…") { showConvertDialogFromPicker(DesktopConvertDialog.Mode.OVERLAY_IMPORT) }
            item("Nube / Drive / WebDAV…", "ctrl shift C") { openCloudStorageDialog() }
            addSeparator()
            item(dtr("Guardar") + " (Pictures\\Photon)", "ctrl S") { autoSaveBmpToPicturesPhoton() }
            item(dtr("Guardar como…") + " (BMP 8-bit)", "ctrl shift S") { showSaveBmpDialog(false) }
            item(dtr("Guardar RLE8") + "…") { showSaveBmpDialog(true) }
            item(dtr("Exportar PNG…")) { exportPngDialog() }
            item(dtr("Exportar SVG") + "…") { openVectorizePicker() }
            addSeparator()
            item("Comprimir BMP RLE8 (Individual / Lote)…") { DesktopBatchCompressDialog(this@PhotonDesktopFrame).isVisible = true }
            addSeparator()
            item(dtr("Salir")) { confirmExit() }
        })
        mb.add(menu("Edición") {
            item(dtr("Deshacer"), "ctrl Z") { undo() }
            item(dtr("Rehacer"), "ctrl Y") { redo() }
            addSeparator()
            item(dtr("Copiar"), "ctrl C") { copySelected() }
            item(dtr("Cortar"), "ctrl X") { cutSelected() }
            item(dtr("Pegar"), "ctrl V") { pasteClipboard() }
            item(dtr("Duplicar"), "ctrl D") { onDuplicateSelected() }
            item(dtr("Eliminar"), "DELETE") { deleteSelected() }
            addSeparator()
            item("Seleccionar todo el lienzo", "ctrl A") { selectEntireArea() }
            item(dtr("Agrupar"), "ctrl G") { onGroupSelected() }
            item(dtr("Desagrupar"), "ctrl shift G") { onUngroupSelected() }
            item(dtr("Aplanar todo"), "ctrl E") { onFlattenAll() }
        })
        mb.add(menu("Estudio") {
            item(dtr("Perfección") + " (Auto + Capas)…") { openPerfectionDialog() }
            item(dtr("Refinar Bordes") + " (De-jag)…") { openCleanupDialog(DesktopCleanupMode.DEJAG) }
            item(dtr("Ortogonales H/V") + "…") { openCleanupDialog(DesktopCleanupMode.STRAIGHTEN_HV) }
            item(dtr("Colisiones 8S") + "…") { openCleanupDialog(DesktopCleanupMode.CLASH) }
            item(dtr("Contorno") + " inteligente…") { openContourDialog(activeColorIdx) }
            addSeparator()
            item(dtr("Vectorizar") + " (PowerTRACE)…") { openVectorizePicker() }
            item(dtr("Recortar") + " (Crop)…") { openCropDialog() }
            item("Quitar pasadas / agujas…") { openRemoveCoursesNeedlesDialog() }
            item("Doble espejo por color (361–720 ◀ | ▶ 721–1080)…") { startDoubleMirrorColorPick() }
            item(dtr("Redimensionar lienzo…")) {
                DesktopResizeCanvasDialog(this@PhotonDesktopFrame, canvasW, canvasH) { nw, nh ->
                    val resized = DesktopImageImportProcessor.resampleIndicesNearest(composeForExport(), canvasW, canvasH, nw, nh)
                    canvasW = nw; canvasH = nh; baseIdx = resized
                    objects = emptyList(); selectedIds = emptySet(); dirty = true
                    refreshBackingImage(); pushHistory("Redimensionar ${nw}×${nh}")
                    rightDock.refreshAll()
                    SwingUtilities.invokeLater { canvasPanel.fitToScreen() }
                }.isVisible = true
            }
        })
        mb.add(menu("Patterns") {
            item("Biblioteca de Patterns…", "P") { openPatternLibrary() }
            item("Desactivar Pattern activo") { activePattern = null; rebuildRow2PropertyBar(); updateBadgesAndStats() }
        })
        mb.add(menu("Vista") {
            item(dtr("Ajustar"), "ctrl 0") { canvasPanel.fitToScreen() }
            item("Zoom 100%", "ctrl 1") { canvasPanel.setZoomCentered(1.0) }
            addSeparator()
            toggle(dtr("Reglas"), showRulers) { showRulers = it; savePrefs(); canvasPanel.repaint() }
            toggle(dtr("Guías"), showGuides) { showGuides = it; savePrefs(); canvasPanel.repaint() }
            toggle(dtr("Píxeles"), showPixelGrid) { showPixelGrid = it; savePrefs(); canvasPanel.repaint() }
            toggle(dtr("Lupa"), loupeEnabled) { loupeEnabled = it; savePrefs(); canvasPanel.repaint() }
            addSeparator()
            item(dtr("Apariencia y Tema") + "…") { openAppearanceDialog() }
            item(dtr("Idioma") + "…") { openLanguageDialog() }
        })
        mb.add(menu("Ayuda") {
            item(dtr("Atajos de teclado") + "…") { DesktopShortcutsDialog(this@PhotonDesktopFrame).isVisible = true }
            item(dtr("App Android (QR)") + "…") { DesktopQrDialog(this@PhotonDesktopFrame).isVisible = true }
            item(dtr("Buscar actualizaciones") + "…") { checkForUpdates(manual = true) }
            addSeparator()
            item("Acerca de Photon BMP") {
                JOptionPane.showMessageDialog(
                    this@PhotonDesktopFrame,
                    "Photon BMP · Windows CAD Studio\nVersión: ${DesktopUpdateManager.currentVersionName} (code ${DesktopUpdateManager.currentVersionCode})\n\nEstudio pixel-exacto 8-bit sin anti-aliasing.\nhttps://github.com/vn-1993/photon-bmp",
                    "Acerca de",
                    JOptionPane.INFORMATION_MESSAGE,
                )
            }
        })
        menuBarRef = mb
        jMenuBar = mb
        mb.revalidate()
    }

    private fun rebuildRow1Toolbar() {
        val tc = DesktopThemeManager.colors
        row1Bar.removeAll()
        fun iconBtn(tip: String, icon: DesktopActionIcon, accent: Color = tc.textPrimary, label: String = "", bg: Color = tc.surfaceElevated, onClick: () -> Unit): FlatButton {
            return FlatButton(label, DesktopIcons.action(icon, 15, accent), bg = bg, fg = if (bg == tc.surfaceElevated) tc.textPrimary else Color.WHITE, borderColor = tc.border, cornerRadius = 6).apply {
                toolTipText = tip
                margin = java.awt.Insets(3, if (label.isEmpty()) 5 else 7, 3, if (label.isEmpty()) 5 else 7)
                iconTextGap = 4
                font = Font("Segoe UI", Font.BOLD, 11)
                addActionListener { onClick() }
            }
        }
        fun sep() = row1Bar.add(Box.createHorizontalStrut(4))

        row1Bar.add(iconBtn(dtr("Inicio"), DesktopActionIcon.HOME, tc.accent, dtr("Inicio")) { homePanel.setStudioOpen(true); cards.show(rootCards, "HOME") })
        row1Bar.add(iconBtn(dtr("Nuevo lienzo") + " (Ctrl+N)", DesktopActionIcon.NEW) { showNewCanvasDialog() })
        row1Bar.add(iconBtn(dtr("Abrir") + " (Ctrl+O)", DesktopActionIcon.OPEN) { showOpenFileDialog() })
        row1Bar.add(iconBtn(dtr("Importar encima"), DesktopActionIcon.IMPORT_OVERLAY) { showConvertDialogFromPicker(DesktopConvertDialog.Mode.OVERLAY_IMPORT) })
        row1Bar.add(iconBtn(dtr("Convertir a BMP"), DesktopActionIcon.CONVERT_BMP, tc.accent) { showConvertDialogFromPicker(DesktopConvertDialog.Mode.BASE_CONVERSION) })
        row1Bar.add(iconBtn(dtr("Guardar") + " (Ctrl+S)", DesktopActionIcon.SAVE, Color.WHITE, dtr("Guardar"), Color(5, 150, 105)) { autoSaveBmpToPicturesPhoton() })
        row1Bar.add(iconBtn(dtr("Guardar RLE8"), DesktopActionIcon.SAVE_RLE8, Color(45, 212, 191)) { showSaveBmpDialog(true) })
        row1Bar.add(iconBtn("Nube / Drive / WebDAV (Ctrl+Shift+C)", DesktopActionIcon.CLOUD, tc.accent, "Nube") { openCloudStorageDialog() })
        sep()
        row1Bar.add(iconBtn(dtr("Deshacer") + " (Ctrl+Z)", DesktopActionIcon.UNDO) { undo() })
        row1Bar.add(iconBtn(dtr("Rehacer") + " (Ctrl+Y)", DesktopActionIcon.REDO) { redo() })
        sep()
        row1Bar.add(iconBtn("Zoom -", DesktopActionIcon.ZOOM_OUT) { canvasPanel.setZoomCentered(canvasPanel.zoom / 1.35) })
        row1Bar.add(iconBtn(dtr("Ajustar") + " (Ctrl+0)", DesktopActionIcon.ZOOM_FIT) { canvasPanel.fitToScreen() })
        row1Bar.add(iconBtn("Zoom +", DesktopActionIcon.ZOOM_IN) { canvasPanel.setZoomCentered(canvasPanel.zoom * 1.35) })
        row1Bar.add(iconBtn(dtr("Lupa"), DesktopActionIcon.LOUPE, if (loupeEnabled) tc.accent else tc.textMuted) { loupeEnabled = !loupeEnabled; savePrefs(); rebuildRow1Toolbar(); canvasPanel.repaint() })
        row1Bar.add(iconBtn(dtr("Reglas"), DesktopActionIcon.RULERS, if (showRulers) tc.accent else tc.textMuted) { showRulers = !showRulers; savePrefs(); rebuildRow1Toolbar(); canvasPanel.repaint() })
        row1Bar.add(iconBtn(dtr("Guías"), DesktopActionIcon.GUIDES, if (showGuides) tc.accent else tc.textMuted) { showGuides = !showGuides; savePrefs(); rebuildRow1Toolbar(); canvasPanel.repaint() })
        row1Bar.add(iconBtn(dtr("Píxeles"), DesktopActionIcon.PIXEL_GRID, if (showPixelGrid) tc.accent else tc.textMuted) { showPixelGrid = !showPixelGrid; savePrefs(); rebuildRow1Toolbar(); canvasPanel.repaint() })
        sep()
        val mirrorText = when (mirrorMode) {
            DesktopMirrorMode.NONE -> dtr("Espejo")
            DesktopMirrorMode.FACE -> "360|360"
            DesktopMirrorMode.CYLINDER -> "720|720"
        }
        row1Bar.add(iconBtn(dtr("Espejo"), DesktopActionIcon.MIRROR, if (mirrorMode != DesktopMirrorMode.NONE) Color.WHITE else tc.textMuted, mirrorText, if (mirrorMode != DesktopMirrorMode.NONE) tc.accentBg else tc.surfaceElevated) {
            mirrorMode = when (mirrorMode) {
                DesktopMirrorMode.NONE -> DesktopMirrorMode.FACE
                DesktopMirrorMode.FACE -> DesktopMirrorMode.CYLINDER
                DesktopMirrorMode.CYLINDER -> DesktopMirrorMode.NONE
            }
            rebuildRow1Toolbar(); updateBadgesAndStats(); canvasPanel.repaint()
        })
        sep()
        row1Bar.add(iconBtn(dtr("Perfección"), DesktopActionIcon.PERFECTION, Color(232, 121, 249), dtr("Perfección")) { openPerfectionDialog() })
        row1Bar.add(iconBtn(dtr("Refinar Bordes"), DesktopActionIcon.CLEANUP, Color(56, 189, 248), dtr("Refinar Bordes")) { openCleanupDialog(DesktopCleanupMode.DEJAG) })
        row1Bar.add(iconBtn(dtr("Contorno"), DesktopActionIcon.CLEANUP, Color(251, 191, 36), dtr("Contorno")) { openContourDialog(activeColorIdx) })
        row1Bar.add(iconBtn("PowerTRACE", DesktopActionIcon.VECTORIZE, Color(167, 139, 250), dtr("Vectorizar")) { openVectorizePicker() })
        row1Bar.add(iconBtn(dtr("Patterns") + " (P)", DesktopActionIcon.PATTERNS, tc.accent, dtr("Patterns")) { openPatternLibrary() })
        row1Bar.add(iconBtn(dtr("Recortar"), DesktopActionIcon.CROP, tc.success) { openCropDialog() })
        row1Bar.add(iconBtn("Quitar pasadas / agujas", DesktopActionIcon.CROP, Color(251, 191, 36), "Pas/Ag") { openRemoveCoursesNeedlesDialog() })
        row1Bar.add(iconBtn("Doble espejo por color (361–720 ◀ | ▶ 721–1080)", DesktopActionIcon.MIRROR, Color(56, 189, 248), "2× Espejo") { startDoubleMirrorColorPick() })
        row1Bar.revalidate(); row1Bar.repaint()
    }

    private fun rebuildRow2PropertyBar() {
        val tc = DesktopThemeManager.colors
        row2Bar.removeAll()
        row2Bar.add(FlatButton(if (paletteMode == DesktopPaletteMode.TOP2) "TOP2.cfg" else "EVO.cfg", bg = if (paletteMode == DesktopPaletteMode.TOP2) tc.accentBg else Color(124, 58, 237), cornerRadius = 5).apply {
            font = Font("Consolas", Font.BOLD, 11); margin = java.awt.Insets(2, 7, 2, 7)
            addActionListener { onTogglePaletteMode() }
        })
        row2Bar.add(JLabel("${dtr("Grosor")}:").apply { foreground = tc.textMuted; font = Font("Segoe UI", Font.PLAIN, 11) })
        for (p in listOf(1, 2, 4, 8, 16)) {
            val active = strokeWidth == p
            row2Bar.add(FlatButton("$p", bg = if (active) tc.accentBg else tc.surfaceElevated, fg = if (active) Color.WHITE else tc.textPrimary, borderColor = if (active) tc.accent else tc.border, cornerRadius = 4).apply {
                margin = java.awt.Insets(1, 6, 1, 6); font = Font("Consolas", Font.BOLD, 11)
                addActionListener { strokeWidth = p; rebuildRow2PropertyBar() }
            })
        }
        val spin = JSpinner(SpinnerNumberModel(strokeWidth.coerceIn(1, 60), 1, 60, 1)).apply {
            preferredSize = Dimension(56, 24)
            addChangeListener { strokeWidth = value as Int }
        }
        row2Bar.add(spin)
        row2Bar.add(FlatButton(if (filled) "${dtr("Relleno")}: Sí" else "Borde", bg = if (filled) tc.accentBg else tc.surfaceElevated, fg = if (filled) Color.WHITE else tc.textPrimary, cornerRadius = 5).apply {
            margin = java.awt.Insets(2, 7, 2, 7); font = Font("Segoe UI", Font.BOLD, 11)
            addActionListener { filled = !filled; rebuildRow2PropertyBar() }
        })
        row2Bar.add(FlatButton("Snap 15°", bg = if (snapAngle) tc.accentBg else tc.surfaceElevated, fg = if (snapAngle) Color.WHITE else tc.textPrimary, cornerRadius = 5).apply {
            margin = java.awt.Insets(2, 7, 2, 7); font = Font("Segoe UI", Font.BOLD, 11)
            addActionListener { snapAngle = !snapAngle; rebuildRow2PropertyBar() }
        })

        // Controles contextuales: Extender rectángulo
        if (activeTool == DesktopTool.RECT || objects.any { it.id in selectedIds && it is DesktopRectObj }) {
            fun ext(lbl: String, m: DesktopRectExtendMode) = FlatButton(lbl, bg = tc.surfaceElevated, fg = tc.accent, borderColor = tc.accent, cornerRadius = 5).apply {
                margin = java.awt.Insets(2, 6, 2, 6); font = Font("Segoe UI", Font.BOLD, 10)
                addActionListener {
                    onObjectsReplaced(objects.map { if (it.id in selectedIds && it is DesktopRectObj) DesktopVectorGeometry.extendRect(it, canvasW, canvasH, m) else it }, "Extender rect")
                }
            }
            row2Bar.add(ext("Alto", DesktopRectExtendMode.FULL_HEIGHT))
            row2Bar.add(ext("Ancho", DesktopRectExtendMode.FULL_WIDTH))
            row2Bar.add(ext("Todo", DesktopRectExtendMode.BOTH))
        }

        // Controles contextuales: Aplicar capa flotante
        if (selectedIds.isNotEmpty() && !pickingAreaBgColor && !pickingDoubleMirrorColor) {
            row2Bar.add(FlatButton("✓ Aplicar capa", bg = Color(5, 150, 105), borderColor = Color(52, 211, 153), cornerRadius = 5).apply {
                margin = java.awt.Insets(2, 7, 2, 7); font = Font("Segoe UI", Font.BOLD, 10)
                addActionListener { onFlattenSelected() }
            })
        }

        // Controles contextuales: Doble espejo por color / Área seleccionada (2 fases + selector de fondo)
        if (pickingDoubleMirrorColor) {
            val mid = canvasW / 2
            val q1i = mid / 2
            val q3i = mid + (canvasW - mid) / 2
            row2Bar.add(JLabel("Doble espejo (${q1i + 1}–$mid ◀ | ▶ ${mid + 1}–$q3i):").apply { foreground = Color(56, 189, 248); font = Font("Segoe UI", Font.BOLD, 11) })
            row2Bar.add(FlatButton("Ambos", bg = if (doubleMirrorSides == DesktopDoubleMirrorSides.BOTH) Color(14, 116, 144) else tc.surfaceElevated, fg = Color.WHITE, borderColor = if (doubleMirrorSides == DesktopDoubleMirrorSides.BOTH) Color(56, 189, 248) else tc.border, cornerRadius = 5).apply {
                margin = java.awt.Insets(2, 7, 2, 7); font = Font("Segoe UI", Font.BOLD, 10)
                addActionListener { doubleMirrorSides = DesktopDoubleMirrorSides.BOTH; rebuildRow2PropertyBar(); canvasPanel.repaint() }
            })
            row2Bar.add(FlatButton("Solo ◀", bg = if (doubleMirrorSides == DesktopDoubleMirrorSides.LEFT_ONLY) Color(14, 116, 144) else tc.surfaceElevated, fg = Color.WHITE, borderColor = if (doubleMirrorSides == DesktopDoubleMirrorSides.LEFT_ONLY) Color(56, 189, 248) else tc.border, cornerRadius = 5).apply {
                margin = java.awt.Insets(2, 7, 2, 7); font = Font("Segoe UI", Font.BOLD, 10)
                addActionListener { doubleMirrorSides = DesktopDoubleMirrorSides.LEFT_ONLY; rebuildRow2PropertyBar(); canvasPanel.repaint() }
            })
            row2Bar.add(FlatButton("Solo ▶", bg = if (doubleMirrorSides == DesktopDoubleMirrorSides.RIGHT_ONLY) Color(180, 83, 9) else tc.surfaceElevated, fg = Color.WHITE, borderColor = if (doubleMirrorSides == DesktopDoubleMirrorSides.RIGHT_ONLY) Color(251, 191, 36) else tc.border, cornerRadius = 5).apply {
                margin = java.awt.Insets(2, 7, 2, 7); font = Font("Segoe UI", Font.BOLD, 10)
                addActionListener { doubleMirrorSides = DesktopDoubleMirrorSides.RIGHT_ONLY; rebuildRow2PropertyBar(); canvasPanel.repaint() }
            })
            row2Bar.add(FlatButton(if (doubleMirrorAsLayer) "Como capa" else "Quemar BMP", bg = if (doubleMirrorAsLayer) Color(5, 150, 105) else Color(180, 83, 9), fg = Color.WHITE, borderColor = if (doubleMirrorAsLayer) Color(52, 211, 153) else Color(251, 191, 36), cornerRadius = 5).apply {
                margin = java.awt.Insets(2, 7, 2, 7); font = Font("Segoe UI", Font.BOLD, 10)
                addActionListener { doubleMirrorAsLayer = !doubleMirrorAsLayer; rebuildRow2PropertyBar() }
            })
            row2Bar.add(FlatButton("Cancelar", bg = Color(127, 29, 29), cornerRadius = 5).apply {
                margin = java.awt.Insets(2, 7, 2, 7); font = Font("Segoe UI", Font.BOLD, 10)
                addActionListener { pickingDoubleMirrorColor = false; doubleMirrorYRange = null; canvasPanel.updateCursorForTool(); rebuildRow2PropertyBar(); canvasPanel.repaint() }
            })
        } else if (pickingAreaBgColor) {
            val domIdx = dominantBgCandidateForArea()
            val domCol = DesktopPalette.colorForIndex(domIdx)
            row2Bar.add(JLabel("Fondo (paleta o dibujo):").apply { foreground = Color(251, 191, 36); font = Font("Segoe UI", Font.BOLD, 11) })
            row2Bar.add(FlatButton("Usar #$domIdx", bg = domCol.awtColor, fg = if ((domCol.r * 299 + domCol.g * 587 + domCol.b * 114) / 1000 > 135) Color.BLACK else Color.WHITE, borderColor = Color.WHITE, cornerRadius = 5).apply {
                margin = java.awt.Insets(2, 7, 2, 7); font = Font("Segoe UI", Font.BOLD, 10)
                addActionListener { onPickAreaBgColor(domIdx) }
            })
            row2Bar.add(FlatButton("Transparente", bg = Color(180, 83, 9), borderColor = Color(251, 191, 36), cornerRadius = 5).apply {
                margin = java.awt.Insets(2, 7, 2, 7); font = Font("Segoe UI", Font.BOLD, 10)
                addActionListener { onPickAreaBgColor(null) }
            })
            row2Bar.add(FlatButton("Cancelar", bg = Color(127, 29, 29), cornerRadius = 5).apply {
                margin = java.awt.Insets(2, 7, 2, 7); font = Font("Segoe UI", Font.BOLD, 10)
                addActionListener { pickingAreaBgColor = false; canvasPanel.updateCursorForTool(); rebuildRow2PropertyBar(); canvasPanel.repaint() }
            })
        } else if (activeTool == DesktopTool.AREA_SELECT || areaSelection != null) {
            val rect = areaSelection
            if (rect != null && rect.confirmed) {
                row2Bar.add(FlatButton("Estirar / Achicar", bg = Color(180, 83, 9), borderColor = Color(251, 191, 36), cornerRadius = 5).apply {
                    margin = java.awt.Insets(2, 7, 2, 7); font = Font("Segoe UI", Font.BOLD, 10)
                    addActionListener {
                        pickingAreaBgColor = true
                        pickingDoubleMirrorColor = false
                        doubleMirrorYRange = null
                        statusLabel.text = "Elige el color de fondo: clic en la paleta o sobre el dibujo"
                        canvasPanel.updateCursorForTool(); rebuildRow2PropertyBar(); canvasPanel.repaint()
                    }
                })
                row2Bar.add(FlatButton("Capturar Pattern", bg = Color(5, 150, 105), borderColor = Color(52, 211, 153), cornerRadius = 5).apply {
                    margin = java.awt.Insets(2, 7, 2, 7); font = Font("Segoe UI", Font.BOLD, 10)
                    addActionListener { openCaptureAreaPatternDialog(rect) }
                })
                row2Bar.add(FlatButton("Quitar pas/ag", bg = Color(124, 58, 237), cornerRadius = 5).apply {
                    margin = java.awt.Insets(2, 7, 2, 7); font = Font("Segoe UI", Font.BOLD, 10)
                    addActionListener { openRemoveCoursesNeedlesDialog(rect) }
                })
                row2Bar.add(FlatButton("Doble espejo", bg = Color(14, 116, 144), borderColor = Color(56, 189, 248), cornerRadius = 5).apply {
                    margin = java.awt.Insets(2, 7, 2, 7); font = Font("Segoe UI", Font.BOLD, 10)
                    addActionListener { startDoubleMirrorColorPick(rect.y to rect.bottom) }
                })
                row2Bar.add(FlatButton("Copiar → Capa", bg = tc.accentBg, cornerRadius = 5).apply {
                    margin = java.awt.Insets(2, 7, 2, 7); font = Font("Segoe UI", Font.BOLD, 10)
                    addActionListener { onExtractAreaToOverlay(rect, false, 0, 0) }
                })
                row2Bar.add(FlatButton("Cortar → Capa", bg = Color(180, 83, 9), cornerRadius = 5).apply {
                    margin = java.awt.Insets(2, 7, 2, 7); font = Font("Segoe UI", Font.BOLD, 10)
                    addActionListener { onExtractAreaToOverlay(rect, true, 0, 0) }
                })
                row2Bar.add(FlatButton("Recortar", bg = Color(5, 150, 105), cornerRadius = 5).apply {
                    margin = java.awt.Insets(2, 7, 2, 7); font = Font("Segoe UI", Font.BOLD, 10)
                    addActionListener {
                        val b = DesktopCropBounds(rect.x, rect.y, rect.right, rect.bottom)
                        baseIdx = DesktopCropEngine.cropIndices(baseIdx, canvasW, canvasH, b)
                        canvasW = b.width; canvasH = b.height; areaSelection = null; dirty = true
                        refreshBackingImage(); pushHistory("Recorte área ${canvasW}×${canvasH}")
                        SwingUtilities.invokeLater { canvasPanel.fitToScreen() }
                    }
                })
                row2Bar.add(FlatButton("Editar marco", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border, cornerRadius = 5).apply {
                    margin = java.awt.Insets(2, 6, 2, 6); font = Font("Segoe UI", Font.BOLD, 10)
                    addActionListener { reopenDesktopAreaFrame() }
                })
                row2Bar.add(FlatButton("✕", bg = Color(127, 29, 29), cornerRadius = 5).apply {
                    margin = java.awt.Insets(2, 6, 2, 6); font = Font("Segoe UI", Font.BOLD, 10)
                    addActionListener { areaSelection = null; pickingAreaBgColor = false; rebuildRow2PropertyBar(); canvasPanel.repaint() }
                })
            } else {
                row2Bar.add(FlatButton("Área entera", bg = tc.surfaceElevated, fg = tc.accent, borderColor = tc.accent, cornerRadius = 5).apply {
                    margin = java.awt.Insets(2, 6, 2, 6); font = Font("Segoe UI", Font.BOLD, 10)
                    addActionListener { selectEntireArea() }
                })
                row2Bar.add(FlatButton("A todo lo ancho", bg = tc.surfaceElevated, fg = tc.accent, borderColor = tc.accent, cornerRadius = 5).apply {
                    margin = java.awt.Insets(2, 6, 2, 6); font = Font("Segoe UI", Font.BOLD, 10)
                    addActionListener { extendAreaFullWidth() }
                })
                row2Bar.add(FlatButton("A todo lo largo", bg = tc.surfaceElevated, fg = tc.accent, borderColor = tc.accent, cornerRadius = 5).apply {
                    margin = java.awt.Insets(2, 6, 2, 6); font = Font("Segoe UI", Font.BOLD, 10)
                    addActionListener { extendAreaFullHeight() }
                })
                if (rect != null) {
                    row2Bar.add(FlatButton("✓ Confirmar (${rect.width}×${rect.height})", bg = Color(5, 150, 105), borderColor = Color(52, 211, 153), cornerRadius = 5).apply {
                        margin = java.awt.Insets(2, 8, 2, 8); font = Font("Segoe UI", Font.BOLD, 10)
                        addActionListener { confirmDesktopAreaSelection() }
                    })
                    row2Bar.add(FlatButton("Cancelar", bg = Color(127, 29, 29), cornerRadius = 5).apply {
                        margin = java.awt.Insets(2, 6, 2, 6); font = Font("Segoe UI", Font.BOLD, 10)
                        addActionListener { areaSelection = null; rebuildRow2PropertyBar(); canvasPanel.repaint() }
                    })
                }
            }
        }

        // Insignia de Pattern activo
        activePattern?.let { pat ->
            row2Bar.add(FlatButton("Pat: ${pat.name} ✕", bg = Color(124, 58, 237), cornerRadius = 5).apply {
                margin = java.awt.Insets(2, 7, 2, 7); font = Font("Segoe UI", Font.BOLD, 10)
                addActionListener { activePattern = null; rebuildRow2PropertyBar(); updateBadgesAndStats() }
            })
        }
        // Insignia de colores protegidos
        if (protectedColors.isNotEmpty()) {
            row2Bar.add(FlatButton("🛡️ ${protectedColors.size} ✕", bg = Color(180, 83, 9), cornerRadius = 5).apply {
                margin = java.awt.Insets(2, 7, 2, 7); font = Font("Segoe UI", Font.BOLD, 10)
                addActionListener { onClearProtections() }
            })
        }
        row2Bar.revalidate(); row2Bar.repaint()
    }

    private fun rebuildLeftToolRail() {
        val tc = DesktopThemeManager.colors
        leftRail.removeAll()
        leftRail.layout = BorderLayout(0, 6)
        val grid = JPanel(GridLayout(0, 2, 4, 4)).apply { isOpaque = false }
        toolButtons.clear()
        for (tool in DesktopTool.entries) {
            val active = tool == activeTool
            val btn = FlatButton("", DesktopIcons.tool(tool, 18, if (active) Color.WHITE else tc.textPrimary), bg = if (active) tc.accentBg else tc.surfaceElevated, borderColor = if (active) tc.accent else tc.border, cornerRadius = 7).apply {
                preferredSize = Dimension(38, 36)
                toolTipText = "${dtr(tool.label)} (${tool.shortcut})"
                addActionListener { setTool(tool) }
            }
            toolButtons[tool] = btn
            grid.add(btn)
        }
        leftRail.add(grid, BorderLayout.NORTH)
        leftRail.preferredSize = Dimension(92, 600)
        leftRail.revalidate(); leftRail.repaint()
    }

    private fun setTool(t: DesktopTool) {
        activeTool = t
        pickingDoubleMirrorColor = false
        doubleMirrorYRange = null
        val tc = DesktopThemeManager.colors
        for ((tool, btn) in toolButtons) {
            val active = tool == t
            btn.fillColor = if (active) tc.accentBg else tc.surfaceElevated
            btn.strokeColor = if (active) tc.accent else tc.border
            btn.icon = DesktopIcons.tool(tool, 18, if (active) Color.WHITE else tc.textPrimary)
        }
        canvasPanel.updateCursorForTool()
        rebuildRow2PropertyBar()
        updateBadgesAndStats()
    }

    private fun updateBadgesAndStats() {
        val parts = ArrayList<String>()
        parts.add("${dtr(activeTool.label)} [${activeTool.shortcut}]")
        if (mirrorMode != DesktopMirrorMode.NONE) parts.add(mirrorMode.label)
        if (protectedColors.isNotEmpty()) parts.add("🛡️${protectedColors.size}")
        activePattern?.let { parts.add("Pat:${it.name}") }
        badgesLabel.text = parts.joinToString(" · ")
        statsLabel.text = "${lastStats.uniqueColors} col · máx ${lastStats.maxPerRow}/pas"
    }

    private fun showZoomMenu() {
        val menu = JPopupMenu()
        for (pct in listOf(25, 50, 100, 200, 400, 800)) {
            menu.add(JMenuItem("$pct%").apply { addActionListener { canvasPanel.setZoomCentered(pct / 100.0) } })
        }
        menu.addSeparator()
        menu.add(JMenuItem(dtr("Ajustar")).apply { addActionListener { canvasPanel.fitToScreen() } })
        menu.show(zoomBtn, 0, -menu.preferredSize.height)
    }

    private fun showStudio() {
        homePanel.setStudioOpen(true)
        cards.show(rootCards, "STUDIO")
    }

    // ── DesktopCanvasHost ───────────────────────────────────────────────

    override fun nextObjectId(): Int = nextObjId++

    override fun sampleCompositeIndex(ix: Int, iy: Int): Int {
        if (ix !in 0 until canvasW || iy !in 0 until canvasH) return 0
        if (objects.isNotEmpty()) {
            val hit = objects.asReversed().firstOrNull { !it.hidden && DesktopVectorGeometry.hitTestObject(it, ix.toFloat(), iy.toFloat(), 0.7f, true) }
            if (hit is DesktopImageOverlayObj) {
                val lx = (((ix - hit.x) / max(1f, hit.w)) * hit.srcWidth).toInt().coerceIn(0, hit.srcWidth - 1)
                val ly = (((iy - hit.y) / max(1f, hit.h)) * hit.srcHeight).toInt().coerceIn(0, hit.srcHeight - 1)
                val pos = ly * hit.srcWidth + lx
                if (pos in hit.colorIndices.indices && (pos !in hit.transparentMask.indices || hit.transparentMask[pos].toInt() == 0)) {
                    return hit.colorIndices[pos].toInt() and 0xFF
                }
            } else if (hit != null) {
                val p = hit.patternFill
                return p?.pattern?.sampleColorIndex(ix, iy, p.color1Idx, p.color2Idx, p.transparentBg) ?: hit.colorIdx
            }
        }
        return baseIdx[iy * canvasW + ix].toInt() and 0xFF
    }

    override fun onEyedropperPick(idx: Int) {
        activeColorIdx = idx and 0xFF
        statusLabel.text = "Color tomado: #$activeColorIdx ${DesktopPalette.colorForIndex(activeColorIdx).name}"
        rightDock.refreshAll()
    }

    override fun onPickAreaBgColor(idx: Int?) {
        val rect = areaSelection ?: return
        val comp = composeForExport()
        val extracted = DesktopAreaSelectionEngine.extractAreaCopy(comp, canvasW, canvasH, rect, palette)
        val next = baseIdx.copyOf()
        if (idx == null) {
            val trans = BooleanArray(next.size)
            DesktopAreaSelectionEngine.cutAreaToTransparent(next, trans, canvasW, canvasH, rect, protectedColors, 11)
        } else {
            DesktopAreaSelectionEngine.fillAreaWithColor(next, null, canvasW, canvasH, rect, idx, protectedColors)
        }
        baseIdx = next
        refreshBackingImage()
        val overlay = DesktopAreaSelectionEngine.toOverlayObject(extracted, nextObjectId(), rect.x.toFloat(), rect.y.toFloat(), "Área (capa)")
        objects = objects + overlay
        selectedIds = setOf(overlay.id)
        areaSelection = null
        pickingAreaBgColor = false
        pickingDoubleMirrorColor = false
        doubleMirrorYRange = null
        dirty = true
        pushHistory("Estirar/achicar área")
        setTool(DesktopTool.SELECT)
        rightDock.refreshAll()
        val bgTxt = if (idx == null) "transparente" else "#$idx ${DesktopPalette.colorForIndex(idx).name}"
        statusLabel.text = "Capa flotante lista (fondo $bgTxt) · Estira/achica y pulsa 'Aplicar capa'"
        canvasPanel.repaint()
    }

    private fun startDoubleMirrorColorPick(yRange: Pair<Int, Int>? = null) {
        if (canvasW < 4 || canvasH <= 0) {
            statusLabel.text = "El lienzo debe medir al menos 4 px de ancho para doble espejo"
            return
        }
        val mid = canvasW / 2
        val q1 = mid / 2
        val q3 = mid + (canvasW - mid) / 2
        val clamped = yRange?.let { (s, e) ->
            val y0 = s.coerceIn(0, canvasH - 1)
            val y1 = e.coerceIn(y0 + 1, canvasH)
            y0 to y1
        }
        pickingDoubleMirrorColor = true
        pickingAreaBgColor = false
        doubleMirrorYRange = clamped
        val bandTxt = clamped?.let { " (Y:${it.first + 1}–${it.second})" } ?: ""
        statusLabel.text = "Doble espejo (${q1 + 1}–$mid ◀ | ▶ ${mid + 1}–$q3)$bandTxt: clic en un color de la paleta o sobre el dibujo"
        canvasPanel.updateCursorForTool()
        rebuildRow2PropertyBar()
        canvasPanel.repaint()
    }

    override fun onPickDoubleMirrorColor(idx: Int) {
        if (canvasW < 4 || canvasH <= 0) return
        val mid = canvasW / 2
        val q1 = mid / 2
        val q3 = mid + (canvasW - mid) / 2
        val target = idx and 0xFF
        val colName = DesktopPalette.colorForIndex(target).name
        val comp = composeForExport()
        val yRange = doubleMirrorYRange
        val res = DesktopAreaSelectionEngine.applyDoubleQuarterColorMirror(
            sourceComposite = comp,
            baseIdx = baseIdx,
            canvasW = canvasW,
            canvasH = canvasH,
            targetColorIdx = target,
            sides = doubleMirrorSides,
            yStart = yRange?.first ?: 0,
            yEndExclusive = yRange?.second ?: canvasH,
            protectedColors = protectedColors,
            asFloatingLayer = doubleMirrorAsLayer,
            palette = palette,
        )
        if (res.totalMirroredCount == 0) {
            statusLabel.text = if (res.skippedProtectedCount > 0) {
                "Destino protegido: ${res.skippedProtectedCount} px bloqueados para #$target $colName. Elige otro color o desprotege."
            } else {
                "No hay píxeles de #$target $colName en ${q1 + 1}–$q3. Clic en otro color."
            }
            canvasPanel.repaint()
            return
        }
        val protNote = if (res.skippedProtectedCount > 0) " (${res.skippedProtectedCount} protegidos omitidos)" else ""
        val extracted = res.overlayPixels
        if (doubleMirrorAsLayer && extracted != null) {
            val ov = DesktopAreaSelectionEngine.toOverlayObject(
                extracted,
                nextObjectId(),
                res.overlayX.toFloat(),
                res.overlayY.toFloat(),
                "Doble espejo #$target",
            )
            objects = objects + ov
            selectedIds = setOf(ov.id)
            if (yRange != null) areaSelection = null
            pickingDoubleMirrorColor = false
            doubleMirrorYRange = null
            dirty = true
            pushHistory("Doble espejo capa #$target")
            setTool(DesktopTool.SELECT)
            statusLabel.text = "Capa #$target ($colName): ${res.leftMirroredCount} px ◀ | ${res.rightMirroredCount} px ▶$protNote · Pulsa 'Aplicar capa'"
        } else {
            baseIdx = res.indices
            refreshBackingImage()
            if (yRange != null) areaSelection = null
            pickingDoubleMirrorColor = false
            doubleMirrorYRange = null
            dirty = true
            pushHistory("Doble espejo #$target")
            statusLabel.text = "✓ Doble espejo #$target ($colName): ${res.leftMirroredCount} px ◀ | ${res.rightMirroredCount} px ▶$protNote"
        }
        rightDock.refreshAll()
        canvasPanel.updateCursorForTool()
        rebuildRow2PropertyBar()
        canvasPanel.repaint()
    }

    override fun onContourPick(idx: Int) {
        openContourDialog(idx)
    }

    override fun onObjectsCreated(created: List<DesktopVectorObject>, selectIds: Set<Int>, label: String) {
        objects = objects + created
        selectedIds = selectIds
        dirty = true
        pushHistory(label)
        rightDock.refreshAll()
        rebuildRow2PropertyBar()
        canvasPanel.repaint()
    }

    override fun onObjectsReplaced(updated: List<DesktopVectorObject>, label: String, recordHistory: Boolean) {
        objects = updated
        if (recordHistory) {
            dirty = true
            pushHistory(label)
            rightDock.refreshAll()
        }
        canvasPanel.repaint()
    }

    override fun onSelectionChanged(ids: Set<Int>) {
        selectedIds = ids
        rightDock.refreshAll()
        rebuildRow2PropertyBar()
        canvasPanel.repaint()
    }

    override fun onAreaSelectionChanged(rect: DesktopAreaSelectionRect?) {
        areaSelection = rect
        rebuildRow2PropertyBar()
        canvasPanel.repaint()
    }

    override fun onExtractAreaToOverlay(rect: DesktopAreaSelectionRect, cutOriginal: Boolean, dx: Int, dy: Int) {
        val comp = if (objects.isNotEmpty()) DesktopHardRasterizer.rasterizeAllToIndexBuffer(baseIdx, canvasW, canvasH, objects, protectedColors) else baseIdx
        val extracted = DesktopAreaSelectionEngine.extractAreaCopy(comp, canvasW, canvasH, rect, palette)
        if (cutOriginal) {
            val next = baseIdx.copyOf()
            val trans = BooleanArray(next.size)
            DesktopAreaSelectionEngine.cutAreaToTransparent(next, trans, canvasW, canvasH, rect, protectedColors, 11)
            baseIdx = next; refreshBackingImage()
        }
        val overlay = DesktopAreaSelectionEngine.toOverlayObject(extracted, nextObjectId(), (rect.x + dx).toFloat(), (rect.y + dy).toFloat(), "Área")
        objects = objects + overlay
        selectedIds = setOf(overlay.id)
        areaSelection = null
        activeTool = DesktopTool.SELECT
        dirty = true
        pushHistory("Extraer área")
        setTool(DesktopTool.SELECT)
        rightDock.refreshAll()
        canvasPanel.repaint()
    }

    override fun onFloodFill(ix: Int, iy: Int, global: Boolean) {
        val next = baseIdx.copyOf()
        val boundary = if (objects.isNotEmpty()) DesktopHardRasterizer.rasterizeAllToIndexBuffer(baseIdx, canvasW, canvasH, objects, protectedColors) else next
        val changed = if (global) {
            DesktopHardRasterizer.floodFillGlobalColor(next, canvasW, canvasH, ix, iy, activeColorIdx, activePatternFill, protectedColors, boundary)
        } else {
            DesktopHardRasterizer.floodFillArea(next, canvasW, canvasH, ix, iy, activeColorIdx, activePatternFill, protectedColors, boundary, mirrorMode)
        }
        if (changed > 0) {
            baseIdx = next; dirty = true
            refreshBackingImage(); pushHistory(if (global) "Relleno color ($changed px)" else "Relleno área ($changed px)")
            statusLabel.text = "Relleno aplicado: $changed px"
            rightDock.refreshAll()
        }
    }

    override fun onCursorMoved(ix: Int, iy: Int, zoom: Double, dimHud: String?) {
        val valid = ix in 0 until canvasW && iy in 0 until canvasH
        val ci = if (valid) sampleCompositeIndex(ix, iy) else -1
        val idxStr = if (ci >= 0) {
            val c = DesktopPalette.colorForIndex(ci)
            cursorSwatch.background = c.awtColor
            "#${c.idx} ${c.name}"
        } else "—"
        val hud = dimHud?.let { " | $it" } ?: ""
        coordsLabel.text = "${canvasW}×${canvasH} | X:$ix, Y:$iy | $idxStr$hud"
        zoomBtn.text = "${(zoom * 100).roundToInt()}%"
    }

    override fun onViewportChanged() {
        rightDock.refreshMinimapOnly()
    }

    override fun onContextAction(action: String, targetColorIdx: Int?) {
        when (action) {
            "duplicate" -> onDuplicateSelected()
            "flip_h", "flip_v", "rotate_90" -> onTransformSelected(action)
            "front" -> {
                val sel = objects.filter { it.id in selectedIds }
                onObjectsReplaced(objects.filterNot { it.id in selectedIds } + sel, "Traer al frente")
            }
            "back" -> {
                val sel = objects.filter { it.id in selectedIds }
                onObjectsReplaced(sel + objects.filterNot { it.id in selectedIds }, "Enviar atrás")
            }
            "flatten_sel" -> onFlattenSelected()
            "delete" -> deleteSelected()
            "contour_color" -> if (targetColorIdx != null) openContourDialog(targetColorIdx)
            "toggle_protect" -> if (targetColorIdx != null) onToggleProtectColor(targetColorIdx)
            "fit" -> canvasPanel.fitToScreen()
            "zoom_100" -> canvasPanel.setZoomCentered(1.0)
        }
    }

    // ── DesktopDockCallbacks ────────────────────────────────────────────

    override fun getViewportCenterAndSize(): DoubleArray {
        val off = if (showRulers) 24.0 else 0.0
        val vw = (canvasPanel.width - off) / canvasPanel.zoom
        val vh = (canvasPanel.height - off) / canvasPanel.zoom
        return doubleArrayOf(-canvasPanel.panX / canvasPanel.zoom + vw / 2.0, -canvasPanel.panY / canvasPanel.zoom + vh / 2.0, vw, vh)
    }

    override fun onTogglePaletteMode() {
        paletteMode = if (paletteMode == DesktopPaletteMode.TOP2) DesktopPaletteMode.EVO else DesktopPaletteMode.TOP2
        rebuildRow2PropertyBar(); rightDock.refreshAll()
    }

    override fun onPickPrimaryColor(idx: Int) {
        if (pickingAreaBgColor) {
            onPickAreaBgColor(idx and 0xFF)
            return
        }
        if (pickingDoubleMirrorColor) {
            onPickDoubleMirrorColor(idx and 0xFF)
            return
        }
        activeColorIdx = idx and 0xFF
        if (selectedIds.isNotEmpty()) {
            onObjectsReplaced(objects.map { if (it.id in selectedIds) it.withColorIdx(activeColorIdx) else it }, "Recolorear")
        }
        rightDock.refreshAll()
    }

    override fun onPickSecondaryColor(idx: Int) {
        secondaryColorIdx = idx and 0xFF
        rightDock.refreshAll()
    }

    override fun onSwapColors() {
        val t = activeColorIdx; activeColorIdx = secondaryColorIdx; secondaryColorIdx = t
        rightDock.refreshAll()
    }

    override fun onToggleProtectColor(idx: Int) {
        if (!protectedColors.add(idx)) protectedColors.remove(idx)
        updateBadgesAndStats(); rebuildRow2PropertyBar(); rightDock.refreshAll()
    }

    override fun onProtectAllOthers(keepIdx: Int) {
        protectedColors.clear()
        DesktopEdgeCleanupEngine.detectCanvasColors(baseIdx, 64).forEach { (ci, _) -> if (ci != keepIdx) protectedColors.add(ci) }
        updateBadgesAndStats(); rebuildRow2PropertyBar(); rightDock.refreshAll()
    }

    override fun onProtectUsedColors() {
        DesktopEdgeCleanupEngine.detectCanvasColors(baseIdx, 64).forEach { (ci, _) -> protectedColors.add(ci) }
        updateBadgesAndStats(); rebuildRow2PropertyBar(); rightDock.refreshAll()
    }

    override fun onClearProtections() {
        protectedColors.clear()
        updateBadgesAndStats(); rebuildRow2PropertyBar(); rightDock.refreshAll()
    }

    override fun onContourColor(idx: Int) = openContourDialog(idx)

    override fun onReplaceColorWithActive(targetIdx: Int) {
        if (targetIdx == activeColorIdx || targetIdx in protectedColors) return
        val next = baseIdx.copyOf()
        val changed = DesktopDrawingEngine.replaceColorGlobal(next, targetIdx, activeColorIdx, protectedColors)
        if (changed > 0) {
            baseIdx = next; dirty = true; refreshBackingImage()
            pushHistory("Reemplazar #$targetIdx → #$activeColorIdx ($changed px)")
            rightDock.refreshAll()
        }
    }

    override fun onSelectObject(id: Int, ctrl: Boolean) {
        selectedIds = if (ctrl) (if (id in selectedIds) selectedIds - id else selectedIds + id) else setOf(id)
        rightDock.refreshAll(); rebuildRow2PropertyBar(); canvasPanel.repaint()
    }

    override fun onToggleObjectVisible(id: Int) {
        onObjectsReplaced(objects.map { if (it.id == id) it.withHidden(!it.hidden) else it }, "Visibilidad")
    }

    override fun onToggleObjectLocked(id: Int) {
        onObjectsReplaced(objects.map { if (it.id == id) it.withLocked(!it.locked) else it }, "Bloqueo")
    }

    override fun onMoveObjectZ(id: Int, delta: Int) {
        val idx = objects.indexOfFirst { it.id == id }
        val target = (idx + delta).coerceIn(0, objects.lastIndex)
        if (idx < 0 || idx == target) return
        val list = objects.toMutableList()
        val item = list.removeAt(idx)
        list.add(target, item)
        onObjectsReplaced(list, "Orden Z")
    }

    override fun onDeleteObject(id: Int) {
        objects = objects.filterNot { it.id == id }
        selectedIds = selectedIds - id
        dirty = true; pushHistory("Eliminar objeto"); rightDock.refreshAll(); canvasPanel.repaint()
    }

    override fun onGroupSelected() {
        if (selectedIds.size < 2) return
        val gid = nextGroupId++
        onObjectsReplaced(objects.map { if (it.id in selectedIds) it.withGroupId(gid) else it }, "Agrupar")
    }

    override fun onUngroupSelected() {
        onObjectsReplaced(objects.map { if (it.id in selectedIds) it.withGroupId(null) else it }, "Desagrupar")
    }

    override fun onDuplicateSelected() {
        val copies = objects.filter { it.id in selectedIds }.map { it.duplicated(nextObjectId(), 20f) }
        if (copies.isNotEmpty()) onObjectsCreated(copies, copies.map { it.id }.toSet(), "Duplicar")
    }

    override fun onFlattenSelected() {
        val toFlat = objects.filter { it.id in selectedIds }
        if (toFlat.isEmpty()) return
        baseIdx = DesktopHardRasterizer.rasterizeAllToIndexBuffer(baseIdx, canvasW, canvasH, toFlat, protectedColors)
        objects = objects.filterNot { it.id in selectedIds }
        selectedIds = emptySet(); dirty = true
        refreshBackingImage(); pushHistory("Aplanar selección"); rightDock.refreshAll()
    }

    override fun onFlattenAll() {
        if (objects.isEmpty()) return
        baseIdx = DesktopHardRasterizer.rasterizeAllToIndexBuffer(baseIdx, canvasW, canvasH, objects, protectedColors)
        objects = emptyList(); selectedIds = emptySet(); dirty = true
        refreshBackingImage(); pushHistory("Aplanar todo"); rightDock.refreshAll()
    }

    override fun onUpdateSelectedBox(x: Float, y: Float, w: Float, h: Float, rotDeg: Float, strokeW: Int, filled: Boolean) {
        val rad = Math.toRadians(rotDeg.toDouble()).toFloat()
        onObjectsReplaced(objects.map { o ->
            if (o.id in selectedIds && o is DesktopBoxVectorObject) {
                o.withBox(x, y, w, h, rad).withStrokeWidth(strokeW).withFilled(filled)
            } else o
        }, "Inspector")
    }

    override fun onTransformSelected(action: String) {
        val sel = objects.filter { it.id in selectedIds }
        if (sel.isEmpty()) return
        val transformed = when (action) {
            "flip_h" -> DesktopVectorGeometry.flipObjectsHorizontalAroundCenter(sel)
            "flip_v" -> DesktopVectorGeometry.flipObjectsVerticalAroundCenter(sel)
            "rotate_90" -> DesktopVectorGeometry.rotateObjectsAroundCenter(sel, (PI / 2.0).toFloat())
            else -> sel
        }.associateBy { it.id }
        onObjectsReplaced(objects.map { transformed[it.id] ?: it }, "Transformar")
    }

    override fun onSaveOverlayAsPattern(obj: DesktopImageOverlayObj) {
        val name = JOptionPane.showInputDialog(this, "Nombre del Pattern:", obj.name) ?: return
        val w = obj.srcWidth.coerceIn(2, 128); val h = obj.srcHeight.coerceIn(2, 128)
        val cid = "c_${w}x${h}"
        if (patternContainers.none { it.id == cid }) patternContainers.add(DesktopPatternContainer(cid, "${w}×${h}", w, h, false))
        val pat = DesktopImageImportProcessor.overlayToStitchPattern(obj, "pat_${System.currentTimeMillis()}", cid, name.ifBlank { obj.name }, w, h)
        stitchPatterns.add(pat)
        DesktopPatternStore.save(patternContainers, stitchPatterns)
        statusLabel.text = "Pattern guardado: ${pat.name} (${w}×${h})"
    }

    override fun onNavigateMinimap(imgX: Double, imgY: Double) = canvasPanel.centerOnImg(imgX, imgY)

    // ── Diálogos de estudio ─────────────────────────────────────────────

    private fun openAppearanceDialog() {
        DesktopAppearanceDialog(this, DesktopThemeManager.currentPreset, DesktopThemeManager.currentBackdrop, showRulers, showGuides, showPixelGrid, loupeEnabled) { theme, backdrop, r, g, pg, l ->
            showRulers = r; showGuides = g; showPixelGrid = pg; loupeEnabled = l
            DesktopThemeManager.apply(theme, backdrop, this)
            prefs = prefs.copy(theme = theme, backdrop = backdrop, showRulers = r, showGuides = g, showPixelGrid = pg, loupeEnabled = l)
            DesktopPreferences.save(prefs)
            refreshChromeThemeAndLanguage()
        }.isVisible = true
    }

    private fun openLanguageDialog() {
        DesktopLanguageDialog(this, DesktopI18n.currentLanguage) { lang ->
            DesktopI18n.currentLanguage = lang
            prefs = prefs.copy(language = lang)
            DesktopPreferences.save(prefs)
            refreshChromeThemeAndLanguage()
        }.isVisible = true
    }

    private fun openPatternLibrary() {
        DesktopPatternLibraryDialog(this, patternContainers, stitchPatterns, palette, activeColorIdx, secondaryColorIdx, activePattern?.id, { pat, c1, c2 ->
            activePattern = pat; activeColorIdx = c1; secondaryColorIdx = c2
            rebuildRow2PropertyBar(); updateBadgesAndStats(); rightDock.refreshAll()
        }, {
            DesktopPatternStore.save(patternContainers, stitchPatterns)
        }).isVisible = true
    }

    private fun openCloudStorageDialog() {
        DesktopCloudDialog(
            owner = this,
            currentFileName = fileName,
            buildCurrentBmpBytes = { rle8 ->
                val buf = composeForExport()
                if (rle8) DesktopBmpCodec.encode8BitBmpRle8(canvasW, canvasH, buf, palette)
                else DesktopBmpCodec.encode8BitBmp(canvasW, canvasH, buf, palette)
            },
            onOpenDownloadedBytes = { name, bytes -> openBytesSmart(name, bytes) },
            exportPatternsJson = { DesktopCloudClient.encodePatternsToSharedJson(patternContainers, stitchPatterns) },
            importPatternsJson = { jsonText ->
                val parsed = DesktopCloudClient.decodePatternsFromSharedJson(jsonText)
                if (parsed == null) 0 else {
                    val (incContainers, incPatterns) = parsed
                    var added = 0
                    for (c in incContainers) {
                        if (patternContainers.none { it.id == c.id }) {
                            patternContainers.add(c)
                        }
                    }
                    for (p in incPatterns) {
                        if (p.id.startsWith("starter_")) continue
                        val idx = stitchPatterns.indexOfFirst { it.id == p.id }
                        if (idx >= 0) stitchPatterns[idx] = p else stitchPatterns.add(p)
                        added++
                    }
                    DesktopPatternStore.save(patternContainers, stitchPatterns)
                    rightDock.refreshAll()
                    added
                }
            },
        ).isVisible = true
    }

    private fun openBytesSmart(rawName: String, bytes: ByteArray) {
        val baseName = rawName.substringBeforeLast('.').ifBlank { "diseno_nube" }
        val isBmpMagic = bytes.size >= 2 && bytes[0] == 'B'.code.toByte() && bytes[1] == 'M'.code.toByte()
        if (isBmpMagic || rawName.endsWith(".bmp", ignoreCase = true)) {
            val dec = DesktopBmpCodec.decodeImageBytes(bytes, allowEvo = paletteMode == DesktopPaletteMode.EVO)
            if (dec != null) {
                applyDecodedCanvas(baseName, dec, "Abierto desde nube: $rawName")
                return
            }
        }
        val opts = arrayOf("Convertir a lienzo BMP", "Importar como capa encima", "Vectorizar (PowerTRACE)", "Cancelar")
        when (JOptionPane.showOptionDialog(this, "¿Cómo deseas abrir $rawName?", "Abrir desde nube", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, opts, opts[0])) {
            0 -> {
                val draft = DesktopImageImportProcessor.prepareBaseConversion(bytes, rawName, 5, true, 0, 0, paletteMode == DesktopPaletteMode.EVO) ?: return
                DesktopConvertDialog(this, DesktopConvertDialog.Mode.BASE_CONVERSION, draft, palette, paletteMode == DesktopPaletteMode.EVO, { buf, nw, nh, evo ->
                    paletteMode = if (evo) DesktopPaletteMode.EVO else DesktopPaletteMode.TOP2
                    fileName = baseName
                    canvasW = nw; canvasH = nh; baseIdx = buf; objects = emptyList(); selectedIds = emptySet(); dirty = true
                    refreshBackingImage(); pushHistory("Convertir $rawName")
                    showStudio(); SwingUtilities.invokeLater { canvasPanel.fitToScreen() }
                }, {}).isVisible = true
            }
            1 -> {
                val draft = DesktopImageImportProcessor.prepareFromBytes(bytes, rawName, 5, true, paletteMode == DesktopPaletteMode.EVO) ?: return
                DesktopConvertDialog(this, DesktopConvertDialog.Mode.OVERLAY_IMPORT, draft, palette, paletteMode == DesktopPaletteMode.EVO, { _, _, _, _ -> }, { overlay ->
                    val obj = overlay.copy(id = nextObjectId(), x = max(0f, (canvasW - overlay.w) / 2f), y = max(0f, (canvasH - overlay.h) / 2f))
                    onObjectsCreated(listOf(obj), setOf(obj.id), "Importar $rawName")
                    showStudio()
                }).isVisible = true
            }
            2 -> {
                val draft = DesktopImageImportProcessor.prepareFromBytes(bytes, rawName, 6, true, paletteMode == DesktopPaletteMode.EVO) ?: return
                openVectorizeDialog(draft)
            }
        }
    }

    private fun openCropDialog() {
        DesktopCropDialog(this, composeForExport(), canvasW, canvasH, palette) { cropped, bounds ->
            canvasW = bounds.width; canvasH = bounds.height; baseIdx = cropped; dirty = true
            if (objects.isNotEmpty()) { objects = emptyList(); selectedIds = emptySet() }
            refreshBackingImage(); pushHistory("Recortar ${canvasW}×${canvasH}")
            rightDock.refreshAll()
            SwingUtilities.invokeLater { canvasPanel.fitToScreen() }
        }.isVisible = true
    }

    private fun openRemoveCoursesNeedlesDialog(initialArea: DesktopAreaSelectionRect? = null) {
        val beforeW = canvasW; val beforeH = canvasH
        DesktopRemoveCoursesNeedlesDialog(this, composeForExport(), canvasW, canvasH, palette, initialArea) { res, axis ->
            canvasW = res.newWidth; canvasH = res.newHeight; baseIdx = res.indices; dirty = true
            objects = emptyList(); selectedIds = emptySet(); areaSelection = null; pickingAreaBgColor = false; pickingDoubleMirrorColor = false; doubleMirrorYRange = null
            refreshBackingImage()
            val lbl = if (axis == DesktopKnitRemoveAxis.COURSES_Y) "pasadas" else "agujas"
            pushHistory("Quitar ${res.removedCount} $lbl (${canvasW}×${canvasH})")
            statusLabel.text = "Lienzo: ${beforeW}×${beforeH} → ${canvasW}×${canvasH} (-${res.removedCount} $lbl)"
            rightDock.refreshAll(); rebuildRow2PropertyBar()
            SwingUtilities.invokeLater { canvasPanel.fitToScreen() }
        }.isVisible = true
    }

    private fun openCaptureAreaPatternDialog(rect: DesktopAreaSelectionRect) {
        val nameField = JTextField("Área ${rect.width}×${rect.height}", 20)
        val wSp = JSpinner(SpinnerNumberModel(rect.width.coerceIn(1, DesktopPatternLimits.MAX_WIDTH), 1, DesktopPatternLimits.MAX_WIDTH, 1))
        val hSp = JSpinner(SpinnerNumberModel(rect.height.coerceIn(1, DesktopPatternLimits.MAX_HEIGHT), 1, DesktopPatternLimits.MAX_HEIGHT, 1))
        val exactBtn = FlatButton("Exacta (${rect.width}×${rect.height})", bg = DesktopThemeManager.colors.surfaceElevated, fg = DesktopThemeManager.colors.accent, borderColor = DesktopThemeManager.colors.accent).apply {
            addActionListener { wSp.value = rect.width; hSp.value = rect.height }
        }
        val panel = JPanel(GridLayout(0, 2, 8, 6)).apply {
            add(JLabel("Nombre:")); add(nameField)
            add(JLabel("Ancho (ag):")); add(wSp)
            add(JLabel("Alto (pas):")); add(hSp)
            add(JLabel("Sin límite 128 ni 1:1")); add(exactBtn)
        }
        if (JOptionPane.showConfirmDialog(this, panel, "Capturar Pattern del área", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return
        val outW = (wSp.value as Int).coerceIn(1, DesktopPatternLimits.MAX_WIDTH)
        val outH = (hSp.value as Int).coerceIn(1, DesktopPatternLimits.MAX_HEIGHT)
        val cleanName = nameField.text.trim().ifEmpty { "Área ${outW}×${outH}" }
        val compSnap = composeForExport().copyOf()
        val wSnap = canvasW; val hSnap = canvasH; val palSnap = palette.copyOf()
        statusLabel.text = "Guardando pattern $cleanName (${outW}×${outH})…"
        object : SwingWorker<DesktopStitchPattern, Void>() {
            override fun doInBackground(): DesktopStitchPattern {
                val extracted = DesktopAreaSelectionEngine.extractAreaCopy(compSnap, wSnap, hSnap, rect, palSnap)
                val cid = "c_${outW}x${outH}"
                val pat = DesktopAreaSelectionEngine.extractedToStitchPattern(
                    extracted = extracted,
                    patternId = "pat_${System.currentTimeMillis()}",
                    containerId = cid,
                    name = cleanName,
                    targetW = outW,
                    targetH = outH,
                )
                return pat
            }
            override fun done() {
                val pat = runCatching { get() }.getOrNull() ?: run {
                    statusLabel.text = "Error al capturar pattern"
                    return
                }
                if (patternContainers.none { it.id == pat.containerId }) {
                    patternContainers.add(DesktopPatternContainer(pat.containerId, "${outW}×${outH}", outW, outH, false))
                }
                stitchPatterns.add(pat)
                val gzNote = if (outW.toLong() * outH.toLong() > DesktopPatternLimits.BINARY_STORAGE_THRESHOLD) " · GZIP" else ""
                statusLabel.text = "Guardando archivos$gzNote…"
                object : SwingWorker<Unit, Void>() {
                    override fun doInBackground() {
                        DesktopPatternStore.save(patternContainers, stitchPatterns)
                    }
                    override fun done() {
                        statusLabel.text = "Pattern '$cleanName' (${outW}×${outH}$gzNote) guardado"
                        rightDock.refreshAll()
                    }
                }.execute()
            }
        }.execute()
    }

    private fun openPerfectionDialog() {
        DesktopPerfectionDialog(this, composeForExport(), canvasW, canvasH, palette, protectedColors.toSet()) { newIdx, nw, nh, changed ->
            canvasW = nw; canvasH = nh; baseIdx = newIdx; dirty = true
            if (objects.isNotEmpty()) { objects = emptyList(); selectedIds = emptySet() }
            refreshBackingImage(); pushHistory("Perfección ($changed px)")
            rightDock.refreshAll()
            showStudio(); SwingUtilities.invokeLater { canvasPanel.fitToScreen() }
        }.isVisible = true
    }

    private fun openCleanupDialog(mode: DesktopCleanupMode) {
        DesktopCleanupDialog(this, composeForExport(), canvasW, canvasH, palette, protectedColors.toSet(), mode) { newIdx, label ->
            baseIdx = newIdx; dirty = true
            if (objects.isNotEmpty()) { objects = emptyList(); selectedIds = emptySet() }
            refreshBackingImage(); pushHistory(label)
            rightDock.refreshAll()
        }.isVisible = true
    }

    private fun openContourDialog(targetIdx: Int) {
        DesktopContourDialog(this, composeForExport(), canvasW, canvasH, palette, targetIdx, activeColorIdx, protectedColors) { outIdx, t, c, protUpdated, changed ->
            protectedColors.clear(); protectedColors.addAll(protUpdated)
            baseIdx = outIdx; dirty = true
            if (objects.isNotEmpty()) { objects = emptyList(); selectedIds = emptySet() }
            refreshBackingImage()
            pushHistory("Contorno #$t → #$c ($changed px)")
            statusLabel.text = "Contorno aplicado: $changed px"
            updateBadgesAndStats(); rebuildRow2PropertyBar(); rightDock.refreshAll()
        }.isVisible = true
    }

    private fun openVectorizePicker() {
        val opts = arrayOf("Lienzo actual", "Abrir imagen externa…", "Cancelar")
        when (JOptionPane.showOptionDialog(this, "¿Qué deseas vectorizar con PowerTRACE?", "Vectorizar", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, opts, opts[0])) {
            0 -> {
                val draft = DesktopVectorTracerEngine.prepareFromIndexedBuffer(composeForExport(), canvasW, canvasH, palette, fileName)
                openVectorizeDialog(draft)
            }
            1 -> {
                val f = pickImageFile("Abrir imagen para Vectorizar") ?: return
                val draft = DesktopImageImportProcessor.prepareFromBytes(f.readBytes(), f.name, 6, true, paletteMode == DesktopPaletteMode.EVO) ?: return
                openVectorizeDialog(draft)
            }
        }
    }

    private fun openVectorizeDialog(draft: DesktopPreparedOverlayImport) {
        DesktopVectorizeDialog(this, draft, palette, { buf, nw, nh ->
            canvasW = nw; canvasH = nh; baseIdx = buf; dirty = true
            if (objects.isNotEmpty()) { objects = emptyList(); selectedIds = emptySet() }
            refreshBackingImage(); pushHistory("Vectorizado → BMP Base"); rightDock.refreshAll(); showStudio()
            SwingUtilities.invokeLater { canvasPanel.fitToScreen() }
        }, { layers ->
            val withIds = layers.map { it.copy(id = nextObjectId()) }
            onObjectsCreated(withIds, withIds.map { it.id }.toSet(), "PowerTRACE (${withIds.size} capas)")
            showStudio()
        }).isVisible = true
    }

    private fun showConvertDialogFromPicker(mode: DesktopConvertDialog.Mode) {
        val f = pickImageFile(if (mode == DesktopConvertDialog.Mode.BASE_CONVERSION) "Convertir imagen a BMP" else "Importar capa encima") ?: return
        openConvertDialogForFile(f, mode)
    }

    private fun openConvertDialogForFile(file: File, mode: DesktopConvertDialog.Mode) {
        val bytes = runCatching { file.readBytes() }.getOrNull() ?: return
        val draft = if (mode == DesktopConvertDialog.Mode.BASE_CONVERSION) {
            DesktopImageImportProcessor.prepareBaseConversion(bytes, file.name, 5, true, 0, 0, paletteMode == DesktopPaletteMode.EVO)
        } else {
            DesktopImageImportProcessor.prepareFromBytes(bytes, file.name, 5, true, paletteMode == DesktopPaletteMode.EVO)
        } ?: return
        DesktopConvertDialog(this, mode, draft, palette, paletteMode == DesktopPaletteMode.EVO, { buf, nw, nh, evo ->
            paletteMode = if (evo) DesktopPaletteMode.EVO else DesktopPaletteMode.TOP2
            fileName = file.nameWithoutExtension
            canvasW = nw; canvasH = nh; baseIdx = buf; objects = emptyList(); selectedIds = emptySet(); dirty = true
            refreshBackingImage(); pushHistory("Convertir ${file.name}")
            prefs = DesktopPreferences.pushRecentFile(prefs, file)
            showStudio(); SwingUtilities.invokeLater { canvasPanel.fitToScreen() }
        }, { overlay ->
            val obj = overlay.copy(id = nextObjectId(), x = max(0f, (canvasW - overlay.w) / 2f), y = max(0f, (canvasH - overlay.h) / 2f))
            onObjectsCreated(listOf(obj), setOf(obj.id), "Importar ${file.name}")
            showStudio()
        }).isVisible = true
    }

    // ── Archivos & Portapapeles ─────────────────────────────────────────

    private fun pickImageFile(dlgTitle: String): File? {
        val fd = FileDialog(this, dlgTitle, FileDialog.LOAD).apply {
            lastDir?.let { directory = it.absolutePath }
            file = "*.bmp;*.png;*.jpg;*.jpeg;*.webp"
        }
        fd.isVisible = true
        val dir = fd.directory ?: return null
        val name = fd.file ?: return null
        return File(dir, name).also { lastDir = it.parentFile }
    }

    private fun showOpenFileDialog() {
        pickImageFile("Abrir BMP o Imagen")?.let { loadFileSmart(it) }
    }

    fun loadFileSmart(file: File) {
        val bytes = runCatching { file.readBytes() }.getOrNull() ?: return
        val native = DesktopBmpCodec.decode8BitBmp(bytes)
        if (native != null && native.isNative8Bit) {
            prefs = DesktopPreferences.pushRecentFile(prefs, file)
            lastDir = file.parentFile
            applyDecodedCanvas(file.nameWithoutExtension, native, "Abierto ${file.name}")
            return
        }
        if (file.extension.equals("bmp", ignoreCase = true)) {
            val dec = DesktopBmpCodec.decodeImageBytes(bytes, allowEvo = paletteMode == DesktopPaletteMode.EVO) ?: return
            prefs = DesktopPreferences.pushRecentFile(prefs, file)
            lastDir = file.parentFile
            applyDecodedCanvas(file.nameWithoutExtension, dec, "Abierto ${file.name}")
            return
        }
        val opts = arrayOf("Convertir a lienzo BMP", "Importar como capa encima", "Vectorizar (PowerTRACE)", "Cancelar")
        when (JOptionPane.showOptionDialog(this, "¿Cómo deseas abrir ${file.name}?", "Abrir imagen", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, opts, opts[0])) {
            0 -> openConvertDialogForFile(file, DesktopConvertDialog.Mode.BASE_CONVERSION)
            1 -> openConvertDialogForFile(file, DesktopConvertDialog.Mode.OVERLAY_IMPORT)
            2 -> {
                val draft = DesktopImageImportProcessor.prepareFromBytes(bytes, file.name, 6, true, paletteMode == DesktopPaletteMode.EVO) ?: return
                openVectorizeDialog(draft)
            }
        }
    }

    private fun applyDecodedCanvas(name: String, dec: DecodedDesktopBmp, status: String) {
        fileName = name; canvasW = dec.width; canvasH = dec.height
        palette = dec.palette; baseIdx = dec.indices
        objects = emptyList(); selectedIds = emptySet(); areaSelection = null; dirty = false
        canvasPanel.clearOverlayCache()
        refreshBackingImage()
        history.clear(); historyPos = -1
        pushHistory(status)
        title = "Photon BMP · $fileName ($canvasW×$canvasH)"
        statusLabel.text = "$status · ${if (dec.isNative8Bit) "BMP 8-bit exacto" else "Cuantizado"} · ${lastStats.uniqueColors} col."
        showStudio(); rightDock.refreshAll()
        SwingUtilities.invokeLater { canvasPanel.fitToScreen() }
    }

    private fun showNewCanvasDialog() {
        val presets = arrayOf("1440×4360 (Santoni)", "1440×5040 (Largo)", "1440×6360 (Extra)", "720×1200", "288×360", "144×200 (Calcetín)", "168×220", "200×260")
        val combo = JComboBox(presets)
        val wSp = JSpinner(SpinnerNumberModel(1440, 16, 8192, 8))
        val hSp = JSpinner(SpinnerNumberModel(4360, 16, 16384, 8))
        combo.addActionListener {
            val d = when (combo.selectedIndex) {
                0 -> 1440 to 4360; 1 -> 1440 to 5040; 2 -> 1440 to 6360; 3 -> 720 to 1200
                4 -> 288 to 360; 5 -> 144 to 200; 6 -> 168 to 220; 7 -> 200 to 260; else -> null
            }
            if (d != null) { wSp.value = d.first; hSp.value = d.second }
        }
        val p = JPanel(GridLayout(0, 2, 8, 6)).apply { add(JLabel("Preset:")); add(combo); add(JLabel("Ancho:")); add(wSp); add(JLabel("Alto:")); add(hSp) }
        if (JOptionPane.showConfirmDialog(this, p, dtr("Nuevo lienzo"), JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            val w = wSp.value as Int; val h = hSp.value as Int
            applyDecodedCanvas("nuevo_${w}x${h}", DecodedDesktopBmp(w, h, ByteArray(w * h) { 11.toByte() }, DesktopPalette.buildMasterPalette(null), true), "Nuevo lienzo ${w}×${h}")
        }
    }

    private fun composeForExport(): ByteArray =
        if (objects.isNotEmpty()) DesktopHardRasterizer.rasterizeAllToIndexBuffer(baseIdx, canvasW, canvasH, objects, protectedColors) else baseIdx

    private fun autoSaveBmpToPicturesPhoton(): Boolean {
        val safeBase = fileName.trim().removeSuffix(".bmp").removeSuffix(".BMP").replace(Regex("[^a-zA-Z0-9._ -]"), "_").ifBlank { "diseno_photon" }
        val targetDir = File(File(System.getProperty("user.home")), "Pictures/Photon")
        return runCatching {
            targetDir.mkdirs()
            val target = File(targetDir, "$safeBase.bmp")
            val bytes = DesktopBmpCodec.encode8BitBmp(canvasW, canvasH, composeForExport(), palette)
            target.writeBytes(bytes)
            dirty = false
            prefs = DesktopPreferences.pushRecentFile(prefs, target)
            statusLabel.text = "Guardado: Pictures\\Photon\\${target.name} (${DesktopGitHubLibrary.formatSize(bytes.size.toLong())})"
            homePanel.scanLocalFiles()
            true
        }.getOrElse {
            JOptionPane.showMessageDialog(this, "No se pudo guardar en Pictures\\Photon", "Error", JOptionPane.ERROR_MESSAGE)
            false
        }
    }

    private fun showSaveBmpDialog(compressedRle8: Boolean) {
        val fd = FileDialog(this, if (compressedRle8) "Guardar BMP RLE8" else "Guardar BMP 8-bit", FileDialog.SAVE).apply {
            lastDir?.let { directory = it.absolutePath }
            file = if (compressedRle8) "${fileName}_rle8.bmp" else "$fileName.bmp"
        }
        fd.isVisible = true
        val dir = fd.directory ?: return; val name = fd.file ?: return
        var target = File(dir, name)
        if (!target.name.endsWith(".bmp", ignoreCase = true)) target = File(target.parentFile, "${target.name}.bmp")
        val buf = composeForExport()
        val bytes = if (compressedRle8) DesktopBmpCodec.encode8BitBmpRle8(canvasW, canvasH, buf, palette)
        else DesktopBmpCodec.encode8BitBmp(canvasW, canvasH, buf, palette)
        target.writeBytes(bytes)
        dirty = false; lastDir = target.parentFile
        prefs = DesktopPreferences.pushRecentFile(prefs, target)
        statusLabel.text = "Guardado: ${target.name} (${DesktopGitHubLibrary.formatSize(bytes.size.toLong())})"
    }

    private fun exportPngDialog() {
        val fd = FileDialog(this, "Exportar PNG", FileDialog.SAVE).apply { lastDir?.let { directory = it.absolutePath }; file = "$fileName.png" }
        fd.isVisible = true
        val dir = fd.directory ?: return; val name = fd.file ?: return
        var target = File(dir, name)
        if (!target.name.endsWith(".png", ignoreCase = true)) target = File(target.parentFile, "${target.name}.png")
        val img = DesktopBmpCodec.indicesToBufferedImage(composeForExport(), canvasW, canvasH, palette)
        ImageIO.write(img, "png", target)
        statusLabel.text = "Exportado PNG: ${target.name}"
    }

    private fun copySelected() {
        val area = areaSelection
        if (selectedIds.isNotEmpty()) {
            clipboardObjects = objects.filter { it.id in selectedIds }
            statusLabel.text = "Copiados ${clipboardObjects.size} objetos"
        } else if (area != null) {
            val ext = DesktopAreaSelectionEngine.extractAreaCopy(composeForExport(), canvasW, canvasH, area, palette)
            clipboardObjects = listOf(DesktopAreaSelectionEngine.toOverlayObject(ext, nextObjectId(), area.x.toFloat(), area.y.toFloat(), "Copia"))
            statusLabel.text = "Área copiada (${area.width}×${area.height})"
        }
    }

    private fun cutSelected() {
        copySelected()
        if (selectedIds.isNotEmpty()) deleteSelected()
    }

    private fun pasteClipboard() {
        if (clipboardObjects.isEmpty()) return
        val copies = clipboardObjects.map { it.duplicated(nextObjectId(), 20f) }
        onObjectsCreated(copies, copies.map { it.id }.toSet(), "Pegar")
    }

    private fun deleteSelected() {
        if (selectedIds.isEmpty()) return
        objects = objects.filterNot { it.id in selectedIds }
        selectedIds = emptySet(); dirty = true
        pushHistory("Eliminar"); rightDock.refreshAll(); canvasPanel.repaint()
    }

    private fun selectEntireArea() {
        areaSelection = DesktopAreaSelectionRect(0, 0, canvasW, canvasH, confirmed = false)
        pickingAreaBgColor = false
        pickingDoubleMirrorColor = false
        doubleMirrorYRange = null
        setTool(DesktopTool.AREA_SELECT)
        statusLabel.text = "Área entera (${canvasW}×${canvasH}) · Pulsa ✓ Confirmar o Enter"
        canvasPanel.repaint()
    }

    private fun extendAreaFullWidth() {
        val cur = areaSelection
        areaSelection = if (cur != null) cur.copy(x = 0, width = canvasW, confirmed = false)
        else {
            val h = (canvasH / 2).coerceAtLeast(2)
            DesktopAreaSelectionRect(0, (canvasH - h) / 2, canvasW, h, confirmed = false)
        }
        pickingAreaBgColor = false
        pickingDoubleMirrorColor = false
        doubleMirrorYRange = null
        setTool(DesktopTool.AREA_SELECT)
        canvasPanel.repaint()
    }

    private fun extendAreaFullHeight() {
        val cur = areaSelection
        areaSelection = if (cur != null) cur.copy(y = 0, height = canvasH, confirmed = false)
        else {
            val w = (canvasW / 2).coerceAtLeast(2)
            DesktopAreaSelectionRect((canvasW - w) / 2, 0, w, canvasH, confirmed = false)
        }
        pickingAreaBgColor = false
        pickingDoubleMirrorColor = false
        doubleMirrorYRange = null
        setTool(DesktopTool.AREA_SELECT)
        canvasPanel.repaint()
    }

    private fun confirmDesktopAreaSelection() {
        val cur = areaSelection ?: return
        val detected = DesktopAreaSelectionEngine.detectColorsInArea(composeForExport(), canvasW, canvasH, cur)
        areaSelection = cur.copy(confirmed = true, detectedColors = detected)
        pickingAreaBgColor = false
        pickingDoubleMirrorColor = false
        doubleMirrorYRange = null
        statusLabel.text = "Área confirmada (${cur.width}×${cur.height}) · Elige Estirar/Achicar, Capturar Pattern o Quitar pas/ag"
        rebuildRow2PropertyBar()
        canvasPanel.repaint()
    }

    private fun reopenDesktopAreaFrame() {
        val cur = areaSelection ?: return
        areaSelection = cur.copy(confirmed = false)
        pickingAreaBgColor = false
        pickingDoubleMirrorColor = false
        doubleMirrorYRange = null
        canvasPanel.updateCursorForTool()
        rebuildRow2PropertyBar()
        canvasPanel.repaint()
    }

    private fun dominantBgCandidateForArea(): Int {
        val rect = areaSelection
        if (rect != null && rect.detectedColors.isNotEmpty()) return rect.detectedColors.first()
        return if (baseIdx.isNotEmpty()) baseIdx[0].toInt() and 0xFF else 11
    }

    private fun confirmExit() {
        if (!dirty) { dispose(); return }
        val opts = arrayOf("Guardar y salir", "Guardar como…", "Salir sin guardar", "Cancelar")
        when (JOptionPane.showOptionDialog(this, "Tienes cambios sin guardar. ¿Qué deseas hacer?", "Salir de Photon BMP", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, opts, opts[0])) {
            0 -> if (autoSaveBmpToPicturesPhoton()) dispose()
            1 -> { showSaveBmpDialog(false); if (!dirty) dispose() }
            2 -> dispose()
        }
    }

    private fun refreshBackingImage() {
        backingImage = DesktopBmpCodec.indicesToBufferedImage(baseIdx, canvasW, canvasH, palette)
        lastStats = DesktopCropEngine.analyzeCourseColors(baseIdx, canvasW, canvasH)
        updateBadgesAndStats()
        canvasPanel.repaint()
    }

    private fun pushHistory(label: String) {
        while (history.size > historyPos + 1) history.removeAt(history.lastIndex)
        history.add(HistorySnapshot(label, canvasW, canvasH, baseIdx, objects, selectedIds))
        while (history.size > 60) history.removeAt(0)
        historyPos = history.lastIndex
    }

    private fun applySnapshot(snap: HistorySnapshot) {
        val dimsChanged = canvasW != snap.width || canvasH != snap.height
        canvasW = snap.width; canvasH = snap.height
        baseIdx = snap.baseIdx; objects = snap.objects; selectedIds = snap.selectedIds
        refreshBackingImage(); rightDock.refreshAll(); rebuildRow2PropertyBar()
        if (dimsChanged) SwingUtilities.invokeLater { canvasPanel.fitToScreen() }
    }

    private fun undo() {
        if (historyPos <= 0) return
        historyPos--
        val snap = history[historyPos]
        applySnapshot(snap)
        statusLabel.text = "Deshecho: ${snap.label}"
    }

    private fun redo() {
        if (historyPos >= history.lastIndex) return
        historyPos++
        val snap = history[historyPos]
        applySnapshot(snap)
        statusLabel.text = "Rehecho: ${snap.label}"
    }

    private fun savePrefs() {
        prefs = prefs.copy(showRulers = showRulers, showGuides = showGuides, showPixelGrid = showPixelGrid, loupeEnabled = loupeEnabled)
        DesktopPreferences.save(prefs)
    }

    private fun installGlobalShortcuts() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher { e ->
            if (!isActive || e.source is JTextComponent) return@addKeyEventDispatcher false
            if (e.keyCode == KeyEvent.VK_SPACE) {
                if (e.id == KeyEvent.KEY_PRESSED && !spaceHeld) { spaceHeld = true; canvasPanel.updateCursorForTool() }
                else if (e.id == KeyEvent.KEY_RELEASED) { spaceHeld = false; canvasPanel.updateCursorForTool() }
                return@addKeyEventDispatcher false
            }
            if (e.id != KeyEvent.KEY_PRESSED) return@addKeyEventDispatcher false
            val ctrl = e.isControlDown
            val shift = e.isShiftDown
            if (!ctrl) {
                when (e.keyCode) {
                    KeyEvent.VK_V -> { setTool(DesktopTool.SELECT); return@addKeyEventDispatcher true }
                    KeyEvent.VK_M -> { setTool(DesktopTool.AREA_SELECT); return@addKeyEventDispatcher true }
                    KeyEvent.VK_H -> { setTool(DesktopTool.PAN); return@addKeyEventDispatcher true }
                    KeyEvent.VK_L -> { setTool(DesktopTool.LINE); return@addKeyEventDispatcher true }
                    KeyEvent.VK_C -> { setTool(DesktopTool.CURVE); return@addKeyEventDispatcher true }
                    KeyEvent.VK_R -> { setTool(DesktopTool.RECT); return@addKeyEventDispatcher true }
                    KeyEvent.VK_E -> { setTool(DesktopTool.ELLIPSE); return@addKeyEventDispatcher true }
                    KeyEvent.VK_T -> { setTool(DesktopTool.TRIANGLE); return@addKeyEventDispatcher true }
                    KeyEvent.VK_B -> { setTool(DesktopTool.FREEHAND); return@addKeyEventDispatcher true }
                    KeyEvent.VK_G -> { setTool(DesktopTool.FILL); return@addKeyEventDispatcher true }
                    KeyEvent.VK_K -> { setTool(DesktopTool.FILL_COLOR); return@addKeyEventDispatcher true }
                    KeyEvent.VK_I -> { setTool(DesktopTool.EYEDROPPER); return@addKeyEventDispatcher true }
                    KeyEvent.VK_O -> { setTool(DesktopTool.CONTOUR); return@addKeyEventDispatcher true }
                    KeyEvent.VK_P -> { openPatternLibrary(); return@addKeyEventDispatcher true }
                    KeyEvent.VK_F -> { filled = !filled; rebuildRow2PropertyBar(); return@addKeyEventDispatcher true }
                    KeyEvent.VK_OPEN_BRACKET -> { strokeWidth = (strokeWidth - 1).coerceAtLeast(1); rebuildRow2PropertyBar(); return@addKeyEventDispatcher true }
                    KeyEvent.VK_CLOSE_BRACKET -> { strokeWidth = (strokeWidth + 1).coerceAtMost(60); rebuildRow2PropertyBar(); return@addKeyEventDispatcher true }
                    KeyEvent.VK_PLUS, KeyEvent.VK_EQUALS, KeyEvent.VK_ADD -> { canvasPanel.setZoomCentered(canvasPanel.zoom * 1.25); return@addKeyEventDispatcher true }
                    KeyEvent.VK_MINUS, KeyEvent.VK_SUBTRACT -> { canvasPanel.setZoomCentered(canvasPanel.zoom / 1.25); return@addKeyEventDispatcher true }
                    KeyEvent.VK_DELETE, KeyEvent.VK_BACK_SPACE -> { if (selectedIds.isNotEmpty()) { deleteSelected(); return@addKeyEventDispatcher true } }
                    KeyEvent.VK_ENTER -> {
                        val area = areaSelection
                        if (area != null && !area.confirmed) {
                            confirmDesktopAreaSelection()
                        } else {
                            selectedIds = emptySet(); areaSelection = null; pickingAreaBgColor = false; pickingDoubleMirrorColor = false; doubleMirrorYRange = null
                            canvasPanel.updateCursorForTool(); rebuildRow2PropertyBar(); rightDock.refreshAll(); canvasPanel.repaint()
                        }
                        return@addKeyEventDispatcher true
                    }
                    KeyEvent.VK_ESCAPE -> {
                        if (pickingDoubleMirrorColor) {
                            pickingDoubleMirrorColor = false
                            doubleMirrorYRange = null
                            canvasPanel.updateCursorForTool(); rebuildRow2PropertyBar(); canvasPanel.repaint()
                        } else if (pickingAreaBgColor) {
                            pickingAreaBgColor = false
                            canvasPanel.updateCursorForTool(); rebuildRow2PropertyBar(); canvasPanel.repaint()
                        } else {
                            selectedIds = emptySet(); areaSelection = null
                            rebuildRow2PropertyBar(); rightDock.refreshAll(); canvasPanel.repaint()
                        }
                        return@addKeyEventDispatcher true
                    }
                    KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_UP, KeyEvent.VK_DOWN -> {
                        if (selectedIds.isNotEmpty()) {
                            val step = if (shift) 10f else 1f
                            val dx = when (e.keyCode) { KeyEvent.VK_LEFT -> -step; KeyEvent.VK_RIGHT -> step; else -> 0f }
                            val dy = when (e.keyCode) { KeyEvent.VK_UP -> -step; KeyEvent.VK_DOWN -> step; else -> 0f }
                            onObjectsReplaced(objects.map { if (it.id in selectedIds) it.translated(dx, dy) else it }, "Mover")
                            return@addKeyEventDispatcher true
                        }
                    }
                }
            }
            false
        }
    }

    private fun installDragAndDrop() {
        DropTarget(this, object : DropTargetAdapter() {
            @Suppress("UNCHECKED_CAST")
            override fun drop(dtde: DropTargetDropEvent) {
                dtde.acceptDrop(DnDConstants.ACTION_COPY)
                val files = runCatching { dtde.transferable.getTransferData(DataFlavor.javaFileListFlavor) as? List<File> }.getOrNull()
                files?.firstOrNull()?.let { loadFileSmart(it) }
            }
        })
    }

    // ── Actualizaciones vía GitHub Releases ─────────────────────────────

    private fun checkForUpdates(manual: Boolean) {
        object : SwingWorker<DesktopUpdateCheckResult, Void>() {
            override fun doInBackground() = DesktopUpdateManager.checkForUpdate()
            override fun done() {
                val res = runCatching { get() }.getOrElse { DesktopUpdateCheckResult.Error(it.localizedMessage ?: "error") }
                when (res) {
                    is DesktopUpdateCheckResult.UpdateAvailable -> offerUpdateAndInstall(res.release)
                    is DesktopUpdateCheckResult.UpToDate -> if (manual) JOptionPane.showMessageDialog(this@PhotonDesktopFrame, "Ya tienes la versión más reciente (${res.currentVersion}).")
                    is DesktopUpdateCheckResult.Error -> if (manual) JOptionPane.showMessageDialog(this@PhotonDesktopFrame, "No se pudo buscar actualizaciones.\n${res.message}")
                }
            }
        }.execute()
    }

    private fun offerUpdateAndInstall(release: DesktopReleaseInfo) {
        if (release.setupDownloadUrl == null) {
            JOptionPane.showMessageDialog(this, "Versión nueva ${release.tagName}, aún sin instalador Windows.\n${release.htmlUrl}")
            return
        }
        if (JOptionPane.showConfirmDialog(this, "Nueva versión ${release.tagName} disponible (tienes ${DesktopUpdateManager.currentVersionName}).\n¿Descargar e instalar ahora?", "Actualización", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            val bar = JProgressBar(0, 100).apply { isStringPainted = true }
            val dlg = JDialog(this, "Descargando ${release.tagName}", true).apply {
                layout = BorderLayout(8, 8); add(bar, BorderLayout.CENTER); setSize(420, 110); setLocationRelativeTo(this@PhotonDesktopFrame)
            }
            object : SwingWorker<File, Pair<Long, Long>>() {
                override fun doInBackground() = DesktopUpdateManager.downloadInstaller(release) { d, t -> publish(d to t) }
                override fun process(chunks: List<Pair<Long, Long>>) {
                    val (d, t) = chunks.last()
                    if (t > 0L) bar.value = ((d * 100L) / t).toInt().coerceIn(0, 100) else bar.isIndeterminate = true
                }
                override fun done() {
                    dlg.dispose()
                    val file = runCatching { get() }.getOrNull() ?: return
                    runCatching { DesktopUpdateManager.launchInstaller(file) }.onSuccess { dispose(); exitProcess(0) }
                }
            }.execute()
            dlg.isVisible = true
        }
    }

    private fun loadAppImage(): Image? = runCatching {
        javaClass.getResourceAsStream("/ic_photon_logo.jpg")?.use { ImageIO.read(it) }
    }.getOrNull()
}
