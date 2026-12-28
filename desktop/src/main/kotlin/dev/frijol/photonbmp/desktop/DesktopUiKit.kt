package dev.frijol.photonbmp.desktop

import java.awt.BasicStroke
import java.awt.Color
import java.awt.Cursor
import java.awt.Dimension
import java.awt.Font
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.Insets
import java.awt.RenderingHints
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.Icon
import javax.swing.JButton
import javax.swing.JComponent

/**
 * Botón plano moderno que pinta su propio fondo con bordes redondeados y efecto hover/clic.
 */
class FlatButton(
    text: String,
    icon: Icon? = null,
    bg: Color = Color(42, 54, 74),
    fg: Color = Color.WHITE,
    borderColor: Color? = Color(66, 84, 114),
    private val cornerRadius: Int = 7,
) : JButton(text, icon) {

    var fillColor: Color = bg
        set(value) { field = value; repaint() }
    var strokeColor: Color? = borderColor
        set(value) { field = value; repaint() }

    private var hovered = false
    private var pressed = false

    init {
        foreground = fg
        font = Font("Segoe UI", Font.BOLD, 12)
        isFocusPainted = false
        isContentAreaFilled = false
        isBorderPainted = false
        isOpaque = false
        margin = Insets(5, 10, 5, 10)
        cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        addMouseListener(object : MouseAdapter() {
            override fun mouseEntered(e: MouseEvent) { hovered = true; repaint() }
            override fun mouseExited(e: MouseEvent) { hovered = false; pressed = false; repaint() }
            override fun mousePressed(e: MouseEvent) { pressed = true; repaint() }
            override fun mouseReleased(e: MouseEvent) { pressed = false; repaint() }
        })
    }

    override fun paintComponent(g: Graphics) {
        val g2 = g.create() as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        val base = when {
            !isEnabled -> if (DesktopThemeManager.colors.isDark) Color(36, 42, 54) else Color(205, 212, 222)
            pressed -> darken(fillColor, 0.82f)
            hovered -> brighten(fillColor, 1.14f)
            else -> fillColor
        }
        g2.color = base
        g2.fillRoundRect(1, 1, width - 2, height - 2, cornerRadius, cornerRadius)
        strokeColor?.let { sc ->
            g2.color = if (isEnabled) sc else if (DesktopThemeManager.colors.isDark) Color(54, 62, 76) else Color(175, 184, 198)
            g2.stroke = BasicStroke(1.2f)
            g2.drawRoundRect(1, 1, width - 3, height - 3, cornerRadius, cornerRadius)
        }
        g2.dispose()
        super.paintComponent(g)
    }

    private fun brighten(c: Color, factor: Float): Color = Color(
        (c.red * factor).toInt().coerceIn(0, 255),
        (c.green * factor).toInt().coerceIn(0, 255),
        (c.blue * factor).toInt().coerceIn(0, 255),
    )

    private fun darken(c: Color, factor: Float): Color = Color(
        (c.red * factor).toInt().coerceIn(0, 255),
        (c.green * factor).toInt().coerceIn(0, 255),
        (c.blue * factor).toInt().coerceIn(0, 255),
    )
}

/**
 * Muestra de color sólida Photon TOP2 / EVO para la paleta derecha:
 * pinta su color RGB exacto, borde cyan si está seleccionado, insignia dorada «P» si está protegido
 * y un pequeño punto esmeralda en la esquina superior izquierda si el color se usa actualmente en el lienzo.
 */
class ColorSwatchButton(
    val color: DesktopPhotonColor,
    var isSelectedSwatch: Boolean,
    var isProtectedSwatch: Boolean,
    var isInCanvas: Boolean = false,
) : JButton("${color.idx}") {

    private var hovered = false

    init {
        isFocusPainted = false
        isContentAreaFilled = false
        isBorderPainted = false
        isOpaque = false
        preferredSize = Dimension(62, 30)
        minimumSize = Dimension(48, 26)
        cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        toolTipText = "#${color.idx} ${color.name}${if (isProtectedSwatch) " (PROTEGIDO)" else ""}"
        addMouseListener(object : MouseAdapter() {
            override fun mouseEntered(e: MouseEvent) { hovered = true; repaint() }
            override fun mouseExited(e: MouseEvent) { hovered = false; repaint() }
        })
    }

    override fun paintComponent(g: Graphics) {
        val g2 = g.create() as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)

        g2.color = color.awtColor
        g2.fillRoundRect(2, 2, width - 4, height - 4, 6, 6)

        val borderCol = when {
            isSelectedSwatch -> Color(56, 189, 248)
            isProtectedSwatch -> Color(251, 191, 36)
            hovered -> Color.WHITE
            else -> Color(82, 98, 126)
        }
        val strokeW = if (isSelectedSwatch || isProtectedSwatch) 2.6f else 1.2f
        g2.color = borderCol
        g2.stroke = BasicStroke(strokeW)
        g2.drawRoundRect(2, 2, width - 5, height - 5, 6, 6)

        val bright = (color.r * 299 + color.g * 587 + color.b * 114) / 1000 > 135
        g2.color = if (bright) Color(12, 16, 24) else Color.WHITE
        g2.font = Font("Segoe UI", Font.BOLD, 12)
        val label = "${color.idx}"
        val fm = g2.fontMetrics
        val tx = (width - fm.stringWidth(label)) / 2
        val ty = (height + fm.ascent - fm.descent) / 2
        g2.drawString(label, tx, ty)

        if (isInCanvas) {
            g2.color = Color(16, 185, 129)
            g2.fillOval(5, 5, 6, 6)
            g2.color = Color(10, 14, 20)
            g2.stroke = BasicStroke(0.9f)
            g2.drawOval(5, 5, 6, 6)
        }

        if (isProtectedSwatch) {
            g2.color = Color(245, 158, 11)
            g2.fillRoundRect(width - 17, 3, 14, 13, 4, 4)
            g2.color = Color(15, 20, 28)
            g2.font = Font("Segoe UI", Font.BOLD, 9)
            g2.drawString("P", width - 13, 13)
        }
        g2.dispose()
    }
}

/**
 * Muestra doble estilo Photoshop/Photon: Color Primario (puntada/dibujo) superpuesto
 * sobre Color Secundario (fondo de pattern), con insignia clicable «⇄» para intercambiarlos.
 */
class DualColorPreview(
    var primaryIdx: Int = 3,
    var secondaryIdx: Int = 4,
    private val onSwap: () -> Unit = {},
) : JComponent() {

    init {
        preferredSize = Dimension(68, 52)
        minimumSize = Dimension(68, 52)
        maximumSize = Dimension(68, 52)
        cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        updateTooltip()
        addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                onSwap()
            }
        })
    }

    fun updateColors(primary: Int, secondary: Int) {
        primaryIdx = primary and 0xFF
        secondaryIdx = secondary and 0xFF
        updateTooltip()
        repaint()
    }

    private fun updateTooltip() {
        val c1 = DesktopPalette.colorForIndex(primaryIdx)
        val c2 = DesktopPalette.colorForIndex(secondaryIdx)
        toolTipText = "1: #${c1.idx} ${c1.name} · 2: #${c2.idx} ${c2.name} (clic para intercambiar ⇄)"
    }

    override fun paintComponent(g: Graphics) {
        val g2 = g.create() as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        val c1 = DesktopPalette.colorForIndex(primaryIdx)
        val c2 = DesktopPalette.colorForIndex(secondaryIdx)

        // Secundario (atrás, abajo-derecha)
        g2.color = c2.awtColor
        g2.fillRoundRect(24, 18, 34, 28, 6, 6)
        g2.color = Color.WHITE
        g2.stroke = BasicStroke(1.6f)
        g2.drawRoundRect(24, 18, 34, 28, 6, 6)

        // Primario (adelante, arriba-izquierda)
        g2.color = c1.awtColor
        g2.fillRoundRect(4, 4, 34, 28, 6, 6)
        g2.color = Color(56, 189, 248)
        g2.stroke = BasicStroke(2.2f)
        g2.drawRoundRect(4, 4, 34, 28, 6, 6)

        // Etiquetas #IDX
        val b1 = (c1.r * 299 + c1.g * 587 + c1.b * 114) / 1000 > 135
        g2.color = if (b1) Color(12, 16, 24) else Color.WHITE
        g2.font = Font("Segoe UI", Font.BOLD, 10)
        g2.drawString("#${c1.idx}", 9, 22)

        val b2 = (c2.r * 299 + c2.g * 587 + c2.b * 114) / 1000 > 135
        g2.color = if (b2) Color(12, 16, 24) else Color.WHITE
        g2.drawString("#${c2.idx}", 30, 38)

        // Mini insignia ⇄ arriba-derecha
        g2.color = DesktopThemeManager.colors.surfaceElevated
        g2.fillRoundRect(43, 2, 20, 14, 4, 4)
        g2.color = DesktopThemeManager.colors.accent
        g2.font = Font("Segoe UI", Font.BOLD, 10)
        g2.drawString("⇄", 47, 13)
        g2.dispose()
    }
}
