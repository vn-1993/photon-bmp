package dev.frijol.photonbmp.desktop

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Rasterizador 8-bit exacto (ZERO anti-aliasing) para Photon Desktop JVM:
 * soporta los 8 tipos de objetos vectoriales, curvas Bézier cúbicas (Even-Odd),
 * imágenes overlay rotadas/espejadas con transparencia, patterns en mosaico,
 * colores protegidos y relleno de área/global con barreras vectoriales.
 */
object DesktopHardRasterizer {

    fun rasterizeAllToIndexBuffer(
        baseIdx: ByteArray,
        width: Int,
        height: Int,
        objects: List<DesktopVectorObject>,
        protectedColors: Set<Int> = emptySet(),
    ): ByteArray {
        val out = baseIdx.copyOf()
        val protectedMask = BooleanArray(256)
        for (c in protectedColors) if (c in 0..255) protectedMask[c] = true
        val hasProtection = protectedColors.isNotEmpty()

        fun canWrite(pos: Int): Boolean =
            !hasProtection || !protectedMask[baseIdx[pos].toInt() and 0xFF]

        fun paintPixel(x: Int, y: Int, solidIdx: Int, pat: DesktopPatternFillSpec?) {
            if (x !in 0 until width || y !in 0 until height) return
            val pos = y * width + x
            if (!canWrite(pos)) return
            val ci = if (pat != null) {
                pat.pattern.sampleColorIndex(x, y, pat.color1Idx, pat.color2Idx, pat.transparentBg)
            } else solidIdx
            if (ci != null) out[pos] = ci.toByte()
        }

        fun drawDisk(cx: Float, cy: Float, r: Float, solidIdx: Int, pat: DesktopPatternFillSpec?) {
            val ix = cx.roundToInt()
            val iy = cy.roundToInt()
            if (r <= 0.6f) { paintPixel(ix, iy, solidIdx, pat); return }
            val ir = ceil(r).toInt()
            val r2 = r * r
            for (dy in -ir..ir) {
                val y = iy + dy
                if (y !in 0 until height) continue
                val rem = r2 - dy * dy
                val dxMax = floor(sqrt(max(0f, rem).toDouble())).toInt()
                for (x in max(0, ix - dxMax)..min(width - 1, ix + dxMax)) paintPixel(x, y, solidIdx, pat)
            }
        }

        fun drawLineHard(x0: Float, y0: Float, x1: Float, y1: Float, strokeW: Int, solidIdx: Int, pat: DesktopPatternFillSpec?) {
            val r = max(0.5f, strokeW / 2f)
            val dx = x1 - x0; val dy = y1 - y0
            val steps = max(1, ceil(hypot(dx.toDouble(), dy.toDouble())).toInt())
            for (i in 0..steps) {
                val t = i.toFloat() / steps.toFloat()
                drawDisk(x0 + dx * t, y0 + dy * t, r, solidIdx, pat)
            }
        }

        for (o in objects) {
            if (o.hidden) continue
            val ci = o.colorIdx
            val sw = max(1, o.strokeWidth)
            val pat = o.patternFill

            when (o) {
                is DesktopLineObj -> drawLineHard(o.x1, o.y1, o.x2, o.y2, sw, ci, pat)
                is DesktopCurveObj -> {
                    val approxLen = hypot((o.cx - o.x1).toDouble(), (o.cy - o.y1).toDouble()) +
                        hypot((o.x2 - o.cx).toDouble(), (o.y2 - o.cy).toDouble())
                    val steps = max(16, ceil(approxLen).toInt())
                    var px = o.x1; var py = o.y1
                    for (i in 1..steps) {
                        val t = i.toFloat() / steps.toFloat(); val mt = 1f - t
                        val x = mt * mt * o.x1 + 2f * mt * t * o.cx + t * t * o.x2
                        val y = mt * mt * o.y1 + 2f * mt * t * o.cy + t * t * o.y2
                        drawLineHard(px, py, x, y, sw, ci, pat)
                        px = x; py = y
                    }
                }
                is DesktopFreehandObj -> {
                    val pts = DesktopVectorGeometry.getTransformedPoints(o)
                    if (pts.size == 1) drawDisk(pts[0].x, pts[0].y, sw / 2f, ci, pat)
                    else for (i in 1 until pts.size) drawLineHard(pts[i - 1].x, pts[i - 1].y, pts[i].x, pts[i].y, sw, ci, pat)
                }
                is DesktopRectObj -> {
                    val cx = o.x + o.w / 2f; val cy = o.y + o.h / 2f
                    val cosR = cos(o.rot.toDouble()).toFloat(); val sinR = sin(o.rot.toDouble()).toFloat()
                    val hw = abs(o.w) / 2f; val hh = abs(o.h) / 2f
                    val corners = listOf(DesktopVec2(-hw, -hh), DesktopVec2(hw, -hh), DesktopVec2(hw, hh), DesktopVec2(-hw, hh))
                        .map { (lx, ly) -> DesktopVec2(cx + lx * cosR - ly * sinR, cy + lx * sinR + ly * cosR) }
                    if (o.filled) {
                        val minX = max(0, floor(corners.minOf { it.x }.toDouble()).toInt())
                        val maxX = min(width - 1, ceil(corners.maxOf { it.x }.toDouble()).toInt())
                        val minY = max(0, floor(corners.minOf { it.y }.toDouble()).toInt())
                        val maxY = min(height - 1, ceil(corners.maxOf { it.y }.toDouble()).toInt())
                        for (y in minY..maxY) {
                            val dy = y - cy
                            for (x in minX..maxX) {
                                val dx = x - cx
                                val lx = dx * cosR + dy * sinR
                                val ly = -dx * sinR + dy * cosR
                                if (lx >= -hw && lx <= hw && ly >= -hh && ly <= hh) paintPixel(x, y, ci, pat)
                            }
                        }
                    } else {
                        for (i in 0 until 4) {
                            val a = corners[i]; val b = corners[(i + 1) % 4]
                            drawLineHard(a.x, a.y, b.x, b.y, sw, ci, pat)
                        }
                    }
                }
                is DesktopEllipseObj -> {
                    val cx = o.x + o.w / 2f; val cy = o.y + o.h / 2f
                    val rx = max(1f, abs(o.w) / 2f); val ry = max(1f, abs(o.h) / 2f)
                    val cosR = cos(o.rot.toDouble()).toFloat(); val sinR = sin(o.rot.toDouble()).toFloat()
                    val rad = ceil(hypot(rx.toDouble(), ry.toDouble()) + sw).toInt()
                    val rxIn = max(0f, rx - sw); val ryIn = max(0f, ry - sw)
                    val rx2 = rx * rx; val ry2 = ry * ry
                    val rxIn2 = rxIn * rxIn; val ryIn2 = ryIn * ryIn
                    for (y in max(0, floor((cy - rad).toDouble()).toInt())..min(height - 1, ceil((cy + rad).toDouble()).toInt())) {
                        val dy = y - cy
                        for (x in max(0, floor((cx - rad).toDouble()).toInt())..min(width - 1, ceil((cx + rad).toDouble()).toInt())) {
                            val dx = x - cx
                            val lx = dx * cosR + dy * sinR; val ly = -dx * sinR + dy * cosR
                            if ((lx * lx) / rx2 + (ly * ly) / ry2 <= 1f) {
                                if (o.filled || rxIn <= 0f || ryIn <= 0f) paintPixel(x, y, ci, pat)
                                else if ((lx * lx) / rxIn2 + (ly * ly) / ryIn2 >= 1f) paintPixel(x, y, ci, pat)
                            }
                        }
                    }
                }
                is DesktopTriangleObj -> {
                    val cx = o.x + o.w / 2f; val cy = o.y + o.h / 2f
                    val hw = o.w / 2f; val hh = o.h / 2f
                    val cosR = cos(o.rot.toDouble()).toFloat(); val sinR = sin(o.rot.toDouble()).toFloat()
                    val pts = listOf(DesktopVec2(0f, -hh), DesktopVec2(hw, hh), DesktopVec2(-hw, hh))
                        .map { (lx, ly) -> DesktopVec2(cx + lx * cosR - ly * sinR, cy + lx * sinR + ly * cosR) }
                    if (o.filled) {
                        fun sign(p1x: Float, p1y: Float, p2: DesktopVec2, p3: DesktopVec2) =
                            (p1x - p3.x) * (p2.y - p3.y) - (p2.x - p3.x) * (p1y - p3.y)
                        for (y in max(0, floor(pts.minOf { it.y }.toDouble()).toInt())..min(height - 1, ceil(pts.maxOf { it.y }.toDouble()).toInt())) {
                            val yf = y.toFloat()
                            for (x in max(0, floor(pts.minOf { it.x }.toDouble()).toInt())..min(width - 1, ceil(pts.maxOf { it.x }.toDouble()).toInt())) {
                                val xf = x.toFloat()
                                val d1 = sign(xf, yf, pts[0], pts[1])
                                val d2 = sign(xf, yf, pts[1], pts[2])
                                val d3 = sign(xf, yf, pts[2], pts[0])
                                val hasNeg = d1 < 0f || d2 < 0f || d3 < 0f
                                val hasPos = d1 > 0f || d2 > 0f || d3 > 0f
                                if (!(hasNeg && hasPos)) paintPixel(x, y, ci, pat)
                            }
                        }
                    } else {
                        drawLineHard(pts[0].x, pts[0].y, pts[1].x, pts[1].y, sw, ci, pat)
                        drawLineHard(pts[1].x, pts[1].y, pts[2].x, pts[2].y, sw, ci, pat)
                        drawLineHard(pts[2].x, pts[2].y, pts[0].x, pts[0].y, sw, ci, pat)
                    }
                }
                is DesktopImageOverlayObj -> {
                    val cx = o.x + o.w / 2f; val cy = o.y + o.h / 2f
                    val cosR = cos(o.rot.toDouble()).toFloat(); val sinR = sin(o.rot.toDouble()).toFloat()
                    val hw = max(0.5f, abs(o.w) / 2f); val hh = max(0.5f, abs(o.h) / 2f)
                    val corners = listOf(DesktopVec2(-hw, -hh), DesktopVec2(hw, -hh), DesktopVec2(hw, hh), DesktopVec2(-hw, hh))
                        .map { (lx, ly) -> DesktopVec2(cx + lx * cosR - ly * sinR, cy + lx * sinR + ly * cosR) }
                    val minX = max(0, floor(corners.minOf { it.x }.toDouble()).toInt())
                    val maxX = min(width - 1, ceil(corners.maxOf { it.x }.toDouble()).toInt())
                    val minY = max(0, floor(corners.minOf { it.y }.toDouble()).toInt())
                    val maxY = min(height - 1, ceil(corners.maxOf { it.y }.toDouble()).toInt())
                    val fullW = hw * 2f; val fullH = hh * 2f
                    for (y in minY..maxY) {
                        val dy = (y + 0.5f) - cy; val row = y * width
                        for (x in minX..maxX) {
                            val pos = row + x
                            if (!canWrite(pos)) continue
                            val dx = (x + 0.5f) - cx
                            val lx = dx * cosR + dy * sinR; val ly = -dx * sinR + dy * cosR
                            if (lx >= -hw && lx < hw && ly >= -hh && ly < hh) {
                                var u = (lx + hw) / fullW; if (o.flippedX) u = 1f - u
                                var v = (ly + hh) / fullH; if (o.flippedY) v = 1f - v
                                val sx = floor((u * o.srcWidth).toDouble()).toInt().coerceIn(0, o.srcWidth - 1)
                                val sy = floor((v * o.srcHeight).toDouble()).toInt().coerceIn(0, o.srcHeight - 1)
                                val sp = sy * o.srcWidth + sx
                                if (o.transparentMask[sp].toInt() == 0) out[pos] = o.colorIndices[sp]
                            }
                        }
                    }
                }
                is DesktopVectorPathObj -> {
                    val polys = flattenVectorPathWorld(o)
                    if (o.filled) fillPolygonsEvenOdd(polys, width, height) { px, py -> paintPixel(px, py, ci, pat) }
                    else {
                        for (poly in polys) {
                            if (poly.size < 2) continue
                            for (i in poly.indices) {
                                val a = poly[i]; val b = poly[(i + 1) % poly.size]
                                drawLineHard(a.x, a.y, b.x, b.y, sw, ci, pat)
                            }
                        }
                    }
                }
            }
        }
        return out
    }

    private fun flattenVectorPathWorld(o: DesktopVectorPathObj): List<List<DesktopVec2>> {
        val result = ArrayList<List<DesktopVec2>>(o.subpaths.size)
        for (sp in o.subpaths) {
            if (sp.segments.isEmpty()) continue
            val pts = ArrayList<DesktopVec2>(sp.segments.size * 4 + 2)
            var p0 = DesktopVectorGeometry.transformPathPoint(o, sp.startX, sp.startY)
            pts.add(p0)
            for (seg in sp.segments) {
                val p3 = DesktopVectorGeometry.transformPathPoint(o, seg.x, seg.y)
                if (!seg.isCubic) {
                    pts.add(p3); p0 = p3
                } else {
                    val p1 = DesktopVectorGeometry.transformPathPoint(o, seg.c1x, seg.c1y)
                    val p2 = DesktopVectorGeometry.transformPathPoint(o, seg.c2x, seg.c2y)
                    val approxLen = hypot((p1.x - p0.x).toDouble(), (p1.y - p0.y).toDouble()) +
                        hypot((p2.x - p1.x).toDouble(), (p2.y - p1.y).toDouble()) +
                        hypot((p3.x - p2.x).toDouble(), (p3.y - p2.y).toDouble())
                    val steps = (approxLen / 2.5).toInt().coerceIn(4, 48)
                    for (k in 1..steps) {
                        val t = k.toFloat() / steps.toFloat(); val mt = 1f - t
                        val mt2 = mt * mt; val t2 = t * t
                        pts.add(
                            DesktopVec2(
                                mt2 * mt * p0.x + 3f * mt2 * t * p1.x + 3f * mt * t2 * p2.x + t2 * t * p3.x,
                                mt2 * mt * p0.y + 3f * mt2 * t * p1.y + 3f * mt * t2 * p2.y + t2 * t * p3.y,
                            )
                        )
                    }
                    p0 = p3
                }
            }
            if (pts.size >= 3) result.add(pts)
        }
        return result
    }

    private inline fun fillPolygonsEvenOdd(
        polys: List<List<DesktopVec2>>,
        width: Int,
        height: Int,
        paint: (Int, Int) -> Unit,
    ) {
        if (polys.isEmpty()) return
        var minY = Float.POSITIVE_INFINITY; var maxY = Float.NEGATIVE_INFINITY
        for (poly in polys) for (pt in poly) {
            if (pt.y < minY) minY = pt.y
            if (pt.y > maxY) maxY = pt.y
        }
        val y0 = max(0, floor(minY.toDouble()).toInt())
        val y1 = min(height - 1, ceil(maxY.toDouble()).toInt())
        if (y0 > y1) return
        val nodes = ArrayList<Float>(64)
        for (y in y0..y1) {
            val scanY = y + 0.5f
            nodes.clear()
            for (poly in polys) {
                val n = poly.size
                if (n < 3) continue
                var j = n - 1
                for (i in 0 until n) {
                    val pi = poly[i]; val pj = poly[j]
                    if ((pi.y <= scanY && pj.y > scanY) || (pj.y <= scanY && pi.y > scanY)) {
                        nodes.add(pi.x + (scanY - pi.y) * (pj.x - pi.x) / (pj.y - pi.y))
                    }
                    j = i
                }
            }
            if (nodes.size < 2) continue
            nodes.sort()
            var k = 0
            while (k + 1 < nodes.size) {
                val xs = max(0, ceil((nodes[k] - 0.5f).toDouble()).toInt())
                val xe = min(width - 1, floor((nodes[k + 1] - 0.5f).toDouble()).toInt())
                for (x in xs..xe) paint(x, y)
                k += 2
            }
        }
    }

    private fun mirrorXs(x: Int, w: Int, mode: DesktopMirrorMode): IntArray = when (mode) {
        DesktopMirrorMode.NONE -> intArrayOf(x)
        DesktopMirrorMode.FACE -> {
            val half = w / 2
            intArrayOf(x, if (x < half) (half - 1 - x) else (w - 1 - (x - half)))
        }
        DesktopMirrorMode.CYLINDER -> {
            val half = w / 2
            val m1 = w - 1 - x
            val m2 = if (x < half) x + half else x - half
            intArrayOf(x, m1, m2, w - 1 - m2)
        }
    }

    /**
     * Relleno por área contigua (4-conn) con soporte para espejos, patterns y barreras vectoriales (`boundaryBuf`).
     * Devuelve el número de píxeles modificados.
     */
    fun floodFillArea(
        buf: ByteArray,
        width: Int,
        height: Int,
        startX: Int,
        startY: Int,
        solidColorIdx: Int,
        patternFill: DesktopPatternFillSpec? = null,
        protectedColors: Set<Int> = emptySet(),
        boundaryBuf: ByteArray = buf,
        mirror: DesktopMirrorMode = DesktopMirrorMode.NONE,
    ): Int {
        if (startY !in 0 until height) return 0
        val protectedMask = BooleanArray(256).apply { for (c in protectedColors) if (c in 0..255) this[c] = true }
        val hasProtection = protectedColors.isNotEmpty()
        var totalChanged = 0

        for (sx in mirrorXs(startX, width, mirror)) {
            if (sx !in 0 until width) continue
            val startPos = startY * width + sx
            val orig = boundaryBuf[startPos]
            val origInt = orig.toInt() and 0xFF
            val baseOrigInt = buf[startPos].toInt() and 0xFF
            if (baseOrigInt in protectedColors || origInt in protectedColors) continue
            if (boundaryBuf !== buf && orig != buf[startPos]) continue
            if (patternFill == null && origInt == (solidColorIdx and 0xFF)) continue

            val visited = BooleanArray(width * height)
            val stack = IntArray(width * height)
            var sp = 0
            stack[sp++] = startPos
            visited[startPos] = true

            fun canEnter(pos: Int): Boolean =
                !visited[pos] && boundaryBuf[pos] == orig && (!hasProtection || !protectedMask[buf[pos].toInt() and 0xFF])

            while (sp > 0) {
                val pos = stack[--sp]
                val x = pos % width
                val y = (pos - x) / width
                val nextIdx = if (patternFill != null) {
                    patternFill.pattern.sampleColorIndex(x, y, patternFill.color1Idx, patternFill.color2Idx, patternFill.transparentBg)
                } else (solidColorIdx and 0xFF)
                if (nextIdx != null) {
                    val b = nextIdx.toByte()
                    if (buf[pos] != b) { buf[pos] = b; totalChanged++ }
                }
                if (x > 0 && canEnter(pos - 1)) { visited[pos - 1] = true; stack[sp++] = pos - 1 }
                if (x < width - 1 && canEnter(pos + 1)) { visited[pos + 1] = true; stack[sp++] = pos + 1 }
                if (y > 0 && canEnter(pos - width)) { visited[pos - width] = true; stack[sp++] = pos - width }
                if (y < height - 1 && canEnter(pos + width)) { visited[pos + width] = true; stack[sp++] = pos + width }
            }
        }
        return totalChanged
    }

    /**
     * Reemplazo global de color en todo el BMP (respeta colores protegidos y `boundaryBuf`).
     */
    fun floodFillGlobalColor(
        buf: ByteArray,
        width: Int,
        height: Int,
        startX: Int,
        startY: Int,
        solidColorIdx: Int,
        patternFill: DesktopPatternFillSpec? = null,
        protectedColors: Set<Int> = emptySet(),
        boundaryBuf: ByteArray = buf,
    ): Int {
        if (startX !in 0 until width || startY !in 0 until height) return 0
        val startPos = startY * width + startX
        val orig = boundaryBuf[startPos]
        val origInt = orig.toInt() and 0xFF
        val baseOrigInt = buf[startPos].toInt() and 0xFF
        if (baseOrigInt in protectedColors || origInt in protectedColors) return 0
        if (boundaryBuf !== buf && orig != buf[startPos]) return 0
        if (patternFill == null && origInt == (solidColorIdx and 0xFF)) return 0

        val protectedMask = BooleanArray(256).apply { for (c in protectedColors) if (c in 0..255) this[c] = true }
        val hasProtection = protectedColors.isNotEmpty()
        var changed = 0
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                val pos = row + x
                if (boundaryBuf[pos] == orig && (!hasProtection || !protectedMask[buf[pos].toInt() and 0xFF])) {
                    val nextIdx = if (patternFill != null) {
                        patternFill.pattern.sampleColorIndex(x, y, patternFill.color1Idx, patternFill.color2Idx, patternFill.transparentBg)
                    } else (solidColorIdx and 0xFF)
                    if (nextIdx != null) {
                        val b = nextIdx.toByte()
                        if (buf[pos] != b) { buf[pos] = b; changed++ }
                    }
                }
            }
        }
        return changed
    }
}

/**
 * Limpieza profesional sobre buffers de índices Photon ya cuantizados:
 * eliminación de motas aisladas (preservando texturas repetitivas) y suavizado mayoría 3×3 en bordes.
 */
object DesktopIndexCleanup {
    const val MAX_COMPONENT = 48
    const val NEIGHBORHOOD_RADIUS = 30
    const val MAX_NEIGHBOR_SAME_INDEX = 10

    fun removeSpeckles(
        src: ByteArray,
        width: Int,
        height: Int,
        maxComponent: Int = MAX_COMPONENT,
        radius: Int = NEIGHBORHOOD_RADIUS,
        maxNeighborSame: Int = MAX_NEIGHBOR_SAME_INDEX,
    ): Pair<ByteArray, Int> {
        val n = width * height
        if (src.size != n || width < 1 || height < 1) return src to 0
        val out = src.copyOf()
        val labels = IntArray(n)
        var nextLabel = 0
        val stack = IntArray(n)
        val comp = ArrayList<Int>(maxComponent)
        val boundaryHist = IntArray(256)
        var changed = 0

        var i = 0
        while (i < n) {
            if (labels[i] != 0) { i++; continue }
            nextLabel++
            val label = nextLabel
            val value = src[i].toInt() and 0xFF
            comp.clear()
            var store = true
            var size = 0
            var sp = 0
            stack[sp++] = i
            labels[i] = label
            var minX = width; var maxX = -1; var minY = height; var maxY = -1
            while (sp > 0) {
                val p = stack[--sp]
                size++
                if (store) {
                    if (comp.size < maxComponent) comp.add(p) else store = false
                }
                val px = p % width; val py = p / width
                if (px < minX) minX = px; if (px > maxX) maxX = px
                if (py < minY) minY = py; if (py > maxY) maxY = py
                if (px > 0 && labels[p - 1] == 0 && (src[p - 1].toInt() and 0xFF) == value) { labels[p - 1] = label; stack[sp++] = p - 1 }
                if (px < width - 1 && labels[p + 1] == 0 && (src[p + 1].toInt() and 0xFF) == value) { labels[p + 1] = label; stack[sp++] = p + 1 }
                if (py > 0 && labels[p - width] == 0 && (src[p - width].toInt() and 0xFF) == value) { labels[p - width] = label; stack[sp++] = p - width }
                if (py < height - 1 && labels[p + width] == 0 && (src[p + width].toInt() and 0xFF) == value) { labels[p + width] = label; stack[sp++] = p + width }
            }
            if (size > maxComponent || !store) { i++; continue }

            val x0 = maxOf(0, minX - radius); val x1 = minOf(width - 1, maxX + radius)
            val y0 = maxOf(0, minY - radius); val y1 = minOf(height - 1, maxY + radius)
            var neighborSame = 0
            var y = y0
            while (y <= y1 && neighborSame <= maxNeighborSame) {
                val row = y * width
                var x = x0
                while (x <= x1) {
                    val p = row + x
                    if (labels[p] != label && (src[p].toInt() and 0xFF) == value) {
                        neighborSame++
                        if (neighborSame > maxNeighborSame) break
                    }
                    x++
                }
                y++
            }
            if (neighborSame > maxNeighborSame) { i++; continue }

            boundaryHist.fill(0)
            for (p in comp) {
                val px = p % width; val py = p / width
                if (px > 0 && labels[p - 1] != label) boundaryHist[src[p - 1].toInt() and 0xFF]++
                if (px < width - 1 && labels[p + 1] != label) boundaryHist[src[p + 1].toInt() and 0xFF]++
                if (py > 0 && labels[p - width] != label) boundaryHist[src[p - width].toInt() and 0xFF]++
                if (py < height - 1 && labels[p + width] != label) boundaryHist[src[p + width].toInt() and 0xFF]++
            }
            var dominant = -1; var dominantCount = 0
            for (c in 0 until 256) if (boundaryHist[c] > dominantCount) { dominantCount = boundaryHist[c]; dominant = c }
            if (dominant >= 0 && dominant != value) {
                for (p in comp) out[p] = dominant.toByte()
                changed += comp.size
            }
            i++
        }
        return out to changed
    }

    fun smoothEdges(src: ByteArray, width: Int, height: Int): Pair<ByteArray, Int> {
        val n = width * height
        if (src.size != n || width < 3 || height < 3) return src to 0
        val out = src.copyOf()
        val hist = IntArray(256)
        val touched = IntArray(9)
        var changed = 0
        for (y in 1 until height - 1) {
            val row = y * width
            for (x in 1 until width - 1) {
                val p = row + x
                val v = src[p].toInt() and 0xFF
                if ((src[p - 1].toInt() and 0xFF) == v &&
                    (src[p + 1].toInt() and 0xFF) == v &&
                    (src[p - width].toInt() and 0xFF) == v &&
                    (src[p + width].toInt() and 0xFF) == v
                ) continue
                var t = 0
                for (dy in -1..1) {
                    val nr = p + dy * width
                    for (dx in -1..1) {
                        val nv = src[nr + dx].toInt() and 0xFF
                        hist[nv]++
                        touched[t++] = nv
                    }
                }
                var best = v; var bestCount = 0
                for (k in 0 until t) {
                    val nv = touched[k]
                    if (hist[nv] > bestCount) { bestCount = hist[nv]; best = nv }
                }
                for (k in 0 until t) hist[touched[k]] = 0
                if (best != v && bestCount >= 6) { out[p] = best.toByte(); changed++ }
            }
        }
        return out to changed
    }
}
