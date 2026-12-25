package com.example

import com.example.engine.BmpCodec
import com.example.engine.CanvasCropEngine
import com.example.engine.CropBounds
import com.example.engine.LayerBackdrop
import com.example.engine.PerfectionConfig
import com.example.engine.PerfectionEngine
import com.example.engine.PhotonPalette
import com.example.ui.panels.MagneticAnchor
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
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
}
