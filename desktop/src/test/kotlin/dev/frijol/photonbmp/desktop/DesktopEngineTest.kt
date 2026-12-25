package dev.frijol.photonbmp.desktop

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DesktopEngineTest {

    @Test
    fun bmp8BitRoundTrip_isLossless() {
        val w = 17
        val h = 11
        val pal = DesktopPalette.buildMasterPalette(null)
        val idx = ByteArray(w * h) { i -> listOf(1, 4, 9, 11, 50)[i % 5].toByte() }
        val encoded = DesktopBmpCodec.encode8BitBmp(w, h, idx, pal)
        val decoded = DesktopBmpCodec.decode8BitBmp(encoded)!!
        assertEquals(w, decoded.width)
        assertEquals(h, decoded.height)
        assertTrue(decoded.isNative8Bit)
        assertArrayEquals(idx, decoded.indices)
    }

    @Test
    fun cleanupModes_workIdenticallyOnDesktopJvm() {
        val w = 40; val h = 40
        val src = ByteArray(w * h) { 11.toByte() }
        // Raya vertical negra con desvío largo de 1 px en y=12..24
        for (y in 0..35) {
            val sh = if (y in 12..24) 1 else 0
            for (x in (8 + sh)..(11 + sh)) src[y * w + x] = 1.toByte()
        }
        val res = DesktopEdgeCleanupEngine.straightenStraightEdges(
            src, w, h, DesktopStraightenOptions(targetColorIdx = 1, bgColorIdx = 11, tolerancePx = 2, minLineLength = 10)
        )
        assertTrue(res.changedPixels > 0)
        for (y in 0..35) {
            for (x in 8..11) assertEquals(1, res.indices[y * w + x].toInt() and 0xFF)
            assertEquals(11, res.indices[y * w + 12].toInt() and 0xFF)
        }
    }

    @Test
    fun githubPairing_matchesBmpWithCompanionPhoto() {
        val json = """[
          {"type":"file","name":"top_01.bmp","sha":"b1","size":4096,"download_url":"https://raw.example/SDI/top_01.bmp"},
          {"type":"file","name":"TOP_01.jpg","sha":"p1","size":1024,"download_url":"https://raw.example/SDI/TOP_01.jpg"}
        ]"""
        val items = DesktopGitHubLibrary.pairFolderEntries(DesktopLibCategory.SDI, json)
        assertEquals(1, items.size)
        assertTrue(items[0].hasCompanionPhoto)
        assertEquals("TOP_01.jpg", items[0].previewFileName)
    }

    @Test
    fun bmp8BitRle8RoundTrip_isLosslessAndSmaller() {
        val w = 168
        val h = 120
        val pal = DesktopPalette.buildMasterPalette(null)
        val idx = ByteArray(w * h) { i ->
            val y = i / w
            val x = i % w
            when {
                y in 30..70 && x in 40..120 -> 3.toByte()
                y % 6 == 0 -> 1.toByte()
                else -> 11.toByte()
            }
        }
        val raw = DesktopBmpCodec.encode8BitBmp(w, h, idx, pal)
        val rle = DesktopBmpCodec.encode8BitBmpRle8(w, h, idx, pal)
        assertTrue("Expected RLE8 (${rle.size}) to be smaller than raw (${raw.size})", rle.size < raw.size / 2)
        val decoded = DesktopBmpCodec.decode8BitBmp(rle)!!
        assertEquals(w, decoded.width)
        assertEquals(h, decoded.height)
        assertArrayEquals(idx, decoded.indices)
    }

    @Test
    fun cropAutoTrimAndCourseColors_areExact() {
        val w = 20; val h = 16
        val src = ByteArray(w * h) { 11.toByte() }
        for (y in 4..10) {
            for (x in 5..12) src[y * w + x] = if (x % 2 == 0) 3.toByte() else 1.toByte()
        }
        val trim = DesktopCropEngine.detectAutoTrim(src, w, h)
        assertEquals(DesktopCropBounds(5, 4, 13, 11), trim)
        val cropped = DesktopCropEngine.cropIndices(src, w, h, trim)
        assertEquals(8 * 7, cropped.size)
        val stats = DesktopCropEngine.analyzeCourseColors(src, w, h)
        assertEquals(3, stats.uniqueColors)
        assertEquals(3, stats.maxPerRow)
    }

    @Test
    fun qrGenerator_producesNonEmptyBlackAndWhiteQrImage() {
        val img = DesktopQrGenerator.renderQrImage("https://github.com/vn-1993/photon-bmp/releases/latest", 200)
        assertEquals(200, img.width)
        assertEquals(200, img.height)
        var hasBlack = false
        var hasWhite = false
        for (y in 0 until 200) {
            for (x in 0 until 200) {
                val rgb = img.getRGB(x, y) and 0xFFFFFF
                if (rgb == 0x000000) hasBlack = true
                if (rgb == 0xFFFFFF) hasWhite = true
            }
        }
        assertTrue(hasBlack && hasWhite)
    }

    @Test
    fun batchCompressorAndColorLayers_areLossless() {
        val dir = java.nio.file.Files.createTempDirectory("photon_batch_test").toFile()
        try {
            val w = 64; val h = 48
            val pal = DesktopPalette.buildMasterPalette(null)
            val idx = ByteArray(w * h) { i -> if ((i / w) in 10..30) 3.toByte() else 11.toByte() }
            val raw = DesktopBmpCodec.encode8BitBmp(w, h, idx, pal)
            java.io.File(dir, "sample1.bmp").writeBytes(raw)
            java.io.File(dir, "sample2.bmp").writeBytes(raw)

            val summary = DesktopBatchCompressor.compressFolderRle8(dir)
            assertEquals(2, summary.compressedCount)
            assertEquals(0, summary.skippedCount)
            assertTrue(summary.finalBytes < summary.originalBytes)
            val outFile = java.io.File(summary.outputDir, "sample1.bmp")
            assertTrue(outFile.exists())
            val dec = DesktopBmpCodec.decode8BitBmp(outFile.readBytes())!!
            assertArrayEquals(idx, dec.indices)

            val layers = DesktopPerfectionEngine.extractLayers(idx)
            assertEquals(2, layers.size)
        } finally {
            dir.deleteRecursively()
        }
    }
}
