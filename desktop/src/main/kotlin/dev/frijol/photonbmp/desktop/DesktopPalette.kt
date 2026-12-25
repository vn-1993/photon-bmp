package dev.frijol.photonbmp.desktop

import java.awt.Color

data class DesktopPhotonColor(
    val idx: Int,
    val r: Int,
    val g: Int,
    val b: Int,
    val hex: String,
    val name: String,
    val isEvo: Boolean = false,
) {
    val awtColor: Color = Color(r, g, b)
    val argb: Int = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}

enum class DesktopPaletteMode { TOP2, EVO }

/**
 * Paleta oficial Photon TOP2 (21 índices exactos de 8 bits) y EVO (57 colores totales)
 * idéntica a la versión Android para máquinas circulares Santoni TOP2 / EVO.
 */
object DesktopPalette {

    val TOP2_COLORS: List<DesktopPhotonColor> = listOf(
        DesktopPhotonColor(1, 1, 1, 1, "#010101", "Negro"),
        DesktopPhotonColor(5, 254, 254, 254, "#FEFEFE", "Blanco"),
        DesktopPhotonColor(11, 200, 200, 200, "#C8C8C8", "Gris claro"),
        DesktopPhotonColor(46, 17, 85, 17, "#115511", "Verde bosque"),
        DesktopPhotonColor(2, 0, 168, 0, "#00A800", "Verde bandera"),
        DesktopPhotonColor(13, 0, 255, 101, "#00FF65", "Verde neón"),
        DesktopPhotonColor(49, 159, 183, 68, "#9FB744", "Verde oliva"),
        DesktopPhotonColor(3, 255, 0, 0, "#FF0000", "Rojo"),
        DesktopPhotonColor(48, 100, 0, 0, "#640000", "Vino oscuro"),
        DesktopPhotonColor(6, 255, 150, 150, "#FF9696", "Salmón corte"),
        DesktopPhotonColor(14, 255, 77, 255, "#FF4DFF", "Magenta"),
        DesktopPhotonColor(4, 243, 255, 14, "#F3FF0E", "Amarillo limón"),
        DesktopPhotonColor(47, 255, 195, 0, "#FFC300", "Ámbar"),
        DesktopPhotonColor(15, 255, 143, 0, "#FF8F00", "Naranja vivo"),
        DesktopPhotonColor(7, 199, 94, 1, "#C75E01", "Café quemado"),
        DesktopPhotonColor(8, 199, 167, 68, "#C7A744", "Ocre / Mostaza"),
        DesktopPhotonColor(9, 0, 0, 255, "#0000FF", "Azul rey"),
        DesktopPhotonColor(50, 0, 204, 255, "#00CCFF", "Celeste / Cian"),
        DesktopPhotonColor(10, 28, 199, 189, "#1CC7BD", "Turquesa"),
        DesktopPhotonColor(12, 179, 27, 199, "#B31BC7", "Morado puño"),
        DesktopPhotonColor(51, 184, 129, 245, "#B881F5", "Lavanda"),
    )

    private val EVO_EXTRA_RAW: List<Pair<String, String>> = listOf(
        "#888888" to "Gris medio",
        "#DDC700" to "Dorado",
        "#BCB818" to "Oliva oro",
        "#FFFFBB" to "Crema",
        "#FFDCB9" to "Durazno claro",
        "#FFC891" to "Durazno",
        "#FEE107" to "Amarillo sol",
        "#9E8B00" to "Mostaza osc.",
        "#7A6200" to "Bronce",
        "#FCA545" to "Naranja suave",
        "#FC8231" to "Mandarina",
        "#FFAAAA" to "Rosa claro",
        "#FF8888" to "Coral",
        "#C10000" to "Rojo carmesí",
        "#920003" to "Guinda",
        "#FFAAFF" to "Rosa chicle",
        "#FF71FF" to "Fucsia",
        "#FFBED7" to "Rosa pastel",
        "#C6E2FF" to "Azul hielo",
        "#84C1FF" to "Azul cielo",
        "#93FFFF" to "Aqua claro",
        "#00B09E" to "Verde agua",
        "#08D5FE" to "Cian vivo",
        "#1981FC" to "Azul eléctrico",
        "#034195" to "Azul marino",
        "#4B7574" to "Pizarra",
        "#D1AFF3" to "Lila suave",
        "#BA85ED" to "Amatista",
        "#A75ADC" to "Violeta",
        "#7F24B4" to "Púrpura",
        "#DFFFBF" to "Menta claro",
        "#A5FF4A" to "Lima",
        "#73E600" to "Verde manzana",
        "#95BE8C" to "Salvia",
        "#69A45C" to "Musgo",
        "#CCF76F" to "Pistache",
    )

    val EVO_EXTRA: List<DesktopPhotonColor> = EVO_EXTRA_RAW.mapIndexed { i, (hex, name) ->
        val idx = if (i < 30) 16 + i else 52 + (i - 30)
        val v = hex.substring(1).toInt(16)
        DesktopPhotonColor(idx, (v shr 16) and 0xFF, (v shr 8) and 0xFF, v and 0xFF, hex, name, isEvo = true)
    }

    val ALL_COLORS: List<DesktopPhotonColor> = TOP2_COLORS + EVO_EXTRA
    private val idxMap: Map<Int, DesktopPhotonColor> = ALL_COLORS.associateBy { it.idx }

    fun colorForIndex(idx: Int): DesktopPhotonColor = idxMap[idx and 0xFF] ?: TOP2_COLORS.first()

    fun buildMasterPalette(customPal: ByteArray? = null): ByteArray {
        val pal = ByteArray(256 * 3)
        if (customPal != null && customPal.size == 768) customPal.copyInto(pal)
        for (c in ALL_COLORS) {
            val o = c.idx * 3
            pal[o] = c.r.toByte()
            pal[o + 1] = c.g.toByte()
            pal[o + 2] = c.b.toByte()
        }
        return pal
    }

    fun nearestPaletteIdx(r: Int, g: Int, b: Int, allowEvo: Boolean = true): Int {
        val list = if (allowEvo) ALL_COLORS else TOP2_COLORS
        var bestIdx = list[0].idx
        var bestDist = Int.MAX_VALUE
        for (i in list.indices) {
            val c = list[i]
            val dr = r - c.r
            val dg = g - c.g
            val db = b - c.b
            val d = dr * dr * 2 + dg * dg * 4 + db * db * 3
            if (d < bestDist) {
                bestDist = d
                bestIdx = c.idx
            }
        }
        return bestIdx
    }
}
