package com.example

import com.example.engine.AreaSelectionEngine
import com.example.engine.AreaSelectionRect
import com.example.engine.CanvasCropEngine
import com.example.engine.KnitRemoveAxis
import com.example.engine.KnitRemoveMode
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AreaAndKnitToolsTest {

    @Test
    fun fillAreaWithColor_fillsSolid_respectsProtectionAndFilter_andCutsWhenNull() {
        val w = 8
        val h = 8
        val buf = ByteArray(w * h) { 11 }
        // Place protected color 4 at (2,2) and target color 3 at (3,2)
        buf[2 * w + 2] = 4
        buf[2 * w + 3] = 3
        val trans = BooleanArray(w * h) { false }
        trans[2 * w + 4] = true // previously transparent pixel should become opaque on solid fill

        val rect = AreaSelectionRect(x = 1, y = 1, width = 5, height = 5, confirmed = true)
        val changed = AreaSelectionEngine.fillAreaWithColor(
            baseIdx = buf,
            baseTransparent = trans,
            canvasW = w,
            canvasH = h,
            rect = rect,
            bgColorIdx = 7,
            protectedColors = setOf(4),
        )
        assertEquals(24, changed) // 25 minus protected pixel (2,2)
        assertEquals(4, buf[2 * w + 2].toInt() and 0xFF) // protected untouched
        assertEquals(7, buf[2 * w + 3].toInt() and 0xFF) // filled
        assertEquals(7, buf[2 * w + 4].toInt() and 0xFF) // filled
        assertTrue(!trans[2 * w + 4]) // transparency cleared
        assertEquals(11, buf[0].toInt() and 0xFF) // outside untouched

        // Keep-only color filter
        val filterRect = rect.copy(keepOnlyColorIdx = 7)
        val cutCount = AreaSelectionEngine.fillAreaWithColor(
            baseIdx = buf,
            baseTransparent = trans,
            canvasW = w,
            canvasH = h,
            rect = filterRect,
            bgColorIdx = null,
            protectedColors = emptySet(),
        )
        assertEquals(24, cutCount)
        assertTrue(trans[2 * w + 3])
        assertTrue(!trans[2 * w + 2]) // color 4 was filtered out
    }

    @Test
    fun extractedToStitchPattern_supportsHugeNonSquare1440x6000() {
        val w = 1440
        val h = 6000
        val total = w * h
        val colorIndices = ByteArray(total) { i -> ((i / w + i % w) % 16 + 1).toByte() }
        val transMask = ByteArray(total) // all opaque
        val extracted = com.example.engine.ExtractedAreaPixels(
            width = w,
            height = h,
            slotMap = ByteArray(0),
            slots = emptyList(),
            colorIndices = colorIndices,
            transparentMask = transMask,
            opaquePixelCount = total,
        )

        val pat = AreaSelectionEngine.extractedToStitchPattern(
            extracted = extracted,
            patternId = "huge_santoni",
            containerId = "c_1440x6000",
            name = "Panel 1440x6000",
            targetW = w,
            targetH = h,
        )
        assertEquals(1440, pat.width)
        assertEquals(6000, pat.height)
        assertEquals(8_640_000, pat.cells.size)
        assertNull(pat.transparentMask) // saves 50% RAM when opaque
        assertTrue(pat.isMultiColor)
        assertEquals((1000 + 500) % 16 + 1, pat.sampleColorIndex(500, 1000, 1, 4, false))

        // Verify fastContentHash() is deterministic and runs quickly (< 100 ms)
        val t0 = System.nanoTime()
        val h1 = pat.fastContentHash()
        val h2 = pat.fastContentHash()
        val elapsedMs = (System.nanoTime() - t0) / 1_000_000.0
        assertEquals(h1, h2)
        assertTrue("Expected fastContentHash < 100ms, got ${elapsedMs}ms", elapsedMs < 100.0)
    }

    @Test
    fun removeCoursesOrNeedles_contiguousAndDistributedAndMinFloor() {
        val w = 6
        val h = 10
        // Row y holds value y across all columns
        val srcRows = ByteArray(w * h) { i -> (i / w).toByte() }
        val trans = BooleanArray(w * h) { i -> (i / w) == 9 }

        // 1. Remove contiguous courses [3..5) (3 rows)
        val rContigY = CanvasCropEngine.removeCoursesOrNeedles(
            src = srcRows,
            srcW = w,
            srcH = h,
            axis = KnitRemoveAxis.COURSES_Y,
            start = 3,
            endExclusive = 10,
            count = 3,
            mode = KnitRemoveMode.CONTIGUOUS_RANGE,
            srcTransparent = trans,
        )
        assertEquals(6, rContigY.newWidth)
        assertEquals(7, rContigY.newHeight)
        assertEquals(3, rContigY.removedCount)
        assertNotNull(rContigY.transparentMask)
        val expectedRows = listOf(0, 1, 2, 6, 7, 8, 9)
        for ((dy, sy) in expectedRows.withIndex()) {
            assertEquals(sy, rContigY.indices[dy * w].toInt() and 0xFF)
        }
        assertTrue(rContigY.transparentMask!![6 * w])

        // 2. Remove evenly distributed courses (4 from 0..10)
        val rDistY = CanvasCropEngine.removeCoursesOrNeedles(
            src = srcRows,
            srcW = w,
            srcH = h,
            axis = KnitRemoveAxis.COURSES_Y,
            start = 0,
            endExclusive = 10,
            count = 4,
            mode = KnitRemoveMode.EVENLY_DISTRIBUTED,
        )
        assertEquals(6, rDistY.newHeight)
        assertEquals(4, rDistY.removedCount)

        // 3. Remove contiguous needles (columns 1..2 from width 6 -> width 4)
        val srcCols = ByteArray(w * 4) { i -> (i % w).toByte() }
        val rContigX = CanvasCropEngine.removeCoursesOrNeedles(
            src = srcCols,
            srcW = w,
            srcH = 4,
            axis = KnitRemoveAxis.NEEDLES_X,
            start = 1,
            endExclusive = w,
            count = 2,
            mode = KnitRemoveMode.CONTIGUOUS_RANGE,
        )
        assertEquals(4, rContigX.newWidth)
        assertEquals(4, rContigX.newHeight)
        assertArrayEquals(byteArrayOf(0, 3, 4, 5), rContigX.indices.copyOfRange(0, 4))

        // 4. Safety floor: never shrink below 2 rows/columns
        val rFloor = CanvasCropEngine.removeCoursesOrNeedles(
            src = srcRows,
            srcW = w,
            srcH = h,
            axis = KnitRemoveAxis.COURSES_Y,
            start = 0,
            endExclusive = h,
            count = 999,
            mode = KnitRemoveMode.CONTIGUOUS_RANGE,
        )
        assertEquals(2, rFloor.newHeight)
        assertEquals(h - 2, rFloor.removedCount)
    }
}
