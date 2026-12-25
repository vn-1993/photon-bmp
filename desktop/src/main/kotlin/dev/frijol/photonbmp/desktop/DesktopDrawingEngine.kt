package dev.frijol.photonbmp.desktop

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class DesktopTool(val label: String) {
    PAN("Mover"),
    BRUSH("Pincel"),
    LINE("Línea"),
    RECT("Rectángulo"),
    ELLIPSE("Elipse"),
    FILL("Relleno Área"),
    FILL_COLOR("Relleno Color"),
    EYEDROPPER("Gotero"),
}

enum class DesktopMirrorMode(val label: String) {
    NONE("Sin espejo"),
    FACE("Cara 360|360"),
    CYLINDER("Cilindro 720|720"),
}

/**
 * Motor de dibujo 1:1 exacto (ZERO anti-aliasing) con soporte para colores protegidos 🛡️
 * y espejos Santoni (Cara 360|360 y Cilindro 720|720).
 */
object DesktopDrawingEngine {

    private fun mirrorXs(x: Int, w: Int, mode: DesktopMirrorMode): IntArray = when (mode) {
        DesktopMirrorMode.NONE -> intArrayOf(x)
        DesktopMirrorMode.FACE -> {
            val half = w / 2
            val mx = if (x < half) (half - 1 - x) else (w - 1 - (x - half))
            intArrayOf(x, mx)
        }
        DesktopMirrorMode.CYLINDER -> {
            val half = w / 2
            val m1 = w - 1 - x
            val m2 = if (x < half) x + half else x - half
            val m3 = w - 1 - m2
            intArrayOf(x, m1, m2, m3)
        }
    }

    fun plotDisc(
        buf: ByteArray, w: Int, h: Int, cx: Int, cy: Int, radius: Int,
        colorIdx: Int, protectedColors: Set<Int>, mirror: DesktopMirrorMode,
    ) {
        val cb = (colorIdx and 0xFF).toByte()
        val r = max(0, radius)
        val rSq = r * r
        val xs = mirrorXs(cx, w, mirror)
        for (mx in xs) {
            for (dy in -r..r) {
                val y = cy + dy
                if (y !in 0 until h) continue
                val rowOff = y * w
                for (dx in -r..r) {
                    if (r > 0 && dx * dx + dy * dy > rSq) continue
                    val x = mx + dx
                    if (x !in 0 until w) continue
                    val cur = buf[rowOff + x].toInt() and 0xFF
                    if (cur !in protectedColors) buf[rowOff + x] = cb
                }
            }
        }
    }

    fun drawLine(
        buf: ByteArray, w: Int, h: Int, x0: Int, y0: Int, x1: Int, y1: Int,
        strokeWidth: Int, colorIdx: Int, protectedColors: Set<Int>, mirror: DesktopMirrorMode,
    ) {
        val rad = max(0, (strokeWidth - 1) / 2)
        var x = x0; var y = y0
        val dx = abs(x1 - x0); val dy = abs(y1 - y0)
        val sx = if (x0 < x1) 1 else -1; val sy = if (y0 < y1) 1 else -1
        var err = dx - dy
        while (true) {
            plotDisc(buf, w, h, x, y, rad, colorIdx, protectedColors, mirror)
            if (x == x1 && y == y1) break
            val e2 = err * 2
            if (e2 > -dy) { err -= dy; x += sx }
            if (e2 < dx) { err += dx; y += sy }
        }
    }

    fun drawRect(
        buf: ByteArray, w: Int, h: Int, x0: Int, y0: Int, x1: Int, y1: Int,
        filled: Boolean, strokeWidth: Int, colorIdx: Int, protectedColors: Set<Int>, mirror: DesktopMirrorMode,
    ) {
        val minX = min(x0, x1).coerceIn(0, w - 1)
        val maxX = max(x0, x1).coerceIn(0, w - 1)
        val minY = min(y0, y1).coerceIn(0, h - 1)
        val maxY = max(y0, y1).coerceIn(0, h - 1)
        if (filled) {
            val cb = (colorIdx and 0xFF).toByte()
            for (y in minY..maxY) {
                val ro = y * w
                for (x in minX..maxX) {
                    for (mx in mirrorXs(x, w, mirror)) {
                        if (mx in 0 until w && (buf[ro + mx].toInt() and 0xFF) !in protectedColors) {
                            buf[ro + mx] = cb
                        }
                    }
                }
            }
        } else {
            drawLine(buf, w, h, minX, minY, maxX, minY, strokeWidth, colorIdx, protectedColors, mirror)
            drawLine(buf, w, h, maxX, minY, maxX, maxY, strokeWidth, colorIdx, protectedColors, mirror)
            drawLine(buf, w, h, maxX, maxY, minX, maxY, strokeWidth, colorIdx, protectedColors, mirror)
            drawLine(buf, w, h, minX, maxY, minX, minY, strokeWidth, colorIdx, protectedColors, mirror)
        }
    }

    fun drawEllipse(
        buf: ByteArray, w: Int, h: Int, x0: Int, y0: Int, x1: Int, y1: Int,
        filled: Boolean, strokeWidth: Int, colorIdx: Int, protectedColors: Set<Int>, mirror: DesktopMirrorMode,
    ) {
        val minX = min(x0, x1); val maxX = max(x0, x1)
        val minY = min(y0, y1); val maxY = max(y0, y1)
        val cx = (minX + maxX) / 2.0; val cy = (minY + maxY) / 2.0
        val rx = max(0.5, (maxX - minX) / 2.0); val ry = max(0.5, (maxY - minY) / 2.0)
        val cb = (colorIdx and 0xFF).toByte()
        if (filled) {
            for (y in max(0, minY)..min(h - 1, maxY)) {
                val dy = (y - cy) / ry; val dy2 = dy * dy
                if (dy2 > 1.0) continue
                val ro = y * w
                for (x in max(0, minX)..min(w - 1, maxX)) {
                    val dx = (x - cx) / rx
                    if (dx * dx + dy2 <= 1.0) {
                        for (mx in mirrorXs(x, w, mirror)) {
                            if (mx in 0 until w && (buf[ro + mx].toInt() and 0xFF) !in protectedColors) buf[ro + mx] = cb
                        }
                    }
                }
            }
        } else {
            val steps = max(48, ((rx + ry) * 6).roundToInt())
            val rad = max(0, (strokeWidth - 1) / 2)
            for (i in 0 until steps) {
                val a = (i.toDouble() / steps) * Math.PI * 2.0
                val px = (cx + rx * kotlin.math.cos(a)).roundToInt()
                val py = (cy + ry * kotlin.math.sin(a)).roundToInt()
                plotDisc(buf, w, h, px, py, rad, colorIdx, protectedColors, mirror)
            }
        }
    }

    fun floodFill(
        buf: ByteArray, w: Int, h: Int, startX: Int, startY: Int,
        newColorIdx: Int, protectedColors: Set<Int>, mirror: DesktopMirrorMode,
    ): Int {
        var total = 0
        for (sx in mirrorXs(startX, w, mirror)) {
            if (sx !in 0 until w || startY !in 0 until h) continue
            val target = buf[startY * w + sx].toInt() and 0xFF
            val repl = newColorIdx and 0xFF
            if (target == repl || target in protectedColors) continue
            val rb = repl.toByte()
            val q = IntArray(w * h)
            var head = 0; var tail = 0
            val startOff = startY * w + sx
            buf[startOff] = rb; q[tail++] = startOff; total++
            while (head < tail) {
                val p = q[head++]; val x = p % w; val y = p / w
                if (x > 0 && (buf[p - 1].toInt() and 0xFF) == target) { buf[p - 1] = rb; q[tail++] = p - 1; total++ }
                if (x < w - 1 && (buf[p + 1].toInt() and 0xFF) == target) { buf[p + 1] = rb; q[tail++] = p + 1; total++ }
                if (y > 0 && (buf[p - w].toInt() and 0xFF) == target) { buf[p - w] = rb; q[tail++] = p - w; total++ }
                if (y < h - 1 && (buf[p + w].toInt() and 0xFF) == target) { buf[p + w] = rb; q[tail++] = p + w; total++ }
            }
        }
        return total
    }

    fun replaceColorGlobal(buf: ByteArray, targetIdx: Int, newColorIdx: Int, protectedColors: Set<Int>): Int {
        val t = targetIdx and 0xFF; val r = newColorIdx and 0xFF
        if (t == r || t in protectedColors) return 0
        val rb = r.toByte(); var cnt = 0
        for (i in buf.indices) if ((buf[i].toInt() and 0xFF) == t) { buf[i] = rb; cnt++ }
        return cnt
    }
}
