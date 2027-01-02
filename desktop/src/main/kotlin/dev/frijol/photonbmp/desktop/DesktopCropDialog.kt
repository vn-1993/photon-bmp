package dev.frijol.photonbmp.desktop

import java.awt.BasicStroke
import java.awt.BorderLayout
import java.awt.Color
import java.awt.Cursor
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Font
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.GridLayout
import java.awt.RenderingHints
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.awt.image.BufferedImage
import javax.swing.BorderFactory
import javax.swing.JDialog
import javax.swing.JFrame
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.JSpinner
import javax.swing.SpinnerNumberModel
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class DesktopCropBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val width: Int get() = (right - left).coerceAtLeast(1)
    val height: Int get() = (bottom - top).coerceAtLeast(1)
}

data class DesktopCourseStats(
    val uniqueColors: Int,
    val maxPerRow: Int,
    val busiestRowY: Int,
)

object DesktopCropEngine {

    fun cropIndices(
        src: ByteArray,
        srcW: Int,
        srcH: Int,
        bounds: DesktopCropBounds,
    ): ByteArray {
        val l = bounds.left.coerceIn(0, srcW - 1)
        val t = bounds.top.coerceIn(0, srcH - 1)
        val r = bounds.right.coerceIn(l + 1, srcW)
        val b = bounds.bottom.coerceIn(t + 1, srcH)
        val nw = r - l
        val nh = b - t
        val out = ByteArray(nw * nh)
        for (y in 0 until nh) {
            System.arraycopy(src, (t + y) * srcW + l, out, y * nw, nw)
        }
        return out
    }

    fun detectAutoTrim(src: ByteArray, w: Int, h: Int): DesktopCropBounds {
        if (w <= 1 || h <= 1) return DesktopCropBounds(0, 0, w, h)
        // Color dominante en los 4 bordes como fondo
        val counts = IntArray(256)
        for (x in 0 until w) {
            counts[src[x].toInt() and 0xFF]++
            counts[src[(h - 1) * w + x].toInt() and 0xFF]++
        }
        for (y in 0 until h) {
            counts[src[y * w].toInt() and 0xFF]++
            counts[src[y * w + (w - 1)].toInt() and 0xFF]++
        }
        var bg = 0
        for (i in 1 until 256) if (counts[i] > counts[bg]) bg = i

        var minX = w
        var maxX = -1
        var minY = h
        var maxY = -1
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                if ((src[row + x].toInt() and 0xFF) != bg) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (maxX < minX || maxY < minY) return DesktopCropBounds(0, 0, w, h)
        return DesktopCropBounds(minX, minY, maxX + 1, maxY + 1)
    }

    fun analyzeCourseColors(src: ByteArray, w: Int, h: Int): DesktopCourseStats {
        val global = BooleanArray(256)
        var maxRow = 0
        var busiestY = 0
        val rowSeen = IntArray(256)
        var stamp = 1
        for (y in 0 until h) {
            stamp++
            var rowCount = 0
            val off = y * w
            for (x in 0 until w) {
                val c = src[off + x].toInt() and 0xFF
                global[c] = true
                if (rowSeen[c] != stamp) {
                    rowSeen[c] = stamp
                    rowCount++
                }
            }
            if (rowCount > maxRow) {
                maxRow = rowCount
                busiestY = y
            }
        }
        return DesktopCourseStats(global.count { it }, maxRow, busiestY)
    }

    fun computeRemovedIndices(
        totalLen: Int,
        start: Int,
        endExclusive: Int,
        count: Int,
        mode: DesktopKnitRemoveMode,
    ): BooleanArray {
        val len = max(0, totalLen)
        val removed = BooleanArray(len)
        val maxRemovable = (len - 2).coerceAtLeast(0)
        if (maxRemovable <= 0 || count <= 0) return removed

        when (mode) {
            DesktopKnitRemoveMode.CONTIGUOUS_RANGE -> {
                val safeStart = start.coerceIn(0, (len - 1).coerceAtLeast(0))
                val actual = count.coerceIn(0, min(maxRemovable, len - safeStart))
                for (i in safeStart until safeStart + actual) removed[i] = true
            }
            DesktopKnitRemoveMode.EVENLY_DISTRIBUTED -> {
                val safeStart = start.coerceIn(0, (len - 1).coerceAtLeast(0))
                val safeEnd = endExclusive.coerceIn(safeStart + 1, len)
                val span = safeEnd - safeStart
                val actual = count.coerceIn(0, min(maxRemovable, span))
                if (actual <= 0) return removed
                var marked = 0
                for (i in 0 until actual) {
                    var pos = safeStart + (((i + 0.5) * span) / actual).toInt().coerceIn(0, span - 1)
                    if (removed[pos]) {
                        var found = -1
                        var off = 1
                        while (off < span) {
                            val right = pos + off
                            if (right < safeEnd && !removed[right]) { found = right; break }
                            val left = pos - off
                            if (left >= safeStart && !removed[left]) { found = left; break }
                            off++
                        }
                        if (found < 0) continue
                        pos = found
                    }
                    removed[pos] = true
                    marked++
                }
                if (marked < actual) {
                    for (pos in safeStart until safeEnd) {
                        if (!removed[pos]) {
                            removed[pos] = true
                            marked++
                            if (marked >= actual) break
                        }
                    }
                }
            }
        }
        return removed
    }

    fun removeCoursesOrNeedles(
        src: ByteArray,
        srcW: Int,
        srcH: Int,
        axis: DesktopKnitRemoveAxis,
        start: Int,
        endExclusive: Int,
        count: Int,
        mode: DesktopKnitRemoveMode,
    ): DesktopKnitRemoveResult {
        if (srcW <= 0 || srcH <= 0 || src.size != srcW * srcH) {
            return DesktopKnitRemoveResult(src.copyOf(), srcW, srcH, 0)
        }
        val totalLen = if (axis == DesktopKnitRemoveAxis.COURSES_Y) srcH else srcW
        val removedFlags = computeRemovedIndices(totalLen, start, endExclusive, count, mode)
        var removedCount = 0
        for (b in removedFlags) if (b) removedCount++
        if (removedCount == 0) {
            return DesktopKnitRemoveResult(src.copyOf(), srcW, srcH, 0)
        }
        return if (axis == DesktopKnitRemoveAxis.COURSES_Y) {
            val newH = srcH - removedCount
            val out = ByteArray(srcW * newH)
            var dstY = 0
            for (y in 0 until srcH) {
                if (removedFlags[y]) continue
                System.arraycopy(src, y * srcW, out, dstY * srcW, srcW)
                dstY++
            }
            DesktopKnitRemoveResult(out, srcW, newH, removedCount)
        } else {
            val newW = srcW - removedCount
            val keepX = IntArray(newW)
            var kx = 0
            for (x in 0 until srcW) if (!removedFlags[x]) keepX[kx++] = x
            val out = ByteArray(newW * srcH)
            for (y in 0 until srcH) {
                val srcOff = y * srcW
                val dstOff = y * newW
                for (dx in 0 until newW) {
                    out[dstOff + dx] = src[srcOff + keepX[dx]]
                }
            }
            DesktopKnitRemoveResult(out, newW, srcH, removedCount)
        }
    }
}

enum class DesktopKnitRemoveAxis {
    COURSES_Y,
    NEEDLES_X,
}

enum class DesktopKnitRemoveMode {
    CONTIGUOUS_RANGE,
    EVENLY_DISTRIBUTED,
}

data class DesktopKnitRemoveResult(
    val indices: ByteArray,
    val newWidth: Int,
    val newHeight: Int,
    val removedCount: Int,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DesktopKnitRemoveResult) return false
        return newWidth == other.newWidth &&
            newHeight == other.newHeight &&
            removedCount == other.removedCount &&
            indices.contentEquals(other.indices)
    }

    override fun hashCode(): Int {
        var r = indices.contentHashCode()
        r = 31 * r + newWidth
        r = 31 * r + newHeight
        r = 31 * r + removedCount
        return r
    }
}

/**
 * Diálogo visual + numérico para Recortar Lienzo (Crop) en Windows Desktop.
 * Permite arrastrar cualquiera de los 4 bordes/esquinas o escribir X1, Y1, X2, Y2 exactos al píxel.
 */
class DesktopCropDialog(
    owner: JFrame,
    private val srcIndices: ByteArray,
    private val imgW: Int,
    private val imgH: Int,
    private val palette: ByteArray,
    private val onApply: (ByteArray, DesktopCropBounds) -> Unit,
) : JDialog(owner, "Recortar Lienzo (Crop) · $imgW×$imgH px", true) {

    private val previewImg: BufferedImage = DesktopBmpCodec.indicesToBufferedImage(srcIndices, imgW, imgH, palette)
    private var left = 0
    private var top = 0
    private var right = imgW
    private var bottom = imgH
    private var syncing = false

    private val leftSpin = JSpinner(SpinnerNumberModel(0, 0, max(0, imgW - 1), 1))
    private val topSpin = JSpinner(SpinnerNumberModel(0, 0, max(0, imgH - 1), 1))
    private val rightSpin = JSpinner(SpinnerNumberModel(imgW, 1, imgW, 1))
    private val bottomSpin = JSpinner(SpinnerNumberModel(imgH, 1, imgH, 1))
    private val dimLabel = JLabel("${imgW}×${imgH} px")
    private val previewCanvas = CropPreviewCanvas()

    init {
        val tc = DesktopThemeManager.colors
        setSize(860, 680)
        minimumSize = Dimension(680, 520)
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
            add(JLabel("Recortar Lienzo (Crop) — Arrastra los 4 bordes o ajusta al píxel exacto").apply {
                foreground = tc.textPrimary; font = Font("Segoe UI", Font.BOLD, 14)
            }, BorderLayout.WEST)
            dimLabel.foreground = tc.accent
            dimLabel.font = Font("Consolas", Font.BOLD, 14)
            add(dimLabel, BorderLayout.EAST)
        }
        add(header, BorderLayout.NORTH)
        add(previewCanvas, BorderLayout.CENTER)

        // Controles inferiores
        val controls = JPanel(BorderLayout(10, 8)).apply {
            background = tc.surface
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, tc.border),
                BorderFactory.createEmptyBorder(10, 14, 10, 14),
            )
        }

        val numGrid = JPanel(GridLayout(2, 4, 10, 6)).apply { isOpaque = false }
        fun addField(label: String, spin: JSpinner) {
            val l = JLabel(label).apply { foreground = tc.textMuted; font = Font("Segoe UI", Font.BOLD, 12) }
            numGrid.add(l); numGrid.add(spin)
        }
        addField("Izquierda (X1):", leftSpin)
        addField("Derecha (X2):", rightSpin)
        addField("Arriba (Y1):", topSpin)
        addField("Abajo (Y2):", bottomSpin)

        fun onSpinnerChanged() {
            if (syncing) return
            val nl = (leftSpin.value as Int).coerceIn(0, imgW - 1)
            val nr = (rightSpin.value as Int).coerceIn(nl + 1, imgW)
            val nt = (topSpin.value as Int).coerceIn(0, imgH - 1)
            val nb = (bottomSpin.value as Int).coerceIn(nt + 1, imgH)
            setBoundsValues(nl, nt, nr, nb)
        }
        leftSpin.addChangeListener { onSpinnerChanged() }
        topSpin.addChangeListener { onSpinnerChanged() }
        rightSpin.addChangeListener { onSpinnerChanged() }
        bottomSpin.addChangeListener { onSpinnerChanged() }

        val btns = JPanel(FlowLayout(FlowLayout.RIGHT, 8, 0)).apply { isOpaque = false }
        val autoBtn = FlatButton("Auto-recortar márgenes", bg = Color(180, 83, 9), borderColor = Color(251, 191, 36)).apply {
            addActionListener {
                val b = DesktopCropEngine.detectAutoTrim(srcIndices, imgW, imgH)
                setBoundsValues(b.left, b.top, b.right, b.bottom)
            }
        }
        val resetBtn = FlatButton("Todo", bg = Color(44, 56, 76)).apply {
            addActionListener { setBoundsValues(0, 0, imgW, imgH) }
        }
        val cancelBtn = FlatButton("Cancelar", bg = Color(44, 56, 76)).apply {
            addActionListener { dispose() }
        }
        val applyBtn = FlatButton("Aplicar Recorte", bg = Color(5, 150, 105), borderColor = Color(52, 211, 153)).apply {
            addActionListener {
                val b = DesktopCropBounds(left, top, right, bottom)
                val cropped = DesktopCropEngine.cropIndices(srcIndices, imgW, imgH, b)
                onApply(cropped, b)
                dispose()
            }
        }
        btns.add(autoBtn); btns.add(resetBtn); btns.add(cancelBtn); btns.add(applyBtn)

        controls.add(numGrid, BorderLayout.CENTER)
        controls.add(btns, BorderLayout.SOUTH)
        add(controls, BorderLayout.SOUTH)
    }

    private fun setBoundsValues(l: Int, t: Int, r: Int, b: Int) {
        left = l.coerceIn(0, imgW - 1)
        top = t.coerceIn(0, imgH - 1)
        right = r.coerceIn(left + 1, imgW)
        bottom = b.coerceIn(top + 1, imgH)
        syncing = true
        leftSpin.value = left
        topSpin.value = top
        rightSpin.value = right
        bottomSpin.value = bottom
        syncing = false
        dimLabel.text = "${right - left}×${bottom - top} px  (X:$left..$right · Y:$top..$bottom)"
        previewCanvas.repaint()
    }

    private enum class DragHandle { NONE, LEFT, RIGHT, TOP, BOTTOM, TL, TR, BL, BR, MOVE }

    private inner class CropPreviewCanvas : JPanel() {
        private var dragHandle = DragHandle.NONE
        private var dragStartImg = 0 to 0
        private var startRect = DesktopCropBounds(0, 0, imgW, imgH)

        init {
            background = Color(15, 20, 28)
            val ma = object : MouseAdapter() {
                override fun mousePressed(e: MouseEvent) {
                    dragHandle = hitTest(e.x, e.y)
                    dragStartImg = screenToImg(e.x, e.y)
                    startRect = DesktopCropBounds(left, top, right, bottom)
                }
                override fun mouseReleased(e: MouseEvent) { dragHandle = DragHandle.NONE }
                override fun mouseMoved(e: MouseEvent) {
                    cursor = when (hitTest(e.x, e.y)) {
                        DragHandle.LEFT, DragHandle.RIGHT -> Cursor.getPredefinedCursor(Cursor.E_RESIZE_CURSOR)
                        DragHandle.TOP, DragHandle.BOTTOM -> Cursor.getPredefinedCursor(Cursor.N_RESIZE_CURSOR)
                        DragHandle.TL, DragHandle.BR -> Cursor.getPredefinedCursor(Cursor.NW_RESIZE_CURSOR)
                        DragHandle.TR, DragHandle.BL -> Cursor.getPredefinedCursor(Cursor.NE_RESIZE_CURSOR)
                        DragHandle.MOVE -> Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR)
                        DragHandle.NONE -> Cursor.getDefaultCursor()
                    }
                }
                override fun mouseDragged(e: MouseEvent) {
                    if (dragHandle == DragHandle.NONE) return
                    val (ix, iy) = screenToImg(e.x, e.y)
                    var nl = startRect.left
                    var nt = startRect.top
                    var nr = startRect.right
                    var nb = startRect.bottom
                    when (dragHandle) {
                        DragHandle.LEFT -> nl = ix.coerceIn(0, nr - 1)
                        DragHandle.RIGHT -> nr = ix.coerceIn(nl + 1, imgW)
                        DragHandle.TOP -> nt = iy.coerceIn(0, nb - 1)
                        DragHandle.BOTTOM -> nb = iy.coerceIn(nt + 1, imgH)
                        DragHandle.TL -> { nl = ix.coerceIn(0, nr - 1); nt = iy.coerceIn(0, nb - 1) }
                        DragHandle.TR -> { nr = ix.coerceIn(nl + 1, imgW); nt = iy.coerceIn(0, nb - 1) }
                        DragHandle.BL -> { nl = ix.coerceIn(0, nr - 1); nb = iy.coerceIn(nt + 1, imgH) }
                        DragHandle.BR -> { nr = ix.coerceIn(nl + 1, imgW); nb = iy.coerceIn(nt + 1, imgH) }
                        DragHandle.MOVE -> {
                            val dx = ix - dragStartImg.first
                            val dy = iy - dragStartImg.second
                            val w = startRect.width
                            val h = startRect.height
                            nl = (startRect.left + dx).coerceIn(0, imgW - w)
                            nt = (startRect.top + dy).coerceIn(0, imgH - h)
                            nr = nl + w
                            nb = nt + h
                        }
                        DragHandle.NONE -> Unit
                    }
                    setBoundsValues(nl, nt, nr, nb)
                }
            }
            addMouseListener(ma); addMouseMotionListener(ma)
        }

        private fun imgRect(): DoubleArray {
            val pad = 22.0
            val s = min((width - pad * 2) / max(1, imgW), (height - pad * 2) / max(1, imgH)).coerceAtLeast(0.02)
            val dw = imgW * s
            val dh = imgH * s
            val ox = (width - dw) / 2.0
            val oy = (height - dh) / 2.0
            return doubleArrayOf(ox, oy, s)
        }

        private fun screenToImg(sx: Int, sy: Int): Pair<Int, Int> {
            val (ox, oy, s) = imgRect()
            return ((sx - ox) / s).roundToInt().coerceIn(0, imgW) to ((sy - oy) / s).roundToInt().coerceIn(0, imgH)
        }

        private fun hitTest(mx: Int, my: Int): DragHandle {
            val (ox, oy, s) = imgRect()
            val x1 = ox + left * s
            val y1 = oy + top * s
            val x2 = ox + right * s
            val y2 = oy + bottom * s
            val tol = 11.0
            val nearL = abs(mx - x1) <= tol
            val nearR = abs(mx - x2) <= tol
            val nearT = abs(my - y1) <= tol
            val nearB = abs(my - y2) <= tol
            val mxD = mx.toDouble()
            val myD = my.toDouble()
            return when {
                nearL && nearT -> DragHandle.TL
                nearR && nearT -> DragHandle.TR
                nearL && nearB -> DragHandle.BL
                nearR && nearB -> DragHandle.BR
                nearL && myD in (y1 - tol)..(y2 + tol) -> DragHandle.LEFT
                nearR && myD in (y1 - tol)..(y2 + tol) -> DragHandle.RIGHT
                nearT && mxD in (x1 - tol)..(x2 + tol) -> DragHandle.TOP
                nearB && mxD in (x1 - tol)..(x2 + tol) -> DragHandle.BOTTOM
                mxD in x1..x2 && myD in y1..y2 -> DragHandle.MOVE
                else -> DragHandle.NONE
            }
        }

        override fun paintComponent(g: Graphics) {
            super.paintComponent(g)
            val g2 = g as Graphics2D
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR)
            val (ox, oy, s) = imgRect()
            val dw = (imgW * s).roundToInt()
            val dh = (imgH * s).roundToInt()
            val ix = ox.roundToInt(); val iy = oy.roundToInt()

            g2.drawImage(previewImg, ix, iy, dw, dh, null)

            // Oscurecer áreas fuera del recorte
            val cx1 = (ox + left * s).roundToInt()
            val cy1 = (oy + top * s).roundToInt()
            val cx2 = (ox + right * s).roundToInt()
            val cy2 = (oy + bottom * s).roundToInt()
            g2.color = Color(0, 0, 0, 145)
            g2.fillRect(ix, iy, dw, max(0, cy1 - iy))
            g2.fillRect(ix, cy2, dw, max(0, iy + dh - cy2))
            g2.fillRect(ix, cy1, max(0, cx1 - ix), max(0, cy2 - cy1))
            g2.fillRect(cx2, cy1, max(0, ix + dw - cx2), max(0, cy2 - cy1))

            // Marco cian + manijas en las 4 esquinas y centros
            g2.color = Color(56, 189, 248)
            g2.stroke = BasicStroke(2f)
            g2.drawRect(cx1, cy1, max(1, cx2 - cx1), max(1, cy2 - cy1))
            val hs = 8
            val pts = arrayOf(
                cx1 to cy1, cx2 to cy1, cx1 to cy2, cx2 to cy2,
                (cx1 + cx2) / 2 to cy1, (cx1 + cx2) / 2 to cy2,
                cx1 to (cy1 + cy2) / 2, cx2 to (cy1 + cy2) / 2,
            )
            for ((px, py) in pts) {
                g2.color = Color(56, 189, 248)
                g2.fillRect(px - hs / 2, py - hs / 2, hs, hs)
                g2.color = Color.WHITE
                g2.drawRect(px - hs / 2, py - hs / 2, hs, hs)
            }
        }
    }
}
