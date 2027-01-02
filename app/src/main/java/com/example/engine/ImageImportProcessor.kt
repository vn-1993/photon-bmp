package com.example.engine

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * One detected color channel inside an imported overlay image.
 */
data class OverlayColorSlot(
    val slotId: Int,
    val sourceArgb: Int,
    val mappedPhotonIdx: Int,
    val transparent: Boolean = false,
    val pixelPercent: Float = 0f,
)

/**
 * Processed imported image ready for the Mini Import Panel or for placement on the base BMP.
 */
data class PreparedOverlayImport(
    val sourceName: String,
    val isNative8BitBmp: Boolean,
    val rawPixelsArgb: IntArray?,      // Kept during dialog so re-quantizing with different color counts is instant
    val rawWidth: Int,
    val rawHeight: Int,
    val enhanceEnabled: Boolean,
    val maxColors: Int,
    val slotMap: ByteArray,            // length rawWidth * rawHeight; each byte is slotId (0..slots.lastIndex)
    val slots: List<OverlayColorSlot>,
    val targetWidth: Int,
    val targetHeight: Int,
) {
    /**
     * Produces final index buffer (0..255) and transparency mask (1 = transparent, 0 = opaque)
     * at [rawWidth] x [rawHeight] using current slot remappings & transparency toggles.
     */
    fun buildIndexedAndMask(): Pair<ByteArray, ByteArray> {
        val len = slotMap.size
        val idxBuf = ByteArray(len)
        val maskBuf = ByteArray(len)
        val slotCount = slots.size
        val mapped = IntArray(slotCount) { slots[it].mappedPhotonIdx }
        val trans = BooleanArray(slotCount) { slots[it].transparent }
        for (i in 0 until len) {
            val s = (slotMap[i].toInt() and 0xFF).coerceIn(0, max(0, slotCount - 1))
            if (slotCount == 0 || trans[s]) {
                maskBuf[i] = 1
                idxBuf[i] = 0
            } else {
                maskBuf[i] = 0
                idxBuf[i] = mapped[s].toByte()
            }
        }
        return Pair(idxBuf, maskBuf)
    }

    fun buildPreviewBitmap(palette: ByteArray): Bitmap {
        val (idxBuf, maskBuf) = buildIndexedAndMask()
        return ImageImportProcessor.buildOverlayBitmap(rawWidth, rawHeight, idxBuf, maskBuf, palette)
    }
}

/**
 * Decodes, enhances, quantizes (k-means + speckle cleanup), and maps non-BMP/BMP overlay images
 * to official Photon TOP2/EVO colors with per-color transparency support.
 */
object ImageImportProcessor {

    private const val MAX_IMPORT_DIM = 1024

    fun prepareFromBytes(
        bytes: ByteArray,
        sourceName: String,
        maxColors: Int = 5,
        enhance: Boolean = true,
    ): PreparedOverlayImport? {
        // 1. Check if it's already a native 8-bit BMP -> preserve exact indices without lossy re-quantization!
        val nativeBmp = BmpCodec.tryDecodeNativeBmp(bytes)
        if (nativeBmp != null && nativeBmp.isNative8Bit) {
            val w = nativeBmp.width
            val h = nativeBmp.height
            val counts = IntArray(256)
            for (b in nativeBmp.indices) counts[b.toInt() and 0xFF]++
            val usedIndices = (0 until 256).filter { counts[it] > 0 }
                .sortedByDescending { counts[it] }
                .take(24)
            val idxToSlot = IntArray(256) { 0 }
            val total = max(1, w * h).toFloat()
            val slots = usedIndices.mapIndexed { slotId, ci ->
                idxToSlot[ci] = slotId
                val o = ci * 3
                val r = nativeBmp.palette[o].toInt() and 0xFF
                val g = nativeBmp.palette[o + 1].toInt() and 0xFF
                val b = nativeBmp.palette[o + 2].toInt() and 0xFF
                OverlayColorSlot(
                    slotId = slotId,
                    sourceArgb = (0xFF shl 24) or (r shl 16) or (g shl 8) or b,
                    mappedPhotonIdx = ci,
                    transparent = false,
                    pixelPercent = (counts[ci] / total) * 100f,
                )
            }
            val slotMap = ByteArray(w * h) { i ->
                idxToSlot[nativeBmp.indices[i].toInt() and 0xFF].toByte()
            }
            return PreparedOverlayImport(
                sourceName = sourceName,
                isNative8BitBmp = true,
                rawPixelsArgb = null,
                rawWidth = w,
                rawHeight = h,
                enhanceEnabled = false,
                maxColors = slots.size,
                slotMap = slotMap,
                slots = slots,
                targetWidth = w,
                targetHeight = h,
            )
        }

        // 2. Non-8bit BMP (PNG, JPG, WebP, 24-bit BMP): decode via BitmapFactory
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val origW = decoded.width
        val origH = decoded.height
        if (origW <= 0 || origH <= 0) {
            decoded.recycle()
            return null
        }

        // Scale down overly huge photos for crisp responsive manipulation while preserving aspect ratio
        val scale = min(1f, MAX_IMPORT_DIM.toFloat() / max(origW, origH).toFloat())
        val w = max(1, (origW * scale).roundToInt())
        val h = max(1, (origH * scale).roundToInt())
        val workBmp = if (w != origW || h != origH) {
            Bitmap.createScaledBitmap(decoded, w, h, true).also { decoded.recycle() }
        } else {
            decoded
        }

        val rawPixels = IntArray(w * h)
        workBmp.getPixels(rawPixels, 0, w, 0, 0, w, h)
        workBmp.recycle()

        return quantizeRawPixels(
            sourceName = sourceName,
            rawPixels = rawPixels,
            width = w,
            height = h,
            maxColors = maxColors,
            enhance = enhance,
            targetWidth = w,
            targetHeight = h,
        )
    }

    fun reprocessNonBmp(
        current: PreparedOverlayImport,
        maxColors: Int,
        enhance: Boolean,
    ): PreparedOverlayImport {
        val raw = current.rawPixelsArgb ?: return current
        return quantizeRawPixels(
            sourceName = current.sourceName,
            rawPixels = raw,
            width = current.rawWidth,
            height = current.rawHeight,
            maxColors = maxColors,
            enhance = enhance,
            targetWidth = current.targetWidth,
            targetHeight = current.targetHeight,
        )
    }

    // =========================================================================
    // CONVERSIÓN A LIENZO BASE (v5): galería → convertir a BMP Photon
    // =========================================================================

    /** Tope de píxeles para convertir a lienzo sin reventar memoria (1440×4360 ≈ 6.3 M). */
    private const val MAX_BASE_PIXELS = 9_500_000
    private const val MAX_BASE_W = 2600
    private const val MAX_BASE_H = 9000

    /**
     * Prepara una imagen cualquiera (PNG/JPG/BMP 24-bit) como lienzo base Photon:
     * NO reduce a 1024 como el overlay; conserva el tamaño real (con topes de
     * seguridad), aplica la curva de brillo/sombras antes de cuantizar y mapea
     * solo a la paleta del modo activo (TOP2 o EVO). Si es BMP nativo 8-bit,
     * preserva los índices exactos (la UI ofrece además «Abrir directo»).
     */
    fun prepareBaseConversion(
        bytes: ByteArray,
        sourceName: String,
        maxColors: Int = 5,
        enhance: Boolean = true,
        brightness: Int = 0,
        shadows: Int = 0,
        paletteMode: PaletteMode = PaletteMode.TOP2,
    ): PreparedOverlayImport? {
        // BMP nativo 8-bit: índices exactos, sin recuantizar
        val native = BmpCodec.tryDecodeNativeBmp(bytes)
        if (native != null && native.isNative8Bit) {
            return prepareFromBytes(bytes, sourceName, maxColors, enhance)
        }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val origW = decoded.width
        val origH = decoded.height
        if (origW <= 0 || origH <= 0) {
            decoded.recycle()
            return null
        }
        var scale = min(1f, MAX_BASE_W.toFloat() / origW)
        scale = min(scale, MAX_BASE_H.toFloat() / origH)
        val totalPx = origW.toDouble() * origH.toDouble()
        if (totalPx > MAX_BASE_PIXELS) {
            scale = min(scale, kotlin.math.sqrt(MAX_BASE_PIXELS / totalPx).toFloat())
        }
        val w = max(1, (origW * scale).roundToInt())
        val h = max(1, (origH * scale).roundToInt())
        val workBmp = if (w != origW || h != origH) {
            Bitmap.createScaledBitmap(decoded, w, h, true).also { decoded.recycle() }
        } else {
            decoded
        }
        val rawPixels = IntArray(w * h)
        workBmp.getPixels(rawPixels, 0, w, 0, 0, w, h)
        workBmp.recycle()
        return quantizeRawPixels(
            sourceName = sourceName,
            rawPixels = rawPixels,
            width = w,
            height = h,
            maxColors = maxColors,
            enhance = enhance,
            targetWidth = w,
            targetHeight = h,
            brightness = brightness,
            shadows = shadows,
            allowEvo = paletteMode == PaletteMode.EVO,
            forceOpaque = true,
        )
    }

    fun reprocessBaseConversion(
        current: PreparedOverlayImport,
        maxColors: Int,
        enhance: Boolean,
        brightness: Int,
        shadows: Int,
        paletteMode: PaletteMode,
    ): PreparedOverlayImport {
        val raw = current.rawPixelsArgb ?: return current
        return quantizeRawPixels(
            sourceName = current.sourceName,
            rawPixels = raw,
            width = current.rawWidth,
            height = current.rawHeight,
            maxColors = maxColors,
            enhance = enhance,
            targetWidth = current.targetWidth,
            targetHeight = current.targetHeight,
            brightness = brightness,
            shadows = shadows,
            allowEvo = paletteMode == PaletteMode.EVO,
            forceOpaque = true,
        )
    }

    /**
     * Curva de tono pre-cuantización:
     * - Brillo (luces) 0..100: empuja los píxeles claros hacia el blanco con peso
     *   cúbico de su luminosidad → los claros contaminados de oscuros se agrupan
     *   con el grupo claro al cuantizar y las motas oscuras en blancos se reducen.
     * - Sombras 0..100: lo contrario, profundiza los oscuros con peso cúbico de
     *   (1 − luminosidad) → limpia motas claras dentro de zonas oscuras.
     */
    fun applyToneCurve(src: IntArray, brightness: Int, shadows: Int): IntArray {
        val bAmt = brightness.coerceIn(0, 100) / 100f
        val sAmt = shadows.coerceIn(0, 100) / 100f
        if (bAmt <= 0f && sAmt <= 0f) return src
        val out = IntArray(src.size)
        for (i in src.indices) {
            val px = src[i]
            val a = (px ushr 24) and 0xFF
            if (a < 128) {
                out[i] = px
                continue
            }
            var r = (px shr 16) and 0xFF
            var g = (px shr 8) and 0xFF
            var b = px and 0xFF
            val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
            if (bAmt > 0f) {
                val push = bAmt * lum * lum * lum
                r += ((255 - r) * push).roundToInt()
                g += ((255 - g) * push).roundToInt()
                b += ((255 - b) * push).roundToInt()
            }
            if (sAmt > 0f) {
                val inv = 1f - lum
                val pull = sAmt * inv * inv * inv
                r -= (r * pull).roundToInt()
                g -= (g * pull).roundToInt()
                b -= (b * pull).roundToInt()
            }
            out[i] = (a shl 24) or
                (r.coerceIn(0, 255) shl 16) or
                (g.coerceIn(0, 255) shl 8) or
                b.coerceIn(0, 255)
        }
        return out
    }

    /**
     * Une varios grupos de color (slots) en uno solo: los píxeles de todos los
     * grupos seleccionados pasan al grupo destino (el de mayor área) y heredan
     * su índice Photon. El color fuente del grupo unido es el promedio ponderado.
     */
    fun mergeSlots(
        draft: PreparedOverlayImport,
        slotIds: Set<Int>,
    ): PreparedOverlayImport {
        if (slotIds.size < 2) return draft
        val selected = draft.slots.filter { it.slotId in slotIds }
        if (selected.size < 2) return draft
        val target = selected.maxByOrNull { it.pixelPercent } ?: return draft

        // Promedio ponderado del color fuente de los grupos unidos
        var sumW = 0f
        var sumR = 0f
        var sumG = 0f
        var sumB = 0f
        var sumPct = 0f
        for (s in selected) {
            val argb = if (s.sourceArgb == 0) 0xFFFFFFFF.toInt() else s.sourceArgb
            val wgt = max(0.01f, s.pixelPercent)
            sumR += ((argb shr 16) and 0xFF) * wgt
            sumG += ((argb shr 8) and 0xFF) * wgt
            sumB += (argb and 0xFF) * wgt
            sumW += wgt
            sumPct += s.pixelPercent
        }
        val mergedArgb = (0xFF shl 24) or
            ((sumR / sumW).roundToInt().coerceIn(0, 255) shl 16) or
            ((sumG / sumW).roundToInt().coerceIn(0, 255) shl 8) or
            (sumB / sumW).roundToInt().coerceIn(0, 255)

        // Renumerar: el grupo unido ocupa el lugar del primer slot seleccionado
        val oldToNew = IntArray(draft.slots.size) { -1 }
        val newSlots = ArrayList<OverlayColorSlot>(draft.slots.size)
        var mergedPlaced = false
        for (s in draft.slots) {
            if (s.slotId in slotIds) {
                if (!mergedPlaced) {
                    val newId = newSlots.size
                    newSlots.add(
                        OverlayColorSlot(
                            slotId = newId,
                            sourceArgb = mergedArgb,
                            mappedPhotonIdx = target.mappedPhotonIdx,
                            transparent = target.transparent,
                            pixelPercent = sumPct,
                        )
                    )
                    mergedPlaced = true
                }
                oldToNew[s.slotId] = newSlots.size - 1
            } else {
                oldToNew[s.slotId] = newSlots.size
                newSlots.add(s.copy(slotId = newSlots.size))
            }
        }
        val newMap = ByteArray(draft.slotMap.size)
        for (i in draft.slotMap.indices) {
            val old = draft.slotMap[i].toInt() and 0xFF
            newMap[i] = (oldToNew.getOrElse(old) { 0 }).toByte()
        }
        return draft.copy(slotMap = newMap, slots = newSlots)
    }

    /** Remuestreo nearest-neighbor de un buffer de índices (para el tamaño destino). */
    fun resampleIndicesNearest(
        idx: ByteArray,
        w: Int,
        h: Int,
        targetW: Int,
        targetH: Int,
    ): ByteArray {
        if (w == targetW && h == targetH) return idx
        val out = ByteArray(targetW * targetH)
        for (y in 0 until targetH) {
            val sy = ((y.toLong() * h) / targetH).toInt().coerceIn(0, h - 1)
            val srcRow = sy * w
            val dstRow = y * targetW
            for (x in 0 until targetW) {
                val sx = ((x.toLong() * w) / targetW).toInt().coerceIn(0, w - 1)
                out[dstRow + x] = idx[srcRow + sx]
            }
        }
        return out
    }

    private fun quantizeRawPixels(
        sourceName: String,
        rawPixels: IntArray,
        width: Int,
        height: Int,
        maxColors: Int,
        enhance: Boolean,
        targetWidth: Int,
        targetHeight: Int,
        brightness: Int = 0,
        shadows: Int = 0,
        allowEvo: Boolean = true,
        forceOpaque: Boolean = false,
    ): PreparedOverlayImport {
        val len = width * height
        // Conversión a lienzo: el alfa se compone sobre blanco (sin transparencia)
        val basePixels = if (forceOpaque) {
            IntArray(len) { i ->
                val px = rawPixels[i]
                val a = (px ushr 24) and 0xFF
                if (a < 128) 0xFFFFFFFF.toInt() else (0xFF shl 24) or (px and 0x00FFFFFF)
            }
        } else {
            rawPixels
        }
        val toned = if (brightness > 0 || shadows > 0) {
            applyToneCurve(basePixels, brightness, shadows)
        } else {
            basePixels
        }
        val working = if (enhance) enhanceContrastAndSharpen(toned, width, height) else toned

        // Detect transparent alpha pixels (PNG with alpha channel)
        var hasAlphaTransparency = false
        val opaqueIndices = ArrayList<Int>(len)
        for (i in 0 until len) {
            val a = (working[i] ushr 24) and 0xFF
            if (a < 128) {
                hasAlphaTransparency = true
            } else {
                opaqueIndices.add(i)
            }
        }

        val k = maxColors.coerceIn(2, 12)
        if (opaqueIndices.isEmpty()) {
            val emptySlot = OverlayColorSlot(0, 0x00000000, 5, transparent = true, pixelPercent = 100f)
            return PreparedOverlayImport(
                sourceName = sourceName,
                isNative8BitBmp = false,
                rawPixelsArgb = rawPixels,
                rawWidth = width,
                rawHeight = height,
                enhanceEnabled = enhance,
                maxColors = k,
                slotMap = ByteArray(len),
                slots = listOf(emptySlot),
                targetWidth = targetWidth,
                targetHeight = targetHeight,
            )
        }

        // Fast k-means++ style clustering on sampled pixels (clean, removes JPEG noise!)
        val sampleStep = max(1, opaqueIndices.size / 4096)
        val sampleCount = (opaqueIndices.size + sampleStep - 1) / sampleStep
        val sr = IntArray(sampleCount)
        val sg = IntArray(sampleCount)
        val sb = IntArray(sampleCount)
        var si = 0
        var idx = 0
        while (idx < opaqueIndices.size && si < sampleCount) {
            val px = working[opaqueIndices[idx]]
            sr[si] = (px shr 16) and 0xFF
            sg[si] = (px shr 8) and 0xFF
            sb[si] = px and 0xFF
            si++
            idx += sampleStep
        }

        // Seed centroids with farthest-point sampling for crisp distinct textile colors
        val cr = IntArray(k)
        val cg = IntArray(k)
        val cb = IntArray(k)
        cr[0] = sr[0]
        cg[0] = sg[0]
        cb[0] = sb[0]
        val minDistSq = IntArray(si) { Int.MAX_VALUE }
        var actualK = 1
        while (actualK < k) {
            var farthestIdx = -1
            var farthestDist = -1
            val prevR = cr[actualK - 1]
            val prevG = cg[actualK - 1]
            val prevB = cb[actualK - 1]
            for (j in 0 until si) {
                val dr = sr[j] - prevR
                val dg = sg[j] - prevG
                val db = sb[j] - prevB
                val d = dr * dr + dg * dg + db * db
                if (d < minDistSq[j]) minDistSq[j] = d
                if (minDistSq[j] > farthestDist) {
                    farthestDist = minDistSq[j]
                    farthestIdx = j
                }
            }
            if (farthestIdx < 0 || farthestDist <= 12) break
            cr[actualK] = sr[farthestIdx]
            cg[actualK] = sg[farthestIdx]
            cb[actualK] = sb[farthestIdx]
            actualK++
        }

        // 8 K-means refinement iterations
        val sumR = LongArray(actualK)
        val sumG = LongArray(actualK)
        val sumB = LongArray(actualK)
        val cnt = IntArray(actualK)
        repeat(8) {
            sumR.fill(0L)
            sumG.fill(0L)
            sumB.fill(0L)
            cnt.fill(0)
            for (j in 0 until si) {
                val r = sr[j]
                val g = sg[j]
                val b = sb[j]
                var best = 0
                var bestD = Int.MAX_VALUE
                for (c in 0 until actualK) {
                    val dr = r - cr[c]
                    val dg = g - cg[c]
                    val db = b - cb[c]
                    val d = dr * dr + dg * dg + db * db
                    if (d < bestD) {
                        bestD = d
                        best = c
                    }
                }
                sumR[best] += r
                sumG[best] += g
                sumB[best] += b
                cnt[best]++
            }
            for (c in 0 until actualK) {
                if (cnt[c] > 0) {
                    cr[c] = (sumR[c] / cnt[c]).toInt()
                    cg[c] = (sumG[c] / cnt[c]).toInt()
                    cb[c] = (sumB[c] / cnt[c]).toInt()
                }
            }
        }

        // Assign every pixel to nearest centroid (or alpha slot if transparent)
        val alphaSlotId = if (hasAlphaTransparency) actualK else -1
        val totalSlots = if (hasAlphaTransparency) actualK + 1 else actualK
        var slotMap = ByteArray(len)
        val slotCounts = IntArray(totalSlots)

        for (i in 0 until len) {
            val px = working[i]
            val a = (px ushr 24) and 0xFF
            if (a < 128 && alphaSlotId >= 0) {
                slotMap[i] = alphaSlotId.toByte()
                slotCounts[alphaSlotId]++
            } else {
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                var best = 0
                var bestD = Int.MAX_VALUE
                for (c in 0 until actualK) {
                    val dr = r - cr[c]
                    val dg = g - cg[c]
                    val db = b - cb[c]
                    val d = dr * dr + dg * dg + db * db
                    if (d < bestD) {
                        bestD = d
                        best = c
                    }
                }
                slotMap[i] = best.toByte()
                slotCounts[best]++
            }
        }

        // Mode despeckle pass when enhance is enabled -> removes isolated JPEG fringe dots!
        if (enhance && width >= 3 && height >= 3) {
            slotMap = despeckleSlotMap(slotMap, width, height, totalSlots)
            slotCounts.fill(0)
            for (b in slotMap) slotCounts[b.toInt() and 0xFF]++
        }

        // Sort slots by pixel prevalence so largest areas appear first
        val order = (0 until totalSlots).filter { slotCounts[it] > 0 }
            .sortedByDescending { slotCounts[it] }
        val remapOrder = IntArray(totalSlots)
        order.forEachIndexed { newIdx, oldIdx -> remapOrder[oldIdx] = newIdx }
        for (i in 0 until len) {
            slotMap[i] = remapOrder[slotMap[i].toInt() and 0xFF].toByte()
        }

        val totalF = max(1, len).toFloat()
        val slots = order.mapIndexed { newId, oldId ->
            if (oldId == alphaSlotId) {
                OverlayColorSlot(
                    slotId = newId,
                    sourceArgb = 0x00000000,
                    mappedPhotonIdx = 5,
                    transparent = true,
                    pixelPercent = (slotCounts[oldId] / totalF) * 100f,
                )
            } else {
                val r = cr[oldId]
                val g = cg[oldId]
                val b = cb[oldId]
                val nearest = PhotonPalette.nearestPaletteIdx(r, g, b, allowEvo = allowEvo)
                OverlayColorSlot(
                    slotId = newId,
                    sourceArgb = (0xFF shl 24) or (r shl 16) or (g shl 8) or b,
                    mappedPhotonIdx = nearest,
                    transparent = false,
                    pixelPercent = (slotCounts[oldId] / totalF) * 100f,
                )
            }
        }

        return PreparedOverlayImport(
            sourceName = sourceName,
            isNative8BitBmp = false,
            rawPixelsArgb = rawPixels,
            rawWidth = width,
            rawHeight = height,
            enhanceEnabled = enhance,
            maxColors = k,
            slotMap = slotMap,
            slots = slots,
            targetWidth = targetWidth,
            targetHeight = targetHeight,
        )
    }

    /**
     * Mild contrast boost + 3x3 sharpening kernel to make non-BMP edges crisp before quantization.
     */
    private fun enhanceContrastAndSharpen(src: IntArray, w: Int, h: Int): IntArray {
        val out = src.copyOf()
        if (w < 3 || h < 3) return out
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val i = row + x
                val c = src[i]
                val a = (c ushr 24) and 0xFF
                if (a < 128) continue
                val n = src[i - w]
                val s = src[i + w]
                val l = src[i - 1]
                val r = src[i + 1]

                fun sharpCh(shift: Int): Int {
                    val cv = (c shr shift) and 0xFF
                    val avg = (((n shr shift) and 0xFF) + ((s shr shift) and 0xFF) +
                        ((l shr shift) and 0xFF) + ((r shr shift) and 0xFF)) / 4
                    val sharpened = cv + ((cv - avg) * 0.55f).roundToInt()
                    // Gentle S-contrast around 128
                    val contrasted = 128 + ((sharpened - 128) * 1.12f).roundToInt()
                    return contrasted.coerceIn(0, 255)
                }

                val nr = sharpCh(16)
                val ng = sharpCh(8)
                val nb = sharpCh(0)
                out[i] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
            }
        }
        return out
    }

    /**
     * 3x3 majority filter that eliminates isolated 1px anti-aliasing speckles while keeping edges sharp.
     */
    private fun despeckleSlotMap(src: ByteArray, w: Int, h: Int, numSlots: Int): ByteArray {
        val out = src.copyOf()
        val hist = IntArray(numSlots)
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val center = src[row + x].toInt() and 0xFF
                var sameNeighbors = 0
                hist.fill(0)
                for (dy in -1..1) {
                    val nr = (y + dy) * w
                    for (dx in -1..1) {
                        if (dx == 0 && dy == 0) continue
                        val v = src[nr + x + dx].toInt() and 0xFF
                        if (v == center) sameNeighbors++
                        if (v < numSlots) hist[v]++
                    }
                }
                // Replace only isolated 1px speckles (<= 1 matching neighbor out of 8)
                if (sameNeighbors <= 1) {
                    var bestSlot = center
                    var bestCount = 0
                    for (s in 0 until numSlots) {
                        if (hist[s] > bestCount) {
                            bestCount = hist[s]
                            bestSlot = s
                        }
                    }
                    out[row + x] = bestSlot.toByte()
                }
            }
        }
        return out
    }

    fun buildOverlayBitmap(
        width: Int,
        height: Int,
        colorIndices: ByteArray,
        transparentMask: ByteArray,
        palette: ByteArray,
    ): Bitmap {
        val lut = IntArray(256) { i ->
            val r = palette[i * 3].toInt() and 0xFF
            val g = palette[i * 3 + 1].toInt() and 0xFF
            val b = palette[i * 3 + 2].toInt() and 0xFF
            (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        val pixels = IntArray(width * height)
        for (i in pixels.indices) {
            pixels[i] = if (transparentMask[i].toInt() != 0) {
                0x00000000
            } else {
                lut[colorIndices[i].toInt() and 0xFF]
            }
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }

    /**
     * Resamples an [ImageOverlayObj] at its target dimensions (up to [PatternLimits.MAX_WIDTH] x [PatternLimits.MAX_HEIGHT],
     * non-square allowed) into a reusable [StitchPattern].
     */
    fun overlayToStitchPattern(
        overlay: ImageOverlayObj,
        patternId: String,
        containerId: String,
        name: String,
        targetW: Int,
        targetH: Int,
    ): StitchPattern {
        val outW = targetW.coerceIn(1, PatternLimits.MAX_WIDTH)
        val outH = targetH.coerceIn(1, PatternLimits.MAX_HEIGHT)
        val srcW = overlay.srcWidth
        val srcH = overlay.srcHeight
        val idxBuf = ByteArray(outW * outH)
        var hasTrans = false
        for (i in 0 until minOf(overlay.transparentMask.size, srcW * srcH)) {
            if (overlay.transparentMask[i].toInt() != 0) {
                hasTrans = true
                break
            }
        }
        val maskBuf: ByteArray? = if (hasTrans) ByteArray(outW * outH) else null
        val distinctOpaque = LinkedHashSet<Int>()
        val trackDistinct = (outW.toLong() * outH.toLong()) <= 262_144L
        var actualHasTrans = false

        if (outW == srcW && outH == srcH) {
            System.arraycopy(overlay.colorIndices, 0, idxBuf, 0, minOf(idxBuf.size, overlay.colorIndices.size))
            if (maskBuf != null) {
                System.arraycopy(overlay.transparentMask, 0, maskBuf, 0, minOf(maskBuf.size, overlay.transparentMask.size))
                actualHasTrans = true
            }
            if (trackDistinct) {
                for (i in idxBuf.indices) {
                    if (maskBuf != null && maskBuf[i].toInt() != 0) continue
                    distinctOpaque.add(idxBuf[i].toInt() and 0xFF)
                    if (distinctOpaque.size > 2) break
                }
            }
        } else {
            for (y in 0 until outH) {
                val sy = ((y.toLong() * srcH) / outH).toInt().coerceIn(0, srcH - 1)
                val dstRow = y * outW
                val srcRow = sy * srcW
                for (x in 0 until outW) {
                    val sx = ((x.toLong() * srcW) / outW).toInt().coerceIn(0, srcW - 1)
                    val sp = srcRow + sx
                    if (maskBuf != null && overlay.transparentMask[sp].toInt() != 0) {
                        maskBuf[dstRow + x] = 1
                        actualHasTrans = true
                    } else {
                        val ci = overlay.colorIndices[sp].toInt() and 0xFF
                        idxBuf[dstRow + x] = ci.toByte()
                        if (trackDistinct && distinctOpaque.size <= 2) distinctOpaque.add(ci)
                    }
                }
            }
        }

        // If small/medium overlay has <= 2 opaque colors, store as a recolorable 2-color stitch!
        return if (trackDistinct && !actualHasTrans && distinctOpaque.size <= 2) {
            val c1 = distinctOpaque.firstOrNull() ?: 3
            val bits = ByteArray(outW * outH) { i ->
                if ((idxBuf[i].toInt() and 0xFF) == c1) 1 else 0
            }
            StitchPattern(
                id = patternId,
                containerId = containerId,
                name = name,
                width = outW,
                height = outH,
                cells = bits,
                isMultiColor = false,
                transparentMask = null,
            )
        } else if (trackDistinct && actualHasTrans && distinctOpaque.size == 1 && maskBuf != null) {
            // Single visible color + transparent background -> 2-color stitch pattern (1 = shape, 0 = background)!
            val bits = ByteArray(outW * outH) { i ->
                if (maskBuf[i].toInt() == 0) 1 else 0
            }
            StitchPattern(
                id = patternId,
                containerId = containerId,
                name = name,
                width = outW,
                height = outH,
                cells = bits,
                isMultiColor = false,
                transparentMask = null,
            )
        } else {
            StitchPattern(
                id = patternId,
                containerId = containerId,
                name = name,
                width = outW,
                height = outH,
                cells = idxBuf,
                isMultiColor = true,
                transparentMask = if (actualHasTrans) maskBuf else null,
            )
        }
    }
}
