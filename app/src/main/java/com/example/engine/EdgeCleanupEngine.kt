package com.example.engine

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Modos del estudio nativo de limpieza 1:1 para BMPs de Santoni (ZERO anti-aliasing):
 * - [DEJAG]: Limpia bordes dentados («el dentado») en rayas diagonales y curvas 1:1 sin romper líneas finas.
 * - [STRAIGHTEN_HV]: Endereza rayas y bordes casi horizontales o verticales (elimina desviaciones/escalones
 *   largos de 1–3 px) dejando intactas las diagonales y curvas.
 * - [CLASH]: Auto-cierre de choques 8 Sistemas (port nativo de `runSys8ClashCloser`: cierra bloques conectados
 *   de un color objetivo que chocan con un color de frontera, deteniéndose limpiamente en divisores).
 */
enum class EdgeCleanupMode {
    DEJAG,
    STRAIGHTEN_HV,
    CLASH,
}

enum class DejagAxis {
    BOTH,
    VERTICAL,
    HORIZONTAL,
}

enum class CleanupViewMode {
    AFTER,
    DIFF,
    BEFORE,
}

data class DejagOptions(
    /** Índice de color a suavizar; null = todos los colores de figura (excluye el fondo dominante y protegidos). */
    val targetColorIdx: Int? = null,
    /** Índice de color vecino/fondo permitido para el ajuste; null = cualquier color vecino no protegido. */
    val bgColorIdx: Int? = null,
    /** Intensidad / radio de suavizado de perfil de borde (1..5 -> ventana de 3..11 px). */
    val strength: Int = 2,
    /** Número de pasadas (1..3). */
    val passes: Int = 1,
    /** Ejes de análisis de perfil: Vertical (diagonales empinadas), Horizontal (suaves) o Ambos. */
    val axis: DejagAxis = DejagAxis.BOTH,
    /** Quitar dientes aislados de 1 px y rellenar muescas de 1 px antes del suavizado de perfil. */
    val remove1PxTeeth: Boolean = true,
    /** Protege el ancho mínimo de rayas finas (2–5 px) para que nunca se rompan ni borren. */
    val preserveThinWidth: Boolean = true,
    /** Colores protegidos del estudio: nunca se sobrescriben ni modifican. */
    val protectedColors: Set<Int> = emptySet(),
)

data class StraightenHVOptions(
    /** Índice de color a enderezar; null = todos los colores de figura (excluye el fondo dominante y protegidos). */
    val targetColorIdx: Int? = null,
    /** Índice de color vecino/fondo permitido; null = cualquier color vecino no protegido. */
    val bgColorIdx: Int? = null,
    /** Tolerancia máxima de desviación/escalón (1..4 px) para considerar que un borde es recto H/V. */
    val tolerancePx: Int = 2,
    /** Largo mínimo (px) de un tramo recto para enderezarlo (evita tocar esquinas o escalones de diagonales). */
    val minLineLength: Int = 12,
    /** Ejes a enderezar: Ambos (H + V), solo Verticales (↕) o solo Horizontales (↔). */
    val axis: DejagAxis = DejagAxis.BOTH,
    /** Quitar puntitos/muescas de 1 px antes de medir tramos rectos. */
    val remove1PxTeeth: Boolean = true,
    /** Protege el ancho mínimo de rayas finas (nunca colapsar ni borrar). */
    val preserveThinWidth: Boolean = true,
    /** Colores protegidos del estudio: nunca se sobrescriben ni modifican. */
    val protectedColors: Set<Int> = emptySet(),
)

data class ClashCloseOptions(
    /** Color de los bloques/celdas a cerrar (ej. #9 Azul rey). */
    val targetIdx: Int = 9,
    /** Color de frontera que dispara el cierre al chocar (ej. #50 Celeste / Cian). */
    val borderIdx: Int = 50,
    /** Color por el que se reemplaza el bloque cerrado (ej. #1 Negro). */
    val replaceIdx: Int = 1,
    /** Tolerancia horizontal (0..3 px) si solo hay píxeles de [replaceIdx] antes del choque. */
    val gapPx: Int = 2,
    /** Si true, también detecta contacto diagonal (8-vecindad) con [borderIdx]. */
    val includeDiag: Boolean = true,
    /** Colores protegidos del estudio: si [targetIdx] está protegido, no se modifica. */
    val protectedColors: Set<Int> = emptySet(),
)

data class CleanupResult(
    val indices: ByteArray,
    /** 1 donde el píxel cambió respecto al original, 0 donde quedó igual. */
    val diffMask: ByteArray,
    val changedPixels: Int,
    /** Número de bordes/cadenas limpiadas (DEJAG) o bloques cerrados (CLASH). */
    val regionsAffected: Int,
    /** Coordenadas (x, y) representativas donde ocurrieron cambios para «Zoom al cambio». */
    val focusPoints: List<Pair<Int, Int>>,
)

/**
 * Motor nativo de limpieza 1:1 para archivos BMP 8-bit Photon (Santoni TOP2 / EVO).
 *
 * Opera directamente a resolución nativa (incluso 1440×6360) con índices exactos de paleta
 * (ZERO anti-aliasing, ZERO reescalado) respetando siempre [protectedColors] y máscaras
 * de transparencia.
 */
object EdgeCleanupEngine {

    /**
     * Detecta los colores presentes en el lienzo ordenados por frecuencia (mayor primero).
     */
    fun detectCanvasColors(
        src: ByteArray,
        transparentMask: BooleanArray? = null,
        limit: Int = 24,
    ): List<Pair<Int, Int>> {
        val counts = IntArray(256)
        for (i in src.indices) {
            if (transparentMask != null && i < transparentMask.size && transparentMask[i]) continue
            counts[src[i].toInt() and 0xFF]++
        }
        val list = ArrayList<Pair<Int, Int>>()
        for (c in 0 until 256) {
            if (counts[c] > 0) list.add(c to counts[c])
        }
        list.sortByDescending { it.second }
        return if (list.size > limit) list.subList(0, limit) else list
    }

    /**
     * Limpia bordes dentados («el dentado») en rayas diagonales y figuras a resolución 1:1.
     *
     * Combina:
     * 1. Filtro seguro de dientes y muescas de 1 px que conserva puntas de líneas finas.
     * 2. Suavizado de perfiles de borde por cadenas continuas (`xL(y), xR(y)` y `yT(x), yB(x)`)
     *    con núcleo simétrico sin sesgo (no desplaza diagonales ni redondea esquinas de 90°),
     *    guardia de ancho mínimo y guardia anti-fusión entre rayas paralelas cercanas.
     */
    fun cleanJaggedEdges(
        src: ByteArray,
        width: Int,
        height: Int,
        options: DejagOptions = DejagOptions(),
        transparentMask: BooleanArray? = null,
    ): CleanupResult {
        val n = width * height
        if (src.size != n || width < 3 || height < 3) {
            return CleanupResult(src.copyOf(), ByteArray(max(0, n)), 0, 0, emptyList())
        }

        val prot = BooleanArray(256)
        for (c in options.protectedColors) {
            if (c in 0..255) prot[c] = true
        }

        val targetFilter = options.targetColorIdx?.let { it and 0xFF }
        val bgFilter = options.bgColorIdx?.let { it and 0xFF }
        if (targetFilter != null && prot[targetFilter]) {
            return CleanupResult(src.copyOf(), ByteArray(n), 0, 0, emptyList())
        }
        if (targetFilter != null && bgFilter != null && targetFilter == bgFilter) {
            return CleanupResult(src.copyOf(), ByteArray(n), 0, 0, emptyList())
        }

        // Determinar lista de colores objetivo para el suavizado de perfiles
        val targetColors: IntArray = if (targetFilter != null) {
            intArrayOf(targetFilter)
        } else {
            val present = detectCanvasColors(src, transparentMask, limit = 32)
            if (present.size <= 1) {
                return CleanupResult(src.copyOf(), ByteArray(n), 0, 0, emptyList())
            }
            val dominantBg = bgFilter ?: present.first().first
            present
                .asSequence()
                .map { it.first }
                .filter { it != dominantBg && !prot[it] }
                .toList()
                .toIntArray()
        }

        if (targetColors.isEmpty()) {
            return CleanupResult(src.copyOf(), ByteArray(n), 0, 0, emptyList())
        }

        var cur = src.copyOf()
        val halfW = options.strength.coerceIn(1, 5)
        val passCount = options.passes.coerceIn(1, 3)
        var totalRegions = 0

        repeat(passCount) {
            if (options.remove1PxTeeth) {
                cur = remove1PxTeethAndNotches(
                    src = cur,
                    trans = transparentMask,
                    w = width,
                    h = height,
                    targetFilter = targetFilter,
                    bgFilter = bgFilter,
                    prot = prot,
                )
            }

            if (options.axis == DejagAxis.VERTICAL || options.axis == DejagAxis.BOTH) {
                val (next, regions) = smoothVerticalProfiles(
                    src = cur,
                    trans = transparentMask,
                    w = width,
                    h = height,
                    targets = targetColors,
                    bgFilter = bgFilter,
                    halfW = halfW,
                    preserveThinWidth = options.preserveThinWidth,
                    prot = prot,
                )
                cur = next
                totalRegions += regions
            }

            if (options.axis == DejagAxis.HORIZONTAL || options.axis == DejagAxis.BOTH) {
                val (next, regions) = smoothHorizontalProfiles(
                    src = cur,
                    trans = transparentMask,
                    w = width,
                    h = height,
                    targets = targetColors,
                    bgFilter = bgFilter,
                    halfW = halfW,
                    preserveThinWidth = options.preserveThinWidth,
                    prot = prot,
                )
                cur = next
                totalRegions += regions
            }
        }

        val diffMask = ByteArray(n)
        var changed = 0
        val focusPoints = ArrayList<Pair<Int, Int>>(12)
        for (i in 0 until n) {
            if (cur[i] != src[i]) {
                diffMask[i] = 1
                changed++
                if (focusPoints.size < 12) {
                    val x = i % width
                    val y = i / width
                    if (isFarEnoughFromAll(x, y, focusPoints, minDistSq = 64 * 64)) {
                        focusPoints.add(x to y)
                    }
                }
            }
        }

        return CleanupResult(
            indices = cur,
            diffMask = diffMask,
            changedPixels = changed,
            regionsAffected = max(totalRegions, if (changed > 0) 1 else 0),
            focusPoints = focusPoints,
        )
    }

    /**
     * Endereza bordes y rayas casi verticales u horizontales a resolución nativa 1:1.
     *
     * A diferencia del suavizado local de [cleanJaggedEdges], analiza cada tramo continuo
     * completo con el mismo color vecino (deteniéndose en bordes de otro color o esquinas):
     * si todo el tramo (largo >= [StraightenHVOptions.minLineLength]) oscila dentro de
     * [StraightenHVOptions.tolerancePx] píxeles, lo alinea a su coordenada modal exacta,
     * dejando 100% intactas las diagonales y curvas.
     */
    fun straightenStraightEdges(
        src: ByteArray,
        width: Int,
        height: Int,
        options: StraightenHVOptions = StraightenHVOptions(),
        transparentMask: BooleanArray? = null,
    ): CleanupResult {
        val n = width * height
        if (src.size != n || width < 3 || height < 3) {
            return CleanupResult(src.copyOf(), ByteArray(max(0, n)), 0, 0, emptyList())
        }

        val prot = BooleanArray(256)
        for (c in options.protectedColors) {
            if (c in 0..255) prot[c] = true
        }

        val targetFilter = options.targetColorIdx?.let { it and 0xFF }
        val bgFilter = options.bgColorIdx?.let { it and 0xFF }
        if (targetFilter != null && prot[targetFilter]) {
            return CleanupResult(src.copyOf(), ByteArray(n), 0, 0, emptyList())
        }
        if (targetFilter != null && bgFilter != null && targetFilter == bgFilter) {
            return CleanupResult(src.copyOf(), ByteArray(n), 0, 0, emptyList())
        }

        val targetColors: IntArray = if (targetFilter != null) {
            intArrayOf(targetFilter)
        } else {
            val present = detectCanvasColors(src, transparentMask, limit = 32)
            if (present.size <= 1) {
                return CleanupResult(src.copyOf(), ByteArray(n), 0, 0, emptyList())
            }
            val dominantBg = bgFilter ?: present.first().first
            present
                .asSequence()
                .map { it.first }
                .filter { it != dominantBg && !prot[it] }
                .toList()
                .toIntArray()
        }

        if (targetColors.isEmpty()) {
            return CleanupResult(src.copyOf(), ByteArray(n), 0, 0, emptyList())
        }

        var cur = src.copyOf()
        val tol = options.tolerancePx.coerceIn(1, 5)
        val minLen = options.minLineLength.coerceIn(5, 80)
        var totalRegions = 0

        if (options.remove1PxTeeth) {
            cur = remove1PxTeethAndNotches(
                src = cur,
                trans = transparentMask,
                w = width,
                h = height,
                targetFilter = targetFilter,
                bgFilter = bgFilter,
                prot = prot,
            )
        }

        if (options.axis == DejagAxis.VERTICAL || options.axis == DejagAxis.BOTH) {
            val (next, regions) = smoothVerticalProfiles(
                src = cur,
                trans = transparentMask,
                w = width,
                h = height,
                targets = targetColors,
                bgFilter = bgFilter,
                halfW = tol,
                preserveThinWidth = options.preserveThinWidth,
                prot = prot,
                straightenTol = tol,
                straightenMinLen = minLen,
            )
            cur = next
            totalRegions += regions
        }

        if (options.axis == DejagAxis.HORIZONTAL || options.axis == DejagAxis.BOTH) {
            val (next, regions) = smoothHorizontalProfiles(
                src = cur,
                trans = transparentMask,
                w = width,
                h = height,
                targets = targetColors,
                bgFilter = bgFilter,
                halfW = tol,
                preserveThinWidth = options.preserveThinWidth,
                prot = prot,
                straightenTol = tol,
                straightenMinLen = minLen,
            )
            cur = next
            totalRegions += regions
        }

        val diffMask = ByteArray(n)
        var changed = 0
        val focusPoints = ArrayList<Pair<Int, Int>>(12)
        for (i in 0 until n) {
            if (cur[i] != src[i]) {
                diffMask[i] = 1
                changed++
                if (focusPoints.size < 12) {
                    val x = i % width
                    val y = i / width
                    if (isFarEnoughFromAll(x, y, focusPoints, minDistSq = 64 * 64)) {
                        focusPoints.add(x to y)
                    }
                }
            }
        }

        return CleanupResult(
            indices = cur,
            diffMask = diffMask,
            changedPixels = changed,
            regionsAffected = max(totalRegions, if (changed > 0) 1 else 0),
            focusPoints = focusPoints,
        )
    }

    /**
     * Port nativo exacto de `runSys8ClashCloser` (Auto-Cierre Santoni 8 Sistemas):
     * Encuentra cada componente 4-conectado de [ClashCloseOptions.targetIdx] (ej. #9 Azul rey)
     * que choca horizontalmente (puenteando hasta [ClashCloseOptions.gapPx] píxeles de
     * [ClashCloseOptions.replaceIdx]) o diagonalmente (si [ClashCloseOptions.includeDiag] es true)
     * con [ClashCloseOptions.borderIdx] (ej. #50 Celeste / Cian), y reemplaza el bloque completo
     * por [ClashCloseOptions.replaceIdx] (ej. #1 Negro), deteniéndose limpiamente en divisores.
     */
    fun closeColorClashes(
        src: ByteArray,
        width: Int,
        height: Int,
        options: ClashCloseOptions = ClashCloseOptions(),
        transparentMask: BooleanArray? = null,
    ): CleanupResult {
        val n = width * height
        if (src.size != n || width < 1 || height < 1) {
            return CleanupResult(src.copyOf(), ByteArray(max(0, n)), 0, 0, emptyList())
        }

        val target = options.targetIdx and 0xFF
        val border = options.borderIdx and 0xFF
        val replace = options.replaceIdx and 0xFF
        val gapPx = options.gapPx.coerceIn(0, 6)

        if (target == replace || target == border || target in options.protectedColors) {
            return CleanupResult(src.copyOf(), ByteArray(n), 0, 0, emptyList())
        }

        val out = src.copyOf()
        val diffMask = ByteArray(n)
        val visited = ByteArray(n)
        val queue = IntArray(n)
        var changed = 0
        var blocksClosed = 0
        val focusPoints = ArrayList<Pair<Int, Int>>(12)

        for (start in 0 until n) {
            if (visited[start].toInt() != 0) continue
            if (transparentMask != null && start < transparentMask.size && transparentMask[start]) continue
            if ((src[start].toInt() and 0xFF) != target) continue

            // BFS sobre el componente 4-conectado de target
            var head = 0
            var tail = 0
            queue[tail++] = start
            visited[start] = 1
            var touchesBorder = false

            while (head < tail) {
                val cur = queue[head++]
                val cx = cur % width
                val cy = cur / width
                val rowOff = cy * width

                // 1. Choque horizontal (puenteando hasta gapPx de replaceIdx / negro)
                if (!touchesBorder) {
                    var dir = -1
                    while (dir <= 1 && !touchesBorder) {
                        var step = 1
                        while (step <= gapPx + 1) {
                            val nx = cx + dir * step
                            if (nx < 0 || nx >= width) break
                            val noff = rowOff + nx
                            if (transparentMask != null && noff < transparentMask.size && transparentMask[noff]) break
                            val nc = src[noff].toInt() and 0xFF
                            if (nc == border) {
                                touchesBorder = true
                                break
                            }
                            if (nc == replace && step <= gapPx) {
                                step++
                                continue
                            }
                            // Topó con otro color (p. ej. línea divisoria amarilla) -> detener
                            break
                        }
                        dir += 2
                    }
                }

                // 2. Choque vertical / diagonal (8-vecindad) si está activado
                if (!touchesBorder && options.includeDiag) {
                    val y0 = max(0, cy - 1)
                    val y1 = min(height - 1, cy + 1)
                    val x0 = max(0, cx - 1)
                    val x1 = min(width - 1, cx + 1)
                    var ny = y0
                    while (ny <= y1 && !touchesBorder) {
                        val nRow = ny * width
                        var nx = x0
                        while (nx <= x1) {
                            val noff = nRow + nx
                            if ((transparentMask == null || noff >= transparentMask.size || !transparentMask[noff]) &&
                                (src[noff].toInt() and 0xFF) == border
                            ) {
                                touchesBorder = true
                                break
                            }
                            nx++
                        }
                        ny++
                    }
                }

                // Expandir componente 4-conectado de target
                if (cx > 0) {
                    val q = cur - 1
                    if (visited[q].toInt() == 0 &&
                        (transparentMask == null || q >= transparentMask.size || !transparentMask[q]) &&
                        (src[q].toInt() and 0xFF) == target
                    ) {
                        visited[q] = 1
                        queue[tail++] = q
                    }
                }
                if (cx < width - 1) {
                    val q = cur + 1
                    if (visited[q].toInt() == 0 &&
                        (transparentMask == null || q >= transparentMask.size || !transparentMask[q]) &&
                        (src[q].toInt() and 0xFF) == target
                    ) {
                        visited[q] = 1
                        queue[tail++] = q
                    }
                }
                if (cy > 0) {
                    val q = cur - width
                    if (visited[q].toInt() == 0 &&
                        (transparentMask == null || q >= transparentMask.size || !transparentMask[q]) &&
                        (src[q].toInt() and 0xFF) == target
                    ) {
                        visited[q] = 1
                        queue[tail++] = q
                    }
                }
                if (cy < height - 1) {
                    val q = cur + width
                    if (visited[q].toInt() == 0 &&
                        (transparentMask == null || q >= transparentMask.size || !transparentMask[q]) &&
                        (src[q].toInt() and 0xFF) == target
                    ) {
                        visited[q] = 1
                        queue[tail++] = q
                    }
                }
            }

            if (touchesBorder) {
                blocksClosed++
                val fx = queue[0] % width
                val fy = queue[0] / width
                if (focusPoints.size < 12 && isFarEnoughFromAll(fx, fy, focusPoints, minDistSq = 48 * 48)) {
                    focusPoints.add(fx to fy)
                }
                val replByte = replace.toByte()
                for (i in 0 until tail) {
                    val p = queue[i]
                    if ((out[p].toInt() and 0xFF) != replace) {
                        out[p] = replByte
                        diffMask[p] = 1
                        changed++
                    }
                }
            }
        }

        return CleanupResult(
            indices = out,
            diffMask = diffMask,
            changedPixels = changed,
            regionsAffected = blocksClosed,
            focusPoints = focusPoints,
        )
    }

    /**
     * Renderiza la vista previa para el modal:
     * - Con [zoomToFocus] activo y un [focusPoint] válido, recorta una ventana nítida de píxeles
     *   nativos ampliada por bloques enteros (sin borrosidad) para inspeccionar dientes o choques.
     * - En vista completa, escala de forma eficiente manteniendo visibles los píxeles en [CleanupViewMode.DIFF].
     */
    fun renderCleanupPreview(
        beforeIdx: ByteArray,
        afterIdx: ByteArray,
        diffMask: ByteArray,
        width: Int,
        height: Int,
        palette: ByteArray,
        transparentMask: BooleanArray? = null,
        viewMode: CleanupViewMode = CleanupViewMode.AFTER,
        zoomToFocus: Boolean = true,
        focusPoint: Pair<Int, Int>? = null,
    ): Bitmap {
        val useCrop = zoomToFocus && focusPoint != null && (width > 120 || height > 120)
        val x0: Int
        val y0: Int
        val cw: Int
        val ch: Int
        if (useCrop && focusPoint != null) {
            cw = min(width, 104)
            ch = min(height, 84)
            x0 = (focusPoint.first - cw / 2).coerceIn(0, max(0, width - cw))
            y0 = (focusPoint.second - ch / 2).coerceIn(0, max(0, height - ch))
        } else {
            x0 = 0
            y0 = 0
            cw = width
            ch = height
        }

        val srcArr = if (viewMode == CleanupViewMode.BEFORE) beforeIdx else afterIdx

        if (useCrop) {
            // Ampliar cada píxel nativo a un bloque exacto 4×4 (cero borrosidad)
            val block = 4
            val pw = max(1, cw * block)
            val ph = max(1, ch * block)
            val pixels = IntArray(pw * ph)
            for (cy in 0 until ch) {
                val sy = y0 + cy
                val srcRow = sy * width
                for (cx in 0 until cw) {
                    val sx = x0 + cx
                    val off = srcRow + sx
                    val argb = pixelPreviewArgb(srcArr, diffMask, transparentMask, palette, off, viewMode)
                    val baseY = cy * block
                    val baseX = cx * block
                    for (by in 0 until block) {
                        val dstRow = (baseY + by) * pw + baseX
                        for (bx in 0 until block) {
                            pixels[dstRow + bx] = argb
                        }
                    }
                }
            }
            return Bitmap.createBitmap(pixels, pw, ph, Bitmap.Config.ARGB_8888)
        }

        // Vista completa: reducir con paso entero para respuesta instantánea en 1440×6360
        val maxPrev = 560
        val stride = max(1, (max(cw, ch) + maxPrev - 1) / maxPrev)
        val pw = max(1, cw / stride)
        val ph = max(1, ch / stride)
        val pixels = IntArray(pw * ph)

        for (py in 0 until ph) {
            val sy = y0 + py * stride
            val dstRow = py * pw
            for (px in 0 until pw) {
                val sx = x0 + px * stride
                val off = sy * width + sx
                if (viewMode == CleanupViewMode.DIFF && stride > 1) {
                    var anyChanged = false
                    val yEnd = min(height, sy + stride)
                    val xEnd = min(width, sx + stride)
                    var yy = sy
                    while (yy < yEnd && !anyChanged) {
                        val rOff = yy * width
                        var xx = sx
                        while (xx < xEnd) {
                            if (diffMask[rOff + xx].toInt() != 0) {
                                anyChanged = true
                                break
                            }
                            xx++
                        }
                        yy++
                    }
                    pixels[dstRow + px] = if (anyChanged) {
                        0xFFFF00C8.toInt()
                    } else {
                        pixelPreviewArgb(srcArr, diffMask, transparentMask, palette, off, CleanupViewMode.AFTER)
                    }
                } else {
                    pixels[dstRow + px] = pixelPreviewArgb(srcArr, diffMask, transparentMask, palette, off, viewMode)
                }
            }
        }
        return Bitmap.createBitmap(pixels, pw, ph, Bitmap.Config.ARGB_8888)
    }

    private fun pixelPreviewArgb(
        srcArr: ByteArray,
        diffMask: ByteArray,
        transparentMask: BooleanArray?,
        palette: ByteArray,
        off: Int,
        viewMode: CleanupViewMode,
    ): Int {
        if (viewMode == CleanupViewMode.DIFF && off < diffMask.size && diffMask[off].toInt() != 0) {
            return 0xFFFF00C8.toInt() // Magenta brillante para resaltar cada píxel corregido
        }
        if (transparentMask != null && off < transparentMask.size && transparentMask[off]) {
            return 0x00000000
        }
        val ci = (srcArr[off].toInt() and 0xFF) * 3
        if (ci + 2 >= palette.size) return 0xFF000000.toInt()
        val r = palette[ci].toInt() and 0xFF
        val g = palette[ci + 1].toInt() and 0xFF
        val b = palette[ci + 2].toInt() and 0xFF
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    // =========================================================================
    // INTERNO — ETAPA 1: FILTRO SEGURO DE DIENTES Y MUESCAS DE 1 PX
    // =========================================================================

    private fun remove1PxTeethAndNotches(
        src: ByteArray,
        trans: BooleanArray?,
        w: Int,
        h: Int,
        targetFilter: Int?,
        bgFilter: Int?,
        prot: BooleanArray,
    ): ByteArray {
        val out = src.copyOf()
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val p = row + x
                if (trans != null && p < trans.size && trans[p]) continue
                val c = src[p].toInt() and 0xFF
                if (prot[c]) continue

                val pN = p - w
                val pS = p + w
                val pW = p - 1
                val pE = p + 1
                if (trans != null && (trans[pN] || trans[pS] || trans[pW] || trans[pE])) continue

                val nC = src[pN].toInt() and 0xFF
                val sC = src[pS].toInt() and 0xFF
                val wC = src[pW].toInt() and 0xFF
                val eC = src[pE].toInt() and 0xFF

                // 1) Diente saliente de 1 px (3 vecinos ortogonales del mismo bg, 1 opuesto de color c)
                if (targetFilter == null || c == targetFilter) {
                    var replacedTooth = false
                    // Saliendo hacia Norte (opuesto = Sur)
                    if (sC == c && nC == wC && wC == eC && nC != c && !prot[nC] && (bgFilter == null || nC == bgFilter)) {
                        if (y + 1 < h && ((src[pS - 1].toInt() and 0xFF) == c || (src[pS + 1].toInt() and 0xFF) == c)) {
                            out[p] = nC.toByte()
                            replacedTooth = true
                        }
                    }
                    // Saliendo hacia Sur (opuesto = Norte)
                    if (!replacedTooth && nC == c && sC == wC && wC == eC && sC != c && !prot[sC] && (bgFilter == null || sC == bgFilter)) {
                        if (y - 1 >= 0 && ((src[pN - 1].toInt() and 0xFF) == c || (src[pN + 1].toInt() and 0xFF) == c)) {
                            out[p] = sC.toByte()
                            replacedTooth = true
                        }
                    }
                    // Saliendo hacia Oeste (opuesto = Este)
                    if (!replacedTooth && eC == c && wC == nC && nC == sC && wC != c && !prot[wC] && (bgFilter == null || wC == bgFilter)) {
                        if (x + 1 < w && ((src[pE - w].toInt() and 0xFF) == c || (src[pE + w].toInt() and 0xFF) == c)) {
                            out[p] = wC.toByte()
                            replacedTooth = true
                        }
                    }
                    // Saliendo hacia Este (opuesto = Oeste)
                    if (!replacedTooth && wC == c && eC == nC && nC == sC && eC != c && !prot[eC] && (bgFilter == null || eC == bgFilter)) {
                        if (x - 1 >= 0 && ((src[pW - w].toInt() and 0xFF) == c || (src[pW + w].toInt() and 0xFF) == c)) {
                            out[p] = eC.toByte()
                            replacedTooth = true
                        }
                    }
                    if (replacedTooth) continue
                }

                // 2) Muesca entrante de 1 px (al menos 3 vecinos ortogonales del mismo fg != c)
                if (bgFilter == null || c == bgFilter) {
                    val candidateFg = majority3Of4(nC, sC, wC, eC)
                    if (candidateFg >= 0 && candidateFg != c && !prot[candidateFg] && (targetFilter == null || candidateFg == targetFilter)) {
                        out[p] = candidateFg.toByte()
                    }
                }
            }
        }
        return out
    }

    private fun majority3Of4(a: Int, b: Int, c: Int, d: Int): Int {
        if (a == b && (a == c || a == d)) return a
        if (c == d && (c == a || c == b)) return c
        return -1
    }

    // =========================================================================
    // INTERNO — ETAPA 2: SUAVIZADO DE PERFILES DE BORDE (VERTICAL Y HORIZONTAL)
    // =========================================================================

    private class RunChain(val startPos: Int) {
        val starts = IntArrayList()
        val ends = IntArrayList()
        val negBg = IntArrayList()
        val posBg = IntArrayList()
        val negMovable = BoolArrayList()
        val posMovable = BoolArrayList()

        val size: Int get() = starts.size

        fun add(s: Int, e: Int, lBg: Int, rBg: Int, lMov: Boolean, rMov: Boolean) {
            starts.add(s)
            ends.add(e)
            negBg.add(lBg)
            posBg.add(rBg)
            negMovable.add(lMov)
            posMovable.add(rMov)
        }
    }

    private fun smoothVerticalProfiles(
        src: ByteArray,
        trans: BooleanArray?,
        w: Int,
        h: Int,
        targets: IntArray,
        bgFilter: Int?,
        halfW: Int,
        preserveThinWidth: Boolean,
        prot: BooleanArray,
        straightenTol: Int? = null,
        straightenMinLen: Int = 10,
    ): Pair<ByteArray, Int> {
        val out = src.copyOf()
        var regionsSmoothed = 0

        for (target in targets) {
            if (prot[target]) continue
            var prevChains = ArrayList<RunChain>()
            var prevStarts = IntArray(0)
            var prevEnds = IntArray(0)

            val rowStarts = IntArrayList()
            val rowEnds = IntArrayList()

            for (y in 0 until h) {
                rowStarts.clear()
                rowEnds.clear()
                val rowOff = y * w
                var x = 0
                while (x < w) {
                    val off = rowOff + x
                    if ((trans == null || off >= trans.size || !trans[off]) && (src[off].toInt() and 0xFF) == target) {
                        val xL = x
                        x++
                        while (x < w) {
                            val o2 = rowOff + x
                            if ((trans != null && o2 < trans.size && trans[o2]) || (src[o2].toInt() and 0xFF) != target) break
                            x++
                        }
                        rowStarts.add(xL)
                        rowEnds.add(x - 1)
                    } else {
                        x++
                    }
                }

                val curCount = rowStarts.size
                val prevCount = prevChains.size

                if (prevCount == 0 && curCount == 0) continue

                val prevMatchCount = IntArray(prevCount)
                val prevMatchIdx = IntArray(prevCount) { -1 }
                val curMatchCount = IntArray(curCount)
                val curMatchIdx = IntArray(curCount) { -1 }

                // Emparejamiento 8-conectado de corridas en O(prevCount + curCount)
                var jStart = 0
                for (i in 0 until prevCount) {
                    val pL = prevStarts[i]
                    val pR = prevEnds[i]
                    while (jStart < curCount && rowEnds[jStart] < pL - 1) jStart++
                    var j = jStart
                    while (j < curCount && rowStarts[j] <= pR + 1) {
                        prevMatchCount[i]++
                        prevMatchIdx[i] = j
                        curMatchCount[j]++
                        curMatchIdx[j] = i
                        j++
                    }
                }

                // Cerrar cadenas que no tienen continuación única 1-a-1
                for (i in 0 until prevCount) {
                    val j = prevMatchIdx[i]
                    val uniqueLink = prevMatchCount[i] == 1 && j >= 0 && curMatchCount[j] == 1
                    if (!uniqueLink) {
                        if (flushVerticalChain(prevChains[i], src, out, trans, w, target, bgFilter, halfW, preserveThinWidth, prot, straightenTol, straightenMinLen)) {
                            regionsSmoothed++
                        }
                    }
                }

                // Construir cadenas activas para la fila y
                val nextChains = ArrayList<RunChain>(curCount)
                val nextStarts = IntArray(curCount)
                val nextEnds = IntArray(curCount)

                for (j in 0 until curCount) {
                    val xL = rowStarts[j]
                    val xR = rowEnds[j]
                    nextStarts[j] = xL
                    nextEnds[j] = xR

                    val lBg = if (xL > 0 && (trans == null || !trans[rowOff + xL - 1])) src[rowOff + xL - 1].toInt() and 0xFF else -1
                    val rBg = if (xR < w - 1 && (trans == null || !trans[rowOff + xR + 1])) src[rowOff + xR + 1].toInt() and 0xFF else -1
                    val lMov = lBg >= 0 && !prot[lBg] && (bgFilter == null || lBg == bgFilter)
                    val rMov = rBg >= 0 && !prot[rBg] && (bgFilter == null || rBg == bgFilter)

                    val i = curMatchIdx[j]
                    val uniqueLink = curMatchCount[j] == 1 && i >= 0 && prevMatchCount[i] == 1
                    val chain = if (uniqueLink) prevChains[i] else RunChain(y)
                    chain.add(xL, xR, lBg, rBg, lMov, rMov)
                    nextChains.add(chain)
                }

                prevChains = nextChains
                prevStarts = nextStarts
                prevEnds = nextEnds
            }

            // Cerrar cadenas restantes al final de la imagen
            for (chain in prevChains) {
                if (flushVerticalChain(chain, src, out, trans, w, target, bgFilter, halfW, preserveThinWidth, prot, straightenTol, straightenMinLen)) {
                    regionsSmoothed++
                }
            }
        }

        return out to regionsSmoothed
    }

    private fun flushVerticalChain(
        chain: RunChain,
        src: ByteArray,
        out: ByteArray,
        trans: BooleanArray?,
        w: Int,
        target: Int,
        bgFilter: Int?,
        halfW: Int,
        preserveThinWidth: Boolean,
        prot: BooleanArray,
        straightenTol: Int? = null,
        straightenMinLen: Int = 10,
    ): Boolean {
        val len = chain.size
        if (len < 3) return false

        val newXL = if (straightenTol != null) {
            straightenEdgeSequence(chain.starts, chain.negBg, chain.negMovable, len, straightenTol, straightenMinLen)
        } else {
            smoothEdgeSequence(chain.starts, chain.negMovable, len, halfW)
        }
        val newXR = if (straightenTol != null) {
            straightenEdgeSequence(chain.ends, chain.posBg, chain.posMovable, len, straightenTol, straightenMinLen)
        } else {
            smoothEdgeSequence(chain.ends, chain.posMovable, len, halfW)
        }

        var anyChange = false
        val targetByte = target.toByte()

        for (k in 0 until len) {
            val oldL = chain.starts[k]
            val oldR = chain.ends[k]
            var nL = newXL[k].coerceIn(0, w - 1)
            var nR = newXR[k].coerceIn(0, w - 1)

            // Preservar ancho mínimo de rayas delgadas (nunca colapsar ni romper)
            val origW = oldR - oldL + 1
            val minW = if (preserveThinWidth) min(origW, 2) else 1
            if (nR - nL + 1 < minW) {
                val mid = (nL + nR) / 2
                nL = (mid - (minW - 1) / 2).coerceIn(0, w - minW)
                nR = nL + minW - 1
            }

            if (nL == oldL && nR == oldR) continue

            val y = chain.startPos + k
            val rowOff = y * w

            // Borde izquierdo
            if (nL > oldL && chain.negMovable[k]) {
                val bgByte = chain.negBg[k].toByte()
                for (x in oldL until min(nL, oldR + 1)) {
                    val off = rowOff + x
                    if ((trans == null || off >= trans.size || !trans[off]) && (out[off].toInt() and 0xFF) == target) {
                        out[off] = bgByte
                        anyChange = true
                    }
                }
            } else if (nL < oldL && chain.negMovable[k]) {
                var x = oldL - 1
                while (x >= nL) {
                    val off = rowOff + x
                    if (trans != null && off < trans.size && trans[off]) break
                    val sc = src[off].toInt() and 0xFF
                    if (sc == target || prot[sc] || (bgFilter != null && sc != bgFilter)) break
                    // Guardia anti-fusión: dejar al menos 1 px de separación con otra raya del mismo color
                    if (x > 0 && ((src[off - 1].toInt() and 0xFF) == target || (out[off - 1].toInt() and 0xFF) == target)) break
                    out[off] = targetByte
                    anyChange = true
                    x--
                }
            }

            // Borde derecho
            if (nR < oldR && chain.posMovable[k]) {
                val bgByte = chain.posBg[k].toByte()
                for (x in max(oldL, nR + 1)..oldR) {
                    val off = rowOff + x
                    if ((trans == null || off >= trans.size || !trans[off]) && (out[off].toInt() and 0xFF) == target) {
                        out[off] = bgByte
                        anyChange = true
                    }
                }
            } else if (nR > oldR && chain.posMovable[k]) {
                var x = oldR + 1
                while (x <= nR) {
                    val off = rowOff + x
                    if (trans != null && off < trans.size && trans[off]) break
                    val sc = src[off].toInt() and 0xFF
                    if (sc == target || prot[sc] || (bgFilter != null && sc != bgFilter)) break
                    // Guardia anti-fusión: dejar al menos 1 px de separación con otra raya del mismo color
                    if (x < w - 1 && ((src[off + 1].toInt() and 0xFF) == target || (out[off + 1].toInt() and 0xFF) == target)) break
                    out[off] = targetByte
                    anyChange = true
                    x++
                }
            }
        }
        return anyChange
    }

    private fun smoothHorizontalProfiles(
        src: ByteArray,
        trans: BooleanArray?,
        w: Int,
        h: Int,
        targets: IntArray,
        bgFilter: Int?,
        halfW: Int,
        preserveThinWidth: Boolean,
        prot: BooleanArray,
        straightenTol: Int? = null,
        straightenMinLen: Int = 10,
    ): Pair<ByteArray, Int> {
        val out = src.copyOf()
        var regionsSmoothed = 0

        for (target in targets) {
            if (prot[target]) continue
            var prevChains = ArrayList<RunChain>()
            var prevStarts = IntArray(0)
            var prevEnds = IntArray(0)

            val colStarts = IntArrayList()
            val colEnds = IntArrayList()

            for (x in 0 until w) {
                colStarts.clear()
                colEnds.clear()
                var y = 0
                while (y < h) {
                    val off = y * w + x
                    if ((trans == null || off >= trans.size || !trans[off]) && (src[off].toInt() and 0xFF) == target) {
                        val yT = y
                        y++
                        while (y < h) {
                            val o2 = y * w + x
                            if ((trans != null && o2 < trans.size && trans[o2]) || (src[o2].toInt() and 0xFF) != target) break
                            y++
                        }
                        colStarts.add(yT)
                        colEnds.add(y - 1)
                    } else {
                        y++
                    }
                }

                val curCount = colStarts.size
                val prevCount = prevChains.size
                if (prevCount == 0 && curCount == 0) continue

                val prevMatchCount = IntArray(prevCount)
                val prevMatchIdx = IntArray(prevCount) { -1 }
                val curMatchCount = IntArray(curCount)
                val curMatchIdx = IntArray(curCount) { -1 }

                var jStart = 0
                for (i in 0 until prevCount) {
                    val pT = prevStarts[i]
                    val pB = prevEnds[i]
                    while (jStart < curCount && colEnds[jStart] < pT - 1) jStart++
                    var j = jStart
                    while (j < curCount && colStarts[j] <= pB + 1) {
                        prevMatchCount[i]++
                        prevMatchIdx[i] = j
                        curMatchCount[j]++
                        curMatchIdx[j] = i
                        j++
                    }
                }

                for (i in 0 until prevCount) {
                    val j = prevMatchIdx[i]
                    val uniqueLink = prevMatchCount[i] == 1 && j >= 0 && curMatchCount[j] == 1
                    if (!uniqueLink) {
                        if (flushHorizontalChain(prevChains[i], src, out, trans, w, h, target, bgFilter, halfW, preserveThinWidth, prot, straightenTol, straightenMinLen)) {
                            regionsSmoothed++
                        }
                    }
                }

                val nextChains = ArrayList<RunChain>(curCount)
                val nextStarts = IntArray(curCount)
                val nextEnds = IntArray(curCount)

                for (j in 0 until curCount) {
                    val yT = colStarts[j]
                    val yB = colEnds[j]
                    nextStarts[j] = yT
                    nextEnds[j] = yB

                    val tOff = (yT - 1) * w + x
                    val bOff = (yB + 1) * w + x
                    val tBg = if (yT > 0 && (trans == null || !trans[tOff])) src[tOff].toInt() and 0xFF else -1
                    val bBg = if (yB < h - 1 && (trans == null || !trans[bOff])) src[bOff].toInt() and 0xFF else -1
                    val tMov = tBg >= 0 && !prot[tBg] && (bgFilter == null || tBg == bgFilter)
                    val bMov = bBg >= 0 && !prot[bBg] && (bgFilter == null || bBg == bgFilter)

                    val i = curMatchIdx[j]
                    val uniqueLink = curMatchCount[j] == 1 && i >= 0 && prevMatchCount[i] == 1
                    val chain = if (uniqueLink) prevChains[i] else RunChain(x)
                    chain.add(yT, yB, tBg, bBg, tMov, bMov)
                    nextChains.add(chain)
                }

                prevChains = nextChains
                prevStarts = nextStarts
                prevEnds = nextEnds
            }

            for (chain in prevChains) {
                if (flushHorizontalChain(chain, src, out, trans, w, h, target, bgFilter, halfW, preserveThinWidth, prot, straightenTol, straightenMinLen)) {
                    regionsSmoothed++
                }
            }
        }

        return out to regionsSmoothed
    }

    private fun flushHorizontalChain(
        chain: RunChain,
        src: ByteArray,
        out: ByteArray,
        trans: BooleanArray?,
        w: Int,
        h: Int,
        target: Int,
        bgFilter: Int?,
        halfW: Int,
        preserveThinWidth: Boolean,
        prot: BooleanArray,
        straightenTol: Int? = null,
        straightenMinLen: Int = 10,
    ): Boolean {
        val len = chain.size
        if (len < 3) return false

        val newYT = if (straightenTol != null) {
            straightenEdgeSequence(chain.starts, chain.negBg, chain.negMovable, len, straightenTol, straightenMinLen)
        } else {
            smoothEdgeSequence(chain.starts, chain.negMovable, len, halfW)
        }
        val newYB = if (straightenTol != null) {
            straightenEdgeSequence(chain.ends, chain.posBg, chain.posMovable, len, straightenTol, straightenMinLen)
        } else {
            smoothEdgeSequence(chain.ends, chain.posMovable, len, halfW)
        }

        var anyChange = false
        val targetByte = target.toByte()

        for (k in 0 until len) {
            val oldT = chain.starts[k]
            val oldB = chain.ends[k]
            var nT = newYT[k].coerceIn(0, h - 1)
            var nB = newYB[k].coerceIn(0, h - 1)

            val origH = oldB - oldT + 1
            val minH = if (preserveThinWidth) min(origH, 2) else 1
            if (nB - nT + 1 < minH) {
                val mid = (nT + nB) / 2
                nT = (mid - (minH - 1) / 2).coerceIn(0, h - minH)
                nB = nT + minH - 1
            }

            if (nT == oldT && nB == oldB) continue

            val x = chain.startPos + k

            // Borde superior
            if (nT > oldT && chain.negMovable[k]) {
                val bgByte = chain.negBg[k].toByte()
                for (y in oldT until min(nT, oldB + 1)) {
                    val off = y * w + x
                    if ((trans == null || off >= trans.size || !trans[off]) && (out[off].toInt() and 0xFF) == target) {
                        out[off] = bgByte
                        anyChange = true
                    }
                }
            } else if (nT < oldT && chain.negMovable[k]) {
                var y = oldT - 1
                while (y >= nT) {
                    val off = y * w + x
                    if (trans != null && off < trans.size && trans[off]) break
                    val sc = src[off].toInt() and 0xFF
                    if (sc == target || prot[sc] || (bgFilter != null && sc != bgFilter)) break
                    if (y > 0 && ((src[off - w].toInt() and 0xFF) == target || (out[off - w].toInt() and 0xFF) == target)) break
                    out[off] = targetByte
                    anyChange = true
                    y--
                }
            }

            // Borde inferior
            if (nB < oldB && chain.posMovable[k]) {
                val bgByte = chain.posBg[k].toByte()
                for (y in max(oldT, nB + 1)..oldB) {
                    val off = y * w + x
                    if ((trans == null || off >= trans.size || !trans[off]) && (out[off].toInt() and 0xFF) == target) {
                        out[off] = bgByte
                        anyChange = true
                    }
                }
            } else if (nB > oldB && chain.posMovable[k]) {
                var y = oldB + 1
                while (y <= nB) {
                    val off = y * w + x
                    if (trans != null && off < trans.size && trans[off]) break
                    val sc = src[off].toInt() and 0xFF
                    if (sc == target || prot[sc] || (bgFilter != null && sc != bgFilter)) break
                    if (y < h - 1 && ((src[off + w].toInt() and 0xFF) == target || (out[off + w].toInt() and 0xFF) == target)) break
                    out[off] = targetByte
                    anyChange = true
                    y++
                }
            }
        }
        return anyChange
    }

    /**
     * Suavizado simétrico de secuencia de borde `coords[0 until len]`:
     * - Mantiene los extremos fijos (`k = 0` y `k = len - 1`) para no acortar puntas.
     * - No cruza escalones bruscos reales (`|Δ| > maxStep`), preservando esquinas de 90°.
     * - Usa media ponderada triangular simétrica (sin sesgo en rectas/diagonales de cualquier ángulo).
     */
    private fun smoothEdgeSequence(
        coords: IntArrayList,
        movable: BoolArrayList,
        len: Int,
        halfW: Int,
    ): IntArray {
        val result = IntArray(len) { coords[it] }
        if (len < 3) return result

        val maxStep = max(3, halfW + 1)
        for (k in 1 until len - 1) {
            if (!movable[k]) continue
            val maxR = min(halfW, min(k, len - 1 - k))
            if (maxR < 1) continue

            // Encontrar hasta dónde llega el segmento continuo a izquierda y derecha sin saltos bruscos
            var leftSpan = 0
            while (leftSpan < maxR) {
                val prevIdx = k - leftSpan - 1
                if (!movable[prevIdx]) break
                if (abs(coords[prevIdx] - coords[prevIdx + 1]) > maxStep) break
                leftSpan++
            }
            var rightSpan = 0
            while (rightSpan < maxR) {
                val nextIdx = k + rightSpan + 1
                if (!movable[nextIdx]) break
                if (abs(coords[nextIdx] - coords[nextIdx - 1]) > maxStep) break
                rightSpan++
            }

            val symR = min(leftSpan, rightSpan)
            if (symR < 1) continue

            var weightedSum = 0
            var weightTotal = 0
            for (d in -symR..symR) {
                val weight = symR + 1 - abs(d)
                weightedSum += coords[k + d] * weight
                weightTotal += weight
            }
            val smoothed = (weightedSum.toFloat() / weightTotal.toFloat()).roundToInt()
            val delta = (smoothed - coords[k]).coerceIn(-halfW, halfW)
            result[k] = coords[k] + delta
        }
        return result
    }

    /**
     * Endereza tramos continuos casi rectos (horizontales o verticales):
     * - Divide la cadena en sub-tramos contiguos con el MISMO color vecino y sin saltos bruscos
     *   (`|Δ| <= tolerance + 1`), respetando límites con otros colores (ej. borde naranja diagonal).
     * - Si un sub-tramo completo de largo >= [minLength] oscila dentro de [tolerance] px
     *   (`p95 - p05 <= tolerance` y `max - min <= tolerance + 2`), lo alinea a su coordenada modal
     *   exacta (desempate hacia la mediana). Diagonales y curvas tienen dispersión mayor y quedan intactas.
     */
    private fun straightenEdgeSequence(
        coords: IntArrayList,
        bgColors: IntArrayList,
        movable: BoolArrayList,
        len: Int,
        tolerance: Int,
        minLength: Int,
    ): IntArray {
        val result = IntArray(len) { coords[it] }
        if (len < minLength) return result

        var k = 0
        while (k < len) {
            if (!movable[k]) {
                k++
                continue
            }
            val segBg = bgColors[k]
            val start = k
            k++
            while (k < len && movable[k] && bgColors[k] == segBg && abs(coords[k] - coords[k - 1]) <= tolerance + 1) {
                k++
            }
            val end = k - 1
            val segLen = end - start + 1
            if (segLen < minLength) continue

            val sorted = IntArray(segLen) { coords[start + it] }
            sorted.sort()
            val minVal = sorted[0]
            val maxVal = sorted[segLen - 1]
            if (minVal == maxVal) continue // Ya es perfectamente recto

            val p05 = sorted[(segLen * 0.05f).toInt().coerceIn(0, segLen - 1)]
            val p95 = sorted[((segLen - 1) * 0.95f).toInt().coerceIn(0, segLen - 1)]
            if (p95 - p05 > tolerance || maxVal - minVal > tolerance + 2) {
                // Es una diagonal o curva real -> NO enderezar
                continue
            }

            // Elegir la coordenada modal (más frecuente), desempatando por cercanía a la mediana
            val median = sorted[segLen / 2]
            var bestVal = median
            var bestCount = 0
            var i = 0
            while (i < segLen) {
                val v = sorted[i]
                var j = i + 1
                while (j < segLen && sorted[j] == v) j++
                val count = j - i
                if (count > bestCount || (count == bestCount && abs(v - median) < abs(bestVal - median))) {
                    bestCount = count
                    bestVal = v
                }
                i = j
            }

            for (idx in start..end) {
                result[idx] = bestVal
            }
        }
        return result
    }

    private fun isFarEnoughFromAll(
        x: Int,
        y: Int,
        existing: List<Pair<Int, Int>>,
        minDistSq: Int,
    ): Boolean {
        for ((ex, ey) in existing) {
            val dx = x - ex
            val dy = y - ey
            if (dx * dx + dy * dy < minDistSq) return false
        }
        return true
    }

    // Listas primitivas ligeras (sin boxing de Int/Boolean) para máximo rendimiento en 1440×6360
    private class IntArrayList(initialCap: Int = 16) {
        private var data = IntArray(initialCap)
        var size: Int = 0
            private set

        fun add(v: Int) {
            if (size == data.size) data = data.copyOf(data.size * 2)
            data[size++] = v
        }

        operator fun get(index: Int): Int = data[index]

        fun clear() {
            size = 0
        }
    }

    private class BoolArrayList(initialCap: Int = 16) {
        private var data = BooleanArray(initialCap)
        var size: Int = 0
            private set

        fun add(v: Boolean) {
            if (size == data.size) data = data.copyOf(data.size * 2)
            data[size++] = v
        }

        operator fun get(index: Int): Boolean = data[index]
    }
}
