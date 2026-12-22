package com.example.engine

/**
 * Limpieza profesional sobre buffers de índices Photon ya cuantizados:
 *
 * - [removeSpeckles]: algoritmo validado en los BMP de producción de Jesús.
 *   Un componente conexo (4-conectividad) de ≤ [MAX_COMPONENT] px cuyo índice
 *   casi no se repite en la vecindad de ±[NEIGHBORHOOD_RADIUS] px (fuera del
 *   propio componente) es una mota ajena: se absorbe al índice dominante de
 *   su frontera. Las texturas densas (canalé, malla, puntillismo) repiten su
 *   índice cientos de veces en la vecindad, así que NO se tocan.
 *
 * - [smoothEdges]: mayoría 3×3 aplicada SOLO a píxeles de borde (con algún
 *   vecino 4-conn de otro índice) y solo cuando la mayoría es fuerte (≥6 de 9):
 *   reduce la escalera de las diagonales, efecto casi-vectorizado, sin erosionar
 *   líneas finas ni detalles interiores.
 */
object IndexCleanup {

    const val MAX_COMPONENT = 48
    const val NEIGHBORHOOD_RADIUS = 30

    /** Mismo índice repetido como máximo en la vecindad para considerar mota aislada. */
    const val MAX_NEIGHBOR_SAME_INDEX = 10

    /**
     * Devuelve (buffer limpio, píxeles corregidos).
     */
    fun removeSpeckles(
        src: ByteArray,
        width: Int,
        height: Int,
        maxComponent: Int = MAX_COMPONENT,
        radius: Int = NEIGHBORHOOD_RADIUS,
        maxNeighborSame: Int = MAX_NEIGHBOR_SAME_INDEX,
    ): Pair<ByteArray, Int> {
        val n = width * height
        if (src.size != n || width < 1 || height < 1) return src to 0
        val out = src.copyOf()
        val labels = IntArray(n) // 0 = sin etiquetar; >0 = id de componente
        var nextLabel = 0
        val stack = IntArray(n)
        val componentPixels = ArrayList<Int>(maxComponent)
        val boundaryHist = IntArray(256)
        var changed = 0

        var i = 0
        while (i < n) {
            if (labels[i] != 0) {
                i++
                continue
            }
            nextLabel++
            val label = nextLabel
            val value = src[i].toInt() and 0xFF
            componentPixels.clear()
            var store = true
            var size = 0
            var sp = 0
            stack[sp++] = i
            labels[i] = label
            var minX = width
            var maxX = -1
            var minY = height
            var maxY = -1
            while (sp > 0) {
                val p = stack[--sp]
                size++
                if (store) {
                    if (componentPixels.size < maxComponent) {
                        componentPixels.add(p)
                    } else {
                        store = false
                    }
                }
                val px = p % width
                val py = p / width
                if (px < minX) minX = px
                if (px > maxX) maxX = px
                if (py < minY) minY = py
                if (py > maxY) maxY = py
                // Vecinos 4-conn
                if (px > 0) {
                    val q = p - 1
                    if (labels[q] == 0 && (src[q].toInt() and 0xFF) == value) {
                        labels[q] = label
                        stack[sp++] = q
                    }
                }
                if (px < width - 1) {
                    val q = p + 1
                    if (labels[q] == 0 && (src[q].toInt() and 0xFF) == value) {
                        labels[q] = label
                        stack[sp++] = q
                    }
                }
                if (py > 0) {
                    val q = p - width
                    if (labels[q] == 0 && (src[q].toInt() and 0xFF) == value) {
                        labels[q] = label
                        stack[sp++] = q
                    }
                }
                if (py < height - 1) {
                    val q = p + width
                    if (labels[q] == 0 && (src[q].toInt() and 0xFF) == value) {
                        labels[q] = label
                        stack[sp++] = q
                    }
                }
            }

            if (size > maxComponent || !store) {
                i++
                continue // componente grande = estructura/textura legítima
            }

            // ¿El índice se repite alrededor? Contar en el bbox expandido,
            // excluyendo los píxeles del propio componente.
            val x0 = maxOf(0, minX - radius)
            val x1 = minOf(width - 1, maxX + radius)
            val y0 = maxOf(0, minY - radius)
            val y1 = minOf(height - 1, maxY + radius)
            var neighborSame = 0
            var y = y0
            while (y <= y1 && neighborSame <= maxNeighborSame) {
                val row = y * width
                var x = x0
                while (x <= x1) {
                    val p = row + x
                    if (labels[p] != label && (src[p].toInt() and 0xFF) == value) {
                        neighborSame++
                        if (neighborSame > maxNeighborSame) break
                    }
                    x++
                }
                y++
            }
            if (neighborSame > maxNeighborSame) {
                i++
                continue // textura: el índice sí se repite en la zona
            }

            // Índice dominante de la frontera (vecinos 4-conn fuera del componente)
            boundaryHist.fill(0)
            for (p in componentPixels) {
                val px = p % width
                val py = p / width
                if (px > 0 && labels[p - 1] != label) boundaryHist[src[p - 1].toInt() and 0xFF]++
                if (px < width - 1 && labels[p + 1] != label) boundaryHist[src[p + 1].toInt() and 0xFF]++
                if (py > 0 && labels[p - width] != label) boundaryHist[src[p - width].toInt() and 0xFF]++
                if (py < height - 1 && labels[p + width] != label) boundaryHist[src[p + width].toInt() and 0xFF]++
            }
            var dominant = -1
            var dominantCount = 0
            for (c in 0 until 256) {
                if (boundaryHist[c] > dominantCount) {
                    dominantCount = boundaryHist[c]
                    dominant = c
                }
            }
            if (dominant >= 0 && dominant != value) {
                for (p in componentPixels) {
                    out[p] = dominant.toByte()
                }
                changed += componentPixels.size
            }
            i++
        }
        return out to changed
    }

    /**
     * Suavizado de bordes: mayoría 3×3 solo en píxeles de borde y solo con
     * mayoría fuerte (≥6/9). Devuelve (buffer, píxeles corregidos).
     */
    fun smoothEdges(src: ByteArray, width: Int, height: Int): Pair<ByteArray, Int> {
        val n = width * height
        if (src.size != n || width < 3 || height < 3) return src to 0
        val out = src.copyOf()
        val hist = IntArray(256)
        val touched = IntArray(9)
        var changed = 0
        for (y in 1 until height - 1) {
            val row = y * width
            for (x in 1 until width - 1) {
                val p = row + x
                val v = src[p].toInt() and 0xFF
                // ¿Es píxel de borde? algún vecino 4-conn distinto
                if ((src[p - 1].toInt() and 0xFF) == v &&
                    (src[p + 1].toInt() and 0xFF) == v &&
                    (src[p - width].toInt() and 0xFF) == v &&
                    (src[p + width].toInt() and 0xFF) == v
                ) {
                    continue
                }
                var t = 0
                for (dy in -1..1) {
                    val nr = p + dy * width
                    for (dx in -1..1) {
                        val nv = src[nr + dx].toInt() and 0xFF
                        hist[nv]++
                        touched[t++] = nv
                    }
                }
                var best = v
                var bestCount = 0
                for (k in 0 until t) {
                    val nv = touched[k]
                    if (hist[nv] > bestCount) {
                        bestCount = hist[nv]
                        best = nv
                    }
                }
                for (k in 0 until t) hist[touched[k]] = 0
                if (best != v && bestCount >= 6) {
                    out[p] = best.toByte()
                    changed++
                }
            }
        }
        return out to changed
    }
}
