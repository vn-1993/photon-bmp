package dev.frijol.photonbmp.desktop

import java.awt.BasicStroke
import java.awt.BorderLayout
import java.awt.CardLayout
import java.awt.Color
import java.awt.Cursor
import java.awt.Dimension
import java.awt.FileDialog
import java.awt.FlowLayout
import java.awt.Font
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.GridLayout
import java.awt.Image
import java.awt.RenderingHints
import java.awt.datatransfer.DataFlavor
import java.awt.dnd.DnDConstants
import java.awt.dnd.DropTarget
import java.awt.dnd.DropTargetAdapter
import java.awt.dnd.DropTargetDropEvent
import java.awt.event.ComponentAdapter
import java.awt.event.ComponentEvent
import java.awt.event.KeyEvent
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import javax.swing.AbstractAction
import javax.swing.BorderFactory
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.ImageIcon
import javax.swing.JButton
import javax.swing.JCheckBox
import javax.swing.JComboBox
import javax.swing.JComponent
import javax.swing.JDialog
import javax.swing.JProgressBar
import javax.swing.JFileChooser
import javax.swing.JFrame
import javax.swing.JLabel
import javax.swing.JLayeredPane
import javax.swing.JMenuItem
import javax.swing.JOptionPane
import javax.swing.JPanel
import javax.swing.JPopupMenu
import javax.swing.JScrollPane
import javax.swing.JSpinner
import javax.swing.KeyStroke
import javax.swing.SpinnerNumberModel
import javax.swing.SwingUtilities
import javax.swing.SwingWorker
import javax.swing.UIManager
import javax.swing.filechooser.FileNameExtensionFilter
import kotlin.math.floor
import kotlin.math.max
import kotlin.system.exitProcess
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Punto de entrada de **Photon BMP · Windows Desktop Studio (.exe)**:
 * - Pantalla inicial estilo PicsArt (`SDI` / `DIS` / `PAT` desde GitHub + `+` Nuevo lienzo / Abrir).
 * - Estación CAD clásica de Santoni: 8-bit exacto (ZERO anti-aliasing), paletas TOP2/EVO con protección 🛡️,
 *   dibujo 1:1 con espejos 360|360 y 720|720, Deshacer/Rehacer (`Ctrl+Z`/`Ctrl+Y`), arrastrar y soltar `.bmp`,
 *   Contorno inteligente y Estudio nativo de Limpieza 1:1 (Dentado + Rectas H/V + Choques 8S).
 */
fun main(args: Array<String>) {
    runCatching { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()) }
    SwingUtilities.invokeLater {
        val frame = PhotonDesktopFrame()
        frame.isVisible = true
        // Si Windows abrió un archivo .bmp pasando la ruta por argumento, cargarlo directo
        args.firstOrNull()?.let { path ->
            val f = File(path)
            if (f.exists() && f.isFile) frame.loadFile(f)
        }
    }
}

class PhotonDesktopFrame : JFrame("Photon BMP · Santoni CAD Studio (Windows)") {

    private var fileName = "lienzo_santoni"
    private var canvasW = 1440
    private var canvasH = 4360
    private var palette = DesktopPalette.buildMasterPalette(null)
    private var baseIdx = ByteArray(canvasW * canvasH) { 11.toByte() }
    private var backingImage = DesktopBmpCodec.indicesToBufferedImage(baseIdx, canvasW, canvasH, palette)

    private var activeTool = DesktopTool.BRUSH
    private var activeColorIdx = 3 // Rojo
    private var paletteMode = DesktopPaletteMode.TOP2
    private var strokeWidth = 4
    private var filled = true
    private var mirrorMode = DesktopMirrorMode.NONE
    private var showGuides = true
    private var showPixelGrid = true
    private var canvasBgPresetIdx = 0
    private val canvasBgPresets = arrayOf(
        "Fondo: Oscuro CAD" to Color(30, 38, 52),
        "Fondo: Gris 50%" to Color(112, 118, 128),
        "Fondo: Carbón" to Color(22, 24, 28),
        "Fondo: Negro puro" to Color(8, 10, 14),
        "Fondo: Claro" to Color(216, 224, 236),
    )
    private val protectedColors = LinkedHashSet<Int>()

    private val history = ArrayList<Pair<String, ByteArray>>()
    private var historyPos = -1

    private val cards = CardLayout()
    private val rootCards = JPanel(cards)
    private val homePanel: DesktopHomePanel
    private val canvasView = StudioCanvasPanel()
    private val statusLabel = JLabel("Listo · Rueda = zoom · Botón medio = mover · Clic derecho en color = proteger [P]")
    private val coordsLabel = JLabel("1440×4360 | X: 0, Y: 0 | #11 Gris claro")
    private val paletteGridPanel = JPanel()
    private val activeColorBox = JPanel()
    private val activeColorText = JLabel("#3 Rojo")
    private val toolButtons = LinkedHashMap<DesktopTool, FlatButton>()
    private var lastDir: File? = null

    // Dual responsive layout (Desktop horizontal vs Mobile vertical when height > width)
    private lateinit var studioRoot: JPanel
    private lateinit var desktopTopBar: JPanel
    private lateinit var mobileTopBar: JPanel
    private lateinit var leftRail: JPanel
    private lateinit var rightDock: JPanel
    private lateinit var bottomBar: JPanel
    private lateinit var canvasLayeredHost: JLayeredPane
    private lateinit var mobileToolsOrb: FlatButton
    private lateinit var mobileToolsDrawer: JPanel
    private lateinit var mobileColorsOrb: FlatButton
    private lateinit var mobileColorsDrawer: JScrollPane
    private val mobileColorsGrid = JPanel()
    private val mobileZoomBtn = FlatButton("25%", bg = Color(42, 54, 74), borderColor = Color(72, 92, 124), cornerRadius = 8)
    private var mobileToolsExpanded = false
    private var mobileColorsExpanded = false
    private var isMobileLayout = false

    init {
        defaultCloseOperation = DO_NOTHING_ON_CLOSE
        setSize(1280, 820)
        minimumSize = Dimension(360, 520)
        setLocationRelativeTo(null)
        loadAppImage()?.let { iconImage = it }

        addWindowListener(object : WindowAdapter() {
            override fun windowClosing(e: WindowEvent?) {
                confirmExit()
            }
        })

        pushHistory("Lienzo inicial")

        homePanel = DesktopHomePanel(
            onOpenLocalFileObject = { file -> loadFile(file) },
            onNewCanvas = { showNewCanvasDialog() },
            onOpenLocalFile = { showOpenFileDialog() },
            onBackToStudio = { cards.show(rootCards, "STUDIO") },
            onShowAndroidQr = { DesktopQrDialog(this).isVisible = true },
            onBatchCompress = { DesktopBatchCompressDialog(this).isVisible = true },
            onEdgeCleanupClick = {
                homePanel.setStudioOpen(true)
                cards.show(rootCards, "STUDIO")
                openCleanupDialog(DesktopCleanupMode.DEJAG)
            },
        )

        val studioPanel = buildStudioPanel()
        rootCards.add(homePanel, "HOME")
        rootCards.add(studioPanel, "STUDIO")
        contentPane = rootCards
        cards.show(rootCards, "HOME")

        addComponentListener(object : ComponentAdapter() {
            override fun componentResized(e: ComponentEvent?) {
                applyResponsiveStudioLayout()
            }
        })

        installKeyShortcuts()
        installDragAndDrop()
        SwingUtilities.invokeLater { applyResponsiveStudioLayout() }
        // Revisión de actualizaciones al arrancar: en segundo plano, sin bloquear la UI.
        // Solo avisa si hay una versión nueva; si está al día o falla la red, no molesta.
        checkForUpdates(manual = false)
    }

    private fun buildStudioPanel(): JPanel {
        val studio = JPanel(BorderLayout())
        studio.background = Color(20, 26, 36)

        studioRoot = studio
        // 1. Barra superior clásica CAD (horizontal)
        val topBar = JPanel(FlowLayout(FlowLayout.LEFT, 6, 6)).apply {
            background = Color(28, 36, 50)
            border = BorderFactory.createMatteBorder(0, 0, 1, 0, Color(52, 66, 90))
        }
        desktopTopBar = topBar
        val logoBtn = FlatButton("Inicio", loadAppIcon(18), bg = Color(42, 54, 74)).apply {
            toolTipText = "Volver a plantillas y diseños"
            addActionListener { homePanel.setStudioOpen(true); cards.show(rootCards, "HOME") }
        }
        topBar.add(logoBtn)
        topBar.add(barBtn("Nuevo") { showNewCanvasDialog() })
        topBar.add(barBtn("Abrir") { showOpenFileDialog() })
        topBar.add(barBtn("Guardar", Color(5, 150, 105), Color(16, 185, 129)) { autoSaveBmpToPicturesPhoton() })
        topBar.add(barBtn("Lote RLE8", Color(15, 118, 110), Color(45, 212, 191)) { DesktopBatchCompressDialog(this).isVisible = true })
        topBar.add(Box.createHorizontalStrut(4))
        topBar.add(barBtn("Deshacer") { undo() })
        topBar.add(barBtn("Rehacer") { redo() })
        topBar.add(barBtn("Ajustar") { canvasView.fitToScreen() })
        topBar.add(barBtn("Recortar", Color(2, 132, 199), Color(56, 189, 248)) { openCropDialog() })
        topBar.add(Box.createHorizontalStrut(4))

        // Botones estrella: Limpieza 1:1 (Refinar Bordes, Ortogonales H/V, Colisiones 8S) y Contorno
        topBar.add(barBtn("Refinar Bordes", Color(2, 132, 199), Color(56, 189, 248)) { openCleanupDialog(DesktopCleanupMode.DEJAG) })
        topBar.add(barBtn("Ortogonales H/V", Color(5, 150, 105), Color(52, 211, 153)) { openCleanupDialog(DesktopCleanupMode.STRAIGHTEN_HV) })
        topBar.add(barBtn("Colisiones 8S", Color(162, 28, 175), Color(232, 121, 249)) { openCleanupDialog(DesktopCleanupMode.CLASH) })
        topBar.add(barBtn("Contorno", Color(180, 83, 9), Color(251, 191, 36)) { openContourDialog() })

        val mirrorBtn = barBtn("Espejo: Off") {}
        mirrorBtn.addActionListener {
            mirrorMode = when (mirrorMode) {
                DesktopMirrorMode.NONE -> DesktopMirrorMode.FACE
                DesktopMirrorMode.FACE -> DesktopMirrorMode.CYLINDER
                DesktopMirrorMode.CYLINDER -> DesktopMirrorMode.NONE
            }
            mirrorBtn.text = when (mirrorMode) {
                DesktopMirrorMode.NONE -> "Espejo: Off"
                DesktopMirrorMode.FACE -> "Espejo: 360|360"
                DesktopMirrorMode.CYLINDER -> "Espejo: 720|720"
            }
            mirrorBtn.fillColor = if (mirrorMode == DesktopMirrorMode.NONE) Color(42, 54, 74) else Color(2, 132, 199)
            canvasView.repaint()
        }
        topBar.add(mirrorBtn)

        val bgBtn = barBtn(canvasBgPresets[0].first) {}
        bgBtn.addActionListener {
            canvasBgPresetIdx = (canvasBgPresetIdx + 1) % canvasBgPresets.size
            bgBtn.text = canvasBgPresets[canvasBgPresetIdx].first
            canvasView.background = canvasBgPresets[canvasBgPresetIdx].second
            canvasView.repaint()
        }
        topBar.add(bgBtn)

        val guidesChk = JCheckBox("Guías", showGuides).apply {
            isOpaque = false; foreground = Color.WHITE; font = Font("Segoe UI", Font.BOLD, 12)
            addActionListener { showGuides = isSelected; canvasView.repaint() }
        }
        topBar.add(guidesChk)

        val gridChk = JCheckBox("Píxeles", showPixelGrid).apply {
            isOpaque = false; foreground = Color(56, 189, 248); font = Font("Segoe UI", Font.BOLD, 12)
            toolTipText = "Muestra líneas divisorias entre píxeles al acercar (como MS Paint / Photoshop)"
            addActionListener { showPixelGrid = isSelected; canvasView.repaint() }
        }
        topBar.add(gridChk)

        topBar.add(barBtn("App Android (QR)", Color(5, 150, 105), Color(52, 211, 153)) {
            DesktopQrDialog(this).isVisible = true
        })
        topBar.add(barBtn("Buscar actualizaciones", Color(15, 118, 110), Color(45, 212, 191)) {
            checkForUpdates(manual = true)
        })
        studio.add(topBar, BorderLayout.NORTH)

        // 1B. Barra superior compacta (modo móvil vertical: height > width)
        mobileTopBar = JPanel(BorderLayout(4, 0)).apply {
            background = Color(28, 36, 50)
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Color(52, 66, 90)),
                BorderFactory.createEmptyBorder(5, 6, 5, 6),
            )
            val leftGrp = JPanel(FlowLayout(FlowLayout.LEFT, 4, 0)).apply { isOpaque = false }
            val menuBtn = FlatButton("☰", loadAppIcon(16), bg = Color(30, 41, 59), borderColor = Color(56, 189, 248), cornerRadius = 8).apply {
                addActionListener { showMobileMenuPopup(this) }
            }
            val undoBtn = FlatButton("↶", bg = Color(42, 54, 74), borderColor = Color(72, 92, 124), cornerRadius = 8).apply {
                addActionListener { undo() }
            }
            val redoBtn = FlatButton("↷", bg = Color(42, 54, 74), borderColor = Color(72, 92, 124), cornerRadius = 8).apply {
                addActionListener { redo() }
            }
            mobileZoomBtn.addActionListener { canvasView.fitToScreen() }
            leftGrp.add(menuBtn); leftGrp.add(undoBtn); leftGrp.add(redoBtn); leftGrp.add(mobileZoomBtn)
            val saveMobBtn = FlatButton("Guardar", bg = Color(5, 150, 105), borderColor = Color(16, 185, 129), cornerRadius = 8).apply {
                addActionListener { autoSaveBmpToPicturesPhoton() }
            }
            add(leftGrp, BorderLayout.WEST)
            add(saveMobBtn, BorderLayout.EAST)
        }

        // 2. Barra izquierda de herramientas CAD + grosor + relleno
        leftRail = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            background = Color(24, 31, 44)
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, Color(52, 66, 90)),
                BorderFactory.createEmptyBorder(8, 8, 8, 8),
            )
            preferredSize = Dimension(142, 600)
        }
        leftRail.add(JLabel("HERRAMIENTAS").apply { foreground = Color(56, 189, 248); font = Font("Segoe UI", Font.BOLD, 11) })
        leftRail.add(Box.createVerticalStrut(6))
        for (tool in DesktopTool.entries) {
            val btn = FlatButton(tool.label, bg = Color(40, 50, 68)).apply {
                maximumSize = Dimension(126, 32); preferredSize = Dimension(126, 32); alignmentX = LEFT_ALIGNMENT
                addActionListener { setTool(tool) }
            }
            toolButtons[tool] = btn
            leftRail.add(btn)
            leftRail.add(Box.createVerticalStrut(4))
        }
        setTool(DesktopTool.BRUSH)

        leftRail.add(Box.createVerticalStrut(10))
        leftRail.add(JLabel("Grosor (px):").apply { foreground = Color(148, 163, 184); font = Font("Segoe UI", Font.PLAIN, 11) })
        val strokeSpinner = JSpinner(SpinnerNumberModel(strokeWidth, 1, 60, 1)).apply {
            maximumSize = Dimension(124, 28); alignmentX = LEFT_ALIGNMENT
            addChangeListener { strokeWidth = (value as Int) }
        }
        leftRail.add(strokeSpinner)
        leftRail.add(Box.createVerticalStrut(6))
        val fillChk = JCheckBox("Formas rellenas", filled).apply {
            isOpaque = false; foreground = Color.WHITE; alignmentX = LEFT_ALIGNMENT
            addActionListener { filled = isSelected }
        }
        leftRail.add(fillChk)
        leftRail.add(Box.createVerticalGlue())
        studio.add(leftRail, BorderLayout.WEST)

        // 3. Lienzo central interactivo dentro de JLayeredPane (soporta botones flotantes en modo móvil vertical)
        canvasLayeredHost = JLayeredPane()
        canvasLayeredHost.add(canvasView, JLayeredPane.DEFAULT_LAYER)

        mobileToolsOrb = FlatButton("✎", bg = Color(30, 41, 59), borderColor = Color(56, 189, 248), cornerRadius = 24).apply {
            font = Font("Segoe UI", Font.BOLD, 18)
            toolTipText = "Herramientas"
            isVisible = false
            addActionListener {
                mobileToolsExpanded = !mobileToolsExpanded
                if (mobileToolsExpanded) mobileColorsExpanded = false
                layoutMobileOverlays()
            }
        }
        mobileToolsDrawer = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            background = Color(24, 31, 44, 240)
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color(56, 189, 248), 1),
                BorderFactory.createEmptyBorder(6, 6, 6, 6),
            )
            isVisible = false
            for (tool in DesktopTool.entries) {
                add(FlatButton(tool.label, bg = Color(40, 50, 68), cornerRadius = 8).apply {
                    maximumSize = Dimension(132, 28); preferredSize = Dimension(132, 28); alignmentX = LEFT_ALIGNMENT
                    addActionListener { setTool(tool); mobileToolsExpanded = false; layoutMobileOverlays() }
                })
                add(Box.createVerticalStrut(3))
            }
            add(FlatButton("Refinar Bordes", bg = Color(5, 150, 105), borderColor = Color(52, 211, 153), cornerRadius = 8).apply {
                maximumSize = Dimension(132, 28); preferredSize = Dimension(132, 28); alignmentX = LEFT_ALIGNMENT
                addActionListener { mobileToolsExpanded = false; layoutMobileOverlays(); openCleanupDialog(DesktopCleanupMode.DEJAG) }
            })
            add(Box.createVerticalStrut(3))
            add(FlatButton("Recortar", bg = Color(2, 132, 199), borderColor = Color(56, 189, 248), cornerRadius = 8).apply {
                maximumSize = Dimension(132, 28); preferredSize = Dimension(132, 28); alignmentX = LEFT_ALIGNMENT
                addActionListener { mobileToolsExpanded = false; layoutMobileOverlays(); openCropDialog() }
            })
        }

        mobileColorsOrb = FlatButton("", bg = DesktopPalette.colorForIndex(activeColorIdx).awtColor, borderColor = Color.WHITE, cornerRadius = 24).apply {
            toolTipText = "Colores"
            isVisible = false
            addActionListener {
                mobileColorsExpanded = !mobileColorsExpanded
                if (mobileColorsExpanded) mobileToolsExpanded = false
                layoutMobileOverlays()
            }
        }
        mobileColorsGrid.background = Color(24, 31, 44)
        mobileColorsDrawer = JScrollPane(mobileColorsGrid).apply {
            border = BorderFactory.createLineBorder(Color(56, 189, 248), 1)
            viewport.background = Color(24, 31, 44)
            isVisible = false
        }
        canvasLayeredHost.add(mobileToolsOrb, JLayeredPane.PALETTE_LAYER)
        canvasLayeredHost.add(mobileToolsDrawer, JLayeredPane.MODAL_LAYER)
        canvasLayeredHost.add(mobileColorsOrb, JLayeredPane.PALETTE_LAYER)
        canvasLayeredHost.add(mobileColorsDrawer, JLayeredPane.MODAL_LAYER)
        canvasLayeredHost.addComponentListener(object : ComponentAdapter() {
            override fun componentResized(e: ComponentEvent?) {
                layoutMobileOverlays()
            }
        })
        studio.add(canvasLayeredHost, BorderLayout.CENTER)

        // 4. Paleta derecha Photon TOP2 / EVO (clic izq = color, clic der = proteger)
        rightDock = JPanel(BorderLayout(4, 6)).apply {
            background = Color(24, 31, 44)
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 1, 0, 0, Color(52, 66, 90)),
                BorderFactory.createEmptyBorder(8, 8, 8, 8),
            )
            preferredSize = Dimension(164, 600)
        }
        val palTop = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS); isOpaque = false
            val modeBtn = FlatButton("TOP2 (21)", bg = Color(2, 132, 199), borderColor = Color(56, 189, 248)).apply {
                maximumSize = Dimension(148, 30); preferredSize = Dimension(148, 30); alignmentX = LEFT_ALIGNMENT
                addActionListener {
                    paletteMode = if (paletteMode == DesktopPaletteMode.TOP2) DesktopPaletteMode.EVO else DesktopPaletteMode.TOP2
                    text = if (paletteMode == DesktopPaletteMode.TOP2) "TOP2 (21)" else "EVO (57)"
                    fillColor = if (paletteMode == DesktopPaletteMode.TOP2) Color(2, 132, 199) else Color(124, 58, 237)
                    rebuildPaletteSwatches()
                }
            }
            add(modeBtn)
            add(Box.createVerticalStrut(6))
            activeColorBox.apply {
                preferredSize = Dimension(146, 28); maximumSize = Dimension(148, 28); alignmentX = LEFT_ALIGNMENT
                background = DesktopPalette.colorForIndex(activeColorIdx).awtColor
                border = BorderFactory.createLineBorder(Color.WHITE, 2)
            }
            add(activeColorBox)
            add(Box.createVerticalStrut(3))
            activeColorText.foreground = Color.WHITE; activeColorText.font = Font("Segoe UI", Font.BOLD, 12); activeColorText.alignmentX = LEFT_ALIGNMENT
            add(activeColorText)
            add(JLabel("Clic der. = proteger [P]").apply { foreground = Color(251, 191, 36); font = Font("Segoe UI", Font.PLAIN, 10); alignmentX = LEFT_ALIGNMENT })
        }
        rightDock.add(palTop, BorderLayout.NORTH)
        paletteGridPanel.background = Color(24, 31, 44)
        rebuildPaletteSwatches()
        rightDock.add(JScrollPane(paletteGridPanel).apply { border = null; viewport.background = Color(24, 31, 44) }, BorderLayout.CENTER)
        val clearProtBtn = FlatButton("Quitar protecciones", bg = Color(127, 29, 29), fg = Color(254, 202, 202), borderColor = Color(239, 68, 68)).apply {
            addActionListener { protectedColors.clear(); rebuildPaletteSwatches(); statusLabel.text = "Protección de colores limpiada" }
        }
        rightDock.add(clearProtBtn, BorderLayout.SOUTH)
        studio.add(rightDock, BorderLayout.EAST)

        // 5. Barra de estado inferior
        bottomBar = JPanel(BorderLayout()).apply {
            background = Color(28, 36, 50)
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Color(52, 66, 90)),
                BorderFactory.createEmptyBorder(4, 10, 4, 10),
            )
        }
        statusLabel.foreground = Color(148, 163, 184); statusLabel.font = Font("Segoe UI", Font.PLAIN, 12)
        coordsLabel.foreground = Color(56, 189, 248); coordsLabel.font = Font("Consolas", Font.BOLD, 12)
        bottomBar.add(statusLabel, BorderLayout.WEST)
        bottomBar.add(coordsLabel, BorderLayout.EAST)
        studio.add(bottomBar, BorderLayout.SOUTH)

        return studio
    }

    // ── Actualizaciones vía GitHub Releases (equivalente a la APK Android) ──────────────

    /** Consulta GitHub Releases en segundo plano. En modo manual también reporta "al día" y errores. */
    private fun checkForUpdates(manual: Boolean) {
        object : SwingWorker<DesktopUpdateCheckResult, Void>() {
            override fun doInBackground(): DesktopUpdateCheckResult = DesktopUpdateManager.checkForUpdate()
            override fun done() {
                val result = runCatching { get() }.getOrElse {
                    DesktopUpdateCheckResult.Error("Sin conexión con GitHub (${it.localizedMessage ?: "error de red"})")
                }
                when (result) {
                    is DesktopUpdateCheckResult.UpdateAvailable -> offerUpdateAndInstall(result.release)
                    is DesktopUpdateCheckResult.UpToDate -> if (manual) {
                        JOptionPane.showMessageDialog(
                            this@PhotonDesktopFrame,
                            "Ya tienes la versión más reciente de Photon BMP (${result.currentVersion}).",
                            "Buscar actualizaciones",
                            JOptionPane.INFORMATION_MESSAGE,
                        )
                    }
                    is DesktopUpdateCheckResult.Error -> if (manual) {
                        JOptionPane.showMessageDialog(
                            this@PhotonDesktopFrame,
                            "No se pudo buscar actualizaciones.\n${result.message}\n\nLa app sigue funcionando normal; inténtalo de nuevo más tarde.",
                            "Buscar actualizaciones",
                            JOptionPane.WARNING_MESSAGE,
                        )
                    }
                }
            }
        }.execute()
    }

    /** Ofrece la actualización con la explicación paso a paso de qué va a pasar. */
    private fun offerUpdateAndInstall(release: DesktopReleaseInfo) {
        if (release.setupDownloadUrl == null) {
            JOptionPane.showMessageDialog(
                this,
                "Hay una versión nueva de Photon BMP (${release.tagName}), pero ese release todavía no incluye " +
                    "el instalador de Windows (${DesktopUpdateManager.SETUP_ASSET_NAME}).\n\n" +
                    "Puedes descargarla manualmente desde:\n${release.htmlUrl}",
                "Actualización disponible",
                JOptionPane.WARNING_MESSAGE,
            )
            return
        }
        val sizeText = DesktopGitHubLibrary.formatSize(release.setupSizeBytes)
        val message = """
            Hay una versión nueva de Photon BMP: ${release.tagName}
            Tú tienes: ${DesktopUpdateManager.currentVersionName}

            Si aceptas, va a pasar esto, paso a paso:
            1. Se descarga el instalador nuevo${if (sizeText.isNotEmpty()) " ($sizeText)" else ""}. La app sigue abierta mientras baja.
            2. Al terminar la descarga, Photon BMP se cierra solo.
            3. Se abre el instalador: sigue sus pasos (Siguiente → Instalar). Se instala ENCIMA de tu versión actual, sin duplicarla, y tus archivos BMP no se tocan.
            4. Al terminar, abre Photon BMP otra vez desde el escritorio o el menú Inicio: ya estarás en la versión ${release.tagName}.

            ¿Actualizar ahora?
        """.trimIndent()
        val choice = JOptionPane.showOptionDialog(
            this,
            message,
            "Actualización disponible",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.INFORMATION_MESSAGE,
            null,
            arrayOf("Actualizar ahora", "Más tarde"),
            "Actualizar ahora",
        )
        if (choice == JOptionPane.YES_OPTION) {
            downloadAndInstall(release)
        }
    }

    /** Descarga el instalador con barra de progreso; al terminar lo lanza y cierra la app. */
    private fun downloadAndInstall(release: DesktopReleaseInfo) {
        val progressBar = JProgressBar(0, 100).apply { isStringPainted = true; string = "Preparando…" }
        val dialog = JDialog(this, "Descargando actualización ${release.tagName}", true).apply {
            layout = BorderLayout(8, 8)
            add(JLabel("Descargando el instalador de Photon BMP ${release.tagName}…"), BorderLayout.NORTH)
            add(progressBar, BorderLayout.CENTER)
            setSize(430, 130)
            setLocationRelativeTo(this@PhotonDesktopFrame)
            defaultCloseOperation = JDialog.DO_NOTHING_ON_CLOSE
        }
        object : SwingWorker<File, Pair<Long, Long>>() {
            override fun doInBackground(): File =
                DesktopUpdateManager.downloadInstaller(release) { downloaded, total ->
                    publish(downloaded to total)
                }
            override fun process(chunks: List<Pair<Long, Long>>) {
                val (downloaded, total) = chunks.last()
                if (total > 0L) {
                    progressBar.value = ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                    progressBar.string = "${DesktopGitHubLibrary.formatSize(downloaded)} de ${DesktopGitHubLibrary.formatSize(total)}"
                } else {
                    progressBar.isIndeterminate = true
                    progressBar.string = DesktopGitHubLibrary.formatSize(downloaded)
                }
            }
            override fun done() {
                dialog.dispose()
                val file = runCatching { get() }.getOrElse {
                    JOptionPane.showMessageDialog(
                        this@PhotonDesktopFrame,
                        "No se pudo descargar el instalador.\n${it.localizedMessage ?: "Error de red"}\n\nLa app sigue en la versión ${DesktopUpdateManager.currentVersionName}; inténtalo de nuevo más tarde.",
                        "Actualización cancelada",
                        JOptionPane.ERROR_MESSAGE,
                    )
                    return
                }
                JOptionPane.showMessageDialog(
                    this@PhotonDesktopFrame,
                    "Descarga lista. Photon BMP se va a cerrar y se abrirá el instalador.\nSigue sus pasos (Siguiente → Instalar) y al terminar vuelve a abrir la app.",
                    "Instalando actualización",
                    JOptionPane.INFORMATION_MESSAGE,
                )
                runCatching { DesktopUpdateManager.launchInstaller(file) }.onFailure {
                    JOptionPane.showMessageDialog(
                        this@PhotonDesktopFrame,
                        "No se pudo abrir el instalador automáticamente.\nÁbrelo tú mismo desde:\n${file.absolutePath}",
                        "Actualización descargada",
                        JOptionPane.WARNING_MESSAGE,
                    )
                    return
                }
                dispose()
                exitProcess(0)
            }
        }.execute()
        dialog.isVisible = true
    }

    private fun barBtn(
        text: String,
        bg: Color = Color(42, 54, 74),
        border: Color = Color(72, 92, 124),
        onClick: () -> Unit,
    ): FlatButton = FlatButton(text, bg = bg, fg = Color.WHITE, borderColor = border).apply {
        addActionListener { onClick() }
    }

    private fun setTool(t: DesktopTool) {
        activeTool = t
        lastShapeDimHud = null
        for ((tool, btn) in toolButtons) {
            btn.fillColor = if (tool == t) Color(2, 132, 199) else Color(40, 50, 68)
            btn.strokeColor = if (tool == t) Color(56, 189, 248) else Color(66, 84, 114)
        }
        canvasView.cursor = if (t == DesktopTool.PAN) Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) else Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR)
    }

    private var lastShapeDimHud: String? = null

    private fun setActiveColor(idx: Int) {
        activeColorIdx = idx and 0xFF
        val pc = DesktopPalette.colorForIndex(activeColorIdx)
        activeColorBox.background = pc.awtColor
        activeColorText.text = "#${pc.idx} ${pc.name}"
        if (::mobileColorsOrb.isInitialized) {
            mobileColorsOrb.fillColor = pc.awtColor
            mobileColorsOrb.repaint()
        }
        rebuildPaletteSwatches()
    }

    private fun applyResponsiveStudioLayout() {
        if (!::studioRoot.isInitialized) return
        val mobile = height > width
        if (mobile != isMobileLayout) {
            isMobileLayout = mobile
            studioRoot.remove(desktopTopBar)
            studioRoot.remove(mobileTopBar)
            if (mobile) {
                studioRoot.add(mobileTopBar, BorderLayout.NORTH)
                leftRail.isVisible = false
                rightDock.isVisible = false
                statusLabel.isVisible = false
            } else {
                studioRoot.add(desktopTopBar, BorderLayout.NORTH)
                leftRail.isVisible = true
                rightDock.isVisible = true
                statusLabel.isVisible = true
                mobileToolsExpanded = false
                mobileColorsExpanded = false
            }
            studioRoot.revalidate()
            studioRoot.repaint()
        }
        layoutMobileOverlays()
    }

    private fun layoutMobileOverlays() {
        if (!::canvasLayeredHost.isInitialized) return
        val cw = canvasLayeredHost.width
        val ch = canvasLayeredHost.height
        canvasView.setBounds(0, 0, cw, ch)
        mobileToolsOrb.isVisible = isMobileLayout
        mobileColorsOrb.isVisible = isMobileLayout
        mobileToolsDrawer.isVisible = isMobileLayout && mobileToolsExpanded
        mobileColorsDrawer.isVisible = isMobileLayout && mobileColorsExpanded
        if (isMobileLayout && cw > 0 && ch > 0) {
            val orbSz = 48
            val yOrb = ((ch - orbSz) / 2).coerceAtLeast(10)
            mobileToolsOrb.setBounds(10, yOrb, orbSz, orbSz)
            mobileColorsOrb.setBounds(cw - orbSz - 10, yOrb, orbSz, orbSz)
            val drawerH = (ch - 36).coerceIn(220, 400)
            val drawerY = ((ch - drawerH) / 2).coerceAtLeast(8)
            mobileToolsDrawer.setBounds(64, drawerY, 148, drawerH)
            mobileColorsDrawer.setBounds((cw - 144).coerceAtLeast(10), drawerY, 76, drawerH)
        }
        canvasLayeredHost.revalidate()
        canvasLayeredHost.repaint()
    }

    private fun showMobileMenuPopup(invoker: JComponent) {
        val menu = JPopupMenu()
        fun item(label: String, action: () -> Unit) {
            menu.add(JMenuItem(label).apply { addActionListener { action() } })
        }
        item("Inicio · Galería") { homePanel.setStudioOpen(true); cards.show(rootCards, "HOME") }
        item("Nuevo lienzo") { showNewCanvasDialog() }
        item("Abrir archivo…") { showOpenFileDialog() }
        menu.addSeparator()
        item("Refinar Bordes (De-jag)") { openCleanupDialog(DesktopCleanupMode.DEJAG) }
        item("Ortogonales H/V") { openCleanupDialog(DesktopCleanupMode.STRAIGHTEN_HV) }
        item("Colisiones 8S") { openCleanupDialog(DesktopCleanupMode.CLASH) }
        item("Contorno inteligente") { openContourDialog() }
        item("Recortar lienzo") { openCropDialog() }
        item("Compresión Masiva (Lote RLE8)") { DesktopBatchCompressDialog(this).isVisible = true }
        menu.addSeparator()
        item("Cambiar paleta (${if (paletteMode == DesktopPaletteMode.TOP2) "TOP2 → EVO" else "EVO → TOP2"})") {
            paletteMode = if (paletteMode == DesktopPaletteMode.TOP2) DesktopPaletteMode.EVO else DesktopPaletteMode.TOP2
            rebuildPaletteSwatches()
        }
        item("Espejo: ${when (mirrorMode) { DesktopMirrorMode.NONE -> "Off"; DesktopMirrorMode.FACE -> "360|360"; DesktopMirrorMode.CYLINDER -> "720|720" }}") {
            mirrorMode = when (mirrorMode) {
                DesktopMirrorMode.NONE -> DesktopMirrorMode.FACE
                DesktopMirrorMode.FACE -> DesktopMirrorMode.CYLINDER
                DesktopMirrorMode.CYLINDER -> DesktopMirrorMode.NONE
            }
            canvasView.repaint()
        }
        item("Guías: ${if (showGuides) "ON" else "OFF"}") { showGuides = !showGuides; canvasView.repaint() }
        item("Cuadrícula de píxeles: ${if (showPixelGrid) "ON" else "OFF"}") { showPixelGrid = !showPixelGrid; canvasView.repaint() }
        item("App Android (QR)") { DesktopQrDialog(this).isVisible = true }
        menu.show(invoker, 0, invoker.height)
    }

    private fun confirmExit() {
        val options = arrayOf("Guardar y salir", "Salir sin guardar", "Seguir editando")
        val choice = JOptionPane.showOptionDialog(
            this,
            "¿Quieres guardar tu trabajo en Pictures\\Photon antes de salir?",
            "Salir de Photon BMP",
            JOptionPane.YES_NO_CANCEL_OPTION,
            JOptionPane.QUESTION_MESSAGE,
            null,
            options,
            options[0],
        )
        when (choice) {
            0 -> if (autoSaveBmpToPicturesPhoton()) dispose()
            1 -> dispose()
            else -> Unit
        }
    }

    private fun autoSaveBmpToPicturesPhoton(): Boolean {
        val safeBase = fileName.trim()
            .removeSuffix(".bmp").removeSuffix(".BMP")
            .replace(Regex("[^a-zA-Z0-9._ -]"), "_")
            .trim(' ', '.', '_')
            .ifBlank { "diseno_photon" }
        val targetDir = File(File(System.getProperty("user.home")), "Pictures/Photon")
        return runCatching {
            targetDir.mkdirs()
            val target = File(targetDir, "$safeBase.bmp")
            val bytes = DesktopBmpCodec.encode8BitBmp(canvasW, canvasH, baseIdx, palette)
            target.writeBytes(bytes)
            statusLabel.text = "Guardado automático: Pictures\\Photon\\${target.name} (${DesktopGitHubLibrary.formatSize(bytes.size.toLong())})"
            homePanel.scanLocalFiles()
            true
        }.getOrElse {
            JOptionPane.showMessageDialog(this, "No se pudo guardar en Pictures\\Photon", "Error", JOptionPane.ERROR_MESSAGE)
            false
        }
    }

    private fun rebuildPaletteSwatches() {
        paletteGridPanel.removeAll()
        val colors = if (paletteMode == DesktopPaletteMode.TOP2) DesktopPalette.TOP2_COLORS else DesktopPalette.ALL_COLORS
        paletteGridPanel.layout = GridLayout(0, 2, 5, 5)
        for (pc in colors) {
            val btn = ColorSwatchButton(
                color = pc,
                isSelectedSwatch = pc.idx == activeColorIdx,
                isProtectedSwatch = pc.idx in protectedColors,
            ).apply {
                addMouseListener(object : MouseAdapter() {
                    override fun mousePressed(e: MouseEvent) {
                        if (SwingUtilities.isRightMouseButton(e)) {
                            if (pc.idx in protectedColors) protectedColors.remove(pc.idx) else protectedColors.add(pc.idx)
                            rebuildPaletteSwatches()
                            statusLabel.text = if (pc.idx in protectedColors) "Color #${pc.idx} protegido [P]" else "Color #${pc.idx} desprotegido"
                        } else {
                            setActiveColor(pc.idx)
                        }
                    }
                })
            }
            paletteGridPanel.add(btn)
        }
        paletteGridPanel.revalidate(); paletteGridPanel.repaint()
        if (::mobileColorsDrawer.isInitialized) {
            mobileColorsGrid.removeAll()
            mobileColorsGrid.layout = GridLayout(0, 1, 4, 4)
            for (pc in colors) {
                mobileColorsGrid.add(ColorSwatchButton(pc, pc.idx == activeColorIdx, pc.idx in protectedColors).apply {
                    preferredSize = Dimension(48, 30)
                    addMouseListener(object : MouseAdapter() {
                        override fun mousePressed(e: MouseEvent) {
                            if (SwingUtilities.isRightMouseButton(e)) {
                                if (pc.idx in protectedColors) protectedColors.remove(pc.idx) else protectedColors.add(pc.idx)
                                rebuildPaletteSwatches()
                            } else {
                                setActiveColor(pc.idx)
                                mobileColorsExpanded = false
                                layoutMobileOverlays()
                            }
                        }
                    })
                })
            }
            mobileColorsGrid.revalidate(); mobileColorsGrid.repaint()
        }
    }

    private fun openGitHubTemplate(item: DesktopTemplateItem) {
        statusLabel.text = "Descargando ${item.bmpFileName}…"
        object : SwingWorker<DecodedDesktopBmp?, Unit>() {
            override fun doInBackground(): DecodedDesktopBmp? {
                val bytes = DesktopGitHubLibrary.downloadBmpBytes(item) ?: return null
                return DesktopBmpCodec.decodeImageBytes(bytes, allowEvo = paletteMode == DesktopPaletteMode.EVO)
            }
            override fun done() {
                val dec = runCatching { get() }.getOrNull()
                if (dec == null) {
                    JOptionPane.showMessageDialog(this@PhotonDesktopFrame, "No se pudo descargar ${item.bmpFileName}", "Error", JOptionPane.ERROR_MESSAGE)
                    return
                }
                applyDecodedCanvas(item.baseName, dec, "Plantilla ${item.category.folderName}: ${item.displayTitle}")
            }
        }.execute()
    }

    fun loadFile(file: File) {
        val bytes = runCatching { file.readBytes() }.getOrNull() ?: return
        val dec = DesktopBmpCodec.decodeImageBytes(bytes, allowEvo = paletteMode == DesktopPaletteMode.EVO)
        if (dec == null) {
            JOptionPane.showMessageDialog(this, "No se pudo leer el archivo ${file.name}", "Error", JOptionPane.ERROR_MESSAGE)
            return
        }
        lastDir = file.parentFile
        applyDecodedCanvas(file.nameWithoutExtension, dec, "Abierto ${file.name}")
    }

    private fun applyDecodedCanvas(name: String, dec: DecodedDesktopBmp, status: String) {
        fileName = name
        canvasW = dec.width; canvasH = dec.height
        palette = dec.palette; baseIdx = dec.indices
        backingImage = DesktopBmpCodec.indicesToBufferedImage(baseIdx, canvasW, canvasH, palette)
        history.clear(); historyPos = -1
        pushHistory(status)
        val stats = DesktopCropEngine.analyzeCourseColors(baseIdx, canvasW, canvasH)
        title = "Photon BMP · $fileName ($canvasW×$canvasH)"
        statusLabel.text = "$status · ${if (dec.isNative8Bit) "BMP 8-bit exacto" else "Cuantizado Photon"} · ${stats.uniqueColors} colores (máx. ${stats.maxPerRow}/pasada)"
        homePanel.setStudioOpen(true)
        cards.show(rootCards, "STUDIO")
        SwingUtilities.invokeLater { canvasView.fitToScreen() }
    }

    private fun showNewCanvasDialog() {
        val presets = arrayOf(
            "1440×4360 (Santoni estándar)",
            "1440×5040 (Santoni largo)",
            "1440×6360 (Santoni extra)",
            "720×1200",
            "288×360",
            "144×200 (Calcetín 144 agujas)",
            "168×220 (Calcetín 168 agujas)",
            "200×260 (Calcetín 200 agujas)",
            "Personalizado",
        )
        val combo = JComboBox(presets)
        val wSpin = JSpinner(SpinnerNumberModel(1440, 16, 8192, 8))
        val hSpin = JSpinner(SpinnerNumberModel(4360, 16, 16384, 8))
        combo.addActionListener {
            val dims = when (combo.selectedIndex) {
                0 -> 1440 to 4360
                1 -> 1440 to 5040
                2 -> 1440 to 6360
                3 -> 720 to 1200
                4 -> 288 to 360
                5 -> 144 to 200
                6 -> 168 to 220
                7 -> 200 to 260
                else -> null
            }
            if (dims != null) { wSpin.value = dims.first; hSpin.value = dims.second }
        }
        val panel = JPanel(GridLayout(0, 2, 8, 6)).apply {
            add(JLabel("Medida rápida:")); add(combo)
            add(JLabel("Ancho (agujas):")); add(wSpin)
            add(JLabel("Alto (pasadas):")); add(hSpin)
        }
        if (JOptionPane.showConfirmDialog(this, panel, "Nuevo lienzo Photon BMP", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            val w = wSpin.value as Int; val h = hSpin.value as Int
            val pal = DesktopPalette.buildMasterPalette(null)
            val idx = ByteArray(w * h) { 11.toByte() }
            applyDecodedCanvas("nuevo_${w}x${h}", DecodedDesktopBmp(w, h, idx, pal, true), "Nuevo lienzo ${w}×${h}")
        }
    }

    private fun showOpenFileDialog() {
        val fd = FileDialog(this, "Abrir BMP o Imagen", FileDialog.LOAD).apply {
            lastDir?.let { directory = it.absolutePath }
            file = "*.bmp;*.png;*.jpg;*.jpeg"
        }
        fd.isVisible = true
        val dir = fd.directory ?: return
        val name = fd.file ?: return
        loadFile(File(dir, name))
    }

    private fun showSaveBmpDialog(compressedRle8: Boolean = false) {
        val dlgTitle = if (compressedRle8) "Guardar BMP Comprimido RLE8 (sin pérdida)" else "Guardar BMP 8-bit Photon"
        val defaultName = if (compressedRle8) "${fileName}_rle8.bmp" else "$fileName.bmp"
        val fd = FileDialog(this, dlgTitle, FileDialog.SAVE).apply {
            lastDir?.let { directory = it.absolutePath }
            file = defaultName
        }
        fd.isVisible = true
        val dir = fd.directory ?: return
        val name = fd.file ?: return
        var target = File(dir, name)
        if (!target.name.endsWith(".bmp", ignoreCase = true)) target = File(target.parentFile, "${target.name}.bmp")
        lastDir = target.parentFile
        val bytes = if (compressedRle8) {
            DesktopBmpCodec.encode8BitBmpRle8(canvasW, canvasH, baseIdx, palette)
        } else {
            DesktopBmpCodec.encode8BitBmp(canvasW, canvasH, baseIdx, palette)
        }
        target.writeBytes(bytes)
        val kind = if (compressedRle8) "BMP RLE8 sin pérdida" else "BMP 8-bit exacto"
        statusLabel.text = "Guardado $kind: ${target.name} (${DesktopGitHubLibrary.formatSize(bytes.size.toLong())})"
    }

    private fun openCropDialog() {
        DesktopCropDialog(this, baseIdx, canvasW, canvasH, palette) { cropped, bounds ->
            canvasW = bounds.width
            canvasH = bounds.height
            baseIdx = cropped
            backingImage = DesktopBmpCodec.indicesToBufferedImage(baseIdx, canvasW, canvasH, palette)
            history.clear(); historyPos = -1
            pushHistory("Recortar ${canvasW}×${canvasH}")
            val stats = DesktopCropEngine.analyzeCourseColors(baseIdx, canvasW, canvasH)
            title = "Photon BMP · $fileName ($canvasW×$canvasH)"
            statusLabel.text = "Lienzo recortado a ${canvasW}×${canvasH} px · ${stats.uniqueColors} colores (máx. ${stats.maxPerRow}/pasada)"
            SwingUtilities.invokeLater { canvasView.fitToScreen() }
        }.isVisible = true
    }

    private fun openPerfectionDialog() {
        DesktopPerfectionDialog(this, baseIdx, canvasW, canvasH, palette, protectedColors.toSet()) { newIdx, nw, nh, changed ->
            canvasW = nw; canvasH = nh; baseIdx = newIdx
            backingImage = DesktopBmpCodec.indicesToBufferedImage(baseIdx, canvasW, canvasH, palette)
            history.clear(); historyPos = -1
            pushHistory("Perfección ($changed px)")
            title = "Photon BMP · $fileName ($canvasW×$canvasH)"
            statusLabel.text = "Perfección aplicada: $changed px corregidos"
            homePanel.setStudioOpen(true)
            cards.show(rootCards, "STUDIO")
            SwingUtilities.invokeLater { canvasView.fitToScreen() }
        }.isVisible = true
    }

    private fun openCleanupDialog(initialMode: DesktopCleanupMode) {
        DesktopCleanupDialog(this, baseIdx, canvasW, canvasH, palette, protectedColors.toSet(), initialMode) { newIdx, label ->
            baseIdx = newIdx
            refreshBackingImage()
            pushHistory(label)
            statusLabel.text = "Aplicado: $label"
        }.isVisible = true
    }

    private fun openContourDialog() {
        val detected = DesktopEdgeCleanupEngine.detectCanvasColors(baseIdx, 20).map { it.first }
        val opts = (detected + DesktopPalette.ALL_COLORS.map { it.idx }).distinct().map {
            val c = DesktopPalette.colorForIndex(it); "#${c.idx} ${c.name}" to c.idx
        }
        val labels = opts.map { it.first }.toTypedArray()
        val tgtBox = JComboBox(labels)
        val cntBox = JComboBox(labels).apply { selectedIndex = opts.indexOfFirst { it.second == activeColorIdx }.coerceAtLeast(0) }
        val thickSpin = JSpinner(SpinnerNumberModel(1, 1, 8, 1))
        val p = JPanel(GridLayout(0, 2, 8, 6)).apply {
            add(JLabel("Color objetivo (figura):")); add(tgtBox)
            add(JLabel("Color del contorno:")); add(cntBox)
            add(JLabel("Grosor (px):")); add(thickSpin)
        }
        if (JOptionPane.showConfirmDialog(this, p, "Contorno Inteligente Photon", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            val tgt = opts[tgtBox.selectedIndex].second
            val cnt = opts[cntBox.selectedIndex].second
            val (out, changed) = DesktopEdgeCleanupEngine.applyContour(baseIdx, canvasW, canvasH, tgt, cnt, thickSpin.value as Int, protectedColors)
            baseIdx = out; refreshBackingImage(); pushHistory("Contorno #$tgt -> #$cnt")
            statusLabel.text = "Contorno aplicado: $changed px"
        }
    }

    private fun refreshBackingImage() {
        backingImage = DesktopBmpCodec.indicesToBufferedImage(baseIdx, canvasW, canvasH, palette)
        canvasView.repaint()
    }

    private fun pushHistory(label: String) {
        while (history.size > historyPos + 1) history.removeAt(history.lastIndex)
        history.add(label to baseIdx.copyOf())
        if (history.size > 35) history.removeAt(0)
        historyPos = history.lastIndex
    }

    private fun undo() {
        if (historyPos <= 0) return
        historyPos--
        baseIdx = history[historyPos].second.copyOf()
        refreshBackingImage()
        statusLabel.text = "Deshecho: ${history[historyPos].first}"
    }

    private fun redo() {
        if (historyPos >= history.lastIndex) return
        historyPos++
        baseIdx = history[historyPos].second.copyOf()
        refreshBackingImage()
        statusLabel.text = "Rehecho: ${history[historyPos].first}"
    }

    private fun installKeyShortcuts() {
        val im = rootPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
        val am = rootPane.actionMap
        fun bind(ks: KeyStroke, name: String, fn: () -> Unit) {
            im.put(ks, name); am.put(name, object : AbstractAction() { override fun actionPerformed(e: java.awt.event.ActionEvent?) = fn() })
        }
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_Z, KeyEvent.CTRL_DOWN_MASK), "undo") { undo() }
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_Y, KeyEvent.CTRL_DOWN_MASK), "redo") { redo() }
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_O, KeyEvent.CTRL_DOWN_MASK), "open") { showOpenFileDialog() }
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_S, KeyEvent.CTRL_DOWN_MASK), "save") { autoSaveBmpToPicturesPhoton() }
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_N, KeyEvent.CTRL_DOWN_MASK), "new") { showNewCanvasDialog() }
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "confirmShapeHud") { lastShapeDimHud = null; canvasView.repaint() }
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "clearShapeHud") { lastShapeDimHud = null; canvasView.repaint() }
    }

    private fun installDragAndDrop() {
        DropTarget(this, object : DropTargetAdapter() {
            @Suppress("UNCHECKED_CAST")
            override fun drop(dtde: DropTargetDropEvent) {
                dtde.acceptDrop(DnDConstants.ACTION_COPY)
                val files = runCatching { dtde.transferable.getTransferData(DataFlavor.javaFileListFlavor) as? List<File> }.getOrNull()
                files?.firstOrNull()?.let { loadFile(it) }
            }
        })
    }

    private fun loadAppImage(): Image? = runCatching {
        javaClass.getResourceAsStream("/ic_photon_logo.jpg")?.use { ImageIO.read(it) }
    }.getOrNull()

    private fun loadAppIcon(sz: Int): ImageIcon? = loadAppImage()?.let { ImageIcon(it.getScaledInstance(sz, sz, Image.SCALE_SMOOTH)) }

    inner class StudioCanvasPanel : JPanel() {
        private var zoom = 0.25
        private var panX = 0.0
        private var panY = 0.0
        private var panning = false
        private var panStart = 0 to 0
        private var dragStartImg: Pair<Int, Int>? = null
        private var dragCurImg: Pair<Int, Int>? = null
        private var lastBrushImg: Pair<Int, Int>? = null
        private var draftSnapshot: ByteArray? = null

        init {
            background = Color(30, 38, 52)
            addMouseWheelListener { e ->
                val factor = if (e.wheelRotation < 0) 1.25 else 1.0 / 1.25
                val oldZoom = zoom
                val newZoom = (zoom * factor).coerceIn(0.05, 80.0)
                // Zoom hacia el cursor
                panX = e.x - (e.x - panX) * (newZoom / oldZoom)
                panY = e.y - (e.y - panY) * (newZoom / oldZoom)
                zoom = newZoom
                repaint()
            }
            val ma = object : MouseAdapter() {
                override fun mousePressed(e: MouseEvent) {
                    if (SwingUtilities.isMiddleMouseButton(e) || activeTool == DesktopTool.PAN) {
                        panning = true; panStart = e.x to e.y; return
                    }
                    val (ix, iy) = screenToImg(e.x, e.y)
                    if (e.isAltDown || activeTool == DesktopTool.EYEDROPPER) {
                        if (ix in 0 until canvasW && iy in 0 until canvasH) {
                            setActiveColor(baseIdx[iy * canvasW + ix].toInt() and 0xFF)
                        }
                        return
                    }
                    when (activeTool) {
                        DesktopTool.BRUSH -> {
                            DesktopDrawingEngine.plotDisc(baseIdx, canvasW, canvasH, ix, iy, max(0, (strokeWidth - 1) / 2), activeColorIdx, protectedColors, mirrorMode)
                            lastBrushImg = ix to iy
                            refreshBackingImage()
                        }
                        DesktopTool.LINE, DesktopTool.RECT, DesktopTool.ELLIPSE -> {
                            draftSnapshot = baseIdx.copyOf()
                            dragStartImg = ix to iy; dragCurImg = ix to iy
                        }
                        DesktopTool.FILL -> {
                            val changed = DesktopDrawingEngine.floodFill(baseIdx, canvasW, canvasH, ix, iy, activeColorIdx, protectedColors, mirrorMode)
                            if (changed > 0) { refreshBackingImage(); pushHistory("Relleno área ($changed px)") }
                        }
                        DesktopTool.FILL_COLOR -> {
                            if (ix in 0 until canvasW && iy in 0 until canvasH) {
                                val target = baseIdx[iy * canvasW + ix].toInt() and 0xFF
                                val changed = DesktopDrawingEngine.replaceColorGlobal(baseIdx, target, activeColorIdx, protectedColors)
                                if (changed > 0) { refreshBackingImage(); pushHistory("Relleno color ($changed px)") }
                            }
                        }
                        else -> Unit
                    }
                }

                override fun mouseDragged(e: MouseEvent) {
                    if (panning) {
                        panX += (e.x - panStart.first); panY += (e.y - panStart.second)
                        panStart = e.x to e.y; repaint(); return
                    }
                    val (ix, iy) = screenToImg(e.x, e.y)
                    updateCoordsHud(ix, iy)
                    when (activeTool) {
                        DesktopTool.BRUSH -> {
                            val prev = lastBrushImg ?: (ix to iy)
                            DesktopDrawingEngine.drawLine(baseIdx, canvasW, canvasH, prev.first, prev.second, ix, iy, strokeWidth, activeColorIdx, protectedColors, mirrorMode)
                            lastBrushImg = ix to iy
                            refreshBackingImage()
                        }
                        DesktopTool.LINE, DesktopTool.RECT, DesktopTool.ELLIPSE -> {
                            val st = dragStartImg ?: return
                            val snap = draftSnapshot ?: return
                            System.arraycopy(snap, 0, baseIdx, 0, snap.size)
                            dragCurImg = ix to iy
                            when (activeTool) {
                                DesktopTool.LINE -> DesktopDrawingEngine.drawLine(baseIdx, canvasW, canvasH, st.first, st.second, ix, iy, strokeWidth, activeColorIdx, protectedColors, mirrorMode)
                                DesktopTool.RECT -> DesktopDrawingEngine.drawRect(baseIdx, canvasW, canvasH, st.first, st.second, ix, iy, filled, strokeWidth, activeColorIdx, protectedColors, mirrorMode)
                                DesktopTool.ELLIPSE -> DesktopDrawingEngine.drawEllipse(baseIdx, canvasW, canvasH, st.first, st.second, ix, iy, filled, strokeWidth, activeColorIdx, protectedColors, mirrorMode)
                                else -> Unit
                            }
                            val dw = max(1, kotlin.math.abs(ix - st.first))
                            val dh = max(1, kotlin.math.abs(iy - st.second))
                            lastShapeDimHud = "↔$dw ag × ↕$dh pas"
                            updateCoordsHud(ix, iy)
                            refreshBackingImage()
                        }
                        else -> Unit
                    }
                }

                override fun mouseReleased(e: MouseEvent) {
                    if (panning) { panning = false; return }
                    if (lastBrushImg != null) { lastBrushImg = null; pushHistory("Trazo libre") }
                    if (draftSnapshot != null) { draftSnapshot = null; dragStartImg = null; dragCurImg = null; pushHistory(activeTool.label) }
                }

                override fun mouseMoved(e: MouseEvent) {
                    val (ix, iy) = screenToImg(e.x, e.y)
                    updateCoordsHud(ix, iy)
                }
            }
            addMouseListener(ma); addMouseMotionListener(ma)
        }

        fun fitToScreen() {
            if (width <= 0 || height <= 0) return
            zoom = min((width - 40.0) / max(1, canvasW), (height - 40.0) / max(1, canvasH)).coerceIn(0.05, 20.0)
            panX = (width - canvasW * zoom) / 2.0
            panY = (height - canvasH * zoom) / 2.0
            repaint()
        }

        private fun screenToImg(sx: Int, sy: Int): Pair<Int, Int> {
            val ix = floor((sx - panX) / zoom).toInt()
            val iy = floor((sy - panY) / zoom).toInt()
            return ix to iy
        }

        private fun updateCoordsHud(ix: Int, iy: Int) {
            val idxStr = if (ix in 0 until canvasW && iy in 0 until canvasH) {
                val c = DesktopPalette.colorForIndex(baseIdx[iy * canvasW + ix].toInt() and 0xFF)
                "#${c.idx} ${c.name}"
            } else "—"
            val dimSuffix = lastShapeDimHud?.let { " | $it" } ?: ""
            coordsLabel.text = "${canvasW}×${canvasH} | ${(zoom * 100).roundToInt()}% | X:$ix, Y:$iy | $idxStr$dimSuffix"
            mobileZoomBtn.text = "${(zoom * 100).roundToInt()}%"
        }

        override fun paintComponent(g: Graphics) {
            super.paintComponent(g)
            val g2 = g as Graphics2D
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR)
            val dw = (canvasW * zoom).roundToInt()
            val dh = (canvasH * zoom).roundToInt()
            val x0 = panX.roundToInt(); val y0 = panY.roundToInt()

            g2.color = Color(12, 16, 22)
            g2.fillRect(x0 - 2, y0 - 2, dw + 4, dh + 4)
            g2.drawImage(backingImage, x0, y0, dw, dh, null)

            // Cuadrícula de píxeles estilo Paint / Photoshop en zoom >= 550%
            if (showPixelGrid && zoom >= 5.5) {
                g2.color = Color(148, 163, 184, 72)
                val visX0 = max(0, floor(-panX / zoom).toInt())
                val visX1 = min(canvasW, floor((width - panX) / zoom).toInt() + 1)
                val visY0 = max(0, floor(-panY / zoom).toInt())
                val visY1 = min(canvasH, floor((height - panY) / zoom).toInt() + 1)
                for (px in visX0..visX1) {
                    val sx = (panX + px * zoom).roundToInt()
                    g2.drawLine(sx, max(y0, 0), sx, min(y0 + dh, height))
                }
                for (py in visY0..visY1) {
                    val sy = (panY + py * zoom).roundToInt()
                    g2.drawLine(max(x0, 0), sy, min(x0 + dw, width), sy)
                }
            }

            // Guías Santoni (eje central 50% y cuartos 25% / 75%)
            if (showGuides) {
                val oldStroke = g2.stroke
                g2.stroke = BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, floatArrayOf(6f, 6f), 0f)
                g2.color = Color(239, 68, 68, 175)
                val midX = (panX + (canvasW / 2.0) * zoom).roundToInt()
                g2.drawLine(midX, y0, midX, y0 + dh)
                g2.color = Color(56, 189, 248, 130)
                val q1 = (panX + (canvasW * 0.25) * zoom).roundToInt()
                val q3 = (panX + (canvasW * 0.75) * zoom).roundToInt()
                g2.drawLine(q1, y0, q1, y0 + dh)
                g2.drawLine(q3, y0, q3, y0 + dh)
                g2.stroke = oldStroke
            }
        }
    }
}
