package dev.frijol.photonbmp.desktop

import java.awt.BorderLayout
import java.awt.Color
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Font
import java.awt.Frame
import java.awt.image.BufferedImage
import javax.swing.BorderFactory
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.JCheckBox
import javax.swing.JComboBox
import javax.swing.JDialog
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.JSpinner
import javax.swing.JSplitPane
import javax.swing.SpinnerNumberModel
import javax.swing.SwingWorker

/**
 * Motor exacto de CONTORNO inteligente (equivalente a `ContourEngine` de Android):
 * crece hacia afuera anillo por anillo con OTRO color distinto al objetivo,
 * respetando colores protegidos sin atravesarlos.
 */
object DesktopContourEngine {

    data class Result(
        val indices: ByteArray,
        val changedByColor: Map<Int, Int>,
        val totalChanged: Int,
    )

    fun affectedColors(
        src: ByteArray,
        width: Int,
        height: Int,
        targetIdx: Int,
        contourIdx: Int,
    ): List<Pair<Int, Int>> =
        simulateContour(src, width, height, targetIdx, contourIdx, emptySet(), thickness = 1)
            .changedByColor.entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }

    fun simulateContour(
        src: ByteArray,
        width: Int,
        height: Int,
        targetIdx: Int,
        contourIdx: Int,
        protectedColors: Set<Int>,
        thickness: Int,
    ): Result {
        val n = width * height
        if (src.size != n || width < 1 || height < 1 || thickness < 1) {
            return Result(src.copyOf(), emptyMap(), 0)
        }
        val target = targetIdx and 0xFF
        val contour = contourIdx and 0xFF
        if (contour == target) return Result(src.copyOf(), emptyMap(), 0)

        val prot = BooleanArray(256)
        for (c in protectedColors) if (c in 0..255 && c != target && c != contour) prot[c] = true

        val out = src.copyOf()
        var frontier = ArrayList<Int>()
        for (i in 0 until n) if ((out[i].toInt() and 0xFF) == target) frontier.add(i)
        if (frontier.isEmpty()) return Result(out, emptyMap(), 0)

        val changedBy = IntArray(256)
        var total = 0
        val claimed = BooleanArray(n)
        var ring = 0
        while (ring < thickness && frontier.isNotEmpty()) {
            val next = ArrayList<Int>()
            for (p in frontier) {
                val px = p % width
                if (px > 0) {
                    val q = p - 1; val v = out[q].toInt() and 0xFF
                    if (v != target && !prot[v] && !claimed[q]) {
                        claimed[q] = true
                        if (v != contour) { out[q] = contour.toByte(); changedBy[src[q].toInt() and 0xFF]++; total++ }
                        next.add(q)
                    }
                }
                if (px < width - 1) {
                    val q = p + 1; val v = out[q].toInt() and 0xFF
                    if (v != target && !prot[v] && !claimed[q]) {
                        claimed[q] = true
                        if (v != contour) { out[q] = contour.toByte(); changedBy[src[q].toInt() and 0xFF]++; total++ }
                        next.add(q)
                    }
                }
                if (p >= width) {
                    val q = p - width; val v = out[q].toInt() and 0xFF
                    if (v != target && !prot[v] && !claimed[q]) {
                        claimed[q] = true
                        if (v != contour) { out[q] = contour.toByte(); changedBy[src[q].toInt() and 0xFF]++; total++ }
                        next.add(q)
                    }
                }
                if (p < n - width) {
                    val q = p + width; val v = out[q].toInt() and 0xFF
                    if (v != target && !prot[v] && !claimed[q]) {
                        claimed[q] = true
                        if (v != contour) { out[q] = contour.toByte(); changedBy[src[q].toInt() and 0xFF]++; total++ }
                        next.add(q)
                    }
                }
            }
            frontier = next
            ring++
        }
        val map = LinkedHashMap<Int, Int>()
        for (c in 0 until 256) if (changedBy[c] > 0 && c != target && c != contour) map[c] = changedBy[c]
        return Result(out, map, total)
    }
}

/**
 * Diálogo interactivo de Contorno Inteligente con vista previa 80×, modos Después / Cambios / Antes,
 * selector de color objetivo/contorno, grosor 1..8 px y lista de vecinos protegibles en vivo.
 */
class DesktopContourDialog(
    owner: Frame,
    private val srcIdx: ByteArray,
    private val width: Int,
    private val height: Int,
    private val palette: ByteArray,
    initialTargetIdx: Int,
    initialContourIdx: Int,
    globalProtected: Set<Int>,
    private val onApply: (indices: ByteArray, targetIdx: Int, contourIdx: Int, protectedUpdated: Set<Int>, changed: Int) -> Unit,
) : JDialog(owner, dtr("Contorno") + " · ${width}×${height}", true) {

    private data class ColorItem(val idx: Int, val label: String) {
        override fun toString(): String = label
    }

    private val detectedColors = DesktopEdgeCleanupEngine.detectCanvasColors(srcIdx, 24).map { it.first }
    private val protectedSet = LinkedHashSet(globalProtected)
    private var targetIdx = initialTargetIdx and 0xFF
    private var contourIdx = if ((initialContourIdx and 0xFF) != targetIdx) initialContourIdx and 0xFF else {
        DesktopPalette.TOP2_COLORS.firstOrNull { it.idx != targetIdx }?.idx ?: 1
    }
    private var thickness = 1
    private var viewMode = DesktopCleanupView.AFTER
    private var lastResult: DesktopContourEngine.Result? = null
    private var workerGen = 0

    private val previewPanel = ZoomableImagePanel()
    private val statsLabel = JLabel("Calculando vista previa…")
    private val affectedPanel = JPanel().apply { layout = BoxLayout(this, BoxLayout.Y_AXIS) }
    private val applyBtn = FlatButton(dtr("Aplicar"), bg = Color(5, 150, 105), borderColor = Color(52, 211, 153))

    init {
        val tc = DesktopThemeManager.colors
        setSize(980, 680)
        minimumSize = Dimension(780, 520)
        setLocationRelativeTo(owner)
        layout = BorderLayout()
        contentPane.background = tc.bg

        // Panel izquierdo: Preview
        val leftPane = JPanel(BorderLayout(6, 6)).apply {
            background = tc.bg
            border = BorderFactory.createEmptyBorder(8, 8, 8, 4)
        }
        val viewBar = JPanel(FlowLayout(FlowLayout.LEFT, 6, 4)).apply { background = tc.surface }
        val btnAfter = FlatButton(dtr("Después"), bg = tc.accentBg, borderColor = tc.accent)
        val btnDiff = FlatButton(dtr("Cambios (Magenta)"), bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border)
        val btnBefore = FlatButton(dtr("Antes"), bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border)
        val btnFit = FlatButton(dtr("Ajustar"), bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border)
        val viewButtons = listOf(btnAfter to DesktopCleanupView.AFTER, btnDiff to DesktopCleanupView.DIFF, btnBefore to DesktopCleanupView.BEFORE)
        fun refreshViewButtons() {
            for ((b, m) in viewButtons) {
                b.fillColor = if (viewMode == m) tc.accentBg else tc.surfaceElevated
                b.foreground = if (viewMode == m) Color.WHITE else tc.textPrimary
                b.strokeColor = if (viewMode == m) tc.accent else tc.border
            }
        }
        btnAfter.addActionListener { viewMode = DesktopCleanupView.AFTER; refreshViewButtons(); rerenderOnly() }
        btnDiff.addActionListener { viewMode = DesktopCleanupView.DIFF; refreshViewButtons(); rerenderOnly() }
        btnBefore.addActionListener { viewMode = DesktopCleanupView.BEFORE; refreshViewButtons(); rerenderOnly() }
        btnFit.addActionListener { previewPanel.resetView() }
        viewBar.add(btnAfter); viewBar.add(btnDiff); viewBar.add(btnBefore); viewBar.add(btnFit)

        statsLabel.foreground = tc.success
        statsLabel.font = Font("Segoe UI", Font.BOLD, 12)
        statsLabel.border = BorderFactory.createEmptyBorder(4, 6, 4, 6)

        leftPane.add(viewBar, BorderLayout.NORTH)
        leftPane.add(previewPanel, BorderLayout.CENTER)
        leftPane.add(statsLabel, BorderLayout.SOUTH)

        // Panel derecho: Controles
        val right = JPanel(BorderLayout(0, 8)).apply {
            background = tc.surface
            border = BorderFactory.createEmptyBorder(10, 12, 10, 12)
        }
        val colorOpts = (detectedColors + DesktopPalette.ALL_COLORS.map { it.idx }).distinct().map { idx ->
            val c = DesktopPalette.colorForIndex(idx)
            val tag = if (idx in detectedColors) " *" else ""
            ColorItem(idx, "#${c.idx} ${c.name}$tag")
        }.toTypedArray()

        val controlsTop = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            isOpaque = false
        }
        val tgtCombo = JComboBox(colorOpts).apply {
            maximumSize = Dimension(340, 30); alignmentX = LEFT_ALIGNMENT
            selectedIndex = colorOpts.indexOfFirst { it.idx == targetIdx }.coerceAtLeast(0)
        }
        val cntCombo = JComboBox(colorOpts).apply {
            maximumSize = Dimension(340, 30); alignmentX = LEFT_ALIGNMENT
            selectedIndex = colorOpts.indexOfFirst { it.idx == contourIdx }.coerceAtLeast(0)
        }
        val thickSpin = JSpinner(SpinnerNumberModel(thickness, 1, 8, 1)).apply {
            maximumSize = Dimension(120, 28); alignmentX = LEFT_ALIGNMENT
        }

        tgtCombo.addActionListener {
            targetIdx = (tgtCombo.selectedItem as ColorItem).idx
            recomputeAsync()
        }
        cntCombo.addActionListener {
            contourIdx = (cntCombo.selectedItem as ColorItem).idx
            recomputeAsync()
        }
        thickSpin.addChangeListener {
            thickness = thickSpin.value as Int
            recomputeAsync()
        }

        controlsTop.add(JLabel("Color objetivo (figura):").apply { foreground = tc.textPrimary; alignmentX = LEFT_ALIGNMENT })
        controlsTop.add(Box.createVerticalStrut(3))
        controlsTop.add(tgtCombo)
        controlsTop.add(Box.createVerticalStrut(8))
        controlsTop.add(JLabel("Color del contorno (borde):").apply { foreground = tc.textPrimary; alignmentX = LEFT_ALIGNMENT })
        controlsTop.add(Box.createVerticalStrut(3))
        controlsTop.add(cntCombo)
        controlsTop.add(Box.createVerticalStrut(8))
        controlsTop.add(JLabel("Grosor (px):").apply { foreground = tc.textPrimary; alignmentX = LEFT_ALIGNMENT })
        controlsTop.add(Box.createVerticalStrut(3))
        controlsTop.add(thickSpin)
        controlsTop.add(Box.createVerticalStrut(12))
        controlsTop.add(JLabel("COLORES VECINOS AFECTADOS (marca para proteger):").apply {
            foreground = tc.warning; font = Font("Segoe UI", Font.BOLD, 11); alignmentX = LEFT_ALIGNMENT
        })
        controlsTop.add(Box.createVerticalStrut(4))

        affectedPanel.background = tc.bg
        val scrollAffected = JScrollPane(affectedPanel).apply {
            border = BorderFactory.createLineBorder(tc.border, 1)
            viewport.background = tc.bg
        }
        right.add(controlsTop, BorderLayout.NORTH)
        right.add(scrollAffected, BorderLayout.CENTER)

        val split = JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftPane, right).apply {
            resizeWeight = 0.62
            dividerLocation = 580
            border = null
        }
        add(split, BorderLayout.CENTER)

        val footer = JPanel(FlowLayout(FlowLayout.RIGHT, 8, 8)).apply {
            background = tc.surface
            border = BorderFactory.createMatteBorder(1, 0, 0, 0, tc.border)
        }
        val cancelBtn = FlatButton(dtr("Cancelar"), bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
            addActionListener { dispose() }
        }
        applyBtn.isEnabled = false
        applyBtn.addActionListener {
            val res = lastResult ?: return@addActionListener
            onApply(res.indices, targetIdx, contourIdx, protectedSet.toSet(), res.totalChanged)
            dispose()
        }
        footer.add(cancelBtn)
        footer.add(applyBtn)
        add(footer, BorderLayout.SOUTH)

        recomputeAsync()
    }

    private fun recomputeAsync() {
        val gen = ++workerGen
        if (targetIdx == contourIdx) {
            statsLabel.text = "El color de contorno debe ser distinto al color objetivo"
            applyBtn.isEnabled = false
            return
        }
        statsLabel.text = "Calculando contorno…"
        val t = targetIdx; val c = contourIdx; val th = thickness; val prot = protectedSet.toSet()
        object : SwingWorker<Triple<DesktopContourEngine.Result, List<Pair<Int, Int>>, BufferedImage>, Unit>() {
            override fun doInBackground(): Triple<DesktopContourEngine.Result, List<Pair<Int, Int>>, BufferedImage> {
                val res = DesktopContourEngine.simulateContour(srcIdx, width, height, t, c, prot, th)
                val neighbors = DesktopContourEngine.simulateContour(srcIdx, width, height, t, c, emptySet(), th)
                    .changedByColor.entries.sortedByDescending { it.value }.map { it.key to it.value }
                val diff = ByteArray(srcIdx.size) { i -> if (srcIdx[i] != res.indices[i]) 1 else 0 }
                val img = DesktopEdgeCleanupEngine.renderPreviewImage(srcIdx, res.indices, diff, width, height, palette, viewMode, false, null)
                return Triple(res, neighbors, img)
            }
            override fun done() {
                if (gen != workerGen) return
                val (res, neighbors, img) = runCatching { get() }.getOrNull() ?: return
                lastResult = res
                previewPanel.setImage(img)
                applyBtn.isEnabled = res.totalChanged > 0
                statsLabel.text = if (res.totalChanged == 0) "Sin cambios (revisa colores protegidos)" else "${res.totalChanged} px afectados"
                rebuildNeighbors(neighbors, res.changedByColor)
            }
        }.execute()
    }

    private fun rerenderOnly() {
        val res = lastResult ?: return
        val diff = ByteArray(srcIdx.size) { i -> if (srcIdx[i] != res.indices[i]) 1 else 0 }
        val img = DesktopEdgeCleanupEngine.renderPreviewImage(srcIdx, res.indices, diff, width, height, palette, viewMode, false, null)
        previewPanel.setImage(img)
    }

    private fun rebuildNeighbors(neighbors: List<Pair<Int, Int>>, activeChanges: Map<Int, Int>) {
        val tc = DesktopThemeManager.colors
        affectedPanel.removeAll()
        if (neighbors.isEmpty()) {
            affectedPanel.add(JLabel("  Sin colores vecinos tocados").apply { foreground = tc.textMuted })
        } else {
            for ((idx, rawPx) in neighbors) {
                val pc = DesktopPalette.colorForIndex(idx)
                val row = JPanel(BorderLayout(8, 0)).apply {
                    background = tc.surfaceElevated
                    border = BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, tc.border),
                        BorderFactory.createEmptyBorder(5, 8, 5, 8),
                    )
                    maximumSize = Dimension(360, 36)
                    alignmentX = LEFT_ALIGNMENT
                }
                val swatch = JPanel().apply {
                    background = pc.awtColor
                    preferredSize = Dimension(18, 18)
                    border = BorderFactory.createLineBorder(Color.WHITE, 1)
                }
                val curPx = activeChanges[idx] ?: 0
                val isProt = idx in protectedSet
                val chk = JCheckBox("Proteger", isProt).apply {
                    isOpaque = false
                    foreground = if (isProt) tc.warning else tc.textMuted
                    font = Font("Segoe UI", Font.BOLD, 11)
                    addActionListener {
                        if (isSelected) protectedSet.add(idx) else protectedSet.remove(idx)
                        recomputeAsync()
                    }
                }
                val left = JPanel(FlowLayout(FlowLayout.LEFT, 6, 0)).apply {
                    isOpaque = false
                    add(swatch)
                    add(JLabel("#${pc.idx} ${pc.name} · ${if (isProt) "0/$rawPx" else "$curPx"} px").apply {
                        foreground = tc.textPrimary; font = Font("Segoe UI", Font.PLAIN, 12)
                    })
                }
                row.add(left, BorderLayout.CENTER)
                row.add(chk, BorderLayout.EAST)
                affectedPanel.add(row)
            }
        }
        affectedPanel.revalidate()
        affectedPanel.repaint()
    }
}
