package dev.frijol.photonbmp.desktop

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Las 13 herramientas CAD de Photon BMP (única definición para Desktop).
 */
enum class DesktopTool(val label: String, val shortcut: String) {
    SELECT("Seleccionar", "V"),
    AREA_SELECT("Sel. Área", "M"),
    PAN("Mover", "H"),
    LINE("Línea", "L"),
    CURVE("Curva", "C"),
    RECT("Rectángulo", "R"),
    ELLIPSE("Elipse", "E"),
    TRIANGLE("Triángulo", "T"),
    FREEHAND("Lápiz", "B"),
    FILL("Relleno Área", "G"),
    FILL_COLOR("Relleno Color", "K"),
    EYEDROPPER("Gotero", "I"),
    CONTOUR("Contorno", "O"),
}

enum class DesktopMirrorMode(val label: String) {
    NONE("Sin espejo"),
    FACE("Cara 360|360"),
    CYLINDER("Cilindro 720|720"),
}

enum class DesktopHandleKind { POINT, CONTROL, SCALE, ROTATE }

data class DesktopVec2(val x: Float, val y: Float)

data class DesktopSelectionHandle(
    val id: String,
    val x: Float,
    val y: Float,
    val kind: DesktopHandleKind,
)

data class DesktopOverlayColorSlot(
    val slotId: Int,
    val sourceArgb: Int,
    val mappedPhotonIdx: Int,
    val transparent: Boolean = false,
    val pixelPercent: Float = 0f,
)

data class DesktopEndpointJoint(
    val id: Int,
    val objAId: Int,
    val handleA: String,
    val objBId: Int,
    val handleB: String,
) {
    fun involvesObject(objId: Int): Boolean = objAId == objId || objBId == objId
    fun involvesEndpoint(objId: Int, handleId: String): Boolean =
        (objAId == objId && handleA == handleId) || (objBId == objId && handleB == handleId)
    fun partnerOf(objId: Int, handleId: String): Pair<Int, String>? = when {
        objAId == objId && handleA == handleId -> objBId to handleB
        objBId == objId && handleB == handleId -> objAId to handleA
        else -> null
    }
}

data class DesktopRectFBounds(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
    fun intersects(l: Float, t: Float, r: Float, b: Float): Boolean =
        right >= l && left <= r && bottom >= t && top <= b
}

sealed interface DesktopVectorObject {
    val id: Int
    val colorIdx: Int
    val strokeWidth: Int
    val locked: Boolean
    val hidden: Boolean
    val groupId: Int?
    val patternFill: DesktopPatternFillSpec?
    val displayName: String

    fun withColorIdx(newIdx: Int): DesktopVectorObject
    fun withStrokeWidth(newWidth: Int): DesktopVectorObject
    fun withLocked(newLocked: Boolean): DesktopVectorObject
    fun withHidden(newHidden: Boolean): DesktopVectorObject
    fun withGroupId(newGroupId: Int?): DesktopVectorObject
    fun withFilled(newFilled: Boolean): DesktopVectorObject
    fun withPatternFill(newPattern: DesktopPatternFillSpec?): DesktopVectorObject
    fun translated(dx: Float, dy: Float): DesktopVectorObject
    fun duplicated(newId: Int, offset: Float = 24f): DesktopVectorObject
}

data class DesktopLineObj(
    override val id: Int,
    override val colorIdx: Int,
    override val strokeWidth: Int,
    override val locked: Boolean = false,
    override val hidden: Boolean = false,
    override val groupId: Int? = null,
    override val patternFill: DesktopPatternFillSpec? = null,
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
) : DesktopVectorObject {
    override val displayName: String get() = "Línea"
    override fun withColorIdx(newIdx: Int) = copy(colorIdx = newIdx)
    override fun withStrokeWidth(newWidth: Int) = copy(strokeWidth = newWidth)
    override fun withLocked(newLocked: Boolean) = copy(locked = newLocked)
    override fun withHidden(newHidden: Boolean) = copy(hidden = newHidden)
    override fun withGroupId(newGroupId: Int?) = copy(groupId = newGroupId)
    override fun withFilled(newFilled: Boolean) = this
    override fun withPatternFill(newPattern: DesktopPatternFillSpec?) = copy(patternFill = newPattern)
    override fun translated(dx: Float, dy: Float) = copy(x1 = x1 + dx, y1 = y1 + dy, x2 = x2 + dx, y2 = y2 + dy)
    override fun duplicated(newId: Int, offset: Float) =
        copy(id = newId, locked = false, groupId = null, x1 = x1 + offset, y1 = y1 + offset, x2 = x2 + offset, y2 = y2 + offset)
}

data class DesktopCurveObj(
    override val id: Int,
    override val colorIdx: Int,
    override val strokeWidth: Int,
    override val locked: Boolean = false,
    override val hidden: Boolean = false,
    override val groupId: Int? = null,
    override val patternFill: DesktopPatternFillSpec? = null,
    val x1: Float,
    val y1: Float,
    val cx: Float,
    val cy: Float,
    val x2: Float,
    val y2: Float,
) : DesktopVectorObject {
    override val displayName: String get() = "Curva"
    override fun withColorIdx(newIdx: Int) = copy(colorIdx = newIdx)
    override fun withStrokeWidth(newWidth: Int) = copy(strokeWidth = newWidth)
    override fun withLocked(newLocked: Boolean) = copy(locked = newLocked)
    override fun withHidden(newHidden: Boolean) = copy(hidden = newHidden)
    override fun withGroupId(newGroupId: Int?) = copy(groupId = newGroupId)
    override fun withFilled(newFilled: Boolean) = this
    override fun withPatternFill(newPattern: DesktopPatternFillSpec?) = copy(patternFill = newPattern)
    override fun translated(dx: Float, dy: Float) = copy(
        x1 = x1 + dx, y1 = y1 + dy, cx = cx + dx, cy = cy + dy, x2 = x2 + dx, y2 = y2 + dy,
    )
    override fun duplicated(newId: Int, offset: Float) = copy(
        id = newId, locked = false, groupId = null,
        x1 = x1 + offset, y1 = y1 + offset, cx = cx + offset, cy = cy + offset, x2 = x2 + offset, y2 = y2 + offset,
    )
}

sealed interface DesktopBoxVectorObject : DesktopVectorObject {
    val x: Float
    val y: Float
    val w: Float
    val h: Float
    val rot: Float
    fun withBox(x: Float, y: Float, w: Float, h: Float, rot: Float = this.rot): DesktopBoxVectorObject
}

data class DesktopRectObj(
    override val id: Int,
    override val colorIdx: Int,
    override val strokeWidth: Int,
    val filled: Boolean = false,
    override val locked: Boolean = false,
    override val hidden: Boolean = false,
    override val groupId: Int? = null,
    override val patternFill: DesktopPatternFillSpec? = null,
    override val x: Float,
    override val y: Float,
    override val w: Float,
    override val h: Float,
    override val rot: Float = 0f,
) : DesktopBoxVectorObject {
    override val displayName: String get() = "Rectángulo"
    override fun withColorIdx(newIdx: Int) = copy(colorIdx = newIdx)
    override fun withStrokeWidth(newWidth: Int) = copy(strokeWidth = newWidth)
    override fun withLocked(newLocked: Boolean) = copy(locked = newLocked)
    override fun withHidden(newHidden: Boolean) = copy(hidden = newHidden)
    override fun withGroupId(newGroupId: Int?) = copy(groupId = newGroupId)
    override fun withFilled(newFilled: Boolean) = copy(filled = newFilled)
    override fun withPatternFill(newPattern: DesktopPatternFillSpec?) = copy(patternFill = newPattern)
    override fun translated(dx: Float, dy: Float) = copy(x = x + dx, y = y + dy)
    override fun duplicated(newId: Int, offset: Float) = copy(id = newId, locked = false, groupId = null, x = x + offset, y = y + offset)
    override fun withBox(x: Float, y: Float, w: Float, h: Float, rot: Float) = copy(x = x, y = y, w = w, h = h, rot = rot)
}

data class DesktopEllipseObj(
    override val id: Int,
    override val colorIdx: Int,
    override val strokeWidth: Int,
    val filled: Boolean = false,
    override val locked: Boolean = false,
    override val hidden: Boolean = false,
    override val groupId: Int? = null,
    override val patternFill: DesktopPatternFillSpec? = null,
    override val x: Float,
    override val y: Float,
    override val w: Float,
    override val h: Float,
    override val rot: Float = 0f,
) : DesktopBoxVectorObject {
    override val displayName: String get() = "Elipse"
    override fun withColorIdx(newIdx: Int) = copy(colorIdx = newIdx)
    override fun withStrokeWidth(newWidth: Int) = copy(strokeWidth = newWidth)
    override fun withLocked(newLocked: Boolean) = copy(locked = newLocked)
    override fun withHidden(newHidden: Boolean) = copy(hidden = newHidden)
    override fun withGroupId(newGroupId: Int?) = copy(groupId = newGroupId)
    override fun withFilled(newFilled: Boolean) = copy(filled = newFilled)
    override fun withPatternFill(newPattern: DesktopPatternFillSpec?) = copy(patternFill = newPattern)
    override fun translated(dx: Float, dy: Float) = copy(x = x + dx, y = y + dy)
    override fun duplicated(newId: Int, offset: Float) = copy(id = newId, locked = false, groupId = null, x = x + offset, y = y + offset)
    override fun withBox(x: Float, y: Float, w: Float, h: Float, rot: Float) = copy(x = x, y = y, w = w, h = h, rot = rot)
}

data class DesktopTriangleObj(
    override val id: Int,
    override val colorIdx: Int,
    override val strokeWidth: Int,
    val filled: Boolean = false,
    override val locked: Boolean = false,
    override val hidden: Boolean = false,
    override val groupId: Int? = null,
    override val patternFill: DesktopPatternFillSpec? = null,
    override val x: Float,
    override val y: Float,
    override val w: Float,
    override val h: Float,
    override val rot: Float = 0f,
) : DesktopBoxVectorObject {
    override val displayName: String get() = "Triángulo"
    override fun withColorIdx(newIdx: Int) = copy(colorIdx = newIdx)
    override fun withStrokeWidth(newWidth: Int) = copy(strokeWidth = newWidth)
    override fun withLocked(newLocked: Boolean) = copy(locked = newLocked)
    override fun withHidden(newHidden: Boolean) = copy(hidden = newHidden)
    override fun withGroupId(newGroupId: Int?) = copy(groupId = newGroupId)
    override fun withFilled(newFilled: Boolean) = copy(filled = newFilled)
    override fun withPatternFill(newPattern: DesktopPatternFillSpec?) = copy(patternFill = newPattern)
    override fun translated(dx: Float, dy: Float) = copy(x = x + dx, y = y + dy)
    override fun duplicated(newId: Int, offset: Float) = copy(id = newId, locked = false, groupId = null, x = x + offset, y = y + offset)
    override fun withBox(x: Float, y: Float, w: Float, h: Float, rot: Float) = copy(x = x, y = y, w = w, h = h, rot = rot)
}

data class DesktopFreehandObj(
    override val id: Int,
    override val colorIdx: Int,
    override val strokeWidth: Int,
    override val locked: Boolean = false,
    override val hidden: Boolean = false,
    override val groupId: Int? = null,
    override val patternFill: DesktopPatternFillSpec? = null,
    val pts: List<DesktopVec2>,
    override val x: Float,
    override val y: Float,
    override val w: Float,
    override val h: Float,
    override val rot: Float = 0f,
    val origCx: Float,
    val origCy: Float,
    val origW: Float,
    val origH: Float,
) : DesktopBoxVectorObject {
    override val displayName: String get() = "Trazo"
    override fun withColorIdx(newIdx: Int) = copy(colorIdx = newIdx)
    override fun withStrokeWidth(newWidth: Int) = copy(strokeWidth = newWidth)
    override fun withLocked(newLocked: Boolean) = copy(locked = newLocked)
    override fun withHidden(newHidden: Boolean) = copy(hidden = newHidden)
    override fun withGroupId(newGroupId: Int?) = copy(groupId = newGroupId)
    override fun withFilled(newFilled: Boolean) = this
    override fun withPatternFill(newPattern: DesktopPatternFillSpec?) = copy(patternFill = newPattern)
    override fun translated(dx: Float, dy: Float) = copy(x = x + dx, y = y + dy)
    override fun duplicated(newId: Int, offset: Float) = copy(id = newId, locked = false, groupId = null, x = x + offset, y = y + offset)
    override fun withBox(x: Float, y: Float, w: Float, h: Float, rot: Float) = copy(x = x, y = y, w = w, h = h, rot = rot)
}

data class DesktopImageOverlayObj(
    override val id: Int,
    val name: String,
    override val colorIdx: Int,
    override val strokeWidth: Int = 1,
    override val locked: Boolean = false,
    override val hidden: Boolean = false,
    override val groupId: Int? = null,
    override val patternFill: DesktopPatternFillSpec? = null,
    val srcWidth: Int,
    val srcHeight: Int,
    val slotMap: ByteArray,
    val slots: List<DesktopOverlayColorSlot>,
    val colorIndices: ByteArray,
    val transparentMask: ByteArray,
    val version: Int = 1,
    val flippedX: Boolean = false,
    val flippedY: Boolean = false,
    val previewAlpha: Float = 1f,
    override val x: Float,
    override val y: Float,
    override val w: Float,
    override val h: Float,
    override val rot: Float = 0f,
) : DesktopBoxVectorObject {
    override val displayName: String get() = name.ifBlank { "Imagen" }

    override fun withColorIdx(newIdx: Int): DesktopVectorObject {
        val visibleSlots = slots.filter { !it.transparent }
        if (visibleSlots.size == 1) {
            val targetSlotId = visibleSlots[0].slotId
            val updatedSlots = slots.map { s ->
                if (s.slotId == targetSlotId) s.copy(mappedPhotonIdx = newIdx) else s
            }
            return withUpdatedSlots(updatedSlots)
        }
        return copy(colorIdx = newIdx)
    }

    fun withUpdatedSlots(updatedSlots: List<DesktopOverlayColorSlot>): DesktopImageOverlayObj {
        val len = slotMap.size
        val idxBuf = ByteArray(len)
        val maskBuf = ByteArray(len)
        val count = updatedSlots.size
        val mapped = IntArray(count) { updatedSlots[it].mappedPhotonIdx }
        val trans = BooleanArray(count) { updatedSlots[it].transparent }
        for (i in 0 until len) {
            val s = (slotMap[i].toInt() and 0xFF).coerceIn(0, max(0, count - 1))
            if (count == 0 || trans[s]) {
                maskBuf[i] = 1
                idxBuf[i] = 0
            } else {
                maskBuf[i] = 0
                idxBuf[i] = mapped[s].toByte()
            }
        }
        val primaryColor = updatedSlots.firstOrNull { !it.transparent }?.mappedPhotonIdx ?: colorIdx
        return copy(
            colorIdx = primaryColor,
            slots = updatedSlots,
            colorIndices = idxBuf,
            transparentMask = maskBuf,
            version = version + 1,
        )
    }

    override fun withStrokeWidth(newWidth: Int) = this
    override fun withLocked(newLocked: Boolean) = copy(locked = newLocked)
    override fun withHidden(newHidden: Boolean) = copy(hidden = newHidden)
    override fun withGroupId(newGroupId: Int?) = copy(groupId = newGroupId)
    override fun withFilled(newFilled: Boolean) = this
    override fun withPatternFill(newPattern: DesktopPatternFillSpec?) = this
    override fun translated(dx: Float, dy: Float) = copy(x = x + dx, y = y + dy)
    override fun duplicated(newId: Int, offset: Float) = copy(id = newId, locked = false, groupId = null, x = x + offset, y = y + offset)
    override fun withBox(x: Float, y: Float, w: Float, h: Float, rot: Float) = copy(x = x, y = y, w = w, h = h, rot = rot)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DesktopImageOverlayObj) return false
        return id == other.id && name == other.name && colorIdx == other.colorIdx &&
            locked == other.locked && hidden == other.hidden && groupId == other.groupId &&
            srcWidth == other.srcWidth && srcHeight == other.srcHeight && version == other.version &&
            flippedX == other.flippedX && flippedY == other.flippedY && previewAlpha == other.previewAlpha &&
            x == other.x && y == other.y && w == other.w && h == other.h && rot == other.rot &&
            slots == other.slots
    }

    override fun hashCode(): Int {
        var r = id
        r = 31 * r + version
        r = 31 * r + (groupId ?: 0)
        r = 31 * r + x.hashCode()
        r = 31 * r + y.hashCode()
        r = 31 * r + w.hashCode()
        r = 31 * r + h.hashCode()
        r = 31 * r + rot.hashCode()
        r = 31 * r + locked.hashCode()
        r = 31 * r + hidden.hashCode()
        r = 31 * r + flippedX.hashCode()
        r = 31 * r + flippedY.hashCode()
        r = 31 * r + previewAlpha.hashCode()
        return r
    }
}

data class DesktopPathSegment(
    val x: Float,
    val y: Float,
    val c1x: Float = x,
    val c1y: Float = y,
    val c2x: Float = x,
    val c2y: Float = y,
    val isCubic: Boolean = false,
)

data class DesktopVectorSubpath(
    val startX: Float,
    val startY: Float,
    val segments: List<DesktopPathSegment>,
    val closed: Boolean = true,
)

data class DesktopVectorPathObj(
    override val id: Int,
    val name: String = "Vector",
    override val colorIdx: Int,
    override val strokeWidth: Int = 2,
    val filled: Boolean = true,
    override val locked: Boolean = false,
    override val hidden: Boolean = false,
    override val groupId: Int? = null,
    override val patternFill: DesktopPatternFillSpec? = null,
    val subpaths: List<DesktopVectorSubpath>,
    override val x: Float,
    override val y: Float,
    override val w: Float,
    override val h: Float,
    override val rot: Float = 0f,
    val origW: Float,
    val origH: Float,
    val flippedX: Boolean = false,
    val flippedY: Boolean = false,
) : DesktopBoxVectorObject {
    override val displayName: String get() = name
    override fun withColorIdx(newIdx: Int) = copy(colorIdx = newIdx)
    override fun withStrokeWidth(newWidth: Int) = copy(strokeWidth = newWidth)
    override fun withLocked(newLocked: Boolean) = copy(locked = newLocked)
    override fun withHidden(newHidden: Boolean) = copy(hidden = newHidden)
    override fun withGroupId(newGroupId: Int?) = copy(groupId = newGroupId)
    override fun withFilled(newFilled: Boolean) = copy(filled = newFilled)
    override fun withPatternFill(newPattern: DesktopPatternFillSpec?) = copy(patternFill = newPattern)
    override fun translated(dx: Float, dy: Float) = copy(x = x + dx, y = y + dy)
    override fun duplicated(newId: Int, offset: Float) = copy(id = newId, locked = false, groupId = null, x = x + offset, y = y + offset)
    override fun withBox(x: Float, y: Float, w: Float, h: Float, rot: Float) = copy(x = x, y = y, w = w, h = h, rot = rot)
}

enum class DesktopRectExtendMode { FULL_HEIGHT, FULL_WIDTH, BOTH }

object DesktopVectorGeometry {

    fun transformPathPoint(o: DesktopVectorPathObj, px: Float, py: Float): DesktopVec2 {
        val cx = o.x + o.w / 2f
        val cy = o.y + o.h / 2f
        val ow = max(1e-3f, o.origW)
        val oh = max(1e-3f, o.origH)
        val u = if (o.flippedX) (ow - px) / ow else px / ow
        val v = if (o.flippedY) (oh - py) / oh else py / oh
        val lx = (u - 0.5f) * o.w
        val ly = (v - 0.5f) * o.h
        val cosR = cos(o.rot.toDouble()).toFloat()
        val sinR = sin(o.rot.toDouble()).toFloat()
        return DesktopVec2(
            x = cx + lx * cosR - ly * sinR,
            y = cy + lx * sinR + ly * cosR,
        )
    }

    fun getTransformedPoints(o: DesktopFreehandObj): List<DesktopVec2> {
        val cx = o.x + o.w / 2f
        val cy = o.y + o.h / 2f
        val cosR = cos(o.rot.toDouble()).toFloat()
        val sinR = sin(o.rot.toDouble()).toFloat()
        val sx = o.w / max(1f, o.origW)
        val sy = o.h / max(1f, o.origH)
        return o.pts.map { pt ->
            val lx = (pt.x - o.origCx) * sx
            val ly = (pt.y - o.origCy) * sy
            DesktopVec2(
                x = cx + lx * cosR - ly * sinR,
                y = cy + lx * sinR + ly * cosR,
            )
        }
    }

    fun distToSegment(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        val l2 = dx * dx + dy * dy
        if (l2 == 0f) return hypot((px - x1).toDouble(), (py - y1).toDouble()).toFloat()
        val t = (((px - x1) * dx + (py - y1) * dy) / l2).coerceIn(0f, 1f)
        return hypot((px - (x1 + t * dx)).toDouble(), (py - (y1 + t * dy)).toDouble()).toFloat()
    }

    fun hitTestObject(
        o: DesktopVectorObject,
        px: Float,
        py: Float,
        tolImg: Float,
        ignoreLocked: Boolean = false,
    ): Boolean {
        if (o.hidden || (!ignoreLocked && o.locked)) return false
        val pad = max(tolImg, o.strokeWidth / 2f + tolImg * 0.5f)
        return when (o) {
            is DesktopLineObj -> distToSegment(px, py, o.x1, o.y1, o.x2, o.y2) <= pad
            is DesktopCurveObj -> {
                var prevX = o.x1
                var prevY = o.y1
                for (i in 1..24) {
                    val t = i / 24f
                    val mt = 1f - t
                    val x = mt * mt * o.x1 + 2f * mt * t * o.cx + t * t * o.x2
                    val y = mt * mt * o.y1 + 2f * mt * t * o.cy + t * t * o.y2
                    if (distToSegment(px, py, prevX, prevY, x, y) <= pad) return true
                    prevX = x; prevY = y
                }
                false
            }
            is DesktopFreehandObj -> {
                val pts = getTransformedPoints(o)
                if (pts.size == 1) {
                    hypot((px - pts[0].x).toDouble(), (py - pts[0].y).toDouble()).toFloat() <= pad
                } else {
                    for (i in 1 until pts.size) {
                        if (distToSegment(px, py, pts[i - 1].x, pts[i - 1].y, pts[i].x, pts[i].y) <= pad) return true
                    }
                    false
                }
            }
            is DesktopBoxVectorObject -> {
                val cx = o.x + o.w / 2f
                val cy = o.y + o.h / 2f
                val cosR = cos((-o.rot).toDouble()).toFloat()
                val sinR = sin((-o.rot).toDouble()).toFloat()
                val dx = px - cx
                val dy = py - cy
                val lx = dx * cosR - dy * sinR
                val ly = dx * sinR + dy * cosR
                val hw = abs(o.w) / 2f
                val hh = abs(o.h) / 2f
                abs(lx) <= hw + pad * 0.7f && abs(ly) <= hh + pad * 0.7f
            }
        }
    }

    fun getSelectionHandles(o: DesktopVectorObject, zoom: Float): List<DesktopSelectionHandle> {
        if (o.locked || o.hidden) return emptyList()
        return when (o) {
            is DesktopLineObj -> listOf(
                DesktopSelectionHandle("p1", o.x1, o.y1, DesktopHandleKind.POINT),
                DesktopSelectionHandle("p2", o.x2, o.y2, DesktopHandleKind.POINT),
            )
            is DesktopCurveObj -> listOf(
                DesktopSelectionHandle("p1", o.x1, o.y1, DesktopHandleKind.POINT),
                DesktopSelectionHandle("pc", o.cx, o.cy, DesktopHandleKind.CONTROL),
                DesktopSelectionHandle("p2", o.x2, o.y2, DesktopHandleKind.POINT),
            )
            is DesktopBoxVectorObject -> {
                val cx = o.x + o.w / 2f
                val cy = o.y + o.h / 2f
                val hw = o.w / 2f
                val hh = o.h / 2f
                val cosR = cos(o.rot.toDouble()).toFloat()
                val sinR = sin(o.rot.toDouble()).toFloat()
                fun toW(lx: Float, ly: Float) = DesktopVec2(cx + lx * cosR - ly * sinR, cy + lx * sinR + ly * cosR)
                val rotOffset = 32f / max(0.05f, zoom)
                val nw = toW(-hw, -hh); val n = toW(0f, -hh); val ne = toW(hw, -hh)
                val e = toW(hw, 0f); val se = toW(hw, hh); val s = toW(0f, hh)
                val sw = toW(-hw, hh); val w = toW(-hw, 0f); val rot = toW(0f, -hh - rotOffset)
                listOf(
                    DesktopSelectionHandle("nw", nw.x, nw.y, DesktopHandleKind.SCALE),
                    DesktopSelectionHandle("n", n.x, n.y, DesktopHandleKind.SCALE),
                    DesktopSelectionHandle("ne", ne.x, ne.y, DesktopHandleKind.SCALE),
                    DesktopSelectionHandle("e", e.x, e.y, DesktopHandleKind.SCALE),
                    DesktopSelectionHandle("se", se.x, se.y, DesktopHandleKind.SCALE),
                    DesktopSelectionHandle("s", s.x, s.y, DesktopHandleKind.SCALE),
                    DesktopSelectionHandle("sw", sw.x, sw.y, DesktopHandleKind.SCALE),
                    DesktopSelectionHandle("w", w.x, w.y, DesktopHandleKind.SCALE),
                    DesktopSelectionHandle("rot", rot.x, rot.y, DesktopHandleKind.ROTATE),
                )
            }
        }
    }

    fun applySnapAngle(x1: Float, y1: Float, x2: Float, y2: Float, enabled: Boolean, stepDeg: Double = 15.0): DesktopVec2 {
        if (!enabled) return DesktopVec2(x2, y2)
        val dx = (x2 - x1).toDouble()
        val dy = (y2 - y1).toDouble()
        val dist = hypot(dx, dy)
        val step = Math.toRadians(stepDeg.coerceIn(1.0, 90.0))
        val ang = round(atan2(dy, dx) / step) * step
        return DesktopVec2(
            x = round(x1 + cos(ang) * dist).toFloat(),
            y = round(y1 + sin(ang) * dist).toFloat(),
        )
    }

    fun createMirroredCopy(
        o: DesktopVectorObject,
        newId: Int,
        canvasWidth: Int,
        mode: DesktopMirrorMode,
    ): DesktopVectorObject {
        val wf = canvasWidth.toFloat()
        val half = wf / 2f
        fun mirrorX(x: Float): Float = when (mode) {
            DesktopMirrorMode.CYLINDER -> wf - x
            DesktopMirrorMode.FACE, DesktopMirrorMode.NONE -> if (x < half) (half - x) else (wf + half - x)
        }
        return when (o) {
            is DesktopLineObj -> o.copy(id = newId, locked = false, groupId = null, x1 = mirrorX(o.x1), x2 = mirrorX(o.x2))
            is DesktopCurveObj -> o.copy(id = newId, locked = false, groupId = null, x1 = mirrorX(o.x1), cx = mirrorX(o.cx), x2 = mirrorX(o.x2))
            is DesktopFreehandObj -> {
                val cx = o.x + o.w / 2f
                o.copy(
                    id = newId, locked = false, groupId = null,
                    x = mirrorX(cx) - o.w / 2f, rot = -o.rot,
                    pts = o.pts.map { p -> DesktopVec2(2f * o.origCx - p.x, p.y) },
                )
            }
            is DesktopRectObj -> o.copy(id = newId, locked = false, groupId = null, x = mirrorX(o.x + o.w / 2f) - o.w / 2f, rot = -o.rot)
            is DesktopEllipseObj -> o.copy(id = newId, locked = false, groupId = null, x = mirrorX(o.x + o.w / 2f) - o.w / 2f, rot = -o.rot)
            is DesktopTriangleObj -> o.copy(id = newId, locked = false, groupId = null, x = mirrorX(o.x + o.w / 2f) - o.w / 2f, rot = -o.rot)
            is DesktopImageOverlayObj -> o.copy(id = newId, locked = false, groupId = null, x = mirrorX(o.x + o.w / 2f) - o.w / 2f, rot = -o.rot, flippedX = !o.flippedX)
            is DesktopVectorPathObj -> o.copy(id = newId, locked = false, groupId = null, x = mirrorX(o.x + o.w / 2f) - o.w / 2f, rot = -o.rot, flippedX = !o.flippedX)
        }
    }

    fun scaleBoxObject(
        orig: DesktopBoxVectorObject,
        handleId: String,
        targetImg: DesktopVec2,
    ): DesktopBoxVectorObject {
        val cx0 = orig.x + orig.w / 2f
        val cy0 = orig.y + orig.h / 2f
        val cosInv = cos((-orig.rot).toDouble()).toFloat()
        val sinInv = sin((-orig.rot).toDouble()).toFloat()
        val dx = targetImg.x - cx0
        val dy = targetImg.y - cy0
        val lx = dx * cosInv - dy * sinInv
        val ly = dx * sinInv + dy * cosInv

        var left = -orig.w / 2f
        var right = orig.w / 2f
        var top = -orig.h / 2f
        var bottom = orig.h / 2f

        if (handleId.contains('w')) left = min(right - 4f, lx)
        if (handleId.contains('e')) right = max(left + 4f, lx)
        if (handleId.contains('n')) top = min(bottom - 4f, ly)
        if (handleId.contains('s')) bottom = max(top + 4f, ly)

        val newW = right - left
        val newH = bottom - top
        val localCx = (left + right) / 2f
        val localCy = (top + bottom) / 2f
        val cosF = cos(orig.rot.toDouble()).toFloat()
        val sinF = sin(orig.rot.toDouble()).toFloat()
        val newCx = cx0 + localCx * cosF - localCy * sinF
        val newCy = cy0 + localCx * sinF + localCy * cosF

        return orig.withBox(round(newCx - newW / 2f), round(newCy - newH / 2f), round(newW), round(newH), orig.rot)
    }

    fun extendRect(rect: DesktopRectObj, canvasWidth: Int, canvasHeight: Int, mode: DesktopRectExtendMode): DesktopRectObj {
        val cw = max(1, canvasWidth).toFloat()
        val ch = max(1, canvasHeight).toFloat()
        return when (mode) {
            DesktopRectExtendMode.FULL_HEIGHT -> rect.copy(y = 0f, h = ch, rot = 0f)
            DesktopRectExtendMode.FULL_WIDTH -> rect.copy(x = 0f, w = cw, rot = 0f)
            DesktopRectExtendMode.BOTH -> rect.copy(x = 0f, y = 0f, w = cw, h = ch, rot = 0f)
        }
    }

    private fun normalizeAngle(rad: Float): Float {
        var a = rad
        val twoPi = (2.0 * PI).toFloat()
        val piF = PI.toFloat()
        while (a > piF) a -= twoPi
        while (a <= -piF) a += twoPi
        return if (abs(a) < 1e-4f) 0f else a
    }

    private fun rotatePoint(px: Float, py: Float, cx: Float, cy: Float, cosR: Float, sinR: Float): DesktopVec2 {
        val dx = px - cx; val dy = py - cy
        return DesktopVec2(round(cx + dx * cosR - dy * sinR), round(cy + dx * sinR + dy * cosR))
    }

    fun rotateObject(o: DesktopVectorObject, deltaRad: Float): DesktopVectorObject {
        val cosR = cos(deltaRad.toDouble()).toFloat()
        val sinR = sin(deltaRad.toDouble()).toFloat()
        val isQuarterTurn = abs(abs(deltaRad) - (PI / 2.0).toFloat()) < 1e-3f
        return when (o) {
            is DesktopLineObj -> {
                val cx = (o.x1 + o.x2) / 2f; val cy = (o.y1 + o.y2) / 2f
                val p1 = rotatePoint(o.x1, o.y1, cx, cy, cosR, sinR)
                val p2 = rotatePoint(o.x2, o.y2, cx, cy, cosR, sinR)
                o.copy(x1 = p1.x, y1 = p1.y, x2 = p2.x, y2 = p2.y)
            }
            is DesktopCurveObj -> {
                val mx = (min(o.x1, min(o.cx, o.x2)) + max(o.x1, max(o.cx, o.x2))) / 2f
                val my = (min(o.y1, min(o.cy, o.y2)) + max(o.y1, max(o.cy, o.y2))) / 2f
                val p1 = rotatePoint(o.x1, o.y1, mx, my, cosR, sinR)
                val pc = rotatePoint(o.cx, o.cy, mx, my, cosR, sinR)
                val p2 = rotatePoint(o.x2, o.y2, mx, my, cosR, sinR)
                o.copy(x1 = p1.x, y1 = p1.y, cx = pc.x, cy = pc.y, x2 = p2.x, y2 = p2.y)
            }
            is DesktopRectObj -> {
                if (isQuarterTurn && abs(o.rot) < 1e-3f) {
                    val cx = o.x + o.w / 2f; val cy = o.y + o.h / 2f
                    o.copy(x = round(cx - o.h / 2f), y = round(cy - o.w / 2f), w = o.h, h = o.w, rot = 0f)
                } else o.copy(rot = normalizeAngle(o.rot + deltaRad))
            }
            is DesktopEllipseObj -> {
                if (isQuarterTurn && abs(o.rot) < 1e-3f) {
                    val cx = o.x + o.w / 2f; val cy = o.y + o.h / 2f
                    o.copy(x = round(cx - o.h / 2f), y = round(cy - o.w / 2f), w = o.h, h = o.w, rot = 0f)
                } else o.copy(rot = normalizeAngle(o.rot + deltaRad))
            }
            is DesktopTriangleObj -> o.copy(rot = normalizeAngle(o.rot + deltaRad))
            is DesktopFreehandObj -> o.copy(rot = normalizeAngle(o.rot + deltaRad))
            is DesktopImageOverlayObj -> o.copy(rot = normalizeAngle(o.rot + deltaRad))
            is DesktopVectorPathObj -> o.copy(rot = normalizeAngle(o.rot + deltaRad))
        }
    }

    fun flipObjectHorizontal(o: DesktopVectorObject): DesktopVectorObject = when (o) {
        is DesktopLineObj -> {
            val cx = (o.x1 + o.x2) / 2f
            o.copy(x1 = round(2f * cx - o.x1), x2 = round(2f * cx - o.x2))
        }
        is DesktopCurveObj -> {
            val mx = (min(o.x1, min(o.cx, o.x2)) + max(o.x1, max(o.cx, o.x2))) / 2f
            o.copy(x1 = round(2f * mx - o.x1), cx = round(2f * mx - o.cx), x2 = round(2f * mx - o.x2))
        }
        is DesktopRectObj -> o.copy(rot = normalizeAngle(-o.rot))
        is DesktopEllipseObj -> o.copy(rot = normalizeAngle(-o.rot))
        is DesktopTriangleObj -> o.copy(rot = normalizeAngle(-o.rot))
        is DesktopFreehandObj -> o.copy(rot = normalizeAngle(-o.rot), pts = o.pts.map { DesktopVec2(2f * o.origCx - it.x, it.y) })
        is DesktopImageOverlayObj -> o.copy(rot = normalizeAngle(-o.rot), flippedX = !o.flippedX)
        is DesktopVectorPathObj -> o.copy(rot = normalizeAngle(-o.rot), flippedX = !o.flippedX)
    }

    fun flipObjectVertical(o: DesktopVectorObject): DesktopVectorObject = when (o) {
        is DesktopLineObj -> {
            val cy = (o.y1 + o.y2) / 2f
            o.copy(y1 = round(2f * cy - o.y1), y2 = round(2f * cy - o.y2))
        }
        is DesktopCurveObj -> {
            val my = (min(o.y1, min(o.cy, o.y2)) + max(o.y1, max(o.cy, o.y2))) / 2f
            o.copy(y1 = round(2f * my - o.y1), cy = round(2f * my - o.cy), y2 = round(2f * my - o.y2))
        }
        is DesktopRectObj -> o.copy(rot = normalizeAngle(-o.rot))
        is DesktopEllipseObj -> o.copy(rot = normalizeAngle(-o.rot))
        is DesktopTriangleObj -> o.copy(rot = normalizeAngle(PI.toFloat() - o.rot))
        is DesktopFreehandObj -> o.copy(rot = normalizeAngle(-o.rot), pts = o.pts.map { DesktopVec2(it.x, 2f * o.origCy - it.y) })
        is DesktopImageOverlayObj -> o.copy(rot = normalizeAngle(-o.rot), flippedY = !o.flippedY)
        is DesktopVectorPathObj -> o.copy(rot = normalizeAngle(-o.rot), flippedY = !o.flippedY)
    }

    data class EndpointSnapMatch(
        val targetObjId: Int,
        val targetHandleId: String,
        val x: Float,
        val y: Float,
        val distance: Float,
    )

    fun collectConnectableEndpoints(objects: List<DesktopVectorObject>, excludeObjId: Int = -1): List<EndpointSnapMatch> {
        val result = ArrayList<EndpointSnapMatch>()
        for (o in objects) {
            if (o.hidden || o.id == excludeObjId) continue
            when (o) {
                is DesktopCurveObj -> {
                    result.add(EndpointSnapMatch(o.id, "p1", o.x1, o.y1, 0f))
                    result.add(EndpointSnapMatch(o.id, "p2", o.x2, o.y2, 0f))
                }
                is DesktopLineObj -> {
                    result.add(EndpointSnapMatch(o.id, "p1", o.x1, o.y1, 0f))
                    result.add(EndpointSnapMatch(o.id, "p2", o.x2, o.y2, 0f))
                }
                else -> Unit
            }
        }
        return result
    }

    fun findNearestCurveEndpoint(
        x: Float,
        y: Float,
        objects: List<DesktopVectorObject>,
        excludeObjId: Int,
        maxDistImg: Float,
    ): EndpointSnapMatch? {
        if (maxDistImg <= 0f) return null
        var best: EndpointSnapMatch? = null
        var bestDist = maxDistImg
        for (ep in collectConnectableEndpoints(objects, excludeObjId)) {
            val d = hypot((x - ep.x).toDouble(), (y - ep.y).toDouble()).toFloat()
            if (d <= bestDist) {
                bestDist = d
                best = ep.copy(distance = d)
            }
        }
        return best
    }

    fun getEndpointCoords(o: DesktopVectorObject, handleId: String): DesktopVec2? = when (o) {
        is DesktopLineObj -> when (handleId) { "p1" -> DesktopVec2(o.x1, o.y1); "p2" -> DesktopVec2(o.x2, o.y2); else -> null }
        is DesktopCurveObj -> when (handleId) { "p1" -> DesktopVec2(o.x1, o.y1); "p2" -> DesktopVec2(o.x2, o.y2); else -> null }
        else -> null
    }

    fun withEndpointCoords(o: DesktopVectorObject, handleId: String, x: Float, y: Float): DesktopVectorObject = when (o) {
        is DesktopLineObj -> when (handleId) { "p1" -> o.copy(x1 = x, y1 = y); "p2" -> o.copy(x2 = x, y2 = y); else -> o }
        is DesktopCurveObj -> when (handleId) { "p1" -> o.copy(x1 = x, y1 = y); "p2" -> o.copy(x2 = x, y2 = y); else -> o }
        else -> o
    }

    fun computeObjectBounds(o: DesktopVectorObject): DesktopRectFBounds = when (o) {
        is DesktopLineObj -> DesktopRectFBounds(min(o.x1, o.x2), min(o.y1, o.y2), max(o.x1, o.x2), max(o.y1, o.y2))
        is DesktopCurveObj -> {
            var minX = min(o.x1, o.x2); var maxX = max(o.x1, o.x2)
            var minY = min(o.y1, o.y2); var maxY = max(o.y1, o.y2)
            for (i in 1..31) {
                val t = i / 32f; val mt = 1f - t
                val x = mt * mt * o.x1 + 2f * mt * t * o.cx + t * t * o.x2
                val y = mt * mt * o.y1 + 2f * mt * t * o.cy + t * t * o.y2
                if (x < minX) minX = x; if (x > maxX) maxX = x
                if (y < minY) minY = y; if (y > maxY) maxY = y
            }
            DesktopRectFBounds(minX, minY, maxX, maxY)
        }
        is DesktopFreehandObj -> {
            val pts = getTransformedPoints(o)
            if (pts.isEmpty()) DesktopRectFBounds(o.x, o.y, o.x + o.w, o.y + o.h)
            else {
                var minX = Float.POSITIVE_INFINITY; var maxX = Float.NEGATIVE_INFINITY
                var minY = Float.POSITIVE_INFINITY; var maxY = Float.NEGATIVE_INFINITY
                for (p in pts) {
                    if (p.x < minX) minX = p.x; if (p.x > maxX) maxX = p.x
                    if (p.y < minY) minY = p.y; if (p.y > maxY) maxY = p.y
                }
                DesktopRectFBounds(minX, minY, maxX, maxY)
            }
        }
        is DesktopBoxVectorObject -> {
            if (abs(o.rot) < 1e-3f) {
                DesktopRectFBounds(min(o.x, o.x + o.w), min(o.y, o.y + o.h), max(o.x, o.x + o.w), max(o.y, o.y + o.h))
            } else {
                val cx = o.x + o.w / 2f; val cy = o.y + o.h / 2f
                val hw = o.w / 2f; val hh = o.h / 2f
                val cosR = cos(o.rot.toDouble()).toFloat(); val sinR = sin(o.rot.toDouble()).toFloat()
                val corners = listOf(
                    DesktopVec2(cx - hw * cosR + hh * sinR, cy - hw * sinR - hh * cosR),
                    DesktopVec2(cx + hw * cosR + hh * sinR, cy + hw * sinR - hh * cosR),
                    DesktopVec2(cx + hw * cosR - hh * sinR, cy + hw * sinR + hh * cosR),
                    DesktopVec2(cx - hw * cosR - hh * sinR, cy - hw * sinR + hh * cosR),
                )
                DesktopRectFBounds(corners.minOf { it.x }, corners.minOf { it.y }, corners.maxOf { it.x }, corners.maxOf { it.y })
            }
        }
    }

    fun computeCombinedBounds(objects: List<DesktopVectorObject>): DesktopRectFBounds? {
        if (objects.isEmpty()) return null
        var minX = Float.POSITIVE_INFINITY; var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY; var maxY = Float.NEGATIVE_INFINITY
        for (o in objects) {
            val b = computeObjectBounds(o)
            if (b.left < minX) minX = b.left; if (b.top < minY) minY = b.top
            if (b.right > maxX) maxX = b.right; if (b.bottom > maxY) maxY = b.bottom
        }
        return DesktopRectFBounds(minX, minY, maxX, maxY)
    }

    fun computeNeedlesAndCourses(o: DesktopVectorObject): Pair<Int, Int> = when (o) {
        is DesktopLineObj -> max(if (abs(o.x2 - o.x1).roundToInt() == 0) o.strokeWidth else abs(o.x2 - o.x1).roundToInt(), 1) to
            max(if (abs(o.y2 - o.y1).roundToInt() == 0) o.strokeWidth else abs(o.y2 - o.y1).roundToInt(), 1)
        is DesktopCurveObj -> {
            val b = computeObjectBounds(o)
            max(o.strokeWidth, b.width.roundToInt()).coerceAtLeast(1) to max(o.strokeWidth, b.height.roundToInt()).coerceAtLeast(1)
        }
        is DesktopBoxVectorObject -> {
            if (abs(o.rot) < 1e-3f) abs(o.w).roundToInt().coerceAtLeast(1) to abs(o.h).roundToInt().coerceAtLeast(1)
            else {
                val b = computeObjectBounds(o)
                b.width.roundToInt().coerceAtLeast(1) to b.height.roundToInt().coerceAtLeast(1)
            }
        }
    }

    private fun segmentsIntersect(ax: Float, ay: Float, bx: Float, by: Float, cx: Float, cy: Float, dx: Float, dy: Float): Boolean {
        fun orient(px: Float, py: Float, qx: Float, qy: Float, rx: Float, ry: Float) = (qx - px) * (ry - py) - (qy - py) * (rx - px)
        fun onSeg(px: Float, py: Float, qx: Float, qy: Float, rx: Float, ry: Float) =
            qx <= max(px, rx) + 1e-3f && qx + 1e-3f >= min(px, rx) && qy <= max(py, ry) + 1e-3f && qy + 1e-3f >= min(py, ry)
        val o1 = orient(ax, ay, bx, by, cx, cy); val o2 = orient(ax, ay, bx, by, dx, dy)
        val o3 = orient(cx, cy, dx, dy, ax, ay); val o4 = orient(cx, cy, dx, dy, bx, by)
        if ((o1 > 0f && o2 < 0f || o1 < 0f && o2 > 0f) && (o3 > 0f && o4 < 0f || o3 < 0f && o4 > 0f)) return true
        return (abs(o1) <= 1e-3f && onSeg(ax, ay, cx, cy, bx, by)) ||
            (abs(o2) <= 1e-3f && onSeg(ax, ay, dx, dy, bx, by)) ||
            (abs(o3) <= 1e-3f && onSeg(cx, cy, ax, ay, dx, dy)) ||
            (abs(o4) <= 1e-3f && onSeg(cx, cy, bx, by, dx, dy))
    }

    private fun segmentIntersectsRect(x1: Float, y1: Float, x2: Float, y2: Float, left: Float, top: Float, right: Float, bottom: Float, pad: Float): Boolean {
        val l = left - pad; val t = top - pad; val r = right + pad; val b = bottom + pad
        if ((x1 in l..r && y1 in t..b) || (x2 in l..r && y2 in t..b)) return true
        if (max(x1, x2) < l || min(x1, x2) > r || max(y1, y2) < t || min(y1, y2) > b) return false
        return segmentsIntersect(x1, y1, x2, y2, l, t, r, t) ||
            segmentsIntersect(x1, y1, x2, y2, r, t, r, b) ||
            segmentsIntersect(x1, y1, x2, y2, r, b, l, b) ||
            segmentsIntersect(x1, y1, x2, y2, l, b, l, t)
    }

    fun findObjectsIntersectingRect(objects: List<DesktopVectorObject>, left: Float, top: Float, right: Float, bottom: Float): List<DesktopVectorObject> {
        val l = min(left, right); val r = max(left, right)
        val t = min(top, bottom); val b = max(top, bottom)
        return objects.filter { o ->
            if (o.hidden || o.locked) return@filter false
            val pad = o.strokeWidth / 2f
            when (o) {
                is DesktopLineObj -> segmentIntersectsRect(o.x1, o.y1, o.x2, o.y2, l, t, r, b, pad)
                is DesktopCurveObj -> {
                    var px = o.x1; var py = o.y1; var hit = false
                    for (i in 1..32) {
                        val u = i / 32f; val mu = 1f - u
                        val nx = mu * mu * o.x1 + 2f * mu * u * o.cx + u * u * o.x2
                        val ny = mu * mu * o.y1 + 2f * mu * u * o.cy + u * u * o.y2
                        if (segmentIntersectsRect(px, py, nx, ny, l, t, r, b, pad)) { hit = true; break }
                        px = nx; py = ny
                    }
                    hit
                }
                is DesktopFreehandObj -> {
                    val pts = getTransformedPoints(o)
                    if (pts.isEmpty()) false
                    else if (pts.size == 1) pts[0].x in (l - pad)..(r + pad) && pts[0].y in (t - pad)..(b + pad)
                    else (1 until pts.size).any { segmentIntersectsRect(pts[it - 1].x, pts[it - 1].y, pts[it].x, pts[it].y, l, t, r, b, pad) }
                }
                is DesktopBoxVectorObject -> computeObjectBounds(o).intersects(l, t, r, b)
            }
        }
    }

    fun rotateObjectsAroundCenter(objects: List<DesktopVectorObject>, deltaRad: Float): List<DesktopVectorObject> {
        if (objects.isEmpty()) return objects
        if (objects.size == 1) return listOf(rotateObject(objects[0], deltaRad))
        val bounds = computeCombinedBounds(objects) ?: return objects
        val gcx = bounds.centerX; val gcy = bounds.centerY
        val cosR = cos(deltaRad.toDouble()).toFloat(); val sinR = sin(deltaRad.toDouble()).toFloat()
        val isQuarterTurn = abs(abs(deltaRad) - (PI / 2.0).toFloat()) < 1e-3f
        return objects.map { o ->
            when (o) {
                is DesktopLineObj -> {
                    val p1 = rotatePoint(o.x1, o.y1, gcx, gcy, cosR, sinR)
                    val p2 = rotatePoint(o.x2, o.y2, gcx, gcy, cosR, sinR)
                    o.copy(x1 = p1.x, y1 = p1.y, x2 = p2.x, y2 = p2.y)
                }
                is DesktopCurveObj -> {
                    val p1 = rotatePoint(o.x1, o.y1, gcx, gcy, cosR, sinR)
                    val pc = rotatePoint(o.cx, o.cy, gcx, gcy, cosR, sinR)
                    val p2 = rotatePoint(o.x2, o.y2, gcx, gcy, cosR, sinR)
                    o.copy(x1 = p1.x, y1 = p1.y, cx = pc.x, cy = pc.y, x2 = p2.x, y2 = p2.y)
                }
                is DesktopBoxVectorObject -> {
                    val newCenter = rotatePoint(o.x + o.w / 2f, o.y + o.h / 2f, gcx, gcy, cosR, sinR)
                    if (isQuarterTurn && abs(o.rot) < 1e-3f && (o is DesktopRectObj || o is DesktopEllipseObj)) {
                        o.withBox(round(newCenter.x - o.h / 2f), round(newCenter.y - o.w / 2f), o.h, o.w, 0f)
                    } else {
                        o.withBox(round(newCenter.x - o.w / 2f), round(newCenter.y - o.h / 2f), o.w, o.h, normalizeAngle(o.rot + deltaRad))
                    }
                }
            }
        }
    }

    fun flipObjectsHorizontalAroundCenter(objects: List<DesktopVectorObject>): List<DesktopVectorObject> {
        if (objects.isEmpty()) return objects
        if (objects.size == 1) return listOf(flipObjectHorizontal(objects[0]))
        val gcx = computeCombinedBounds(objects)?.centerX ?: return objects
        return objects.map { o ->
            when (o) {
                is DesktopLineObj -> o.copy(x1 = round(2f * gcx - o.x1), x2 = round(2f * gcx - o.x2))
                is DesktopCurveObj -> o.copy(x1 = round(2f * gcx - o.x1), cx = round(2f * gcx - o.cx), x2 = round(2f * gcx - o.x2))
                is DesktopBoxVectorObject -> {
                    val flipped = flipObjectHorizontal(o) as DesktopBoxVectorObject
                    val newCx = round(2f * gcx - (o.x + o.w / 2f))
                    flipped.withBox(round(newCx - o.w / 2f), o.y, o.w, o.h, flipped.rot)
                }
            }
        }
    }

    fun flipObjectsVerticalAroundCenter(objects: List<DesktopVectorObject>): List<DesktopVectorObject> {
        if (objects.isEmpty()) return objects
        if (objects.size == 1) return listOf(flipObjectVertical(objects[0]))
        val gcy = computeCombinedBounds(objects)?.centerY ?: return objects
        return objects.map { o ->
            when (o) {
                is DesktopLineObj -> o.copy(y1 = round(2f * gcy - o.y1), y2 = round(2f * gcy - o.y2))
                is DesktopCurveObj -> o.copy(y1 = round(2f * gcy - o.y1), cy = round(2f * gcy - o.cy), y2 = round(2f * gcy - o.y2))
                is DesktopBoxVectorObject -> {
                    val flipped = flipObjectVertical(o) as DesktopBoxVectorObject
                    val newCy = round(2f * gcy - (o.y + o.h / 2f))
                    flipped.withBox(o.x, round(newCy - o.h / 2f), o.w, o.h, flipped.rot)
                }
            }
        }
    }

    fun findJointConnectedIds(seedIds: Set<Int>, joints: List<DesktopEndpointJoint>, validIds: Set<Int>): Set<Int> {
        val visited = LinkedHashSet<Int>()
        val queue = ArrayDeque<Int>()
        for (id in seedIds) if (id in validIds && visited.add(id)) queue.addLast(id)
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            for (j in joints) {
                val other = when { j.objAId == cur -> j.objBId; j.objBId == cur -> j.objAId; else -> null } ?: continue
                if (other in validIds && visited.add(other)) queue.addLast(other)
            }
        }
        return visited
    }
}
