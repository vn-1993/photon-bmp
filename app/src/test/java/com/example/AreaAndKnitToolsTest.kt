package com.example

import com.example.engine.AreaSelectionEngine
import com.example.engine.AreaSelectionRect
import com.example.engine.CanvasCropEngine
import com.example.engine.DoubleMirrorSides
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

    @Test
    fun doubleQuarterColorMirror_exact1440Geometry_protectionSidesYBandAndLayer() {
        val w = 1440
        val h = 6
        val red = 3.toByte()
        val yellow = 4.toByte()
        val protectedBlue = 9.toByte()
        val outerGreen = 6.toByte()
        val bg = 11.toByte()

        val src = ByteArray(w * h) { bg }
        for (y in 0 until h) {
            src[y * w + 10] = outerGreen
            src[y * w + 1400] = outerGreen
        }
        // Row 1: exact Santoni 1440 boundary pixels for target color red (idx 3)
        // Needle 361 (x=360) -> needle 360 (dstX=359)
        // Needle 720 (x=719) -> needle 1   (dstX=0)
        // Needle 721 (x=720) -> needle 1440 (dstX=1439)
        // Needle 1080 (x=1079) -> needle 1081 (dstX=1080)
        src[1 * w + 360] = red
        src[1 * w + 719] = red
        src[1 * w + 720] = red
        src[1 * w + 1079] = red
        // Non-target yellow inside Q2/Q3 must NOT be mirrored
        src[1 * w + 370] = yellow
        src[1 * w + 1060] = yellow
        // Protected pixel at destination dstX = 1439 on row 1 (from x=720)
        src[1 * w + 1439] = protectedBlue
        // Row 4: outside Y band [1..3)
        src[4 * w + 360] = red
        src[4 * w + 1079] = red

        val resBoth = AreaSelectionEngine.applyDoubleQuarterColorMirror(
            sourceComposite = src,
            baseIdx = src,
            canvasW = w,
            canvasH = h,
            targetColorIdx = 3,
            sides = DoubleMirrorSides.BOTH,
            yStart = 1,
            yEndExclusive = 3,
            protectedColors = setOf(9),
        )
        assertEquals(2, resBoth.leftMirroredCount)
        assertEquals(1, resBoth.rightMirroredCount)
        assertEquals(1, resBoth.skippedProtectedCount)
        assertEquals(3, resBoth.indices[1 * w + 359].toInt() and 0xFF)
        assertEquals(3, resBoth.indices[1 * w + 0].toInt() and 0xFF)
        assertEquals(3, resBoth.indices[1 * w + 1080].toInt() and 0xFF)
        assertEquals(9, resBoth.indices[1 * w + 1439].toInt() and 0xFF) // protected preserved
        assertEquals(6, resBoth.indices[1 * w + 10].toInt() and 0xFF) // outer preserved
        assertEquals(6, resBoth.indices[1 * w + 1400].toInt() and 0xFF) // outer preserved
        assertEquals(11, resBoth.indices[1 * w + (720 - 1 - 370)].toInt() and 0xFF) // yellow not mirrored
        assertEquals(11, resBoth.indices[1 * w + (1440 + 720 - 1 - 1060)].toInt() and 0xFF) // yellow not mirrored
        assertEquals(11, resBoth.indices[4 * w + 359].toInt() and 0xFF) // outside Y band untouched
        assertEquals(11, resBoth.indices[4 * w + 1080].toInt() and 0xFF)

        val resLeft = AreaSelectionEngine.applyDoubleQuarterColorMirror(
            sourceComposite = src,
            baseIdx = src,
            canvasW = w,
            canvasH = h,
            targetColorIdx = 3,
            sides = DoubleMirrorSides.LEFT_ONLY,
        )
        assertEquals(3, resLeft.leftMirroredCount)
        assertEquals(0, resLeft.rightMirroredCount)
        assertEquals(3, resLeft.indices[4 * w + 359].toInt() and 0xFF)
        assertEquals(11, resLeft.indices[4 * w + 1080].toInt() and 0xFF)

        val resRight = AreaSelectionEngine.applyDoubleQuarterColorMirror(
            sourceComposite = src,
            baseIdx = src,
            canvasW = w,
            canvasH = h,
            targetColorIdx = 3,
            sides = DoubleMirrorSides.RIGHT_ONLY,
            protectedColors = setOf(9),
        )
        assertEquals(0, resRight.leftMirroredCount)
        assertEquals(2, resRight.rightMirroredCount)
        assertEquals(1, resRight.skippedProtectedCount)
        assertEquals(11, resRight.indices[1 * w + 359].toInt() and 0xFF)
        assertEquals(3, resRight.indices[4 * w + 1080].toInt() and 0xFF)

        val resLayer = AreaSelectionEngine.applyDoubleQuarterColorMirror(
            sourceComposite = src,
            baseIdx = src,
            canvasW = w,
            canvasH = h,
            targetColorIdx = 3,
            sides = DoubleMirrorSides.BOTH,
            yStart = 1,
            yEndExclusive = 3,
            protectedColors = setOf(9),
            asFloatingLayer = true,
        )
        assertEquals(11, resLayer.indices[1 * w + 359].toInt() and 0xFF) // baseIdx unchanged
        val ov = resLayer.overlayPixels
        assertNotNull(ov)
        assertEquals(0, resLayer.overlayX)
        assertEquals(1, resLayer.overlayY)
        assertEquals(1081, ov!!.width) // 0..1080 tight bounding box
        assertEquals(1, ov.height) // only row 1
        assertEquals(3, ov.opaquePixelCount)
        assertEquals(0, ov.transparentMask[0].toInt())
        assertEquals(0, ov.transparentMask[359].toInt())
        assertEquals(0, ov.transparentMask[1080].toInt())
        assertEquals(1, ov.transparentMask[10].toInt())
    }
}

