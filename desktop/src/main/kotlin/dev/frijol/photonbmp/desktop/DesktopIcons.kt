package dev.frijol.photonbmp.desktop

import java.awt.BasicStroke
import java.awt.Color
import java.awt.Component
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.Polygon
import java.awt.RenderingHints
import java.awt.geom.Arc2D
import java.awt.geom.Ellipse2D
import java.awt.geom.Line2D
import java.awt.geom.Path2D
import java.awt.geom.QuadCurve2D
import java.awt.geom.Rectangle2D
import java.awt.geom.RoundRectangle2D
import javax.swing.Icon

enum class DesktopActionIcon {
    HOME, NEW, OPEN, SAVE, SAVE_RLE8, IMPORT_OVERLAY, CONVERT_BMP,
    UNDO, REDO, ZOOM_IN, ZOOM_OUT, ZOOM_FIT, LOUPE, RULERS, GUIDES, PIXEL_GRID,
    MIRROR, PATTERNS, VECTORIZE, PERFECTION, CLEANUP, CROP, PROTECT, LAYERS,
    THEME, LANGUAGE, QR, UPDATE, EYE_ON, EYE_OFF, LOCK_ON, LOCK_OFF, TRASH,
    FLIP_H, FLIP_V, ROTATE_90, GROUP, UNGROUP, FLATTEN, DUPLICATE, CLOUD,
}

/**
 * Iconos vectoriales nítidos dibujados en Java2D puro (HiDPI-ready, sin depender de emojis de Windows).
 */
object DesktopIcons {

    private class VectorIcon(
        private val sz: Int,
        private val painter: (Graphics2D, Float) -> Unit,
    ) : Icon {
        override fun getIconWidth(): Int = sz
        override fun getIconHeight(): Int = sz
        override fun paintIcon(c: Component?, g: Graphics, x: Int, y: Int) {
            val g2 = g.create() as Graphics2D
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE)
            g2.translate(x, y)
            painter(g2, sz.toFloat())
            g2.dispose()
        }
    }

    fun tool(tool: DesktopTool, size: Int = 18, color: Color = Color.WHITE): Icon = VectorIcon(size) { g, s ->
        val m = s * 0.14f
        val stroke = BasicStroke((s * 0.095f).coerceAtLeast(1.3f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        g.stroke = stroke
        g.color = color
        when (tool) {
            DesktopTool.SELECT -> {
                val p = Path2D.Float().apply {
                    moveTo(s * 0.24f, s * 0.14f)
                    lineTo(s * 0.24f, s * 0.84f)
                    lineTo(s * 0.44f, s * 0.65f)
                    lineTo(s * 0.58f, s * 0.88f)
                    lineTo(s * 0.68f, s * 0.82f)
                    lineTo(s * 0.54f, s * 0.59f)
                    lineTo(s * 0.80f, s * 0.56f)
                    closePath()
                }
                g.fill(p)
            }
            DesktopTool.AREA_SELECT -> {
                g.stroke = BasicStroke((s * 0.09f).coerceAtLeast(1.2f), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 4f, floatArrayOf(s * 0.14f, s * 0.11f), 0f)
                g.draw(Rectangle2D.Float(m, m, s - 2 * m, s - 2 * m))
            }
            DesktopTool.PAN -> {
                val c = s * 0.5f
                g.draw(Line2D.Float(c, s * 0.14f, c, s * 0.86f))
                g.draw(Line2D.Float(s * 0.14f, c, s * 0.86f, c))
                g.draw(Path2D.Float().apply { moveTo(c - s * 0.11f, s * 0.25f); lineTo(c, s * 0.14f); lineTo(c + s * 0.11f, s * 0.25f) })
                g.draw(Path2D.Float().apply { moveTo(c - s * 0.11f, s * 0.75f); lineTo(c, s * 0.86f); lineTo(c + s * 0.11f, s * 0.75f) })
                g.draw(Path2D.Float().apply { moveTo(s * 0.25f, c - s * 0.11f); lineTo(s * 0.14f, c); lineTo(s * 0.25f, c + s * 0.11f) })
                g.draw(Path2D.Float().apply { moveTo(s * 0.75f, c - s * 0.11f); lineTo(s * 0.86f, c); lineTo(s * 0.75f, c + s * 0.11f) })
            }
            DesktopTool.LINE -> {
                g.draw(Line2D.Float(s * 0.18f, s * 0.82f, s * 0.82f, s * 0.18f))
                g.fill(Ellipse2D.Float(s * 0.12f, s * 0.76f, s * 0.14f, s * 0.14f))
                g.fill(Ellipse2D.Float(s * 0.74f, s * 0.10f, s * 0.14f, s * 0.14f))
            }
            DesktopTool.CURVE -> {
                g.draw(QuadCurve2D.Float(s * 0.14f, s * 0.78f, s * 0.45f, s * 0.08f, s * 0.86f, s * 0.68f))
                g.color = Color(56, 189, 248)
                g.fill(Ellipse2D.Float(s * 0.39f, s * 0.20f, s * 0.16f, s * 0.16f))
            }
            DesktopTool.RECT -> {
                g.draw(RoundRectangle2D.Float(m, s * 0.22f, s - 2 * m, s * 0.56f, 2f, 2f))
            }
            DesktopTool.ELLIPSE -> {
                g.draw(Ellipse2D.Float(m, s * 0.21f, s - 2 * m, s * 0.58f))
            }
            DesktopTool.TRIANGLE -> {
                val p = Path2D.Float().apply {
                    moveTo(s * 0.5f, s * 0.16f)
                    lineTo(s * 0.86f, s * 0.82f)
                    lineTo(s * 0.14f, s * 0.82f)
                    closePath()
                }
                g.draw(p)
            }
            DesktopTool.FREEHAND -> {
                val p = Path2D.Float().apply {
                    moveTo(s * 0.16f, s * 0.80f)
                    lineTo(s * 0.34f, s * 0.76f)
                    lineTo(s * 0.80f, s * 0.30f)
                    lineTo(s * 0.66f, s * 0.16f)
                    lineTo(s * 0.20f, s * 0.62f)
                    closePath()
                }
                g.draw(p)
                g.draw(Line2D.Float(s * 0.56f, s * 0.26f, s * 0.70f, s * 0.40f))
            }
            DesktopTool.FILL -> {
                val bucket = Path2D.Float().apply {
                    moveTo(s * 0.24f, s * 0.48f)
                    lineTo(s * 0.52f, s * 0.20f)
                    lineTo(s * 0.76f, s * 0.44f)
                    lineTo(s * 0.48f, s * 0.72f)
                    closePath()
                }
                g.draw(bucket)
                g.fill(Ellipse2D.Float(s * 0.72f, s * 0.62f, s * 0.16f, s * 0.22f))
                g.draw(Line2D.Float(s * 0.16f, s * 0.82f, s * 0.62f, s * 0.82f))
            }
            DesktopTool.FILL_COLOR -> {
                g.fill(RoundRectangle2D.Float(s * 0.15f, s * 0.18f, s * 0.42f, s * 0.42f, 3f, 3f))
                g.draw(RoundRectangle2D.Float(s * 0.43f, s * 0.40f, s * 0.42f, s * 0.42f, 3f, 3f))
                g.draw(Line2D.Float(s * 0.62f, s * 0.24f, s * 0.78f, s * 0.24f))
                g.draw(Line2D.Float(s * 0.72f, s * 0.16f, s * 0.80f, s * 0.24f))
            }
            DesktopTool.EYEDROPPER -> {
                g.draw(Line2D.Float(s * 0.20f, s * 0.80f, s * 0.64f, s * 0.36f))
                g.fill(Ellipse2D.Float(s * 0.54f, s * 0.14f, s * 0.30f, s * 0.30f))
                g.draw(Line2D.Float(s * 0.46f, s * 0.30f, s * 0.68f, s * 0.52f))
            }
            DesktopTool.CONTOUR -> {
                g.stroke = BasicStroke((s * 0.085f).coerceAtLeast(1.2f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
                g.draw(RoundRectangle2D.Float(s * 0.16f, s * 0.16f, s * 0.68f, s * 0.68f, s * 0.22f, s * 0.22f))
                g.fill(RoundRectangle2D.Float(s * 0.32f, s * 0.32f, s * 0.36f, s * 0.36f, s * 0.12f, s * 0.12f))
            }
        }
    }

    fun action(kind: DesktopActionIcon, size: Int = 16, color: Color = Color.WHITE): Icon = VectorIcon(size) { g, s ->
        val m = s * 0.14f
        val sw = (s * 0.10f).coerceAtLeast(1.3f)
        g.stroke = BasicStroke(sw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        g.color = color
        when (kind) {
            DesktopActionIcon.HOME -> {
                val roof = Path2D.Float().apply { moveTo(s * 0.12f, s * 0.48f); lineTo(s * 0.5f, s * 0.15f); lineTo(s * 0.88f, s * 0.48f) }
                g.draw(roof)
                g.draw(Path2D.Float().apply { moveTo(s * 0.24f, s * 0.44f); lineTo(s * 0.24f, s * 0.85f); lineTo(s * 0.76f, s * 0.85f); lineTo(s * 0.76f, s * 0.44f) })
            }
            DesktopActionIcon.NEW -> {
                val p = Path2D.Float().apply {
                    moveTo(s * 0.22f, s * 0.14f); lineTo(s * 0.62f, s * 0.14f); lineTo(s * 0.78f, s * 0.30f)
                    lineTo(s * 0.78f, s * 0.86f); lineTo(s * 0.22f, s * 0.86f); closePath()
                }
                g.draw(p)
                g.draw(Line2D.Float(s * 0.50f, s * 0.44f, s * 0.50f, s * 0.72f))
                g.draw(Line2D.Float(s * 0.36f, s * 0.58f, s * 0.64f, s * 0.58f))
            }
            DesktopActionIcon.OPEN -> {
                val p = Path2D.Float().apply {
                    moveTo(s * 0.14f, s * 0.28f); lineTo(s * 0.42f, s * 0.28f); lineTo(s * 0.50f, s * 0.38f)
                    lineTo(s * 0.86f, s * 0.38f); lineTo(s * 0.86f, s * 0.80f); lineTo(s * 0.14f, s * 0.80f); closePath()
                }
                g.draw(p)
            }
            DesktopActionIcon.SAVE, DesktopActionIcon.SAVE_RLE8 -> {
                g.draw(RoundRectangle2D.Float(m, m, s - 2 * m, s - 2 * m, 2f, 2f))
                g.draw(Rectangle2D.Float(s * 0.30f, m, s * 0.38f, s * 0.26f))
                g.fill(Rectangle2D.Float(s * 0.28f, s * 0.56f, s * 0.44f, s * 0.24f))
                if (kind == DesktopActionIcon.SAVE_RLE8) {
                    g.color = Color(45, 212, 191)
                    g.draw(Line2D.Float(s * 0.50f, s * 0.36f, s * 0.50f, s * 0.52f))
                }
            }
            DesktopActionIcon.IMPORT_OVERLAY -> {
                g.draw(Rectangle2D.Float(s * 0.14f, s * 0.32f, s * 0.54f, s * 0.52f))
                g.draw(Rectangle2D.Float(s * 0.34f, s * 0.16f, s * 0.52f, s * 0.52f))
            }
            DesktopActionIcon.CONVERT_BMP -> {
                g.draw(Rectangle2D.Float(m, s * 0.22f, s - 2 * m, s * 0.56f))
                g.fill(Ellipse2D.Float(s * 0.26f, s * 0.34f, s * 0.14f, s * 0.14f))
                g.draw(Path2D.Float().apply { moveTo(s * 0.18f, s * 0.72f); lineTo(s * 0.44f, s * 0.48f); lineTo(s * 0.62f, s * 0.64f); lineTo(s * 0.74f, s * 0.52f); lineTo(s * 0.84f, s * 0.70f) })
            }
            DesktopActionIcon.UNDO -> {
                g.draw(Arc2D.Float(s * 0.22f, s * 0.32f, s * 0.58f, s * 0.52f, 0f, 150f, Arc2D.OPEN))
                g.draw(Path2D.Float().apply { moveTo(s * 0.20f, s * 0.24f); lineTo(s * 0.20f, s * 0.50f); lineTo(s * 0.46f, s * 0.50f) })
            }
            DesktopActionIcon.REDO -> {
                g.draw(Arc2D.Float(s * 0.20f, s * 0.32f, s * 0.58f, s * 0.52f, 30f, 150f, Arc2D.OPEN))
                g.draw(Path2D.Float().apply { moveTo(s * 0.80f, s * 0.24f); lineTo(s * 0.80f, s * 0.50f); lineTo(s * 0.54f, s * 0.50f) })
            }
            DesktopActionIcon.ZOOM_IN -> {
                g.draw(Ellipse2D.Float(s * 0.15f, s * 0.15f, s * 0.52f, s * 0.52f))
                g.draw(Line2D.Float(s * 0.60f, s * 0.60f, s * 0.86f, s * 0.86f))
                g.draw(Line2D.Float(s * 0.41f, s * 0.28f, s * 0.41f, s * 0.54f))
                g.draw(Line2D.Float(s * 0.28f, s * 0.41f, s * 0.54f, s * 0.41f))
            }
            DesktopActionIcon.ZOOM_OUT -> {
                g.draw(Ellipse2D.Float(s * 0.15f, s * 0.15f, s * 0.52f, s * 0.52f))
                g.draw(Line2D.Float(s * 0.60f, s * 0.60f, s * 0.86f, s * 0.86f))
                g.draw(Line2D.Float(s * 0.28f, s * 0.41f, s * 0.54f, s * 0.41f))
            }
            DesktopActionIcon.ZOOM_FIT -> {
                val c = s * 0.16f; val l = s * 0.22f
                g.draw(Path2D.Float().apply { moveTo(c, c + l); lineTo(c, c); lineTo(c + l, c) })
                g.draw(Path2D.Float().apply { moveTo(s - c - l, c); lineTo(s - c, c); lineTo(s - c, c + l) })
                g.draw(Path2D.Float().apply { moveTo(c, s - c - l); lineTo(c, s - c); lineTo(c + l, s - c) })
                g.draw(Path2D.Float().apply { moveTo(s - c - l, s - c); lineTo(s - c, s - c); lineTo(s - c, s - c - l) })
            }
            DesktopActionIcon.LOUPE -> {
                g.draw(Ellipse2D.Float(s * 0.14f, s * 0.14f, s * 0.56f, s * 0.56f))
                g.draw(Line2D.Float(s * 0.62f, s * 0.62f, s * 0.88f, s * 0.88f))
                g.fill(Ellipse2D.Float(s * 0.35f, s * 0.35f, s * 0.14f, s * 0.14f))
            }
            DesktopActionIcon.RULERS -> {
                g.draw(Rectangle2D.Float(s * 0.14f, s * 0.30f, s * 0.72f, s * 0.40f))
                for (i in 1..4) {
                    val tx = s * (0.14f + i * 0.144f)
                    val ty = if (i % 2 == 0) s * 0.54f else s * 0.46f
                    g.draw(Line2D.Float(tx, s * 0.30f, tx, ty))
                }
            }
            DesktopActionIcon.GUIDES -> {
                g.draw(Line2D.Float(s * 0.5f, m, s * 0.5f, s - m))
                g.stroke = BasicStroke(sw * 0.8f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 4f, floatArrayOf(2.5f, 2.5f), 0f)
                g.draw(Line2D.Float(s * 0.25f, m, s * 0.25f, s - m))
                g.draw(Line2D.Float(s * 0.75f, m, s * 0.75f, s - m))
            }
            DesktopActionIcon.PIXEL_GRID -> {
                g.draw(Rectangle2D.Float(m, m, s - 2 * m, s - 2 * m))
                g.draw(Line2D.Float(s * 0.38f, m, s * 0.38f, s - m))
                g.draw(Line2D.Float(s * 0.62f, m, s * 0.62f, s - m))
                g.draw(Line2D.Float(m, s * 0.38f, s - m, s * 0.38f))
                g.draw(Line2D.Float(m, s * 0.62f, s - m, s * 0.62f))
            }
            DesktopActionIcon.MIRROR -> {
                g.draw(Line2D.Float(s * 0.5f, s * 0.12f, s * 0.5f, s * 0.88f))
                g.fill(Polygon(intArrayOf((s * 0.16f).toInt(), (s * 0.40f).toInt(), (s * 0.40f).toInt()), intArrayOf((s * 0.5f).toInt(), (s * 0.26f).toInt(), (s * 0.74f).toInt()), 3))
                g.draw(Path2D.Float().apply { moveTo(s * 0.84f, s * 0.5f); lineTo(s * 0.60f, s * 0.26f); lineTo(s * 0.60f, s * 0.74f); closePath() })
            }
            DesktopActionIcon.PATTERNS -> {
                val cell = (s - 2 * m) / 3f
                for (ry in 0..2) for (rx in 0..2) {
                    if ((rx + ry) % 2 == 0) g.fill(Rectangle2D.Float(m + rx * cell, m + ry * cell, cell, cell))
                }
                g.draw(Rectangle2D.Float(m, m, s - 2 * m, s - 2 * m))
            }
            DesktopActionIcon.VECTORIZE -> {
                g.draw(QuadCurve2D.Float(s * 0.16f, s * 0.76f, s * 0.50f, s * 0.16f, s * 0.84f, s * 0.76f))
                g.draw(Line2D.Float(s * 0.16f, s * 0.24f, s * 0.84f, s * 0.24f))
                g.fill(Rectangle2D.Float(s * 0.10f, s * 0.70f, s * 0.14f, s * 0.14f))
                g.fill(Rectangle2D.Float(s * 0.76f, s * 0.70f, s * 0.14f, s * 0.14f))
                g.fill(Ellipse2D.Float(s * 0.43f, s * 0.17f, s * 0.14f, s * 0.14f))
            }
            DesktopActionIcon.PERFECTION -> {
                val star = Path2D.Float().apply {
                    moveTo(s * 0.5f, s * 0.10f); lineTo(s * 0.60f, s * 0.40f); lineTo(s * 0.90f, s * 0.50f)
                    lineTo(s * 0.60f, s * 0.60f); lineTo(s * 0.5f, s * 0.90f); lineTo(s * 0.40f, s * 0.60f)
                    lineTo(s * 0.10f, s * 0.50f); lineTo(s * 0.40f, s * 0.40f); closePath()
                }
                g.fill(star)
            }
            DesktopActionIcon.CLEANUP -> {
                g.draw(Line2D.Float(s * 0.20f, s * 0.80f, s * 0.78f, s * 0.22f))
                g.fill(Ellipse2D.Float(s * 0.22f, s * 0.22f, s * 0.16f, s * 0.16f))
                g.fill(Ellipse2D.Float(s * 0.66f, s * 0.62f, s * 0.14f, s * 0.14f))
            }
            DesktopActionIcon.CROP -> {
                g.draw(Path2D.Float().apply { moveTo(s * 0.28f, s * 0.12f); lineTo(s * 0.28f, s * 0.72f); lineTo(s * 0.88f, s * 0.72f) })
                g.draw(Path2D.Float().apply { moveTo(s * 0.12f, s * 0.28f); lineTo(s * 0.72f, s * 0.28f); lineTo(s * 0.72f, s * 0.88f) })
            }
            DesktopActionIcon.PROTECT -> {
                val p = Path2D.Float().apply {
                    moveTo(s * 0.5f, s * 0.12f); lineTo(s * 0.84f, s * 0.26f); lineTo(s * 0.80f, s * 0.58f)
                    quadTo(s * 0.70f, s * 0.78f, s * 0.5f, s * 0.88f)
                    quadTo(s * 0.30f, s * 0.78f, s * 0.20f, s * 0.58f)
                    lineTo(s * 0.16f, s * 0.26f); closePath()
                }
                g.draw(p)
            }
            DesktopActionIcon.LAYERS -> {
                g.draw(Path2D.Float().apply { moveTo(s * 0.5f, s * 0.16f); lineTo(s * 0.88f, s * 0.36f); lineTo(s * 0.5f, s * 0.54f); lineTo(s * 0.12f, s * 0.36f); closePath() })
                g.draw(Path2D.Float().apply { moveTo(s * 0.12f, s * 0.54f); lineTo(s * 0.5f, s * 0.72f); lineTo(s * 0.88f, s * 0.54f) })
                g.draw(Path2D.Float().apply { moveTo(s * 0.12f, s * 0.70f); lineTo(s * 0.5f, s * 0.88f); lineTo(s * 0.88f, s * 0.70f) })
            }
            DesktopActionIcon.THEME -> {
                g.draw(Ellipse2D.Float(m, m, s - 2 * m, s - 2 * m))
                g.fill(Arc2D.Float(m, m, s - 2 * m, s - 2 * m, 90f, 180f, Arc2D.PIE))
            }
            DesktopActionIcon.LANGUAGE -> {
                g.draw(Ellipse2D.Float(m, m, s - 2 * m, s - 2 * m))
                g.draw(Ellipse2D.Float(s * 0.32f, m, s * 0.36f, s - 2 * m))
                g.draw(Line2D.Float(m, s * 0.5f, s - m, s * 0.5f))
            }
            DesktopActionIcon.QR -> {
                g.draw(Rectangle2D.Float(s * 0.14f, s * 0.14f, s * 0.30f, s * 0.30f))
                g.draw(Rectangle2D.Float(s * 0.56f, s * 0.14f, s * 0.30f, s * 0.30f))
                g.draw(Rectangle2D.Float(s * 0.14f, s * 0.56f, s * 0.30f, s * 0.30f))
                g.fill(Rectangle2D.Float(s * 0.58f, s * 0.58f, s * 0.14f, s * 0.14f))
                g.fill(Rectangle2D.Float(s * 0.74f, s * 0.74f, s * 0.14f, s * 0.14f))
            }
            DesktopActionIcon.UPDATE -> {
                g.draw(Arc2D.Float(m, m, s - 2 * m, s - 2 * m, 45f, 270f, Arc2D.OPEN))
                g.draw(Path2D.Float().apply { moveTo(s * 0.70f, s * 0.14f); lineTo(s * 0.84f, s * 0.30f); lineTo(s * 0.64f, s * 0.34f) })
            }
            DesktopActionIcon.EYE_ON -> {
                g.draw(Path2D.Float().apply {
                    moveTo(s * 0.12f, s * 0.5f); quadTo(s * 0.5f, s * 0.16f, s * 0.88f, s * 0.5f)
                    quadTo(s * 0.5f, s * 0.84f, s * 0.12f, s * 0.5f)
                })
                g.fill(Ellipse2D.Float(s * 0.38f, s * 0.38f, s * 0.24f, s * 0.24f))
            }
            DesktopActionIcon.EYE_OFF -> {
                g.draw(Path2D.Float().apply {
                    moveTo(s * 0.14f, s * 0.5f); quadTo(s * 0.5f, s * 0.22f, s * 0.86f, s * 0.5f)
                })
                g.draw(Line2D.Float(s * 0.18f, s * 0.82f, s * 0.82f, s * 0.18f))
            }
            DesktopActionIcon.LOCK_ON -> {
                g.draw(RoundRectangle2D.Float(s * 0.20f, s * 0.44f, s * 0.60f, s * 0.42f, 3f, 3f))
                g.draw(Arc2D.Float(s * 0.32f, s * 0.16f, s * 0.36f, s * 0.42f, 0f, 180f, Arc2D.OPEN))
            }
            DesktopActionIcon.LOCK_OFF -> {
                g.draw(RoundRectangle2D.Float(s * 0.20f, s * 0.44f, s * 0.60f, s * 0.42f, 3f, 3f))
                g.draw(Arc2D.Float(s * 0.34f, s * 0.14f, s * 0.36f, s * 0.38f, 0f, 150f, Arc2D.OPEN))
            }
            DesktopActionIcon.TRASH -> {
                g.draw(Line2D.Float(s * 0.18f, s * 0.28f, s * 0.82f, s * 0.28f))
                g.draw(Path2D.Float().apply { moveTo(s * 0.26f, s * 0.28f); lineTo(s * 0.32f, s * 0.84f); lineTo(s * 0.68f, s * 0.84f); lineTo(s * 0.74f, s * 0.28f) })
                g.draw(Line2D.Float(s * 0.40f, s * 0.18f, s * 0.60f, s * 0.18f))
            }
            DesktopActionIcon.FLIP_H -> {
                g.draw(Line2D.Float(s * 0.5f, m, s * 0.5f, s - m))
                g.fill(Polygon(intArrayOf((s * 0.16f).toInt(), (s * 0.40f).toInt(), (s * 0.40f).toInt()), intArrayOf((s * 0.5f).toInt(), (s * 0.28f).toInt(), (s * 0.72f).toInt()), 3))
                g.draw(Path2D.Float().apply { moveTo(s * 0.84f, s * 0.5f); lineTo(s * 0.60f, s * 0.28f); lineTo(s * 0.60f, s * 0.72f); closePath() })
            }
            DesktopActionIcon.FLIP_V -> {
                g.draw(Line2D.Float(m, s * 0.5f, s - m, s * 0.5f))
                g.fill(Polygon(intArrayOf((s * 0.5f).toInt(), (s * 0.28f).toInt(), (s * 0.72f).toInt()), intArrayOf((s * 0.16f).toInt(), (s * 0.40f).toInt(), (s * 0.40f).toInt()), 3))
                g.draw(Path2D.Float().apply { moveTo(s * 0.5f, s * 0.84f); lineTo(s * 0.28f, s * 0.60f); lineTo(s * 0.72f, s * 0.60f); closePath() })
            }
            DesktopActionIcon.ROTATE_90 -> {
                g.draw(Arc2D.Float(s * 0.20f, s * 0.20f, s * 0.60f, s * 0.60f, 0f, 250f, Arc2D.OPEN))
                g.draw(Path2D.Float().apply { moveTo(s * 0.66f, s * 0.14f); lineTo(s * 0.82f, s * 0.28f); lineTo(s * 0.66f, s * 0.40f) })
            }
            DesktopActionIcon.GROUP -> {
                g.draw(Rectangle2D.Float(s * 0.14f, s * 0.14f, s * 0.44f, s * 0.44f))
                g.draw(Rectangle2D.Float(s * 0.42f, s * 0.42f, s * 0.44f, s * 0.44f))
            }
            DesktopActionIcon.UNGROUP -> {
                g.stroke = BasicStroke(sw * 0.8f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 4f, floatArrayOf(2.5f, 2.5f), 0f)
                g.draw(Rectangle2D.Float(s * 0.14f, s * 0.14f, s * 0.42f, s * 0.42f))
                g.draw(Rectangle2D.Float(s * 0.44f, s * 0.44f, s * 0.42f, s * 0.42f))
            }
            DesktopActionIcon.FLATTEN -> {
                g.draw(Path2D.Float().apply { moveTo(s * 0.18f, s * 0.28f); lineTo(s * 0.5f, s * 0.62f); lineTo(s * 0.82f, s * 0.28f) })
                g.draw(Line2D.Float(s * 0.5f, s * 0.14f, s * 0.5f, s * 0.60f))
                g.draw(Line2D.Float(s * 0.18f, s * 0.80f, s * 0.82f, s * 0.80f))
            }
            DesktopActionIcon.DUPLICATE -> {
                g.draw(Rectangle2D.Float(s * 0.16f, s * 0.16f, s * 0.48f, s * 0.48f))
                g.fill(Rectangle2D.Float(s * 0.36f, s * 0.36f, s * 0.48f, s * 0.48f))
            }
            DesktopActionIcon.CLOUD -> {
                val p = Path2D.Float().apply {
                    moveTo(s * 0.25f, s * 0.72f)
                    lineTo(s * 0.76f, s * 0.72f)
                    curveTo(s * 0.90f, s * 0.72f, s * 0.92f, s * 0.50f, s * 0.76f, s * 0.48f)
                    curveTo(s * 0.76f, s * 0.28f, s * 0.52f, s * 0.22f, s * 0.41f, s * 0.36f)
                    curveTo(s * 0.28f, s * 0.32f, s * 0.18f, s * 0.42f, s * 0.22f, s * 0.52f)
                    curveTo(s * 0.10f, s * 0.54f, s * 0.11f, s * 0.72f, s * 0.25f, s * 0.72f)
                    closePath()
                }
                g.draw(p)
            }
        }
    }
}
