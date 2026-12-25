package com.example.engine

import kotlin.math.roundToInt

enum class PerfectionPreset(val labelEs: String) {
    AUTO_PRO("Auto Pro"),
    SOCK_JACQUARD("Calcetín"),
    SANTONI_SEAMLESS("Santoni"),
    GENTLE("Suave"),
}

data class PerfectionConfig(
    val removeSpeckles: Boolean = true,
    val dejag: Boolean = true,
    val dejagStrength: Int = 2,
    val straightenHV: Boolean = true,
    val straightenTolerance: Int = 2,
    val closeClashes8S: Boolean = false,
    val autoTrim: Boolean = false,
) {
    companion object {
        fun forPreset(preset: PerfectionPreset): PerfectionConfig = when (preset) {
            PerfectionPreset.AUTO_PRO -> PerfectionConfig(
                removeSpeckles = true,
                dejag = true,
                dejagStrength = 2,
                straightenHV = true,
                straightenTolerance = 2,
                closeClashes8S = false,
                autoTrim = false,
            )
            PerfectionPreset.SOCK_JACQUARD -> PerfectionConfig(
                removeSpeckles = true,
                dejag = true,
                dejagStrength = 2,
                straightenHV = true,
                straightenTolerance = 1,
                closeClashes8S = false,
                autoTrim = true,
            )
            PerfectionPreset.SANTONI_SEAMLESS -> PerfectionConfig(
                removeSpeckles = true,
                dejag = true,
                dejagStrength = 3,
                straightenHV = true,
                straightenTolerance = 2,
                closeClashes8S = true,
                autoTrim = false,
            )
            PerfectionPreset.GENTLE -> PerfectionConfig(
                removeSpeckles = true,
                dejag = true,
                dejagStrength = 1,
                straightenHV = false,
                straightenTolerance = 1,
                closeClashes8S = false,
                autoTrim = false,
            )
        }
    }
}

data class PerfectionResult(
    val indices: ByteArray,
    val width: Int,
    val height: Int,
    val specklesRemoved: Int,
    val dejagFixed: Int,
    val straightenFixed: Int,
    val clashesClosed: Int,
    val trimmed: Boolean,
) {
    val totalPixelsChanged: Int
        get() = specklesRemoved + dejagFixed + straightenFixed + clashesClosed
}

data class ColorLayerState(
    val colorIdx: Int,
    val pixelCount: Int,
    val visible: Boolean = true,
    val alpha: Float = 1f,
)

enum class LayerBackdrop(val labelEs: String, val argb: Int) {
    WHITE("Blanco", 0xFFFFFFFF.toInt()),
    GRAY("Gris 50%", 0xFF808080.toInt()),
    BLACK("Negro", 0xFF101216.toInt()),
    CHECKER("Ajedrez", 0x00000000),
}

/**
 * Motor unificado «Perfección»:
 * 1) Encadena automáticamente todas las herramientas de limpieza 1:1 (Motas, Refinar Bordes De-jag,
 *    Ortogonales H/V, Colisiones 8S y Auto-recorte opcional) sin anti-aliasing.
 * 2) Separa el diseño en capas independientes por color Photon para activar/ocultar, aislar ("Solo")
 *    y variar la transparencia de cada capa sobre distintos fondos.
 */
object PerfectionEngine {

    fun runAutomatedPerfection(
        src: ByteArray,
        width: Int,
        height: Int,
        protectedColors: Set<Int> = emptySet(),
        config: PerfectionConfig = PerfectionConfig(),
    ): PerfectionResult {
        if (src.size != width * height || width < 2 || height < 2) {
            return PerfectionResult(src.copyOf(), width, height, 0, 0, 0, 0, false)
        }

        var cur = src.copyOf()
        var curW = width
        var curH = height
        var speckles = 0
        var dejag = 0
        var hv = 0
        var clashes = 0
        var trimmed = false

        // 1. Limpiar motas aisladas respetando colores protegidos
        if (config.removeSpeckles) {
            val (cleaned, count) = IndexCleanup.removeSpeckles(cur, curW, curH)
            if (count > 0) {
                if (protectedColors.isEmpty()) {
                    cur = cleaned
                    speckles = count
                } else {
                    var applied = 0
                    for (i in cur.indices) {
                        val orig = cur[i].toInt() and 0xFF
                        val next = cleaned[i].toInt() and 0xFF
                        if (orig != next && orig !in protectedColors) {
                            cur[i] = cleaned[i]
                            applied++
                        }
                    }
                    speckles = applied
                }
            }
        }

        // 2. Refinar bordes dentados (De-jag)
        if (config.dejag) {
            val res = EdgeCleanupEngine.cleanJaggedEdges(
                src = cur,
                width = curW,
                height = curH,
                options = DejagOptions(
                    targetColorIdx = null,
                    bgColorIdx = null,
                    strength = config.dejagStrength.coerceIn(1, 5),
                    passes = 1,
                    axis = DejagAxis.BOTH,
                    remove1PxTeeth = true,
                    preserveThinWidth = true,
                    protectedColors = protectedColors,
                ),
            )
            cur = res.indices
            dejag = res.changedPixels
        }

        // 3. Alinear ortogonales H/V
        if (config.straightenHV) {
            val res = EdgeCleanupEngine.straightenStraightEdges(
                src = cur,
                width = curW,
                height = curH,
                options = StraightenHVOptions(
                    targetColorIdx = null,
                    bgColorIdx = null,
                    tolerancePx = config.straightenTolerance.coerceIn(1, 4),
                    minLineLength = 12,
                    axis = DejagAxis.BOTH,
                    remove1PxTeeth = true,
                    preserveThinWidth = true,
                    protectedColors = protectedColors,
                ),
            )
            cur = res.indices
            hv = res.changedPixels
        }

        // 4. Auto-cierre de choques 8 Sistemas (Santoni) si está activo y existen #9 y #50
        if (config.closeClashes8S) {
            val present = EdgeCleanupEngine.detectCanvasColors(cur, limit = 64).map { it.first }.toSet()
            if (9 in present && 50 in present && 9 !in protectedColors) {
                val res = EdgeCleanupEngine.closeColorClashes(
                    src = cur,
                    width = curW,
                    height = curH,
                    options = ClashCloseOptions(
                        targetIdx = 9,
                        borderIdx = 50,
                        replaceIdx = 1,
                        gapPx = 2,
                        includeDiag = true,
                        protectedColors = protectedColors,
                    ),
                )
                cur = res.indices
                clashes = res.changedPixels
            }
        }

        // 5. Auto-recorte opcional de márgenes vacíos
        if (config.autoTrim) {
            val auto = CanvasCropEngine.detectAutoTrimBounds(cur, curW, curH)
            if (auto.width < curW || auto.height < curH) {
                val (cropped, _) = CanvasCropEngine.cropIndexBuffer(cur, curW, curH, auto)
                cur = cropped
                curW = auto.width
                curH = auto.height
                trimmed = true
            }
        }

        return PerfectionResult(
            indices = cur,
            width = curW,
            height = curH,
            specklesRemoved = speckles,
            dejagFixed = dejag,
            straightenFixed = hv,
            clashesClosed = clashes,
            trimmed = trimmed,
        )
    }

    /**
     * Extrae cada índice de color presente en el diseño como una capa independiente,
     * ordenada de mayor a menor número de píxeles.
     */
    fun extractColorLayers(indices: ByteArray): List<ColorLayerState> {
        val counts = IntArray(256)
        for (b in indices) counts[b.toInt() and 0xFF]++
        val list = ArrayList<ColorLayerState>()
        for (i in 0 until 256) {
            if (counts[i] > 0) {
                list.add(ColorLayerState(colorIdx = i, pixelCount = counts[i], visible = true, alpha = 1f))
            }
        }
        list.sortByDescending { it.pixelCount }
        return list
    }

    /**
     * Compone las capas por color sobre el fondo elegido aplicando visibilidad y transparencia
     * por cada capa sin modificar el buffer 8-bit original.
     */
    fun compositeColorLayersToArgb(
        indices: ByteArray,
        width: Int,
        height: Int,
        palette: ByteArray,
        layers: List<ColorLayerState>,
        backdrop: LayerBackdrop,
    ): IntArray {
        val out = IntArray(width * height)
        if (indices.size != width * height) return out

        val alphaLut = FloatArray(256) { 0f }
        for (l in layers) {
            alphaLut[l.colorIdx and 0xFF] = if (l.visible) l.alpha.coerceIn(0f, 1f) else 0f
        }

        val rLut = IntArray(256)
        val gLut = IntArray(256)
        val bLut = IntArray(256)
        for (c in 0 until 256) {
            val o = c * 3
            rLut[c] = if (o + 2 < palette.size) palette[o].toInt() and 0xFF else 0
            gLut[c] = if (o + 2 < palette.size) palette[o + 1].toInt() and 0xFF else 0
            bLut[c] = if (o + 2 < palette.size) palette[o + 2].toInt() and 0xFF else 0
        }

        val solidBg = backdrop.argb
        val bgR = (solidBg ushr 16) and 0xFF
        val bgG = (solidBg ushr 8) and 0xFF
        val bgB = solidBg and 0xFF
        val isChecker = backdrop == LayerBackdrop.CHECKER
        val cell = (maxOf(width, height) / 48).coerceIn(2, 24)

        for (y in 0 until height) {
            val rowOff = y * width
            val cy = y / cell
            for (x in 0 until width) {
                val cIdx = indices[rowOff + x].toInt() and 0xFF
                val a = alphaLut[cIdx]
                val curBgR: Int
                val curBgG: Int
                val curBgB: Int
                if (isChecker) {
                    val odd = ((x / cell) + cy) % 2 == 1
                    val v = if (odd) 203 else 241
                    curBgR = v; curBgG = v; curBgB = v
                } else {
                    curBgR = bgR; curBgG = bgG; curBgB = bgB
                }
                if (a <= 0.001f) {
                    out[rowOff + x] = (0xFF shl 24) or (curBgR shl 16) or (curBgG shl 8) or curBgB
                } else if (a >= 0.999f) {
                    out[rowOff + x] = (0xFF shl 24) or (rLut[cIdx] shl 16) or (gLut[cIdx] shl 8) or bLut[cIdx]
                } else {
                    val inv = 1f - a
                    val rr = (rLut[cIdx] * a + curBgR * inv).roundToInt().coerceIn(0, 255)
                    val gg = (gLut[cIdx] * a + curBgG * inv).roundToInt().coerceIn(0, 255)
                    val bb = (bLut[cIdx] * a + curBgB * inv).roundToInt().coerceIn(0, 255)
                    out[rowOff + x] = (0xFF shl 24) or (rr shl 16) or (gg shl 8) or bb
                }
            }
        }
        return out
    }
}
