package com.example

import com.example.engine.ClashCloseOptions
import com.example.engine.DejagAxis
import com.example.engine.DejagOptions
import com.example.engine.EdgeCleanupEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class EdgeCleanupEngineTest {

    @Test
    fun cleanJaggedEdges_smoothsDiagonalStripeWithoutBreakingOrAntiAliasing() {
        // Simula una raya diagonal gris claro (#11) de ~4 px de ancho sobre fondo negro (#1)
        // con "dientes" irregulares de 1-2 px a izquierda y derecha (caso real de las fotos 1 y 2).
        val w = 48
        val h = 48
        val bg = 1.toByte()
        val fg = 11.toByte()
        val src = ByteArray(w * h) { bg }

        // Perfil esperado suave: xL(y) = 32 - y/2, ancho = 4
        val jitterL = intArrayOf(0, 1, -1, 0, 2, -1, 0, 1, -1, 0)
        val jitterR = intArrayOf(0, -1, 2, 0, -1, 1, 0, -1, 2, 0)
        for (y in 4..43) {
            val baseL = 34 - y / 2
            val baseR = baseL + 3
            val xL = (baseL + jitterL[y % jitterL.size]).coerceIn(1, w - 2)
            val xR = (baseR + jitterR[y % jitterR.size]).coerceIn(xL + 1, w - 2)
            for (x in xL..xR) {
                src[y * w + x] = fg
            }
        }

        val res = EdgeCleanupEngine.cleanJaggedEdges(
            src = src,
            width = w,
            height = h,
            options = DejagOptions(
                targetColorIdx = 11,
                bgColorIdx = 1,
                strength = 2,
                passes = 1,
                axis = DejagAxis.VERTICAL,
                remove1PxTeeth = true,
                preserveThinWidth = true,
            ),
        )

        assertTrue("Debe corregir píxeles dentados", res.changedPixels > 0)
        assertTrue("Debe entregar al menos un punto focal para zoom", res.focusPoints.isNotEmpty())

        // 1. ZERO anti-aliasing: solo índices exactos #1 y #11
        for (b in res.indices) {
            val v = b.toInt() and 0xFF
            assertTrue("Índice inesperado $v (posible anti-aliasing)", v == 1 || v == 11)
        }

        // 2. La raya sigue continua en cada fila y su borde es mucho menos rugoso
        var beforeRoughness = 0
        var afterRoughness = 0
        var prevSrcL = -1
        var prevOutL = -1
        for (y in 5..42) {
            var srcL = -1
            var outL = -1
            var outCount = 0
            for (x in 0 until w) {
                if ((src[y * w + x].toInt() and 0xFF) == 11 && srcL < 0) srcL = x
                if ((res.indices[y * w + x].toInt() and 0xFF) == 11) {
                    if (outL < 0) outL = x
                    outCount++
                }
            }
            assertTrue("La raya no debe romperse en fila $y (quedan $outCount px)", outCount >= 2)
            if (prevSrcL >= 0) beforeRoughness += abs(srcL - prevSrcL)
            if (prevOutL >= 0) afterRoughness += abs(outL - prevOutL)
            prevSrcL = srcL
            prevOutL = outL
        }
        assertTrue(
            "El borde limpiado debe ser más suave que el original (antes=$beforeRoughness, después=$afterRoughness)",
            afterRoughness < beforeRoughness,
        )
    }

    @Test
    fun cleanJaggedEdges_respectsProtectedColorsAndDoesNotMergeParallelStripes() {
        val w = 32
        val h = 32
        val bg = 1.toByte()
        val fg = 11.toByte()
        val amber = 47.toByte()
        val src = ByteArray(w * h) { bg }

        // Dos rayas verticales muy juntas (separadas por solo 1 px de negro) + punto ámbar protegido
        for (y in 4..27) {
            for (x in 6..8) src[y * w + x] = fg
            // diente saliente hacia la derecha en la primera raya
            if (y == 14) src[y * w + 9] = fg
            for (x in 11..13) src[y * w + x] = fg
        }
        src[14 * w + 5] = amber

        val res = EdgeCleanupEngine.cleanJaggedEdges(
            src = src,
            width = w,
            height = h,
            options = DejagOptions(
                targetColorIdx = 11,
                strength = 2,
                protectedColors = setOf(47),
            ),
        )

        // El píxel ámbar protegido NUNCA cambia
        assertEquals(47, res.indices[14 * w + 5].toInt() and 0xFF)
        // El diente en (9, 14) debe haberse quitado
        assertEquals(1, res.indices[14 * w + 9].toInt() and 0xFF)
        // La separación negra entre ambas rayas en columna 10 permanece intacta
        for (y in 4..27) {
            assertEquals("No debe fusionar rayas paralelas en y=$y", 1, res.indices[y * w + 10].toInt() and 0xFF)
        }
    }

    @Test
    fun closeColorClashes_closesOnlyBlueBlocksTouchingCyanUpToYellowDividers() {
        // Simula el caso exacto de Santoni 8S (fotos 5, 6 y 7):
        // - Celda 1 de Azul #9 (x=2..5) separada del Cian #50 por divisor Amarillo #4 -> NO debe cerrarse.
        // - Celda 2 de Azul #9 (x=10..13) separada del Cian #50 (x=16..18) por 2 px de Negro #1 (x=14..15) -> SÍ debe cerrarse a Negro #1!
        val w = 24
        val h = 12
        val black = 1.toByte()
        val yellow = 4.toByte()
        val blue = 9.toByte()
        val cyan = 50.toByte()

        val src = ByteArray(w * h) { black }
        for (y in 2..9) {
            // Divisor amarillo vertical en x=7
            src[y * w + 7] = yellow
            // Cian #50 a la derecha en x=16..18
            for (x in 16..18) src[y * w + x] = cyan
        }
        // Bloque azul intacto (aislado por amarillo)
        for (y in 4..6) {
            for (x in 2..5) src[y * w + x] = blue
        }
        // Bloque azul que choca con cian cruzando 2 px de negro (x=14, 15)
        for (y in 4..6) {
            for (x in 10..13) src[y * w + x] = blue
        }

        val res = EdgeCleanupEngine.closeColorClashes(
            src = src,
            width = w,
            height = h,
            options = ClashCloseOptions(
                targetIdx = 9,
                borderIdx = 50,
                replaceIdx = 1,
                gapPx = 2,
                includeDiag = true,
            ),
        )

        assertEquals("Debe cerrar exactamente 1 bloque", 1, res.regionsAffected)
        assertEquals("El bloque cerrado tiene 3×4 = 12 píxeles", 12, res.changedPixels)
        assertTrue("Debe devolver punto focal del choque", res.focusPoints.isNotEmpty())

        // Bloque 1 sigue azul #9
        for (y in 4..6) {
            for (x in 2..5) {
                assertEquals(9, res.indices[y * w + x].toInt() and 0xFF)
            }
        }
        // Bloque 2 pasó completo a negro #1
        for (y in 4..6) {
            for (x in 10..13) {
                assertEquals(1, res.indices[y * w + x].toInt() and 0xFF)
            }
        }
        // Divisor amarillo y frontera cian intactos
        assertEquals(4, res.indices[5 * w + 7].toInt() and 0xFF)
        assertEquals(50, res.indices[5 * w + 16].toInt() and 0xFF)
    }
}
