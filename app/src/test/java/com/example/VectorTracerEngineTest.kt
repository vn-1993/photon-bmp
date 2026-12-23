package com.example

import com.example.engine.HardRasterizer
import com.example.engine.PhotonPalette
import com.example.engine.TraceParams
import com.example.engine.TracePreset
import com.example.engine.VectorTracerEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VectorTracerEngineTest {

    @Test
    fun `trace preserves outer contour and inner hole with even-odd zero-AA rasterization`() {
        val w = 60
        val h = 60
        // Fondo blanco (idx 5) con un marco rojo (idx 3) que tiene un hueco interior blanco (idx 5)
        val idx = ByteArray(w * h) { i ->
            val x = i % w
            val y = i / w
            val inOuter = x in 10..49 && y in 10..49
            val inHole = x in 22..37 && y in 22..37
            if (inOuter && !inHole) 3.toByte() else 5.toByte()
        }
        val pal = PhotonPalette.buildMasterPalette(null)
        val draft0 = VectorTracerEngine.prepareFromIndexedBuffer(idx, w, h, pal, "anillo")

        val bgSlot = VectorTracerEngine.detectBackgroundSlotId(draft0.slotMap, w, h, draft0.slots.size)
        assertNotNull("Debe detectar el fondo blanco en el borde", bgSlot)
        assertEquals(5, draft0.slots[bgSlot!!].mappedPhotonIdx)

        // Eliminar fondo para vectorizar solo el anillo rojo
        val draftNoBg = draft0.copy(
            slots = draft0.slots.map { s -> if (s.slotId == bgSlot) s.copy(transparent = true) else s }
        )

        val params = TraceParams(
            preset = TracePreset.LOGO,
            detail = 85,
            smoothing = 25,
            cornerSmoothness = 10,
            removeBackground = true,
        )
        val trace = VectorTracerEngine.trace(draftNoBg, params)

        assertEquals("Debe producir exactamente 1 capa vectorial (Rojo)", 1, trace.layers.size)
        val redLayer = trace.layers[0]
        assertEquals(3, redLayer.photonColorIdx)
        assertEquals("Debe extraer 2 contornos (exterior + hueco interior)", 2, redLayer.subpaths.size)

        // Rasterizar escalado 2x (120x120) con ZERO anti-aliasing
        val outW = 120
        val outH = 120
        val raster = VectorTracerEngine.rasterizeTraceToIndexBuffer(trace, outW, outH, backgroundIdx = 5)

        // Verificar que solo existen los índices exactos 3 y 5 (cero antialiasing)
        for (b in raster) {
            val v = b.toInt() and 0xFF
            assertTrue("Índice inesperado (posible antialiasing): $v", v == 3 || v == 5)
        }
        // Esquina exterior -> blanco (5)
        assertEquals(5, raster[4 * outW + 4].toInt() and 0xFF)
        // Borde del anillo (en 2x: x=30, y=30) -> rojo (3)
        assertEquals(3, raster[30 * outW + 30].toInt() and 0xFF)
        // Centro del hueco (en 2x: x=60, y=60) -> blanco (5), hueco perfectamente respetado!
        assertEquals(5, raster[60 * outW + 60].toInt() and 0xFF)
    }

    @Test
    fun `trace fits cubic bezier curves for circle and exports valid CorelDRAW SVG`() {
        val w = 80
        val h = 80
        val cx = 40f
        val cy = 40f
        val r2 = 24f * 24f
        val idx = ByteArray(w * h) { i ->
            val dx = (i % w) - cx
            val dy = (i / w) - cy
            if (dx * dx + dy * dy <= r2) 9.toByte() else 5.toByte() // Azul rey (9) sobre Blanco (5)
        }
        val pal = PhotonPalette.buildMasterPalette(null)
        val draft0 = VectorTracerEngine.prepareFromIndexedBuffer(idx, w, h, pal, "circulo")
        val bgSlot = VectorTracerEngine.detectBackgroundSlotId(draft0.slotMap, w, h, draft0.slots.size)!!
        val draft = draft0.copy(
            slots = draft0.slots.map { s -> if (s.slotId == bgSlot) s.copy(transparent = true) else s }
        )

        val trace = VectorTracerEngine.trace(
            draft,
            TraceParams(
                preset = TracePreset.LOGO,
                detail = 65,
                smoothing = 65,
                cornerSmoothness = 40,
            ),
        )
        assertEquals(1, trace.layers.size)
        val segs = trace.layers[0].subpaths.flatMap { it.segments }
        assertTrue("El círculo suavizado debe usar curvas Bézier cúbicas", segs.any { it.isCubic })

        val svg = VectorTracerEngine.exportToSvg(trace, pal)
        assertTrue(svg.contains("<svg "))
        assertTrue(svg.contains("fill-rule=\"evenodd\""))
        assertTrue(svg.contains("fill=\"#0000FF\""))
        assertTrue(svg.contains(" C"))
        assertTrue(svg.contains("</svg>"))
    }

    @Test
    fun `vector path object respects protected colors during HardRasterizer bake`() {
        val w = 40
        val h = 40
        val idx = ByteArray(w * h) { i ->
            val x = i % w
            val y = i / w
            if (x in 5..34 && y in 5..34) 3.toByte() else 5.toByte()
        }
        val pal = PhotonPalette.buildMasterPalette(null)
        val draft0 = VectorTracerEngine.prepareFromIndexedBuffer(idx, w, h, pal, "cuadro")
        val bgSlot = VectorTracerEngine.detectBackgroundSlotId(draft0.slotMap, w, h, draft0.slots.size)!!
        val draft = draft0.copy(
            slots = draft0.slots.map { s -> if (s.slotId == bgSlot) s.copy(transparent = true) else s }
        )
        val trace = VectorTracerEngine.trace(draft, TraceParams(preset = TracePreset.LOGO, detail = 90, smoothing = 10))
        val objs = VectorTracerEngine.toVectorPathObjects(trace, startId = 1, originX = 0f, originY = 0f, boxW = 40f, boxH = 40f)
        assertFalse(objs.isEmpty())

        // Lienzo base: mitad izquierda protegida (idx 11), mitad derecha libre (idx 5)
        val base = ByteArray(w * h) { i -> if (i % w < 20) 11.toByte() else 5.toByte() }
        val merged = HardRasterizer.rasterizeAllToIndexBuffer(
            baseIdx = base,
            width = w,
            height = h,
            objects = objs,
            protectedColors = setOf(11),
        )
        // Lado izquierdo protegido intacto
        assertEquals(11, merged[20 * w + 10].toInt() and 0xFF)
        // Lado derecho pintado con el vector rojo (3)
        assertEquals(3, merged[20 * w + 25].toInt() and 0xFF)
    }
}
