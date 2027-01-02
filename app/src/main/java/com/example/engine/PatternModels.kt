package com.example.engine

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Límites seguros y umbrales de almacenamiento para patterns (preparado para patrones gigantes como 1440×6000).
 */
object PatternLimits {
    const val MAX_WIDTH = 8192
    const val MAX_HEIGHT = 16384
    const val MAX_GRID_EDITOR_DIM = 128
    const val BINARY_STORAGE_THRESHOLD = 65_536
}

enum class PatternViewMode {
    DETAILED,
    ICONS,
    GALLERY,
}

/**
 * Folder-like container that groups stitch patterns of a specific (width x height) repeat size.
 */
data class PatternContainer(
    val id: String,
    val name: String,
    val width: Int,
    val height: Int,
    val isBuiltIn: Boolean = false,
)

/**
 * A reusable stitch pattern stored inside a [PatternContainer].
 *
 * - When [isMultiColor] is false (standard 2-color stitch):
 *   [cells] contains 0 (background / Color 2) or 1 (stitch / Color 1).
 *   When applied, it dynamically uses the 2 user-selected Photon colors and remembers
 *   its last assigned [.dis] colors ([defaultColor1Idx], [defaultColor2Idx], [savedTransparentBg]).
 * - When [isMultiColor] is true (e.g., saved from a multi-color imported image):
 *   [cells] contains exact Photon 8-bit color indices (0..255), with optional [transparentMask]
 *   (1 = transparent, 0 = opaque).
 */
data class StitchPattern(
    val id: String,
    val containerId: String,
    val name: String,
    val width: Int,
    val height: Int,
    val cells: ByteArray,
    val isMultiColor: Boolean = false,
    val transparentMask: ByteArray? = null,
    val defaultColor1Idx: Int? = null,
    val defaultColor2Idx: Int? = null,
    val savedTransparentBg: Boolean = false,
) {
    fun fastContentHash(): Int {
        val sz = cells.size
        var h = width * 31 + height
        h = 31 * h + sz
        h = 31 * h + if (isMultiColor) 1 else 0
        h = 31 * h + (transparentMask?.size ?: 0)
        if (sz <= 4096) {
            h = 31 * h + cells.contentHashCode()
        } else {
            val step = max(1, sz / 512)
            var i = 0
            while (i < sz) {
                h = 31 * h + cells[i].toInt()
                i += step
            }
            h = 31 * h + cells[sz - 1].toInt()
            transparentMask?.let { m ->
                val ms = m.size
                if (ms > 0) {
                    val mStep = max(1, ms / 128)
                    var j = 0
                    while (j < ms) {
                        h = 31 * h + m[j].toInt()
                        j += mStep
                    }
                    h = 31 * h + m[ms - 1].toInt()
                }
            }
        }
        return h
    }

    fun sampleColorIndex(
        x: Int,
        y: Int,
        color1Idx: Int,
        color2Idx: Int,
        transparentBg: Boolean,
    ): Int? {
        if (width <= 0 || height <= 0 || cells.isEmpty()) return color1Idx
        val px = ((x % width) + width) % width
        val py = ((y % height) + height) % height
        val pos = py * width + px
        if (pos !in cells.indices) return color1Idx

        return if (isMultiColor) {
            if (transparentMask != null && pos in transparentMask.indices && transparentMask[pos].toInt() != 0) {
                null
            } else {
                cells[pos].toInt() and 0xFF
            }
        } else {
            // 2-color stitches are NEVER transparent: bit 1 = stitch color (Color 1),
            // bit 0 = background color (Color 2). The transparentBg flag is ignored here.
            val bit = cells[pos].toInt() != 0
            if (bit) color1Idx else color2Idx
        }
    }

    fun toTileBitmap(
        palette: ByteArray,
        color1Idx: Int,
        color2Idx: Int,
        transparentBg: Boolean,
    ): Bitmap = toPreviewBitmap(
        palette = palette,
        color1Idx = color1Idx,
        color2Idx = color2Idx,
        transparentBg = transparentBg,
        maxDim = max(width, height).coerceAtLeast(1),
    )

    /**
     * Genera un Bitmap de vista previa / textura seguro en memoria (preservando proporción exacta).
     * Evita crashes OOM / `GL_MAX_TEXTURE_SIZE` con patterns gigantes como 1440×6000.
     */
    fun toPreviewBitmap(
        palette: ByteArray,
        color1Idx: Int,
        color2Idx: Int,
        transparentBg: Boolean = false,
        maxDim: Int = 256,
    ): Bitmap {
        val safeW = width.coerceAtLeast(1)
        val safeH = height.coerceAtLeast(1)
        val limit = maxDim.coerceAtLeast(1)
        val outW: Int
        val outH: Int
        if (safeW <= limit && safeH <= limit) {
            outW = safeW
            outH = safeH
        } else if (safeW >= safeH) {
            outW = limit
            outH = ((safeH.toDouble() * limit) / safeW).roundToInt().coerceIn(1, limit)
        } else {
            outH = limit
            outW = ((safeW.toDouble() * limit) / safeH).roundToInt().coerceIn(1, limit)
        }
        val pixels = IntArray(outW * outH)
        for (y in 0 until outH) {
            val sy = ((y.toLong() * safeH) / outH).toInt().coerceIn(0, safeH - 1)
            val row = y * outW
            for (x in 0 until outW) {
                val sx = ((x.toLong() * safeW) / outW).toInt().coerceIn(0, safeW - 1)
                val ci = sampleColorIndex(sx, sy, color1Idx, color2Idx, transparentBg)
                pixels[row + x] = if (ci == null) {
                    0x00000000
                } else {
                    val o = (ci and 0xFF) * 3
                    val r = if (o + 2 < palette.size) palette[o].toInt() and 0xFF else 0
                    val g = if (o + 2 < palette.size) palette[o + 1].toInt() and 0xFF else 0
                    val b = if (o + 2 < palette.size) palette[o + 2].toInt() and 0xFF else 0
                    (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
        }
        return Bitmap.createBitmap(pixels, outW, outH, Bitmap.Config.ARGB_8888)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is StitchPattern) return false
        return id == other.id &&
            containerId == other.containerId &&
            name == other.name &&
            width == other.width &&
            height == other.height &&
            isMultiColor == other.isMultiColor &&
            defaultColor1Idx == other.defaultColor1Idx &&
            defaultColor2Idx == other.defaultColor2Idx &&
            savedTransparentBg == other.savedTransparentBg &&
            cells.contentEquals(other.cells) &&
            (transparentMask?.contentEquals(other.transparentMask ?: ByteArray(0))
                ?: (other.transparentMask == null))
    }

    override fun hashCode(): Int {
        var r = id.hashCode()
        r = 31 * r + containerId.hashCode()
        r = 31 * r + name.hashCode()
        r = 31 * r + width
        r = 31 * r + height
        r = 31 * r + fastContentHash()
        r = 31 * r + isMultiColor.hashCode()
        r = 31 * r + (defaultColor1Idx ?: -1)
        r = 31 * r + (defaultColor2Idx ?: -1)
        r = 31 * r + savedTransparentBg.hashCode()
        return r
    }
}

/**
 * Snapshot of a pattern + its 2 chosen colors attached to a drawn VectorObject.
 */
data class PatternFillSpec(
    val pattern: StitchPattern,
    val color1Idx: Int,
    val color2Idx: Int,
    val transparentBg: Boolean = false,
)

object DefaultPatterns {

    val DEFAULT_SIZES = listOf(4, 6, 8, 12, 16, 18, 24, 32, 48, 64)

    fun defaultContainers(): List<PatternContainer> = DEFAULT_SIZES.map { sz ->
        PatternContainer(
            id = "c_${sz}x${sz}",
            name = "${sz}×${sz}",
            width = sz,
            height = sz,
            isBuiltIn = true,
        )
    }

    fun starterPatterns(): List<StitchPattern> = listOf(
        // 4x4 Piqué / Birdseye 2x2
        StitchPattern(
            id = "starter_pique_4x4",
            containerId = "c_4x4",
            name = "Piqué 2×2",
            width = 4,
            height = 4,
            cells = ByteArray(16) { i ->
                val x = i % 4
                val y = i / 4
                if (((x / 2) + (y / 2)) % 2 == 0) 1 else 0
            },
            defaultColor1Idx = 1,
            defaultColor2Idx = 4,
            savedTransparentBg = false,
        ),
        // 4x4 Diagonal Twill
        StitchPattern(
            id = "starter_sarga_4x4",
            containerId = "c_4x4",
            name = "Sarga 4×4",
            width = 4,
            height = 4,
            cells = ByteArray(16) { i ->
                val x = i % 4
                val y = i / 4
                if ((x + y) % 4 < 2) 1 else 0
            },
            defaultColor1Idx = 1,
            defaultColor2Idx = 4,
            savedTransparentBg = false,
        ),
        // 6x6 Rib / Canalé 3x3
        StitchPattern(
            id = "starter_canale_6x6",
            containerId = "c_6x6",
            name = "Canalé 3×3",
            width = 6,
            height = 6,
            cells = ByteArray(36) { i ->
                val x = i % 6
                if (x < 3) 1 else 0
            },
            defaultColor1Idx = 1,
            defaultColor2Idx = 4,
            savedTransparentBg = false,
        ),
        // 8x8 Diamond
        StitchPattern(
            id = "starter_rombo_8x8",
            containerId = "c_8x8",
            name = "Rombo 8×8",
            width = 8,
            height = 8,
            cells = ByteArray(64) { i ->
                val x = i % 8
                val y = i / 8
                val dist = abs(x - 3.5f) + abs(y - 3.5f)
                if (dist <= 3.1f) 1 else 0
            },
            defaultColor1Idx = 1,
            defaultColor2Idx = 4,
            savedTransparentBg = false,
        ),
        // 12x12 Espiga / Herringbone
        StitchPattern(
            id = "starter_espiga_12x12",
            containerId = "c_12x12",
            name = "Espiga 12×12",
            width = 12,
            height = 12,
            cells = ByteArray(144) { i ->
                val x = i % 12
                val y = i / 12
                val v = if (x < 6) (x + y) % 4 else ((11 - x) + y) % 4
                if (v < 2) 1 else 0
            },
            defaultColor1Idx = 1,
            defaultColor2Idx = 4,
            savedTransparentBg = false,
        ),
        // 18x18 Rayas Verticales (preserves classic Santoni vertical stripes inside 18x18!)
        StitchPattern(
            id = "starter_rayas_18x18",
            containerId = "c_18x18",
            name = "Rayas Vert. 9/9",
            width = 18,
            height = 18,
            cells = ByteArray(18 * 18) { i ->
                val x = i % 18
                if (x < 9) 1 else 0
            },
            defaultColor1Idx = 1,
            defaultColor2Idx = 4,
            savedTransparentBg = false,
        ),
    )
}
