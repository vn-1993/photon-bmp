package com.example.engine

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
 * Pixel-exact, ZERO anti-aliasing rasterizer for Photon 8-bit indexed BMP export.
 * Supports protected base colors, 2-color & multi-color tiled StitchPatterns,
 * stretchable transparent ImageOverlayObjs, contiguous Area Flood Fill, and Global Color Replace.
 */
object HardRasterizer {

    fun rasterizeAllToIndexBuffer(
        baseIdx: ByteArray,
        width: Int,
        height: Int,
        objects: List<VectorObject>,
        protectedColors: Set<Int> = emptySet(),
    ): ByteArray {
        val out = baseIdx.copyOf()
        val protectedMask = BooleanArray(256)
        for (c in protectedColors) {
            if (c in 0..255) protectedMask[c] = true
        }
        val hasProtection = protectedColors.isNotEmpty()

        fun canWrite(pos: Int): Boolean {
            if (!hasProtection) return true
            return !protectedMask[baseIdx[pos].toInt() and 0xFF]
        }

        fun paintPixel(x: Int, y: Int, solidIdx: Int, pat: PatternFillSpec?) {
            if (x !in 0 until width || y !in 0 until height) return
            val pos = y * width + x
            if (!canWrite(pos)) return
            val ci = if (pat != null) {
                pat.pattern.sampleColorIndex(x, y, pat.color1Idx, pat.color2Idx, pat.transparentBg)
            } else {
                solidIdx
            }
            if (ci != null) {
                out[pos] = ci.toByte()
            }
        }

        fun drawDisk(cx: Float, cy: Float, r: Float, solidIdx: Int, pat: PatternFillSpec?) {
            val ix = cx.roundToInt()
            val iy = cy.roundToInt()
            if (r <= 0.6f) {
                paintPixel(ix, iy, solidIdx, pat)
                return
            }
            val ir = ceil(r).toInt()
            val r2 = r * r
            for (dy in -ir..ir) {
                val y = iy + dy
                if (y !in 0 until height) continue
                val rem = r2 - dy * dy
                val dxMax = floor(sqrt(max(0f, rem).toDouble())).toInt()
                val x0 = max(0, ix - dxMax)
                val x1 = min(width - 1, ix + dxMax)
                for (x in x0..x1) paintPixel(x, y, solidIdx, pat)
            }
        }

        fun drawLineHard(x0: Float, y0: Float, x1: Float, y1: Float, strokeW: Int, solidIdx: Int, pat: PatternFillSpec?) {
            val r = max(0.5f, strokeW / 2f)
            val dx = x1 - x0
            val dy = y1 - y0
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
                is LineObj -> drawLineHard(o.x1, o.y1, o.x2, o.y2, sw, ci, pat)

                is CurveObj -> {
                    val approxLen = hypot((o.cx - o.x1).toDouble(), (o.cy - o.y1).toDouble()) +
                        hypot((o.x2 - o.cx).toDouble(), (o.y2 - o.cy).toDouble())
                    val steps = max(16, ceil(approxLen).toInt())
                    var px = o.x1
                    var py = o.y1
                    for (i in 1..steps) {
                        val t = i.toFloat() / steps.toFloat()
                        val mt = 1f - t
                        val x = mt * mt * o.x1 + 2f * mt * t * o.cx + t * t * o.x2
                        val y = mt * mt * o.y1 + 2f * mt * t * o.cy + t * t * o.y2
                        drawLineHard(px, py, x, y, sw, ci, pat)
                        px = x
                        py = y
                    }
                }

                is FreehandObj -> {
                    val pts = VectorGeometry.getTransformedPoints(o)
                    if (pts.size == 1) {
                        drawDisk(pts[0].x, pts[0].y, sw / 2f, ci, pat)
                    } else {
                        for (i in 1 until pts.size) {
                            drawLineHard(pts[i - 1].x, pts[i - 1].y, pts[i].x, pts[i].y, sw, ci, pat)
                        }
                    }
                }

                is RectObj -> {
                    val cx = o.x + o.w / 2f
                    val cy = o.y + o.h / 2f
                    val cosR = cos(o.rot.toDouble()).toFloat()
                    val sinR = sin(o.rot.toDouble()).toFloat()
                    val hw = abs(o.w) / 2f
                    val hh = abs(o.h) / 2f
                    val corners = listOf(
                        Vec2(-hw, -hh),
                        Vec2(hw, -hh),
                        Vec2(hw, hh),
                        Vec2(-hw, hh),
                    ).map { (lx, ly) ->
                        Vec2(cx + lx * cosR - ly * sinR, cy + lx * sinR + ly * cosR)
                    }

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
                                if (lx >= -hw && lx <= hw && ly >= -hh && ly <= hh) {
                                    paintPixel(x, y, ci, pat)
                                }
                            }
                        }
                    } else {
                        for (i in 0 until 4) {
                            val a = corners[i]
                            val b = corners[(i + 1) % 4]
                            drawLineHard(a.x, a.y, b.x, b.y, sw, ci, pat)
                        }
                    }
                }

                is EllipseObj -> {
                    val cx = o.x + o.w / 2f
                    val cy = o.y + o.h / 2f
                    val rx = max(1f, abs(o.w) / 2f)
                    val ry = max(1f, abs(o.h) / 2f)
                    val cosR = cos(o.rot.toDouble()).toFloat()
                    val sinR = sin(o.rot.toDouble()).toFloat()
                    val rad = ceil(hypot(rx.toDouble(), ry.toDouble()) + sw).toInt()
                    val minX = max(0, floor((cx - rad).toDouble()).toInt())
                    val maxX = min(width - 1, ceil((cx + rad).toDouble()).toInt())
                    val minY = max(0, floor((cy - rad).toDouble()).toInt())
                    val maxY = min(height - 1, ceil((cy + rad).toDouble()).toInt())
                    val rxIn = max(0f, rx - sw)
                    val ryIn = max(0f, ry - sw)
                    val rx2 = rx * rx
                    val ry2 = ry * ry
                    val rxIn2 = rxIn * rxIn
                    val ryIn2 = ryIn * ryIn

                    for (y in minY..maxY) {
                        val dy = y - cy
                        for (x in minX..maxX) {
                            val dx = x - cx
                            val lx = dx * cosR + dy * sinR
                            val ly = -dx * sinR + dy * cosR
                            val dOut = (lx * lx) / rx2 + (ly * ly) / ry2
                            if (dOut <= 1f) {
                                if (o.filled || rxIn <= 0f || ryIn <= 0f) {
                                    paintPixel(x, y, ci, pat)
                                } else {
                                    val dIn = (lx * lx) / rxIn2 + (ly * ly) / ryIn2
                                    if (dIn >= 1f) paintPixel(x, y, ci, pat)
                                }
                            }
                        }
                    }
                }

                is TriangleObj -> {
                    val cx = o.x + o.w / 2f
                    val cy = o.y + o.h / 2f
                    val hw = o.w / 2f
                    val hh = o.h / 2f
                    val cosR = cos(o.rot.toDouble()).toFloat()
                    val sinR = sin(o.rot.toDouble()).toFloat()
                    val pts = listOf(
                        Vec2(0f, -hh),
                        Vec2(hw, hh),
                        Vec2(-hw, hh),
                    ).map { (lx, ly) ->
                        Vec2(cx + lx * cosR - ly * sinR, cy + lx * sinR + ly * cosR)
                    }
                    if (o.filled) {
                        val minX = max(0, floor(pts.minOf { it.x }.toDouble()).toInt())
                        val maxX = min(width - 1, ceil(pts.maxOf { it.x }.toDouble()).toInt())
                        val minY = max(0, floor(pts.minOf { it.y }.toDouble()).toInt())
                        val maxY = min(height - 1, ceil(pts.maxOf { it.y }.toDouble()).toInt())
                        fun sign(p1x: Float, p1y: Float, p2: Vec2, p3: Vec2): Float =
                            (p1x - p3.x) * (p2.y - p3.y) - (p2.x - p3.x) * (p1y - p3.y)

                        for (y in minY..maxY) {
                            val yf = y.toFloat()
                            for (x in minX..maxX) {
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

                is ImageOverlayObj -> {
                    val cx = o.x + o.w / 2f
                    val cy = o.y + o.h / 2f
                    val cosR = cos(o.rot.toDouble()).toFloat()
                    val sinR = sin(o.rot.toDouble()).toFloat()
                    val hw = max(0.5f, abs(o.w) / 2f)
                    val hh = max(0.5f, abs(o.h) / 2f)
                    val corners = listOf(
                        Vec2(-hw, -hh),
                        Vec2(hw, -hh),
                        Vec2(hw, hh),
                        Vec2(-hw, hh),
                    ).map { (lx, ly) ->
                        Vec2(cx + lx * cosR - ly * sinR, cy + lx * sinR + ly * cosR)
                    }
                    val minX = max(0, floor(corners.minOf { it.x }.toDouble()).toInt())
                    val maxX = min(width - 1, ceil(corners.maxOf { it.x }.toDouble()).toInt())
                    val minY = max(0, floor(corners.minOf { it.y }.toDouble()).toInt())
                    val maxY = min(height - 1, ceil(corners.maxOf { it.y }.toDouble()).toInt())
                    val fullW = hw * 2f
                    val fullH = hh * 2f

                    for (y in minY..maxY) {
                        val dy = (y + 0.5f) - cy
                        val row = y * width
                        for (x in minX..maxX) {
                            val pos = row + x
                            if (!canWrite(pos)) continue
                            val dx = (x + 0.5f) - cx
                            val lx = dx * cosR + dy * sinR
                            val ly = -dx * sinR + dy * cosR
                            if (lx >= -hw && lx < hw && ly >= -hh && ly < hh) {
                                var u = (lx + hw) / fullW
                                if (o.flippedX) u = 1f - u
                                var v = (ly + hh) / fullH
                                if (o.flippedY) v = 1f - v
                                val sx = floor((u * o.srcWidth).toDouble()).toInt().coerceIn(0, o.srcWidth - 1)
                                val sy = floor((v * o.srcHeight).toDouble()).toInt().coerceIn(0, o.srcHeight - 1)
                                val sp = sy * o.srcWidth + sx
                                if (o.transparentMask[sp].toInt() == 0) {
                                    out[pos] = o.colorIndices[sp]
                                }
                            }
                        }
                    }
                }
            }
        }
        return out
    }

    /**
     * Contiguous 4-way Area Flood Fill on the 8-bit base buffer.
     * Supports protected colors, 2-color/multi-color StitchPatterns without infinite loops,
     * and an optional composite [boundaryBuf] (base + visible vector objects) so vector lines,
     * curves, shapes, and overlays act as watertight walls.
     */
    fun floodFillArea(
        buf: ByteArray,
        width: Int,
        height: Int,
        startX: Int,
        startY: Int,
        solidColorIdx: Int,
        patternFill: PatternFillSpec? = null,
        protectedColors: Set<Int> = emptySet(),
        boundaryBuf: ByteArray = buf,
    ): Boolean {
        if (startX !in 0 until width || startY !in 0 until height) return false
        val startPos = startY * width + startX
        val orig = boundaryBuf[startPos]
        val origInt = orig.toInt() and 0xFF
        val baseOrigInt = buf[startPos].toInt() and 0xFF
        if (baseOrigInt in protectedColors || origInt in protectedColors) return false
        if (boundaryBuf !== buf && orig != buf[startPos]) return false
        if (patternFill == null && origInt == solidColorIdx) return false

        val protectedMask = BooleanArray(256)
        for (c in protectedColors) {
            if (c in 0..255) protectedMask[c] = true
        }
        val hasProtection = protectedColors.isNotEmpty()

        val visited = BooleanArray(width * height)
        val stack = IntArray(width * height)
        var sp = 0
        stack[sp++] = startPos
        visited[startPos] = true
        var changedAny = false

        fun canEnter(pos: Int): Boolean {
            if (visited[pos]) return false
            if (boundaryBuf[pos] != orig) return false
            if (hasProtection && protectedMask[buf[pos].toInt() and 0xFF]) return false
            return true
        }

        while (sp > 0) {
            val pos = stack[--sp]
            val x = pos % width
            val y = (pos - x) / width

            val nextIdx = if (patternFill != null) {
                patternFill.pattern.sampleColorIndex(
                    x = x,
                    y = y,
                    color1Idx = patternFill.color1Idx,
                    color2Idx = patternFill.color2Idx,
                    transparentBg = patternFill.transparentBg,
                )
            } else {
                solidColorIdx
            }
            if (nextIdx != null) {
                val b = nextIdx.toByte()
                if (buf[pos] != b) {
                    buf[pos] = b
                    changedAny = true
                }
            }

            if (x > 0 && canEnter(pos - 1)) {
                visited[pos - 1] = true
                stack[sp++] = pos - 1
            }
            if (x < width - 1 && canEnter(pos + 1)) {
                visited[pos + 1] = true
                stack[sp++] = pos + 1
            }
            if (y > 0 && canEnter(pos - width)) {
                visited[pos - width] = true
                stack[sp++] = pos - width
            }
            if (y < height - 1 && canEnter(pos + width)) {
                visited[pos + width] = true
                stack[sp++] = pos + width
            }
        }
        return changedAny
    }

    /**
     * Global Color Replace Fill: replaces ALL visible pixels across the entire BMP matching the tapped color
     * with either [solidColorIdx] or [patternFill], respecting [protectedColors] and optional [boundaryBuf].
     */
    fun floodFillGlobalColor(
        buf: ByteArray,
        width: Int,
        height: Int,
        startX: Int,
        startY: Int,
        solidColorIdx: Int,
        patternFill: PatternFillSpec? = null,
        protectedColors: Set<Int> = emptySet(),
        boundaryBuf: ByteArray = buf,
    ): Boolean {
        if (startX !in 0 until width || startY !in 0 until height) return false
        val startPos = startY * width + startX
        val orig = boundaryBuf[startPos]
        val origInt = orig.toInt() and 0xFF
        val baseOrigInt = buf[startPos].toInt() and 0xFF
        if (baseOrigInt in protectedColors || origInt in protectedColors) return false
        if (boundaryBuf !== buf && orig != buf[startPos]) return false
        if (patternFill == null && origInt == solidColorIdx) return false

        val protectedMask = BooleanArray(256)
        for (c in protectedColors) {
            if (c in 0..255) protectedMask[c] = true
        }
        val hasProtection = protectedColors.isNotEmpty()

        var changedAny = false
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                val pos = row + x
                if (boundaryBuf[pos] == orig && (!hasProtection || !protectedMask[buf[pos].toInt() and 0xFF])) {
                    val nextIdx = if (patternFill != null) {
                        patternFill.pattern.sampleColorIndex(
                            x = x,
                            y = y,
                            color1Idx = patternFill.color1Idx,
                            color2Idx = patternFill.color2Idx,
                            transparentBg = patternFill.transparentBg,
                        )
                    } else {
                        solidColorIdx
                    }
                    if (nextIdx != null) {
                        val b = nextIdx.toByte()
                        if (buf[pos] != b) {
                            buf[pos] = b
                            changedAny = true
                        }
                    }
                }
            }
        }
        return changedAny
    }

    // Backwards-compatible alias used by unit tests
    fun floodFill(
        buf: ByteArray,
        width: Int,
        height: Int,
        startX: Int,
        startY: Int,
        targetColorIdx: Int,
    ): Boolean = floodFillArea(buf, width, height, startX, startY, targetColorIdx)
}
