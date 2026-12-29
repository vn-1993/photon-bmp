package com.example

import com.example.engine.BmpCodec
import com.example.engine.PhotonPalette
import com.example.ui.panels.BatchRle8Compressor
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class BatchCompressionTest {

    @Test
    fun buildRle8BaseName_appendsSuffixOnceAndHandlesBlank() {
        assertEquals("patron_rle8", BatchRle8Compressor.buildRle8BaseName("patron.bmp"))
        assertEquals("patron_rle8", BatchRle8Compressor.buildRle8BaseName("patron_rle8.bmp"))
        assertEquals("patron_RLE8", BatchRle8Compressor.buildRle8BaseName("patron_RLE8.BMP"))
        assertEquals("diseno_photon_rle8", BatchRle8Compressor.buildRle8BaseName("   "))
    }

    @Test
    fun compressNativeBmpBytes_isLosslessAndSmaller() {
        val w = 64
        val h = 48
        val pal = PhotonPalette.buildMasterPalette(null)
        val idx = ByteArray(w * h) { i -> if ((i / w) in 10..34) 3.toByte() else 11.toByte() }
        val baos = ByteArrayOutputStream()
        BmpCodec.writeBmp8Bit(idx, w, h, pal, baos)
        val raw = baos.toByteArray()

        val compressed = BatchRle8Compressor.compressNativeBmpBytes(raw)
        assertNotNull(compressed)
        assertTrue("Expected compressed (${compressed!!.size}) < raw (${raw.size})", compressed.size < raw.size)

        val decoded = BmpCodec.tryDecodeNativeBmp(compressed)
        assertNotNull(decoded)
        assertEquals(w, decoded!!.width)
        assertEquals(h, decoded.height)
        assertArrayEquals(idx, decoded.indices)
    }

    @Test
    fun compressNativeBmpBytes_returnsNullForInvalidBytes() {
        assertNull(BatchRle8Compressor.compressNativeBmpBytes("not a bmp".toByteArray()))
        assertNull(BatchRle8Compressor.compressNativeBmpBytes(ByteArray(0)))
    }
}
