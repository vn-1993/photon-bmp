package dev.frijol.photonbmp.desktop

import java.awt.BorderLayout
import java.awt.Color
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Font
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.awt.image.BufferedImage
import javax.swing.BorderFactory
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.JCheckBox
import javax.swing.JComboBox
import javax.swing.JDialog
import javax.swing.JFrame
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.JSlider
import javax.swing.SwingWorker
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class DesktopColorLayer(
    val colorIdx: Int,
    val pixelCount: Int,
    var visible: Boolean = true,
    var alpha: Float = 1f,
)

object DesktopPerfectionEngine {

    fun extractLayers(indices: ByteArray): List<DesktopColorLayer> {
        val counts = IntArray(256)
        for (b in indices) counts[b.toInt() and 0xFF]++
        val out = ArrayList<DesktopColorLayer>()
        for (i in 0 until 256) if (counts[i] > 0) out.add(DesktopColorLayer(i, counts[i]))
        out.sortByDescending { it.pixelCount }
        return out
    }

    fun compositeLayers(
        indices: ByteArray,
        w: Int,
        h: Int,
        palette: ByteArray,
        layers: List<DesktopColorLayer>,
        bgArgb: Int,
    ): BufferedImage {
        val alphaLut = FloatArray(256) { 0f }
        for (l in layers) alphaLut[l.colorIdx and 0xFF] = if (l.visible) l.alpha.coerceIn(0f, 1f) else 0f
        val rLut = IntArray(256) { c -> val o = c * 3; if (o + 2 < palette.size) palette[o].toInt() and 0xFF else 0 }
        val gLut = IntArray(256) { c -> val o = c * 3; if (o + 2 < palette.size) palette[o + 1].toInt() and 0xFF else 0 }
        val bLut = IntArray(256) { c -> val o = c * 3; if (o + 2 < palette.size) palette[o + 2].toInt() and 0xFF else 0 }
        val bgR = (bgArgb ushr 16) and 0xFF
        val bgG = (bgArgb ushr 8) and 0xFF
        val bgB = bgArgb and 0xFF

        val px = IntArray(w * h)
        for (i in px.indices) {
            val c = indices[i].toInt() and 0xFF
            val a = alphaLut[c]
            px[i] = when {
                a <= 0.001f -> bgArgb
                a >= 0.999f -> (0xFF shl 24) or (rLut[c] shl 16) or (gLut[c] shl 8) or bLut[c]
                else -> {
                    val inv = 1f - a
                    val r = (rLut[c] * a + bgR * inv).roundToInt().coerceIn(0, 255)
                    val g = (gLut[c] * a + bgG * inv).roundToInt().coerceIn(0, 255)
                    val b = (bLut[c] * a + bgB * inv).roundToInt().coerceIn(0, 255)
                    (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
        }
        return BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB).apply { setRGB(0, 0, w, h, px, 0, w) }
    }

    fun runAuto(
        src: ByteArray,
        w: Int,
        h: Int,
        protectedColors: Set<Int>,
        dejag: Boolean,
        straightenHV: Boolean,
        close8S: Boolean,
        autoTrim: Boolean,
        removeSpeckles: Boolean = false,
    ): Triple<ByteArray, Pair<Int, Int>, Int> {
        var cur = src.copyOf()
        var cw = w; var ch = h
        var totalChanged = 0

        if (removeSpeckles) {
            val (cleaned, n) = DesktopIndexCleanup.removeSpeckles(cur, cw, ch)
            cur = cleaned; totalChanged += n
        }
        if (dejag) {
            val r = DesktopEdgeCleanupEngine.cleanJaggedEdges(cur, cw, ch, DesktopDejagOptions(protectedColors = protectedColors))
            cur = r.indices; totalChanged += r.changedPixels
        }
        if (straightenHV) {
            val r = DesktopEdgeCleanupEngine.straightenStraightEdges(cur, cw, ch, DesktopStraightenOptions(protectedColors = protectedColors))
            cur = r.indices; totalChanged += r.changedPixels
        }
        if (close8S) {
            val present = DesktopEdgeCleanupEngine.detectCanvasColors(cur, 64).map { it.first }.toSet()
            if (9 in present && 50 in present && 9 !in protectedColors) {
                val r = DesktopEdgeCleanupEngine.closeColorClashes(cur, cw, ch, DesktopClashOptions(protectedColors = protectedColors))
                cur = r.indices; totalChanged += r.changedPixels
            }
        }
        if (autoTrim) {
            val b = DesktopCropEngine.detectAutoTrim(cur, cw, ch)
            if (b.width < cw || b.height < ch) {
                cur = DesktopCropEngine.cropIndices(cur, cw, ch, b)
                cw = b.width; ch = b.height
            }
        }
        return Triple(cur, cw to ch, totalChanged)
    }
}

/**
 * Estudio «Perfección» para Windows Desktop:
 * - Panel izquierdo: limpieza automatizada + separador de **Capas por Color** (visibilidad, opacidad, aislar y fondo).
 * - Panel derecho: vista global con zoom hasta 80× + cuadrícula de píxeles automática al acercar.
 */
class DesktopPerfectionDialog(
    owner: JFrame,
    private val srcIndices: ByteArray,
    private val srcW: Int,
    private val srcH: Int,
    private val palette: ByteArray,
    private val protectedColors: Set<Int>,
    private val onApply: (ByteArray, Int, Int, Int) -> Unit,
) : JDialog(owner, "Perfección · Limpieza Automática y Capas por Color", true) {

    private var curIdx = srcIndices.copyOf()
    private var curW = srcW
    private var curH = srcH
    private var changedTotal = 0
    private var layers = DesktopPerfectionEngine.extractLayers(curIdx)
    private var bgArgb = 0xFFFFFFFF.toInt()
    private var previewImg = DesktopPerfectionEngine.compositeLayers(curIdx, curW, curH, palette, layers, bgArgb)

    private val previewCanvas = GlobalZoomCanvas()
    private val layersPanel = JPanel().apply {
        layout = BoxLayout(this, BoxLayout.Y_AXIS)
        background = DesktopThemeManager.colors.surface
    }
    private val statsLabel = JLabel("${srcW}×${srcH} px · ${layers.size} colores").apply {
        foreground = DesktopThemeManager.colors.accent; font = Font("Consolas", Font.BOLD, 12)
    }

    init {
        val tc = DesktopThemeManager.colors
        setSize(1120, 760)
        minimumSize = Dimension(880, 600)
        setLocationRelativeTo(owner)
        layout = BorderLayout()
        contentPane.background = tc.bg

        // Encabezado
        val header = JPanel(BorderLayout()).apply {
            background = tc.surface
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, tc.border),
                BorderFactory.createEmptyBorder(10, 14, 10, 14),
            )
            add(JLabel("Perfección · Limpieza Automática + Capas por Color (Rueda = zoom hasta 80×)").apply {
                foreground = tc.textPrimary; font = Font("Segoe UI", Font.BOLD, 14)
            }, BorderLayout.WEST)
            add(statsLabel, BorderLayout.EAST)
        }
        add(header, BorderLayout.NORTH)

        // Panel izquierdo (controles + capas)
        val left = JPanel(BorderLayout(0, 8)).apply {
            background = tc.surface
            preferredSize = Dimension(320, 640)
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, tc.border),
                BorderFactory.createEmptyBorder(10, 10, 10, 10),
            )
        }

        val autoBox = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            isOpaque = false
            add(JLabel("LIMPIEZA AUTOMATIZADA").apply { foreground = tc.accent; font = Font("Segoe UI", Font.BOLD, 11) })
            add(Box.createVerticalStrut(4))
        }
        val specklesChk = JCheckBox("Quitar motas aisladas", true).apply { isOpaque = false; foreground = tc.textPrimary }
        val dejagChk = JCheckBox("Refinar Bordes (De-jag)", true).apply { isOpaque = false; foreground = tc.textPrimary }
        val hvChk = JCheckBox("Alinear Ortogonales (H/V)", true).apply { isOpaque = false; foreground = tc.textPrimary }
        val clashChk = JCheckBox("Colisiones 8S (#9 vs #50)", false).apply { isOpaque = false; foreground = tc.textPrimary }
        val trimChk = JCheckBox("Auto-recortar márgenes", false).apply { isOpaque = false; foreground = tc.textPrimary }
        val runBtn = FlatButton("Perfeccionar Automático", bg = Color(147, 51, 234), borderColor = Color(216, 180, 254)).apply {
            maximumSize = Dimension(296, 36); alignmentX = LEFT_ALIGNMENT
            addActionListener {
                isEnabled = false
                statsLabel.text = "Procesando Perfección…"
                object : SwingWorker<Triple<ByteArray, Pair<Int, Int>, Int>, Unit>() {
                    override fun doInBackground() = DesktopPerfectionEngine.runAuto(
                        srcIndices, srcW, srcH, protectedColors,
                        dejagChk.isSelected, hvChk.isSelected, clashChk.isSelected, trimChk.isSelected, specklesChk.isSelected,
                    )
                    override fun done() {
                        isEnabled = true
                        val (outIdx, dims, changed) = runCatching { get() }.getOrNull() ?: return
                        curIdx = outIdx; curW = dims.first; curH = dims.second; changedTotal = changed
                        layers = DesktopPerfectionEngine.extractLayers(curIdx)
                        rebuildLayersUi()
                        refreshPreview()
                        statsLabel.text = "${curW}×${curH} px · $changed px corregidos"
                    }
                }.execute()
            }
        }
        autoBox.add(specklesChk); autoBox.add(dejagChk); autoBox.add(hvChk); autoBox.add(clashChk); autoBox.add(trimChk)
        autoBox.add(Box.createVerticalStrut(6)); autoBox.add(runBtn)
        autoBox.add(Box.createVerticalStrut(10))

        val bgCombo = JComboBox(arrayOf("Fondo: Blanco", "Fondo: Gris 50%", "Fondo: Negro")).apply {
            maximumSize = Dimension(296, 28); alignmentX = LEFT_ALIGNMENT
            addActionListener {
                bgArgb = when (selectedIndex) {
                    1 -> 0xFF808080.toInt()
                    2 -> 0xFF101216.toInt()
                    else -> 0xFFFFFFFF.toInt()
                }
                refreshPreview()
            }
        }
        val showAllBtn = FlatButton("Mostrar todas las capas (100%)", bg = Color(42, 54, 74)).apply {
            maximumSize = Dimension(296, 28); alignmentX = LEFT_ALIGNMENT
            addActionListener { layers.forEach { it.visible = true; it.alpha = 1f }; rebuildLayersUi(); refreshPreview() }
        }
        autoBox.add(JLabel("CAPAS POR COLOR").apply { foreground = Color(232, 121, 249); font = Font("Segoe UI", Font.BOLD, 11) })
        autoBox.add(Box.createVerticalStrut(4)); autoBox.add(bgCombo)
        autoBox.add(Box.createVerticalStrut(4)); autoBox.add(showAllBtn)
        left.add(autoBox, BorderLayout.NORTH)

        rebuildLayersUi()
        left.add(JScrollPane(layersPanel).apply { border = null; viewport.background = Color(24, 31, 44) }, BorderLayout.CENTER)
        add(left, BorderLayout.WEST)

        // Panel derecho: Vista global con zoom hasta 80× y cuadrícula de píxeles
        add(previewCanvas, BorderLayout.CENTER)

        // Pie
        val footer = JPanel(FlowLayout(FlowLayout.RIGHT, 10, 10)).apply {
            background = Color(28, 36, 50)
            border = BorderFactory.createMatteBorder(1, 0, 0, 0, Color(52, 66, 90))
        }
        val cancelBtn = FlatButton("Cancelar", bg = Color(44, 56, 76)).apply { addActionListener { dispose() } }
        val applyBtn = FlatButton("Aplicar al lienzo", bg = Color(5, 150, 105), borderColor = Color(52, 211, 153)).apply {
            addActionListener { onApply(curIdx, curW, curH, changedTotal); dispose() }
        }
        footer.add(cancelBtn); footer.add(applyBtn)
        add(footer, BorderLayout.SOUTH)
    }

    private fun refreshPreview() {
        previewImg = DesktopPerfectionEngine.compositeLayers(curIdx, curW, curH, palette, layers, bgArgb)
        previewCanvas.repaint()
    }

    private fun rebuildLayersUi() {
        layersPanel.removeAll()
        for (layer in layers) {
            val pc = DesktopPalette.colorForIndex(layer.colorIdx)
            val card = JPanel().apply {
                layout = BoxLayout(this, BoxLayout.Y_AXIS)
                background = Color(32, 41, 56)
                border = BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Color(56, 70, 96), 1),
                    BorderFactory.createEmptyBorder(4, 6, 4, 6),
                )
                maximumSize = Dimension(290, 62)
                alignmentX = LEFT_ALIGNMENT
            }
            val top = JPanel(BorderLayout(4, 0)).apply { isOpaque = false }
            val swatch = JPanel().apply { background = pc.awtColor; preferredSize = Dimension(16, 16) }
            val visChk = JCheckBox("#${pc.idx} ${pc.name}", layer.visible).apply {
                isOpaque = false; foreground = Color.WHITE; font = Font("Segoe UI", Font.BOLD, 11)
                addActionListener { layer.visible = isSelected; refreshPreview() }
            }
            val soloBtn = FlatButton("Solo", bg = Color(180, 83, 9), cornerRadius = 4).apply {
                font = Font("Segoe UI", Font.BOLD, 10)
                margin = java.awt.Insets(1, 6, 1, 6)
                addActionListener {
                    layers.forEach { it.visible = (it.colorIdx == layer.colorIdx); it.alpha = 1f }
                    rebuildLayersUi(); refreshPreview()
                }
            }
            val leftPart = JPanel(FlowLayout(FlowLayout.LEFT, 4, 0)).apply { isOpaque = false; add(swatch); add(visChk) }
            top.add(leftPart, BorderLayout.CENTER); top.add(soloBtn, BorderLayout.EAST)

            val slider = JSlider(0, 100, (layer.alpha * 100f).roundToInt()).apply {
                isOpaque = false
                addChangeListener { layer.alpha = value / 100f; layer.visible = value > 0; refreshPreview() }
            }
            card.add(top); card.add(slider)
            layersPanel.add(card); layersPanel.add(Box.createVerticalStrut(4))
        }
        layersPanel.revalidate(); layersPanel.repaint()
    }

    private inner class GlobalZoomCanvas : JPanel() {
        private var zoom = 1.0
        private var panX = 0.0
        private var panY = 0.0
        private var fitted = false
        private var dragLast = 0 to 0

        init {
            background = Color(16, 20, 28)
            addMouseWheelListener { e ->
                val f = if (e.wheelRotation < 0) 1.25 else 1.0 / 1.25
                val old = zoom
                zoom = (zoom * f).coerceIn(0.05, 80.0)
                panX = e.x - (e.x - panX) * (zoom / old)
                panY = e.y - (e.y - panY) * (zoom / old)
                repaint()
            }
            val ma = object : MouseAdapter() {
                override fun mousePressed(e: MouseEvent) { dragLast = e.x to e.y }
                override fun mouseDragged(e: MouseEvent) {
                    panX += (e.x - dragLast.first); panY += (e.y - dragLast.second)
                    dragLast = e.x to e.y; repaint()
                }
                override fun mouseClicked(e: MouseEvent) { if (e.clickCount == 2) { fitted = false; repaint() } }
            }
            addMouseListener(ma); addMouseMotionListener(ma)
        }

        override fun paintComponent(g: Graphics) {
            super.paintComponent(g)
            if (!fitted && width > 20 && height > 20) {
                zoom = min((width - 24.0) / max(1, curW), (height - 24.0) / max(1, curH)).coerceIn(0.05, 40.0)
                panX = (width - curW * zoom) / 2.0
                panY = (height - curH * zoom) / 2.0
                fitted = true
            }
            val g2 = g as Graphics2D
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR)
            val dw = (curW * zoom).roundToInt(); val dh = (curH * zoom).roundToInt()
            val ox = panX.roundToInt(); val oy = panY.roundToInt()
            g2.drawImage(previewImg, ox, oy, dw, dh, null)

            if (zoom >= 6.0) {
                val x0 = max(0, floor(-panX / zoom).toInt())
                val x1 = min(curW, ceil((width - panX) / zoom).toInt())
                val y0 = max(0, floor(-panY / zoom).toInt())
                val y1 = min(curH, ceil((height - panY) / zoom).toInt())
                if ((x1 - x0) <= 220 && (y1 - y0) <= 220) {
                    g2.color = Color(100, 116, 139, 95)
                    for (px in x0..x1) { val sx = (panX + px * zoom).roundToInt(); g2.drawLine(sx, max(oy, 0), sx, min(oy + dh, height)) }
                    for (py in y0..y1) { val sy = (panY + py * zoom).roundToInt(); g2.drawLine(max(ox, 0), sy, min(ox + dw, width), sy) }
                }
            }
            g2.color = Color.WHITE
            g2.drawString("${(zoom * 100).roundToInt()}% · Doble clic = centrar", 12, height - 12)
        }
    }
}
