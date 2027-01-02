package com.example.engine

import kotlin.math.max
import kotlin.math.min

data class CropBounds(
    val left: Int,
    val top: Int,
    /** Coordenada exclusiva derecha (1..canvasWidth). */
    val right: Int,
    /** Coordenada exclusiva inferior (1..canvasHeight). */
    val bottom: Int,
) {
    val width: Int get() = max(1, right - left)
    val height: Int get() = max(1, bottom - top)

    fun coerced(canvasW: Int, canvasH: Int): CropBounds {
        val l = left.coerceIn(0, max(0, canvasW - 1))
        val t = top.coerceIn(0, max(0, canvasH - 1))
        val r = right.coerceIn(l + 1, max(1, canvasW))
        val b = bottom.coerceIn(t + 1, max(1, canvasH))
        return CropBounds(l, t, r, b)
    }
}

data class KnitCourseColorStats(
    val totalUniqueColors: Int,
    val maxColorsInSingleRow: Int,
    val busiestRowY: Int,
    val colorPixelCounts: List<Pair<Int, Int>>,
)

/**
 * Motor exacto 1:1 de Recorte de Lienzo (Crop Canvas), Auto-recorte de márgenes vacíos
 * y Análisis de Colores por Pasada (Course Color Count — esencial para máquinas de calcetines
 * y jacquard circular que limitan el número de colores por fila/pasada).
 */
object CanvasCropEngine {

    /**
     * Recorta [src] (y opcionalmente [transparentMask]) a los límites exactos [bounds].
     */
    fun cropIndexBuffer(
        src: ByteArray,
        srcWidth: Int,
        srcHeight: Int,
        bounds: CropBounds,
        transparentMask: BooleanArray? = null,
    ): Pair<ByteArray, BooleanArray?> {
        val safe = bounds.coerced(srcWidth, srcHeight)
        val outW = safe.width
        val outH = safe.height
        val outIdx = ByteArray(outW * outH)
        val outTrans = if (transparentMask != null && transparentMask.size == src.size) {
            BooleanArray(outW * outH)
        } else {
            null
        }
        var anyTrans = false
        for (y in 0 until outH) {
            val srcOff = (safe.top + y) * srcWidth + safe.left
            val dstOff = y * outW
            System.arraycopy(src, srcOff, outIdx, dstOff, outW)
            if (outTrans != null && transparentMask != null) {
                System.arraycopy(transparentMask, srcOff, outTrans, dstOff, outW)
                for (x in 0 until outW) {
                    if (outTrans[dstOff + x]) anyTrans = true
                }
            }
        }
        return outIdx to (if (anyTrans) outTrans else null)
    }

    /**
     * Detecta automáticamente los márgenes uniformes exteriores del lienzo (usando el color
     * dominante de las esquinas) para recortar el espacio sobrante en 1 toque.
     */
    fun detectAutoTrimBounds(
        src: ByteArray,
        width: Int,
        height: Int,
        paddingPx: Int = 0,
    ): CropBounds {
        if (width <= 2 || height <= 2 || src.size != width * height) {
            return CropBounds(0, 0, max(1, width), max(1, height))
        }
        // Color de margen: mayoría de las 4 esquinas
        val corners = intArrayOf(
            src[0].toInt() and 0xFF,
            src[width - 1].toInt() and 0xFF,
            src[(height - 1) * width].toInt() and 0xFF,
            src[height * width - 1].toInt() and 0xFF,
        )
        var bg = corners[0]
        var bestCnt = 0
        for (c in corners) {
            var cnt = 0
            for (o in corners) if (o == c) cnt++
            if (cnt > bestCnt) { bestCnt = cnt; bg = c }
        }

        var minX = width
        var minY = height
        var maxX = -1
        var maxY = -1
        for (y in 0 until height) {
            val rowOff = y * width
            for (x in 0 until width) {
                if ((src[rowOff + x].toInt() and 0xFF) != bg) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (maxX < minX || maxY < minY) {
            return CropBounds(0, 0, width, height)
        }
        val pad = max(0, paddingPx)
        return CropBounds(
            left = (minX - pad).coerceAtLeast(0),
            top = (minY - pad).coerceAtLeast(0),
            right = (maxX + 1 + pad).coerceAtMost(width),
            bottom = (maxY + 1 + pad).coerceAtMost(height),
        )
    }

    /**
     * Calcula cuántos colores totales usa el diseño y cuál es el **máximo de colores en una
     * misma pasada/fila horizontal** (dato clave para máquinas de calcetines y Jacquard).
     */
    fun analyzeCourseColors(
        src: ByteArray,
        width: Int,
        height: Int,
    ): KnitCourseColorStats {
        if (width <= 0 || height <= 0 || src.size != width * height) {
            return KnitCourseColorStats(0, 0, 0, emptyList())
        }
        val totalCounts = IntArray(256)
        val rowStamp = IntArray(256)
        var maxRowColors = 0
        var busiestRow = 0

        for (y in 0 until height) {
            val stamp = y + 1
            var rowUnique = 0
            val rowOff = y * width
            for (x in 0 until width) {
                val c = src[rowOff + x].toInt() and 0xFF
                totalCounts[c]++
                if (rowStamp[c] != stamp) {
                    rowStamp[c] = stamp
                    rowUnique++
                }
            }
            if (rowUnique > maxRowColors) {
                maxRowColors = rowUnique
                busiestRow = y
            }
        }

        val list = ArrayList<Pair<Int, Int>>()
        for (c in 0 until 256) {
            if (totalCounts[c] > 0) list.add(c to totalCounts[c])
        }
        list.sortByDescending { it.second }
        return KnitCourseColorStats(
            totalUniqueColors = list.size,
            maxColorsInSingleRow = maxRowColors,
            busiestRowY = busiestRow,
            colorPixelCounts = list,
        )
    }

    /**
     * Calcula exactamente qué filas (pasadas) o columnas (agujas) se eliminarán en un eje de longitud [totalLen].
     * Siempre garantiza que queden al menos 2 filas/columnas en el lienzo.
     */
    fun computeRemovedIndices(
        totalLen: Int,
        start: Int,
        endExclusive: Int,
        count: Int,
        mode: KnitRemoveMode,
    ): BooleanArray {
        val len = max(0, totalLen)
        val removed = BooleanArray(len)
        val maxRemovable = (len - 2).coerceAtLeast(0)
        if (maxRemovable <= 0 || count <= 0) return removed

        when (mode) {
            KnitRemoveMode.CONTIGUOUS_RANGE -> {
                val safeStart = start.coerceIn(0, (len - 1).coerceAtLeast(0))
                val actual = count.coerceIn(0, min(maxRemovable, len - safeStart))
                for (i in safeStart until safeStart + actual) {
                    removed[i] = true
                }
            }
            KnitRemoveMode.EVENLY_DISTRIBUTED -> {
                val safeStart = start.coerceIn(0, (len - 1).coerceAtLeast(0))
                val safeEnd = endExclusive.coerceIn(safeStart + 1, len)
                val span = safeEnd - safeStart
                val actual = count.coerceIn(0, min(maxRemovable, span))
                if (actual <= 0) return removed
                var marked = 0
                for (i in 0 until actual) {
                    var pos = safeStart + (((i + 0.5) * span) / actual).toInt().coerceIn(0, span - 1)
                    if (removed[pos]) {
                        var found = -1
                        var off = 1
                        while (off < span) {
                            val right = pos + off
                            if (right < safeEnd && !removed[right]) { found = right; break }
                            val left = pos - off
                            if (left >= safeStart && !removed[left]) { found = left; break }
                            off++
                        }
                        if (found < 0) continue
                        pos = found
                    }
                    removed[pos] = true
                    marked++
                }
                // Guard against any edge case where fewer than actual were marked
                if (marked < actual) {
                    for (pos in safeStart until safeEnd) {
                        if (!removed[pos]) {
                            removed[pos] = true
                            marked++
                            if (marked >= actual) break
                        }
                    }
                }
            }
        }
        return removed
    }

    /**
     * Quita pasadas (filas Y) o agujas (columnas X) de [src] uniendo los lados restantes sin costura.
     */
    fun removeCoursesOrNeedles(
        src: ByteArray,
        srcW: Int,
        srcH: Int,
        axis: KnitRemoveAxis,
        start: Int,
        endExclusive: Int,
        count: Int,
        mode: KnitRemoveMode,
        srcTransparent: BooleanArray? = null,
    ): KnitRemoveResult {
        if (srcW <= 0 || srcH <= 0 || src.size != srcW * srcH) {
            return KnitRemoveResult(src.copyOf(), srcTransparent?.copyOf(), srcW, srcH, 0)
        }
        val totalLen = if (axis == KnitRemoveAxis.COURSES_Y) srcH else srcW
        val removedFlags = computeRemovedIndices(totalLen, start, endExclusive, count, mode)
        var removedCount = 0
        for (b in removedFlags) if (b) removedCount++
        val validTrans = srcTransparent != null && srcTransparent.size == src.size
        if (removedCount == 0) {
            return KnitRemoveResult(src.copyOf(), if (validTrans) srcTransparent!!.copyOf() else null, srcW, srcH, 0)
        }

        return if (axis == KnitRemoveAxis.COURSES_Y) {
            val newH = srcH - removedCount
            val outIdx = ByteArray(srcW * newH)
            val outTrans = if (validTrans) BooleanArray(srcW * newH) else null
            var anyTrans = false
            var dstY = 0
            for (y in 0 until srcH) {
                if (removedFlags[y]) continue
                val srcOff = y * srcW
                val dstOff = dstY * srcW
                System.arraycopy(src, srcOff, outIdx, dstOff, srcW)
                if (outTrans != null && srcTransparent != null) {
                    System.arraycopy(srcTransparent, srcOff, outTrans, dstOff, srcW)
                    for (x in 0 until srcW) if (outTrans[dstOff + x]) anyTrans = true
                }
                dstY++
            }
            KnitRemoveResult(outIdx, if (anyTrans) outTrans else null, srcW, newH, removedCount)
        } else {
            val newW = srcW - removedCount
            val keepX = IntArray(newW)
            var kx = 0
            for (x in 0 until srcW) {
                if (!removedFlags[x]) keepX[kx++] = x
            }
            val outIdx = ByteArray(newW * srcH)
            val outTrans = if (validTrans) BooleanArray(newW * srcH) else null
            var anyTrans = false
            for (y in 0 until srcH) {
                val srcOff = y * srcW
                val dstOff = y * newW
                for (dx in 0 until newW) {
                    val sx = keepX[dx]
                    outIdx[dstOff + dx] = src[srcOff + sx]
                    if (outTrans != null && srcTransparent != null) {
                        val t = srcTransparent[srcOff + sx]
                        outTrans[dstOff + dx] = t
                        if (t) anyTrans = true
                    }
                }
            }
            KnitRemoveResult(outIdx, if (anyTrans) outTrans else null, newW, srcH, removedCount)
        }
    }
}

enum class KnitRemoveAxis {
    COURSES_Y,
    NEEDLES_X,
}

enum class KnitRemoveMode {
    CONTIGUOUS_RANGE,
    EVENLY_DISTRIBUTED,
}

data class KnitRemoveResult(
    val indices: ByteArray,
    val transparentMask: BooleanArray?,
    val newWidth: Int,
    val newHeight: Int,
    val removedCount: Int,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is KnitRemoveResult) return false
        return newWidth == other.newWidth &&
            newHeight == other.newHeight &&
            removedCount == other.removedCount &&
            indices.contentEquals(other.indices) &&
            (transparentMask?.contentEquals(other.transparentMask ?: BooleanArray(0))
                ?: (other.transparentMask == null))
    }

    override fun hashCode(): Int {
        var r = indices.contentHashCode()
        r = 31 * r + (transparentMask?.contentHashCode() ?: 0)
        r = 31 * r + newWidth
        r = 31 * r + newHeight
        r = 31 * r + removedCount
        return r
    }
}

