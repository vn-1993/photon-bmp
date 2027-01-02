package dev.frijol.photonbmp.desktop

import java.awt.BasicStroke
import java.awt.Color
import java.awt.Cursor
import java.awt.Font
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.Rectangle
import java.awt.RenderingHints
import java.awt.TexturePaint
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.awt.geom.AffineTransform
import java.awt.geom.Ellipse2D
import java.awt.geom.Line2D
import java.awt.geom.Path2D
import java.awt.geom.QuadCurve2D
import java.awt.geom.Rectangle2D
import java.awt.image.BufferedImage
import javax.swing.JMenuItem
import javax.swing.JPanel
import javax.swing.JPopupMenu
import javax.swing.SwingUtilities
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.sin

interface DesktopCanvasHost {
    val canvasW: Int
    val canvasH: Int
    val baseIdx: ByteArray
    val backingImage: BufferedImage
    val palette: ByteArray
    val objects: List<DesktopVectorObject>
    val selectedIds: Set<Int>
    val areaSelection: DesktopAreaSelectionRect?
    val activeTool: DesktopTool
    val activeColorIdx: Int
    val strokeWidth: Int
    val filled: Boolean
    val snapAngle: Boolean
    val mirrorMode: DesktopMirrorMode
    val showRulers: Boolean
    val showGuides: Boolean
    val showPixelGrid: Boolean
    val loupeEnabled: Boolean
    val activePatternFill: DesktopPatternFillSpec?
    val protectedColors: Set<Int>
    val spaceHeld: Boolean
    val pickingAreaBgColor: Boolean
    val pickingDoubleMirrorColor: Boolean
    val doubleMirrorSides: DesktopDoubleMirrorSides
    val doubleMirrorYRange: Pair<Int, Int>?

    fun nextObjectId(): Int
    fun sampleCompositeIndex(ix: Int, iy: Int): Int
    fun onEyedropperPick(idx: Int)
    fun onPickAreaBgColor(idx: Int?)
    fun onPickDoubleMirrorColor(idx: Int)
    fun onContourPick(idx: Int)
    fun onObjectsCreated(created: List<DesktopVectorObject>, selectIds: Set<Int>, label: String)
    fun onObjectsReplaced(updated: List<DesktopVectorObject>, label: String, recordHistory: Boolean = true)
    fun onSelectionChanged(ids: Set<Int>)
    fun onAreaSelectionChanged(rect: DesktopAreaSelectionRect?)
    fun onExtractAreaToOverlay(rect: DesktopAreaSelectionRect, cutOriginal: Boolean, dx: Int, dy: Int)
    fun onFloodFill(ix: Int, iy: Int, global: Boolean)
    fun onCursorMoved(ix: Int, iy: Int, zoom: Double, dimHud: String?)
    fun onViewportChanged()
    fun onContextAction(action: String, targetColorIdx: Int?)
}

/**
 * Lienzo profesional CAD para Windows Desktop:
 * - Reglas graduadas (Agujas X / Pasadas Y) con marcador vivo del cursor.
 * - Renderizado vectorial multicapa (8 tipos + TexturePaint de patterns + Even-Odd Bézier + caché de overlays).
 * - Manijas interactivas de escala, rotación, extremos y punto de control de curva con snap verde.
 * - Lupa flotante 6× cerca del cursor al dibujar / usar gotero.
 * - Zoom 5%–8000% hacia el cursor, paneo con botón medio o Espacio, menú contextual completo.
 */
class DesktopCanvasPanel(private val host: DesktopCanvasHost) : JPanel() {

    var zoom: Double = 0.25
        private set
    var panX: Double = 24.0
        private set
    var panY: Double = 24.0
        private set

    private val rulerSize = 24
    private var panning = false
    private var panStart = 0 to 0
    private var cursorScreen = -1 to -1
    private var cursorImg = 0 to 0
    private var isDraggingTool = false

    private var draftObj: DesktopVectorObject? = null
    private var draftAreaRect: DesktopAreaSelectionRect? = null
    private var marqueeRect: DesktopRectFBounds? = null
    private var dragStartImg = DesktopVec2(0f, 0f)
    private var dragLastImg = DesktopVec2(0f, 0f)
    private var freehandPts = ArrayList<DesktopVec2>()
    private var dragHandle: Pair<Int, String>? = null
    private var dragOrigObj: DesktopVectorObject? = null
    private var dragOrigObjects: Map<Int, DesktopVectorObject>? = null
    private var snapPreviewPt: DesktopVec2? = null
    private var dimHudText: String? = null
    private var dragMovedArea = false
    private var dragAreaFrameMove = false
    private var dragAreaResizeHandle: String? = null
    private var dragOrigArea: DesktopAreaSelectionRect? = null

    private val overlayCache = LinkedHashMap<String, BufferedImage>()
    private val patternTileCache = object : LinkedHashMap<String, BufferedImage>(24, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, BufferedImage>?): Boolean = size > 16
    }

    init {
        isFocusable = true
        background = DesktopThemeManager.effectiveCanvasBg
        addMouseWheelListener { e ->
            val factor = if (e.wheelRotation < 0) 1.25 else 1.0 / 1.25
            val oldZoom = zoom
            val newZoom = (zoom * factor).coerceIn(0.05, 80.0)
            val off = if (host.showRulers) rulerSize else 0
            val lx = e.x - off; val ly = e.y - off
            panX = lx - (lx - panX) * (newZoom / oldZoom)
            panY = ly - (ly - panY) * (newZoom / oldZoom)
            zoom = newZoom
            host.onViewportChanged()
            host.onCursorMoved(cursorImg.first, cursorImg.second, zoom, dimHudText)
            repaint()
        }

        val ma = object : MouseAdapter() {
            override fun mousePressed(e: MouseEvent) {
                requestFocusInWindow()
                cursorScreen = e.x to e.y
                if (SwingUtilities.isRightMouseButton(e)) {
                    val (ix, iy) = screenToImg(e.x, e.y)
                    val ci = if (ix in 0 until host.canvasW && iy in 0 until host.canvasH) host.sampleCompositeIndex(ix, iy) else null
                    showContextMenu(e.x, e.y, ci)
                    return
                }
                if (SwingUtilities.isMiddleMouseButton(e) || host.spaceHeld || host.activeTool == DesktopTool.PAN) {
                    panning = true; panStart = e.x to e.y
                    cursor = Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR)
                    return
                }
                val (ix, iy) = screenToImg(e.x, e.y)
                val imgPt = DesktopVec2(ix.toFloat(), iy.toFloat())
                cursorImg = ix to iy
                dragStartImg = imgPt; dragLastImg = imgPt
                isDraggingTool = true

                if (host.pickingAreaBgColor) {
                    val picked = if (ix in 0 until host.canvasW && iy in 0 until host.canvasH) host.sampleCompositeIndex(ix, iy) else null
                    if (picked != null) host.onPickAreaBgColor(picked)
                    isDraggingTool = false
                    repaint()
                    return
                }
                if (host.pickingDoubleMirrorColor) {
                    val picked = if (ix in 0 until host.canvasW && iy in 0 until host.canvasH) host.sampleCompositeIndex(ix, iy) else null
                    if (picked != null) host.onPickDoubleMirrorColor(picked)
                    isDraggingTool = false
                    repaint()
                    return
                }

                if (e.isAltDown || host.activeTool == DesktopTool.EYEDROPPER) {
                    if (ix in 0 until host.canvasW && iy in 0 until host.canvasH) {
                        host.onEyedropperPick(host.sampleCompositeIndex(ix, iy))
                    }
                    repaint()
                    return
                }
                if (host.activeTool == DesktopTool.CONTOUR) {
                    if (ix in 0 until host.canvasW && iy in 0 until host.canvasH) {
                        host.onContourPick(host.sampleCompositeIndex(ix, iy))
                    }
                    isDraggingTool = false
                    return
                }

                if (host.activeTool in setOf(DesktopTool.LINE, DesktopTool.CURVE, DesktopTool.RECT, DesktopTool.ELLIPSE, DesktopTool.TRIANGLE) &&
                    tryGrabSelectedHandle(imgPt)
                ) {
                    isDraggingTool = false
                    repaint()
                    return
                }

                when (host.activeTool) {
                    DesktopTool.SELECT -> handleSelectPress(imgPt, e.isControlDown)
                    DesktopTool.AREA_SELECT -> {
                        val area = host.areaSelection
                        dragMovedArea = false
                        dragAreaFrameMove = false
                        dragAreaResizeHandle = null
                        dragOrigArea = null
                        if (area != null && !area.confirmed) {
                            val tol = (12.0 / zoom).toFloat().coerceAtLeast(2f)
                            val hId = hitTestAreaHandle(area, imgPt, tol)
                            if (hId != null) {
                                dragAreaResizeHandle = hId
                                dragOrigArea = area
                            } else if (area.contains(imgPt.x, imgPt.y)) {
                                dragAreaFrameMove = true
                                dragOrigArea = area
                            } else {
                                draftAreaRect = null
                            }
                        } else if (area != null && area.confirmed && area.contains(imgPt.x, imgPt.y)) {
                            dragMovedArea = true
                        } else {
                            draftAreaRect = null
                        }
                    }
                    DesktopTool.FILL -> {
                        host.onFloodFill(ix, iy, global = false)
                        isDraggingTool = false
                    }
                    DesktopTool.FILL_COLOR -> {
                        host.onFloodFill(ix, iy, global = true)
                        isDraggingTool = false
                    }
                    DesktopTool.FREEHAND -> {
                        freehandPts = arrayListOf(imgPt)
                        draftObj = buildFreehand(freehandPts, host.nextObjectId())
                    }
                    DesktopTool.LINE -> {
                        draftObj = DesktopLineObj(host.nextObjectId(), host.activeColorIdx, host.strokeWidth, patternFill = host.activePatternFill, x1 = imgPt.x, y1 = imgPt.y, x2 = imgPt.x, y2 = imgPt.y)
                    }
                    DesktopTool.CURVE -> {
                        draftObj = DesktopCurveObj(host.nextObjectId(), host.activeColorIdx, host.strokeWidth, patternFill = host.activePatternFill, x1 = imgPt.x, y1 = imgPt.y, cx = imgPt.x, cy = imgPt.y, x2 = imgPt.x, y2 = imgPt.y)
                    }
                    DesktopTool.RECT -> {
                        draftObj = DesktopRectObj(host.nextObjectId(), host.activeColorIdx, host.strokeWidth, filled = host.filled, patternFill = host.activePatternFill, x = imgPt.x, y = imgPt.y, w = 1f, h = 1f)
                    }
                    DesktopTool.ELLIPSE -> {
                        draftObj = DesktopEllipseObj(host.nextObjectId(), host.activeColorIdx, host.strokeWidth, filled = host.filled, patternFill = host.activePatternFill, x = imgPt.x, y = imgPt.y, w = 1f, h = 1f)
                    }
                    DesktopTool.TRIANGLE -> {
                        draftObj = DesktopTriangleObj(host.nextObjectId(), host.activeColorIdx, host.strokeWidth, filled = host.filled, patternFill = host.activePatternFill, x = imgPt.x, y = imgPt.y, w = 1f, h = 1f)
                    }
                    else -> Unit
                }
                repaint()
            }

            override fun mouseDragged(e: MouseEvent) {
                cursorScreen = e.x to e.y
                if (panning) {
                    panX += (e.x - panStart.first); panY += (e.y - panStart.second)
                    panStart = e.x to e.y
                    host.onViewportChanged()
                    repaint()
                    return
                }
                val (ix, iy) = screenToImg(e.x, e.y)
                cursorImg = ix to iy
                val imgPt = DesktopVec2(ix.toFloat(), iy.toFloat())
                val snap = host.snapAngle || e.isShiftDown

                if (dragHandle != null) {
                    handleSelectDrag(imgPt, snap)
                    dragLastImg = imgPt
                    host.onCursorMoved(ix, iy, zoom, dimHudText)
                    repaint()
                    return
                }

                when (host.activeTool) {
                    DesktopTool.SELECT -> handleSelectDrag(imgPt, snap)
                    DesktopTool.AREA_SELECT -> {
                        val orig = dragOrigArea
                        val rh = dragAreaResizeHandle
                        if (rh != null && orig != null) {
                            var l = orig.x; var t = orig.y; var r = orig.right; var b = orig.bottom
                            if ('w' in rh) l = ix.coerceIn(0, r - 2)
                            if ('e' in rh) r = ix.coerceIn(l + 2, host.canvasW)
                            if ('n' in rh) t = iy.coerceIn(0, b - 2)
                            if ('s' in rh) b = iy.coerceIn(t + 2, host.canvasH)
                            val updated = orig.copy(x = l, y = t, width = r - l, height = b - t, confirmed = false)
                            draftAreaRect = updated
                            dimHudText = "↔${updated.width} ag × ↕${updated.height} pas"
                        } else if (dragAreaFrameMove && orig != null) {
                            val dx = (imgPt.x - dragStartImg.x).roundToInt()
                            val dy = (imgPt.y - dragStartImg.y).roundToInt()
                            val nx = (orig.x + dx).coerceIn(0, (host.canvasW - orig.width).coerceAtLeast(0))
                            val ny = (orig.y + dy).coerceIn(0, (host.canvasH - orig.height).coerceAtLeast(0))
                            draftAreaRect = orig.copy(x = nx, y = ny, confirmed = false)
                            dimHudText = "Marco ($nx, $ny)"
                        } else if (dragMovedArea) {
                            val dx = (imgPt.x - dragStartImg.x).roundToInt()
                            val dy = (imgPt.y - dragStartImg.y).roundToInt()
                            dimHudText = "Mover área Δ$dx, Δ$dy"
                        } else {
                            draftAreaRect = DesktopAreaSelectionEngine.clampRect(
                                dragStartImg.x.roundToInt(), dragStartImg.y.roundToInt(),
                                ix, iy, host.canvasW, host.canvasH,
                            )
                            draftAreaRect?.let { dimHudText = "↔${it.width} ag × ↕${it.height} pas" }
                        }
                    }
                    DesktopTool.FREEHAND -> {
                        val last = freehandPts.lastOrNull()
                        if (last == null || hypot((imgPt.x - last.x).toDouble(), (imgPt.y - last.y).toDouble()) >= 1.0) {
                            freehandPts.add(imgPt)
                            draftObj = buildFreehand(freehandPts, draftObj?.id ?: host.nextObjectId())
                        }
                    }
                    DesktopTool.LINE -> {
                        val ep = DesktopVectorGeometry.applySnapAngle(dragStartImg.x, dragStartImg.y, imgPt.x, imgPt.y, snap, 15.0)
                        val line = DesktopLineObj(draftObj?.id ?: host.nextObjectId(), host.activeColorIdx, host.strokeWidth, patternFill = host.activePatternFill, x1 = dragStartImg.x, y1 = dragStartImg.y, x2 = ep.x, y2 = ep.y)
                        draftObj = line
                        val len = hypot((ep.x - dragStartImg.x).toDouble(), (ep.y - dragStartImg.y).toDouble()).roundToInt()
                        val ang = (atan2((ep.y - dragStartImg.y).toDouble(), (ep.x - dragStartImg.x).toDouble()) * 180.0 / PI).roundToInt()
                        dimHudText = "L:$len px · $ang°"
                    }
                    DesktopTool.CURVE -> {
                        val ep = DesktopVectorGeometry.applySnapAngle(dragStartImg.x, dragStartImg.y, imgPt.x, imgPt.y, snap, 15.0)
                        val mx = (dragStartImg.x + ep.x) / 2f; val my = (dragStartImg.y + ep.y) / 2f
                        draftObj = DesktopCurveObj(draftObj?.id ?: host.nextObjectId(), host.activeColorIdx, host.strokeWidth, patternFill = host.activePatternFill, x1 = dragStartImg.x, y1 = dragStartImg.y, cx = mx, cy = my, x2 = ep.x, y2 = ep.y)
                        val (nw, nh) = DesktopVectorGeometry.computeNeedlesAndCourses(draftObj!!)
                        dimHudText = "↔$nw ag × ↕$nh pas"
                    }
                    DesktopTool.RECT, DesktopTool.ELLIPSE, DesktopTool.TRIANGLE -> {
                        var ex = imgPt.x; var ey = imgPt.y
                        if (e.isShiftDown) {
                            val side = max(abs(ex - dragStartImg.x), abs(ey - dragStartImg.y))
                            ex = dragStartImg.x + if (ex >= dragStartImg.x) side else -side
                            ey = dragStartImg.y + if (ey >= dragStartImg.y) side else -side
                        }
                        val x = min(dragStartImg.x, ex); val y = min(dragStartImg.y, ey)
                        val w = max(1f, abs(ex - dragStartImg.x)); val h = max(1f, abs(ey - dragStartImg.y))
                        val id = draftObj?.id ?: host.nextObjectId()
                        draftObj = when (host.activeTool) {
                            DesktopTool.RECT -> DesktopRectObj(id, host.activeColorIdx, host.strokeWidth, filled = host.filled, patternFill = host.activePatternFill, x = x, y = y, w = w, h = h)
                            DesktopTool.ELLIPSE -> DesktopEllipseObj(id, host.activeColorIdx, host.strokeWidth, filled = host.filled, patternFill = host.activePatternFill, x = x, y = y, w = w, h = h)
                            else -> DesktopTriangleObj(id, host.activeColorIdx, host.strokeWidth, filled = host.filled, patternFill = host.activePatternFill, x = x, y = y, w = w, h = h)
                        }
                        dimHudText = "↔${w.roundToInt()} ag × ↕${h.roundToInt()} pas"
                    }
                    else -> Unit
                }
                dragLastImg = imgPt
                host.onCursorMoved(ix, iy, zoom, dimHudText)
                repaint()
            }

            override fun mouseReleased(e: MouseEvent) {
                isDraggingTool = false
                if (panning) {
                    panning = false
                    updateCursorForTool()
                    return
                }
                snapPreviewPt = null
                if (dragHandle != null) {
                    if (dragOrigObjects != null) {
                        host.onObjectsReplaced(host.objects, "Transformar", recordHistory = true)
                    }
                    dragHandle = null; dragOrigObj = null; dragOrigObjects = null
                    dimHudText = null
                    repaint()
                    return
                }
                when (host.activeTool) {
                    DesktopTool.SELECT -> {
                        val mr = marqueeRect
                        if (mr != null) {
                            marqueeRect = null
                            val hit = DesktopVectorGeometry.findObjectsIntersectingRect(host.objects, mr.left, mr.top, mr.right, mr.bottom)
                            host.onSelectionChanged(hit.map { it.id }.toSet())
                        } else if (dragOrigObjects != null) {
                            host.onObjectsReplaced(host.objects, "Transformar", recordHistory = true)
                        }
                        dragHandle = null; dragOrigObj = null; dragOrigObjects = null
                        dimHudText = null
                    }
                    DesktopTool.AREA_SELECT -> {
                        if (dragAreaResizeHandle != null || dragAreaFrameMove) {
                            draftAreaRect?.let { host.onAreaSelectionChanged(it.copy(confirmed = false)) }
                            draftAreaRect = null
                            dragAreaResizeHandle = null
                            dragAreaFrameMove = false
                            dragOrigArea = null
                        } else if (dragMovedArea) {
                            val area = host.areaSelection
                            val dx = (dragLastImg.x - dragStartImg.x).roundToInt()
                            val dy = (dragLastImg.y - dragStartImg.y).roundToInt()
                            if (area != null && (dx != 0 || dy != 0)) {
                                host.onExtractAreaToOverlay(area, e.isShiftDown, dx, dy)
                            }
                            dragMovedArea = false
                        } else {
                            host.onAreaSelectionChanged(draftAreaRect?.copy(confirmed = false))
                            draftAreaRect = null
                        }
                        dimHudText = null
                    }
                    DesktopTool.LINE, DesktopTool.CURVE, DesktopTool.RECT, DesktopTool.ELLIPSE, DesktopTool.TRIANGLE, DesktopTool.FREEHAND -> {
                        val d = draftObj
                        draftObj = null
                        dimHudText = null
                        if (d != null) {
                            val created = ArrayList<DesktopVectorObject>()
                            created.add(d)
                            if (host.mirrorMode != DesktopMirrorMode.NONE) {
                                created.add(DesktopVectorGeometry.createMirroredCopy(d, host.nextObjectId(), host.canvasW, host.mirrorMode))
                            }
                            host.onObjectsCreated(created, setOf(d.id), d.displayName)
                        }
                    }
                    else -> Unit
                }
                repaint()
            }

            override fun mouseMoved(e: MouseEvent) {
                cursorScreen = e.x to e.y
                val (ix, iy) = screenToImg(e.x, e.y)
                cursorImg = ix to iy
                host.onCursorMoved(ix, iy, zoom, dimHudText)
                if (host.showRulers) repaint(0, 0, width, rulerSize)
                if (host.showRulers) repaint(0, 0, rulerSize, height)
            }

            override fun mouseExited(e: MouseEvent) {
                cursorScreen = -1 to -1
                repaint()
            }
        }
        addMouseListener(ma)
        addMouseMotionListener(ma)
    }

    fun updateCursorForTool() {
        cursor = when {
            host.pickingAreaBgColor || host.pickingDoubleMirrorColor -> Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR)
            host.spaceHeld || host.activeTool == DesktopTool.PAN -> Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
            host.activeTool == DesktopTool.SELECT -> Cursor.getDefaultCursor()
            else -> Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR)
        }
    }

    fun fitToScreen() {
        val off = if (host.showRulers) rulerSize else 0
        val availW = max(1, width - off - 36)
        val availH = max(1, height - off - 36)
        zoom = min(availW.toDouble() / max(1, host.canvasW), availH.toDouble() / max(1, host.canvasH)).coerceIn(0.05, 20.0)
        panX = (availW - host.canvasW * zoom) / 2.0 + 18.0
        panY = (availH - host.canvasH * zoom) / 2.0 + 18.0
        host.onViewportChanged()
        host.onCursorMoved(cursorImg.first, cursorImg.second, zoom, dimHudText)
        repaint()
    }

    fun setZoomCentered(targetZoom: Double) {
        val newZ = targetZoom.coerceIn(0.05, 80.0)
        val off = if (host.showRulers) rulerSize else 0
        val cx = (width - off) / 2.0
        val cy = (height - off) / 2.0
        panX = cx - (cx - panX) * (newZ / zoom)
        panY = cy - (cy - panY) * (newZ / zoom)
        zoom = newZ
        host.onViewportChanged()
        host.onCursorMoved(cursorImg.first, cursorImg.second, zoom, dimHudText)
        repaint()
    }

    fun centerOnImg(imgX: Double, imgY: Double) {
        val off = if (host.showRulers) rulerSize else 0
        panX = (width - off) / 2.0 - imgX * zoom
        panY = (height - off) / 2.0 - imgY * zoom
        host.onViewportChanged()
        repaint()
    }

    fun clearOverlayCache() {
        overlayCache.clear()
        patternTileCache.clear()
    }

    private fun hitTestAreaHandle(area: DesktopAreaSelectionRect, imgPt: DesktopVec2, tol: Float): String? {
        val l = area.x.toFloat(); val t = area.y.toFloat()
        val r = area.right.toFloat(); val b = area.bottom.toFloat()
        val mx = (l + r) / 2f; val my = (t + b) / 2f
        val pts = listOf(
            "nw" to (l to t), "n" to (mx to t), "ne" to (r to t),
            "e" to (r to my), "se" to (r to b), "s" to (mx to b),
            "sw" to (l to b), "w" to (l to my),
        )
        var best: String? = null
        var bestD = tol.toDouble()
        for ((id, p) in pts) {
            val d = hypot((imgPt.x - p.first).toDouble(), (imgPt.y - p.second).toDouble())
            if (d <= bestD) { bestD = d; best = id }
        }
        return best
    }

    private fun screenToImg(sx: Int, sy: Int): Pair<Int, Int> {
        val off = if (host.showRulers) rulerSize else 0
        val ix = floor((sx - off - panX) / zoom).toInt()
        val iy = floor((sy - off - panY) / zoom).toInt()
        return ix to iy
    }

    private fun tryGrabSelectedHandle(imgPt: DesktopVec2): Boolean {
        val tol = (10.0 / zoom).toFloat().coerceAtLeast(1.5f)
        if (host.selectedIds.size == 1) {
            val sel = host.objects.firstOrNull { it.id in host.selectedIds }
            if (sel != null && !sel.locked && !sel.hidden) {
                for (h in DesktopVectorGeometry.getSelectionHandles(sel, zoom.toFloat())) {
                    if (hypot((imgPt.x - h.x).toDouble(), (imgPt.y - h.y).toDouble()) <= tol * 1.2) {
                        dragHandle = sel.id to h.id
                        dragOrigObj = sel
                        dragOrigObjects = host.objects.associateBy { it.id }
                        return true
                    }
                }
            }
        }
        return false
    }

    private fun handleSelectPress(imgPt: DesktopVec2, ctrl: Boolean) {
        val tol = (10.0 / zoom).toFloat().coerceAtLeast(1.5f)
        // 1. Revisar manijas de objetos seleccionados
        if (tryGrabSelectedHandle(imgPt)) return
        // 2. Revisar cuerpo de objetos (de arriba hacia abajo)
        val hit = host.objects.asReversed().firstOrNull { DesktopVectorGeometry.hitTestObject(it, imgPt.x, imgPt.y, tol) }
        if (hit != null) {
            val grp = hit.groupId
            val targetIds = if (grp != null) host.objects.filter { it.groupId == grp && !it.locked && !it.hidden }.map { it.id }.toSet() else setOf(hit.id)
            val newSel = if (ctrl) {
                if (hit.id in host.selectedIds) host.selectedIds - targetIds else host.selectedIds + targetIds
            } else if (hit.id in host.selectedIds) host.selectedIds else targetIds
            host.onSelectionChanged(newSel)
            dragHandle = null
            dragOrigObjects = host.objects.associateBy { it.id }
        } else {
            if (!ctrl) host.onSelectionChanged(emptySet())
            dragHandle = null
            dragOrigObjects = null
            marqueeRect = DesktopRectFBounds(imgPt.x, imgPt.y, imgPt.x, imgPt.y)
        }
    }

    private fun handleSelectDrag(imgPt: DesktopVec2, snap: Boolean) {
        val dh = dragHandle
        val orig = dragOrigObj
        val origMap = dragOrigObjects
        if (dh != null && orig != null && origMap != null) {
            val updated = when (orig) {
                is DesktopLineObj -> {
                    val target = if (dh.second == "p1" || dh.second == "p2") {
                        val sn = DesktopVectorGeometry.findNearestCurveEndpoint(imgPt.x, imgPt.y, host.objects, orig.id, (14.0 / zoom).toFloat())
                        if (sn != null) { snapPreviewPt = DesktopVec2(sn.x, sn.y); DesktopVec2(sn.x, sn.y) }
                        else { snapPreviewPt = null; DesktopVectorGeometry.applySnapAngle(if (dh.second == "p1") orig.x2 else orig.x1, if (dh.second == "p1") orig.y2 else orig.y1, imgPt.x, imgPt.y, snap, 15.0) }
                    } else imgPt
                    DesktopVectorGeometry.withEndpointCoords(orig, dh.second, round(target.x), round(target.y))
                }
                is DesktopCurveObj -> {
                    when (dh.second) {
                        "pc" -> { snapPreviewPt = null; orig.copy(cx = round(imgPt.x), cy = round(imgPt.y)) }
                        "p1", "p2" -> {
                            val sn = DesktopVectorGeometry.findNearestCurveEndpoint(imgPt.x, imgPt.y, host.objects, orig.id, (14.0 / zoom).toFloat())
                            val pt = if (sn != null) { snapPreviewPt = DesktopVec2(sn.x, sn.y); DesktopVec2(sn.x, sn.y) }
                            else { snapPreviewPt = null; imgPt }
                            DesktopVectorGeometry.withEndpointCoords(orig, dh.second, round(pt.x), round(pt.y))
                        }
                        else -> orig
                    }
                }
                is DesktopBoxVectorObject -> {
                    if (dh.second == "rot") {
                        val cx = orig.x + orig.w / 2f; val cy = orig.y + orig.h / 2f
                        var ang = atan2((imgPt.y - cy).toDouble(), (imgPt.x - cx).toDouble()) + PI / 2.0
                        if (snap) { val step = Math.toRadians(15.0); ang = round(ang / step) * step }
                        dimHudText = "Rot: ${Math.toDegrees(ang).roundToInt()}°"
                        orig.withBox(orig.x, orig.y, orig.w, orig.h, ang.toFloat())
                    } else {
                        val scaled = DesktopVectorGeometry.scaleBoxObject(orig, dh.second, imgPt)
                        dimHudText = "↔${scaled.w.roundToInt()} ag × ↕${scaled.h.roundToInt()} pas"
                        scaled
                    }
                }
            }
            host.onObjectsReplaced(host.objects.map { if (it.id == orig.id) updated else it }, "", recordHistory = false)
            return
        }
        if (origMap != null && host.selectedIds.isNotEmpty()) {
            val dx = round(imgPt.x - dragStartImg.x)
            val dy = round(imgPt.y - dragStartImg.y)
            dimHudText = "Δ${dx.roundToInt()}, Δ${dy.roundToInt()}"
            val list = host.objects.map { o ->
                if (o.id in host.selectedIds) (origMap[o.id] ?: o).translated(dx, dy) else o
            }
            host.onObjectsReplaced(list, "", recordHistory = false)
            return
        }
        if (marqueeRect != null) {
            marqueeRect = DesktopRectFBounds(
                min(dragStartImg.x, imgPt.x), min(dragStartImg.y, imgPt.y),
                max(dragStartImg.x, imgPt.x), max(dragStartImg.y, imgPt.y),
            )
        }
    }

    private fun buildFreehand(pts: List<DesktopVec2>, id: Int): DesktopFreehandObj {
        val minX = pts.minOf { it.x }; val maxX = pts.maxOf { it.x }
        val minY = pts.minOf { it.y }; val maxY = pts.maxOf { it.y }
        val w = max(1f, maxX - minX); val h = max(1f, maxY - minY)
        return DesktopFreehandObj(
            id = id, colorIdx = host.activeColorIdx, strokeWidth = host.strokeWidth,
            patternFill = host.activePatternFill, pts = pts.toList(),
            x = minX, y = minY, w = w, h = h, origCx = minX + w / 2f, origCy = minY + h / 2f, origW = w, origH = h,
        )
    }

    private fun showContextMenu(sx: Int, sy: Int, colorIdxAtCursor: Int?) {
        val menu = JPopupMenu()
        fun item(label: String, action: String) {
            menu.add(JMenuItem(label).apply { addActionListener { host.onContextAction(action, colorIdxAtCursor) } })
        }
        if (host.selectedIds.isNotEmpty()) {
            item(dtr("Duplicar") + " (Ctrl+D)", "duplicate")
            item(dtr("Espejo H"), "flip_h")
            item(dtr("Espejo V"), "flip_v")
            item(dtr("Rotar 90°"), "rotate_90")
            menu.addSeparator()
            item("Traer al frente", "front")
            item("Enviar atrás", "back")
            item(dtr("Aplanar sel."), "flatten_sel")
            item(dtr("Eliminar") + " (Del)", "delete")
            menu.addSeparator()
        }
        if (colorIdxAtCursor != null) {
            val c = DesktopPalette.colorForIndex(colorIdxAtCursor)
            item("Contorno de #${c.idx} ${c.name}…", "contour_color")
            val protLabel = if (colorIdxAtCursor in host.protectedColors) "Desproteger #${c.idx} ${c.name}" else "Proteger #${c.idx} ${c.name}"
            item(protLabel, "toggle_protect")
            menu.addSeparator()
        }
        item(dtr("Ajustar") + " (Ctrl+0)", "fit")
        item("Zoom 100% (Ctrl+1)", "zoom_100")
        menu.show(this, sx, sy)
    }

    override fun paintComponent(g: Graphics) {
        super.paintComponent(g)
        val g2 = g as Graphics2D
        val tc = DesktopThemeManager.colors
        val off = if (host.showRulers) rulerSize else 0

        val vp = g2.create(off, off, max(1, width - off), max(1, height - off)) as Graphics2D
        vp.color = DesktopThemeManager.effectiveCanvasBg
        vp.fillRect(0, 0, width - off, height - off)
        vp.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR)

        val dw = (host.canvasW * zoom).roundToInt()
        val dh = (host.canvasH * zoom).roundToInt()
        val x0 = panX.roundToInt(); val y0 = panY.roundToInt()

        // Sombra suave y marco del lienzo
        vp.color = Color(0, 0, 0, 75)
        vp.fillRect(x0 + 4, y0 + 5, dw, dh)
        vp.color = tc.border
        vp.drawRect(x0 - 1, y0 - 1, dw + 1, dh + 1)

        // Capa Base BMP 8-bit exacto
        vp.drawImage(host.backingImage, x0, y0, dw, dh, null)

        // Objetos vectoriales multicapa
        for (o in host.objects) if (!o.hidden) drawVectorObject(vp, o, ghost = false)

        // Borrador en vivo + vista fantasma de espejo
        draftObj?.let { d ->
            drawVectorObject(vp, d, ghost = false)
            if (host.mirrorMode != DesktopMirrorMode.NONE) {
                val mirrored = DesktopVectorGeometry.createMirroredCopy(d, -1, host.canvasW, host.mirrorMode)
                drawVectorObject(vp, mirrored, ghost = true)
            }
        }

        // Cuadrícula de píxeles al acercar (>=550%)
        if (host.showPixelGrid && zoom >= 5.5) {
            vp.color = Color(148, 163, 184, 72)
            val vx0 = max(0, floor(-panX / zoom).toInt())
            val vx1 = min(host.canvasW, floor((width - off - panX) / zoom).toInt() + 1)
            val vy0 = max(0, floor(-panY / zoom).toInt())
            val vy1 = min(host.canvasH, floor((height - off - panY) / zoom).toInt() + 1)
            for (px in vx0..vx1) {
                val sx = (panX + px * zoom).roundToInt()
                vp.drawLine(sx, max(y0, 0), sx, min(y0 + dh, height - off))
            }
            for (py in vy0..vy1) {
                val sy = (panY + py * zoom).roundToInt()
                vp.drawLine(max(x0, 0), sy, min(x0 + dw, width - off), sy)
            }
        }

        // Guías Santoni (centro 50% rojo, cuartos 25% y 75% cyan)
        if (host.showGuides || host.pickingDoubleMirrorColor) {
            vp.stroke = BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, floatArrayOf(6f, 6f), 0f)
            vp.color = Color(239, 68, 68, 185)
            val midX = (panX + (host.canvasW / 2.0) * zoom).roundToInt()
            vp.drawLine(midX, y0, midX, y0 + dh)
            vp.color = Color(56, 189, 248, 140)
            val q1 = (panX + (host.canvasW * 0.25) * zoom).roundToInt()
            val q3 = (panX + (host.canvasW * 0.75) * zoom).roundToInt()
            vp.drawLine(q1, y0, q1, y0 + dh)
            vp.drawLine(q3, y0, q3, y0 + dh)
        }

        // Zonas sombreadas y flechas vivas durante Doble Espejo por color
        if (host.pickingDoubleMirrorColor && host.canvasW >= 4 && host.canvasH > 0) {
            val mid = host.canvasW / 2
            val q1i = mid / 2
            val q3i = mid + (host.canvasW - mid) / 2
            val by0 = (host.doubleMirrorYRange?.first ?: 0).coerceIn(0, host.canvasH - 1)
            val by1 = (host.doubleMirrorYRange?.second ?: host.canvasH).coerceIn(by0 + 1, host.canvasH)
            val sy0 = (panY + by0 * zoom).roundToInt()
            val sh = max(2, ((by1 - by0) * zoom).roundToInt())
            val midY = sy0 + sh / 2
            val doLeft = host.doubleMirrorSides == DesktopDoubleMirrorSides.BOTH || host.doubleMirrorSides == DesktopDoubleMirrorSides.LEFT_ONLY
            val doRight = host.doubleMirrorSides == DesktopDoubleMirrorSides.BOTH || host.doubleMirrorSides == DesktopDoubleMirrorSides.RIGHT_ONLY

            vp.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            if (doLeft) {
                val sxQ1 = (panX + q1i * zoom).roundToInt()
                val sw = max(2, ((mid - q1i) * zoom).roundToInt())
                vp.color = Color(56, 189, 248, 38); vp.fillRect(sxQ1, sy0, sw, sh)
                vp.color = Color(56, 189, 248, 210); vp.stroke = BasicStroke(1.8f); vp.drawRect(sxQ1, sy0, sw, sh)
                vp.stroke = BasicStroke(2.8f)
                vp.drawLine(sxQ1 + 16, midY, sxQ1 - 16, midY)
                vp.fillPolygon(intArrayOf(sxQ1 - 18, sxQ1 - 6, sxQ1 - 6), intArrayOf(midY, midY - 7, midY + 7), 3)
            }
            if (doRight) {
                val sxMid = (panX + mid * zoom).roundToInt()
                val sxQ3 = (panX + q3i * zoom).roundToInt()
                val sw = max(2, ((q3i - mid) * zoom).roundToInt())
                vp.color = Color(251, 191, 36, 38); vp.fillRect(sxMid, sy0, sw, sh)
                vp.color = Color(251, 191, 36, 210); vp.stroke = BasicStroke(1.8f); vp.drawRect(sxMid, sy0, sw, sh)
                vp.stroke = BasicStroke(2.8f)
                vp.drawLine(sxQ3 - 16, midY, sxQ3 + 16, midY)
                vp.fillPolygon(intArrayOf(sxQ3 + 18, sxQ3 + 6, sxQ3 + 6), intArrayOf(midY, midY - 7, midY + 7), 3)
            }
        }

        // Manijas de selección
        vp.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        val selObjs = host.objects.filter { it.id in host.selectedIds && !it.hidden }
        for (o in selObjs) drawSelectionOverlay(vp, o, showHandles = selObjs.size == 1)

        // Snap verde de extremos
        snapPreviewPt?.let { sp ->
            val sx = (panX + sp.x * zoom).toFloat(); val sy = (panY + sp.y * zoom).toFloat()
            vp.color = Color(16, 185, 129)
            vp.stroke = BasicStroke(2.2f)
            vp.draw(Ellipse2D.Float(sx - 9f, sy - 9f, 18f, 18f))
        }

        // Selección de Área activa o en arrastre
        val area = draftAreaRect ?: host.areaSelection
        if (area != null) {
            val ax = (panX + area.x * zoom).roundToInt(); val ay = (panY + area.y * zoom).roundToInt()
            val aw = (area.width * zoom).roundToInt(); val ah = (area.height * zoom).roundToInt()
            val confirmed = area.confirmed && draftAreaRect == null
            val col = if (confirmed) Color(16, 185, 129) else Color(56, 189, 248)
            vp.color = Color(col.red, col.green, col.blue, 34); vp.fillRect(ax, ay, aw, ah)
            vp.color = col
            vp.stroke = if (confirmed) BasicStroke(2.4f) else BasicStroke(1.8f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 6f, floatArrayOf(6f, 4f), 0f)
            vp.drawRect(ax, ay, aw, ah)
            val badge = if (confirmed) "✓ ${area.width}×${area.height}" else "↔${area.width} × ↕${area.height}"
            vp.fillRoundRect(ax, max(4, ay - 22), if (confirmed) 128 else 118, 18, 6, 6)
            vp.color = Color(12, 18, 28); vp.font = Font("Consolas", Font.BOLD, 10)
            vp.drawString(badge, ax + 6, max(16, ay - 9))
            if (!confirmed) {
                val mx = ax + aw / 2; val my = ay + ah / 2
                val handles = listOf(ax to ay, mx to ay, ax + aw to ay, ax + aw to my, ax + aw to ay + ah, mx to ay + ah, ax to ay + ah, ax to my)
                for ((hx, hy) in handles) {
                    vp.color = Color.WHITE; vp.fillOval(hx - 4, hy - 4, 8, 8)
                    vp.color = col; vp.stroke = BasicStroke(1.5f); vp.drawOval(hx - 4, hy - 4, 8, 8)
                }
            }
        }

        // Aviso visual si está eligiendo color de fondo para Estirar / Achicar o color para Doble Espejo
        if (host.pickingDoubleMirrorColor) {
            val mid = host.canvasW / 2
            val q1i = mid / 2
            val q3i = mid + (host.canvasW - mid) / 2
            val bandTxt = host.doubleMirrorYRange?.let { " · Y:${it.first + 1}–${it.second}" } ?: ""
            val msg = "Doble espejo (${q1i + 1}–$mid ◀ | ▶ ${mid + 1}–$q3i)$bandTxt: clic en la paleta o en el dibujo"
            vp.font = Font("Segoe UI", Font.BOLD, 12)
            val fm = vp.fontMetrics
            val pw = fm.stringWidth(msg) + 26
            val px = ((width - off) - pw) / 2
            vp.color = Color(15, 23, 42, 238)
            vp.fillRoundRect(px, 12, pw, 30, 10, 10)
            vp.color = Color(56, 189, 248); vp.stroke = BasicStroke(1.8f)
            vp.drawRoundRect(px, 12, pw, 30, 10, 10)
            vp.color = Color(224, 242, 254)
            vp.drawString(msg, px + 13, 31)
        } else if (host.pickingAreaBgColor) {
            val msg = "Elige el color de fondo: clic en la paleta o en el dibujo"
            vp.font = Font("Segoe UI", Font.BOLD, 12)
            val fm = vp.fontMetrics
            val pw = fm.stringWidth(msg) + 26
            val px = ((width - off) - pw) / 2
            vp.color = Color(15, 23, 42, 235)
            vp.fillRoundRect(px, 12, pw, 30, 10, 10)
            vp.color = Color(251, 191, 36); vp.stroke = BasicStroke(1.8f)
            vp.drawRoundRect(px, 12, pw, 30, 10, 10)
            vp.color = Color(254, 243, 199)
            vp.drawString(msg, px + 13, 31)
        }

        // Marquesina de multi-selección
        marqueeRect?.let { m ->
            val mx = (panX + m.left * zoom).roundToInt(); val my = (panY + m.top * zoom).roundToInt()
            val mw = (m.width * zoom).roundToInt(); val mh = (m.height * zoom).roundToInt()
            vp.color = Color(56, 189, 248, 35); vp.fillRect(mx, my, mw, mh)
            vp.color = Color(56, 189, 248); vp.stroke = BasicStroke(1.2f)
            vp.drawRect(mx, my, mw, mh)
        }

        // Pastilla HUD de dimensiones en esquina superior derecha
        dimHudText?.let { hud ->
            vp.font = Font("Consolas", Font.BOLD, 12)
            val fm = vp.fontMetrics
            val pw = fm.stringWidth(hud) + 18
            val px = (width - off) - pw - 12
            vp.color = Color(12, 18, 28, 220)
            vp.fillRoundRect(px, 10, pw, 26, 8, 8)
            vp.color = tc.accent; vp.stroke = BasicStroke(1.2f)
            vp.drawRoundRect(px, 10, pw, 26, 8, 8)
            vp.color = Color.WHITE
            vp.drawString(hud, px + 9, 27)
        }

        // Lupa flotante de precisión 6×
        val showLoupe = host.loupeEnabled && cursorScreen.first >= off && cursorScreen.second >= off &&
            (host.activeTool == DesktopTool.EYEDROPPER || host.pickingAreaBgColor || host.pickingDoubleMirrorColor || (isDraggingTool && host.activeTool in setOf(DesktopTool.FREEHAND, DesktopTool.LINE, DesktopTool.CURVE, DesktopTool.RECT, DesktopTool.ELLIPSE, DesktopTool.TRIANGLE)))
        if (showLoupe) drawLoupe(vp, cursorScreen.first - off, cursorScreen.second - off)

        vp.dispose()

        // Reglas graduadas
        if (host.showRulers) drawRulers(g2, tc)
    }

    private fun drawVectorObject(g2: Graphics2D, o: DesktopVectorObject, ghost: Boolean) {
        val prevComp = g2.composite
        if (ghost) g2.composite = java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.55f)
        val pc = DesktopPalette.colorForIndex(o.colorIdx)
        val sw = max(1f, (o.strokeWidth * zoom).toFloat())
        val stroke = BasicStroke(sw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        val paint = o.patternFill?.let { spec ->
            val pKey = "${spec.pattern.id}:${spec.pattern.fastContentHash()}:${spec.color1Idx}:${spec.color2Idx}:${spec.transparentBg}"
            val tile = patternTileCache.getOrPut(pKey) {
                spec.pattern.toPreviewBufferedImage(host.palette, spec.color1Idx, spec.color2Idx, spec.transparentBg, maxDim = 1024)
            }
            val tw = max(1.0, spec.pattern.width * zoom)
            val th = max(1.0, spec.pattern.height * zoom)
            TexturePaint(tile, Rectangle2D.Double(panX, panY, tw, th))
        } ?: pc.awtColor

        g2.paint = paint
        g2.stroke = stroke

        when (o) {
            is DesktopLineObj -> g2.draw(Line2D.Double(panX + o.x1 * zoom, panY + o.y1 * zoom, panX + o.x2 * zoom, panY + o.y2 * zoom))
            is DesktopCurveObj -> g2.draw(QuadCurve2D.Double(panX + o.x1 * zoom, panY + o.y1 * zoom, panX + o.cx * zoom, panY + o.cy * zoom, panX + o.x2 * zoom, panY + o.y2 * zoom))
            is DesktopFreehandObj -> {
                val pts = DesktopVectorGeometry.getTransformedPoints(o)
                if (pts.size == 1) {
                    val r = sw / 2.0
                    g2.fill(Ellipse2D.Double(panX + pts[0].x * zoom - r, panY + pts[0].y * zoom - r, sw.toDouble(), sw.toDouble()))
                } else if (pts.size > 1) {
                    val p = Path2D.Double()
                    p.moveTo(panX + pts[0].x * zoom, panY + pts[0].y * zoom)
                    for (i in 1 until pts.size) p.lineTo(panX + pts[i].x * zoom, panY + pts[i].y * zoom)
                    g2.draw(p)
                }
            }
            is DesktopBoxVectorObject -> {
                val cx = panX + (o.x + o.w / 2.0) * zoom
                val cy = panY + (o.y + o.h / 2.0) * zoom
                val rw = o.w * zoom; val rh = o.h * zoom
                val oldTx = g2.transform
                g2.rotate(o.rot.toDouble(), cx, cy)
                when (o) {
                    is DesktopRectObj -> {
                        val r = Rectangle2D.Double(cx - rw / 2.0, cy - rh / 2.0, rw, rh)
                        if (o.filled) g2.fill(r) else g2.draw(r)
                    }
                    is DesktopEllipseObj -> {
                        val el = Ellipse2D.Double(cx - rw / 2.0, cy - rh / 2.0, rw, rh)
                        if (o.filled) g2.fill(el) else g2.draw(el)
                    }
                    is DesktopTriangleObj -> {
                        val p = Path2D.Double().apply {
                            moveTo(cx, cy - rh / 2.0)
                            lineTo(cx + rw / 2.0, cy + rh / 2.0)
                            lineTo(cx - rw / 2.0, cy + rh / 2.0)
                            closePath()
                        }
                        if (o.filled) g2.fill(p) else g2.draw(p)
                    }
                    is DesktopImageOverlayObj -> {
                        val key = "${o.id}:${o.version}"
                        val img = overlayCache.getOrPut(key) {
                            DesktopImageImportProcessor.buildOverlayBufferedImage(o.srcWidth, o.srcHeight, o.colorIndices, o.transparentMask, host.palette)
                        }
                        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR)
                        g2.translate(cx, cy)
                        g2.scale(if (o.flippedX) -1.0 else 1.0, if (o.flippedY) -1.0 else 1.0)
                        g2.drawImage(img, (-rw / 2.0).roundToInt(), (-rh / 2.0).roundToInt(), rw.roundToInt(), rh.roundToInt(), null)
                    }
                    is DesktopVectorPathObj -> {
                        g2.transform = oldTx
                        val path = Path2D.Float(Path2D.WIND_EVEN_ODD)
                        for (sp in o.subpaths) {
                            if (sp.segments.isEmpty()) continue
                            val st = DesktopVectorGeometry.transformPathPoint(o, sp.startX, sp.startY)
                            path.moveTo(panX + st.x * zoom, panY + st.y * zoom)
                            for (seg in sp.segments) {
                                val p3 = DesktopVectorGeometry.transformPathPoint(o, seg.x, seg.y)
                                if (seg.isCubic) {
                                    val p1 = DesktopVectorGeometry.transformPathPoint(o, seg.c1x, seg.c1y)
                                    val p2 = DesktopVectorGeometry.transformPathPoint(o, seg.c2x, seg.c2y)
                                    path.curveTo(panX + p1.x * zoom, panY + p1.y * zoom, panX + p2.x * zoom, panY + p2.y * zoom, panX + p3.x * zoom, panY + p3.y * zoom)
                                } else path.lineTo(panX + p3.x * zoom, panY + p3.y * zoom)
                            }
                            if (sp.closed) path.closePath()
                        }
                        if (o.filled) g2.fill(path) else g2.draw(path)
                        g2.composite = prevComp
                        return
                    }
                }
                g2.transform = oldTx
            }
        }
        g2.composite = prevComp
    }

    private fun drawSelectionOverlay(g2: Graphics2D, o: DesktopVectorObject, showHandles: Boolean) {
        val b = DesktopVectorGeometry.computeObjectBounds(o)
        g2.color = Color(56, 189, 248)
        g2.stroke = BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 4f, floatArrayOf(4f, 4f), 0f)
        g2.draw(Rectangle2D.Double(panX + b.left * zoom, panY + b.top * zoom, b.width * zoom, b.height * zoom))
        if (!showHandles) return

        if (o is DesktopCurveObj) {
            g2.color = Color(251, 191, 36, 180)
            g2.draw(Line2D.Double(panX + o.x1 * zoom, panY + o.y1 * zoom, panX + o.cx * zoom, panY + o.cy * zoom))
            g2.draw(Line2D.Double(panX + o.cx * zoom, panY + o.cy * zoom, panX + o.x2 * zoom, panY + o.y2 * zoom))
        }
        for (h in DesktopVectorGeometry.getSelectionHandles(o, zoom.toFloat())) {
            val sx = (panX + h.x * zoom).roundToInt(); val sy = (panY + h.y * zoom).roundToInt()
            when (h.kind) {
                DesktopHandleKind.ROTATE -> {
                    g2.color = Color(56, 189, 248); g2.fillOval(sx - 6, sy - 6, 12, 12)
                    g2.color = Color.WHITE; g2.stroke = BasicStroke(1.4f); g2.drawOval(sx - 6, sy - 6, 12, 12)
                }
                DesktopHandleKind.CONTROL -> {
                    g2.color = Color(251, 191, 36); g2.fillOval(sx - 5, sy - 5, 10, 10)
                    g2.color = Color(15, 20, 28); g2.stroke = BasicStroke(1.4f); g2.drawOval(sx - 5, sy - 5, 10, 10)
                }
                else -> {
                    g2.color = Color.WHITE; g2.fillRect(sx - 4, sy - 4, 8, 8)
                    g2.color = Color(2, 132, 199); g2.stroke = BasicStroke(1.4f); g2.drawRect(sx - 4, sy - 4, 8, 8)
                }
            }
        }
    }

    private fun drawLoupe(g2: Graphics2D, sx: Int, sy: Int) {
        val sz = 112
        val lx = if (sx + sz + 26 < width) sx + 22 else sx - sz - 22
        val ly = if (sy - sz - 18 > 8) sy - sz - 16 else sy + 20
        val sampleSpan = 16
        val ix0 = cursorImg.first - sampleSpan / 2
        val iy0 = cursorImg.second - sampleSpan / 2
        val cell = sz / sampleSpan
        val clip = g2.clip
        g2.clip = Ellipse2D.Double(lx.toDouble(), ly.toDouble(), sz.toDouble(), sz.toDouble())
        for (dy in 0 until sampleSpan) for (dx in 0 until sampleSpan) {
            val px = ix0 + dx; val py = iy0 + dy
            val col = if (px in 0 until host.canvasW && py in 0 until host.canvasH) {
                DesktopPalette.colorForIndex(host.sampleCompositeIndex(px, py)).awtColor
            } else Color(20, 24, 30)
            g2.color = col
            g2.fillRect(lx + dx * cell, ly + dy * cell, cell, cell)
        }
        g2.color = Color(56, 189, 248); g2.stroke = BasicStroke(1.4f)
        g2.drawRect(lx + (sampleSpan / 2) * cell, ly + (sampleSpan / 2) * cell, cell, cell)
        g2.clip = clip
        g2.color = Color(56, 189, 248); g2.stroke = BasicStroke(2.2f)
        g2.draw(Ellipse2D.Double(lx.toDouble(), ly.toDouble(), sz.toDouble(), sz.toDouble()))
        val ci = if (cursorImg.first in 0 until host.canvasW && cursorImg.second in 0 until host.canvasH) host.sampleCompositeIndex(cursorImg.first, cursorImg.second) else -1
        if (ci >= 0) {
            val tag = "#$ci"
            g2.color = Color(12, 18, 28, 225); g2.fillRoundRect(lx + sz / 2 - 20, ly + sz - 20, 40, 16, 6, 6)
            g2.color = Color.WHITE; g2.font = Font("Consolas", Font.BOLD, 10)
            g2.drawString(tag, lx + sz / 2 - 12, ly + sz - 8)
        }
    }

    private fun drawRulers(g2: Graphics2D, tc: DesktopThemeColors) {
        g2.color = tc.rulerBg
        g2.fillRect(0, 0, width, rulerSize)
        g2.fillRect(0, 0, rulerSize, height)
        g2.color = tc.border
        g2.drawLine(0, rulerSize - 1, width, rulerSize - 1)
        g2.drawLine(rulerSize - 1, 0, rulerSize - 1, height)

        val stepImg = when {
            zoom >= 20 -> 1
            zoom >= 6 -> 5
            zoom >= 2 -> 25
            zoom >= 0.7 -> 100
            zoom >= 0.3 -> 200
            else -> 400
        }
        g2.font = Font("Consolas", Font.PLAIN, 9)
        g2.color = tc.rulerFg
        val xStart = max(0, (floor(-panX / zoom).toInt() / stepImg) * stepImg)
        val xEnd = min(host.canvasW, floor((width - rulerSize - panX) / zoom).toInt() + stepImg)
        var x = xStart
        while (x <= xEnd) {
            val sx = (rulerSize + panX + x * zoom).roundToInt()
            if (sx >= rulerSize) {
                g2.drawLine(sx, rulerSize - 8, sx, rulerSize - 1)
                g2.drawString("$x", sx + 2, 11)
            }
            x += stepImg
        }
        val yStart = max(0, (floor(-panY / zoom).toInt() / stepImg) * stepImg)
        val yEnd = min(host.canvasH, floor((height - rulerSize - panY) / zoom).toInt() + stepImg)
        var y = yStart
        while (y <= yEnd) {
            val sy = (rulerSize + panY + y * zoom).roundToInt()
            if (sy >= rulerSize) {
                g2.drawLine(rulerSize - 8, sy, rulerSize - 1, sy)
                val s = "$y"
                val old = g2.transform
                g2.translate(10.0, (sy - 2).toDouble())
                g2.rotate(-PI / 2.0)
                g2.drawString(s, 0, 0)
                g2.transform = old
            }
            y += stepImg
        }
        // Indicador vivo del cursor en ambas reglas
        if (cursorScreen.first >= rulerSize && cursorScreen.second >= rulerSize) {
            g2.color = tc.accent
            g2.drawLine(cursorScreen.first, 0, cursorScreen.first, rulerSize - 1)
            g2.drawLine(0, cursorScreen.second, rulerSize - 1, cursorScreen.second)
        }
        g2.color = tc.surfaceElevated; g2.fillRect(0, 0, rulerSize - 1, rulerSize - 1)
        g2.color = tc.accent; g2.font = Font("Consolas", Font.BOLD, 9); g2.drawString("px", 6, 15)
    }
}
