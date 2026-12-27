package com.example

import com.example.engine.BmpCodec
import com.example.engine.CanvasCropEngine
import com.example.engine.CropBounds
import com.example.engine.CurveObj
import com.example.engine.EndpointJoint
import com.example.engine.FreehandObj
import com.example.engine.LayerBackdrop
import com.example.engine.LineObj
import com.example.engine.PathSegment
import com.example.engine.PerfectionConfig
import com.example.engine.PerfectionEngine
import com.example.engine.PhotonPalette
import com.example.engine.RectObj
import com.example.engine.Vec2
import com.example.engine.VectorGeometry
import com.example.engine.VectorPathObj
import com.example.engine.VectorSubpath
import com.example.ui.panels.MagneticAnchor
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class CanvasToolsEngineTest {

    @Test
    fun bmpRle8_compressesSignificantlyAndDecodesLosslessly() {
        val w = 168
        val h = 220
        val pal = PhotonPalette.buildMasterPalette(null)
        val src = ByteArray(w * h) { 11.toByte() }
        // Dibujar bloques sólidos + patrón alternado (caso real calcetín/Santoni)
        for (y in 20..180) {
            for (x in 30..130) {
                src[y * w + x] = when {
                    y % 20 < 4 -> 1.toByte()
                    (x + y) % 12 == 0 -> 50.toByte()
                    else -> 4.toByte()
                }
            }
        }

        val rawOut = ByteArrayOutputStream()
        BmpCodec.writeBmp8Bit(src, w, h, pal, rawOut)
        val rawSize = rawOut.size()

        val rleOut = ByteArrayOutputStream()
        val rleSize = BmpCodec.writeBmp8BitRle8(src, w, h, pal, rleOut)
        val rleBytes = rleOut.toByteArray()

        assertEquals(rleBytes.size, rleSize)
        assertTrue("RLE8 ($rleSize B) debe comprimir significativamente vs BMP crudo ($rawSize B)", rleSize < rawSize / 2)

        val decoded = BmpCodec.tryDecodeNativeBmp(rleBytes)!!
        assertEquals(w, decoded.width)
        assertEquals(h, decoded.height)
        assertTrue(decoded.isNative8Bit)
        assertArrayEquals("RLE8 debe ser 100% sin pérdida al píxel", src, decoded.indices)
    }

    @Test
    fun cropAndAutoTrim_trimsExactBoundsAndAnalyzesRowColors() {
        val w = 40
        val h = 60
        val src = ByteArray(w * h) { 11.toByte() }
        for (y in 10..29) {
            for (x in 8..27) {
                src[y * w + x] = 1.toByte()
            }
        }
        // Fila 15 usa 4 colores distintos (#11, #1, #3, #4)
        src[15 * w + 10] = 3.toByte()
        src[15 * w + 12] = 4.toByte()

        val auto = CanvasCropEngine.detectAutoTrimBounds(src, w, h)
        assertEquals(CropBounds(8, 10, 28, 30), auto)

        val (cropped, _) = CanvasCropEngine.cropIndexBuffer(src, w, h, auto)
        assertEquals(20 * 20, cropped.size)
        assertEquals(3, cropped[(15 - 10) * 20 + (10 - 8)].toInt() and 0xFF)
        assertEquals(4, cropped[(15 - 10) * 20 + (12 - 8)].toInt() and 0xFF)

        val stats = CanvasCropEngine.analyzeCourseColors(src, w, h)
        assertEquals(4, stats.totalUniqueColors)
        assertEquals(4, stats.maxColorsInSingleRow)
        assertEquals(15, stats.busiestRowY)
    }

    @Test
    fun magneticAnchor_snapsCleanlyToAll4SidesAnd4Corners() {
        val w = 400f
        val h = 800f
        assertEquals(MagneticAnchor.TOP_LEFT, MagneticAnchor.snapTo(20f, 30f, w, h))
        assertEquals(MagneticAnchor.TOP_RIGHT, MagneticAnchor.snapTo(380f, 30f, w, h))
        assertEquals(MagneticAnchor.BOTTOM_LEFT, MagneticAnchor.snapTo(20f, 770f, w, h))
        assertEquals(MagneticAnchor.BOTTOM_RIGHT, MagneticAnchor.snapTo(380f, 770f, w, h))
        assertEquals(MagneticAnchor.LEFT, MagneticAnchor.snapTo(20f, 400f, w, h))
        assertEquals(MagneticAnchor.RIGHT, MagneticAnchor.snapTo(380f, 400f, w, h))
        assertEquals(MagneticAnchor.TOP, MagneticAnchor.snapTo(200f, 40f, w, h))
        assertEquals(MagneticAnchor.BOTTOM, MagneticAnchor.snapTo(200f, 760f, w, h))
        assertTrue(MagneticAnchor.BOTTOM_LEFT.isCorner)
        assertTrue(MagneticAnchor.RIGHT.isVerticalSide)
        assertTrue(MagneticAnchor.TOP.isHorizontalSide)

        // Verificar que los 3 arcos del Modo Abanico tienen amplia separación (sin solaparse!)
        val arc1 = MagneticAnchor.computeArcOffsetsDp(MagneticAnchor.BOTTOM_LEFT, 82f, 3)
        val arc2 = MagneticAnchor.computeArcOffsetsDp(MagneticAnchor.BOTTOM_LEFT, 148f, 5)
        val arc3 = MagneticAnchor.computeArcOffsetsDp(MagneticAnchor.BOTTOM_LEFT, 216f, 8)
        for (arc in listOf(arc1, arc2, arc3)) {
            for (i in 0 until arc.size - 1) {
                val dx = arc[i + 1].first - arc[i].first
                val dy = arc[i + 1].second - arc[i].second
                val dist = kotlin.math.hypot(dx.toDouble(), dy.toDouble())
                assertTrue("Arc orbs must be >= 44dp apart, got $dist", dist >= 44.0)
            }
        }
    }

    @Test
    fun perfectionEngine_runsAutomatedCleanupAndSeparatesColorLayers() {
        val w = 40; val h = 40
        val src = ByteArray(w * h) { 11.toByte() }
        // Raya vertical negra con desvío de 1 px en el centro
        for (y in 4..35) {
            val sh = if (y in 14..26) 1 else 0
            for (x in (10 + sh)..(13 + sh)) src[y * w + x] = 1.toByte()
        }
        // Detalle rojo
        for (y in 10..20) for (x in 24..30) src[y * w + x] = 3.toByte()

        val res = PerfectionEngine.runAutomatedPerfection(
            src = src,
            width = w,
            height = h,
            protectedColors = emptySet(),
            config = PerfectionConfig(removeSpeckles = true, dejag = true, straightenHV = true, autoTrim = false),
        )
        assertEquals(w, res.width)
        assertEquals(h, res.height)
        assertTrue(res.totalPixelsChanged >= 0)

        val layers = PerfectionEngine.extractColorLayers(src)
        assertEquals(3, layers.size)
        val hideRed = layers.map { if (it.colorIdx == 3) it.copy(visible = false) else it }
        val pal = PhotonPalette.buildMasterPalette(null)
        val argb = PerfectionEngine.compositeColorLayersToArgb(src, w, h, pal, hideRed, LayerBackdrop.WHITE)
        assertEquals(0xFFFFFFFF.toInt(), argb[12 * w + 26])
    }

    @Test
    fun lineAndCurveEndpoints_snapJoinAndDisconnectSingleJoint() {
        val line1 = LineObj(id = 1, colorIdx = 1, strokeWidth = 2, x1 = 10f, y1 = 10f, x2 = 100f, y2 = 100f)
        val curve2 = CurveObj(id = 2, colorIdx = 3, strokeWidth = 2, x1 = 100f, y1 = 100f, cx = 140f, cy = 60f, x2 = 200f, y2 = 100f)
        val line3 = LineObj(id = 3, colorIdx = 4, strokeWidth = 2, x1 = 200f, y1 = 100f, x2 = 260f, y2 = 140f)
        val all = listOf(line1, curve2, line3)

        val snap = VectorGeometry.findNearestCurveEndpoint(105f, 97f, all, excludeObjId = 99, maxDistImg = 15f)
        assertNotNull(snap)
        assertEquals(100f, snap!!.x, 0.01f)
        assertEquals(100f, snap.y, 0.01f)

        val moved = VectorGeometry.withEndpointCoords(line1, "p2", 120f, 110f)
        assertEquals(Vec2(120f, 110f), VectorGeometry.getEndpointCoords(moved, "p2"))

        val j12 = EndpointJoint(id = 1, objAId = 1, handleA = "p2", objBId = 2, handleB = "p1")
        val j23 = EndpointJoint(id = 2, objAId = 2, handleA = "p2", objBId = 3, handleB = "p1")
        val valid = setOf(1, 2, 3)

        assertEquals(setOf(1, 2, 3), VectorGeometry.findJointConnectedIds(setOf(1), listOf(j12, j23), valid))
        // Disconnecting ONLY j12 leaves 2-3 connected and isolates 1
        assertEquals(setOf(1), VectorGeometry.findJointConnectedIds(setOf(1), listOf(j23), valid))
        assertEquals(setOf(2, 3), VectorGeometry.findJointConnectedIds(setOf(2), listOf(j23), valid))
    }

    @Test
    fun objectGroupingAndGroupTransforms_preserveRelativeLayout() {
        val line = LineObj(id = 1, colorIdx = 1, strokeWidth = 2, groupId = 7, x1 = 0f, y1 = 0f, x2 = 40f, y2 = 0f)
        val vec = VectorPathObj(
            id = 2,
            name = "Logo",
            colorIdx = 3,
            groupId = 7,
            subpaths = listOf(
                VectorSubpath(0f, 0f, listOf(PathSegment(20f, 0f), PathSegment(20f, 20f), PathSegment(0f, 20f)), closed = true)
            ),
            x = 20f,
            y = 10f,
            w = 20f,
            h = 20f,
            origW = 20f,
            origH = 20f,
        )
        val bounds = VectorGeometry.computeCombinedBounds(listOf(line, vec))!!
        assertEquals(0f, bounds.left, 0.01f)
        assertEquals(0f, bounds.top, 0.01f)
        assertEquals(40f, bounds.right, 0.01f)
        assertEquals(30f, bounds.bottom, 0.01f)

        val flipped = VectorGeometry.flipObjectsHorizontalAroundCenter(listOf(line, vec))
        val flippedLine = flipped[0] as LineObj
        val flippedVec = flipped[1] as VectorPathObj
        assertEquals(40f, flippedLine.x1, 0.01f)
        assertEquals(0f, flippedLine.x2, 0.01f)
        assertTrue(flippedVec.flippedX)

        val rotated = VectorGeometry.rotateObjectsAroundCenter(listOf(line, vec), (Math.PI / 2.0).toFloat())
        val rotBounds = VectorGeometry.computeCombinedBounds(rotated)!!
        assertEquals(bounds.centerX, rotBounds.centerX, 1.5f)
        assertEquals(bounds.centerY, rotBounds.centerY, 1.5f)
    }

    @Test
    fun areaSelectionLayerIntersection_detectsIntersectingLayersOnly() {
        val insideLine = LineObj(id = 1, colorIdx = 1, strokeWidth = 2, x1 = 10f, y1 = 10f, x2 = 80f, y2 = 80f)
        val outsideLine = LineObj(id = 2, colorIdx = 1, strokeWidth = 2, x1 = 200f, y1 = 200f, x2 = 250f, y2 = 250f)
        val hiddenCurve = CurveObj(id = 3, colorIdx = 2, strokeWidth = 2, hidden = true, x1 = 20f, y1 = 20f, cx = 50f, cy = 10f, x2 = 60f, y2 = 60f)
        val lockedRect = RectObj(id = 4, colorIdx = 3, strokeWidth = 2, locked = true, x = 20f, y = 20f, w = 30f, h = 30f)
        val vec = VectorPathObj(
            id = 5,
            colorIdx = 4,
            subpaths = listOf(VectorSubpath(0f, 0f, listOf(PathSegment(10f, 0f), PathSegment(10f, 10f)), closed = true)),
            x = 40f,
            y = 40f,
            w = 30f,
            h = 30f,
            origW = 10f,
            origH = 10f,
        )
        val hits = VectorGeometry.findObjectsIntersectingRect(
            objects = listOf(insideLine, outsideLine, hiddenCurve, lockedRect, vec),
            left = 0f,
            top = 0f,
            right = 100f,
            bottom = 100f,
        )
        assertEquals(listOf(1, 5), hits.map { it.id })
    }

    @Test
    fun needlesAndCoursesReadout_computesExactDimensionsForAllShapes() {
        val rect = RectObj(id = 1, colorIdx = 1, strokeWidth = 2, x = 0f, y = 0f, w = 268f, h = 845f)
        assertEquals(268 to 845, VectorGeometry.computeNeedlesAndCourses(rect))

        val diagLine = LineObj(id = 2, colorIdx = 1, strokeWidth = 4, x1 = 10f, y1 = 20f, x2 = 110f, y2 = 220f)
        assertEquals(100 to 200, VectorGeometry.computeNeedlesAndCourses(diagLine))

        val vertLine = LineObj(id = 3, colorIdx = 1, strokeWidth = 6, x1 = 50f, y1 = 0f, x2 = 50f, y2 = 120f)
        assertEquals(6 to 120, VectorGeometry.computeNeedlesAndCourses(vertLine))

        val fh = FreehandObj(
            id = 4,
            colorIdx = 1,
            strokeWidth = 2,
            pts = listOf(Vec2(10f, 10f), Vec2(45f, 30f), Vec2(60f, 90f)),
            x = 10f,
            y = 10f,
            w = 50f,
            h = 80f,
            origCx = 35f,
            origCy = 50f,
            origW = 50f,
            origH = 80f,
        )
        assertEquals(50 to 80, VectorGeometry.computeNeedlesAndCourses(fh))
    }
}
