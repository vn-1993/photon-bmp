package com.example.engine

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

data class DecodedBmp(
    val width: Int,
    val height: Int,
    val indices: ByteArray,
    val palette: ByteArray,
    val isNative8Bit: Boolean,
)

/**
 * Lossless 8-bit indexed BMP decoder/encoder plus 24/32-bit BMP and PNG/JPG quantizing loader.
 * Zero anti-aliasing; exact Photon 8-bit index preservation.
 */
object BmpCodec {

    fun decodeImageBytes(bytes: ByteArray): DecodedBmp? {
        tryDecodeNativeBmp(bytes)?.let { return it }

        // Fallback to Android BitmapFactory for PNG / JPEG / WebP
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val w = bmp.width
        val h = bmp.height
        if (w <= 0 || h <= 0 || w > 10000 || h > 16000) {
            bmp.recycle()
            return null
        }

        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        bmp.recycle()

        val outIdx = ByteArray(w * h)
        val cache = HashMap<Int, Byte>(256)
        for (i in pixels.indices) {
            val px = pixels[i]
            val rgbKey = px and 0x00FFFFFF
            var ci = cache[rgbKey]
            if (ci == null) {
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                ci = PhotonPalette.nearestPaletteIdx(r, g, b, allowEvo = true).toByte()
                cache[rgbKey] = ci
            }
            outIdx[i] = ci
        }
        return DecodedBmp(
            width = w,
            height = h,
            indices = outIdx,
            palette = PhotonPalette.buildMasterPalette(null),
            isNative8Bit = false,
        )
    }

    fun tryDecodeNativeBmp(bytes: ByteArray): DecodedBmp? {
        if (bytes.size < 54) return null
        if (bytes[0] != 0x42.toByte() || bytes[1] != 0x4D.toByte()) return null // 'BM'

        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val pixelOffset = bb.getInt(10)
        val dibSize = bb.getInt(14)
        val w = bb.getInt(18)
        val rawH = bb.getInt(22)
        val topDown = rawH < 0
        val h = abs(rawH)
        val bpp = bb.getShort(28).toInt() and 0xFFFF
        val comp = bb.getInt(30)

        if (comp != 0 || w <= 0 || h <= 0 || w > 10000 || h > 16000) return null
        if (pixelOffset < 54 || pixelOffset >= bytes.size) return null

        if (bpp == 8) {
            val colorsUsed = bb.getInt(46).let { if (it <= 0) 256 else it }
            val palOffset = 14 + dibSize
            val customPal = ByteArray(768)
            val count = minOf(256, colorsUsed)
            for (i in 0 until count) {
                val o = palOffset + i * 4
                if (o + 2 < bytes.size) {
                    customPal[i * 3] = bytes[o + 2]     // R
                    customPal[i * 3 + 1] = bytes[o + 1] // G
                    customPal[i * 3 + 2] = bytes[o]     // B
                }
            }
            val rowStride = (w + 3) and 3.inv()
            val outIdx = ByteArray(w * h)
            for (y in 0 until h) {
                val srcY = if (topDown) y else (h - 1 - y)
                val srcRow = pixelOffset + srcY * rowStride
                val dstRow = y * w
                if (srcRow + w <= bytes.size) {
                    System.arraycopy(bytes, srcRow, outIdx, dstRow, w)
                }
            }
            return DecodedBmp(
                width = w,
                height = h,
                indices = outIdx,
                palette = PhotonPalette.buildMasterPalette(customPal),
                isNative8Bit = true,
            )
        }

        if (bpp == 24 || bpp == 32) {
            val step = if (bpp == 24) 3 else 4
            val rowStride = ((w * step) + 3) and 3.inv()
            val outIdx = ByteArray(w * h)
            val cache = HashMap<Int, Byte>(256)
            for (y in 0 until h) {
                val srcY = if (topDown) y else (h - 1 - y)
                var p = pixelOffset + srcY * rowStride
                val dstRow = y * w
                for (x in 0 until w) {
                    if (p + 2 >= bytes.size) break
                    val b = bytes[p].toInt() and 0xFF
                    val g = bytes[p + 1].toInt() and 0xFF
                    val r = bytes[p + 2].toInt() and 0xFF
                    val key = (r shl 16) or (g shl 8) or b
                    var ci = cache[key]
                    if (ci == null) {
                        ci = PhotonPalette.nearestPaletteIdx(r, g, b, allowEvo = true).toByte()
                        cache[key] = ci
                    }
                    outIdx[dstRow + x] = ci
                    p += step
                }
            }
            return DecodedBmp(
                width = w,
                height = h,
                indices = outIdx,
                palette = PhotonPalette.buildMasterPalette(null),
                isNative8Bit = false,
            )
        }

        return null
    }

    /**
     * Streams a standard uncompressed bottom-up 8-bit indexed Windows BMP directly to [out].
     */
    fun writeBmp8Bit(
        idxBuf: ByteArray,
        width: Int,
        height: Int,
        palette: ByteArray,
        out: OutputStream,
    ) {
        val rowStride = (width + 3) and 3.inv()
        val pixelBytes = rowStride * height
        val headerSize = 14 + 40 + 1024
        val fileSize = headerSize + pixelBytes

        val header = ByteArray(headerSize)
        val bb = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)

        // BITMAPFILEHEADER (14 bytes)
        header[0] = 0x42 // 'B'
        header[1] = 0x4D // 'M'
        bb.putInt(2, fileSize)
        bb.putInt(6, 0)
        bb.putInt(10, headerSize)

        // BITMAPINFOHEADER (40 bytes)
        bb.putInt(14, 40)
        bb.putInt(18, width)
        bb.putInt(22, height)      // positive = bottom-up standard BMP
        bb.putShort(26, 1)         // planes
        bb.putShort(28, 8)         // 8-bit indexed
        bb.putInt(30, 0)           // BI_RGB uncompressed
        bb.putInt(34, pixelBytes)
        bb.putInt(38, 2835)        // 72 DPI
        bb.putInt(42, 2835)
        bb.putInt(46, 256)         // colors used
        bb.putInt(50, 0)

        // 256-entry BGRA palette (1024 bytes)
        var p = 54
        for (i in 0 until 256) {
            header[p++] = palette[i * 3 + 2] // B
            header[p++] = palette[i * 3 + 1] // G
            header[p++] = palette[i * 3]     // R
            header[p++] = 0
        }

        out.write(header)

        // Stream bottom-up rows to avoid duplicating the full BMP array in heap memory
        val rowBuf = ByteArray(rowStride)
        for (y in 0 until height) {
            val srcRow = (height - 1 - y) * width
            System.arraycopy(idxBuf, srcRow, rowBuf, 0, width)
            for (pad in width until rowStride) rowBuf[pad] = 0
            out.write(rowBuf)
        }
        out.flush()
    }

    /**
     * Converts the 8-bit indexed buffer + palette into an Android ARGB_8888 Bitmap for fast GPU display.
     * Any pixel flagged in [transparentMask] renders with 0 alpha so cut-out regions appear transparent.
     */
    fun indicesToBitmap(
        idxBuf: ByteArray,
        width: Int,
        height: Int,
        palette: ByteArray,
        transparentMask: BooleanArray? = null,
    ): Bitmap {
        val lut = IntArray(256) { i ->
            val r = palette[i * 3].toInt() and 0xFF
            val g = palette[i * 3 + 1].toInt() and 0xFF
            val b = palette[i * 3 + 2].toInt() and 0xFF
            (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        val pixels = IntArray(width * height)
        if (transparentMask != null && transparentMask.size == idxBuf.size) {
            for (i in idxBuf.indices) {
                pixels[i] = if (transparentMask[i]) 0 else lut[idxBuf[i].toInt() and 0xFF]
            }
        } else {
            for (i in idxBuf.indices) {
                pixels[i] = lut[idxBuf[i].toInt() and 0xFF]
            }
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }
}
