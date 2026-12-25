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

/**
 * Botón plano moderno que pinta su propio fondo con bordes redondeados y efecto hover/clic,
 * inmune al bug de WindowsLookAndFeel que ignora `JButton.background` y lo pinta blanco.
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
            !isEnabled -> Color(36, 42, 54)
            pressed -> darken(fillColor, 0.82f)
            hovered -> brighten(fillColor, 1.15f)
            else -> fillColor
        }
        g2.color = base
        g2.fillRoundRect(1, 1, width - 2, height - 2, cornerRadius, cornerRadius)
        strokeColor?.let { sc ->
            g2.color = if (isEnabled) sc else Color(54, 62, 76)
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
 * pinta siempre su color RGB exacto, borde cyan si está seleccionado, y una insignia
 * dorada «P» en la esquina si el color está protegido.
 */
class ColorSwatchButton(
    val color: DesktopPhotonColor,
    var isSelectedSwatch: Boolean,
    var isProtectedSwatch: Boolean,
) : JButton("${color.idx}") {

    private var hovered = false

    init {
        isFocusPainted = false
        isContentAreaFilled = false
        isBorderPainted = false
        isOpaque = false
        preferredSize = Dimension(62, 30)
        minimumSize = Dimension(56, 28)
        cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        toolTipText = "#${color.idx} ${color.name}${if (isProtectedSwatch) " (PROTEGIDO)" else " (Clic der. para proteger)"}"
        addMouseListener(object : MouseAdapter() {
            override fun mouseEntered(e: MouseEvent) { hovered = true; repaint() }
            override fun mouseExited(e: MouseEvent) { hovered = false; repaint() }
        })
    }

    override fun paintComponent(g: Graphics) {
        val g2 = g.create() as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)

        // Fondo sólido exacto del color Photon
        g2.color = color.awtColor
        g2.fillRoundRect(2, 2, width - 4, height - 4, 6, 6)

        // Borde de selección / protección / hover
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

        // Número de índice con alto contraste
        val bright = (color.r * 299 + color.g * 587 + color.b * 114) / 1000 > 135
        g2.color = if (bright) Color(12, 16, 24) else Color.WHITE
        g2.font = Font("Segoe UI", Font.BOLD, 12)
        val label = "${color.idx}"
        val fm = g2.fontMetrics
        val tx = (width - fm.stringWidth(label)) / 2
        val ty = (height + fm.ascent - fm.descent) / 2
        g2.drawString(label, tx, ty)

        // Insignia dorada de color protegido en esquina superior derecha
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
