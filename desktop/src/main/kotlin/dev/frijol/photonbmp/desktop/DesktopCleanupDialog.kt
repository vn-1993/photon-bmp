package dev.frijol.photonbmp.desktop

import java.awt.BorderLayout
import java.awt.Color
import java.awt.Cursor
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Font
import java.awt.Frame
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.GridLayout
import java.awt.RenderingHints
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.awt.image.BufferedImage
import javax.swing.BorderFactory
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.JButton
import javax.swing.JCheckBox
import javax.swing.JComboBox
import javax.swing.JDialog
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.JSplitPane
import javax.swing.JTabbedPane
import javax.swing.SwingUtilities
import javax.swing.SwingWorker
import kotlin.math.max
import kotlin.math.min

/**
 * Diálogo modal nativo de Limpieza 1:1 para Windows:
 * Pestañas: ✨ Limpiar Dentado | 📏 Rectas H/V | 🧲 Choques 8S
 * Incluye vista previa con zoom de rueda/arrastre, Después / Cambios (magenta) / Antes,
 * 🔍 Zoom cambio y Siguiente zona ▶.
 */
class DesktopCleanupDialog(
    owner: Frame,
    private val srcIdx: ByteArray,
    private val width: Int,
    private val height: Int,
    private val palette: ByteArray,
    private val protectedColors: Set<Int>,
    initialMode: DesktopCleanupMode = DesktopCleanupMode.DEJAG,
    private val onApply: (ByteArray, String) -> Unit,
) : JDialog(owner, "Refinar Bordes · Dentado, Ortogonales H/V y Colisiones 8S", true) {

    private val canvasColors = DesktopEdgeCleanupEngine.detectCanvasColors(srcIdx, 20).map { it.first }
    private var mode = initialMode
    private var viewMode = DesktopCleanupView.AFTER
    private var zoomToFocus = false
    private var focusIndex = 0
    private var lastResult: DesktopCleanupResult? = null
    private var workerGen = 0

    // Opciones editables
    private var dejagOpts = DesktopDejagOptions(protectedColors = protectedColors)
    private var straightOpts = DesktopStraightenOptions(protectedColors = protectedColors)
    private var clashOpts: DesktopClashOptions

    private val previewPanel = ZoomableImagePanel()
    private val statsLabel = JLabel("Calculando vista previa…")
    private val applyBtn = FlatButton("Aplicar al BMP", bg = Color(5, 150, 105), borderColor = Color(52, 211, 153))
    private val resetZoomBtn = FlatButton("100% / Encajar", bg = Color(46, 56, 74))
    private val zoomFocusBtn = FlatButton("Zoom al cambio", bg = Color(46, 56, 74))
    private val prevZoneBtn = FlatButton("◀", bg = Color(46, 56, 74))
    private val nextZoneBtn = FlatButton("▶", bg = Color(46, 56, 74))
    private val zoneLabel = JLabel("")
    private val tabs = JTabbedPane()

    init {
        val tc = DesktopThemeManager.colors
        val presentSet = canvasColors.toSet()
        val defRep = if (1 in presentSet) 1 else (canvasColors.firstOrNull() ?: 1)
        val defTgt = if (9 in presentSet) 9 else (canvasColors.firstOrNull { it != defRep } ?: 9)
        val defBrd = if (50 in presentSet) 50 else (canvasColors.firstOrNull { it != defRep && it != defTgt } ?: 50)
        clashOpts = DesktopClashOptions(defTgt, defBrd, defRep, gapPx = 2, includeDiag = true, protectedColors = protectedColors)

        setSize(1020, 730)
        setLocationRelativeTo(owner)
        layout = BorderLayout(8, 8)
        contentPane.background = tc.bg

        // Panel izquierdo: Preview con barra superior de vista
        val leftPane = JPanel(BorderLayout(6, 6)).apply {
            background = tc.bg
            border = BorderFactory.createEmptyBorder(8, 8, 8, 4)
        }
        val viewBar = JPanel(FlowLayout(FlowLayout.LEFT, 5, 4)).apply { background = tc.surface }
        val btnAfter = smallToggle(dtr("Después"), true) { setView(DesktopCleanupView.AFTER) }
        val btnDiff = smallToggle(dtr("Cambios (Magenta)"), false) { setView(DesktopCleanupView.DIFF) }
        val btnBefore = smallToggle(dtr("Antes"), false) { setView(DesktopCleanupView.BEFORE) }
        val viewButtons = listOf(btnAfter to DesktopCleanupView.AFTER, btnDiff to DesktopCleanupView.DIFF, btnBefore to DesktopCleanupView.BEFORE)
        fun refreshViewBtns() {
            for ((b, m) in viewButtons) {
                b.fillColor = if (viewMode == m) tc.accentBg else tc.surfaceElevated
                b.foreground = if (viewMode == m) Color.WHITE else tc.textPrimary
                b.strokeColor = if (viewMode == m) tc.accent else tc.border
            }
        }
        btnAfter.addActionListener { viewMode = DesktopCleanupView.AFTER; refreshViewBtns(); rerenderPreviewOnly() }
        btnDiff.addActionListener { viewMode = DesktopCleanupView.DIFF; refreshViewBtns(); rerenderPreviewOnly() }
        btnBefore.addActionListener { viewMode = DesktopCleanupView.BEFORE; refreshViewBtns(); rerenderPreviewOnly() }
        refreshViewBtns()

        resetZoomBtn.addActionListener { previewPanel.resetView() }
        zoomFocusBtn.addActionListener {
            zoomToFocus = !zoomToFocus
            zoomFocusBtn.fillColor = if (zoomToFocus) tc.accentBg else tc.surfaceElevated
            zoomFocusBtn.strokeColor = if (zoomToFocus) tc.accent else tc.border
            rerenderPreviewOnly()
        }
        prevZoneBtn.addActionListener {
            val pts = lastResult?.focusPoints ?: return@addActionListener
            if (pts.isEmpty()) return@addActionListener
            focusIndex = (focusIndex - 1 + pts.size) % pts.size
            zoomToFocus = true
            zoomFocusBtn.fillColor = tc.accentBg
            rerenderPreviewOnly()
        }
        nextZoneBtn.addActionListener {
            val pts = lastResult?.focusPoints ?: return@addActionListener
            if (pts.isEmpty()) return@addActionListener
            focusIndex = (focusIndex + 1) % pts.size
            zoomToFocus = true
            zoomFocusBtn.fillColor = tc.accentBg
            rerenderPreviewOnly()
        }
        zoneLabel.foreground = tc.accent
        zoneLabel.font = Font("Consolas", Font.BOLD, 11)
        viewBar.add(btnAfter); viewBar.add(btnDiff); viewBar.add(btnBefore)
        viewBar.add(resetZoomBtn); viewBar.add(zoomFocusBtn)
        viewBar.add(prevZoneBtn); viewBar.add(zoneLabel); viewBar.add(nextZoneBtn)

        statsLabel.foreground = tc.success
        statsLabel.font = Font("Segoe UI", Font.BOLD, 12)
        statsLabel.border = BorderFactory.createEmptyBorder(4, 6, 4, 6)

        leftPane.add(viewBar, BorderLayout.NORTH)
        leftPane.add(previewPanel, BorderLayout.CENTER)
        leftPane.add(statsLabel, BorderLayout.SOUTH)

        // Panel derecho: Pestañas de los 3 modos
        tabs.addTab("Dentado", JScrollPane(buildDejagPanel()))
        tabs.addTab("Rectas H/V", JScrollPane(buildStraightenPanel()))
        tabs.addTab("Choques 8S", JScrollPane(buildClashPanel()))
        tabs.selectedIndex = when (initialMode) {
            DesktopCleanupMode.DEJAG -> 0
            DesktopCleanupMode.STRAIGHTEN_HV -> 1
            DesktopCleanupMode.CLASH -> 2
        }
        tabs.addChangeListener {
            mode = when (tabs.selectedIndex) {
                0 -> DesktopCleanupMode.DEJAG
                1 -> DesktopCleanupMode.STRAIGHTEN_HV
                else -> DesktopCleanupMode.CLASH
            }
            focusIndex = 0
            recomputeAsync()
        }

        val split = JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftPane, tabs).apply {
            resizeWeight = 0.60
            dividerLocation = 560
            border = null
        }
        add(split, BorderLayout.CENTER)

        // Barra inferior
        val footer = JPanel(FlowLayout(FlowLayout.RIGHT, 10, 8)).apply { background = Color(32, 40, 54) }
        val cancelBtn = FlatButton("Cancelar", bg = Color(46, 56, 74)).apply { addActionListener { dispose() } }
        applyBtn.apply {
            font = Font("Segoe UI", Font.BOLD, 13)
            isEnabled = false
            addActionListener {
                val res = lastResult ?: return@addActionListener
                val label = when (mode) {
                    DesktopCleanupMode.DEJAG -> "Limpiar dentado (${res.changedPixels} px)"
                    DesktopCleanupMode.STRAIGHTEN_HV -> "Enderezar rectas H/V (${res.changedPixels} px)"
                    DesktopCleanupMode.CLASH -> "Choques 8S (${res.regionsAffected} bloques)"
                }
                onApply(res.indices, label)
                dispose()
            }
        }
        footer.add(cancelBtn); footer.add(applyBtn)
        add(footer, BorderLayout.SOUTH)

        recomputeAsync()
    }

    private fun setView(v: DesktopCleanupView) { viewMode = v }

    private fun smallToggle(text: String, active: Boolean, onClick: () -> Unit): FlatButton = FlatButton(
        text = text,
        bg = if (active) Color(2, 132, 199) else Color(46, 56, 74),
        fg = Color.WHITE,
    ).apply {
        addActionListener { onClick() }
    }

    private fun buildColorCombo(includeNone: String?, initial: Int?): JComboBox<ColorOption> {
        val items = ArrayList<ColorOption>()
        if (includeNone != null) items.add(ColorOption(null, includeNone))
        val added = HashSet<Int>()
        for (c in canvasColors) {
            if (added.add(c)) {
                val pc = DesktopPalette.colorForIndex(c)
                items.add(ColorOption(c, "#${pc.idx} ${pc.name} (en lienzo)"))
            }
        }
        for (pc in DesktopPalette.ALL_COLORS) {
            if (added.add(pc.idx)) items.add(ColorOption(pc.idx, "#${pc.idx} ${pc.name}"))
        }
        return JComboBox(items.toTypedArray()).apply {
            maximumSize = Dimension(340, 30)
            selectedIndex = items.indexOfFirst { it.idx == initial }.coerceAtLeast(0)
        }
    }

    private data class ColorOption(val idx: Int?, val label: String) {
        override fun toString(): String = label
    }

    private fun buildDejagPanel(): JPanel = JPanel().apply {
        layout = BoxLayout(this, BoxLayout.Y_AXIS)
        border = BorderFactory.createEmptyBorder(10, 10, 10, 10)
        add(JLabel("<html><b>Suaviza dientes en diagonales y curvas 1:1</b><br>Sin anti-aliasing y protegiendo rayas finas.</html>"))
        add(Box.createVerticalStrut(10))

        val tgtCombo = buildColorCombo("Todos los colores de figura", dejagOpts.targetColorIdx)
        val bgCombo = buildColorCombo("Cualquier color vecino", dejagOpts.bgColorIdx)
        val strCombo = JComboBox(arrayOf(1, 2, 3, 4, 5)).apply { selectedItem = dejagOpts.strength }
        val passCombo = JComboBox(arrayOf(1, 2, 3)).apply { selectedItem = dejagOpts.passes }
        val axisCombo = JComboBox(arrayOf("Ambos (V+H)", "Vertical (↕)", "Horizontal (↔)"))
        val teethChk = JCheckBox("Quitar dientes/muescas de 1 px", dejagOpts.remove1PxTeeth)
        val thinChk = JCheckBox("Proteger rayas finas (2–5 px)", dejagOpts.preserveThinWidth)

        fun sync() {
            dejagOpts = dejagOpts.copy(
                targetColorIdx = (tgtCombo.selectedItem as ColorOption).idx,
                bgColorIdx = (bgCombo.selectedItem as ColorOption).idx,
                strength = strCombo.selectedItem as Int,
                passes = passCombo.selectedItem as Int,
                axis = when (axisCombo.selectedIndex) { 1 -> DesktopAxis.VERTICAL; 2 -> DesktopAxis.HORIZONTAL; else -> DesktopAxis.BOTH },
                remove1PxTeeth = teethChk.isSelected,
                preserveThinWidth = thinChk.isSelected,
            )
            recomputeAsync()
        }
        tgtCombo.addActionListener { sync() }; bgCombo.addActionListener { sync() }
        strCombo.addActionListener { sync() }; passCombo.addActionListener { sync() }
        axisCombo.addActionListener { sync() }; teethChk.addActionListener { sync() }; thinChk.addActionListener { sync() }

        addLabeled("Color a limpiar:", tgtCombo)
        addLabeled("Solo contra color de fondo:", bgCombo)
        addLabeled("Intensidad (1 suave – 5 fuerte):", strCombo)
        addLabeled("Pasadas:", passCombo)
        addLabeled("Dirección:", axisCombo)
        add(teethChk); add(thinChk)
        add(Box.createVerticalGlue())
    }

    private fun buildStraightenPanel(): JPanel = JPanel().apply {
        layout = BoxLayout(this, BoxLayout.Y_AXIS)
        border = BorderFactory.createEmptyBorder(10, 10, 10, 10)
        add(JLabel("<html><b>Endereza rayas verticales y horizontales</b><br>Elimina desvíos largos de 1–4 px dejando diagonales intactas.</html>"))
        add(Box.createVerticalStrut(10))

        val tgtCombo = buildColorCombo("Todos los colores de figura", straightOpts.targetColorIdx)
        val bgCombo = buildColorCombo("Cualquier color vecino", straightOpts.bgColorIdx)
        val tolCombo = JComboBox(arrayOf(1, 2, 3, 4)).apply { selectedItem = straightOpts.tolerancePx }
        val minLenCombo = JComboBox(arrayOf(8, 12, 20, 30)).apply { selectedItem = straightOpts.minLineLength }
        val axisCombo = JComboBox(arrayOf("Ambos (H+V)", "Solo Verticales (↕)", "Solo Horizontales (↔)"))
        val teethChk = JCheckBox("Quitar puntitos de 1 px antes", straightOpts.remove1PxTeeth)
        val thinChk = JCheckBox("Proteger rayas finas", straightOpts.preserveThinWidth)

        fun sync() {
            straightOpts = straightOpts.copy(
                targetColorIdx = (tgtCombo.selectedItem as ColorOption).idx,
                bgColorIdx = (bgCombo.selectedItem as ColorOption).idx,
                tolerancePx = tolCombo.selectedItem as Int,
                minLineLength = minLenCombo.selectedItem as Int,
                axis = when (axisCombo.selectedIndex) { 1 -> DesktopAxis.VERTICAL; 2 -> DesktopAxis.HORIZONTAL; else -> DesktopAxis.BOTH },
                remove1PxTeeth = teethChk.isSelected,
                preserveThinWidth = thinChk.isSelected,
            )
            recomputeAsync()
        }
        tgtCombo.addActionListener { sync() }; bgCombo.addActionListener { sync() }
        tolCombo.addActionListener { sync() }; minLenCombo.addActionListener { sync() }
        axisCombo.addActionListener { sync() }; teethChk.addActionListener { sync() }; thinChk.addActionListener { sync() }

        addLabeled("Color a enderezar:", tgtCombo)
        addLabeled("Solo contra color de fondo:", bgCombo)
        addLabeled("Tolerancia de desvío (px):", tolCombo)
        addLabeled("Largo mínimo de tramo recto (px):", minLenCombo)
        addLabeled("Dirección:", axisCombo)
        add(teethChk); add(thinChk)
        add(Box.createVerticalGlue())
    }

    private fun buildClashPanel(): JPanel = JPanel().apply {
        layout = BoxLayout(this, BoxLayout.Y_AXIS)
        border = BorderFactory.createEmptyBorder(10, 10, 10, 10)
        add(JLabel("<html><b>Auto-Cierre de Choques Santoni 8S</b><br>Cierra bloques conectados al chocar con la frontera.</html>"))
        add(Box.createVerticalStrut(10))

        val tgtCombo = buildColorCombo(null, clashOpts.targetIdx)
        val brdCombo = buildColorCombo(null, clashOpts.borderIdx)
        val repCombo = buildColorCombo(null, clashOpts.replaceIdx)
        val gapCombo = JComboBox(arrayOf(0, 1, 2, 3)).apply { selectedItem = clashOpts.gapPx }
        val diagChk = JCheckBox("Incluir toque diagonal", clashOpts.includeDiag)

        fun sync() {
            clashOpts = clashOpts.copy(
                targetIdx = (tgtCombo.selectedItem as ColorOption).idx ?: 9,
                borderIdx = (brdCombo.selectedItem as ColorOption).idx ?: 50,
                replaceIdx = (repCombo.selectedItem as ColorOption).idx ?: 1,
                gapPx = gapCombo.selectedItem as Int,
                includeDiag = diagChk.isSelected,
            )
            recomputeAsync()
        }
        tgtCombo.addActionListener { sync() }; brdCombo.addActionListener { sync() }
        repCombo.addActionListener { sync() }; gapCombo.addActionListener { sync() }; diagChk.addActionListener { sync() }

        addLabeled("Color a cerrar (ej. Azul #9):", tgtCombo)
        addLabeled("Si choca con (ej. Cian #50):", brdCombo)
        addLabeled("Cambiar a (ej. Negro #1):", repCombo)
        addLabeled("Tolerancia antes del choque (px):", gapCombo)
        add(diagChk)
        add(Box.createVerticalGlue())
    }

    private fun JPanel.addLabeled(label: String, comp: java.awt.Component) {
        add(JLabel(label).apply { alignmentX = LEFT_ALIGNMENT })
        add(Box.createVerticalStrut(3))
        if (comp is javax.swing.JComponent) comp.alignmentX = LEFT_ALIGNMENT
        add(comp)
        add(Box.createVerticalStrut(8))
    }

    private fun recomputeAsync() {
        val gen = ++workerGen
        statsLabel.text = "Calculando vista previa…"
        applyBtn.isEnabled = false
        val m = mode; val dOpts = dejagOpts; val sOpts = straightOpts; val cOpts = clashOpts
        val v = viewMode; val z = zoomToFocus
        object : SwingWorker<Pair<DesktopCleanupResult, BufferedImage>, Unit>() {
            override fun doInBackground(): Pair<DesktopCleanupResult, BufferedImage> {
                val res = when (m) {
                    DesktopCleanupMode.DEJAG -> DesktopEdgeCleanupEngine.cleanJaggedEdges(srcIdx, width, height, dOpts)
                    DesktopCleanupMode.STRAIGHTEN_HV -> DesktopEdgeCleanupEngine.straightenStraightEdges(srcIdx, width, height, sOpts)
                    DesktopCleanupMode.CLASH -> DesktopEdgeCleanupEngine.closeColorClashes(srcIdx, width, height, cOpts)
                }
                val img = DesktopEdgeCleanupEngine.renderPreviewImage(
                    srcIdx, res.indices, res.diffMask, width, height, palette, v, z, res.focusPoints.firstOrNull()
                )
                return res to img
            }
            override fun done() {
                if (gen != workerGen) return
                val (res, img) = runCatching { get() }.getOrNull() ?: return
                lastResult = res
                focusIndex = 0
                updateZoneLabel(res)
                previewPanel.setImage(img)
                applyBtn.isEnabled = res.changedPixels > 0
                statsLabel.text = when {
                    res.changedPixels == 0 -> "Sin cambios con esta configuración"
                    m == DesktopCleanupMode.CLASH -> "Choques cerrados: ${res.regionsAffected} bloques · ${res.changedPixels} px"
                    else -> "Corregidos: ${res.changedPixels} px · Bordes: ${res.regionsAffected}"
                }
            }
        }.execute()
    }

    private fun updateZoneLabel(res: DesktopCleanupResult?) {
        val total = res?.focusPoints?.size ?: 0
        zoneLabel.text = if (total == 0) "" else "${focusIndex + 1}/$total"
        prevZoneBtn.isEnabled = total > 1
        nextZoneBtn.isEnabled = total > 1
    }

    private fun rerenderPreviewOnly() {
        val res = lastResult ?: return
        val pt = res.focusPoints.getOrNull(focusIndex) ?: res.focusPoints.firstOrNull()
        updateZoneLabel(res)
        val img = DesktopEdgeCleanupEngine.renderPreviewImage(
            srcIdx, res.indices, res.diffMask, width, height, palette, viewMode, zoomToFocus, pt
        )
        previewPanel.setImage(img)
    }
}

/** Panel ligero con zoom de rueda del mouse (hasta 80× hacia el cursor) y arrastre; conserva zoom/pan en ajustes en vivo. */
class ZoomableImagePanel : JPanel() {
    private var img: BufferedImage? = null
    private var zoom = 1.0
    private var panX = 0.0
    private var panY = 0.0
    private var dragStart: Pair<Int, Int>? = null

    init {
        background = Color(15, 20, 28)
        cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        addMouseWheelListener { e ->
            val factor = if (e.wheelRotation < 0) 1.25 else 1.0 / 1.25
            val oldZoom = zoom
            val newZoom = (zoom * factor).coerceIn(0.4, 80.0)
            val cx = width / 2.0
            val cy = height / 2.0
            val relX = e.x - cx
            val relY = e.y - cy
            panX = relX - (relX - panX) * (newZoom / oldZoom)
            panY = relY - (relY - panY) * (newZoom / oldZoom)
            zoom = newZoom
            repaint()
        }
        val ma = object : MouseAdapter() {
            override fun mousePressed(e: MouseEvent) { dragStart = e.x to e.y }
            override fun mouseReleased(e: MouseEvent) { dragStart = null }
            override fun mouseDragged(e: MouseEvent) {
                val s = dragStart ?: return
                panX += (e.x - s.first); panY += (e.y - s.second)
                dragStart = e.x to e.y; repaint()
            }
            override fun mouseClicked(e: MouseEvent) {
                if (e.clickCount == 2) resetView()
            }
        }
        addMouseListener(ma); addMouseMotionListener(ma)
    }

    fun resetView() {
        zoom = 1.0
        panX = 0.0
        panY = 0.0
        repaint()
    }

    fun setImage(newImg: BufferedImage) {
        val prev = img
        if (prev != null && (prev.width != newImg.width || prev.height != newImg.height)) {
            zoom = 1.0
            panX = 0.0
            panY = 0.0
        }
        img = newImg
        repaint()
    }

    override fun paintComponent(g: Graphics) {
        super.paintComponent(g)
        val b = img ?: return
        val g2 = g as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR)
        val fit = min(width.toDouble() / max(1, b.width), height.toDouble() / max(1, b.height)) * 0.96
        val effPx = fit * zoom
        val drawW = (b.width * effPx).toInt()
        val drawH = (b.height * effPx).toInt()
        val dx = ((width - drawW) / 2.0 + panX).toInt()
        val dy = ((height - drawH) / 2.0 + panY).toInt()
        g2.drawImage(b, dx, dy, drawW, drawH, null)

        // Cuadrícula de píxeles automática cuando cada píxel mide >= 6 px en pantalla
        if (effPx >= 6.0) {
            val visX0 = max(0, kotlin.math.floor((0.0 - dx) / effPx).toInt())
            val visX1 = min(b.width, kotlin.math.ceil((width - dx) / effPx).toInt())
            val visY0 = max(0, kotlin.math.floor((0.0 - dy) / effPx).toInt())
            val visY1 = min(b.height, kotlin.math.ceil((height - dy) / effPx).toInt())
            if ((visX1 - visX0) <= 220 && (visY1 - visY0) <= 220) {
                g2.color = Color(100, 116, 139, 92)
                val yTop = max(0, dy)
                val yBot = min(height, dy + drawH)
                val xLeft = max(0, dx)
                val xRight = min(width, dx + drawW)
                for (px in visX0..visX1) {
                    val sx = (dx + px * effPx).toInt()
                    g2.drawLine(sx, yTop, sx, yBot)
                }
                for (py in visY0..visY1) {
                    val sy = (dy + py * effPx).toInt()
                    g2.drawLine(xLeft, sy, xRight, sy)
                }
            }
        }
    }
}
