package com.example.engine

/**
 * Función de CONTORNO (pedido de Jesús, v6; corregida en v7):
 *
 * Dado un color OBJETIVO, el contorno es el borde de sus regiones dibujado
 * HACIA AFUERA con OTRO color (el COLOR DEL CONTORNO, distinto del objetivo):
 * todo píxel vecino (4-conexión) de una región del color objetivo pasa a ser
 * del color del contorno, creciendo el borde [thickness] píxeles anillo por
 * anillo. El crecimiento avanza desde los píxeles objetivo y desde los ya
 * pintados con el color del contorno en esta pasada (un píxel que YA era del
 * color del contorno deja pasar el crecimiento sin contar como cambio).
 *
 * Los píxeles cuyo color actual está en el conjunto de PROTEGIDOS nunca se
 * sobrescriben (y el crecimiento tampoco los atraviesa). Ni el color objetivo
 * ni el color del contorno pueden protegerse dentro de este cálculo.
 *
 * [simulateContour] sirve igual para el preview del modal y para aplicar:
 * devuelve el buffer resultante y cuántos píxeles cambiaron por cada color
 * original afectado (para listar «los colores que se verán afectados»).
 */
object ContourEngine {

    data class Result(
        val indices: ByteArray,
        /** píxeles cambiados agrupados por índice ORIGINAL afectado (sin objetivo ni contorno). */
        val changedByColor: Map<Int, Int>,
        val totalChanged: Int,
    )

    /**
     * Colores vecinos de las regiones de [targetIdx] con grosor 1 y sin
     * protección: la lista inicial que se muestra al abrir el modal.
     * Devuelve pares (índice, píxeles que se tocarían) ordenados de mayor a menor.
     */
    fun affectedColors(
        src: ByteArray,
        width: Int,
        height: Int,
        targetIdx: Int,
        contourIdx: Int,
    ): List<Pair<Int, Int>> {
        return simulateContour(src, width, height, targetIdx, contourIdx, emptySet(), thickness = 1)
            .changedByColor.entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }
    }

    fun simulateContour(
        src: ByteArray,
        width: Int,
        height: Int,
        targetIdx: Int,
        contourIdx: Int,
        protectedColors: Set<Int>,
        thickness: Int,
    ): Result {
        val n = width * height
        if (src.size != n || width < 1 || height < 1 || thickness < 1) {
            return Result(src.copyOf(), emptyMap(), 0)
        }
        val target = targetIdx and 0xFF
        val contour = contourIdx and 0xFF
        if (contour == target) {
            // El contorno debe pintarse con OTRO color: sin cambio posible.
            return Result(src.copyOf(), emptyMap(), 0)
        }
        val prot = BooleanArray(256)
        for (c in protectedColors) {
            if (c in 0..255 && c != target && c != contour) prot[c] = true
        }
        val out = src.copyOf()
        // Frontera actual: píxeles del color objetivo (originales).
        var frontier = ArrayList<Int>()
        var i = 0
        while (i < n) {
            if ((out[i].toInt() and 0xFF) == target) frontier.add(i)
            i++
        }
        if (frontier.isEmpty()) return Result(out, emptyMap(), 0)

        val changedBy = IntArray(256)
        var total = 0
        // Píxeles ya reclamados en esta pasada (pintados o «puente» del color contorno).
        val claimed = BooleanArray(n)
        var ring = 0
        while (ring < thickness && frontier.isNotEmpty()) {
            val next = ArrayList<Int>()
            for (p in frontier) {
                val px = p % width
                // Izquierda
                if (px > 0) {
                    val q = p - 1
                    val v = out[q].toInt() and 0xFF
                    if (v != target && !prot[v] && !claimed[q]) {
                        claimed[q] = true
                        if (v != contour) {
                            out[q] = contour.toByte()
                            changedBy[src[q].toInt() and 0xFF]++
                            total++
                        }
                        next.add(q)
                    }
                }
                // Derecha
                if (px < width - 1) {
                    val q = p + 1
                    val v = out[q].toInt() and 0xFF
                    if (v != target && !prot[v] && !claimed[q]) {
                        claimed[q] = true
                        if (v != contour) {
                            out[q] = contour.toByte()
                            changedBy[src[q].toInt() and 0xFF]++
                            total++
                        }
                        next.add(q)
                    }
                }
                // Arriba
                if (p >= width) {
                    val q = p - width
                    val v = out[q].toInt() and 0xFF
                    if (v != target && !prot[v] && !claimed[q]) {
                        claimed[q] = true
                        if (v != contour) {
                            out[q] = contour.toByte()
                            changedBy[src[q].toInt() and 0xFF]++
                            total++
                        }
                        next.add(q)
                    }
                }
                // Abajo
                if (p < n - width) {
                    val q = p + width
                    val v = out[q].toInt() and 0xFF
                    if (v != target && !prot[v] && !claimed[q]) {
                        claimed[q] = true
                        if (v != contour) {
                            out[q] = contour.toByte()
                            changedBy[src[q].toInt() and 0xFF]++
                            total++
                        }
                        next.add(q)
                    }
                }
            }
            frontier = next
            ring++
        }
        val map = LinkedHashMap<Int, Int>()
        for (c in 0 until 256) {
            if (changedBy[c] > 0 && c != target && c != contour) map[c] = changedBy[c]
        }
        return Result(out, map, total)
    }
}
