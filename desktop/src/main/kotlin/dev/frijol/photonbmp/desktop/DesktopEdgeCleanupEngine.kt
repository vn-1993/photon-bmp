package dev.frijol.photonbmp.desktop

import java.awt.image.BufferedImage
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class DesktopCleanupMode { DEJAG, STRAIGHTEN_HV, CLASH }
enum class DesktopAxis { BOTH, VERTICAL, HORIZONTAL }
enum class DesktopCleanupView { AFTER, DIFF, BEFORE }

data class DesktopDejagOptions(
    val targetColorIdx: Int? = null,
    val bgColorIdx: Int? = null,
    val strength: Int = 2,
    val passes: Int = 1,
    val axis: DesktopAxis = DesktopAxis.BOTH,
    val remove1PxTeeth: Boolean = true,
    val preserveThinWidth: Boolean = true,
    val protectedColors: Set<Int> = emptySet(),
)

data class DesktopStraightenOptions(
    val targetColorIdx: Int? = null,
    val bgColorIdx: Int? = null,
    val tolerancePx: Int = 2,
    val minLineLength: Int = 12,
    val axis: DesktopAxis = DesktopAxis.BOTH,
    val remove1PxTeeth: Boolean = true,
    val preserveThinWidth: Boolean = true,
    val protectedColors: Set<Int> = emptySet(),
)

data class DesktopClashOptions(
    val targetIdx: Int = 9,
    val borderIdx: Int = 50,
    val replaceIdx: Int = 1,
    val gapPx: Int = 2,
    val includeDiag: Boolean = true,
    val protectedColors: Set<Int> = emptySet(),
)

data class DesktopCleanupResult(
    val indices: ByteArray,
    val diffMask: ByteArray,
    val changedPixels: Int,
    val regionsAffected: Int,
    val focusPoints: List<Pair<Int, Int>>,
)

/**
 * Motor nativo 1:1 para Windows (idéntico al motor Android de Photon BMP):
 * - Limpiar Dentado (diagonales/curvas sin romper rayas finas ni fusionar paralelas)
 * - Enderezar Rectas H/V (elimina desvíos largos 1–4 px respetando diagonales)
 * - Auto-Cierre Choques 8S (cierra bloques conectados que chocan con frontera)
 * - Contorno inteligente (grosor 1..5 px respetando colores protegidos)
 */
object DesktopEdgeCleanupEngine {

    fun detectCanvasColors(src: ByteArray, limit: Int = 24): List<Pair<Int, Int>> {
        val counts = IntArray(256)
        for (b in src) counts[b.toInt() and 0xFF]++
        val list = ArrayList<Pair<Int, Int>>()
        for (c in 0 until 256) if (counts[c] > 0) list.add(c to counts[c])
        list.sortByDescending { it.second }
        return if (list.size > limit) list.subList(0, limit) else list
    }

    fun cleanJaggedEdges(src: ByteArray, width: Int, height: Int, options: DesktopDejagOptions): DesktopCleanupResult {
        val n = width * height
        if (src.size != n || width < 3 || height < 3) return DesktopCleanupResult(src.copyOf(), ByteArray(max(0, n)), 0, 0, emptyList())
        val prot = BooleanArray(256).apply { for (c in options.protectedColors) if (c in 0..255) this[c] = true }
        val targetFilter = options.targetColorIdx?.and(0xFF)
        val bgFilter = options.bgColorIdx?.and(0xFF)
        if (targetFilter != null && (prot[targetFilter] || targetFilter == bgFilter)) {
            return DesktopCleanupResult(src.copyOf(), ByteArray(n), 0, 0, emptyList())
        }
        val targets = resolveTargets(src, targetFilter, bgFilter, prot)
        if (targets.isEmpty()) return DesktopCleanupResult(src.copyOf(), ByteArray(n), 0, 0, emptyList())

        var cur = src.copyOf()
        val halfW = options.strength.coerceIn(1, 5)
        var regions = 0
        repeat(options.passes.coerceIn(1, 3)) {
            if (options.remove1PxTeeth) {
                cur = remove1PxTeethAndNotches(cur, width, height, targetFilter, bgFilter, prot)
            }
            if (options.axis == DesktopAxis.VERTICAL || options.axis == DesktopAxis.BOTH) {
                val (next, r) = processVertical(cur, width, height, targets, bgFilter, halfW, options.preserveThinWidth, prot, null, 12)
                cur = next; regions += r
            }
            if (options.axis == DesktopAxis.HORIZONTAL || options.axis == DesktopAxis.BOTH) {
                val (next, r) = processHorizontal(cur, width, height, targets, bgFilter, halfW, options.preserveThinWidth, prot, null, 12)
                cur = next; regions += r
            }
        }
        return finalizeDiff(src, cur, width, regions)
    }

    fun straightenStraightEdges(src: ByteArray, width: Int, height: Int, options: DesktopStraightenOptions): DesktopCleanupResult {
        val n = width * height
        if (src.size != n || width < 3 || height < 3) return DesktopCleanupResult(src.copyOf(), ByteArray(max(0, n)), 0, 0, emptyList())
        val prot = BooleanArray(256).apply { for (c in options.protectedColors) if (c in 0..255) this[c] = true }
        val targetFilter = options.targetColorIdx?.and(0xFF)
        val bgFilter = options.bgColorIdx?.and(0xFF)
        if (targetFilter != null && (prot[targetFilter] || targetFilter == bgFilter)) {
            return DesktopCleanupResult(src.copyOf(), ByteArray(n), 0, 0, emptyList())
        }
        val targets = resolveTargets(src, targetFilter, bgFilter, prot)
        if (targets.isEmpty()) return DesktopCleanupResult(src.copyOf(), ByteArray(n), 0, 0, emptyList())

        var cur = src.copyOf()
        val tol = options.tolerancePx.coerceIn(1, 5)
        val minLen = options.minLineLength.coerceIn(5, 80)
        var regions = 0
        if (options.remove1PxTeeth) {
            cur = remove1PxTeethAndNotches(cur, width, height, targetFilter, bgFilter, prot)
        }
        if (options.axis == DesktopAxis.VERTICAL || options.axis == DesktopAxis.BOTH) {
            val (next, r) = processVertical(cur, width, height, targets, bgFilter, tol, options.preserveThinWidth, prot, tol, minLen)
            cur = next; regions += r
        }
        if (options.axis == DesktopAxis.HORIZONTAL || options.axis == DesktopAxis.BOTH) {
            val (next, r) = processHorizontal(cur, width, height, targets, bgFilter, tol, options.preserveThinWidth, prot, tol, minLen)
            cur = next; regions += r
        }
        return finalizeDiff(src, cur, width, regions)
    }

    fun closeColorClashes(src: ByteArray, width: Int, height: Int, options: DesktopClashOptions): DesktopCleanupResult {
        val n = width * height
        if (src.size != n || width < 1 || height < 1) return DesktopCleanupResult(src.copyOf(), ByteArray(max(0, n)), 0, 0, emptyList())
        val target = options.targetIdx and 0xFF
        val border = options.borderIdx and 0xFF
        val replace = options.replaceIdx and 0xFF
        val gapPx = options.gapPx.coerceIn(0, 6)
        if (target == replace || target == border || target in options.protectedColors) {
            return DesktopCleanupResult(src.copyOf(), ByteArray(n), 0, 0, emptyList())
        }

        val out = src.copyOf()
        val diffMask = ByteArray(n)
        val visited = ByteArray(n)
        val queue = IntArray(n)
        var changed = 0
        var blocksClosed = 0
        val focus = ArrayList<Pair<Int, Int>>(12)

        for (start in 0 until n) {
            if (visited[start].toInt() != 0 || (src[start].toInt() and 0xFF) != target) continue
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
                if (!touchesBorder) {
                    var dir = -1
                    while (dir <= 1 && !touchesBorder) {
                        var step = 1
                        while (step <= gapPx + 1) {
                            val nx = cx + dir * step
                            if (nx < 0 || nx >= width) break
                            val nc = src[rowOff + nx].toInt() and 0xFF
                            if (nc == border) { touchesBorder = true; break }
                            if (nc == replace && step <= gapPx) { step++; continue }
                            break
                        }
                        dir += 2
                    }
                }
                if (!touchesBorder && options.includeDiag) {
                    for (ny in max(0, cy - 1)..min(height - 1, cy + 1)) {
                        val nRow = ny * width
                        for (nx in max(0, cx - 1)..min(width - 1, cx + 1)) {
                            if ((src[nRow + nx].toInt() and 0xFF) == border) { touchesBorder = true; break }
                        }
                        if (touchesBorder) break
                    }
                }
                if (cx > 0 && visited[cur - 1].toInt() == 0 && (src[cur - 1].toInt() and 0xFF) == target) { visited[cur - 1] = 1; queue[tail++] = cur - 1 }
                if (cx < width - 1 && visited[cur + 1].toInt() == 0 && (src[cur + 1].toInt() and 0xFF) == target) { visited[cur + 1] = 1; queue[tail++] = cur + 1 }
                if (cy > 0 && visited[cur - width].toInt() == 0 && (src[cur - width].toInt() and 0xFF) == target) { visited[cur - width] = 1; queue[tail++] = cur - width }
                if (cy < height - 1 && visited[cur + width].toInt() == 0 && (src[cur + width].toInt() and 0xFF) == target) { visited[cur + width] = 1; queue[tail++] = cur + width }
            }
            if (touchesBorder) {
                blocksClosed++
                val fx = queue[0] % width
                val fy = queue[0] / width
                if (focus.size < 12 && isFarEnough(fx, fy, focus, 48 * 48)) focus.add(fx to fy)
                val rb = replace.toByte()
                for (i in 0 until tail) {
                    val p = queue[i]
                    if ((out[p].toInt() and 0xFF) != replace) { out[p] = rb; diffMask[p] = 1; changed++ }
                }
            }
        }
        return DesktopCleanupResult(out, diffMask, changed, blocksClosed, focus)
    }

    fun applyContour(
        src: ByteArray,
        width: Int,
        height: Int,
        targetIdx: Int,
        contourIdx: Int,
        thickness: Int,
        protectedColors: Set<Int>,
    ): Pair<ByteArray, Int> {
        val n = width * height
        if (src.size != n || thickness < 1 || targetIdx == contourIdx) return src.copyOf() to 0
        val target = targetIdx and 0xFF
        val contour = contourIdx and 0xFF
        val prot = BooleanArray(256).apply {
            for (c in protectedColors) if (c in 0..255 && c != target && c != contour) this[c] = true
        }
        val out = src.copyOf()
        var frontier = ArrayList<Int>()
        for (i in 0 until n) if ((out[i].toInt() and 0xFF) == target) frontier.add(i)
        if (frontier.isEmpty()) return out to 0
        val claimed = BooleanArray(n)
        var total = 0
        repeat(thickness.coerceIn(1, 12)) {
            val next = ArrayList<Int>()
            for (p in frontier) {
                val px = p % width
                val neighbors = intArrayOf(
                    if (px > 0) p - 1 else -1,
                    if (px < width - 1) p + 1 else -1,
                    if (p >= width) p - width else -1,
                    if (p < n - width) p + width else -1,
                )
                for (q in neighbors) {
                    if (q < 0 || claimed[q]) continue
                    val v = out[q].toInt() and 0xFF
                    if (v != target && !prot[v]) {
                        claimed[q] = true
                        if (v != contour) { out[q] = contour.toByte(); total++ }
                        next.add(q)
                    }
                }
            }
            frontier = next
        }
        return out to total
    }

    fun renderPreviewImage(
        beforeIdx: ByteArray,
        afterIdx: ByteArray,
        diffMask: ByteArray,
        width: Int,
        height: Int,
        palette: ByteArray,
        view: DesktopCleanupView,
        zoomToFocus: Boolean,
        focusPoint: Pair<Int, Int>?,
    ): BufferedImage {
        val useCrop = zoomToFocus && focusPoint != null && (width > 120 || height > 120)
        val x0: Int; val y0: Int; val cw: Int; val ch: Int
        if (useCrop && focusPoint != null) {
            cw = min(width, 120); ch = min(height, 92)
            x0 = (focusPoint.first - cw / 2).coerceIn(0, max(0, width - cw))
            y0 = (focusPoint.second - ch / 2).coerceIn(0, max(0, height - ch))
        } else {
            x0 = 0; y0 = 0; cw = width; ch = height
        }
        val srcArr = if (view == DesktopCleanupView.BEFORE) beforeIdx else afterIdx
        if (useCrop) {
            val block = 4
            val pw = max(1, cw * block); val ph = max(1, ch * block)
            val pixels = IntArray(pw * ph)
            for (cy in 0 until ch) {
                val sy = y0 + cy; val srcRow = sy * width
                for (cx in 0 until cw) {
                    val argb = previewArgb(srcArr, diffMask, palette, srcRow + x0 + cx, view)
                    val baseY = cy * block; val baseX = cx * block
                    for (by in 0 until block) {
                        val dstRow = (baseY + by) * pw + baseX
                        for (bx in 0 until block) pixels[dstRow + bx] = argb
                    }
                }
            }
            return BufferedImage(pw, ph, BufferedImage.TYPE_INT_ARGB).apply { setRGB(0, 0, pw, ph, pixels, 0, pw) }
        }
        val maxPrev = 560
        val stride = max(1, (max(cw, ch) + maxPrev - 1) / maxPrev)
        val pw = max(1, cw / stride); val ph = max(1, ch / stride)
        val pixels = IntArray(pw * ph)
        for (py in 0 until ph) {
            val sy = y0 + py * stride; val dstRow = py * pw
            for (px in 0 until pw) {
                val sx = x0 + px * stride; val off = sy * width + sx
                if (view == DesktopCleanupView.DIFF && stride > 1) {
                    var any = false
                    outer@ for (yy in sy until min(height, sy + stride)) {
                        val ro = yy * width
                        for (xx in sx until min(width, sx + stride)) {
                            if (diffMask[ro + xx].toInt() != 0) { any = true; break@outer }
                        }
                    }
                    pixels[dstRow + px] = if (any) 0xFFFF00C8.toInt() else previewArgb(srcArr, diffMask, palette, off, DesktopCleanupView.AFTER)
                } else {
                    pixels[dstRow + px] = previewArgb(srcArr, diffMask, palette, off, view)
                }
            }
        }
        return BufferedImage(pw, ph, BufferedImage.TYPE_INT_ARGB).apply { setRGB(0, 0, pw, ph, pixels, 0, pw) }
    }

    private fun previewArgb(src: ByteArray, diff: ByteArray, pal: ByteArray, off: Int, view: DesktopCleanupView): Int {
        if (view == DesktopCleanupView.DIFF && off < diff.size && diff[off].toInt() != 0) return 0xFFFF00C8.toInt()
        val ci = (src[off].toInt() and 0xFF) * 3
        if (ci + 2 >= pal.size) return 0xFF000000.toInt()
        return (0xFF shl 24) or ((pal[ci].toInt() and 0xFF) shl 16) or ((pal[ci + 1].toInt() and 0xFF) shl 8) or (pal[ci + 2].toInt() and 0xFF)
    }

    private fun resolveTargets(src: ByteArray, targetFilter: Int?, bgFilter: Int?, prot: BooleanArray): IntArray {
        if (targetFilter != null) return intArrayOf(targetFilter)
        val present = detectCanvasColors(src, 32)
        if (present.size <= 1) return IntArray(0)
        val dominant = bgFilter ?: present.first().first
        return present.asSequence().map { it.first }.filter { it != dominant && !prot[it] }.toList().toIntArray()
    }

    private fun finalizeDiff(src: ByteArray, cur: ByteArray, width: Int, regions: Int): DesktopCleanupResult {
        val diff = ByteArray(src.size)
        var changed = 0
        val focus = ArrayList<Pair<Int, Int>>(12)
        for (i in src.indices) {
            if (cur[i] != src[i]) {
                diff[i] = 1; changed++
                if (focus.size < 12) {
                    val x = i % width; val y = i / width
                    if (isFarEnough(x, y, focus, 64 * 64)) focus.add(x to y)
                }
            }
        }
        return DesktopCleanupResult(cur, diff, changed, max(regions, if (changed > 0) 1 else 0), focus)
    }

    private fun remove1PxTeethAndNotches(src: ByteArray, w: Int, h: Int, targetFilter: Int?, bgFilter: Int?, prot: BooleanArray): ByteArray {
        val out = src.copyOf()
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val p = row + x
                val c = src[p].toInt() and 0xFF
                if (prot[c]) continue
                val nC = src[p - w].toInt() and 0xFF
                val sC = src[p + w].toInt() and 0xFF
                val wC = src[p - 1].toInt() and 0xFF
                val eC = src[p + 1].toInt() and 0xFF
                if (targetFilter == null || c == targetFilter) {
                    var rep = false
                    if (sC == c && nC == wC && wC == eC && nC != c && !prot[nC] && (bgFilter == null || nC == bgFilter)) {
                        if ((src[p + w - 1].toInt() and 0xFF) == c || (src[p + w + 1].toInt() and 0xFF) == c) { out[p] = nC.toByte(); rep = true }
                    }
                    if (!rep && nC == c && sC == wC && wC == eC && sC != c && !prot[sC] && (bgFilter == null || sC == bgFilter)) {
                        if ((src[p - w - 1].toInt() and 0xFF) == c || (src[p - w + 1].toInt() and 0xFF) == c) { out[p] = sC.toByte(); rep = true }
                    }
                    if (!rep && eC == c && wC == nC && nC == sC && wC != c && !prot[wC] && (bgFilter == null || wC == bgFilter)) {
                        if ((src[p + 1 - w].toInt() and 0xFF) == c || (src[p + 1 + w].toInt() and 0xFF) == c) { out[p] = wC.toByte(); rep = true }
                    }
                    if (!rep && wC == c && eC == nC && nC == sC && eC != c && !prot[eC] && (bgFilter == null || eC == bgFilter)) {
                        if ((src[p - 1 - w].toInt() and 0xFF) == c || (src[p - 1 + w].toInt() and 0xFF) == c) { out[p] = eC.toByte(); rep = true }
                    }
                    if (rep) continue
                }
                if (bgFilter == null || c == bgFilter) {
                    val fg = when {
                        nC == sC && (nC == wC || nC == eC) -> nC
                        wC == eC && (wC == nC || wC == sC) -> wC
                        else -> -1
                    }
                    if (fg >= 0 && fg != c && !prot[fg] && (targetFilter == null || fg == targetFilter)) out[p] = fg.toByte()
                }
            }
        }
        return out
    }

    private class RunChain(val startPos: Int) {
        val starts = IntBuf(); val ends = IntBuf(); val negBg = IntBuf(); val posBg = IntBuf()
        val negMov = BoolBuf(); val posMov = BoolBuf()
        val size: Int get() = starts.size
        fun add(s: Int, e: Int, lBg: Int, rBg: Int, lM: Boolean, rM: Boolean) {
            starts.add(s); ends.add(e); negBg.add(lBg); posBg.add(rBg); negMov.add(lM); posMov.add(rM)
        }
    }

    private fun processVertical(
        src: ByteArray, w: Int, h: Int, targets: IntArray, bgFilter: Int?,
        halfW: Int, preserveThin: Boolean, prot: BooleanArray, straightTol: Int?, straightMinLen: Int,
    ): Pair<ByteArray, Int> {
        val out = src.copyOf()
        var regions = 0
        for (target in targets) {
            if (prot[target]) continue
            var prevChains = ArrayList<RunChain>()
            var prevS = IntArray(0); var prevE = IntArray(0)
            val rowS = IntBuf(); val rowE = IntBuf()
            for (y in 0 until h) {
                rowS.clear(); rowE.clear()
                val ro = y * w; var x = 0
                while (x < w) {
                    if ((src[ro + x].toInt() and 0xFF) == target) {
                        val xL = x; x++
                        while (x < w && (src[ro + x].toInt() and 0xFF) == target) x++
                        rowS.add(xL); rowE.add(x - 1)
                    } else x++
                }
                val cc = rowS.size; val pc = prevChains.size
                if (pc == 0 && cc == 0) continue
                val pMC = IntArray(pc); val pMI = IntArray(pc) { -1 }
                val cMC = IntArray(cc); val cMI = IntArray(cc) { -1 }
                var js = 0
                for (i in 0 until pc) {
                    while (js < cc && rowE[js] < prevS[i] - 1) js++
                    var j = js
                    while (j < cc && rowS[j] <= prevE[i] + 1) { pMC[i]++; pMI[i] = j; cMC[j]++; cMI[j] = i; j++ }
                }
                for (i in 0 until pc) {
                    val j = pMI[i]
                    if (!(pMC[i] == 1 && j >= 0 && cMC[j] == 1)) {
                        if (flushV(prevChains[i], src, out, w, target, bgFilter, halfW, preserveThin, prot, straightTol, straightMinLen)) regions++
                    }
                }
                val nextChains = ArrayList<RunChain>(cc)
                val nS = IntArray(cc); val nE = IntArray(cc)
                for (j in 0 until cc) {
                    val xL = rowS[j]; val xR = rowE[j]; nS[j] = xL; nE[j] = xR
                    val lBg = if (xL > 0) src[ro + xL - 1].toInt() and 0xFF else -1
                    val rBg = if (xR < w - 1) src[ro + xR + 1].toInt() and 0xFF else -1
                    val lM = lBg >= 0 && !prot[lBg] && (bgFilter == null || lBg == bgFilter)
                    val rM = rBg >= 0 && !prot[rBg] && (bgFilter == null || rBg == bgFilter)
                    val i = cMI[j]
                    val chain = if (cMC[j] == 1 && i >= 0 && pMC[i] == 1) prevChains[i] else RunChain(y)
                    chain.add(xL, xR, lBg, rBg, lM, rM)
                    nextChains.add(chain)
                }
                prevChains = nextChains; prevS = nS; prevE = nE
            }
            for (c in prevChains) if (flushV(c, src, out, w, target, bgFilter, halfW, preserveThin, prot, straightTol, straightMinLen)) regions++
        }
        return out to regions
    }

    private fun flushV(
        chain: RunChain, src: ByteArray, out: ByteArray, w: Int, target: Int, bgFilter: Int?,
        halfW: Int, preserveThin: Boolean, prot: BooleanArray, straightTol: Int?, straightMinLen: Int,
    ): Boolean {
        val len = chain.size
        if (len < 3) return false
        val newL = if (straightTol != null) straightenSeq(chain.starts, chain.negBg, chain.negMov, len, straightTol, straightMinLen)
        else smoothSeq(chain.starts, chain.negMov, len, halfW)
        val newR = if (straightTol != null) straightenSeq(chain.ends, chain.posBg, chain.posMov, len, straightTol, straightMinLen)
        else smoothSeq(chain.ends, chain.posMov, len, halfW)
        var any = false; val tb = target.toByte()
        for (k in 0 until len) {
            val oL = chain.starts[k]; val oR = chain.ends[k]
            var nL = newL[k].coerceIn(0, w - 1); var nR = newR[k].coerceIn(0, w - 1)
            val minW = if (preserveThin) min(oR - oL + 1, 2) else 1
            if (nR - nL + 1 < minW) { val mid = (nL + nR) / 2; nL = (mid - (minW - 1) / 2).coerceIn(0, w - minW); nR = nL + minW - 1 }
            if (nL == oL && nR == oR) continue
            val ro = (chain.startPos + k) * w
            if (nL > oL && chain.negMov[k]) {
                val bg = chain.negBg[k].toByte()
                for (x in oL until min(nL, oR + 1)) if ((out[ro + x].toInt() and 0xFF) == target) { out[ro + x] = bg; any = true }
            } else if (nL < oL && chain.negMov[k]) {
                var x = oL - 1
                while (x >= nL) {
                    val sc = src[ro + x].toInt() and 0xFF
                    if (sc == target || prot[sc] || (bgFilter != null && sc != bgFilter)) break
                    if (x > 0 && ((src[ro + x - 1].toInt() and 0xFF) == target || (out[ro + x - 1].toInt() and 0xFF) == target)) break
                    out[ro + x] = tb; any = true; x--
                }
            }
            if (nR < oR && chain.posMov[k]) {
                val bg = chain.posBg[k].toByte()
                for (x in max(oL, nR + 1)..oR) if ((out[ro + x].toInt() and 0xFF) == target) { out[ro + x] = bg; any = true }
            } else if (nR > oR && chain.posMov[k]) {
                var x = oR + 1
                while (x <= nR) {
                    val sc = src[ro + x].toInt() and 0xFF
                    if (sc == target || prot[sc] || (bgFilter != null && sc != bgFilter)) break
                    if (x < w - 1 && ((src[ro + x + 1].toInt() and 0xFF) == target || (out[ro + x + 1].toInt() and 0xFF) == target)) break
                    out[ro + x] = tb; any = true; x++
                }
            }
        }
        return any
    }

    private fun processHorizontal(
        src: ByteArray, w: Int, h: Int, targets: IntArray, bgFilter: Int?,
        halfW: Int, preserveThin: Boolean, prot: BooleanArray, straightTol: Int?, straightMinLen: Int,
    ): Pair<ByteArray, Int> {
        val out = src.copyOf()
        var regions = 0
        for (target in targets) {
            if (prot[target]) continue
            var prevChains = ArrayList<RunChain>()
            var prevS = IntArray(0); var prevE = IntArray(0)
            val colS = IntBuf(); val colE = IntBuf()
            for (x in 0 until w) {
                colS.clear(); colE.clear()
                var y = 0
                while (y < h) {
                    if ((src[y * w + x].toInt() and 0xFF) == target) {
                        val yT = y; y++
                        while (y < h && (src[y * w + x].toInt() and 0xFF) == target) y++
                        colS.add(yT); colE.add(y - 1)
                    } else y++
                }
                val cc = colS.size; val pc = prevChains.size
                if (pc == 0 && cc == 0) continue
                val pMC = IntArray(pc); val pMI = IntArray(pc) { -1 }
                val cMC = IntArray(cc); val cMI = IntArray(cc) { -1 }
                var js = 0
                for (i in 0 until pc) {
                    while (js < cc && colE[js] < prevS[i] - 1) js++
                    var j = js
                    while (j < cc && colS[j] <= prevE[i] + 1) { pMC[i]++; pMI[i] = j; cMC[j]++; cMI[j] = i; j++ }
                }
                for (i in 0 until pc) {
                    val j = pMI[i]
                    if (!(pMC[i] == 1 && j >= 0 && cMC[j] == 1)) {
                        if (flushH(prevChains[i], src, out, w, h, target, bgFilter, halfW, preserveThin, prot, straightTol, straightMinLen)) regions++
                    }
                }
                val nextChains = ArrayList<RunChain>(cc)
                val nS = IntArray(cc); val nE = IntArray(cc)
                for (j in 0 until cc) {
                    val yT = colS[j]; val yB = colE[j]; nS[j] = yT; nE[j] = yB
                    val tBg = if (yT > 0) src[(yT - 1) * w + x].toInt() and 0xFF else -1
                    val bBg = if (yB < h - 1) src[(yB + 1) * w + x].toInt() and 0xFF else -1
                    val tM = tBg >= 0 && !prot[tBg] && (bgFilter == null || tBg == bgFilter)
                    val bM = bBg >= 0 && !prot[bBg] && (bgFilter == null || bBg == bgFilter)
                    val i = cMI[j]
                    val chain = if (cMC[j] == 1 && i >= 0 && pMC[i] == 1) prevChains[i] else RunChain(x)
                    chain.add(yT, yB, tBg, bBg, tM, bM)
                    nextChains.add(chain)
                }
                prevChains = nextChains; prevS = nS; prevE = nE
            }
            for (c in prevChains) if (flushH(c, src, out, w, h, target, bgFilter, halfW, preserveThin, prot, straightTol, straightMinLen)) regions++
        }
        return out to regions
    }

    private fun flushH(
        chain: RunChain, src: ByteArray, out: ByteArray, w: Int, h: Int, target: Int, bgFilter: Int?,
        halfW: Int, preserveThin: Boolean, prot: BooleanArray, straightTol: Int?, straightMinLen: Int,
    ): Boolean {
        val len = chain.size
        if (len < 3) return false
        val newT = if (straightTol != null) straightenSeq(chain.starts, chain.negBg, chain.negMov, len, straightTol, straightMinLen)
        else smoothSeq(chain.starts, chain.negMov, len, halfW)
        val newB = if (straightTol != null) straightenSeq(chain.ends, chain.posBg, chain.posMov, len, straightTol, straightMinLen)
        else smoothSeq(chain.ends, chain.posMov, len, halfW)
        var any = false; val tb = target.toByte()
        for (k in 0 until len) {
            val oT = chain.starts[k]; val oB = chain.ends[k]
            var nT = newT[k].coerceIn(0, h - 1); var nB = newB[k].coerceIn(0, h - 1)
            val minH = if (preserveThin) min(oB - oT + 1, 2) else 1
            if (nB - nT + 1 < minH) { val mid = (nT + nB) / 2; nT = (mid - (minH - 1) / 2).coerceIn(0, h - minH); nB = nT + minH - 1 }
            if (nT == oT && nB == oB) continue
            val x = chain.startPos + k
            if (nT > oT && chain.negMov[k]) {
                val bg = chain.negBg[k].toByte()
                for (y in oT until min(nT, oB + 1)) if ((out[y * w + x].toInt() and 0xFF) == target) { out[y * w + x] = bg; any = true }
            } else if (nT < oT && chain.negMov[k]) {
                var y = oT - 1
                while (y >= nT) {
                    val off = y * w + x; val sc = src[off].toInt() and 0xFF
                    if (sc == target || prot[sc] || (bgFilter != null && sc != bgFilter)) break
                    if (y > 0 && ((src[off - w].toInt() and 0xFF) == target || (out[off - w].toInt() and 0xFF) == target)) break
                    out[off] = tb; any = true; y--
                }
            }
            if (nB < oB && chain.posMov[k]) {
                val bg = chain.posBg[k].toByte()
                for (y in max(oT, nB + 1)..oB) if ((out[y * w + x].toInt() and 0xFF) == target) { out[y * w + x] = bg; any = true }
            } else if (nB > oB && chain.posMov[k]) {
                var y = oB + 1
                while (y <= nB) {
                    val off = y * w + x; val sc = src[off].toInt() and 0xFF
                    if (sc == target || prot[sc] || (bgFilter != null && sc != bgFilter)) break
                    if (y < h - 1 && ((src[off + w].toInt() and 0xFF) == target || (out[off + w].toInt() and 0xFF) == target)) break
                    out[off] = tb; any = true; y++
                }
            }
        }
        return any
    }

    private fun smoothSeq(coords: IntBuf, mov: BoolBuf, len: Int, halfW: Int): IntArray {
        val res = IntArray(len) { coords[it] }
        if (len < 3) return res
        val maxStep = max(3, halfW + 1)
        for (k in 1 until len - 1) {
            if (!mov[k]) continue
            val maxR = min(halfW, min(k, len - 1 - k))
            var lSpan = 0
            while (lSpan < maxR && mov[k - lSpan - 1] && abs(coords[k - lSpan - 1] - coords[k - lSpan]) <= maxStep) lSpan++
            var rSpan = 0
            while (rSpan < maxR && mov[k + rSpan + 1] && abs(coords[k + rSpan + 1] - coords[k + rSpan]) <= maxStep) rSpan++
            val symR = min(lSpan, rSpan)
            if (symR < 1) continue
            var sum = 0; var wt = 0
            for (d in -symR..symR) { val wgt = symR + 1 - abs(d); sum += coords[k + d] * wgt; wt += wgt }
            val sm = (sum.toFloat() / wt.toFloat()).roundToInt()
            res[k] = coords[k] + (sm - coords[k]).coerceIn(-halfW, halfW)
        }
        return res
    }

    private fun straightenSeq(coords: IntBuf, bgs: IntBuf, mov: BoolBuf, len: Int, tol: Int, minLen: Int): IntArray {
        val res = IntArray(len) { coords[it] }
        if (len < minLen) return res
        var k = 0
        while (k < len) {
            if (!mov[k]) { k++; continue }
            val segBg = bgs[k]; val start = k; k++
            while (k < len && mov[k] && bgs[k] == segBg && abs(coords[k] - coords[k - 1]) <= tol + 1) k++
            val end = k - 1; val segLen = end - start + 1
            if (segLen < minLen) continue
            val sorted = IntArray(segLen) { coords[start + it] }.apply { sort() }
            if (sorted[0] == sorted[segLen - 1]) continue
            val p05 = sorted[(segLen * 0.05f).toInt().coerceIn(0, segLen - 1)]
            val p95 = sorted[((segLen - 1) * 0.95f).toInt().coerceIn(0, segLen - 1)]
            if (p95 - p05 > tol || sorted[segLen - 1] - sorted[0] > tol + 2) continue
            val median = sorted[segLen / 2]
            var bestVal = median; var bestCount = 0; var i = 0
            while (i < segLen) {
                val v = sorted[i]; var j = i + 1
                while (j < segLen && sorted[j] == v) j++
                val cnt = j - i
                if (cnt > bestCount || (cnt == bestCount && abs(v - median) < abs(bestVal - median))) {
                    bestCount = cnt; bestVal = v
                }
                i = j
            }
            for (idx in start..end) res[idx] = bestVal
        }
        return res
    }

    private fun isFarEnough(x: Int, y: Int, existing: List<Pair<Int, Int>>, minDistSq: Int): Boolean {
        for ((ex, ey) in existing) { val dx = x - ex; val dy = y - ey; if (dx * dx + dy * dy < minDistSq) return false }
        return true
    }

    private class IntBuf(cap: Int = 16) {
        private var data = IntArray(cap)
        var size = 0; private set
        fun add(v: Int) { if (size == data.size) data = data.copyOf(data.size * 2); data[size++] = v }
        operator fun get(i: Int): Int = data[i]
        fun clear() { size = 0 }
    }

    private class BoolBuf(cap: Int = 16) {
        private var data = BooleanArray(cap)
        var size = 0; private set
        fun add(v: Boolean) { if (size == data.size) data = data.copyOf(data.size * 2); data[size++] = v }
        operator fun get(i: Int): Boolean = data[i]
    }
}
