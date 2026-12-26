package com.example

import com.example.engine.AreaSelectionEngine
import com.example.engine.AreaSelectionRect
import com.example.engine.BmpCodec
import com.example.engine.DefaultPatterns
import com.example.engine.HardRasterizer
import com.example.engine.ImageImportProcessor
import com.example.engine.ImageOverlayObj
import com.example.engine.LineObj
import com.example.engine.MirrorMode
import com.example.engine.OverlayColorSlot
import com.example.engine.PatternFillSpec
import com.example.engine.PhotonPalette
import com.example.engine.RectObj
import com.example.engine.VectorGeometry
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class PhotonEngineTest {

    @Test
    fun `8-bit BMP round-trip preserves exact Photon indices and palette`() {
        val w = 37 // odd width to exercise 4-byte row padding
        val h = 19
        val pal = PhotonPalette.buildMasterPalette(null)
        val src = ByteArray(w * h) { i ->
            PhotonPalette.TOP2_COLORS[i % PhotonPalette.TOP2_COLORS.size].idx.toByte()
        }

        val out = ByteArrayOutputStream()
        BmpCodec.writeBmp8Bit(src, w, h, pal, out)
        val bmpBytes = out.toByteArray()

        val decoded = BmpCodec.tryDecodeNativeBmp(bmpBytes)
        assertNotNull("Expected BMP to decode", decoded)
        assertEquals(w, decoded!!.width)
        assertEquals(h, decoded.height)
        assertTrue(decoded.isNative8Bit)
        assertArrayEquals(src, decoded.indices)
    }

    @Test
    fun `hard rasterizer produces only exact palette indices with patterns and protected colors`() {
        val w = 64
        val h = 64
        // Left half = Gris claro (11), Right half = Rojo (3)
        val base = ByteArray(w * h) { i ->
            val x = i % w
            if (x < 32) 11 else 3
        }
        val pique4x4 = DefaultPatterns.starterPatterns().first { it.id == "starter_pique_4x4" }
        val patternSpec = PatternFillSpec(
            pattern = pique4x4,
            color1Idx = 50,
            color2Idx = 12,
            transparentBg = false,
        )

        val objs = listOf(
            LineObj(id = 1, colorIdx = 6, strokeWidth = 4, x1 = 4f, y1 = 4f, x2 = 58f, y2 = 58f),
            RectObj(
                id = 2,
                colorIdx = 50,
                strokeWidth = 2,
                filled = true,
                patternFill = patternSpec,
                x = 16f,
                y = 16f,
                w = 32f,
                h = 32f,
            ),
        )
        // Protect Gris claro (11) so only Rojo (3) on the right half can be painted
        val merged = HardRasterizer.rasterizeAllToIndexBuffer(
            baseIdx = base,
            width = w,
            height = h,
            objects = objs,
            protectedColors = setOf(11),
        )
        val allowed = setOf(11, 3, 6, 50, 12)
        for (b in merged) {
            assertTrue("Unexpected anti-aliased index ${b.toInt() and 0xFF}", (b.toInt() and 0xFF) in allowed)
        }
        // Protected left half must remain 100% Gris claro (11)
        for (y in 0 until h) {
            for (x in 0 until 32) {
                assertEquals(11, merged[y * w + x].toInt() and 0xFF)
            }
        }
        // Unprotected right half inside rect must contain exact 2-color pattern indices (50 and 12)
        assertEquals(50, merged[16 * w + 32].toInt() and 0xFF)
        assertEquals(12, merged[16 * w + 34].toInt() and 0xFF)
    }

    @Test
    fun `image overlay respects per-color transparency and base protected colors`() {
        val w = 20
        val h = 20
        // Base: top half is Gris claro (11, protected), bottom half is Rojo (3, unprotected)
        val base = ByteArray(w * h) { i ->
            val y = i / w
            if (y < 10) 11 else 3
        }
        // 2x2 overlay: slot 0 (opaque -> Negro 1) on left col, slot 1 (transparent) on right col
        val slotMap = byteArrayOf(0, 1, 0, 1)
        val slots = listOf(
            OverlayColorSlot(slotId = 0, sourceArgb = 0xFF000000.toInt(), mappedPhotonIdx = 1, transparent = false),
            OverlayColorSlot(slotId = 1, sourceArgb = 0xFFFFFFFF.toInt(), mappedPhotonIdx = 5, transparent = true),
        )
        val overlay = ImageOverlayObj(
            id = 10,
            name = "animal_print",
            colorIdx = 1,
            srcWidth = 2,
            srcHeight = 2,
            slotMap = slotMap,
            slots = slots,
            colorIndices = byteArrayOf(1, 0, 1, 0),
            transparentMask = byteArrayOf(0, 1, 0, 1),
            x = 0f,
            y = 0f,
            w = 20f,
            h = 20f,
        )

        val merged = HardRasterizer.rasterizeAllToIndexBuffer(
            baseIdx = base,
            width = w,
            height = h,
            objects = listOf(overlay),
            protectedColors = setOf(11),
        )

        // Top half (protected 11) stays untouched
        assertEquals(11, merged[2 * w + 2].toInt() and 0xFF)
        // Bottom-left (unprotected 3, opaque slot 0) becomes Negro (1)
        assertEquals(1, merged[15 * w + 2].toInt() and 0xFF)
        // Bottom-right (unprotected 3, transparent slot 1) keeps Rojo (3)
        assertEquals(3, merged[15 * w + 15].toInt() and 0xFF)
    }

    @Test
    fun `overlayToStitchPattern converts 1-color transparent overlay to reusable 2-color stitch`() {
        val slotMap = byteArrayOf(0, 1, 1, 0)
        val slots = listOf(
            OverlayColorSlot(slotId = 0, sourceArgb = 0xFF000000.toInt(), mappedPhotonIdx = 1, transparent = false),
            OverlayColorSlot(slotId = 1, sourceArgb = 0xFFFFFFFF.toInt(), mappedPhotonIdx = 5, transparent = true),
        )
        val overlay = ImageOverlayObj(
            id = 11,
            name = "zebra",
            colorIdx = 1,
            srcWidth = 2,
            srcHeight = 2,
            slotMap = slotMap,
            slots = slots,
            colorIndices = byteArrayOf(1, 0, 0, 1),
            transparentMask = byteArrayOf(0, 1, 1, 0),
            x = 0f,
            y = 0f,
            w = 4f,
            h = 4f,
        )
        val pat = ImageImportProcessor.overlayToStitchPattern(
            overlay = overlay,
            patternId = "p_zebra",
            containerId = "c_4x4",
            name = "Zebra",
            targetW = 4,
            targetH = 4,
        )
        assertFalse(pat.isMultiColor)
        assertEquals(4, pat.width)
        assertEquals(4, pat.height)
        assertEquals(1, pat.cells[0].toInt())
        assertEquals(0, pat.cells[3].toInt())
        assertEquals(1, pat.cells[15].toInt())
    }

    @Test
    fun `santoni face and cylinder mirror geometry computes exact mirrored coordinates`() {
        val line = LineObj(id = 1, colorIdx = 3, strokeWidth = 6, x1 = 100f, y1 = 200f, x2 = 220f, y2 = 340f)
        val faceMirrored = VectorGeometry.createMirroredCopy(line, 2, 1440, MirrorMode.FACE) as LineObj
        assertEquals(620f, faceMirrored.x1, 0.01f)
        assertEquals(500f, faceMirrored.x2, 0.01f)

        val cylMirrored = VectorGeometry.createMirroredCopy(line, 3, 1440, MirrorMode.CYLINDER) as LineObj
        assertEquals(1340f, cylMirrored.x1, 0.01f)
        assertEquals(1220f, cylMirrored.x2, 0.01f)
    }

    @Test
    fun `floodFillArea vs floodFillGlobalColor respect boundaries, patterns, and protection`() {
        val w = 10
        val h = 10
        val bufArea = ByteArray(w * h) { 11 }
        // Vertical wall at x = 5 splits canvas into two separate regions of color 11
        for (y in 0 until h) bufArea[y * w + 5] = 1

        // Protected color cannot be filled
        assertFalse(
            HardRasterizer.floodFillArea(
                buf = bufArea,
                width = w,
                height = h,
                startX = 2,
                startY = 2,
                solidColorIdx = 3,
                protectedColors = setOf(11),
            ),
        )
        assertEquals(11, bufArea[0].toInt() and 0xFF)

        // Area fill replaces ONLY connected left region
        assertTrue(HardRasterizer.floodFillArea(bufArea, w, h, 2, 2, 3))
        assertEquals(3, bufArea[0].toInt() and 0xFF)
        assertEquals(1, bufArea[5].toInt() and 0xFF)
        assertEquals(11, bufArea[8].toInt() and 0xFF)

        // Global color fill replaces BOTH regions across the barrier
        val bufGlobal = ByteArray(w * h) { 11 }
        for (y in 0 until h) bufGlobal[y * w + 5] = 1
        val pat = DefaultPatterns.starterPatterns().first { it.id == "starter_pique_4x4" }
        val spec = PatternFillSpec(pat, color1Idx = 3, color2Idx = 12, transparentBg = false)

        assertTrue(HardRasterizer.floodFillGlobalColor(bufGlobal, w, h, 2, 2, 3, patternFill = spec))
        assertEquals(3, bufGlobal[0].toInt() and 0xFF)
        assertEquals(12, bufGlobal[2].toInt() and 0xFF)
        assertEquals(1, bufGlobal[5].toInt() and 0xFF) // wall intact
        assertEquals(3, bufGlobal[8].toInt() and 0xFF) // right side ALSO filled!
    }

    @Test
    fun `floodFillArea stays strictly sealed inside vector curves and keeps curves intact when fill color is protected`() {
        val w = 60
        val h = 60
        // Grey base (11) with Orange top border (28) and Green bottom border (6)
        val base = ByteArray(w * h) { i ->
            val y = i / w
            when {
                y < 6 -> 28
                y >= 54 -> 6
                else -> 11
            }
        }
        val protectedColors = setOf(28, 6) // Everything except Grey protected (including Orange fill color!)

        // Two vertical blue curves splitting grey into Left (x<20), Center (20<x<40), Right (x>40)
        val curves = listOf(
            com.example.engine.CurveObj(id = 1, colorIdx = 12, strokeWidth = 4, x1 = 20f, y1 = 2f, cx = 22f, cy = 30f, x2 = 20f, y2 = 58f),
            com.example.engine.CurveObj(id = 2, colorIdx = 12, strokeWidth = 4, x1 = 40f, y1 = 2f, cx = 38f, cy = 30f, x2 = 40f, y2 = 58f),
        )
        val boundaryBuf = HardRasterizer.rasterizeAllToIndexBuffer(base, w, h, curves, protectedColors)

        // Tap center grey pocket (30, 30) to fill with Orange (28)
        assertTrue(
            HardRasterizer.floodFillArea(
                buf = base,
                width = w,
                height = h,
                startX = 30,
                startY = 30,
                solidColorIdx = 28,
                protectedColors = protectedColors,
                boundaryBuf = boundaryBuf,
            ),
        )

        // Center pocket filled with Orange (28)
        assertEquals(28, base[30 * w + 30].toInt() and 0xFF)
        // Left & right pockets strictly untouched Grey (11)
        assertEquals(11, base[30 * w + 8].toInt() and 0xFF)
        assertEquals(11, base[30 * w + 52].toInt() and 0xFF)
        // Base pixels under the blue curves remained Grey (11), so curves stay visible!
        assertEquals(11, base[30 * w + 21].toInt() and 0xFF)
        assertEquals(11, base[30 * w + 39].toInt() and 0xFF)

        // Final exported BMP keeps blue curves intact + center orange + side pockets grey
        val finalExport = HardRasterizer.rasterizeAllToIndexBuffer(base, w, h, curves, protectedColors)
        assertEquals(28, finalExport[30 * w + 30].toInt() and 0xFF)
        assertEquals(11, finalExport[30 * w + 8].toInt() and 0xFF)
        assertEquals(11, finalExport[30 * w + 52].toInt() and 0xFF)
        assertEquals(12, finalExport[30 * w + 21].toInt() and 0xFF)
        assertEquals(12, finalExport[30 * w + 39].toInt() and 0xFF)
    }

    @Test
    fun `extendRect stretches rectangle to full height, full width, or both across any canvas size`() {
        val rect = RectObj(id = 1, colorIdx = 3, strokeWidth = 4, filled = true, x = 120f, y = 300f, w = 80f, h = 150f, rot = 0.5f)
        val cw = 1440
        val ch = 4360

        val fullH = VectorGeometry.extendRect(rect, cw, ch, com.example.engine.RectExtendMode.FULL_HEIGHT)
        assertEquals(120f, fullH.x, 0.01f)
        assertEquals(0f, fullH.y, 0.01f)
        assertEquals(80f, fullH.w, 0.01f)
        assertEquals(4360f, fullH.h, 0.01f)
        assertEquals(0f, fullH.rot, 0.001f)

        val fullW = VectorGeometry.extendRect(rect, cw, ch, com.example.engine.RectExtendMode.FULL_WIDTH)
        assertEquals(0f, fullW.x, 0.01f)
        assertEquals(300f, fullW.y, 0.01f)
        assertEquals(1440f, fullW.w, 0.01f)
        assertEquals(150f, fullW.h, 0.01f)
        assertEquals(0f, fullW.rot, 0.001f)

        val both = VectorGeometry.extendRect(rect, cw, ch, com.example.engine.RectExtendMode.BOTH)
        assertEquals(0f, both.x, 0.01f)
        assertEquals(0f, both.y, 0.01f)
        assertEquals(1440f, both.w, 0.01f)
        assertEquals(4360f, both.h, 0.01f)
        assertEquals(0f, both.rot, 0.001f)
    }

    @Test
    fun `rotateObject and horizontal-vertical flip transforms work cleanly across shapes and image overlays`() {
        // 1. Axis-aligned RectObj rotated 90 degrees swaps width & height cleanly around center
        val rect = RectObj(id = 1, colorIdx = 3, strokeWidth = 2, filled = true, x = 100f, y = 100f, w = 200f, h = 80f)
        val rotRect = VectorGeometry.rotateObject(rect, (Math.PI / 2.0).toFloat()) as RectObj
        assertEquals(80f, rotRect.w, 0.01f)
        assertEquals(200f, rotRect.h, 0.01f)
        assertEquals(200f, rotRect.x + rotRect.w / 2f, 0.5f)
        assertEquals(140f, rotRect.y + rotRect.h / 2f, 0.5f)

        // 2. LineObj horizontal and vertical flips reflect around midpoint
        val line = LineObj(id = 2, colorIdx = 12, strokeWidth = 4, x1 = 10f, y1 = 20f, x2 = 50f, y2 = 100f)
        val flipH = VectorGeometry.flipObjectHorizontal(line) as LineObj
        assertEquals(50f, flipH.x1, 0.01f)
        assertEquals(10f, flipH.x2, 0.01f)
        assertEquals(20f, flipH.y1, 0.01f)
        assertEquals(100f, flipH.y2, 0.01f)

        val flipV = VectorGeometry.flipObjectVertical(line) as LineObj
        assertEquals(10f, flipV.x1, 0.01f)
        assertEquals(50f, flipV.x2, 0.01f)
        assertEquals(100f, flipV.y1, 0.01f)
        assertEquals(20f, flipV.y2, 0.01f)

        // 3. ImageOverlayObj flipped vertically rasterizes top row on bottom and bottom row on top
        val base = ByteArray(10 * 10) { 11 }
        val overlay = ImageOverlayObj(
            id = 3,
            name = "test_img",
            colorIdx = 3,
            srcWidth = 1,
            srcHeight = 2,
            slotMap = byteArrayOf(0, 1),
            slots = listOf(
                OverlayColorSlot(0, 0xFFFF0000.toInt(), mappedPhotonIdx = 3, transparent = false),
                OverlayColorSlot(1, 0xFF0000FF.toInt(), mappedPhotonIdx = 12, transparent = false),
            ),
            colorIndices = byteArrayOf(3, 12), // top=3 (Red), bottom=12 (Blue)
            transparentMask = byteArrayOf(0, 0),
            x = 0f,
            y = 0f,
            w = 10f,
            h = 10f,
        )
        val flippedOverlay = VectorGeometry.flipObjectVertical(overlay) as ImageOverlayObj
        assertTrue(flippedOverlay.flippedY)
        val rasterized = HardRasterizer.rasterizeAllToIndexBuffer(base, 10, 10, listOf(flippedOverlay))
        assertEquals(12, rasterized[1 * 10 + 5].toInt() and 0xFF) // Blue now on top!
        assertEquals(3, rasterized[8 * 10 + 5].toInt() and 0xFF)  // Red now on bottom!
    }

    @Test
    fun `aligned overlay bakes at exact pixel X-Y coordinates including Needle 1 (0,0) while respecting protected base colors`() {
        val w = 20
        val h = 20
        // Base BMP: column 0 (Needle 1) has unprotected Grey (11), column 5 has protected Green (6)
        val base = ByteArray(w * h) { i ->
            val x = i % w
            if (x == 5) 6 else 11
        }
        // 4x2 imported overlay with Rojo (3)
        val overlay = ImageOverlayObj(
            id = 99,
            name = "aligned_patch",
            colorIdx = 3,
            srcWidth = 4,
            srcHeight = 2,
            slotMap = ByteArray(8) { 0 },
            slots = listOf(OverlayColorSlot(0, 0xFFFF0000.toInt(), mappedPhotonIdx = 3, transparent = false)),
            colorIndices = ByteArray(8) { 3 },
            transparentMask = ByteArray(8) { 0 },
            x = 0f, // Aguja 1 = X:0
            y = 0f, // Pasada 1 = Y:0
            w = 4f,
            h = 2f,
        )

        // 1. Align at exact (0,0) -> Needle 1 of overlay lands on Needle 1 (x=0, y=0) of base
        val atOrigin = HardRasterizer.rasterizeAllToIndexBuffer(base, w, h, listOf(overlay), protectedColors = setOf(6))
        assertEquals(3, atOrigin[0 * w + 0].toInt() and 0xFF)
        assertEquals(3, atOrigin[1 * w + 3].toInt() and 0xFF)
        assertEquals(11, atOrigin[0 * w + 4].toInt() and 0xFF)

        // 2. Nudge by (+3, +2) -> lands on x=3..6, y=2..3, skipping protected column x=5!
        val nudged = overlay.copy(x = 3f, y = 2f)
        val atOffset = HardRasterizer.rasterizeAllToIndexBuffer(base, w, h, listOf(nudged), protectedColors = setOf(6))
        assertEquals(11, atOffset[2 * w + 2].toInt() and 0xFF)
        assertEquals(3, atOffset[2 * w + 3].toInt() and 0xFF)
        assertEquals(3, atOffset[2 * w + 4].toInt() and 0xFF)
        assertEquals(6, atOffset[2 * w + 5].toInt() and 0xFF) // Protected Green (6) untouched!
        assertEquals(3, atOffset[2 * w + 6].toInt() and 0xFF)
    }

    @Test
    fun `area selection copy with single-color transparency mirrors left garment cut cleanly to right while keeping original intact`() {
        val w = 20
        val h = 10
        // Base canvas: background Grey (11), decorative pattern Green (6) on right, and LEFT garment cut in Red (3) at x=2..4
        val base = ByteArray(w * h) { 11 }
        for (y in 2 until 8) {
            for (x in 2..4) base[y * w + x] = 3 // Left cut
            base[y * w + 10] = 6 // Center green detail that must NOT be overwritten
        }
        val originalSnap = base.copyOf()

        val fullArea = AreaSelectionRect(
            x = 0,
            y = 0,
            width = w,
            height = h,
            cutOriginal = false,
            keepOnlyColorIdx = 3, // Everything transparent EXCEPT cut color Red (3)!
        )
        val extracted = AreaSelectionEngine.extractAreaCopy(base, w, h, fullArea)
        assertEquals(6 * 3, extracted.opaquePixelCount) // Only the 3x6 Red pixels are opaque

        // Original buffer stays 100% untouched in Copy mode
        assertTrue(base.contentEquals(originalSnap))

        // Materialize as horizontally mirrored overlay (flippedX = true) and rasterize onto base
        val mirrored = ImageOverlayObj(
            id = 200,
            name = "Espejo H idx 3",
            colorIdx = 3,
            srcWidth = extracted.width,
            srcHeight = extracted.height,
            slotMap = extracted.slotMap,
            slots = extracted.slots,
            colorIndices = extracted.colorIndices,
            transparentMask = extracted.transparentMask,
            flippedX = true,
            x = 0f,
            y = 0f,
            w = w.toFloat(),
            h = h.toFloat(),
        )
        val merged = HardRasterizer.rasterizeAllToIndexBuffer(base, w, h, listOf(mirrored))

        // Left cut (x=2..4) is still intact!
        assertEquals(3, merged[4 * w + 3].toInt() and 0xFF)
        // Center green detail (x=10) is untouched because non-red pixels were transparent!
        assertEquals(6, merged[4 * w + 10].toInt() and 0xFF)
        // Right mirrored cut lands cleanly at x = 15..17!
        assertEquals(3, merged[4 * w + 16].toInt() and 0xFF)
    }

    @Test
    fun `area selection 2-second cut mode leaves original region transparent while respecting protected colors`() {
        val w = 10
        val h = 10
        val base = ByteArray(w * h) { i ->
            val x = i % w
            if (x == 3) 12 else 3 // x=3 is Blue (12, protected), rest is Red (3)
        }
        val transMask = BooleanArray(w * h)
        val cutRect = AreaSelectionRect(x = 2, y = 2, width = 4, height = 4, cutOriginal = true)

        val cutCount = AreaSelectionEngine.cutAreaToTransparent(
            baseIdx = base,
            baseTransparent = transMask,
            canvasW = w,
            canvasH = h,
            rect = cutRect,
            protectedColors = setOf(12),
        )

        // 4x4 = 16 pixels minus 4 protected pixels in column x=3 -> 12 pixels cut to transparent
        assertEquals(12, cutCount)
        assertTrue(transMask[2 * w + 2])   // Cut pixel is now transparent
        assertTrue(!transMask[2 * w + 3])  // Protected Blue pixel stayed opaque!
        assertEquals(12, base[2 * w + 3].toInt() and 0xFF)
        assertTrue(!transMask[0 * w + 0])  // Outside selection stayed opaque
    }

    @Test
    fun `structured Gemini stitch pattern rows build exact binary repeat grid`() {
        val parsed = com.example.ai.PhotonGeminiAssistantViewModel.buildCellsFromRows(
            name = "Rombo Calado",
            description = "Calado ligero para paneles laterales Santoni",
            rows = listOf("0110", "1001", "1001", "0110"),
            expectedW = 4,
            expectedH = 4,
        )
        assertEquals("Rombo Calado", parsed.name)
        assertEquals(4, parsed.width)
        assertEquals(4, parsed.height)
        assertEquals(16, parsed.cells.size)
        assertEquals(0, parsed.cells[0].toInt())
        assertEquals(1, parsed.cells[1].toInt())
        assertEquals(1, parsed.cells[4].toInt())
        assertEquals(0, parsed.cells[5].toInt())
    }

    @Test
    fun `curve endpoint snapping finds closest visible endpoint within tolerance and ignores self or hidden objects`() {
        val c1 = com.example.engine.CurveObj(
            id = 1,
            colorIdx = 3,
            strokeWidth = 4,
            x1 = 100f,
            y1 = 100f,
            cx = 150f,
            cy = 80f,
            x2 = 200f,
            y2 = 100f,
        )
        val cHidden = com.example.engine.CurveObj(
            id = 2,
            colorIdx = 12,
            strokeWidth = 4,
            hidden = true,
            x1 = 205f,
            y1 = 102f,
            cx = 230f,
            cy = 120f,
            x2 = 260f,
            y2 = 100f,
        )
        val cSelf = com.example.engine.CurveObj(
            id = 3,
            colorIdx = 6,
            strokeWidth = 4,
            x1 = 208f,
            y1 = 105f,
            cx = 260f,
            cy = 160f,
            x2 = 320f,
            y2 = 200f,
        )
        val all = listOf(c1, cHidden, cSelf)

        // Near c1.p2 (200, 100) within 15px -> snaps cleanly to c1.p2 while ignoring hidden c2 and self c3
        val match = VectorGeometry.findNearestCurveEndpoint(
            x = 208f,
            y = 105f,
            objects = all,
            excludeObjId = 3,
            maxDistImg = 15f,
        )
        assertNotNull(match)
        assertEquals(1, match!!.targetObjId)
        assertEquals("p2", match.targetHandleId)
        assertEquals(200f, match.x, 0.01f)
        assertEquals(100f, match.y, 0.01f)

        // Outside snap radius -> returns null
        val tooFar = VectorGeometry.findNearestCurveEndpoint(
            x = 240f,
            y = 140f,
            objects = all,
            excludeObjId = 3,
            maxDistImg = 15f,
        )
        assertEquals(null, tooFar)
    }

    @Test
    fun `stitch pattern remembers assigned dis colors and reflects changes in equality`() {
        val basePat = DefaultPatterns.starterPatterns().first { it.id == "starter_pique_4x4" }
        assertEquals(1, basePat.defaultColor1Idx)
        assertEquals(4, basePat.defaultColor2Idx)
        val withOrange = basePat.copy(defaultColor1Idx = 28, defaultColor2Idx = 5, savedTransparentBg = true)
        val withBlue = basePat.copy(defaultColor1Idx = 12, defaultColor2Idx = 5, savedTransparentBg = true)
        assertEquals(28, withOrange.defaultColor1Idx)
        assertEquals(5, withOrange.defaultColor2Idx)
        assertTrue(withOrange.savedTransparentBg)
        assertFalse(withOrange == withBlue)
    }
}
