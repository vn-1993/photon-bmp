package dev.frijol.photonbmp.desktop

import java.awt.BasicStroke
import java.awt.BorderLayout
import java.awt.Color
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Font
import java.awt.Frame
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.geom.Ellipse2D
import java.awt.geom.Line2D
import java.awt.geom.Path2D
import java.awt.image.BufferedImage
import java.io.File
import java.util.Locale
import javax.swing.BorderFactory
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.JCheckBox
import javax.swing.JDialog
import javax.swing.JFileChooser
import javax.swing.JLabel
import javax.swing.JOptionPane
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.JSlider
import javax.swing.JSplitPane
import javax.swing.SwingWorker
import javax.swing.filechooser.FileNameExtensionFilter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class DesktopTracePreset(
    val label: String,
    val maxColors: Int,
    val detail: Int,
    val smoothing: Int,
    val cornerSmoothness: Int,
    val removeBackground: Boolean,
    val enhance: Boolean,
) {
    LOGO("Logotipo", 4, 60, 58, 18, true, true),
    DETAILED_LOGO("Logo detallado", 8, 82, 38, 14, true, true),
    CLIPART("Clipart", 6, 72, 48, 28, true, true),
    LINE_ART("Dibujo lineal", 2, 78, 44, 18, true, true),
    HIGH_QUALITY("Alta calidad", 12, 92, 22, 12, false, false),
}

enum class DesktopTracePreviewMode(val label: String) {
    RESULT("Resultado"),
    SPLIT("Antes / Después"),
    WIREFRAME("Líneas (Nodos)"),
    ORIGINAL("Original"),
}

data class DesktopTraceParams(
    val preset: DesktopTracePreset = DesktopTracePreset.LOGO,
    val maxColors: Int = preset.maxColors,
    val detail: Int = preset.detail,
    val smoothing: Int = preset.smoothing,
    val cornerSmoothness: Int = preset.cornerSmoothness,
    val removeBackground: Boolean = preset.removeBackground,
    val enhance: Boolean = preset.enhance,
)

data class DesktopTracedColorLayer(
    val slotId: Int,
    val photonColorIdx: Int,
    val subpaths: List<DesktopVectorSubpath>,
    val nodeCount: Int,
    val areaPixels: Int,
)

data class DesktopVectorTraceResult(
    val sourceWidth: Int,
    val sourceHeight: Int,
    val layers: List<DesktopTracedColorLayer>,
    val totalCurves: Int,
    val totalNodes: Int,
    val elapsedMs: Long,
)

/**
 * Motor PowerTRACE en Kotlin puro / Java2D para Windows Desktop:
 * trazado topológico exacto de aristas (crack-code con huecos internos Even-Odd),
 * simplificación RDP cerrada, suavizado Taubin preservando esquinas vivas,
 * ajuste Bézier cúbico C1 y exportación SVG 1.1.
 */
object DesktopVectorTracerEngine {
    private const val MAX_TRACE_DIM = 960
    private const val DIR_E = 0
    private const val DIR_S = 1
    private const val DIR_W = 2
    private const val DIR_N = 3

    fun detectBackgroundSlotId(slotMap: ByteArray, width: Int, height: Int, slotCount: Int): Int? {
        if (width <= 0 || height <= 0 || slotCount <= 1 || slotMap.size != width * height) return null
        val borderCounts = IntArray(slotCount)
        var total = 0
        for (x in 0 until width) {
            val t = slotMap[x].toInt() and 0xFF
            if (t < slotCount) { borderCounts[t]++; total++ }
            if (height > 1) {
                val b = slotMap[(height - 1) * width + x].toInt() and 0xFF
                if (b < slotCount) { borderCounts[b]++; total++ }
            }
        }
        for (y in 1 until height - 1) {
            val l = slotMap[y * width].toInt() and 0xFF
            if (l < slotCount) { borderCounts[l]++; total++ }
            if (width > 1) {
                val r = slotMap[y * width + (width - 1)].toInt() and 0xFF
                if (r < slotCount) { borderCounts[r]++; total++ }
            }
        }
        if (total == 0) return null
        var bestSlot = -1; var bestCount = 0
        for (s in 0 until slotCount) if (borderCounts[s] > bestCount) { bestCount = borderCounts[s]; bestSlot = s }
        return if (bestSlot >= 0 && bestCount.toFloat() / total >= 0.30f) bestSlot else null
    }

    fun prepareFromIndexedBuffer(
        indices: ByteArray,
        width: Int,
        height: Int,
        palette: ByteArray,
        sourceName: String,
        transparentMask: ByteArray? = null,
    ): DesktopPreparedOverlayImport {
        val len = width * height
        val counts = IntArray(256)
        var transCount = 0
        for (i in 0 until len) {
            if (transparentMask != null && i < transparentMask.size && transparentMask[i].toInt() != 0) transCount++
            else counts[indices[i].toInt() and 0xFF]++
        }
        val used = (0 until 256).filter { counts[it] > 0 }.sortedByDescending { counts[it] }.take(16)
        val idxToSlot = IntArray(256)
        val total = max(1, len).toFloat()
        val slots = ArrayList<DesktopOverlayColorSlot>(used.size + 1)
        used.forEachIndexed { sid, ci ->
            idxToSlot[ci] = sid
            val o = ci * 3
            val r = if (o + 2 < palette.size) palette[o].toInt() and 0xFF else DesktopPalette.colorForIndex(ci).r
            val g = if (o + 2 < palette.size) palette[o + 1].toInt() and 0xFF else DesktopPalette.colorForIndex(ci).g
            val b = if (o + 2 < palette.size) palette[o + 2].toInt() and 0xFF else DesktopPalette.colorForIndex(ci).b
            slots.add(DesktopOverlayColorSlot(sid, (0xFF shl 24) or (r shl 16) or (g shl 8) or b, ci, false, (counts[ci] / total) * 100f))
        }
        val transId = if (transCount > 0) {
            val id = slots.size
            slots.add(DesktopOverlayColorSlot(id, 0x00000000, 5, true, (transCount / total) * 100f))
            id
        } else -1
        val slotMap = ByteArray(len) { i ->
            if (transId >= 0 && transparentMask != null && transparentMask[i].toInt() != 0) transId.toByte()
            else idxToSlot[indices[i].toInt() and 0xFF].toByte()
        }
        return DesktopPreparedOverlayImport(sourceName, true, null, width, height, false, max(2, slots.size), slotMap, slots, width, height)
    }

    fun trace(draft: DesktopPreparedOverlayImport, params: DesktopTraceParams, useTargetSize: Boolean = false): DesktopVectorTraceResult {
        val t0 = System.nanoTime()
        val srcW = draft.rawWidth; val srcH = draft.rawHeight
        val outW = if (useTargetSize) max(1, draft.targetWidth) else max(1, srcW)
        val outH = if (useTargetSize) max(1, draft.targetHeight) else max(1, srcH)
        if (srcW <= 0 || srcH <= 0 || draft.slots.isEmpty()) return DesktopVectorTraceResult(outW, outH, emptyList(), 0, 0, 0L)

        val scaleDown = min(1f, MAX_TRACE_DIM.toFloat() / max(srcW, srcH).toFloat())
        val tw = max(1, (srcW * scaleDown).roundToInt())
        val th = max(1, (srcH * scaleDown).roundToInt())
        val workSlotMap = if (tw != srcW || th != srcH) {
            DesktopImageImportProcessor.resampleIndicesNearest(draft.slotMap, srcW, srcH, tw, th)
        } else draft.slotMap.copyOf()

        val slotCount = draft.slots.size
        val minAreaPx = minComponentAreaForDetail(params.detail, tw, th)
        val cleaned = if (minAreaPx > 1) absorbSmallComponents(workSlotMap, tw, th, slotCount, minAreaPx) else workSlotMap

        val slotEffective = IntArray(slotCount) { s -> if (draft.slots[s].transparent) -1 else draft.slots[s].mappedPhotonIdx }
        val colorLabels = IntArray(tw * th) { i -> slotEffective[(cleaned[i].toInt() and 0xFF).coerceIn(0, slotCount - 1)] }

        val areaByColor = LinkedHashMap<Int, Int>()
        val firstSlot = HashMap<Int, Int>()
        for (slot in draft.slots) if (!slot.transparent && slot.mappedPhotonIdx !in firstSlot) firstSlot[slot.mappedPhotonIdx] = slot.slotId
        for (c in colorLabels) if (c >= 0) areaByColor[c] = (areaByColor[c] ?: 0) + 1
        val sortedColors = areaByColor.entries.sortedByDescending { it.value }

        val scaleX = outW.toFloat() / tw.toFloat()
        val scaleY = outH.toFloat() / th.toFloat()
        val detailFrac = params.detail.coerceIn(0, 100) / 100f
        val smoothFrac = params.smoothing.coerceIn(0, 100) / 100f
        val cornerFrac = params.cornerSmoothness.coerceIn(0, 100) / 100f

        val rdpEps = 0.35f + (1f - detailFrac) * 2.15f + smoothFrac * 1.15f
        val cornerDeg = 28f + cornerFrac * 102f
        val smoothPasses = (smoothFrac * 5.0f).roundToInt().coerceIn(0, 5)
        val bezierTension = 0.16f + smoothFrac * 0.20f

        val layers = ArrayList<DesktopTracedColorLayer>(sortedColors.size)
        var totalCurves = 0; var totalNodes = 0
        for ((colorIdx, areaPx) in sortedColors) {
            val rawLoops = extractBoundaryLoops(colorLabels, tw, th, colorIdx)
            if (rawLoops.isEmpty()) continue
            val subpaths = ArrayList<DesktopVectorSubpath>(rawLoops.size)
            var layerNodes = 0
            for (loop in rawLoops) {
                if (loop.size < 3) continue
                if (loop.size < 4 && abs(signedArea(loop)) < max(1f, minAreaPx * 0.5f)) continue
                val simp = simplifyClosedPolygonRDP(loop, rdpEps)
                if (simp.size < 3) continue
                val corners = detectCorners(simp, cornerDeg)
                val sm = if (smoothPasses > 0) smoothClosedPolygonPreservingCorners(simp, corners, smoothPasses) else simp
                val sp = fitCubicBezierSubpath(sm, corners, bezierTension, params.smoothing > 2, scaleX, scaleY)
                if (sp.segments.isNotEmpty()) {
                    subpaths.add(sp); layerNodes += sp.segments.size; totalCurves += sp.segments.size
                }
            }
            if (subpaths.isNotEmpty()) {
                totalNodes += layerNodes
                layers.add(DesktopTracedColorLayer(firstSlot[colorIdx] ?: 0, colorIdx, subpaths, layerNodes, areaPx))
            }
        }
        val elapsed = ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)
        return DesktopVectorTraceResult(outW, outH, layers, totalCurves, totalNodes, elapsed)
    }

    fun toVectorPathObjects(
        result: DesktopVectorTraceResult,
        startId: Int,
        originX: Float,
        originY: Float,
        boxW: Float,
        boxH: Float,
        baseName: String = "Vector",
    ): List<DesktopVectorPathObj> {
        var nextId = startId
        return result.layers.map { layer ->
            val c = DesktopPalette.colorForIndex(layer.photonColorIdx)
            DesktopVectorPathObj(
                id = nextId++, name = "$baseName · ${c.name}", colorIdx = layer.photonColorIdx,
                strokeWidth = 2, filled = true, subpaths = layer.subpaths,
                x = originX, y = originY, w = max(1f, boxW), h = max(1f, boxH),
                origW = max(1f, result.sourceWidth.toFloat()), origH = max(1f, result.sourceHeight.toFloat()),
            )
        }
    }

    fun rasterizeTraceToIndexBuffer(
        result: DesktopVectorTraceResult,
        targetW: Int,
        targetH: Int,
        backgroundIdx: Int = 5,
    ): ByteArray {
        val base = ByteArray(targetW * targetH) { backgroundIdx.toByte() }
        val objs = toVectorPathObjects(result, 1, 0f, 0f, targetW.toFloat(), targetH.toFloat())
        return DesktopHardRasterizer.rasterizeAllToIndexBuffer(base, targetW, targetH, objs)
    }

    fun renderPreviewImage(
        result: DesktopVectorTraceResult,
        originalImg: BufferedImage,
        palette: ByteArray,
        mode: DesktopTracePreviewMode,
        maxPreviewDim: Int = 960,
    ): BufferedImage {
        val srcW = max(1, result.sourceWidth); val srcH = max(1, result.sourceHeight)
        val scale = min(1f, maxPreviewDim.toFloat() / max(srcW, srcH).toFloat())
        val pw = max(2, (srcW * scale).roundToInt()); val ph = max(2, (srcH * scale).roundToInt())
        if (mode == DesktopTracePreviewMode.ORIGINAL) return originalImg

        val out = BufferedImage(pw, ph, BufferedImage.TYPE_INT_ARGB)
        val g2 = out.createGraphics() as Graphics2D
        val sx = pw.toFloat() / srcW.toFloat(); val sy = ph.toFloat() / srcH.toFloat()
        when (mode) {
            DesktopTracePreviewMode.RESULT -> {
                g2.color = Color(255, 255, 255); g2.fillRect(0, 0, pw, ph)
                drawLayers(g2, result, palette, sx, sy, false, pw, ph)
            }
            DesktopTracePreviewMode.WIREFRAME -> {
                g2.color = Color(20, 24, 34); g2.fillRect(0, 0, pw, ph)
                drawLayers(g2, result, palette, sx, sy, true, pw, ph)
            }
            DesktopTracePreviewMode.SPLIT -> {
                val midX = pw / 2
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR)
                g2.setClip(0, 0, midX, ph)
                g2.drawImage(originalImg, 0, 0, pw, ph, null)
                g2.setClip(midX, 0, pw - midX, ph)
                g2.color = Color.WHITE; g2.fillRect(midX, 0, pw - midX, ph)
                drawLayers(g2, result, palette, sx, sy, false, pw, ph)
                g2.setClip(null)
                g2.color = Color(0, 212, 255)
                g2.stroke = BasicStroke(max(2f, pw * 0.004f))
                g2.draw(Line2D.Float(midX.toFloat(), 0f, midX.toFloat(), ph.toFloat()))
            }
            DesktopTracePreviewMode.ORIGINAL -> Unit
        }
        g2.dispose()
        return out
    }

    private fun drawLayers(
        g2: Graphics2D,
        result: DesktopVectorTraceResult,
        palette: ByteArray,
        sx: Float,
        sy: Float,
        wireframe: Boolean,
        cw: Int,
        ch: Int,
    ) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        val stroke = BasicStroke(max(1.3f, min(sx, sy) * 1.15f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        val nodeR = max(2f, min(cw, ch) * 0.0035f)
        for (layer in result.layers) {
            val ci = layer.photonColorIdx and 0xFF
            val o = ci * 3
            val r = if (o + 2 < palette.size) palette[o].toInt() and 0xFF else DesktopPalette.colorForIndex(ci).r
            val g = if (o + 2 < palette.size) palette[o + 1].toInt() and 0xFF else DesktopPalette.colorForIndex(ci).g
            val b = if (o + 2 < palette.size) palette[o + 2].toInt() and 0xFF else DesktopPalette.colorForIndex(ci).b
            g2.color = if (wireframe && r < 40 && g < 40 && b < 40) Color(220, 230, 245) else Color(r, g, b)
            val path = Path2D.Float(Path2D.WIND_EVEN_ODD)
            for (sp in layer.subpaths) {
                if (sp.segments.isEmpty()) continue
                path.moveTo((sp.startX * sx).toDouble(), (sp.startY * sy).toDouble())
                for (seg in sp.segments) {
                    if (seg.isCubic) path.curveTo(
                        (seg.c1x * sx).toDouble(), (seg.c1y * sy).toDouble(),
                        (seg.c2x * sx).toDouble(), (seg.c2y * sy).toDouble(),
                        (seg.x * sx).toDouble(), (seg.y * sy).toDouble(),
                    ) else path.lineTo((seg.x * sx).toDouble(), (seg.y * sy).toDouble())
                }
                if (sp.closed) path.closePath()
            }
            if (wireframe) { g2.stroke = stroke; g2.draw(path) } else g2.fill(path)
            if (wireframe && result.totalNodes <= 3500) {
                g2.color = Color(0, 229, 255)
                for (sp in layer.subpaths) for (seg in sp.segments) {
                    g2.fill(Ellipse2D.Float(seg.x * sx - nodeR, seg.y * sy - nodeR, nodeR * 2f, nodeR * 2f))
                }
            }
        }
    }

    fun exportToSvg(result: DesktopVectorTraceResult, palette: ByteArray): String {
        val sb = StringBuilder(result.totalCurves * 48 + 256)
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        sb.append(String.format(Locale.US, "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"%d\" height=\"%d\" viewBox=\"0 0 %d %d\">\n", result.sourceWidth, result.sourceHeight, result.sourceWidth, result.sourceHeight))
        for (layer in result.layers) {
            val ci = layer.photonColorIdx and 0xFF
            val o = ci * 3
            val r = if (o + 2 < palette.size) palette[o].toInt() and 0xFF else DesktopPalette.colorForIndex(ci).r
            val g = if (o + 2 < palette.size) palette[o + 1].toInt() and 0xFF else DesktopPalette.colorForIndex(ci).g
            val b = if (o + 2 < palette.size) palette[o + 2].toInt() and 0xFF else DesktopPalette.colorForIndex(ci).b
            val hex = String.format(Locale.US, "#%02X%02X%02X", r, g, b)
            sb.append("  <g id=\"photon_idx_").append(ci).append("\">\n")
            sb.append("    <path fill=\"").append(hex).append("\" fill-rule=\"evenodd\" d=\"")
            for (sp in layer.subpaths) {
                if (sp.segments.isEmpty()) continue
                sb.append("M").append(fmt(sp.startX)).append(' ').append(fmt(sp.startY))
                for (seg in sp.segments) {
                    if (seg.isCubic) {
                        sb.append(" C").append(fmt(seg.c1x)).append(' ').append(fmt(seg.c1y)).append(' ')
                            .append(fmt(seg.c2x)).append(' ').append(fmt(seg.c2y)).append(' ')
                            .append(fmt(seg.x)).append(' ').append(fmt(seg.y))
                    } else sb.append(" L").append(fmt(seg.x)).append(' ').append(fmt(seg.y))
                }
                if (sp.closed) sb.append(" Z ")
            }
            sb.append("\"/>\n  </g>\n")
        }
        sb.append("</svg>\n")
        return sb.toString()
    }

    private fun fmt(v: Float): String {
        val rounded = (v * 100f).roundToInt() / 100f
        return if (rounded == rounded.toInt().toFloat()) rounded.toInt().toString() else String.format(Locale.US, "%.2f", rounded)
    }

    private fun minComponentAreaForDetail(detail: Int, w: Int, h: Int): Int {
        val d = detail.coerceIn(0, 100)
        if (d >= 98) return 1
        val norm = 1f - (d / 100f)
        val scale = max(1f, (w * h) / (256f * 256f))
        return max(1, (norm * norm * 64f * min(4f, scale)).roundToInt())
    }

    private fun absorbSmallComponents(src: ByteArray, w: Int, h: Int, slotCount: Int, minArea: Int): ByteArray {
        val n = w * h; val out = src.copyOf(); val labels = IntArray(n); val stack = IntArray(n)
        val comp = ArrayList<Int>(minArea + 2); val hist = IntArray(max(1, slotCount)); var nextLbl = 0
        for (i in 0 until n) {
            if (labels[i] != 0) continue
            nextLbl++; val lbl = nextLbl; val v = src[i].toInt() and 0xFF
            comp.clear(); var store = true; var sp = 0
            stack[sp++] = i; labels[i] = lbl
            while (sp > 0) {
                val p = stack[--sp]
                if (store) { if (comp.size < minArea) comp.add(p) else store = false }
                val px = p % w; val py = p / w
                if (px > 0 && labels[p - 1] == 0 && (src[p - 1].toInt() and 0xFF) == v) { labels[p - 1] = lbl; stack[sp++] = p - 1 }
                if (px < w - 1 && labels[p + 1] == 0 && (src[p + 1].toInt() and 0xFF) == v) { labels[p + 1] = lbl; stack[sp++] = p + 1 }
                if (py > 0 && labels[p - w] == 0 && (src[p - w].toInt() and 0xFF) == v) { labels[p - w] = lbl; stack[sp++] = p - w }
                if (py < h - 1 && labels[p + w] == 0 && (src[p + w].toInt() and 0xFF) == v) { labels[p + w] = lbl; stack[sp++] = p + w }
            }
            if (!store || comp.size >= minArea) continue
            hist.fill(0)
            for (p in comp) {
                val px = p % w; val py = p / w
                if (px > 0 && labels[p - 1] != lbl) { val nv = src[p - 1].toInt() and 0xFF; if (nv < hist.size) hist[nv]++ }
                if (px < w - 1 && labels[p + 1] != lbl) { val nv = src[p + 1].toInt() and 0xFF; if (nv < hist.size) hist[nv]++ }
                if (py > 0 && labels[p - w] != lbl) { val nv = src[p - w].toInt() and 0xFF; if (nv < hist.size) hist[nv]++ }
                if (py < h - 1 && labels[p + w] != lbl) { val nv = src[p + w].toInt() and 0xFF; if (nv < hist.size) hist[nv]++ }
            }
            var best = -1; var bestCnt = 0
            for (s in hist.indices) if (hist[s] > bestCnt) { bestCnt = hist[s]; best = s }
            if (best >= 0 && best != v) for (p in comp) out[p] = best.toByte()
        }
        return out
    }

    internal fun extractBoundaryLoops(labels: IntArray, w: Int, h: Int, targetColor: Int): List<List<DesktopVec2>> {
        val vw = w + 1; val vh = h + 1; val outMask = ByteArray(vw * vh); var edgeCount = 0
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                if (labels[row + x] != targetColor) continue
                if (y == 0 || labels[row - w + x] != targetColor) { val vi = y * vw + x; outMask[vi] = (outMask[vi].toInt() or (1 shl DIR_E)).toByte(); edgeCount++ }
                if (x == w - 1 || labels[row + x + 1] != targetColor) { val vi = y * vw + x + 1; outMask[vi] = (outMask[vi].toInt() or (1 shl DIR_S)).toByte(); edgeCount++ }
                if (y == h - 1 || labels[row + w + x] != targetColor) { val vi = (y + 1) * vw + x + 1; outMask[vi] = (outMask[vi].toInt() or (1 shl DIR_W)).toByte(); edgeCount++ }
                if (x == 0 || labels[row + x - 1] != targetColor) { val vi = (y + 1) * vw + x; outMask[vi] = (outMask[vi].toInt() or (1 shl DIR_N)).toByte(); edgeCount++ }
            }
        }
        if (edgeCount == 0) return emptyList()
        val dx = intArrayOf(1, 0, -1, 0); val dy = intArrayOf(0, 1, 0, -1)
        val loops = ArrayList<List<DesktopVec2>>()
        for (startVi in outMask.indices) {
            while (outMask[startVi].toInt() != 0) {
                val mask0 = outMask[startVi].toInt()
                var dir = 0; while (dir < 4 && (mask0 and (1 shl dir)) == 0) dir++
                if (dir >= 4) break
                val startX = startVi % vw; val startY = startVi / vw
                var cx = startX; var cy = startY; var curDir = dir; var prevDir = -1
                val rawPts = ArrayList<DesktopVec2>(32); var safety = edgeCount + 4
                while (safety-- > 0) {
                    val vi = cy * vw + cx; val bit = 1 shl curDir
                    if ((outMask[vi].toInt() and bit) == 0) break
                    outMask[vi] = (outMask[vi].toInt() and bit.inv()).toByte()
                    if (curDir != prevDir) { rawPts.add(DesktopVec2(cx.toFloat(), cy.toFloat())); prevDir = curDir }
                    cx += dx[curDir]; cy += dy[curDir]
                    if (cx == startX && cy == startY) break
                    val avail = outMask[cy * vw + cx].toInt()
                    if (avail == 0) break
                    val right = (curDir + 1) and 3; val straight = curDir; val left = (curDir + 3) and 3; val back = (curDir + 2) and 3
                    curDir = when {
                        (avail and (1 shl right)) != 0 -> right
                        (avail and (1 shl straight)) != 0 -> straight
                        (avail and (1 shl left)) != 0 -> left
                        else -> back
                    }
                }
                if (rawPts.size >= 3 && abs((rawPts[0].x - rawPts.last().x) * (rawPts[1].y - rawPts.last().y) - (rawPts[0].y - rawPts.last().y) * (rawPts[1].x - rawPts.last().x)) < 1e-4f) {
                    rawPts.removeAt(0)
                }
                if (rawPts.size >= 3) loops.add(rawPts)
            }
        }
        return loops
    }

    private fun signedArea(pts: List<DesktopVec2>): Float {
        var area = 0f
        for (i in pts.indices) { val a = pts[i]; val b = pts[(i + 1) % pts.size]; area += a.x * b.y - b.x * a.y }
        return area * 0.5f
    }

    private fun simplifyClosedPolygonRDP(pts: List<DesktopVec2>, epsilon: Float): List<DesktopVec2> {
        val n = pts.size
        if (n <= 4 || epsilon <= 0.05f) return pts
        var idxA = 0; var maxD = -1f
        for (i in 1 until n) { val dx = pts[i].x - pts[0].x; val dy = pts[i].y - pts[0].y; val d = dx * dx + dy * dy; if (d > maxD) { maxD = d; idxA = i } }
        var idxB = 0; maxD = -1f
        for (i in 0 until n) { val dx = pts[i].x - pts[idxA].x; val dy = pts[i].y - pts[idxA].y; val d = dx * dx + dy * dy; if (d > maxD) { maxD = d; idxB = i } }
        if (idxA == idxB) return pts
        val c1 = ArrayList<DesktopVec2>(); var cur = idxA; while (true) { c1.add(pts[cur]); if (cur == idxB) break; cur = (cur + 1) % n }
        val c2 = ArrayList<DesktopVec2>(); cur = idxB; while (true) { c2.add(pts[cur]); if (cur == idxA) break; cur = (cur + 1) % n }
        val s1 = rdpOpen(c1, epsilon); val s2 = rdpOpen(c2, epsilon)
        val merged = ArrayList<DesktopVec2>(s1.size + s2.size)
        for (i in 0 until s1.size - 1) merged.add(s1[i])
        for (i in 0 until s2.size - 1) merged.add(s2[i])
        return if (merged.size >= 3) merged else pts
    }

    private fun rdpOpen(chain: List<DesktopVec2>, epsilon: Float): List<DesktopVec2> {
        val n = chain.size; if (n <= 2) return chain
        val keep = BooleanArray(n); keep[0] = true; keep[n - 1] = true
        val stS = IntArray(n + 4); val stE = IntArray(n + 4); var sp = 0
        stS[sp] = 0; stE[sp] = n - 1; sp++
        val epsSq = epsilon * epsilon
        while (sp > 0) {
            sp--; val s = stS[sp]; val e = stE[sp]; if (e - s <= 1) continue
            val a = chain[s]; val b = chain[e]; val abx = b.x - a.x; val aby = b.y - a.y; val abL = abx * abx + aby * aby
            var bestI = -1; var bestD = -1f
            for (i in s + 1 until e) {
                val p = chain[i]
                val d = if (abL < 1e-6f) (p.x - a.x) * (p.x - a.x) + (p.y - a.y) * (p.y - a.y)
                else { val cr = (p.x - a.x) * aby - (p.y - a.y) * abx; (cr * cr) / abL }
                if (d > bestD) { bestD = d; bestI = i }
            }
            if (bestI > s && bestD > epsSq) {
                keep[bestI] = true
                stS[sp] = s; stE[sp] = bestI; sp++
                stS[sp] = bestI; stE[sp] = e; sp++
            }
        }
        return chain.filterIndexed { i, _ -> keep[i] }
    }

    private fun detectCorners(pts: List<DesktopVec2>, thresholdDeg: Float): BooleanArray {
        val n = pts.size; val corners = BooleanArray(n); if (n < 3) return corners
        val th = (thresholdDeg * PI / 180.0).toFloat()
        for (i in 0 until n) {
            val prev = pts[(i - 1 + n) % n]; val curr = pts[i]; val next = pts[(i + 1) % n]
            val v1x = curr.x - prev.x; val v1y = curr.y - prev.y; val v2x = next.x - curr.x; val v2y = next.y - curr.y
            val l1 = hypot(v1x.toDouble(), v1y.toDouble()).toFloat(); val l2 = hypot(v2x.toDouble(), v2y.toDouble()).toFloat()
            if (l1 < 1e-4f || l2 < 1e-4f) { corners[i] = true; continue }
            val dot = ((v1x * v2x + v1y * v2y) / (l1 * l2)).coerceIn(-1f, 1f)
            corners[i] = acos(dot.toDouble()).toFloat() >= th
        }
        return corners
    }

    private fun smoothClosedPolygonPreservingCorners(pts: List<DesktopVec2>, isCorner: BooleanArray, passes: Int): List<DesktopVec2> {
        val n = pts.size; if (n < 4 || passes <= 0) return pts
        var cur = pts
        val lambda = 0.36f; val mu = -0.32f
        repeat(passes) {
            val s1 = List(n) { i ->
                if (isCorner[i]) cur[i] else {
                    val p = cur[(i - 1 + n) % n]; val c = cur[i]; val nx = cur[(i + 1) % n]
                    DesktopVec2(c.x + lambda * (0.5f * (p.x + nx.x) - c.x), c.y + lambda * (0.5f * (p.y + nx.y) - c.y))
                }
            }
            cur = List(n) { i ->
                if (isCorner[i]) s1[i] else {
                    val p = s1[(i - 1 + n) % n]; val c = s1[i]; val nx = s1[(i + 1) % n]
                    DesktopVec2(c.x + mu * (0.5f * (p.x + nx.x) - c.x), c.y + mu * (0.5f * (p.y + nx.y) - c.y))
                }
            }
        }
        return cur
    }

    private fun fitCubicBezierSubpath(pts: List<DesktopVec2>, isCorner: BooleanArray, tension: Float, useCurves: Boolean, sx: Float, sy: Float): DesktopVectorSubpath {
        val n = pts.size; val start = pts[0]
        if (!useCurves || n < 3) {
            return DesktopVectorSubpath(start.x * sx, start.y * sy, (1..n).map { DesktopPathSegment(pts[it % n].x * sx, pts[it % n].y * sy) }, true)
        }
        val tx = FloatArray(n); val ty = FloatArray(n)
        for (i in 0 until n) if (!isCorner[i]) {
            val p = pts[(i - 1 + n) % n]; val nx = pts[(i + 1) % n]
            val dx = nx.x - p.x; val dy = nx.y - p.y; val l = hypot(dx.toDouble(), dy.toDouble()).toFloat()
            if (l > 1e-4f) { tx[i] = dx / l; ty[i] = dy / l }
        }
        val segs = ArrayList<DesktopPathSegment>(n)
        for (i in 0 until n) {
            val j = (i + 1) % n; val p0 = pts[i]; val p3 = pts[j]
            val dx = p3.x - p0.x; val dy = p3.y - p0.y; val segLen = hypot(dx.toDouble(), dy.toDouble()).toFloat()
            if ((isCorner[i] && isCorner[j]) || segLen < 0.75f) segs.add(DesktopPathSegment(p3.x * sx, p3.y * sy))
            else {
                val hl = (segLen * tension).coerceAtMost(segLen * 0.42f)
                val c1x = if (isCorner[i]) p0.x + dx * 0.30f else p0.x + tx[i] * hl
                val c1y = if (isCorner[i]) p0.y + dy * 0.30f else p0.y + ty[i] * hl
                val c2x = if (isCorner[j]) p3.x - dx * 0.30f else p3.x - tx[j] * hl
                val c2y = if (isCorner[j]) p3.y - dy * 0.30f else p3.y - ty[j] * hl
                segs.add(DesktopPathSegment(p3.x * sx, p3.y * sy, c1x * sx, c1y * sy, c2x * sx, c2y * sy, true))
            }
        }
        return DesktopVectorSubpath(start.x * sx, start.y * sy, segs, true)
    }
}

/**
 * Estudio PowerTRACE para Windows Desktop: presets, sliders en vivo, 4 vistas previas,
 * eliminación de fondo, exportación SVG real, inserción de capas vectoriales o rasterización BMP 8-bit.
 */
class DesktopVectorizeDialog(
    owner: Frame,
    initialDraft: DesktopPreparedOverlayImport,
    private val palette: ByteArray,
    private val onApplyAsBaseBmp: (ByteArray, Int, Int) -> Unit,
    private val onInsertVectorLayers: (List<DesktopVectorPathObj>) -> Unit,
) : JDialog(owner, "PowerTRACE · " + dtr("Vectorizar"), true) {

    private var draft = initialDraft
    private var params = DesktopTraceParams()
    private var previewMode = DesktopTracePreviewMode.SPLIT
    private var lastTrace: DesktopVectorTraceResult? = null
    private var workerGen = 0

    private val previewPanel = ZoomableImagePanel()
    private val telemetryLabel = JLabel("Calculando vectorización…")
    private val slotsPanel = JPanel().apply { layout = BoxLayout(this, BoxLayout.Y_AXIS) }

    init {
        val tc = DesktopThemeManager.colors
        setSize(1120, 760)
        minimumSize = Dimension(880, 600)
        setLocationRelativeTo(owner)
        layout = BorderLayout()
        contentPane.background = tc.bg

        val left = JPanel(BorderLayout(6, 6)).apply {
            background = tc.bg
            border = BorderFactory.createEmptyBorder(8, 8, 8, 4)
        }
        val viewBar = JPanel(FlowLayout(FlowLayout.LEFT, 5, 4)).apply { background = tc.surface }
        val modeBtns = ArrayList<Pair<FlatButton, DesktopTracePreviewMode>>()
        fun refreshModes() {
            for ((b, m) in modeBtns) {
                b.fillColor = if (previewMode == m) tc.accentBg else tc.surfaceElevated
                b.foreground = if (previewMode == m) Color.WHITE else tc.textPrimary
                b.strokeColor = if (previewMode == m) tc.accent else tc.border
            }
        }
        for (m in DesktopTracePreviewMode.entries) {
            val b = FlatButton(dtr(m.label), bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
                addActionListener { previewMode = m; refreshModes(); rerenderPreviewOnly() }
            }
            modeBtns.add(b to m)
            viewBar.add(b)
        }
        viewBar.add(FlatButton(dtr("Ajustar"), bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
            addActionListener { previewPanel.resetView() }
        })
        refreshModes()
        telemetryLabel.foreground = tc.accent
        telemetryLabel.font = Font("Consolas", Font.BOLD, 12)
        telemetryLabel.border = BorderFactory.createEmptyBorder(4, 6, 4, 6)
        left.add(viewBar, BorderLayout.NORTH)
        left.add(previewPanel, BorderLayout.CENTER)
        left.add(telemetryLabel, BorderLayout.SOUTH)

        val right = JPanel(BorderLayout(0, 8)).apply {
            background = tc.surface
            border = BorderFactory.createEmptyBorder(10, 12, 10, 12)
        }
        val ctrl = JPanel().apply { layout = BoxLayout(this, BoxLayout.Y_AXIS); isOpaque = false }
        ctrl.add(JLabel("Presets PowerTRACE:").apply { foreground = tc.accent; font = Font("Segoe UI", Font.BOLD, 12); alignmentX = LEFT_ALIGNMENT })
        val presetFlow = JPanel(FlowLayout(FlowLayout.LEFT, 4, 4)).apply { isOpaque = false; alignmentX = LEFT_ALIGNMENT }

        val colorsLbl = JLabel("Colores: ${params.maxColors}").apply { foreground = tc.textPrimary; alignmentX = LEFT_ALIGNMENT }
        val colorsSl = JSlider(2, 12, params.maxColors).apply { isOpaque = false; alignmentX = LEFT_ALIGNMENT }
        val detailLbl = JLabel("Detalle: ${params.detail}").apply { foreground = tc.textPrimary; alignmentX = LEFT_ALIGNMENT }
        val detailSl = JSlider(0, 100, params.detail).apply { isOpaque = false; alignmentX = LEFT_ALIGNMENT }
        val smoothLbl = JLabel("Suavizado: ${params.smoothing}").apply { foreground = tc.textPrimary; alignmentX = LEFT_ALIGNMENT }
        val smoothSl = JSlider(0, 100, params.smoothing).apply { isOpaque = false; alignmentX = LEFT_ALIGNMENT }
        val cornerLbl = JLabel("Esquinas: ${params.cornerSmoothness}").apply { foreground = tc.textPrimary; alignmentX = LEFT_ALIGNMENT }
        val cornerSl = JSlider(0, 100, params.cornerSmoothness).apply { isOpaque = false; alignmentX = LEFT_ALIGNMENT }
        val bgChk = JCheckBox("Eliminar color de fondo automáticamente", params.removeBackground).apply {
            isOpaque = false; foreground = tc.textPrimary; alignmentX = LEFT_ALIGNMENT
        }

        val presetBtns = ArrayList<FlatButton>()
        for (preset in DesktopTracePreset.entries) {
            val b = FlatButton(preset.label, bg = if (preset == params.preset) tc.accentBg else tc.surfaceElevated, fg = if (preset == params.preset) Color.WHITE else tc.textPrimary, borderColor = if (preset == params.preset) tc.accent else tc.border, cornerRadius = 6).apply {
                margin = java.awt.Insets(3, 7, 3, 7)
                addActionListener {
                    params = DesktopTraceParams(preset)
                    colorsSl.value = params.maxColors; detailSl.value = params.detail
                    smoothSl.value = params.smoothing; cornerSl.value = params.cornerSmoothness
                    bgChk.isSelected = params.removeBackground
                    presetBtns.forEach { pb ->
                        val a = pb.text == preset.label
                        pb.fillColor = if (a) tc.accentBg else tc.surfaceElevated
                        pb.foreground = if (a) Color.WHITE else tc.textPrimary
                    }
                    reprocessColorsAndTrace()
                }
            }
            presetBtns.add(b)
            presetFlow.add(b)
        }
        ctrl.add(presetFlow)
        ctrl.add(colorsLbl); ctrl.add(colorsSl)
        ctrl.add(detailLbl); ctrl.add(detailSl)
        ctrl.add(smoothLbl); ctrl.add(smoothSl)
        ctrl.add(cornerLbl); ctrl.add(cornerSl)
        ctrl.add(bgChk)

        colorsSl.addChangeListener { colorsLbl.text = "Colores: ${colorsSl.value}"; if (!colorsSl.valueIsAdjusting) { params = params.copy(maxColors = colorsSl.value); reprocessColorsAndTrace() } }
        detailSl.addChangeListener { detailLbl.text = "Detalle: ${detailSl.value}"; if (!detailSl.valueIsAdjusting) { params = params.copy(detail = detailSl.value); traceAsync() } }
        smoothSl.addChangeListener { smoothLbl.text = "Suavizado: ${smoothSl.value}"; if (!smoothSl.valueIsAdjusting) { params = params.copy(smoothing = smoothSl.value); traceAsync() } }
        cornerSl.addChangeListener { cornerLbl.text = "Esquinas: ${cornerSl.value}"; if (!cornerSl.valueIsAdjusting) { params = params.copy(cornerSmoothness = cornerSl.value); traceAsync() } }
        bgChk.addActionListener {
            params = params.copy(removeBackground = bgChk.isSelected)
            applyAutoBackgroundFlag()
            rebuildSlots()
            traceAsync()
        }

        slotsPanel.background = tc.bg
        right.add(ctrl, BorderLayout.NORTH)
        right.add(JScrollPane(slotsPanel).apply { border = BorderFactory.createLineBorder(tc.border, 1); viewport.background = tc.bg }, BorderLayout.CENTER)
        add(JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right).apply { resizeWeight = 0.62; dividerLocation = 680; border = null }, BorderLayout.CENTER)

        val footer = JPanel(FlowLayout(FlowLayout.RIGHT, 8, 8)).apply {
            background = tc.surface
            border = BorderFactory.createMatteBorder(1, 0, 0, 0, tc.border)
        }
        footer.add(FlatButton(dtr("Exportar SVG"), bg = Color(124, 58, 237), borderColor = Color(196, 181, 253)).apply {
            addActionListener {
                val res = lastTrace ?: return@addActionListener
                val fc = JFileChooser().apply {
                    dialogTitle = "Exportar SVG"
                    fileFilter = FileNameExtensionFilter("SVG Vector (*.svg)", "svg")
                    selectedFile = File(draft.sourceName.substringBeforeLast('.') + ".svg")
                }
                if (fc.showSaveDialog(this@DesktopVectorizeDialog) == JFileChooser.APPROVE_OPTION) {
                    var f = fc.selectedFile
                    if (!f.name.endsWith(".svg", ignoreCase = true)) f = File(f.parentFile, f.name + ".svg")
                    f.writeText(DesktopVectorTracerEngine.exportToSvg(res, palette), Charsets.UTF_8)
                    JOptionPane.showMessageDialog(this@DesktopVectorizeDialog, "SVG guardado en:\n${f.absolutePath}")
                }
            }
        })
        footer.add(FlatButton("Aplicar como BMP Base", bg = tc.accentBg, borderColor = tc.accent).apply {
            addActionListener {
                val res = lastTrace ?: return@addActionListener
                val buf = DesktopVectorTracerEngine.rasterizeTraceToIndexBuffer(res, draft.targetWidth, draft.targetHeight, 5)
                onApplyAsBaseBmp(buf, draft.targetWidth, draft.targetHeight)
                dispose()
            }
        })
        footer.add(FlatButton("Insertar Capas Vectoriales", bg = Color(5, 150, 105), borderColor = Color(52, 211, 153)).apply {
            addActionListener {
                val res = lastTrace ?: return@addActionListener
                val objs = DesktopVectorTracerEngine.toVectorPathObjects(res, 1, 0f, 0f, draft.targetWidth.toFloat(), draft.targetHeight.toFloat())
                onInsertVectorLayers(objs)
                dispose()
            }
        })
        footer.add(FlatButton(dtr("Cancelar"), bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
            addActionListener { dispose() }
        })
        add(footer, BorderLayout.SOUTH)

        applyAutoBackgroundFlag()
        rebuildSlots()
        traceAsync()
    }

    private fun applyAutoBackgroundFlag() {
        val bgId = DesktopVectorTracerEngine.detectBackgroundSlotId(draft.slotMap, draft.rawWidth, draft.rawHeight, draft.slots.size)
        if (bgId != null) {
            draft = draft.copy(slots = draft.slots.map { s -> if (s.slotId == bgId) s.copy(transparent = params.removeBackground) else s })
        }
    }

    private fun reprocessColorsAndTrace() {
        if (!draft.isNative8BitBmp && draft.rawPixelsArgb != null) {
            draft = DesktopImageImportProcessor.reprocessNonBmp(draft, params.maxColors, params.enhance, true)
            applyAutoBackgroundFlag()
            rebuildSlots()
        }
        traceAsync()
    }

    private fun traceAsync() {
        val gen = ++workerGen
        telemetryLabel.text = "Trazando curvas Bézier…"
        val d = draft; val p = params; val m = previewMode
        object : SwingWorker<Pair<DesktopVectorTraceResult, BufferedImage>, Unit>() {
            override fun doInBackground(): Pair<DesktopVectorTraceResult, BufferedImage> {
                val res = DesktopVectorTracerEngine.trace(d, p, useTargetSize = true)
                val orig = d.buildPreviewBufferedImage(palette)
                val prev = DesktopVectorTracerEngine.renderPreviewImage(res, orig, palette, m)
                return res to prev
            }
            override fun done() {
                if (gen != workerGen) return
                val (res, img) = runCatching { get() }.getOrNull() ?: return
                lastTrace = res
                previewPanel.setImage(img)
                telemetryLabel.text = "${res.layers.size} capas · ${res.totalCurves} curvas · ${res.totalNodes} nodos · ${res.elapsedMs} ms"
            }
        }.execute()
    }

    private fun rerenderPreviewOnly() {
        val res = lastTrace ?: return
        val orig = draft.buildPreviewBufferedImage(palette)
        previewPanel.setImage(DesktopVectorTracerEngine.renderPreviewImage(res, orig, palette, previewMode))
    }

    private fun rebuildSlots() {
        val tc = DesktopThemeManager.colors
        slotsPanel.removeAll()
        for (slot in draft.slots) {
            val c = DesktopPalette.colorForIndex(slot.mappedPhotonIdx)
            val row = JPanel(BorderLayout(6, 0)).apply {
                background = tc.surfaceElevated
                border = BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, tc.border),
                    BorderFactory.createEmptyBorder(4, 8, 4, 8),
                )
                maximumSize = Dimension(390, 34)
                alignmentX = LEFT_ALIGNMENT
            }
            val left = JPanel(FlowLayout(FlowLayout.LEFT, 5, 0)).apply { isOpaque = false }
            left.add(JPanel().apply { background = c.awtColor; preferredSize = Dimension(16, 16); border = BorderFactory.createLineBorder(Color.WHITE) })
            left.add(JLabel("#${c.idx} ${c.name} (${String.format("%.1f", slot.pixelPercent)}%)").apply {
                foreground = tc.textPrimary; font = Font("Segoe UI", Font.PLAIN, 11)
            })
            val chk = JCheckBox("Fondo / Ocultar", slot.transparent).apply {
                isOpaque = false; foreground = tc.textMuted; font = Font("Segoe UI", Font.PLAIN, 10)
                addActionListener {
                    draft = draft.copy(slots = draft.slots.map { if (it.slotId == slot.slotId) it.copy(transparent = isSelected) else it })
                    traceAsync()
                }
            }
            row.add(left, BorderLayout.CENTER); row.add(chk, BorderLayout.EAST)
            slotsPanel.add(row)
        }
        slotsPanel.revalidate(); slotsPanel.repaint()
    }
}
