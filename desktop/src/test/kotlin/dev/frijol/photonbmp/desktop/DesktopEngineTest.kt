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
}
