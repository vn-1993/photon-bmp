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
import javax.swing.BorderFactory
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.JCheckBox
import javax.swing.JComboBox
import javax.swing.JDialog
import javax.swing.JLabel
import javax.swing.JMenuItem
import javax.swing.JPanel
import javax.swing.JPopupMenu
import javax.swing.JScrollPane
import javax.swing.JSpinner
import javax.swing.JTabbedPane
import javax.swing.JTable
import javax.swing.SpinnerNumberModel
import javax.swing.SwingUtilities
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

interface DesktopDockCallbacks {
    val canvasW: Int
    val canvasH: Int
    val baseIdx: ByteArray
    val palette: ByteArray
    val backingImage: java.awt.image.BufferedImage
    val objects: List<DesktopVectorObject>
    val selectedIds: Set<Int>
    val paletteMode: DesktopPaletteMode
    val activeColorIdx: Int
    val secondaryColorIdx: Int
    val protectedColors: Set<Int>
    fun getViewportCenterAndSize(): DoubleArray

    fun onTogglePaletteMode()
    fun onPickPrimaryColor(idx: Int)
    fun onPickSecondaryColor(idx: Int)
    fun onSwapColors()
    fun onToggleProtectColor(idx: Int)
    fun onProtectAllOthers(keepIdx: Int)
    fun onProtectUsedColors()
    fun onClearProtections()
    fun onContourColor(idx: Int)
    fun onReplaceColorWithActive(targetIdx: Int)

    fun onSelectObject(id: Int, ctrl: Boolean)
    fun onToggleObjectVisible(id: Int)
    fun onToggleObjectLocked(id: Int)
    fun onMoveObjectZ(id: Int, delta: Int)
    fun onDeleteObject(id: Int)
    fun onGroupSelected()
    fun onUngroupSelected()
    fun onDuplicateSelected()
    fun onFlattenSelected()
    fun onFlattenAll()

    fun onUpdateSelectedBox(x: Float, y: Float, w: Float, h: Float, rotDeg: Float, strokeW: Int, filled: Boolean)
    fun onTransformSelected(action: String)
    fun onSaveOverlayAsPattern(obj: DesktopImageOverlayObj)
    fun onNavigateMinimap(imgX: Double, imgY: Double)
}

/**
 * Panel lateral derecho con 3 pestañas estilo Photoshop/Corel:
 * **Colores** (TOP2/EVO + filtro usados + dual color + clic derecho),
 * **Capas** (objetos vectoriales + base BMP + Z-order/agrupar/aplanar),
 * **Inspector** (Minimapa navegador + propiedades exactas + estadísticas textiles).
 */
class DesktopRightDockPanel(private val cb: DesktopDockCallbacks) : JTabbedPane() {

    private var onlyUsedInCanvas = false
    private var usedColorsCache: Set<Int> = emptySet()

    private val modeBtn = FlatButton("TOP2 (21)", bg = Color(2, 132, 199), borderColor = Color(56, 189, 248))
    private val dualColor = DualColorPreview(3, 4) { cb.onSwapColors() }
    private val activeColorText = JLabel("#3 Rojo")
    private val swatchesPanel = JPanel()
    private val clearProtBtn = FlatButton("Quitar protecciones", bg = Color(127, 29, 29), fg = Color(254, 202, 202), borderColor = Color(239, 68, 68))

    private val layersListPanel = JPanel().apply { layout = BoxLayout(this, BoxLayout.Y_AXIS) }
    private val baseLayerInfo = JLabel("Base BMP 8-bit")
    private val inspectorBody = JPanel().apply { layout = BoxLayout(this, BoxLayout.Y_AXIS) }
    private val minimapPanel = MinimapPanel()

    init {
        preferredSize = Dimension(246, 620)
        minimumSize = Dimension(210, 400)
        addTab(dtr("Colores"), buildColorsTab())
        addTab(dtr("Capas"), buildLayersTab())
        addTab(dtr("Inspector"), buildInspectorTab())
    }

    fun refreshAll() {
        val tc = DesktopThemeManager.colors
        setTitleAt(0, dtr("Colores"))
        setTitleAt(1, "${dtr("Capas")} (${cb.objects.size})")
        setTitleAt(2, dtr("Inspector"))
        background = tc.surface
        recomputeUsedColors()
        rebuildColors()
        rebuildLayers()
        rebuildInspector()
        minimapPanel.repaint()
    }

    fun refreshMinimapOnly() {
        minimapPanel.repaint()
    }

    fun recomputeUsedColors() {
        val buf = cb.baseIdx
        val seen = BooleanArray(256)
        val step = max(1, buf.size / 120_000)
        var i = 0
        while (i < buf.size) { seen[buf[i].toInt() and 0xFF] = true; i += step }
        for (o in cb.objects) seen[o.colorIdx and 0xFF] = true
        usedColorsCache = (0 until 256).filter { seen[it] }.toSet()
    }

    private fun buildColorsTab(): JPanel {
        val tc = DesktopThemeManager.colors
        val panel = JPanel(BorderLayout(4, 6)).apply {
            background = tc.surface
            border = BorderFactory.createEmptyBorder(8, 8, 8, 8)
        }
        val top = JPanel().apply { layout = BoxLayout(this, BoxLayout.Y_AXIS); isOpaque = false }
        modeBtn.maximumSize = Dimension(228, 30); modeBtn.alignmentX = LEFT_ALIGNMENT
        modeBtn.addActionListener { cb.onTogglePaletteMode(); refreshAll() }
        top.add(modeBtn)
        top.add(Box.createVerticalStrut(6))

        val dualRow = JPanel(FlowLayout(FlowLayout.LEFT, 8, 0)).apply { isOpaque = false; alignmentX = LEFT_ALIGNMENT }
        dualRow.add(dualColor)
        activeColorText.foreground = tc.textPrimary
        activeColorText.font = Font("Segoe UI", Font.BOLD, 12)
        dualRow.add(activeColorText)
        top.add(dualRow)

        val onlyUsedChk = JCheckBox(dtr("Solo en lienzo"), onlyUsedInCanvas).apply {
            isOpaque = false; foreground = tc.textMuted; font = Font("Segoe UI", Font.PLAIN, 11); alignmentX = LEFT_ALIGNMENT
            addActionListener { onlyUsedInCanvas = isSelected; rebuildColors() }
        }
        top.add(onlyUsedChk)
        top.add(JLabel("Izq=C1 · Shift=C2 · Der=Menú").apply { foreground = tc.warning; font = Font("Segoe UI", Font.PLAIN, 10); alignmentX = LEFT_ALIGNMENT })
        panel.add(top, BorderLayout.NORTH)

        swatchesPanel.background = tc.surface
        panel.add(JScrollPane(swatchesPanel).apply { border = null; viewport.background = tc.surface; verticalScrollBar.unitIncrement = 14 }, BorderLayout.CENTER)

        val bottom = JPanel(GridLayout(2, 1, 4, 4)).apply { isOpaque = false }
        val protUsedBtn = FlatButton(dtr("Proteger usados"), bg = tc.surfaceElevated, fg = tc.warning, borderColor = tc.warning).apply {
            addActionListener { cb.onProtectUsedColors(); refreshAll() }
        }
        clearProtBtn.addActionListener { cb.onClearProtections(); refreshAll() }
        bottom.add(protUsedBtn); bottom.add(clearProtBtn)
        panel.add(bottom, BorderLayout.SOUTH)
        return panel
    }

    private fun rebuildColors() {
        val tc = DesktopThemeManager.colors
        val mode = cb.paletteMode
        modeBtn.text = if (mode == DesktopPaletteMode.TOP2) "TOP2 (21)" else "EVO (57)"
        modeBtn.fillColor = if (mode == DesktopPaletteMode.TOP2) Color(2, 132, 199) else Color(124, 58, 237)
        val c1 = cb.activeColorIdx; val c2 = cb.secondaryColorIdx
        dualColor.updateColors(c1, c2)
        val pc1 = DesktopPalette.colorForIndex(c1)
        activeColorText.text = "#${pc1.idx} ${pc1.name}"
        activeColorText.foreground = tc.textPrimary
        val prot = cb.protectedColors
        clearProtBtn.text = "${dtr("Quitar protecciones")} (${prot.size})"

        swatchesPanel.removeAll()
        swatchesPanel.background = tc.surface
        val baseList = if (mode == DesktopPaletteMode.TOP2) DesktopPalette.TOP2_COLORS else DesktopPalette.ALL_COLORS
        val shown = if (onlyUsedInCanvas) baseList.filter { it.idx in usedColorsCache } else baseList
        swatchesPanel.layout = GridLayout(0, 3, 4, 4)
        for (pc in shown) {
            val btn = ColorSwatchButton(pc, pc.idx == c1, pc.idx in prot, pc.idx in usedColorsCache).apply {
                preferredSize = Dimension(62, 30)
                addMouseListener(object : MouseAdapter() {
                    override fun mousePressed(e: MouseEvent) {
                        if (SwingUtilities.isRightMouseButton(e)) showSwatchPopup(this@apply, pc.idx)
                        else if (e.isShiftDown) cb.onPickSecondaryColor(pc.idx)
                        else cb.onPickPrimaryColor(pc.idx)
                    }
                })
            }
            swatchesPanel.add(btn)
        }
        swatchesPanel.revalidate(); swatchesPanel.repaint()
    }

    private fun showSwatchPopup(invoker: java.awt.Component, idx: Int) {
        val c = DesktopPalette.colorForIndex(idx)
        val prot = idx in cb.protectedColors
        val menu = JPopupMenu()
        menu.add(JMenuItem("#${c.idx} ${c.name}").apply { isEnabled = false })
        menu.addSeparator()
        menu.add(JMenuItem("Usar como Color Principal (1)").apply { addActionListener { cb.onPickPrimaryColor(idx) } })
        menu.add(JMenuItem("Usar como Color Secundario (2)").apply { addActionListener { cb.onPickSecondaryColor(idx) } })
        menu.addSeparator()
        menu.add(JMenuItem(if (prot) "Desproteger este color" else "Proteger este color [P]").apply { addActionListener { cb.onToggleProtectColor(idx) } })
        menu.add(JMenuItem("Proteger todos los demás").apply { addActionListener { cb.onProtectAllOthers(idx) } })
        menu.addSeparator()
        menu.add(JMenuItem("Contorno de este color…").apply { addActionListener { cb.onContourColor(idx) } })
        menu.add(JMenuItem("Reemplazar todo por #${cb.activeColorIdx}").apply { addActionListener { cb.onReplaceColorWithActive(idx) } })
        menu.show(invoker, 0, invoker.height)
    }

    private fun buildLayersTab(): JPanel {
        val tc = DesktopThemeManager.colors
        val panel = JPanel(BorderLayout(4, 6)).apply {
            background = tc.surface
            border = BorderFactory.createEmptyBorder(8, 8, 8, 8)
        }
        val actions = JPanel(GridLayout(2, 3, 3, 3)).apply { isOpaque = false }
        fun actBtn(lbl: String, fn: () -> Unit) = FlatButton(lbl, bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border, cornerRadius = 5).apply {
            font = Font("Segoe UI", Font.BOLD, 10); margin = java.awt.Insets(3, 4, 3, 4)
            addActionListener { fn() }
        }
        actions.add(actBtn(dtr("Agrupar")) { cb.onGroupSelected() })
        actions.add(actBtn(dtr("Desagrupar")) { cb.onUngroupSelected() })
        actions.add(actBtn(dtr("Duplicar")) { cb.onDuplicateSelected() })
        actions.add(actBtn(dtr("Aplanar sel.")) { cb.onFlattenSelected() })
        actions.add(actBtn(dtr("Aplanar todo")) { cb.onFlattenAll() })
        panel.add(actions, BorderLayout.NORTH)

        layersListPanel.background = tc.bg
        panel.add(JScrollPane(layersListPanel).apply { border = BorderFactory.createLineBorder(tc.border); viewport.background = tc.bg }, BorderLayout.CENTER)

        val baseCard = JPanel(BorderLayout(6, 0)).apply {
            background = tc.surfaceElevated
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(tc.accent, 1),
                BorderFactory.createEmptyBorder(6, 8, 6, 8),
            )
            baseLayerInfo.foreground = tc.textPrimary; baseLayerInfo.font = Font("Segoe UI", Font.BOLD, 11)
            add(baseLayerInfo, BorderLayout.CENTER)
        }
        panel.add(baseCard, BorderLayout.SOUTH)
        return panel
    }

    private fun rebuildLayers() {
        val tc = DesktopThemeManager.colors
        val objs = cb.objects
        val sel = cb.selectedIds
        baseLayerInfo.text = "Base BMP 8-bit · ${cb.canvasW}×${cb.canvasH} (${usedColorsCache.size} col.)"
        layersListPanel.removeAll()
        layersListPanel.background = tc.bg
        if (objs.isEmpty()) {
            layersListPanel.add(JLabel("  Sin objetos flotantes").apply { foreground = tc.textMuted; font = Font("Segoe UI", Font.PLAIN, 11) })
        } else {
            for (o in objs.asReversed()) {
                val selected = o.id in sel
                val card = JPanel(BorderLayout(4, 2)).apply {
                    background = if (selected) tc.accentBg else tc.surfaceElevated
                    border = BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(if (selected) tc.accent else tc.border, 1),
                        BorderFactory.createEmptyBorder(4, 6, 4, 6),
                    )
                    maximumSize = Dimension(230, 48)
                    alignmentX = LEFT_ALIGNMENT
                    cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                    addMouseListener(object : MouseAdapter() {
                        override fun mouseClicked(e: MouseEvent) { cb.onSelectObject(o.id, e.isControlDown) }
                    })
                }
                val dot = JPanel().apply { background = DesktopPalette.colorForIndex(o.colorIdx).awtColor; preferredSize = Dimension(12, 12); border = BorderFactory.createLineBorder(Color.WHITE, 1) }
                val (nw, nh) = DesktopVectorGeometry.computeNeedlesAndCourses(o)
                val title = JLabel("${o.displayName} (${nw}×${nh})${if (o.groupId != null) " [G]" else ""}").apply {
                    foreground = if (selected) Color.WHITE else tc.textPrimary; font = Font("Segoe UI", Font.BOLD, 11)
                }
                val left = JPanel(FlowLayout(FlowLayout.LEFT, 4, 0)).apply { isOpaque = false; add(dot); add(title) }
                val btns = JPanel(FlowLayout(FlowLayout.RIGHT, 2, 0)).apply { isOpaque = false }
                fun mini(icon: DesktopActionIcon, tip: String, fn: () -> Unit) = FlatButton("", DesktopIcons.action(icon, 12, Color.WHITE), bg = tc.surface, borderColor = null, cornerRadius = 4).apply {
                    margin = java.awt.Insets(1, 2, 1, 2); preferredSize = Dimension(20, 20); toolTipText = tip
                    addActionListener { fn() }
                }
                btns.add(mini(if (o.hidden) DesktopActionIcon.EYE_OFF else DesktopActionIcon.EYE_ON, "Mostrar/Ocultar") { cb.onToggleObjectVisible(o.id) })
                btns.add(mini(if (o.locked) DesktopActionIcon.LOCK_ON else DesktopActionIcon.LOCK_OFF, "Bloquear") { cb.onToggleObjectLocked(o.id) })
                btns.add(mini(DesktopActionIcon.TRASH, "Eliminar") { cb.onDeleteObject(o.id) })
                val miniOrder = JPanel(FlowLayout(FlowLayout.LEFT, 2, 0)).apply { isOpaque = false }
                miniOrder.add(FlatButton("▲", bg = tc.surface, fg = tc.textPrimary, borderColor = null, cornerRadius = 3).apply {
                    margin = java.awt.Insets(0, 4, 0, 4); font = Font("Segoe UI", Font.PLAIN, 9); addActionListener { cb.onMoveObjectZ(o.id, 1) }
                })
                miniOrder.add(FlatButton("▼", bg = tc.surface, fg = tc.textPrimary, borderColor = null, cornerRadius = 3).apply {
                    margin = java.awt.Insets(0, 4, 0, 4); font = Font("Segoe UI", Font.PLAIN, 9); addActionListener { cb.onMoveObjectZ(o.id, -1) }
                })
                val topRow = JPanel(BorderLayout()).apply { isOpaque = false; add(left, BorderLayout.CENTER); add(btns, BorderLayout.EAST) }
                card.add(topRow, BorderLayout.NORTH); card.add(miniOrder, BorderLayout.SOUTH)
                layersListPanel.add(card); layersListPanel.add(Box.createVerticalStrut(3))
            }
        }
        layersListPanel.revalidate(); layersListPanel.repaint()
    }

    private fun buildInspectorTab(): JPanel {
        val tc = DesktopThemeManager.colors
        val panel = JPanel(BorderLayout(4, 8)).apply {
            background = tc.surface
            border = BorderFactory.createEmptyBorder(8, 8, 8, 8)
        }
        minimapPanel.preferredSize = Dimension(224, 150)
        panel.add(minimapPanel, BorderLayout.NORTH)
        inspectorBody.background = tc.surface
        panel.add(JScrollPane(inspectorBody).apply { border = null; viewport.background = tc.surface }, BorderLayout.CENTER)
        return panel
    }

    private fun rebuildInspector() {
        val tc = DesktopThemeManager.colors
        inspectorBody.removeAll()
        inspectorBody.background = tc.surface
        val sel = cb.objects.firstOrNull { it.id in cb.selectedIds }
        if (sel is DesktopBoxVectorObject && cb.selectedIds.size == 1) {
            inspectorBody.add(JLabel("OBJETO: ${sel.displayName}").apply { foreground = tc.accent; font = Font("Segoe UI", Font.BOLD, 12); alignmentX = LEFT_ALIGNMENT })
            inspectorBody.add(Box.createVerticalStrut(6))
            val xSp = JSpinner(SpinnerNumberModel(sel.x.roundToInt(), -9999, 9999, 1))
            val ySp = JSpinner(SpinnerNumberModel(sel.y.roundToInt(), -9999, 9999, 1))
            val wSp = JSpinner(SpinnerNumberModel(sel.w.roundToInt().coerceAtLeast(1), 1, 9999, 1))
            val hSp = JSpinner(SpinnerNumberModel(sel.h.roundToInt().coerceAtLeast(1), 1, 9999, 1))
            val rSp = JSpinner(SpinnerNumberModel(Math.toDegrees(sel.rot.toDouble()).roundToInt(), -360, 360, 1))
            val swSp = JSpinner(SpinnerNumberModel(sel.strokeWidth.coerceIn(1, 60), 1, 60, 1))
            val fillInit = when (sel) { is DesktopRectObj -> sel.filled; is DesktopEllipseObj -> sel.filled; is DesktopTriangleObj -> sel.filled; is DesktopVectorPathObj -> sel.filled; else -> false }
            val fillChk = JCheckBox(dtr("Relleno"), fillInit).apply { isOpaque = false; foreground = tc.textPrimary }

            val push = {
                cb.onUpdateSelectedBox(
                    (xSp.value as Int).toFloat(), (ySp.value as Int).toFloat(),
                    (wSp.value as Int).toFloat(), (hSp.value as Int).toFloat(),
                    (rSp.value as Int).toFloat(), swSp.value as Int, fillChk.isSelected,
                )
            }
            val grid = JPanel(GridLayout(0, 2, 4, 4)).apply { isOpaque = false; alignmentX = LEFT_ALIGNMENT; maximumSize = Dimension(224, 180) }
            grid.add(JLabel("X:").apply { foreground = tc.textMuted }); grid.add(xSp)
            grid.add(JLabel("Y:").apply { foreground = tc.textMuted }); grid.add(ySp)
            grid.add(JLabel("Ancho:").apply { foreground = tc.textMuted }); grid.add(wSp)
            grid.add(JLabel("Alto:").apply { foreground = tc.textMuted }); grid.add(hSp)
            grid.add(JLabel("Rot (°):").apply { foreground = tc.textMuted }); grid.add(rSp)
            grid.add(JLabel("Grosor:").apply { foreground = tc.textMuted }); grid.add(swSp)
            inspectorBody.add(grid)
            inspectorBody.add(fillChk)
            inspectorBody.add(FlatButton("Aplicar medidas", bg = tc.accentBg, borderColor = tc.accent).apply {
                alignmentX = LEFT_ALIGNMENT; maximumSize = Dimension(224, 28)
                addActionListener { push() }
            })
            inspectorBody.add(Box.createVerticalStrut(6))
            val quick = JPanel(GridLayout(1, 3, 4, 4)).apply { isOpaque = false; alignmentX = LEFT_ALIGNMENT; maximumSize = Dimension(224, 28) }
            quick.add(FlatButton("Esp H", bg = tc.surfaceElevated, fg = tc.textPrimary, cornerRadius = 5).apply { margin = java.awt.Insets(2, 2, 2, 2); addActionListener { cb.onTransformSelected("flip_h") } })
            quick.add(FlatButton("Esp V", bg = tc.surfaceElevated, fg = tc.textPrimary, cornerRadius = 5).apply { margin = java.awt.Insets(2, 2, 2, 2); addActionListener { cb.onTransformSelected("flip_v") } })
            quick.add(FlatButton("90°", bg = tc.surfaceElevated, fg = tc.textPrimary, cornerRadius = 5).apply { margin = java.awt.Insets(2, 2, 2, 2); addActionListener { cb.onTransformSelected("rotate_90") } })
            inspectorBody.add(quick)
            if (sel is DesktopImageOverlayObj) {
                inspectorBody.add(Box.createVerticalStrut(6))
                inspectorBody.add(FlatButton("Guardar como Pattern", bg = Color(124, 58, 237), borderColor = Color(196, 181, 253)).apply {
                    alignmentX = LEFT_ALIGNMENT; maximumSize = Dimension(224, 28)
                    addActionListener { cb.onSaveOverlayAsPattern(sel) }
                })
            }
        } else {
            val stats = DesktopCropEngine.analyzeCourseColors(cb.baseIdx, cb.canvasW, cb.canvasH)
            val rawBytes = cb.canvasW.toLong() * cb.canvasH.toLong() + 1078L
            inspectorBody.add(JLabel("ESTADÍSTICAS TEXTILES").apply { foreground = tc.accent; font = Font("Segoe UI", Font.BOLD, 12); alignmentX = LEFT_ALIGNMENT })
            inspectorBody.add(Box.createVerticalStrut(8))
            fun stat(k: String, v: String) {
                inspectorBody.add(JLabel("$k: $v").apply { foreground = tc.textPrimary; font = Font("Segoe UI", Font.PLAIN, 12); alignmentX = LEFT_ALIGNMENT })
                inspectorBody.add(Box.createVerticalStrut(4))
            }
            stat("Agujas (Ancho)", "${cb.canvasW} px")
            stat("Pasadas (Alto)", "${cb.canvasH} px")
            stat("Colores únicos", "${stats.uniqueColors}")
            stat("Máx. col./pasada", "${stats.maxPerRow}")
            stat("Pasada cargada", "Y = ${stats.busiestRowY}")
            stat("BMP 8-bit raw", DesktopGitHubLibrary.formatSize(rawBytes))
        }
        inspectorBody.revalidate(); inspectorBody.repaint()
    }

    private inner class MinimapPanel : JPanel() {
        init {
            background = Color(14, 18, 26)
            border = BorderFactory.createLineBorder(DesktopThemeManager.colors.border, 1)
            cursor = Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR)
            val ma = object : MouseAdapter() {
                private fun jump(e: MouseEvent) {
                    val cw = cb.canvasW; val ch = cb.canvasH
                    val s = min((width - 8.0) / max(1, cw), (height - 8.0) / max(1, ch))
                    val ox = (width - cw * s) / 2.0; val oy = (height - ch * s) / 2.0
                    cb.onNavigateMinimap(((e.x - ox) / s).coerceIn(0.0, cw.toDouble()), ((e.y - oy) / s).coerceIn(0.0, ch.toDouble()))
                }
                override fun mousePressed(e: MouseEvent) = jump(e)
                override fun mouseDragged(e: MouseEvent) = jump(e)
            }
            addMouseListener(ma); addMouseMotionListener(ma)
        }
        override fun paintComponent(g: Graphics) {
            super.paintComponent(g)
            val g2 = g as Graphics2D
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR)
            val cw = cb.canvasW; val ch = cb.canvasH
            val s = min((width - 8.0) / max(1, cw), (height - 8.0) / max(1, ch))
            val dw = (cw * s).roundToInt(); val dh = (ch * s).roundToInt()
            val ox = (width - dw) / 2; val oy = (height - dh) / 2
            g2.drawImage(cb.backingImage, ox, oy, dw, dh, null)

            // Rectángulo viewport actual
            val vp = cb.getViewportCenterAndSize() // [cxImg, cyImg, visWImg, visHImg]
            val rx = (ox + (vp[0] - vp[2] / 2.0) * s).roundToInt()
            val ry = (oy + (vp[1] - vp[3] / 2.0) * s).roundToInt()
            val rw = max(4, (vp[2] * s).roundToInt())
            val rh = max(4, (vp[3] * s).roundToInt())
            g2.color = Color(56, 189, 248)
            g2.drawRect(rx, ry, rw, rh)
        }
    }
}

/** Diálogo con la lista completa de atajos de teclado para Windows PC. */
class DesktopShortcutsDialog(owner: Frame) : JDialog(owner, dtr("Atajos de teclado"), true) {
    init {
        val tc = DesktopThemeManager.colors
        setSize(520, 500)
        setLocationRelativeTo(owner)
        layout = BorderLayout()
        contentPane.background = tc.bg

        val rows = arrayOf(
            arrayOf("V", "Seleccionar / Mover objetos"),
            arrayOf("M", "Selección de Área rectangular"),
            arrayOf("H / Espacio", "Mover vista (Pan)"),
            arrayOf("B / L / C", "Lápiz / Línea / Curva"),
            arrayOf("R / E / T", "Rectángulo / Elipse / Triángulo"),
            arrayOf("G / K", "Relleno de Área / Reemplazar Color"),
            arrayOf("I / O / P", "Gotero / Contorno / Patterns"),
            arrayOf("F", "Alternar relleno / solo borde"),
            arrayOf("[ / ]", "Reducir / Aumentar grosor ±1 px"),
            arrayOf("+ / -", "Acercar / Alejar zoom"),
            arrayOf("Ctrl+0 / Ctrl+1", "Ajustar a pantalla / Zoom 100%"),
            arrayOf("Ctrl+Z / Ctrl+Y", "Deshacer / Rehacer"),
            arrayOf("Ctrl+N / O / S", "Nuevo / Abrir / Guardar rápido"),
            arrayOf("Ctrl+Shift+S", "Guardar como…"),
            arrayOf("Ctrl+C / X / V", "Copiar / Cortar / Pegar"),
            arrayOf("Ctrl+D", "Duplicar selección"),
            arrayOf("Ctrl+G / Shift+G", "Agrupar / Desagrupar"),
            arrayOf("Ctrl+E", "Aplanar objetos al lienzo base"),
            arrayOf("Ctrl+A", "Seleccionar todo el lienzo"),
            arrayOf("Flechas (+Shift)", "Mover selección ±1 px (±10 px)"),
            arrayOf("Delete / Esc", "Eliminar selección / Cancelar"),
        )
        val table = JTable(rows, arrayOf("Atajo", "Acción")).apply {
            isEnabled = false
            rowHeight = 24
            background = tc.surface
            foreground = tc.textPrimary
            gridColor = tc.border
        }
        add(JScrollPane(table).apply { border = null }, BorderLayout.CENTER)
        val footer = JPanel(FlowLayout(FlowLayout.RIGHT)).apply {
            background = tc.surface
            add(FlatButton(dtr("Cerrar"), bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply { addActionListener { dispose() } })
        }
        add(footer, BorderLayout.SOUTH)
    }
}

/** Diálogo para redimensionar todo el lienzo BMP 8-bit sin anti-aliasing (Nearest-Neighbor). */
class DesktopResizeCanvasDialog(
    owner: Frame,
    curW: Int,
    curH: Int,
    private val onApply: (newW: Int, newH: Int) -> Unit,
) : JDialog(owner, dtr("Redimensionar lienzo…"), true) {
    init {
        val tc = DesktopThemeManager.colors
        setSize(390, 240)
        isResizable = false
        setLocationRelativeTo(owner)
        layout = BorderLayout()
        contentPane.background = tc.bg

        val wSp = JSpinner(SpinnerNumberModel(curW, 16, 8192, 1))
        val hSp = JSpinner(SpinnerNumberModel(curH, 16, 16384, 1))
        val aspect = curW.toDouble() / max(1, curH).toDouble()
        var syncing = false
        val keepChk = JCheckBox("Mantener proporción", true).apply { isOpaque = false; foreground = tc.textPrimary }
        wSp.addChangeListener {
            if (syncing || !keepChk.isSelected) return@addChangeListener
            syncing = true; hSp.value = max(16, ((wSp.value as Int) / aspect).roundToInt()).coerceIn(16, 16384); syncing = false
        }
        hSp.addChangeListener {
            if (syncing || !keepChk.isSelected) return@addChangeListener
            syncing = true; wSp.value = max(16, ((hSp.value as Int) * aspect).roundToInt()).coerceIn(16, 8192); syncing = false
        }
        val presets = JComboBox(arrayOf("Mantener actual", "1440×4360 (Santoni)", "1440×5040", "1440×6360", "720×1200", "288×360")).apply {
            addActionListener {
                val d = when (selectedIndex) {
                    1 -> 1440 to 4360; 2 -> 1440 to 5040; 3 -> 1440 to 6360; 4 -> 720 to 1200; 5 -> 288 to 360; else -> null
                }
                if (d != null) { syncing = true; wSp.value = d.first; hSp.value = d.second; syncing = false }
            }
        }
        val body = JPanel(GridLayout(0, 2, 8, 8)).apply {
            background = tc.bg; border = BorderFactory.createEmptyBorder(16, 18, 10, 18)
            add(JLabel("Preset Santoni:").apply { foreground = tc.textMuted }); add(presets)
            add(JLabel("Ancho (agujas):").apply { foreground = tc.textMuted }); add(wSp)
            add(JLabel("Alto (pasadas):").apply { foreground = tc.textMuted }); add(hSp)
            add(keepChk); add(JLabel("0-AA exacto").apply { foreground = tc.accent })
        }
        add(body, BorderLayout.CENTER)
        val footer = JPanel(FlowLayout(FlowLayout.RIGHT, 8, 8)).apply {
            background = tc.surface
            add(FlatButton(dtr("Cancelar"), bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply { addActionListener { dispose() } })
            add(FlatButton(dtr("Aplicar"), bg = tc.accentBg, borderColor = tc.accent).apply {
                addActionListener { onApply(wSp.value as Int, hSp.value as Int); dispose() }
            })
        }
        add(footer, BorderLayout.SOUTH)
    }
}
