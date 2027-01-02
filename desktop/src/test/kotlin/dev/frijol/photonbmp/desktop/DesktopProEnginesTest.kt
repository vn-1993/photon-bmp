package dev.frijol.photonbmp.desktop

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files
import kotlin.math.PI

class DesktopProEnginesTest {

    @Test
    fun vectorGeometry_handlesTransformMirrorAndSnap() {
        val rect = DesktopRectObj(id = 1, colorIdx = 3, strokeWidth = 2, filled = true, x = 10f, y = 20f, w = 40f, h = 20f)
        assertTrue(DesktopVectorGeometry.hitTestObject(rect, 30f, 30f, 2f))
        assertEquals(9, DesktopVectorGeometry.getSelectionHandles(rect, 1f).size)

        val scaled = DesktopVectorGeometry.scaleBoxObject(rect, "e", DesktopVec2(70f, 30f))
        assertEquals(60f, scaled.w, 0.01f)

        val rot90 = DesktopVectorGeometry.rotateObject(rect, (PI / 2.0).toFloat()) as DesktopRectObj
        assertEquals(20f, rot90.w, 0.01f)
        assertEquals(40f, rot90.h, 0.01f)

        val ext = DesktopVectorGeometry.extendRect(rect, 100, 200, DesktopRectExtendMode.BOTH)
        assertEquals(0f, ext.x, 0.01f)
        assertEquals(100f, ext.w, 0.01f)
        assertEquals(200f, ext.h, 0.01f)

        val mirroredFace = DesktopVectorGeometry.createMirroredCopy(rect, 2, 200, DesktopMirrorMode.FACE) as DesktopRectObj
        assertEquals(50f, mirroredFace.x, 0.01f) // center 30 mirrored around half=100 -> 70 -> x=50

        val mirroredCyl = DesktopVectorGeometry.createMirroredCopy(rect, 3, 200, DesktopMirrorMode.CYLINDER) as DesktopRectObj
        assertEquals(150f, mirroredCyl.x, 0.01f) // center 30 -> 170 -> x=150

        val line = DesktopLineObj(id = 10, colorIdx = 1, strokeWidth = 2, x1 = 0f, y1 = 0f, x2 = 50f, y2 = 50f)
        val snap = DesktopVectorGeometry.findNearestCurveEndpoint(48f, 51f, listOf(line), excludeObjId = 99, maxDistImg = 10f)
        assertNotNull(snap)
        assertEquals(10, snap!!.targetObjId)
        assertEquals("p2", snap.targetHandleId)

        assertEquals(40 to 20, DesktopVectorGeometry.computeNeedlesAndCourses(rect))
    }

    @Test
    fun hardRasterizer_zeroAA_protectedColors_evenOdd_andWatertightFill() {
        val w = 32; val h = 32
        val base = ByteArray(w * h) { 11.toByte() }
        // Protected band along row 15
        for (x in 0 until w) base[15 * w + x] = 4.toByte()

        val line = DesktopLineObj(1, colorIdx = 3, strokeWidth = 1, x1 = 5f, y1 = 5f, x2 = 5f, y2 = 25f)
        val rect = DesktopRectObj(2, colorIdx = 1, strokeWidth = 1, filled = true, x = 10f, y = 2f, w = 8f, h = 8f)
        val tri = DesktopTriangleObj(3, colorIdx = 9, strokeWidth = 1, filled = true, x = 20f, y = 2f, w = 9f, h = 9f)
        val ell = DesktopEllipseObj(4, colorIdx = 2, strokeWidth = 1, filled = true, x = 2f, y = 20f, w = 10f, h = 8f)
        val curve = DesktopCurveObj(5, colorIdx = 14, strokeWidth = 1, x1 = 15f, y1 = 20f, cx = 22f, cy = 16f, x2 = 29f, y2 = 24f)
        val free = DesktopFreehandObj(6, colorIdx = 15, strokeWidth = 1, pts = listOf(DesktopVec2(14f, 28f), DesktopVec2(22f, 28f)), x = 14f, y = 28f, w = 8f, h = 1f, origCx = 18f, origCy = 28.5f, origW = 8f, origH = 1f)

        // VectorPath with outer 10x10 and inner 4x4 hole in local [0..origW]x[0..origH] coordinates (Even-Odd rule)
        val outer = DesktopVectorSubpath(0f, 0f, listOf(DesktopPathSegment(10f, 0f), DesktopPathSegment(10f, 10f), DesktopPathSegment(0f, 10f)), true)
        val hole = DesktopVectorSubpath(3f, 3f, listOf(DesktopPathSegment(7f, 3f), DesktopPathSegment(7f, 7f), DesktopPathSegment(3f, 7f)), true)
        val vPath = DesktopVectorPathObj(7, "Hueco", colorIdx = 3, filled = true, subpaths = listOf(outer, hole), x = 20f, y = 18f, w = 10f, h = 10f, origW = 10f, origH = 10f)

        val out = DesktopHardRasterizer.rasterizeAllToIndexBuffer(
            base, w, h, listOf(line, rect, tri, ell, curve, free, vPath), protectedColors = setOf(4)
        )
        // Protected row 15 untouched
        assertEquals(4, out[15 * w + 5].toInt() and 0xFF)
        // Outer ring painted red (3), inner hole stays gray (11)
        assertEquals(3, out[19 * w + 25].toInt() and 0xFF)
        assertEquals(11, out[23 * w + 25].toInt() and 0xFF)

        // Watertight flood fill bounded by a vector box
        val wallBase = ByteArray(20 * 20) { 11.toByte() }
        val wallRect = DesktopRectObj(8, 1, 1, filled = false, x = 4f, y = 4f, w = 10f, h = 10f)
        val boundary = DesktopHardRasterizer.rasterizeAllToIndexBuffer(wallBase, 20, 20, listOf(wallRect))
        val filledCount = DesktopHardRasterizer.floodFillArea(wallBase, 20, 20, 9, 9, solidColorIdx = 3, boundaryBuf = boundary)
        assertTrue(filledCount > 0 && filledCount < 100)
        assertEquals(3, wallBase[9 * 20 + 9].toInt() and 0xFF)
        assertEquals(11, wallBase[0].toInt() and 0xFF) // outside untouched

        // Global replace respecting protection
        val globalChanged = DesktopHardRasterizer.floodFillGlobalColor(wallBase, 20, 20, 0, 0, solidColorIdx = 9, protectedColors = setOf(3))
        assertTrue(globalChanged > 0)
        assertEquals(9, wallBase[0].toInt() and 0xFF)
        assertEquals(3, wallBase[9 * 20 + 9].toInt() and 0xFF)
    }

    @Test
    fun indexCleanup_removesIsolatedSpeckleAndSmoothsEdge() {
        val w = 32; val h = 32
        val src = ByteArray(w * h) { 11.toByte() }
        // Single isolated red speckle
        src[16 * w + 16] = 3.toByte()
        val (clean, changed) = DesktopIndexCleanup.removeSpeckles(src, w, h)
        assertEquals(1, changed)
        assertEquals(11, clean[16 * w + 16].toInt() and 0xFF)

        // Diagonal/corner pixel with 6/9 majority of background (11) around it
        val stair = ByteArray(10 * 10) { 11.toByte() }
        for (y in 0..4) for (x in 0..4) stair[y * 10 + x] = 1.toByte()
        stair[5 * 10 + 5] = 1.toByte() // protruding diagonal corner (only (4,4) + (5,5) are 1 -> 7/9 are 11!)
        val (sm, smChanged) = DesktopIndexCleanup.smoothEdges(stair, 10, 10)
        assertTrue(smChanged >= 1)
        assertEquals(11, sm[5 * 10 + 5].toInt() and 0xFF)
    }

    @Test
    fun areaSelection_detectIsolateAndCutProtected() {
        val w = 16; val h = 16
        val buf = ByteArray(w * h) { 11.toByte() }
        for (y in 2..8) for (x in 2..8) buf[y * w + x] = if (x % 2 == 0) 3.toByte() else 4.toByte()
        val rect = DesktopAreaSelectionEngine.clampRect(2, 2, 9, 9, w, h)!!
        val cols = DesktopAreaSelectionEngine.detectColorsInArea(buf, w, h, rect)
        assertTrue(3 in cols && 4 in cols)

        val isolated = DesktopAreaSelectionEngine.extractAreaCopy(buf, w, h, rect.copy(keepOnlyColorIdx = 3))
        assertEquals(7, isolated.width)
        assertTrue(isolated.opaquePixelCount in 1..48)

        val trans = BooleanArray(w * h)
        val cut = DesktopAreaSelectionEngine.cutAreaToTransparent(buf, trans, w, h, rect, protectedColors = setOf(4))
        assertTrue(cut > 0)
        assertEquals(4, buf[2 * w + 3].toInt() and 0xFF) // protected color untouched
    }

    @Test
    fun contourEngine_growsRingsAndBlocksProtectedColors() {
        val w = 12; val h = 12
        val src = ByteArray(w * h) { 11.toByte() }
        for (y in 4..7) for (x in 4..7) src[y * w + x] = 3.toByte()
        // Protected blue pixel adjacent to top edge
        src[3 * w + 5] = 9.toByte()

        val neighbors = DesktopContourEngine.affectedColors(src, w, h, targetIdx = 3, contourIdx = 1)
        assertTrue(neighbors.any { it.first == 11 })
        assertTrue(neighbors.any { it.first == 9 })

        val r1 = DesktopContourEngine.simulateContour(src, w, h, 3, 1, protectedColors = setOf(9), thickness = 1)
        assertTrue(r1.totalChanged > 0)
        assertEquals(9, r1.indices[3 * w + 5].toInt() and 0xFF) // protected untouched
        assertEquals(1, r1.indices[3 * w + 4].toInt() and 0xFF) // neighbor outlined

        val r2 = DesktopContourEngine.simulateContour(src, w, h, 3, 1, protectedColors = setOf(9), thickness = 2)
        assertTrue(r2.totalChanged > r1.totalChanged)
    }

    @Test
    fun imageImport_quantizeMergeResampleAndToPattern() {
        val w = 16; val h = 16
        val argb = IntArray(w * h) { i -> if (i % w < 8) 0xFFFF0000.toInt() else 0xFF0000FF.toInt() }
        val toned = DesktopImageImportProcessor.applyToneCurve(argb, brightness = 50, shadows = 50)
        assertEquals(argb.size, toned.size)

        val draft = DesktopImageImportProcessor.quantizeRawPixels("test.png", argb, w, h, maxColors = 4, enhance = true, targetWidth = w, targetHeight = h, allowEvo = false)
        assertTrue(draft.slots.size >= 2)
        val merged = DesktopImageImportProcessor.mergeSlots(draft, setOf(0, 1))
        assertEquals(draft.slots.size - 1, merged.slots.size)

        val resampled = DesktopImageImportProcessor.resampleIndicesNearest(ByteArray(4) { it.toByte() }, 2, 2, 4, 4)
        assertEquals(16, resampled.size)

        val (idxBuf, maskBuf) = draft.buildIndexedAndMask()
        val overlay = DesktopImageOverlayObj(1, "ov", 3, srcWidth = w, srcHeight = h, slotMap = draft.slotMap, slots = draft.slots, colorIndices = idxBuf, transparentMask = maskBuf, x = 0f, y = 0f, w = 8f, h = 8f)
        val pat = DesktopImageImportProcessor.overlayToStitchPattern(overlay, "p1", "c_8x8", "TestPat", 8, 8)
        assertEquals(8, pat.width)
        assertEquals(8, pat.height)
    }

    @Test
    fun vectorTracer_extractsHole_tracesAndExportsValidSvg() {
        val w = 24; val h = 24
        val idx = ByteArray(w * h) { 5.toByte() } // white bg
        // Black square with inner white hole
        for (y in 4..19) for (x in 4..19) idx[y * w + x] = 1.toByte()
        for (y in 9..14) for (x in 9..14) idx[y * w + x] = 5.toByte()

        val palette = DesktopPalette.buildMasterPalette(null)
        val draft = DesktopVectorTracerEngine.prepareFromIndexedBuffer(idx, w, h, palette, "ring")
        val bgSlot = DesktopVectorTracerEngine.detectBackgroundSlotId(draft.slotMap, w, h, draft.slots.size)
        assertNotNull(bgSlot)
        val noBg = draft.copy(slots = draft.slots.map { if (it.slotId == bgSlot) it.copy(transparent = true) else it })

        val result = DesktopVectorTracerEngine.trace(noBg, DesktopTraceParams(DesktopTracePreset.LOGO))
        assertEquals(1, result.layers.size)
        assertEquals(2, result.layers[0].subpaths.size) // outer + inner hole!

        val svg = DesktopVectorTracerEngine.exportToSvg(result, palette)
        assertTrue(svg.contains("<svg"))
        assertTrue(svg.contains("fill-rule=\"evenodd\""))

        val raster = DesktopVectorTracerEngine.rasterizeTraceToIndexBuffer(result, w, h, backgroundIdx = 5)
        assertEquals(1, raster[6 * w + 12].toInt() and 0xFF) // inside black ring
        assertEquals(5, raster[12 * w + 12].toInt() and 0xFF) // inside white hole
    }

    @Test
    fun patterns_negativeModulo_andStoreRoundTrip() {
        val pique = DesktopDefaultPatterns.starterPatterns().first { it.id == "starter_pique_4x4" }
        assertEquals(1, pique.sampleColorIndex(-4, -4, 1, 4, false))
        assertEquals(4, pique.sampleColorIndex(-1, 0, 1, 4, false))
        assertNull(pique.sampleColorIndex(2, 0, 1, 4, true))

        val tmp = Files.createTempFile("photon_pat_test", ".properties").toFile()
        try {
            val customCont = DesktopPatternContainer("c_5x5", "5×5", 5, 5, isBuiltIn = false)
            val customPat = DesktopStitchPattern("pat_test_1", "c_5x5", "Muestra", 5, 5, ByteArray(25) { (it % 2).toByte() }, false, null, 3, 5)
            DesktopPatternStore.save(DesktopDefaultPatterns.defaultContainers() + customCont, DesktopDefaultPatterns.starterPatterns() + customPat, tmp)

            val (loadedConts, loadedPats) = DesktopPatternStore.load(tmp)
            assertTrue(loadedConts.any { it.id == "c_5x5" })
            val back = loadedPats.first { it.id == "pat_test_1" }
            assertEquals("Muestra", back.name)
            assertArrayEquals(customPat.cells, back.cells)
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun i18n_translatesCoreTermsAcrossLanguages() {
        assertEquals("File", DesktopI18n.translate("Archivo", DesktopLanguage.EN))
        assertEquals("Fichier", DesktopI18n.translate("Archivo", DesktopLanguage.FR))
        assertEquals("Arquivo", DesktopI18n.translate("Archivo", DesktopLanguage.PT))
        assertEquals("File", DesktopI18n.translate("Archivo", DesktopLanguage.IT))
        assertEquals("Dosya", DesktopI18n.translate("Archivo", DesktopLanguage.TR))
        assertEquals("ملف", DesktopI18n.translate("Archivo", DesktopLanguage.AR))
        assertEquals("فائل", DesktopI18n.translate("Archivo", DesktopLanguage.UR))
        assertEquals("文件", DesktopI18n.translate("Archivo", DesktopLanguage.ZH))
        assertEquals("Archivo", DesktopI18n.translate("Archivo", DesktopLanguage.ES))
    }

    @Test
    fun areaFillAndHugeNonSquarePatternGzipRoundTrip() {
        val w = 10; val h = 10
        val buf = ByteArray(w * h) { 11 }
        buf[3 * w + 3] = 4 // protected
        val rect = DesktopAreaSelectionRect(2, 2, 4, 4, confirmed = true)
        val changed = DesktopAreaSelectionEngine.fillAreaWithColor(buf, null, w, h, rect, bgColorIdx = 9, protectedColors = setOf(4))
        assertEquals(15, changed)
        assertEquals(4, buf[3 * w + 3].toInt() and 0xFF)
        assertEquals(9, buf[2 * w + 2].toInt() and 0xFF)

        // Large non-square pattern (> 65_536 cells -> triggers GZIP binary file storage!)
        val pw = 320; val ph = 640 // 204_800 cells
        val cells = ByteArray(pw * ph) { i -> ((i / pw + i % pw) % 12 + 1).toByte() }
        val ext = DesktopExtractedAreaPixels(pw, ph, ByteArray(0), emptyList(), cells, ByteArray(pw * ph), pw * ph)
        val pat = DesktopAreaSelectionEngine.extractedToStitchPattern(ext, "pat_large_gzip", "c_320x640", "Panel Grande", pw, ph)
        assertEquals(320, pat.width)
        assertEquals(640, pat.height)
        assertNull(pat.transparentMask)

        val tmpDir = Files.createTempDirectory("photon_pat_gz_test").toFile()
        val storeFile = java.io.File(tmpDir, "patterns.properties")
        try {
            val cont = DesktopPatternContainer("c_320x640", "320×640", 320, 640, false)
            DesktopPatternStore.save(DesktopDefaultPatterns.defaultContainers() + cont, DesktopDefaultPatterns.starterPatterns() + pat, storeFile)
            val gzFile = java.io.File(tmpDir, "patterns_bin/pat_large_gzip.cells.gz")
            assertTrue("Expected GZIP file at ${gzFile.path}", gzFile.exists() && gzFile.length() > 0)
            val (_, loadedPats) = DesktopPatternStore.load(storeFile)
            val back = loadedPats.first { it.id == "pat_large_gzip" }
            assertEquals(320, back.width)
            assertEquals(640, back.height)
            assertArrayEquals(pat.cells, back.cells)
            val preview = back.toPreviewBufferedImage(DesktopPalette.buildMasterPalette(null), 1, 4, false, maxDim = 256)
            assertEquals(256, preview.height)
            assertEquals(128, preview.width)
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun desktopCropEngine_removeCoursesAndNeedles_worksAndKeepsMinFloor() {
        val w = 8; val h = 10
        val rows = ByteArray(w * h) { i -> (i / w).toByte() }
        val rY = DesktopCropEngine.removeCoursesOrNeedles(rows, w, h, DesktopKnitRemoveAxis.COURSES_Y, 2, 10, 3, DesktopKnitRemoveMode.CONTIGUOUS_RANGE)
        assertEquals(8, rY.newWidth)
        assertEquals(7, rY.newHeight)
        assertEquals(5, rY.indices[2 * w].toInt() and 0xFF) // row 5 shifted into position 2

        val rDistX = DesktopCropEngine.removeCoursesOrNeedles(rows, w, h, DesktopKnitRemoveAxis.NEEDLES_X, 0, w, 3, DesktopKnitRemoveMode.EVENLY_DISTRIBUTED)
        assertEquals(5, rDistX.newWidth)
        assertEquals(10, rDistX.newHeight)
        assertEquals(3, rDistX.removedCount)

        val rFloor = DesktopCropEngine.removeCoursesOrNeedles(rows, w, h, DesktopKnitRemoveAxis.COURSES_Y, 0, h, 500, DesktopKnitRemoveMode.CONTIGUOUS_RANGE)
        assertEquals(2, rFloor.newHeight)
    }

    @Test
    fun desktopAreaSelection_doubleQuarterColorMirror_exact1440GeometryAndOptions() {
        val w = 1440
        val h = 6
        val red = 3.toByte()
        val yellow = 4.toByte()
        val protectedBlue = 9.toByte()
        val outerGreen = 6.toByte()
        val bg = 11.toByte()

        val src = ByteArray(w * h) { bg }
        // Keep distinct outer pixels to prove non-target colors in Q2/Q3 do NOT erase them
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

        val resBoth = DesktopAreaSelectionEngine.applyDoubleQuarterColorMirror(
            sourceComposite = src,
            baseIdx = src,
            canvasW = w,
            canvasH = h,
            targetColorIdx = 3,
            sides = DesktopDoubleMirrorSides.BOTH,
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
        assertEquals(11, resBoth.indices[4 * w + 359].toInt() and 0xFF) // outside Y range untouched
        assertEquals(11, resBoth.indices[4 * w + 1080].toInt() and 0xFF)

        val resLeft = DesktopAreaSelectionEngine.applyDoubleQuarterColorMirror(
            sourceComposite = src,
            baseIdx = src,
            canvasW = w,
            canvasH = h,
            targetColorIdx = 3,
            sides = DesktopDoubleMirrorSides.LEFT_ONLY,
        )
        assertEquals(3, resLeft.leftMirroredCount)
        assertEquals(0, resLeft.rightMirroredCount)
        assertEquals(3, resLeft.indices[4 * w + 359].toInt() and 0xFF)
        assertEquals(11, resLeft.indices[4 * w + 1080].toInt() and 0xFF)

        val resRight = DesktopAreaSelectionEngine.applyDoubleQuarterColorMirror(
            sourceComposite = src,
            baseIdx = src,
            canvasW = w,
            canvasH = h,
            targetColorIdx = 3,
            sides = DesktopDoubleMirrorSides.RIGHT_ONLY,
            protectedColors = setOf(9),
        )
        assertEquals(0, resRight.leftMirroredCount)
        assertEquals(2, resRight.rightMirroredCount)
        assertEquals(1, resRight.skippedProtectedCount)
        assertEquals(11, resRight.indices[1 * w + 359].toInt() and 0xFF)
        assertEquals(3, resRight.indices[4 * w + 1080].toInt() and 0xFF)

        val resLayer = DesktopAreaSelectionEngine.applyDoubleQuarterColorMirror(
            sourceComposite = src,
            baseIdx = src,
            canvasW = w,
            canvasH = h,
            targetColorIdx = 3,
            sides = DesktopDoubleMirrorSides.BOTH,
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

