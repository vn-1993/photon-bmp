package dev.frijol.photonbmp.desktop

import java.awt.BorderLayout
import java.awt.Color
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Font
import java.awt.Frame
import java.awt.Graphics2D
import java.awt.GridLayout
import java.awt.Image
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import javax.imageio.ImageIO
import javax.swing.BorderFactory
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.JCheckBox
import javax.swing.JDialog
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.JPopupMenu
import javax.swing.JScrollPane
import javax.swing.JSlider
import javax.swing.JSpinner
import javax.swing.JSplitPane
import javax.swing.SpinnerNumberModel
import javax.swing.SwingWorker
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Imagen importada y cuantizada lista para convertirse en lienzo base BMP 8-bit
 * o colocarse como capa flotante (`DesktopImageOverlayObj`).
 */
data class DesktopPreparedOverlayImport(
    val sourceName: String,
    val isNative8BitBmp: Boolean,
    val rawPixelsArgb: IntArray?,
    val rawWidth: Int,
    val rawHeight: Int,
    val enhanceEnabled: Boolean,
    val maxColors: Int,
    val slotMap: ByteArray,
    val slots: List<DesktopOverlayColorSlot>,
    val targetWidth: Int,
    val targetHeight: Int,
) {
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
                maskBuf[i] = 1; idxBuf[i] = 0
            } else {
                maskBuf[i] = 0; idxBuf[i] = mapped[s].toByte()
            }
        }
        return idxBuf to maskBuf
    }

    fun buildPreviewBufferedImage(palette: ByteArray): BufferedImage {
        val (idxBuf, maskBuf) = buildIndexedAndMask()
        return DesktopImageImportProcessor.buildOverlayBufferedImage(rawWidth, rawHeight, idxBuf, maskBuf, palette)
    }
}

/**
 * Motor JVM de cuantización K-means++, realce/nitidez, curva brillo/sombras, fusión de colores,
 * despeckle y conversión a `DesktopStitchPattern`.
 */
object DesktopImageImportProcessor {
    private const val MAX_IMPORT_DIM = 1024
    private const val MAX_BASE_PIXELS = 9_500_000
    private const val MAX_BASE_W = 2600
    private const val MAX_BASE_H = 9000

    fun prepareFromBytes(
        bytes: ByteArray,
        sourceName: String,
        maxColors: Int = 5,
        enhance: Boolean = true,
        allowEvo: Boolean = true,
    ): DesktopPreparedOverlayImport? {
        val nativeBmp = DesktopBmpCodec.decode8BitBmp(bytes)
        if (nativeBmp != null && nativeBmp.isNative8Bit) {
            val w = nativeBmp.width; val h = nativeBmp.height
            val counts = IntArray(256)
            for (b in nativeBmp.indices) counts[b.toInt() and 0xFF]++
            val usedIndices = (0 until 256).filter { counts[it] > 0 }.sortedByDescending { counts[it] }.take(24)
            val idxToSlot = IntArray(256) { 0 }
            val total = max(1, w * h).toFloat()
            val slots = usedIndices.mapIndexed { slotId, ci ->
                idxToSlot[ci] = slotId
                val o = ci * 3
                val r = nativeBmp.palette[o].toInt() and 0xFF
                val g = nativeBmp.palette[o + 1].toInt() and 0xFF
                val b = nativeBmp.palette[o + 2].toInt() and 0xFF
                DesktopOverlayColorSlot(slotId, (0xFF shl 24) or (r shl 16) or (g shl 8) or b, ci, false, (counts[ci] / total) * 100f)
            }
            val slotMap = ByteArray(w * h) { i -> idxToSlot[nativeBmp.indices[i].toInt() and 0xFF].toByte() }
            return DesktopPreparedOverlayImport(sourceName, true, null, w, h, false, slots.size, slotMap, slots, w, h)
        }

        val img = runCatching { ImageIO.read(ByteArrayInputStream(bytes)) }.getOrNull() ?: return null
        val origW = img.width; val origH = img.height
        if (origW <= 0 || origH <= 0) return null
        val scale = min(1f, MAX_IMPORT_DIM.toFloat() / max(origW, origH).toFloat())
        val w = max(1, (origW * scale).roundToInt())
        val h = max(1, (origH * scale).roundToInt())
        val work = if (w != origW || h != origH) scaleImage(img, w, h) else img
        val rawPixels = work.getRGB(0, 0, w, h, null, 0, w)
        return quantizeRawPixels(sourceName, rawPixels, w, h, maxColors, enhance, w, h, allowEvo = allowEvo)
    }

    fun prepareBaseConversion(
        bytes: ByteArray,
        sourceName: String,
        maxColors: Int = 5,
        enhance: Boolean = true,
        brightness: Int = 0,
        shadows: Int = 0,
        allowEvo: Boolean = false,
    ): DesktopPreparedOverlayImport? {
        val native = DesktopBmpCodec.decode8BitBmp(bytes)
        if (native != null && native.isNative8Bit) {
            return prepareFromBytes(bytes, sourceName, maxColors, enhance, allowEvo)
        }
        val img = runCatching { ImageIO.read(ByteArrayInputStream(bytes)) }.getOrNull() ?: return null
        val origW = img.width; val origH = img.height
        if (origW <= 0 || origH <= 0) return null
        var scale = min(1f, MAX_BASE_W.toFloat() / origW)
        scale = min(scale, MAX_BASE_H.toFloat() / origH)
        val totalPx = origW.toDouble() * origH.toDouble()
        if (totalPx > MAX_BASE_PIXELS) scale = min(scale, kotlin.math.sqrt(MAX_BASE_PIXELS / totalPx).toFloat())
        val w = max(1, (origW * scale).roundToInt())
        val h = max(1, (origH * scale).roundToInt())
        val work = if (w != origW || h != origH) scaleImage(img, w, h) else img
        val rawPixels = work.getRGB(0, 0, w, h, null, 0, w)
        return quantizeRawPixels(sourceName, rawPixels, w, h, maxColors, enhance, w, h, brightness, shadows, allowEvo, forceOpaque = true)
    }

    fun reprocessNonBmp(current: DesktopPreparedOverlayImport, maxColors: Int, enhance: Boolean, allowEvo: Boolean = true): DesktopPreparedOverlayImport {
        val raw = current.rawPixelsArgb ?: return current
        return quantizeRawPixels(current.sourceName, raw, current.rawWidth, current.rawHeight, maxColors, enhance, current.targetWidth, current.targetHeight, allowEvo = allowEvo)
    }

    fun reprocessBaseConversion(
        current: DesktopPreparedOverlayImport,
        maxColors: Int,
        enhance: Boolean,
        brightness: Int,
        shadows: Int,
        allowEvo: Boolean,
    ): DesktopPreparedOverlayImport {
        val raw = current.rawPixelsArgb ?: return current
        return quantizeRawPixels(
            current.sourceName, raw, current.rawWidth, current.rawHeight,
            maxColors, enhance, current.targetWidth, current.targetHeight,
            brightness, shadows, allowEvo, forceOpaque = true,
        )
    }

    fun applyToneCurve(src: IntArray, brightness: Int, shadows: Int): IntArray {
        val bAmt = brightness.coerceIn(0, 100) / 100f
        val sAmt = shadows.coerceIn(0, 100) / 100f
        if (bAmt <= 0f && sAmt <= 0f) return src
        val out = IntArray(src.size)
        for (i in src.indices) {
            val px = src[i]; val a = (px ushr 24) and 0xFF
            if (a < 128) { out[i] = px; continue }
            var r = (px shr 16) and 0xFF; var g = (px shr 8) and 0xFF; var b = px and 0xFF
            val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
            if (bAmt > 0f) {
                val push = bAmt * lum * lum * lum
                r += ((255 - r) * push).roundToInt()
                g += ((255 - g) * push).roundToInt()
                b += ((255 - b) * push).roundToInt()
            }
            if (sAmt > 0f) {
                val inv = 1f - lum; val pull = sAmt * inv * inv * inv
                r -= (r * pull).roundToInt()
                g -= (g * pull).roundToInt()
                b -= (b * pull).roundToInt()
            }
            out[i] = (a shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)
        }
        return out
    }

    fun mergeSlots(draft: DesktopPreparedOverlayImport, slotIds: Set<Int>): DesktopPreparedOverlayImport {
        if (slotIds.size < 2) return draft
        val selected = draft.slots.filter { it.slotId in slotIds }
        if (selected.size < 2) return draft
        val target = selected.maxByOrNull { it.pixelPercent } ?: return draft

        var sumW = 0f; var sumR = 0f; var sumG = 0f; var sumB = 0f; var sumPct = 0f
        for (s in selected) {
            val argb = if (s.sourceArgb == 0) 0xFFFFFFFF.toInt() else s.sourceArgb
            val wgt = max(0.01f, s.pixelPercent)
            sumR += ((argb shr 16) and 0xFF) * wgt
            sumG += ((argb shr 8) and 0xFF) * wgt
            sumB += (argb and 0xFF) * wgt
            sumW += wgt; sumPct += s.pixelPercent
        }
        val mergedArgb = (0xFF shl 24) or
            ((sumR / sumW).roundToInt().coerceIn(0, 255) shl 16) or
            ((sumG / sumW).roundToInt().coerceIn(0, 255) shl 8) or
            (sumB / sumW).roundToInt().coerceIn(0, 255)

        val oldToNew = IntArray(draft.slots.size) { -1 }
        val newSlots = ArrayList<DesktopOverlayColorSlot>(draft.slots.size)
        var mergedPlaced = false
        for (s in draft.slots) {
            if (s.slotId in slotIds) {
                if (!mergedPlaced) {
                    val newId = newSlots.size
                    newSlots.add(DesktopOverlayColorSlot(newId, mergedArgb, target.mappedPhotonIdx, target.transparent, sumPct))
                    mergedPlaced = true
                }
                oldToNew[s.slotId] = newSlots.size - 1
            } else {
                oldToNew[s.slotId] = newSlots.size
                newSlots.add(s.copy(slotId = newSlots.size))
            }
        }
        val newMap = ByteArray(draft.slotMap.size) { i -> oldToNew.getOrElse(draft.slotMap[i].toInt() and 0xFF) { 0 }.toByte() }
        return draft.copy(slotMap = newMap, slots = newSlots)
    }

    fun resampleIndicesNearest(idx: ByteArray, w: Int, h: Int, targetW: Int, targetH: Int): ByteArray {
        if (w == targetW && h == targetH) return idx
        val out = ByteArray(targetW * targetH)
        for (y in 0 until targetH) {
            val sy = ((y.toLong() * h) / targetH).toInt().coerceIn(0, h - 1)
            val sr = sy * w; val dr = y * targetW
            for (x in 0 until targetW) {
                val sx = ((x.toLong() * w) / targetW).toInt().coerceIn(0, w - 1)
                out[dr + x] = idx[sr + sx]
            }
        }
        return out
    }

    fun quantizeRawPixels(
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
    ): DesktopPreparedOverlayImport {
        val len = width * height
        val basePixels = if (forceOpaque) {
            IntArray(len) { i ->
                val px = rawPixels[i]
                if (((px ushr 24) and 0xFF) < 128) 0xFFFFFFFF.toInt() else (0xFF shl 24) or (px and 0x00FFFFFF)
            }
        } else rawPixels
        val toned = if (brightness > 0 || shadows > 0) applyToneCurve(basePixels, brightness, shadows) else basePixels
        val working = if (enhance) enhanceContrastAndSharpen(toned, width, height) else toned

        var hasAlpha = false
        val opaqueIndices = ArrayList<Int>(len)
        for (i in 0 until len) {
            if (((working[i] ushr 24) and 0xFF) < 128) hasAlpha = true else opaqueIndices.add(i)
        }
        val k = maxColors.coerceIn(2, 12)
        if (opaqueIndices.isEmpty()) {
            return DesktopPreparedOverlayImport(
                sourceName, false, rawPixels, width, height, enhance, k, ByteArray(len),
                listOf(DesktopOverlayColorSlot(0, 0x00000000, 5, true, 100f)), targetWidth, targetHeight,
            )
        }

        val sampleStep = max(1, opaqueIndices.size / 4096)
        val sampleCount = (opaqueIndices.size + sampleStep - 1) / sampleStep
        val sr = IntArray(sampleCount); val sg = IntArray(sampleCount); val sb = IntArray(sampleCount)
        var si = 0; var idx = 0
        while (idx < opaqueIndices.size && si < sampleCount) {
            val px = working[opaqueIndices[idx]]
            sr[si] = (px shr 16) and 0xFF; sg[si] = (px shr 8) and 0xFF; sb[si] = px and 0xFF
            si++; idx += sampleStep
        }

        val cr = IntArray(k); val cg = IntArray(k); val cb = IntArray(k)
        cr[0] = sr[0]; cg[0] = sg[0]; cb[0] = sb[0]
        val minDistSq = IntArray(si) { Int.MAX_VALUE }
        var actualK = 1
        while (actualK < k) {
            var farIdx = -1; var farDist = -1
            val pr = cr[actualK - 1]; val pg = cg[actualK - 1]; val pb = cb[actualK - 1]
            for (j in 0 until si) {
                val dr = sr[j] - pr; val dg = sg[j] - pg; val db = sb[j] - pb
                val d = dr * dr + dg * dg + db * db
                if (d < minDistSq[j]) minDistSq[j] = d
                if (minDistSq[j] > farDist) { farDist = minDistSq[j]; farIdx = j }
            }
            if (farIdx < 0 || farDist <= 12) break
            cr[actualK] = sr[farIdx]; cg[actualK] = sg[farIdx]; cb[actualK] = sb[farIdx]
            actualK++
        }

        val sumR = LongArray(actualK); val sumG = LongArray(actualK); val sumB = LongArray(actualK); val cnt = IntArray(actualK)
        repeat(8) {
            sumR.fill(0L); sumG.fill(0L); sumB.fill(0L); cnt.fill(0)
            for (j in 0 until si) {
                val r = sr[j]; val g = sg[j]; val b = sb[j]
                var best = 0; var bestD = Int.MAX_VALUE
                for (c in 0 until actualK) {
                    val dr = r - cr[c]; val dg = g - cg[c]; val db = b - cb[c]
                    val d = dr * dr + dg * dg + db * db
                    if (d < bestD) { bestD = d; best = c }
                }
                sumR[best] += r; sumG[best] += g; sumB[best] += b; cnt[best]++
            }
            for (c in 0 until actualK) if (cnt[c] > 0) {
                cr[c] = (sumR[c] / cnt[c]).toInt(); cg[c] = (sumG[c] / cnt[c]).toInt(); cb[c] = (sumB[c] / cnt[c]).toInt()
            }
        }

        val alphaSlotId = if (hasAlpha) actualK else -1
        val totalSlots = if (hasAlpha) actualK + 1 else actualK
        var slotMap = ByteArray(len)
        val slotCounts = IntArray(totalSlots)
        for (i in 0 until len) {
            val px = working[i]
            if (((px ushr 24) and 0xFF) < 128 && alphaSlotId >= 0) {
                slotMap[i] = alphaSlotId.toByte(); slotCounts[alphaSlotId]++
            } else {
                val r = (px shr 16) and 0xFF; val g = (px shr 8) and 0xFF; val b = px and 0xFF
                var best = 0; var bestD = Int.MAX_VALUE
                for (c in 0 until actualK) {
                    val dr = r - cr[c]; val dg = g - cg[c]; val db = b - cb[c]
                    val d = dr * dr + dg * dg + db * db
                    if (d < bestD) { bestD = d; best = c }
                }
                slotMap[i] = best.toByte(); slotCounts[best]++
            }
        }

        if (enhance && width >= 3 && height >= 3) {
            slotMap = despeckleSlotMap(slotMap, width, height, totalSlots)
            slotCounts.fill(0)
            for (b in slotMap) slotCounts[b.toInt() and 0xFF]++
        }

        val order = (0 until totalSlots).filter { slotCounts[it] > 0 }.sortedByDescending { slotCounts[it] }
        val remap = IntArray(totalSlots)
        order.forEachIndexed { newIdx, oldIdx -> remap[oldIdx] = newIdx }
        for (i in 0 until len) slotMap[i] = remap[slotMap[i].toInt() and 0xFF].toByte()

        val totalF = max(1, len).toFloat()
        val slots = order.mapIndexed { newId, oldId ->
            if (oldId == alphaSlotId) DesktopOverlayColorSlot(newId, 0x00000000, 5, true, (slotCounts[oldId] / totalF) * 100f)
            else {
                val r = cr[oldId]; val g = cg[oldId]; val b = cb[oldId]
                val nearest = DesktopPalette.nearestPaletteIdx(r, g, b, allowEvo = allowEvo)
                DesktopOverlayColorSlot(newId, (0xFF shl 24) or (r shl 16) or (g shl 8) or b, nearest, false, (slotCounts[oldId] / totalF) * 100f)
            }
        }
        return DesktopPreparedOverlayImport(sourceName, false, rawPixels, width, height, enhance, k, slotMap, slots, targetWidth, targetHeight)
    }

    private fun enhanceContrastAndSharpen(src: IntArray, w: Int, h: Int): IntArray {
        val out = src.copyOf()
        if (w < 3 || h < 3) return out
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val i = row + x; val c = src[i]; val a = (c ushr 24) and 0xFF
                if (a < 128) continue
                val n = src[i - w]; val s = src[i + w]; val l = src[i - 1]; val r = src[i + 1]
                fun sharp(shift: Int): Int {
                    val cv = (c shr shift) and 0xFF
                    val avg = (((n shr shift) and 0xFF) + ((s shr shift) and 0xFF) + ((l shr shift) and 0xFF) + ((r shr shift) and 0xFF)) / 4
                    return (128 + (((cv + ((cv - avg) * 0.55f).roundToInt()) - 128) * 1.12f).roundToInt()).coerceIn(0, 255)
                }
                out[i] = (a shl 24) or (sharp(16) shl 16) or (sharp(8) shl 8) or sharp(0)
            }
        }
        return out
    }

    private fun despeckleSlotMap(src: ByteArray, w: Int, h: Int, numSlots: Int): ByteArray {
        val out = src.copyOf()
        val hist = IntArray(numSlots)
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val center = src[row + x].toInt() and 0xFF
                var same = 0; hist.fill(0)
                for (dy in -1..1) {
                    val nr = (y + dy) * w
                    for (dx in -1..1) {
                        if (dx == 0 && dy == 0) continue
                        val v = src[nr + x + dx].toInt() and 0xFF
                        if (v == center) same++
                        if (v < numSlots) hist[v]++
                    }
                }
                if (same <= 1) {
                    var best = center; var bestCnt = 0
                    for (s in 0 until numSlots) if (hist[s] > bestCnt) { bestCnt = hist[s]; best = s }
                    out[row + x] = best.toByte()
                }
            }
        }
        return out
    }

    fun buildOverlayBufferedImage(
        width: Int,
        height: Int,
        colorIndices: ByteArray,
        transparentMask: ByteArray,
        palette: ByteArray,
    ): BufferedImage {
        val lut = IntArray(256) { i ->
            val o = i * 3
            val r = if (o + 2 < palette.size) palette[o].toInt() and 0xFF else 0
            val g = if (o + 2 < palette.size) palette[o + 1].toInt() and 0xFF else 0
            val b = if (o + 2 < palette.size) palette[o + 2].toInt() and 0xFF else 0
            (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        val pixels = IntArray(width * height) { i ->
            if (i < transparentMask.size && transparentMask[i].toInt() != 0) 0x00000000
            else lut[colorIndices[i].toInt() and 0xFF]
        }
        return BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB).apply {
            setRGB(0, 0, width, height, pixels, 0, width)
        }
    }

    fun overlayToStitchPattern(
        overlay: DesktopImageOverlayObj,
        patternId: String,
        containerId: String,
        name: String,
        targetW: Int,
        targetH: Int,
    ): DesktopStitchPattern {
        val outW = targetW.coerceIn(2, 128)
        val outH = targetH.coerceIn(2, 128)
        val srcW = overlay.srcWidth; val srcH = overlay.srcHeight
        val idxBuf = ByteArray(outW * outH); val maskBuf = ByteArray(outW * outH)
        val distinct = LinkedHashSet<Int>(); var hasTrans = false
        for (y in 0 until outH) {
            val sy = ((y.toFloat() / outH) * srcH).toInt().coerceIn(0, srcH - 1)
            for (x in 0 until outW) {
                val sx = ((x.toFloat() / outW) * srcW).toInt().coerceIn(0, srcW - 1)
                val sp = sy * srcW + sx; val dp = y * outW + x
                if (overlay.transparentMask[sp].toInt() != 0) { maskBuf[dp] = 1; hasTrans = true }
                else { val ci = overlay.colorIndices[sp].toInt() and 0xFF; idxBuf[dp] = ci.toByte(); distinct.add(ci) }
            }
        }
        return when {
            !hasTrans && distinct.size <= 2 -> {
                val c1 = distinct.firstOrNull() ?: 3
                DesktopStitchPattern(patternId, containerId, name, outW, outH, ByteArray(outW * outH) { if ((idxBuf[it].toInt() and 0xFF) == c1) 1 else 0 }, false, null)
            }
            hasTrans && distinct.size == 1 -> {
                DesktopStitchPattern(patternId, containerId, name, outW, outH, ByteArray(outW * outH) { if (maskBuf[it].toInt() == 0) 1 else 0 }, false, null)
            }
            else -> DesktopStitchPattern(patternId, containerId, name, outW, outH, idxBuf, true, if (hasTrans) maskBuf else null)
        }
    }

    private fun scaleImage(src: BufferedImage, w: Int, h: Int): BufferedImage {
        val dst = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB)
        val g2 = dst.createGraphics()
        g2.drawImage(src.getScaledInstance(w, h, Image.SCALE_SMOOTH), 0, 0, null)
        g2.dispose()
        return dst
    }
}

/**
 * Diálogo unificado de **Convertir a BMP Base** e **Importar Capa Encima (Overlay)**
 * con cuantización Photon TOP2/EVO en vivo, brillo/sombras, quitar motas, suavizar bordes,
 * fusión de colores y transparencia por color.
 */
class DesktopConvertDialog(
    owner: Frame,
    private val mode: Mode,
    initialDraft: DesktopPreparedOverlayImport,
    private val palette: ByteArray,
    initialAllowEvo: Boolean,
    private val onApplyBase: (indices: ByteArray, width: Int, height: Int, allowEvo: Boolean) -> Unit = { _, _, _, _ -> },
    private val onApplyOverlay: (DesktopImageOverlayObj) -> Unit = {},
) : JDialog(
    owner,
    if (mode == Mode.BASE_CONVERSION) dtr("Convertir a BMP") + " · ${initialDraft.sourceName}" else dtr("Importar encima") + " · ${initialDraft.sourceName}",
    true,
) {
    enum class Mode { BASE_CONVERSION, OVERLAY_IMPORT }

    private var draft = initialDraft
    private var allowEvo = initialAllowEvo
    private var maxColors = initialDraft.maxColors.coerceIn(2, 12)
    private var enhance = initialDraft.enhanceEnabled
    private var brightness = 0
    private var shadows = 0
    private var cleanedIndices: ByteArray? = null
    private val selectedSlots = LinkedHashSet<Int>()
    private var keepAspect = true
    private var syncingDims = false
    private val aspect = initialDraft.rawWidth.toDouble() / max(1, initialDraft.rawHeight).toDouble()

    private val previewPanel = ZoomableImagePanel()
    private val slotsPanel = JPanel().apply { layout = BoxLayout(this, BoxLayout.Y_AXIS) }
    private val statusLabel = JLabel("${draft.rawWidth}×${draft.rawHeight} px · ${draft.slots.size} colores")
    private val wSpin = JSpinner(SpinnerNumberModel(draft.targetWidth.coerceIn(8, 8192), 8, 8192, 1))
    private val hSpin = JSpinner(SpinnerNumberModel(draft.targetHeight.coerceIn(8, 16384), 8, 16384, 1))

    init {
        val tc = DesktopThemeManager.colors
        setSize(1080, 740)
        minimumSize = Dimension(860, 580)
        setLocationRelativeTo(owner)
        layout = BorderLayout()
        contentPane.background = tc.bg

        val left = JPanel(BorderLayout(4, 4)).apply {
            background = tc.bg
            border = BorderFactory.createEmptyBorder(8, 8, 8, 4)
            add(previewPanel, BorderLayout.CENTER)
            statusLabel.foreground = tc.accent
            statusLabel.font = Font("Consolas", Font.BOLD, 12)
            statusLabel.border = BorderFactory.createEmptyBorder(4, 6, 4, 6)
            add(statusLabel, BorderLayout.SOUTH)
        }

        val right = JPanel(BorderLayout(0, 8)).apply {
            background = tc.surface
            border = BorderFactory.createEmptyBorder(10, 12, 10, 12)
        }
        val topCtrl = JPanel().apply { layout = BoxLayout(this, BoxLayout.Y_AXIS); isOpaque = false }

        if (!draft.isNative8BitBmp) {
            topCtrl.add(JLabel("Colores a detectar:").apply { foreground = tc.textPrimary; alignmentX = LEFT_ALIGNMENT })
            val colorRow = JPanel(FlowLayout(FlowLayout.LEFT, 4, 4)).apply { isOpaque = false; alignmentX = LEFT_ALIGNMENT }
            val presetBtns = ArrayList<FlatButton>()
            for (cnt in listOf(2, 3, 4, 5, 6, 8, 12)) {
                val b = FlatButton("$cnt", bg = if (cnt == maxColors) tc.accentBg else tc.surfaceElevated, fg = if (cnt == maxColors) Color.WHITE else tc.textPrimary, borderColor = if (cnt == maxColors) tc.accent else tc.border, cornerRadius = 6).apply {
                    margin = java.awt.Insets(3, 8, 3, 8)
                    addActionListener {
                        maxColors = cnt
                        presetBtns.forEach { pb ->
                            val active = pb.text == "$cnt"
                            pb.fillColor = if (active) tc.accentBg else tc.surfaceElevated
                            pb.foreground = if (active) Color.WHITE else tc.textPrimary
                            pb.strokeColor = if (active) tc.accent else tc.border
                        }
                        reprocessAsync()
                    }
                }
                presetBtns.add(b)
                colorRow.add(b)
            }
            topCtrl.add(colorRow)

            val enhanceChk = JCheckBox("Realce y nitidez (quitar ruido JPEG)", enhance).apply {
                isOpaque = false; foreground = tc.textPrimary; alignmentX = LEFT_ALIGNMENT
                addActionListener { enhance = isSelected; reprocessAsync() }
            }
            topCtrl.add(enhanceChk)

            if (mode == Mode.BASE_CONVERSION) {
                val evoChk = JCheckBox("Usar paleta EVO (57 colores)", allowEvo).apply {
                    isOpaque = false; foreground = tc.textPrimary; alignmentX = LEFT_ALIGNMENT
                    addActionListener { allowEvo = isSelected; reprocessAsync() }
                }
                topCtrl.add(evoChk)

                val brightLbl = JLabel("Brillo (luces): 0").apply { foreground = tc.textMuted; alignmentX = LEFT_ALIGNMENT }
                val brightSlider = JSlider(0, 100, 0).apply {
                    isOpaque = false; alignmentX = LEFT_ALIGNMENT
                    addChangeListener { brightness = value; brightLbl.text = "Brillo (luces): $value"; if (!valueIsAdjusting) reprocessAsync() }
                }
                val shadLbl = JLabel("Sombras: 0").apply { foreground = tc.textMuted; alignmentX = LEFT_ALIGNMENT }
                val shadSlider = JSlider(0, 100, 0).apply {
                    isOpaque = false; alignmentX = LEFT_ALIGNMENT
                    addChangeListener { shadows = value; shadLbl.text = "Sombras: $value"; if (!valueIsAdjusting) reprocessAsync() }
                }
                topCtrl.add(brightLbl); topCtrl.add(brightSlider)
                topCtrl.add(shadLbl); topCtrl.add(shadSlider)
            }
        }

        if (mode == Mode.BASE_CONVERSION) {
            val cleanRow = JPanel(FlowLayout(FlowLayout.LEFT, 6, 4)).apply { isOpaque = false; alignmentX = LEFT_ALIGNMENT }
            cleanRow.add(FlatButton("Quitar motas", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.accent).apply {
                addActionListener {
                    val base = cleanedIndices ?: draft.buildIndexedAndMask().first
                    val (clean, n) = DesktopIndexCleanup.removeSpeckles(base, draft.rawWidth, draft.rawHeight)
                    cleanedIndices = clean
                    statusLabel.text = "Motas eliminadas: $n px"
                    updatePreview()
                }
            })
            cleanRow.add(FlatButton("Suavizar bordes", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.accent).apply {
                addActionListener {
                    val base = cleanedIndices ?: draft.buildIndexedAndMask().first
                    val (clean, n) = DesktopIndexCleanup.smoothEdges(base, draft.rawWidth, draft.rawHeight)
                    cleanedIndices = clean
                    statusLabel.text = "Bordes suavizados: $n px"
                    updatePreview()
                }
            })
            topCtrl.add(cleanRow)
        }

        // Dimensiones destino
        val dimPanel = JPanel(FlowLayout(FlowLayout.LEFT, 6, 4)).apply { isOpaque = false; alignmentX = LEFT_ALIGNMENT }
        dimPanel.add(JLabel("Ancho:").apply { foreground = tc.textMuted })
        wSpin.preferredSize = Dimension(78, 26)
        hSpin.preferredSize = Dimension(78, 26)
        dimPanel.add(wSpin)
        dimPanel.add(JLabel("Alto:").apply { foreground = tc.textMuted })
        dimPanel.add(hSpin)
        val aspectChk = JCheckBox("Proporción", keepAspect).apply {
            isOpaque = false; foreground = tc.textPrimary
            addActionListener { keepAspect = isSelected }
        }
        dimPanel.add(aspectChk)
        wSpin.addChangeListener {
            if (syncingDims || !keepAspect) return@addChangeListener
            syncingDims = true
            hSpin.value = max(8, ((wSpin.value as Int) / aspect).roundToInt()).coerceIn(8, 16384)
            syncingDims = false
        }
        hSpin.addChangeListener {
            if (syncingDims || !keepAspect) return@addChangeListener
            syncingDims = true
            wSpin.value = max(8, ((hSpin.value as Int) * aspect).roundToInt()).coerceIn(8, 8192)
            syncingDims = false
        }
        topCtrl.add(dimPanel)

        val mergeBtn = FlatButton("Fusionar colores seleccionados", bg = tc.surfaceElevated, fg = tc.warning, borderColor = tc.warning).apply {
            alignmentX = LEFT_ALIGNMENT
            addActionListener {
                if (selectedSlots.size >= 2) {
                    draft = DesktopImageImportProcessor.mergeSlots(draft, selectedSlots)
                    selectedSlots.clear()
                    cleanedIndices = null
                    rebuildSlots()
                    updatePreview()
                }
            }
        }
        topCtrl.add(Box.createVerticalStrut(4))
        topCtrl.add(mergeBtn)
        topCtrl.add(Box.createVerticalStrut(6))

        slotsPanel.background = tc.bg
        val scroll = JScrollPane(slotsPanel).apply {
            border = BorderFactory.createLineBorder(tc.border, 1)
            viewport.background = tc.bg
        }
        right.add(topCtrl, BorderLayout.NORTH)
        right.add(scroll, BorderLayout.CENTER)

        add(JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right).apply { resizeWeight = 0.58; dividerLocation = 610; border = null }, BorderLayout.CENTER)

        val footer = JPanel(FlowLayout(FlowLayout.RIGHT, 8, 8)).apply {
            background = tc.surface
            border = BorderFactory.createMatteBorder(1, 0, 0, 0, tc.border)
        }
        footer.add(FlatButton(dtr("Cancelar"), bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
            addActionListener { dispose() }
        })
        val applyLabel = if (mode == Mode.BASE_CONVERSION) "Aplicar como Lienzo Base" else "Insertar Capa Encima"
        footer.add(FlatButton(applyLabel, bg = Color(5, 150, 105), borderColor = Color(52, 211, 153)).apply {
            addActionListener {
                val tw = (wSpin.value as Int).coerceIn(8, 8192)
                val th = (hSpin.value as Int).coerceIn(8, 16384)
                val (idxBuf, maskBuf) = draft.buildIndexedAndMask()
                if (mode == Mode.BASE_CONVERSION) {
                    val srcBuf = cleanedIndices ?: idxBuf
                    val finalBuf = DesktopImageImportProcessor.resampleIndicesNearest(srcBuf, draft.rawWidth, draft.rawHeight, tw, th)
                    onApplyBase(finalBuf, tw, th, allowEvo)
                } else {
                    val primary = draft.slots.firstOrNull { !it.transparent }?.mappedPhotonIdx ?: 1
                    onApplyOverlay(
                        DesktopImageOverlayObj(
                            id = 0, name = draft.sourceName.substringBeforeLast('.').ifBlank { "Imagen" },
                            colorIdx = primary, srcWidth = draft.rawWidth, srcHeight = draft.rawHeight,
                            slotMap = draft.slotMap, slots = draft.slots, colorIndices = idxBuf, transparentMask = maskBuf,
                            x = 0f, y = 0f, w = tw.toFloat(), h = th.toFloat(),
                        )
                    )
                }
                dispose()
            }
        })
        add(footer, BorderLayout.SOUTH)

        rebuildSlots()
        updatePreview()
    }

    private fun reprocessAsync() {
        statusLabel.text = "Cuantizando…"
        val k = maxColors; val enh = enhance; val br = brightness; val sh = shadows; val evo = allowEvo
        val snap = draft
        object : SwingWorker<DesktopPreparedOverlayImport, Unit>() {
            override fun doInBackground(): DesktopPreparedOverlayImport =
                if (mode == Mode.BASE_CONVERSION) DesktopImageImportProcessor.reprocessBaseConversion(snap, k, enh, br, sh, evo)
                else DesktopImageImportProcessor.reprocessNonBmp(snap, k, enh, evo)
            override fun done() {
                draft = runCatching { get() }.getOrNull() ?: return
                cleanedIndices = null
                selectedSlots.clear()
                rebuildSlots()
                updatePreview()
            }
        }.execute()
    }

    private fun updatePreview() {
        val img = cleanedIndices?.let { clean ->
            DesktopBmpCodec.indicesToBufferedImage(clean, draft.rawWidth, draft.rawHeight, palette)
        } ?: draft.buildPreviewBufferedImage(palette)
        val preview = if (mode == Mode.OVERLAY_IMPORT) compositeCheckerboard(img) else img
        previewPanel.setImage(preview)
        statusLabel.text = "${draft.rawWidth}×${draft.rawHeight} px · ${draft.slots.size} grupos de color"
    }

    private fun compositeCheckerboard(src: BufferedImage): BufferedImage {
        val out = BufferedImage(src.width, src.height, BufferedImage.TYPE_INT_ARGB)
        val g = out.createGraphics() as Graphics2D
        val tile = max(8, min(src.width, src.height) / 28)
        for (y in 0 until src.height step tile) for (x in 0 until src.width step tile) {
            g.color = if (((x / tile) + (y / tile)) % 2 == 0) Color(210, 214, 222) else Color(160, 168, 180)
            g.fillRect(x, y, tile, tile)
        }
        g.drawImage(src, 0, 0, null)
        g.dispose()
        return out
    }

    private fun rebuildSlots() {
        val tc = DesktopThemeManager.colors
        slotsPanel.removeAll()
        for (slot in draft.slots) {
            val mapped = DesktopPalette.colorForIndex(slot.mappedPhotonIdx)
            val row = JPanel(BorderLayout(6, 0)).apply {
                background = tc.surfaceElevated
                border = BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, tc.border),
                    BorderFactory.createEmptyBorder(5, 8, 5, 8),
                )
                maximumSize = Dimension(430, 40)
                alignmentX = LEFT_ALIGNMENT
            }
            val left = JPanel(FlowLayout(FlowLayout.LEFT, 5, 0)).apply { isOpaque = false }
            val mergeChk = JCheckBox("", slot.slotId in selectedSlots).apply {
                isOpaque = false
                toolTipText = "Marcar para fusionar con otro grupo"
                addActionListener { if (isSelected) selectedSlots.add(slot.slotId) else selectedSlots.remove(slot.slotId) }
            }
            val srcBox = JPanel().apply { background = Color(slot.sourceArgb, true); preferredSize = Dimension(18, 18); border = BorderFactory.createLineBorder(Color.GRAY) }
            val dstBtn = FlatButton("#${mapped.idx}", bg = mapped.awtColor, fg = if ((mapped.r * 299 + mapped.g * 587 + mapped.b * 114) / 1000 > 135) Color.BLACK else Color.WHITE, borderColor = Color.WHITE, cornerRadius = 4).apply {
                margin = java.awt.Insets(2, 6, 2, 6)
                toolTipText = "Clic para cambiar el color Photon asignado"
                addActionListener { showColorPicker(this, slot.slotId) }
            }
            left.add(mergeChk); left.add(srcBox); left.add(JLabel("→").apply { foreground = tc.textMuted })
            left.add(dstBtn)
            left.add(JLabel("${mapped.name} (${String.format("%.1f", slot.pixelPercent)}%)").apply {
                foreground = tc.textPrimary; font = Font("Segoe UI", Font.PLAIN, 11)
            })
            row.add(left, BorderLayout.CENTER)
            if (mode == Mode.OVERLAY_IMPORT) {
                val transChk = JCheckBox("Transp.", slot.transparent).apply {
                    isOpaque = false; foreground = tc.textMuted; font = Font("Segoe UI", Font.PLAIN, 10)
                    addActionListener {
                        draft = draft.copy(slots = draft.slots.map { if (it.slotId == slot.slotId) it.copy(transparent = isSelected) else it })
                        updatePreview()
                    }
                }
                row.add(transChk, BorderLayout.EAST)
            }
            slotsPanel.add(row)
        }
        slotsPanel.revalidate()
        slotsPanel.repaint()
    }

    private fun showColorPicker(invoker: java.awt.Component, slotId: Int) {
        val popup = JPopupMenu()
        val colors = if (allowEvo) DesktopPalette.ALL_COLORS else DesktopPalette.TOP2_COLORS
        val grid = JPanel(GridLayout(0, 6, 3, 3)).apply { border = BorderFactory.createEmptyBorder(4, 4, 4, 4) }
        for (c in colors) {
            grid.add(ColorSwatchButton(c, false, false).apply {
                preferredSize = Dimension(38, 24)
                addActionListener {
                    draft = draft.copy(slots = draft.slots.map { if (it.slotId == slotId) it.copy(mappedPhotonIdx = c.idx, transparent = false) else it })
                    cleanedIndices = null
                    popup.isVisible = false
                    rebuildSlots()
                    updatePreview()
                }
            })
        }
        popup.add(grid)
        popup.show(invoker, 0, invoker.height)
    }
}
