package dev.frijol.photonbmp.desktop

import java.awt.BorderLayout
import java.awt.Color
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Font
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.GridLayout
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import javax.swing.BorderFactory
import javax.swing.ButtonGroup
import javax.swing.JDialog
import javax.swing.JFrame
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.JRadioButton
import javax.swing.JSpinner
import javax.swing.SpinnerNumberModel
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Diálogo visual + numérico para **Quitar Pasadas (filas Y) y Agujas (columnas X)** en Windows Desktop.
 * Permite banda contigua (Inicio / Centro / Final / rango exacto) o distribución uniforme en todo el lienzo o en un rango,
 * con vista previa de la zona roja a eliminar y del resultado unido sin costura.
 */
class DesktopRemoveCoursesNeedlesDialog(
    owner: JFrame,
    private val srcIndices: ByteArray,
    private val imgW: Int,
    private val imgH: Int,
    private val palette: ByteArray,
    initialArea: DesktopAreaSelectionRect? = null,
    private val onApply: (DesktopKnitRemoveResult, DesktopKnitRemoveAxis) -> Unit,
) : JDialog(owner, "Quitar Pasadas y Agujas · ${imgW}×${imgH} px", true) {

    private var axis: DesktopKnitRemoveAxis = if (initialArea != null) {
        if (initialArea.width >= imgW * 0.85f || initialArea.width >= initialArea.height) DesktopKnitRemoveAxis.COURSES_Y
        else DesktopKnitRemoveAxis.NEEDLES_X
    } else {
        DesktopKnitRemoveAxis.COURSES_Y
    }
    private var mode: DesktopKnitRemoveMode = DesktopKnitRemoveMode.CONTIGUOUS_RANGE
    private var showResult = false
    private var syncing = false

    private val srcPreview: BufferedImage = buildDownsampledImage(srcIndices, imgW, imgH, 520)
    private var resultPreview: BufferedImage? = null

    private val startSpin = JSpinner(SpinnerNumberModel(0, 0, max(0, imgH - 1), 1))
    private val endSpin = JSpinner(SpinnerNumberModel(imgH, 1, max(1, imgH), 1))
    private val countSpin = JSpinner(SpinnerNumberModel(min(20, max(1, imgH - 2)), 1, max(1, imgH - 2), 1))
    private val endLabel = JLabel("Hasta (Fin):")
    private val dimLabel = JLabel("")

    private val canvasPanel = object : JPanel() {
        override fun paintComponent(g: Graphics) {
            super.paintComponent(g)
            val g2 = g as Graphics2D
            val tc = DesktopThemeManager.colors
            g2.color = tc.bg
            g2.fillRect(0, 0, width, height)
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR)

            val img = if (showResult) {
                resultPreview ?: buildResultPreview().also { resultPreview = it }
            } else {
                srcPreview
            }
            val availW = max(1, width - 24)
            val availH = max(1, height - 24)
            val scale = min(availW.toDouble() / max(1, img.width), availH.toDouble() / max(1, img.height))
            val dw = max(1, (img.width * scale).roundToInt())
            val dh = max(1, (img.height * scale).roundToInt())
            val ox = (width - dw) / 2
            val oy = (height - dh) / 2

            g2.drawImage(img, ox, oy, dw, dh, null)
            g2.color = tc.border
            g2.drawRect(ox - 1, oy - 1, dw + 1, dh + 1)

            if (!showResult) {
                val total = totalLen()
                val removed = DesktopCropEngine.computeRemovedIndices(
                    total,
                    startSpin.value as Int,
                    endSpin.value as Int,
                    countSpin.value as Int,
                    mode,
                )
                g2.color = Color(244, 63, 94, 150)
                if (axis == DesktopKnitRemoveAxis.COURSES_Y) {
                    val step = max(1, removed.size / max(1, dh))
                    var py = 0
                    while (py < dh) {
                        val sy = ((py.toLong() * removed.size) / max(1, dh)).toInt().coerceIn(0, removed.lastIndex)
                        var hit = false
                        for (k in sy until min(removed.size, sy + step)) if (removed[k]) { hit = true; break }
                        if (hit) g2.fillRect(ox, oy + py, dw, 2)
                        py++
                    }
                } else {
                    val step = max(1, removed.size / max(1, dw))
                    var px = 0
                    while (px < dw) {
                        val sx = ((px.toLong() * removed.size) / max(1, dw)).toInt().coerceIn(0, removed.lastIndex)
                        var hit = false
                        for (k in sx until min(removed.size, sx + step)) if (removed[k]) { hit = true; break }
                        if (hit) g2.fillRect(ox + px, oy, 2, dh)
                        px++
                    }
                }
            }
        }
    }

    init {
        val tc = DesktopThemeManager.colors
        setSize(860, 680)
        minimumSize = Dimension(680, 520)
        setLocationRelativeTo(owner)
        layout = BorderLayout()
        contentPane.background = tc.bg

        if (initialArea != null) {
            val total = totalLen()
            val s = if (axis == DesktopKnitRemoveAxis.COURSES_Y) initialArea.y else initialArea.x
            val c = if (axis == DesktopKnitRemoveAxis.COURSES_Y) initialArea.height else initialArea.width
            val e = if (axis == DesktopKnitRemoveAxis.COURSES_Y) initialArea.bottom else initialArea.right
            configureSpinnerBounds(s, e, c, total)
        } else {
            configureSpinnerBounds(imgH / 2, imgH, min(20, max(1, imgH - 2)), imgH)
        }

        val header = JPanel(BorderLayout()).apply {
            background = tc.surface
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, tc.border),
                BorderFactory.createEmptyBorder(10, 14, 10, 14),
            )
            add(JLabel("Quitar Pasadas (Y) y Agujas (X) — Une los extremos sin costura").apply {
                foreground = tc.textPrimary; font = Font("Segoe UI", Font.BOLD, 14)
            }, BorderLayout.WEST)
            dimLabel.foreground = tc.success
            dimLabel.font = Font("Consolas", Font.BOLD, 14)
            add(dimLabel, BorderLayout.EAST)
        }
        add(header, BorderLayout.NORTH)
        add(canvasPanel, BorderLayout.CENTER)

        val controls = JPanel(BorderLayout(8, 8)).apply {
            background = tc.surface
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, tc.border),
                BorderFactory.createEmptyBorder(10, 14, 10, 14),
            )
        }

        val topToggles = JPanel(FlowLayout(FlowLayout.LEFT, 12, 0)).apply { isOpaque = false }
        val axisGroup = ButtonGroup()
        val coursesRb = JRadioButton("↕ Pasadas (Alto)", axis == DesktopKnitRemoveAxis.COURSES_Y).apply {
            isOpaque = false; foreground = tc.textPrimary; font = Font("Segoe UI", Font.BOLD, 12)
            addActionListener {
                axis = DesktopKnitRemoveAxis.COURSES_Y
                val t = imgH
                configureSpinnerBounds(t / 2, t, min(20, max(1, t - 2)), t)
                invalidateAndRefresh()
            }
        }
        val needlesRb = JRadioButton("↔ Agujas (Ancho)", axis == DesktopKnitRemoveAxis.NEEDLES_X).apply {
            isOpaque = false; foreground = tc.textPrimary; font = Font("Segoe UI", Font.BOLD, 12)
            addActionListener {
                axis = DesktopKnitRemoveAxis.NEEDLES_X
                val t = imgW
                configureSpinnerBounds(t / 2, t, min(20, max(1, t - 2)), t)
                invalidateAndRefresh()
            }
        }
        axisGroup.add(coursesRb); axisGroup.add(needlesRb)

        val modeGroup = ButtonGroup()
        val contigRb = JRadioButton("Banda exacta", true).apply {
            isOpaque = false; foreground = tc.warning; font = Font("Segoe UI", Font.BOLD, 12)
            addActionListener { mode = DesktopKnitRemoveMode.CONTIGUOUS_RANGE; updateModeUi(); invalidateAndRefresh() }
        }
        val distRb = JRadioButton("Distribuidas", false).apply {
            isOpaque = false; foreground = tc.warning; font = Font("Segoe UI", Font.BOLD, 12)
            addActionListener { mode = DesktopKnitRemoveMode.EVENLY_DISTRIBUTED; updateModeUi(); invalidateAndRefresh() }
        }
        modeGroup.add(contigRb); modeGroup.add(distRb)

        val prevGroup = ButtonGroup()
        val zoneRb = JRadioButton("Zona a quitar (rojo)", true).apply {
            isOpaque = false; foreground = Color(244, 63, 94); font = Font("Segoe UI", Font.BOLD, 12)
            addActionListener { showResult = false; canvasPanel.repaint() }
        }
        val resRb = JRadioButton("Resultado unido", false).apply {
            isOpaque = false; foreground = tc.success; font = Font("Segoe UI", Font.BOLD, 12)
            addActionListener { showResult = true; resultPreview = null; canvasPanel.repaint() }
        }
        prevGroup.add(zoneRb); prevGroup.add(resRb)

        topToggles.add(coursesRb); topToggles.add(needlesRb)
        topToggles.add(JLabel("  |  ").apply { foreground = tc.border })
        topToggles.add(contigRb); topToggles.add(distRb)
        topToggles.add(JLabel("  |  ").apply { foreground = tc.border })
        topToggles.add(zoneRb); topToggles.add(resRb)

        val spinGrid = JPanel(GridLayout(1, 6, 8, 6)).apply { isOpaque = false }
        spinGrid.add(JLabel("Inicio:").apply { foreground = tc.textMuted; font = Font("Segoe UI", Font.BOLD, 12) })
        spinGrid.add(startSpin)
        endLabel.foreground = tc.textMuted; endLabel.font = Font("Segoe UI", Font.BOLD, 12)
        spinGrid.add(endLabel)
        spinGrid.add(endSpin)
        spinGrid.add(JLabel("Cantidad:").apply { foreground = tc.textMuted; font = Font("Segoe UI", Font.BOLD, 12) })
        spinGrid.add(countSpin)

        val onSpin = {
            if (!syncing) {
                val total = totalLen()
                val s = (startSpin.value as Int).coerceIn(0, max(0, total - 1))
                val e = (endSpin.value as Int).coerceIn(min(total, s + 1), max(1, total))
                syncing = true
                startSpin.value = s
                endSpin.value = e
                syncing = false
                invalidateAndRefresh()
            }
        }
        startSpin.addChangeListener { onSpin() }
        endSpin.addChangeListener { onSpin() }
        countSpin.addChangeListener { onSpin() }

        val btns = JPanel(FlowLayout(FlowLayout.RIGHT, 8, 0)).apply { isOpaque = false }
        btns.add(FlatButton("Inicio (0)", bg = tc.surfaceElevated, fg = tc.accent, borderColor = tc.accent).apply {
            addActionListener { syncing = true; startSpin.value = 0; syncing = false; invalidateAndRefresh() }
        })
        btns.add(FlatButton("Centro", bg = tc.surfaceElevated, fg = tc.accent, borderColor = tc.accent).apply {
            addActionListener {
                val total = totalLen(); val c = countSpin.value as Int
                syncing = true; startSpin.value = ((total - c) / 2).coerceAtLeast(0); syncing = false; invalidateAndRefresh()
            }
        })
        btns.add(FlatButton("Final", bg = tc.surfaceElevated, fg = tc.accent, borderColor = tc.accent).apply {
            addActionListener {
                val total = totalLen(); val c = countSpin.value as Int
                syncing = true; startSpin.value = (total - c).coerceAtLeast(0); syncing = false; invalidateAndRefresh()
            }
        })
        btns.add(FlatButton("Todo el lienzo", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
            addActionListener {
                val total = totalLen()
                syncing = true; startSpin.value = 0; endSpin.value = total; syncing = false; invalidateAndRefresh()
            }
        })
        btns.add(FlatButton("Cancelar", bg = Color(44, 56, 76)).apply { addActionListener { dispose() } })
        btns.add(FlatButton("Aplicar", bg = Color(5, 150, 105), borderColor = Color(52, 211, 153)).apply {
            addActionListener {
                val res = DesktopCropEngine.removeCoursesOrNeedles(
                    srcIndices, imgW, imgH, axis,
                    startSpin.value as Int, endSpin.value as Int, countSpin.value as Int, mode,
                )
                if (res.removedCount > 0) {
                    onApply(res, axis)
                }
                dispose()
            }
        })

        controls.add(topToggles, BorderLayout.NORTH)
        controls.add(spinGrid, BorderLayout.CENTER)
        controls.add(btns, BorderLayout.SOUTH)
        add(controls, BorderLayout.SOUTH)

        updateModeUi()
        updateDimLabel()
    }

    private fun totalLen(): Int = if (axis == DesktopKnitRemoveAxis.COURSES_Y) imgH else imgW

    private fun configureSpinnerBounds(s: Int, e: Int, c: Int, total: Int) {
        syncing = true
        val maxRem = max(1, total - 2)
        startSpin.model = SpinnerNumberModel(s.coerceIn(0, max(0, total - 1)), 0, max(0, total - 1), 1)
        endSpin.model = SpinnerNumberModel(e.coerceIn(1, max(1, total)), 1, max(1, total), 1)
        countSpin.model = SpinnerNumberModel(c.coerceIn(1, maxRem), 1, maxRem, 1)
        syncing = false
    }

    private fun updateModeUi() {
        val showEnd = mode == DesktopKnitRemoveMode.EVENLY_DISTRIBUTED
        endLabel.isEnabled = showEnd
        endSpin.isEnabled = showEnd
    }

    private fun invalidateAndRefresh() {
        resultPreview = null
        updateDimLabel()
        canvasPanel.repaint()
    }

    private fun updateDimLabel() {
        val total = totalLen()
        val s = (startSpin.value as Int).coerceIn(0, max(0, total - 1))
        val e = (endSpin.value as Int).coerceIn(min(total, s + 1), max(1, total))
        val span = if (mode == DesktopKnitRemoveMode.CONTIGUOUS_RANGE) total - s else e - s
        val actual = (countSpin.value as Int).coerceIn(0, min(max(0, total - 2), span))
        val nw = if (axis == DesktopKnitRemoveAxis.NEEDLES_X) imgW - actual else imgW
        val nh = if (axis == DesktopKnitRemoveAxis.COURSES_Y) imgH - actual else imgH
        val unit = if (axis == DesktopKnitRemoveAxis.COURSES_Y) "pas" else "ag"
        dimLabel.text = "${imgW}×${imgH} → ${nw}×${nh} (-$actual $unit)"
    }

    private fun buildResultPreview(): BufferedImage {
        val res = DesktopCropEngine.removeCoursesOrNeedles(
            srcIndices, imgW, imgH, axis,
            startSpin.value as Int, endSpin.value as Int, countSpin.value as Int, mode,
        )
        return buildDownsampledImage(res.indices, res.newWidth, res.newHeight, 520)
    }

    private fun buildDownsampledImage(buf: ByteArray, w: Int, h: Int, maxDim: Int): BufferedImage {
        val safeW = max(1, w); val safeH = max(1, h)
        val outW: Int; val outH: Int
        if (safeW <= maxDim && safeH <= maxDim) {
            outW = safeW; outH = safeH
        } else if (safeW >= safeH) {
            outW = maxDim; outH = ((safeH.toDouble() * maxDim) / safeW).roundToInt().coerceIn(1, maxDim)
        } else {
            outH = maxDim; outW = ((safeW.toDouble() * maxDim) / safeH).roundToInt().coerceIn(1, maxDim)
        }
        val pixels = IntArray(outW * outH)
        for (y in 0 until outH) {
            val sy = ((y.toLong() * safeH) / outH).toInt().coerceIn(0, safeH - 1)
            val row = y * outW; val srcRow = sy * safeW
            for (x in 0 until outW) {
                val sx = ((x.toLong() * safeW) / outW).toInt().coerceIn(0, safeW - 1)
                val ci = buf[srcRow + sx].toInt() and 0xFF
                val po = ci * 3
                val r = if (po + 2 < palette.size) palette[po].toInt() and 0xFF else 0
                val g = if (po + 2 < palette.size) palette[po + 1].toInt() and 0xFF else 0
                val b = if (po + 2 < palette.size) palette[po + 2].toInt() and 0xFF else 0
                pixels[row + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return BufferedImage(outW, outH, BufferedImage.TYPE_INT_ARGB).apply {
            setRGB(0, 0, outW, outH, pixels, 0, outW)
        }
    }
}
