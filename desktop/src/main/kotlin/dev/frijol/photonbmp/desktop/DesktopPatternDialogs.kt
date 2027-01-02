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
import java.io.File
import javax.swing.BorderFactory
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.JDialog
import javax.swing.JFileChooser
import javax.swing.JLabel
import javax.swing.JOptionPane
import javax.swing.JPanel
import javax.swing.JPopupMenu
import javax.swing.JScrollPane
import javax.swing.JSpinner
import javax.swing.JTextField
import javax.swing.SpinnerNumberModel
import javax.swing.SwingUtilities
import javax.swing.filechooser.FileNameExtensionFilter
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Biblioteca de Patterns de tejido para Windows Desktop:
 * carpetas por medida (4×4..64×64 + personalizadas), vista 3×3 en mosaico,
 * importación desde BMP, exportación a BMP y editor píxel a píxel.
 */
class DesktopPatternLibraryDialog(
    owner: Frame,
    private val containers: MutableList<DesktopPatternContainer>,
    private val patterns: MutableList<DesktopStitchPattern>,
    private val palette: ByteArray,
    initialColor1: Int,
    initialColor2: Int,
    activePatternId: String?,
    private val onSelectPattern: (DesktopStitchPattern?, color1: Int, color2: Int) -> Unit,
    private val onChanged: () -> Unit,
) : JDialog(owner, dtr("Patterns") + " · Photon BMP", true) {

    private var color1Idx = initialColor1
    private var color2Idx = initialColor2
    private var selectedContainerId = containers.firstOrNull { c -> patterns.any { it.id == activePatternId && it.containerId == c.id } }?.id
        ?: containers.firstOrNull()?.id ?: "c_4x4"

    private val containersPanel = JPanel().apply { layout = BoxLayout(this, BoxLayout.Y_AXIS) }
    private val gridPanel = JPanel(GridLayout(0, 3, 10, 10))
    private val c1Btn = FlatButton("", bg = DesktopPalette.colorForIndex(color1Idx).awtColor, cornerRadius = 6)
    private val c2Btn = FlatButton("", bg = DesktopPalette.colorForIndex(color2Idx).awtColor, cornerRadius = 6)

    init {
        val tc = DesktopThemeManager.colors
        setSize(960, 660)
        minimumSize = Dimension(760, 520)
        setLocationRelativeTo(owner)
        layout = BorderLayout()
        contentPane.background = tc.bg

        // Barra superior de colores de puntada/fondo
        val topBar = JPanel(FlowLayout(FlowLayout.LEFT, 8, 8)).apply {
            background = tc.surface
            border = BorderFactory.createMatteBorder(0, 0, 1, 0, tc.border)
        }
        fun refreshColorBtns() {
            val p1 = DesktopPalette.colorForIndex(color1Idx); val p2 = DesktopPalette.colorForIndex(color2Idx)
            c1Btn.text = "1: #${p1.idx} ${p1.name}"; c1Btn.fillColor = p1.awtColor
            c1Btn.foreground = if ((p1.r * 299 + p1.g * 587 + p1.b * 114) / 1000 > 135) Color.BLACK else Color.WHITE
            c2Btn.text = "2: #${p2.idx} ${p2.name}"; c2Btn.fillColor = p2.awtColor
            c2Btn.foreground = if ((p2.r * 299 + p2.g * 587 + p2.b * 114) / 1000 > 135) Color.BLACK else Color.WHITE
        }
        c1Btn.addActionListener { showColorPopup(c1Btn) { color1Idx = it; refreshColorBtns(); rebuildGrid() } }
        c2Btn.addActionListener { showColorPopup(c2Btn) { color2Idx = it; refreshColorBtns(); rebuildGrid() } }
        refreshColorBtns()
        topBar.add(JLabel("Puntada:").apply { foreground = tc.textMuted })
        topBar.add(c1Btn)
        topBar.add(JLabel("Fondo:").apply { foreground = tc.textMuted })
        topBar.add(c2Btn)
        topBar.add(FlatButton("⇄ Intercambiar", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
            addActionListener { val t = color1Idx; color1Idx = color2Idx; color2Idx = t; refreshColorBtns(); rebuildGrid() }
        })
        topBar.add(FlatButton("Desactivar Pattern", bg = Color(127, 29, 29), fg = Color(254, 202, 202), borderColor = Color(239, 68, 68)).apply {
            addActionListener { onSelectPattern(null, color1Idx, color2Idx); dispose() }
        })
        add(topBar, BorderLayout.NORTH)

        // Panel izquierdo: contenedores
        val left = JPanel(BorderLayout(0, 6)).apply {
            background = tc.surface
            preferredSize = Dimension(170, 500)
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, tc.border),
                BorderFactory.createEmptyBorder(8, 8, 8, 8),
            )
        }
        containersPanel.background = tc.surface
        left.add(JScrollPane(containersPanel).apply { border = null; viewport.background = tc.surface }, BorderLayout.CENTER)
        left.add(FlatButton("+ Nueva medida", bg = tc.accentBg, borderColor = tc.accent).apply {
            addActionListener { addCustomContainer() }
        }, BorderLayout.SOUTH)
        add(left, BorderLayout.WEST)

        // Centro: cuadrícula de patterns
        gridPanel.background = tc.bg
        gridPanel.border = BorderFactory.createEmptyBorder(12, 12, 12, 12)
        val gridWrap = JPanel(BorderLayout()).apply { background = tc.bg; add(gridPanel, BorderLayout.NORTH) }
        add(JScrollPane(gridWrap).apply { border = null; viewport.background = tc.bg; verticalScrollBar.unitIncrement = 16 }, BorderLayout.CENTER)

        val footer = JPanel(FlowLayout(FlowLayout.RIGHT, 8, 8)).apply {
            background = tc.surface
            border = BorderFactory.createMatteBorder(1, 0, 0, 0, tc.border)
        }
        footer.add(FlatButton("+ Nuevo Pattern", bg = tc.accentBg, borderColor = tc.accent).apply {
            addActionListener { createNewPattern() }
        })
        footer.add(FlatButton("Importar BMP…", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
            addActionListener { importBmpAsPattern() }
        })
        footer.add(FlatButton(dtr("Cerrar"), bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
            addActionListener { dispose() }
        })
        add(footer, BorderLayout.SOUTH)

        rebuildContainers()
        rebuildGrid()
    }

    private fun rebuildContainers() {
        val tc = DesktopThemeManager.colors
        containersPanel.removeAll()
        for (c in containers) {
            val active = c.id == selectedContainerId
            val count = patterns.count { it.containerId == c.id }
            containersPanel.add(FlatButton("${c.name} ($count)", bg = if (active) tc.accentBg else tc.surfaceElevated, fg = if (active) Color.WHITE else tc.textPrimary, borderColor = if (active) tc.accent else tc.border).apply {
                maximumSize = Dimension(150, 30); alignmentX = LEFT_ALIGNMENT
                addActionListener { selectedContainerId = c.id; rebuildContainers(); rebuildGrid() }
            })
            containersPanel.add(Box.createVerticalStrut(4))
        }
        containersPanel.revalidate(); containersPanel.repaint()
    }

    private fun rebuildGrid() {
        val tc = DesktopThemeManager.colors
        gridPanel.removeAll()
        val list = patterns.filter { it.containerId == selectedContainerId }
        for (pat in list) {
            val card = JPanel(BorderLayout(0, 4)).apply {
                background = tc.surfaceElevated
                border = BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(tc.border, 1),
                    BorderFactory.createEmptyBorder(8, 8, 8, 8),
                )
            }
            val previewImg = pat.toPreviewBufferedImage(palette, color1Idx, color2Idx, false, maxDim = 256)
            val tilePreview = object : JPanel() {
                override fun paintComponent(g: Graphics) {
                    super.paintComponent(g)
                    val g2 = g as Graphics2D
                    g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR)
                    val tw = max(12, width / 3); val th = max(12, height / 3)
                    var y = 0
                    while (y < height) {
                        var x = 0
                        while (x < width) { g2.drawImage(previewImg, x, y, tw, th, null); x += tw }
                        y += th
                    }
                }
            }.apply { preferredSize = Dimension(180, 108) }
            card.add(JLabel("${pat.name} · ${pat.width}×${pat.height}").apply { foreground = tc.textPrimary; font = Font("Segoe UI", Font.BOLD, 12) }, BorderLayout.NORTH)
            card.add(tilePreview, BorderLayout.CENTER)
            val actions = JPanel(FlowLayout(FlowLayout.CENTER, 4, 2)).apply { isOpaque = false }
            actions.add(FlatButton("Usar", bg = Color(5, 150, 105), borderColor = Color(52, 211, 153), cornerRadius = 5).apply {
                margin = java.awt.Insets(2, 7, 2, 7)
                addActionListener { onSelectPattern(pat, color1Idx, color2Idx); dispose() }
            })
            actions.add(FlatButton("Editar", bg = tc.surface, fg = tc.textPrimary, borderColor = tc.border, cornerRadius = 5).apply {
                margin = java.awt.Insets(2, 6, 2, 6)
                addActionListener {
                    DesktopPatternEditorDialog(this@DesktopPatternLibraryDialog, pat, palette, color1Idx, color2Idx) { updated ->
                        val i = patterns.indexOfFirst { it.id == updated.id }
                        if (i >= 0) patterns[i] = updated else patterns.add(updated)
                        onChanged(); rebuildContainers(); rebuildGrid()
                    }.isVisible = true
                }
            })
            actions.add(FlatButton("BMP", bg = tc.surface, fg = tc.accent, borderColor = tc.border, cornerRadius = 5).apply {
                margin = java.awt.Insets(2, 5, 2, 5)
                toolTipText = "Exportar mosaico 1:1 como BMP"
                addActionListener { exportPatternBmp(pat) }
            })
            if (!pat.id.startsWith("starter_")) {
                actions.add(FlatButton("✕", bg = Color(127, 29, 29), fg = Color.WHITE, borderColor = Color(239, 68, 68), cornerRadius = 5).apply {
                    margin = java.awt.Insets(2, 5, 2, 5)
                    addActionListener { patterns.removeAll { it.id == pat.id }; onChanged(); rebuildContainers(); rebuildGrid() }
                })
            }
            card.add(actions, BorderLayout.SOUTH)
            gridPanel.add(card)
        }
        gridPanel.revalidate(); gridPanel.repaint()
    }

    private fun addCustomContainer() {
        val wSp = JSpinner(SpinnerNumberModel(16, 1, DesktopPatternLimits.MAX_WIDTH, 1))
        val hSp = JSpinner(SpinnerNumberModel(16, 1, DesktopPatternLimits.MAX_HEIGHT, 1))
        val p = JPanel(GridLayout(0, 2, 6, 6)).apply { add(JLabel("Ancho:")); add(wSp); add(JLabel("Alto:")); add(hSp) }
        if (JOptionPane.showConfirmDialog(this, p, "Nuevo contenedor de Pattern", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            val w = wSp.value as Int; val h = hSp.value as Int
            val id = "c_${w}x${h}"
            if (containers.none { it.id == id }) containers.add(DesktopPatternContainer(id, "${w}×${h}", w, h, false))
            selectedContainerId = id
            onChanged(); rebuildContainers(); rebuildGrid()
        }
    }

    private fun createNewPattern() {
        val cont = containers.firstOrNull { it.id == selectedContainerId } ?: return
        val blank = DesktopStitchPattern(
            id = "pat_${System.currentTimeMillis()}", containerId = cont.id,
            name = "Nuevo ${cont.width}×${cont.height}", width = cont.width, height = cont.height,
            cells = ByteArray(cont.width * cont.height), defaultColor1Idx = color1Idx, defaultColor2Idx = color2Idx,
        )
        DesktopPatternEditorDialog(this, blank, palette, color1Idx, color2Idx) { saved ->
            patterns.add(saved); onChanged(); rebuildContainers(); rebuildGrid()
        }.isVisible = true
    }

    private fun importBmpAsPattern() {
        val fc = JFileChooser().apply { fileFilter = FileNameExtensionFilter("Imágenes (*.bmp, *.png, *.jpg)", "bmp", "png", "jpg", "jpeg") }
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return
        val f = fc.selectedFile ?: return
        val dec = DesktopBmpCodec.decodeImageBytes(f.readBytes()) ?: return
        val w = dec.width.coerceIn(1, DesktopPatternLimits.MAX_WIDTH)
        val h = dec.height.coerceIn(1, DesktopPatternLimits.MAX_HEIGHT)
        val resampled = if (w == dec.width && h == dec.height) dec.indices.copyOf()
        else DesktopImageImportProcessor.resampleIndicesNearest(dec.indices, dec.width, dec.height, w, h)
        val cid = "c_${w}x${h}"
        if (containers.none { it.id == cid }) containers.add(DesktopPatternContainer(cid, "${w}×${h}", w, h, false))
        val isLarge = w.toLong() * h.toLong() > 262_144L
        val pat = if (!isLarge) {
            val distinct = resampled.map { it.toInt() and 0xFF }.distinct()
            if (distinct.size <= 2) {
                val c1 = distinct.firstOrNull() ?: 1
                DesktopStitchPattern("pat_${System.currentTimeMillis()}", cid, f.nameWithoutExtension, w, h, ByteArray(w * h) { if ((resampled[it].toInt() and 0xFF) == c1) 1 else 0 }, false, null, c1, distinct.getOrNull(1) ?: 4)
            } else {
                DesktopStitchPattern("pat_${System.currentTimeMillis()}", cid, f.nameWithoutExtension, w, h, resampled, true, null)
            }
        } else {
            DesktopStitchPattern("pat_${System.currentTimeMillis()}", cid, f.nameWithoutExtension, w, h, resampled, true, null)
        }
        patterns.add(pat); selectedContainerId = cid; onChanged(); rebuildContainers(); rebuildGrid()
    }

    private fun exportPatternBmp(pat: DesktopStitchPattern) {
        val fc = JFileChooser().apply { selectedFile = File("${pat.name.replace(' ', '_')}.bmp") }
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return
        var f = fc.selectedFile
        if (!f.name.endsWith(".bmp", ignoreCase = true)) f = File(f.parentFile, f.name + ".bmp")
        val idx = ByteArray(pat.width * pat.height) { i ->
            (pat.sampleColorIndex(i % pat.width, i / pat.width, color1Idx, color2Idx, false) ?: color2Idx).toByte()
        }
        f.writeBytes(DesktopBmpCodec.encode8BitBmp(pat.width, pat.height, idx, palette))
    }

    private fun showColorPopup(invoker: java.awt.Component, onPick: (Int) -> Unit) {
        val popup = JPopupMenu()
        val grid = JPanel(GridLayout(0, 6, 3, 3)).apply { border = BorderFactory.createEmptyBorder(4, 4, 4, 4) }
        for (c in DesktopPalette.ALL_COLORS) {
            grid.add(ColorSwatchButton(c, false, false).apply {
                preferredSize = Dimension(38, 24)
                addActionListener { popup.isVisible = false; onPick(c.idx) }
            })
        }
        popup.add(grid)
        popup.show(invoker, 0, invoker.height)
    }
}

/**
 * Editor interactivo píxel a píxel de Patterns de 2 colores con vista en vivo 4×4 en mosaico,
 * invertir, espejo H/V y desplazamiento cíclico (wrap).
 */
class DesktopPatternEditorDialog(
    owner: JDialog,
    initial: DesktopStitchPattern,
    private val palette: ByteArray,
    private val color1Idx: Int,
    private val color2Idx: Int,
    private val onSave: (DesktopStitchPattern) -> Unit,
) : JDialog(owner, "Editor de Pattern · ${initial.width}×${initial.height}", true) {

    private val pw = initial.width
    private val ph = initial.height
    private val isLargePattern = pw > DesktopPatternLimits.MAX_GRID_EDITOR_DIM || ph > DesktopPatternLimits.MAX_GRID_EDITOR_DIM
    private val cells = if (isLargePattern) ByteArray(0) else initial.cells.copyOf()
    private val nameField = JTextField(initial.name, 18)
    private val largePreview: BufferedImage? = if (isLargePattern) {
        initial.toPreviewBufferedImage(palette, color1Idx, color2Idx, false, maxDim = 512)
    } else null

    private val gridCanvas = object : JPanel() {
        init {
            background = Color(18, 22, 30)
            if (!isLargePattern) {
                cursor = Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR)
                val ma = object : MouseAdapter() {
                    private fun paintAt(e: MouseEvent) {
                        val cellSz = min((width - 20) / max(1, pw), (height - 20) / max(1, ph)).coerceAtLeast(4)
                        val ox = (width - pw * cellSz) / 2; val oy = (height - ph * cellSz) / 2
                        val gx = (e.x - ox) / cellSz; val gy = (e.y - oy) / cellSz
                        if (gx in 0 until pw && gy in 0 until ph) {
                            val v: Byte = if (SwingUtilities.isRightMouseButton(e)) 0 else 1
                            cells[gy * pw + gx] = v
                            repaint(); tilePreview.repaint()
                        }
                    }
                    override fun mousePressed(e: MouseEvent) = paintAt(e)
                    override fun mouseDragged(e: MouseEvent) = paintAt(e)
                }
                addMouseListener(ma); addMouseMotionListener(ma)
            }
        }
        override fun paintComponent(g: Graphics) {
            super.paintComponent(g)
            val g2 = g as Graphics2D
            if (isLargePattern && largePreview != null) {
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR)
                val scale = min((width - 24).toDouble() / max(1, largePreview.width), (height - 24).toDouble() / max(1, largePreview.height))
                val dw = max(1, (largePreview.width * scale).roundToInt())
                val dh = max(1, (largePreview.height * scale).roundToInt())
                g2.drawImage(largePreview, (width - dw) / 2, (height - dh) / 2, dw, dh, null)
                return
            }
            val cellSz = min((width - 20) / max(1, pw), (height - 20) / max(1, ph)).coerceAtLeast(4)
            val ox = (width - pw * cellSz) / 2; val oy = (height - ph * cellSz) / 2
            val c1 = DesktopPalette.colorForIndex(color1Idx).awtColor
            val c2 = DesktopPalette.colorForIndex(color2Idx).awtColor
            for (y in 0 until ph) for (x in 0 until pw) {
                val i = y * pw + x
                g2.color = if (initial.isMultiColor) DesktopPalette.colorForIndex(cells[i].toInt() and 0xFF).awtColor else if (cells[i].toInt() != 0) c1 else c2
                g2.fillRect(ox + x * cellSz, oy + y * cellSz, cellSz, cellSz)
                g2.color = Color(80, 96, 120, 120)
                g2.drawRect(ox + x * cellSz, oy + y * cellSz, cellSz, cellSz)
            }
        }
    }

    private val tilePreview = object : JPanel() {
        override fun paintComponent(g: Graphics) {
            super.paintComponent(g)
            val g2 = g as Graphics2D
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR)
            val tile = if (isLargePattern && largePreview != null) {
                largePreview
            } else {
                initial.copy(cells = cells).toPreviewBufferedImage(palette, color1Idx, color2Idx, false, maxDim = 256)
            }
            val tw = max(16, width / 4); val th = max(16, height / 4)
            var y = 0; while (y < height) { var x = 0; while (x < width) { g2.drawImage(tile, x, y, tw, th, null); x += tw }; y += th }
        }
    }.apply { preferredSize = Dimension(200, 200) }

    init {
        val tc = DesktopThemeManager.colors
        setSize(760, 520)
        setLocationRelativeTo(owner)
        layout = BorderLayout()
        contentPane.background = tc.bg

        val top = JPanel(FlowLayout(FlowLayout.LEFT, 6, 6)).apply {
            background = tc.surface
            add(JLabel("Nombre:").apply { foreground = tc.textPrimary })
            add(nameField)
            if (isLargePattern) {
                add(JLabel("  Vista previa optimizada (>128×128, sin cuadrícula)").apply { foreground = tc.warning })
            } else {
                if (!initial.isMultiColor) {
                    add(FlatButton("Invertir", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
                        addActionListener { for (i in cells.indices) cells[i] = if (cells[i].toInt() == 0) 1 else 0; gridCanvas.repaint(); tilePreview.repaint() }
                    })
                    add(FlatButton("Limpiar", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
                        addActionListener { cells.fill(0); gridCanvas.repaint(); tilePreview.repaint() }
                    })
                }
                add(FlatButton("Esp. H", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
                    addActionListener {
                        for (y in 0 until ph) for (x in 0 until pw / 2) {
                            val a = y * pw + x; val b = y * pw + (pw - 1 - x)
                            val t = cells[a]; cells[a] = cells[b]; cells[b] = t
                        }
                        gridCanvas.repaint(); tilePreview.repaint()
                    }
                })
                add(FlatButton("Esp. V", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
                    addActionListener {
                        for (y in 0 until ph / 2) for (x in 0 until pw) {
                            val a = y * pw + x; val b = (ph - 1 - y) * pw + x
                            val t = cells[a]; cells[a] = cells[b]; cells[b] = t
                        }
                        gridCanvas.repaint(); tilePreview.repaint()
                    }
                })
                fun shift(dx: Int, dy: Int) {
                    val copy = cells.copyOf()
                    for (y in 0 until ph) for (x in 0 until pw) {
                        val sx = ((x - dx) % pw + pw) % pw; val sy = ((y - dy) % ph + ph) % ph
                        cells[y * pw + x] = copy[sy * pw + sx]
                    }
                    gridCanvas.repaint(); tilePreview.repaint()
                }
                add(FlatButton("←", bg = tc.surfaceElevated, fg = tc.textPrimary).apply { addActionListener { shift(-1, 0) } })
                add(FlatButton("→", bg = tc.surfaceElevated, fg = tc.textPrimary).apply { addActionListener { shift(1, 0) } })
                add(FlatButton("↑", bg = tc.surfaceElevated, fg = tc.textPrimary).apply { addActionListener { shift(0, -1) } })
                add(FlatButton("↓", bg = tc.surfaceElevated, fg = tc.textPrimary).apply { addActionListener { shift(0, 1) } })
            }
        }
        add(top, BorderLayout.NORTH)
        add(gridCanvas, BorderLayout.CENTER)
        val right = JPanel(BorderLayout(6, 6)).apply {
            background = tc.surface
            border = BorderFactory.createEmptyBorder(10, 10, 10, 10)
            preferredSize = Dimension(224, 300)
            add(JLabel(if (isLargePattern) "Vista previa mosaico 4×4" else "Vista previa 4×4 (Clic izq = C1 / der = C2)").apply { foreground = tc.textMuted; font = Font("Segoe UI", Font.PLAIN, 10) }, BorderLayout.NORTH)
            add(tilePreview, BorderLayout.CENTER)
        }
        add(right, BorderLayout.EAST)

        val footer = JPanel(FlowLayout(FlowLayout.RIGHT, 8, 8)).apply { background = tc.surface }
        footer.add(FlatButton(dtr("Cancelar"), bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply { addActionListener { dispose() } })
        footer.add(FlatButton("Guardar Pattern", bg = Color(5, 150, 105), borderColor = Color(52, 211, 153)).apply {
            addActionListener {
                val outCells = if (isLargePattern) initial.cells else cells.copyOf()
                onSave(initial.copy(name = nameField.text.trim().ifEmpty { initial.name }, cells = outCells))
                dispose()
            }
        })
        add(footer, BorderLayout.SOUTH)
    }
}
