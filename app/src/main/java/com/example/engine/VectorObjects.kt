package com.example.engine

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

enum class DrawTool {
    SELECT,
    AREA_SELECT, // Rectangular or full-canvas area selection (Copy on move/transform, 2s hold = Cut to transparent)
    PAN,
    LINE,
    CURVE,
    RECT,
    ELLIPSE,
    TRIANGLE,
    FREEHAND,
    EYEDROPPER,
    CONTOUR,     // Contorno de un color pintado con OTRO color (v7): tap = elegir color objetivo y abrir su modal
    FILL,        // Contiguous area flood fill
    FILL_COLOR,  // Global color replace across entire BMP
}

enum class MirrorMode {
    NONE,
    FACE,      // 360|360 inside ESPALDA [0..W/2] or FRENTE [W/2..W]
    CYLINDER,  // 720|720 across full cylinder [0..W]
}

enum class HandleKind {
    POINT,
    CONTROL,
    SCALE,
    ROTATE,
}

data class Vec2(val x: Float, val y: Float)

data class SelectionHandle(
    val id: String,
    val x: Float,
    val y: Float,
    val kind: HandleKind,
)

sealed interface VectorObject {
    val id: Int
    val colorIdx: Int
    val strokeWidth: Int
    val locked: Boolean
    val hidden: Boolean
    val groupId: Int?
    val patternFill: PatternFillSpec?

    val displayName: String

    fun withColorIdx(newIdx: Int): VectorObject
    fun withStrokeWidth(newWidth: Int): VectorObject
    fun withLocked(newLocked: Boolean): VectorObject
    fun withHidden(newHidden: Boolean): VectorObject
    fun withGroupId(newGroupId: Int?): VectorObject
    fun withFilled(newFilled: Boolean): VectorObject
    fun withPatternFill(newPattern: PatternFillSpec?): VectorObject
    fun translated(dx: Float, dy: Float): VectorObject
    fun duplicated(newId: Int, offset: Float = 24f): VectorObject
}

data class EndpointJoint(
    val id: Int,
    val objAId: Int,
    val handleA: String, // "p1" or "p2"
    val objBId: Int,
    val handleB: String, // "p1" or "p2"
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

data class RectFBounds(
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

data class LineObj(
    override val id: Int,
    override val colorIdx: Int,
    override val strokeWidth: Int,
    override val locked: Boolean = false,
    override val hidden: Boolean = false,
    override val groupId: Int? = null,
    override val patternFill: PatternFillSpec? = null,
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
) : VectorObject {
    override val displayName: String get() = "Línea"
    override fun withColorIdx(newIdx: Int) = copy(colorIdx = newIdx)
    override fun withStrokeWidth(newWidth: Int) = copy(strokeWidth = newWidth)
    override fun withLocked(newLocked: Boolean) = copy(locked = newLocked)
    override fun withHidden(newHidden: Boolean) = copy(hidden = newHidden)
    override fun withGroupId(newGroupId: Int?) = copy(groupId = newGroupId)
    override fun withFilled(newFilled: Boolean) = this
    override fun withPatternFill(newPattern: PatternFillSpec?) = copy(patternFill = newPattern)
    override fun translated(dx: Float, dy: Float) = copy(x1 = x1 + dx, y1 = y1 + dy, x2 = x2 + dx, y2 = y2 + dy)
    override fun duplicated(newId: Int, offset: Float) = copy(
        id = newId,
        locked = false,
        groupId = null,
        x1 = x1 + offset,
        y1 = y1 + offset,
        x2 = x2 + offset,
        y2 = y2 + offset,
    )
}

data class CurveObj(
    override val id: Int,
    override val colorIdx: Int,
    override val strokeWidth: Int,
    override val locked: Boolean = false,
    override val hidden: Boolean = false,
    override val groupId: Int? = null,
    override val patternFill: PatternFillSpec? = null,
    val x1: Float,
    val y1: Float,
    val cx: Float,
    val cy: Float,
    val x2: Float,
    val y2: Float,
) : VectorObject {
    override val displayName: String get() = "Curva"
    override fun withColorIdx(newIdx: Int) = copy(colorIdx = newIdx)
    override fun withStrokeWidth(newWidth: Int) = copy(strokeWidth = newWidth)
    override fun withLocked(newLocked: Boolean) = copy(locked = newLocked)
    override fun withHidden(newHidden: Boolean) = copy(hidden = newHidden)
    override fun withGroupId(newGroupId: Int?) = copy(groupId = newGroupId)
    override fun withFilled(newFilled: Boolean) = this
    override fun withPatternFill(newPattern: PatternFillSpec?) = copy(patternFill = newPattern)
    override fun translated(dx: Float, dy: Float) = copy(
        x1 = x1 + dx,
        y1 = y1 + dy,
        cx = cx + dx,
        cy = cy + dy,
        x2 = x2 + dx,
        y2 = y2 + dy,
    )
    override fun duplicated(newId: Int, offset: Float) = copy(
        id = newId,
        locked = false,
        groupId = null,
        x1 = x1 + offset,
        y1 = y1 + offset,
        cx = cx + offset,
        cy = cy + offset,
        x2 = x2 + offset,
        y2 = y2 + offset,
    )
}

sealed interface BoxVectorObject : VectorObject {
    val x: Float
    val y: Float
    val w: Float
    val h: Float
    val rot: Float
    fun withBox(x: Float, y: Float, w: Float, h: Float, rot: Float = this.rot): BoxVectorObject
}

data class RectObj(
    override val id: Int,
    override val colorIdx: Int,
    override val strokeWidth: Int,
    val filled: Boolean = false,
    override val locked: Boolean = false,
    override val hidden: Boolean = false,
    override val groupId: Int? = null,
    override val patternFill: PatternFillSpec? = null,
    override val x: Float,
    override val y: Float,
    override val w: Float,
    override val h: Float,
    override val rot: Float = 0f,
) : BoxVectorObject {
    override val displayName: String get() = "Rectángulo"
    override fun withColorIdx(newIdx: Int) = copy(colorIdx = newIdx)
    override fun withStrokeWidth(newWidth: Int) = copy(strokeWidth = newWidth)
    override fun withLocked(newLocked: Boolean) = copy(locked = newLocked)
    override fun withHidden(newHidden: Boolean) = copy(hidden = newHidden)
    override fun withGroupId(newGroupId: Int?) = copy(groupId = newGroupId)
    override fun withFilled(newFilled: Boolean) = copy(filled = newFilled)
    override fun withPatternFill(newPattern: PatternFillSpec?) = copy(patternFill = newPattern)
    override fun translated(dx: Float, dy: Float) = copy(x = x + dx, y = y + dy)
    override fun duplicated(newId: Int, offset: Float) = copy(id = newId, locked = false, groupId = null, x = x + offset, y = y + offset)
    override fun withBox(x: Float, y: Float, w: Float, h: Float, rot: Float) = copy(x = x, y = y, w = w, h = h, rot = rot)
}

data class EllipseObj(
    override val id: Int,
    override val colorIdx: Int,
    override val strokeWidth: Int,
    val filled: Boolean = false,
    override val locked: Boolean = false,
    override val hidden: Boolean = false,
    override val groupId: Int? = null,
    override val patternFill: PatternFillSpec? = null,
    override val x: Float,
    override val y: Float,
    override val w: Float,
    override val h: Float,
    override val rot: Float = 0f,
) : BoxVectorObject {
    override val displayName: String get() = "Elipse"
    override fun withColorIdx(newIdx: Int) = copy(colorIdx = newIdx)
    override fun withStrokeWidth(newWidth: Int) = copy(strokeWidth = newWidth)
    override fun withLocked(newLocked: Boolean) = copy(locked = newLocked)
    override fun withHidden(newHidden: Boolean) = copy(hidden = newHidden)
    override fun withGroupId(newGroupId: Int?) = copy(groupId = newGroupId)
    override fun withFilled(newFilled: Boolean) = copy(filled = newFilled)
    override fun withPatternFill(newPattern: PatternFillSpec?) = copy(patternFill = newPattern)
    override fun translated(dx: Float, dy: Float) = copy(x = x + dx, y = y + dy)
    override fun duplicated(newId: Int, offset: Float) = copy(id = newId, locked = false, groupId = null, x = x + offset, y = y + offset)
    override fun withBox(x: Float, y: Float, w: Float, h: Float, rot: Float) = copy(x = x, y = y, w = w, h = h, rot = rot)
}

data class TriangleObj(
    override val id: Int,
    override val colorIdx: Int,
    override val strokeWidth: Int,
    val filled: Boolean = false,
    override val locked: Boolean = false,
    override val hidden: Boolean = false,
    override val groupId: Int? = null,
    override val patternFill: PatternFillSpec? = null,
    override val x: Float,
    override val y: Float,
    override val w: Float,
    override val h: Float,
    override val rot: Float = 0f,
) : BoxVectorObject {
    override val displayName: String get() = "Triángulo"
    override fun withColorIdx(newIdx: Int) = copy(colorIdx = newIdx)
    override fun withStrokeWidth(newWidth: Int) = copy(strokeWidth = newWidth)
    override fun withLocked(newLocked: Boolean) = copy(locked = newLocked)
    override fun withHidden(newHidden: Boolean) = copy(hidden = newHidden)
    override fun withGroupId(newGroupId: Int?) = copy(groupId = newGroupId)
    override fun withFilled(newFilled: Boolean) = copy(filled = newFilled)
    override fun withPatternFill(newPattern: PatternFillSpec?) = copy(patternFill = newPattern)
    override fun translated(dx: Float, dy: Float) = copy(x = x + dx, y = y + dy)
    override fun duplicated(newId: Int, offset: Float) = copy(id = newId, locked = false, groupId = null, x = x + offset, y = y + offset)
    override fun withBox(x: Float, y: Float, w: Float, h: Float, rot: Float) = copy(x = x, y = y, w = w, h = h, rot = rot)
}

data class FreehandObj(
    override val id: Int,
    override val colorIdx: Int,
    override val strokeWidth: Int,
    override val locked: Boolean = false,
    override val hidden: Boolean = false,
    override val groupId: Int? = null,
    override val patternFill: PatternFillSpec? = null,
    val pts: List<Vec2>,
    override val x: Float,
    override val y: Float,
    override val w: Float,
    override val h: Float,
    override val rot: Float = 0f,
    val origCx: Float,
    val origCy: Float,
    val origW: Float,
    val origH: Float,
) : BoxVectorObject {
    override val displayName: String get() = "Trazo"
    override fun withColorIdx(newIdx: Int) = copy(colorIdx = newIdx)
    override fun withStrokeWidth(newWidth: Int) = copy(strokeWidth = newWidth)
    override fun withLocked(newLocked: Boolean) = copy(locked = newLocked)
    override fun withHidden(newHidden: Boolean) = copy(hidden = newHidden)
    override fun withGroupId(newGroupId: Int?) = copy(groupId = newGroupId)
    override fun withFilled(newFilled: Boolean) = this
    override fun withPatternFill(newPattern: PatternFillSpec?) = copy(patternFill = newPattern)
    override fun translated(dx: Float, dy: Float) = copy(x = x + dx, y = y + dy)
    override fun duplicated(newId: Int, offset: Float) = copy(id = newId, locked = false, groupId = null, x = x + offset, y = y + offset)
    override fun withBox(x: Float, y: Float, w: Float, h: Float, rot: Float) = copy(x = x, y = y, w = w, h = h, rot = rot)
}

/**
 * Imported image (PNG / JPG / BMP) placed on top of the base BMP with per-color transparency,
 * horizontal/vertical stretch handles, rotation, numeric dimensions, and 2-second hold to save as Pattern.
 */
data class ImageOverlayObj(
    override val id: Int,
    val name: String,
    override val colorIdx: Int,
    override val strokeWidth: Int = 1,
    override val locked: Boolean = false,
    override val hidden: Boolean = false,
    override val groupId: Int? = null,
    override val patternFill: PatternFillSpec? = null,
    val srcWidth: Int,
    val srcHeight: Int,
    val slotMap: ByteArray,
    val slots: List<OverlayColorSlot>,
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
) : BoxVectorObject {
    override val displayName: String get() = "Imagen"

    override fun withColorIdx(newIdx: Int): VectorObject {
        // When user taps a palette color while an overlay has a single visible slot, recolor it instantly!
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

    fun withUpdatedSlots(updatedSlots: List<OverlayColorSlot>): ImageOverlayObj {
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
    override fun withPatternFill(newPattern: PatternFillSpec?) = this
    override fun translated(dx: Float, dy: Float) = copy(x = x + dx, y = y + dy)
    override fun duplicated(newId: Int, offset: Float) = copy(id = newId, locked = false, groupId = null, x = x + offset, y = y + offset)
    override fun withBox(x: Float, y: Float, w: Float, h: Float, rot: Float) = copy(x = x, y = y, w = w, h = h, rot = rot)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ImageOverlayObj) return false
        return id == other.id &&
            name == other.name &&
            colorIdx == other.colorIdx &&
            locked == other.locked &&
            hidden == other.hidden &&
            groupId == other.groupId &&
            srcWidth == other.srcWidth &&
            srcHeight == other.srcHeight &&
            version == other.version &&
            flippedX == other.flippedX &&
            flippedY == other.flippedY &&
            previewAlpha == other.previewAlpha &&
            x == other.x &&
            y == other.y &&
            w == other.w &&
            h == other.h &&
            rot == other.rot &&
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

/**
 * One segment inside a closed or open vector contour subpath.
 * Coordinates are in local source space [0..origW] x [0..origH].
 * If [isCubic] is true, draws a cubic Bézier curve using (c1x, c1y) and (c2x, c2y) to (x, y).
 * Otherwise draws a straight line segment to (x, y).
 */
data class PathSegment(
    val x: Float,
    val y: Float,
    val c1x: Float = x,
    val c1y: Float = y,
    val c2x: Float = x,
    val c2y: Float = y,
    val isCubic: Boolean = false,
)

data class VectorSubpath(
    val startX: Float,
    val startY: Float,
    val segments: List<PathSegment>,
    val closed: Boolean = true,
)

/**
 * Scalable, rotatable cubic Bézier vector object produced by the CorelDRAW-style Vectorizer
 * (or contour tracing). Uses Even-Odd fill rule so inner holes cut out cleanly, supports
 * 1-tap Photon recoloring, StitchPattern fills, and pixel-exact zero-AA rasterization.
 */
data class VectorPathObj(
    override val id: Int,
    val name: String = "Vector",
    override val colorIdx: Int,
    override val strokeWidth: Int = 2,
    val filled: Boolean = true,
    override val locked: Boolean = false,
    override val hidden: Boolean = false,
    override val groupId: Int? = null,
    override val patternFill: PatternFillSpec? = null,
    val subpaths: List<VectorSubpath>,
    override val x: Float,
    override val y: Float,
    override val w: Float,
    override val h: Float,
    override val rot: Float = 0f,
    val origW: Float,
    val origH: Float,
    val flippedX: Boolean = false,
    val flippedY: Boolean = false,
) : BoxVectorObject {
    override val displayName: String get() = name
    override fun withColorIdx(newIdx: Int) = copy(colorIdx = newIdx)
    override fun withStrokeWidth(newWidth: Int) = copy(strokeWidth = newWidth)
    override fun withLocked(newLocked: Boolean) = copy(locked = newLocked)
    override fun withHidden(newHidden: Boolean) = copy(hidden = newHidden)
    override fun withGroupId(newGroupId: Int?) = copy(groupId = newGroupId)
    override fun withFilled(newFilled: Boolean) = copy(filled = newFilled)
    override fun withPatternFill(newPattern: PatternFillSpec?) = copy(patternFill = newPattern)
    override fun translated(dx: Float, dy: Float) = copy(x = x + dx, y = y + dy)
    override fun duplicated(newId: Int, offset: Float) = copy(
        id = newId,
        locked = false,
        groupId = null,
        x = x + offset,
        y = y + offset,
    )
    override fun withBox(x: Float, y: Float, w: Float, h: Float, rot: Float) =
        copy(x = x, y = y, w = w, h = h, rot = rot)
}

enum class RectExtendMode {
    FULL_HEIGHT,
    FULL_WIDTH,
    BOTH,
}

object VectorGeometry {

    fun transformPathPoint(o: VectorPathObj, px: Float, py: Float): Vec2 {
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
        return Vec2(
            x = cx + lx * cosR - ly * sinR,
            y = cy + lx * sinR + ly * cosR,
        )
    }

    fun getTransformedPoints(o: FreehandObj): List<Vec2> {
        val cx = o.x + o.w / 2f
        val cy = o.y + o.h / 2f
        val cosR = cos(o.rot.toDouble()).toFloat()
        val sinR = sin(o.rot.toDouble()).toFloat()
        val sx = o.w / max(1f, o.origW)
        val sy = o.h / max(1f, o.origH)
        return o.pts.map { pt ->
            val lx = (pt.x - o.origCx) * sx
            val ly = (pt.y - o.origCy) * sy
            Vec2(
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
        o: VectorObject,
        px: Float,
        py: Float,
        tolImg: Float,
        ignoreLocked: Boolean = false,
    ): Boolean {
        if (o.hidden || (!ignoreLocked && o.locked)) return false
        val pad = max(tolImg, o.strokeWidth / 2f + tolImg * 0.5f)
        return when (o) {
            is LineObj -> distToSegment(px, py, o.x1, o.y1, o.x2, o.y2) <= pad
            is CurveObj -> {
                var prevX = o.x1
                var prevY = o.y1
                for (i in 1..24) {
                    val t = i / 24f
                    val mt = 1f - t
                    val x = mt * mt * o.x1 + 2f * mt * t * o.cx + t * t * o.x2
                    val y = mt * mt * o.y1 + 2f * mt * t * o.cy + t * t * o.y2
                    if (distToSegment(px, py, prevX, prevY, x, y) <= pad) return true
                    prevX = x
                    prevY = y
                }
                false
            }
            is FreehandObj -> {
                val pts = getTransformedPoints(o)
                if (pts.size == 1) {
                    hypot((px - pts[0].x).toDouble(), (py - pts[0].y).toDouble()).toFloat() <= pad
                } else {
                    for (i in 1 until pts.size) {
                        if (distToSegment(px, py, pts[i - 1].x, pts[i - 1].y, pts[i].x, pts[i].y) <= pad) {
                            return true
                        }
                    }
                    false
                }
            }
            is BoxVectorObject -> {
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

    fun getSelectionHandles(o: VectorObject, zoom: Float): List<SelectionHandle> {
        if (o.locked || o.hidden) return emptyList()
        return when (o) {
            is LineObj -> listOf(
                SelectionHandle("p1", o.x1, o.y1, HandleKind.POINT),
                SelectionHandle("p2", o.x2, o.y2, HandleKind.POINT),
            )
            is CurveObj -> listOf(
                SelectionHandle("p1", o.x1, o.y1, HandleKind.POINT),
                SelectionHandle("pc", o.cx, o.cy, HandleKind.CONTROL),
                SelectionHandle("p2", o.x2, o.y2, HandleKind.POINT),
            )
            is BoxVectorObject -> {
                val cx = o.x + o.w / 2f
                val cy = o.y + o.h / 2f
                val hw = o.w / 2f
                val hh = o.h / 2f
                val cosR = cos(o.rot.toDouble()).toFloat()
                val sinR = sin(o.rot.toDouble()).toFloat()
                fun toW(lx: Float, ly: Float) = Vec2(cx + lx * cosR - ly * sinR, cy + lx * sinR + ly * cosR)
                val rotOffset = 36f / max(0.05f, zoom)
                val nw = toW(-hw, -hh)
                val n = toW(0f, -hh)
                val ne = toW(hw, -hh)
                val e = toW(hw, 0f)
                val se = toW(hw, hh)
                val s = toW(0f, hh)
                val sw = toW(-hw, hh)
                val w = toW(-hw, 0f)
                val rot = toW(0f, -hh - rotOffset)
                listOf(
                    SelectionHandle("nw", nw.x, nw.y, HandleKind.SCALE),
                    SelectionHandle("n", n.x, n.y, HandleKind.SCALE),
                    SelectionHandle("ne", ne.x, ne.y, HandleKind.SCALE),
                    SelectionHandle("e", e.x, e.y, HandleKind.SCALE),
                    SelectionHandle("se", se.x, se.y, HandleKind.SCALE),
                    SelectionHandle("s", s.x, s.y, HandleKind.SCALE),
                    SelectionHandle("sw", sw.x, sw.y, HandleKind.SCALE),
                    SelectionHandle("w", w.x, w.y, HandleKind.SCALE),
                    SelectionHandle("rot", rot.x, rot.y, HandleKind.ROTATE),
                )
            }
        }
    }

    fun applySnapAngle(x1: Float, y1: Float, x2: Float, y2: Float, enabled: Boolean): Vec2 {
        if (!enabled) return Vec2(x2, y2)
        val dx = (x2 - x1).toDouble()
        val dy = (y2 - y1).toDouble()
        val dist = hypot(dx, dy)
        val step = PI / 4.0
        val ang = round(atan2(dy, dx) / step) * step
        return Vec2(
            x = (x1 + cos(ang) * dist).toFloat(),
            y = (y1 + sin(ang) * dist).toFloat(),
        )
    }

    fun createMirroredCopy(
        o: VectorObject,
        newId: Int,
        canvasWidth: Int,
        mode: MirrorMode,
    ): VectorObject {
        val wf = canvasWidth.toFloat()
        val half = wf / 2f
        fun mirrorX(x: Float): Float = when (mode) {
            MirrorMode.CYLINDER -> wf - x
            MirrorMode.FACE, MirrorMode.NONE -> if (x < half) (half - x) else (wf + half - x)
        }

        return when (o) {
            is LineObj -> o.copy(id = newId, locked = false, groupId = null, x1 = mirrorX(o.x1), x2 = mirrorX(o.x2))
            is CurveObj -> o.copy(id = newId, locked = false, groupId = null, x1 = mirrorX(o.x1), cx = mirrorX(o.cx), x2 = mirrorX(o.x2))
            is FreehandObj -> {
                val cx = o.x + o.w / 2f
                o.copy(
                    id = newId,
                    locked = false,
                    groupId = null,
                    x = mirrorX(cx) - o.w / 2f,
                    rot = -o.rot,
                    pts = o.pts.map { p -> Vec2(2f * o.origCx - p.x, p.y) },
                )
            }
            is RectObj -> {
                val cx = o.x + o.w / 2f
                o.copy(id = newId, locked = false, groupId = null, x = mirrorX(cx) - o.w / 2f, rot = -o.rot)
            }
            is EllipseObj -> {
                val cx = o.x + o.w / 2f
                o.copy(id = newId, locked = false, groupId = null, x = mirrorX(cx) - o.w / 2f, rot = -o.rot)
            }
            is TriangleObj -> {
                val cx = o.x + o.w / 2f
                o.copy(id = newId, locked = false, groupId = null, x = mirrorX(cx) - o.w / 2f, rot = -o.rot)
            }
            is ImageOverlayObj -> {
                val cx = o.x + o.w / 2f
                o.copy(
                    id = newId,
                    locked = false,
                    groupId = null,
                    x = mirrorX(cx) - o.w / 2f,
                    rot = -o.rot,
                    flippedX = !o.flippedX,
                )
            }
            is VectorPathObj -> {
                val cx = o.x + o.w / 2f
                o.copy(
                    id = newId,
                    locked = false,
                    groupId = null,
                    x = mirrorX(cx) - o.w / 2f,
                    rot = -o.rot,
                    flippedX = !o.flippedX,
                )
            }
        }
    }

    fun scaleBoxObject(
        orig: BoxVectorObject,
        handleId: String,
        targetImg: Vec2,
    ): BoxVectorObject {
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

        return orig.withBox(
            x = round(newCx - newW / 2f),
            y = round(newCy - newH / 2f),
            w = round(newW),
            h = round(newH),
            rot = orig.rot,
        )
    }

    fun extendRect(
        rect: RectObj,
        canvasWidth: Int,
        canvasHeight: Int,
        mode: RectExtendMode,
    ): RectObj {
        val cw = max(1, canvasWidth).toFloat()
        val ch = max(1, canvasHeight).toFloat()
        return when (mode) {
            RectExtendMode.FULL_HEIGHT -> rect.copy(y = 0f, h = ch, rot = 0f)
            RectExtendMode.FULL_WIDTH -> rect.copy(x = 0f, w = cw, rot = 0f)
            RectExtendMode.BOTH -> rect.copy(x = 0f, y = 0f, w = cw, h = ch, rot = 0f)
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

    private fun rotatePoint(px: Float, py: Float, cx: Float, cy: Float, cosR: Float, sinR: Float): Vec2 {
        val dx = px - cx
        val dy = py - cy
        return Vec2(
            x = round(cx + dx * cosR - dy * sinR),
            y = round(cy + dx * sinR + dy * cosR),
        )
    }

    fun rotateObject(o: VectorObject, deltaRad: Float): VectorObject {
        val cosR = cos(deltaRad.toDouble()).toFloat()
        val sinR = sin(deltaRad.toDouble()).toFloat()
        val isQuarterTurn = abs(abs(deltaRad) - (PI / 2.0).toFloat()) < 1e-3f
        return when (o) {
            is LineObj -> {
                val cx = (o.x1 + o.x2) / 2f
                val cy = (o.y1 + o.y2) / 2f
                val p1 = rotatePoint(o.x1, o.y1, cx, cy, cosR, sinR)
                val p2 = rotatePoint(o.x2, o.y2, cx, cy, cosR, sinR)
                o.copy(x1 = p1.x, y1 = p1.y, x2 = p2.x, y2 = p2.y)
            }
            is CurveObj -> {
                val minX = min(o.x1, min(o.cx, o.x2))
                val maxX = max(o.x1, max(o.cx, o.x2))
                val minY = min(o.y1, min(o.cy, o.y2))
                val maxY = max(o.y1, max(o.cy, o.y2))
                val mx = (minX + maxX) / 2f
                val my = (minY + maxY) / 2f
                val p1 = rotatePoint(o.x1, o.y1, mx, my, cosR, sinR)
                val pc = rotatePoint(o.cx, o.cy, mx, my, cosR, sinR)
                val p2 = rotatePoint(o.x2, o.y2, mx, my, cosR, sinR)
                o.copy(x1 = p1.x, y1 = p1.y, cx = pc.x, cy = pc.y, x2 = p2.x, y2 = p2.y)
            }
            is RectObj -> {
                if (isQuarterTurn && abs(o.rot) < 1e-3f) {
                    val cx = o.x + o.w / 2f
                    val cy = o.y + o.h / 2f
                    val nw = o.h
                    val nh = o.w
                    o.copy(x = round(cx - nw / 2f), y = round(cy - nh / 2f), w = nw, h = nh, rot = 0f)
                } else {
                    o.copy(rot = normalizeAngle(o.rot + deltaRad))
                }
            }
            is EllipseObj -> {
                if (isQuarterTurn && abs(o.rot) < 1e-3f) {
                    val cx = o.x + o.w / 2f
                    val cy = o.y + o.h / 2f
                    val nw = o.h
                    val nh = o.w
                    o.copy(x = round(cx - nw / 2f), y = round(cy - nh / 2f), w = nw, h = nh, rot = 0f)
                } else {
                    o.copy(rot = normalizeAngle(o.rot + deltaRad))
                }
            }
            is TriangleObj -> o.copy(rot = normalizeAngle(o.rot + deltaRad))
            is FreehandObj -> o.copy(rot = normalizeAngle(o.rot + deltaRad))
            is ImageOverlayObj -> o.copy(rot = normalizeAngle(o.rot + deltaRad))
            is VectorPathObj -> o.copy(rot = normalizeAngle(o.rot + deltaRad))
        }
    }

    fun flipObjectHorizontal(o: VectorObject): VectorObject = when (o) {
        is LineObj -> {
            val cx = (o.x1 + o.x2) / 2f
            o.copy(x1 = round(2f * cx - o.x1), x2 = round(2f * cx - o.x2))
        }
        is CurveObj -> {
            val mx = (min(o.x1, min(o.cx, o.x2)) + max(o.x1, max(o.cx, o.x2))) / 2f
            o.copy(x1 = round(2f * mx - o.x1), cx = round(2f * mx - o.cx), x2 = round(2f * mx - o.x2))
        }
        is RectObj -> o.copy(rot = normalizeAngle(-o.rot))
        is EllipseObj -> o.copy(rot = normalizeAngle(-o.rot))
        is TriangleObj -> o.copy(rot = normalizeAngle(-o.rot))
        is FreehandObj -> o.copy(
            rot = normalizeAngle(-o.rot),
            pts = o.pts.map { p -> Vec2(2f * o.origCx - p.x, p.y) },
        )
        is ImageOverlayObj -> o.copy(
            rot = normalizeAngle(-o.rot),
            flippedX = !o.flippedX,
        )
        is VectorPathObj -> o.copy(
            rot = normalizeAngle(-o.rot),
            flippedX = !o.flippedX,
        )
    }

    fun flipObjectVertical(o: VectorObject): VectorObject = when (o) {
        is LineObj -> {
            val cy = (o.y1 + o.y2) / 2f
            o.copy(y1 = round(2f * cy - o.y1), y2 = round(2f * cy - o.y2))
        }
        is CurveObj -> {
            val my = (min(o.y1, min(o.cy, o.y2)) + max(o.y1, max(o.cy, o.y2))) / 2f
            o.copy(y1 = round(2f * my - o.y1), cy = round(2f * my - o.cy), y2 = round(2f * my - o.y2))
        }
        is RectObj -> o.copy(rot = normalizeAngle(-o.rot))
        is EllipseObj -> o.copy(rot = normalizeAngle(-o.rot))
        is TriangleObj -> o.copy(rot = normalizeAngle(PI.toFloat() - o.rot))
        is FreehandObj -> o.copy(
            rot = normalizeAngle(-o.rot),
            pts = o.pts.map { p -> Vec2(p.x, 2f * o.origCy - p.y) },
        )
        is ImageOverlayObj -> o.copy(
            rot = normalizeAngle(-o.rot),
            flippedY = !o.flippedY,
        )
        is VectorPathObj -> o.copy(
            rot = normalizeAngle(-o.rot),
            flippedY = !o.flippedY,
        )
    }

    data class EndpointSnapMatch(
        val targetObjId: Int,
        val targetHandleId: String,
        val x: Float,
        val y: Float,
        val distance: Float,
    )

    /**
     * Collects all visible connectable curve & line endpoints (excluding [excludeObjId])
     * so curves can snap and join cleanly end-to-end.
     */
    fun collectConnectableEndpoints(
        objects: List<VectorObject>,
        excludeObjId: Int = -1,
    ): List<EndpointSnapMatch> {
        val result = ArrayList<EndpointSnapMatch>()
        for (o in objects) {
            if (o.hidden || o.id == excludeObjId) continue
            when (o) {
                is CurveObj -> {
                    result.add(EndpointSnapMatch(o.id, "p1", o.x1, o.y1, 0f))
                    result.add(EndpointSnapMatch(o.id, "p2", o.x2, o.y2, 0f))
                }
                is LineObj -> {
                    result.add(EndpointSnapMatch(o.id, "p1", o.x1, o.y1, 0f))
                    result.add(EndpointSnapMatch(o.id, "p2", o.x2, o.y2, 0f))
                }
                else -> Unit
            }
        }
        return result
    }

    /**
     * Finds the closest visible endpoint of another curve or line within [maxDistImg] pixels.
     */
    fun findNearestCurveEndpoint(
        x: Float,
        y: Float,
        objects: List<VectorObject>,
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

    fun getEndpointCoords(o: VectorObject, handleId: String): Vec2? = when (o) {
        is LineObj -> when (handleId) {
            "p1" -> Vec2(o.x1, o.y1)
            "p2" -> Vec2(o.x2, o.y2)
            else -> null
        }
        is CurveObj -> when (handleId) {
            "p1" -> Vec2(o.x1, o.y1)
            "p2" -> Vec2(o.x2, o.y2)
            else -> null
        }
        else -> null
    }

    fun withEndpointCoords(o: VectorObject, handleId: String, x: Float, y: Float): VectorObject = when (o) {
        is LineObj -> when (handleId) {
            "p1" -> o.copy(x1 = x, y1 = y)
            "p2" -> o.copy(x2 = x, y2 = y)
            else -> o
        }
        is CurveObj -> when (handleId) {
            "p1" -> o.copy(x1 = x, y1 = y)
            "p2" -> o.copy(x2 = x, y2 = y)
            else -> o
        }
        else -> o
    }

    fun computeObjectBounds(o: VectorObject): RectFBounds = when (o) {
        is LineObj -> RectFBounds(
            left = min(o.x1, o.x2),
            top = min(o.y1, o.y2),
            right = max(o.x1, o.x2),
            bottom = max(o.y1, o.y2),
        )
        is CurveObj -> {
            var minX = min(o.x1, o.x2)
            var maxX = max(o.x1, o.x2)
            var minY = min(o.y1, o.y2)
            var maxY = max(o.y1, o.y2)
            for (i in 1..31) {
                val t = i / 32f
                val mt = 1f - t
                val x = mt * mt * o.x1 + 2f * mt * t * o.cx + t * t * o.x2
                val y = mt * mt * o.y1 + 2f * mt * t * o.cy + t * t * o.y2
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y
            }
            RectFBounds(minX, minY, maxX, maxY)
        }
        is FreehandObj -> {
            val pts = getTransformedPoints(o)
            if (pts.isEmpty()) {
                RectFBounds(o.x, o.y, o.x + o.w, o.y + o.h)
            } else {
                var minX = Float.POSITIVE_INFINITY
                var maxX = Float.NEGATIVE_INFINITY
                var minY = Float.POSITIVE_INFINITY
                var maxY = Float.NEGATIVE_INFINITY
                for (p in pts) {
                    if (p.x < minX) minX = p.x
                    if (p.x > maxX) maxX = p.x
                    if (p.y < minY) minY = p.y
                    if (p.y > maxY) maxY = p.y
                }
                RectFBounds(minX, minY, maxX, maxY)
            }
        }
        is BoxVectorObject -> {
            if (abs(o.rot) < 1e-3f) {
                val l = min(o.x, o.x + o.w)
                val r = max(o.x, o.x + o.w)
                val t = min(o.y, o.y + o.h)
                val b = max(o.y, o.y + o.h)
                RectFBounds(l, t, r, b)
            } else {
                val cx = o.x + o.w / 2f
                val cy = o.y + o.h / 2f
                val hw = o.w / 2f
                val hh = o.h / 2f
                val cosR = cos(o.rot.toDouble()).toFloat()
                val sinR = sin(o.rot.toDouble()).toFloat()
                val corners = listOf(
                    Vec2(cx + (-hw) * cosR - (-hh) * sinR, cy + (-hw) * sinR + (-hh) * cosR),
                    Vec2(cx + hw * cosR - (-hh) * sinR, cy + hw * sinR + (-hh) * cosR),
                    Vec2(cx + hw * cosR - hh * sinR, cy + hw * sinR + hh * cosR),
                    Vec2(cx + (-hw) * cosR - hh * sinR, cy + (-hw) * sinR + hh * cosR),
                )
                RectFBounds(
                    left = corners.minOf { it.x },
                    top = corners.minOf { it.y },
                    right = corners.maxOf { it.x },
                    bottom = corners.maxOf { it.y },
                )
            }
        }
    }

    fun computeCombinedBounds(objects: List<VectorObject>): RectFBounds? {
        if (objects.isEmpty()) return null
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        for (o in objects) {
            val b = computeObjectBounds(o)
            if (b.left < minX) minX = b.left
            if (b.top < minY) minY = b.top
            if (b.right > maxX) maxX = b.right
            if (b.bottom > maxY) maxY = b.bottom
        }
        return RectFBounds(minX, minY, maxX, maxY)
    }

    fun computeNeedlesAndCourses(o: VectorObject): Pair<Int, Int> = when (o) {
        is LineObj -> {
            val dx = abs(o.x2 - o.x1).roundToInt()
            val dy = abs(o.y2 - o.y1).roundToInt()
            max(if (dx == 0) o.strokeWidth else dx, 1) to max(if (dy == 0) o.strokeWidth else dy, 1)
        }
        is CurveObj -> {
            val b = computeObjectBounds(o)
            max(o.strokeWidth, b.width.roundToInt()).coerceAtLeast(1) to
                max(o.strokeWidth, b.height.roundToInt()).coerceAtLeast(1)
        }
        is BoxVectorObject -> {
            if (abs(o.rot) < 1e-3f) {
                abs(o.w).roundToInt().coerceAtLeast(1) to abs(o.h).roundToInt().coerceAtLeast(1)
            } else {
                val b = computeObjectBounds(o)
                b.width.roundToInt().coerceAtLeast(1) to b.height.roundToInt().coerceAtLeast(1)
            }
        }
    }

    private fun segmentsIntersect(
        ax: Float, ay: Float, bx: Float, by: Float,
        cx: Float, cy: Float, dx: Float, dy: Float,
    ): Boolean {
        fun orient(px: Float, py: Float, qx: Float, qy: Float, rx: Float, ry: Float): Float =
            (qx - px) * (ry - py) - (qy - py) * (rx - px)
        fun onSeg(px: Float, py: Float, qx: Float, qy: Float, rx: Float, ry: Float): Boolean =
            qx <= max(px, rx) + 1e-3f && qx + 1e-3f >= min(px, rx) &&
                qy <= max(py, ry) + 1e-3f && qy + 1e-3f >= min(py, ry)

        val o1 = orient(ax, ay, bx, by, cx, cy)
        val o2 = orient(ax, ay, bx, by, dx, dy)
        val o3 = orient(cx, cy, dx, dy, ax, ay)
        val o4 = orient(cx, cy, dx, dy, bx, by)

        if ((o1 > 0f && o2 < 0f || o1 < 0f && o2 > 0f) &&
            (o3 > 0f && o4 < 0f || o3 < 0f && o4 > 0f)
        ) return true
        if (abs(o1) <= 1e-3f && onSeg(ax, ay, cx, cy, bx, by)) return true
        if (abs(o2) <= 1e-3f && onSeg(ax, ay, dx, dy, bx, by)) return true
        if (abs(o3) <= 1e-3f && onSeg(cx, cy, ax, ay, dx, dy)) return true
        if (abs(o4) <= 1e-3f && onSeg(cx, cy, bx, by, dx, dy)) return true
        return false
    }

    private fun segmentIntersectsRect(
        x1: Float, y1: Float, x2: Float, y2: Float,
        left: Float, top: Float, right: Float, bottom: Float,
        pad: Float,
    ): Boolean {
        val l = left - pad
        val t = top - pad
        val r = right + pad
        val b = bottom + pad
        if ((x1 in l..r && y1 in t..b) || (x2 in l..r && y2 in t..b)) return true
        if (max(x1, x2) < l || min(x1, x2) > r || max(y1, y2) < t || min(y1, y2) > b) return false
        return segmentsIntersect(x1, y1, x2, y2, l, t, r, t) ||
            segmentsIntersect(x1, y1, x2, y2, r, t, r, b) ||
            segmentsIntersect(x1, y1, x2, y2, r, b, l, b) ||
            segmentsIntersect(x1, y1, x2, y2, l, b, l, t)
    }

    fun findObjectsIntersectingRect(
        objects: List<VectorObject>,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
    ): List<VectorObject> {
        val l = min(left, right)
        val r = max(left, right)
        val t = min(top, bottom)
        val b = max(top, bottom)
        return objects.filter { o ->
            if (o.hidden || o.locked) return@filter false
            val pad = o.strokeWidth / 2f
            when (o) {
                is LineObj -> segmentIntersectsRect(o.x1, o.y1, o.x2, o.y2, l, t, r, b, pad)
                is CurveObj -> {
                    var px = o.x1
                    var py = o.y1
                    var hit = false
                    for (i in 1..32) {
                        val u = i / 32f
                        val mu = 1f - u
                        val nx = mu * mu * o.x1 + 2f * mu * u * o.cx + u * u * o.x2
                        val ny = mu * mu * o.y1 + 2f * mu * u * o.cy + u * u * o.y2
                        if (segmentIntersectsRect(px, py, nx, ny, l, t, r, b, pad)) {
                            hit = true
                            break
                        }
                        px = nx
                        py = ny
                    }
                    hit
                }
                is FreehandObj -> {
                    val pts = getTransformedPoints(o)
                    if (pts.isEmpty()) false
                    else if (pts.size == 1) pts[0].x in (l - pad)..(r + pad) && pts[0].y in (t - pad)..(b + pad)
                    else {
                        var hit = false
                        for (i in 1 until pts.size) {
                            if (segmentIntersectsRect(pts[i - 1].x, pts[i - 1].y, pts[i].x, pts[i].y, l, t, r, b, pad)) {
                                hit = true
                                break
                            }
                        }
                        hit
                    }
                }
                is BoxVectorObject -> computeObjectBounds(o).intersects(l, t, r, b)
            }
        }
    }

    fun rotateObjectsAroundCenter(objects: List<VectorObject>, deltaRad: Float): List<VectorObject> {
        if (objects.isEmpty()) return objects
        if (objects.size == 1) return listOf(rotateObject(objects[0], deltaRad))
        val bounds = computeCombinedBounds(objects) ?: return objects
        val gcx = bounds.centerX
        val gcy = bounds.centerY
        val cosR = cos(deltaRad.toDouble()).toFloat()
        val sinR = sin(deltaRad.toDouble()).toFloat()
        val isQuarterTurn = abs(abs(deltaRad) - (PI / 2.0).toFloat()) < 1e-3f
        return objects.map { o ->
            when (o) {
                is LineObj -> {
                    val p1 = rotatePoint(o.x1, o.y1, gcx, gcy, cosR, sinR)
                    val p2 = rotatePoint(o.x2, o.y2, gcx, gcy, cosR, sinR)
                    o.copy(x1 = p1.x, y1 = p1.y, x2 = p2.x, y2 = p2.y)
                }
                is CurveObj -> {
                    val p1 = rotatePoint(o.x1, o.y1, gcx, gcy, cosR, sinR)
                    val pc = rotatePoint(o.cx, o.cy, gcx, gcy, cosR, sinR)
                    val p2 = rotatePoint(o.x2, o.y2, gcx, gcy, cosR, sinR)
                    o.copy(x1 = p1.x, y1 = p1.y, cx = pc.x, cy = pc.y, x2 = p2.x, y2 = p2.y)
                }
                is BoxVectorObject -> {
                    val ocx = o.x + o.w / 2f
                    val ocy = o.y + o.h / 2f
                    val newCenter = rotatePoint(ocx, ocy, gcx, gcy, cosR, sinR)
                    if (isQuarterTurn && abs(o.rot) < 1e-3f && (o is RectObj || o is EllipseObj)) {
                        val nw = o.h
                        val nh = o.w
                        o.withBox(
                            x = round(newCenter.x - nw / 2f),
                            y = round(newCenter.y - nh / 2f),
                            w = nw,
                            h = nh,
                            rot = 0f,
                        )
                    } else {
                        o.withBox(
                            x = round(newCenter.x - o.w / 2f),
                            y = round(newCenter.y - o.h / 2f),
                            w = o.w,
                            h = o.h,
                            rot = normalizeAngle(o.rot + deltaRad),
                        )
                    }
                }
            }
        }
    }

    fun flipObjectsHorizontalAroundCenter(objects: List<VectorObject>): List<VectorObject> {
        if (objects.isEmpty()) return objects
        if (objects.size == 1) return listOf(flipObjectHorizontal(objects[0]))
        val bounds = computeCombinedBounds(objects) ?: return objects
        val gcx = bounds.centerX
        return objects.map { o ->
            when (o) {
                is LineObj -> o.copy(x1 = round(2f * gcx - o.x1), x2 = round(2f * gcx - o.x2))
                is CurveObj -> o.copy(x1 = round(2f * gcx - o.x1), cx = round(2f * gcx - o.cx), x2 = round(2f * gcx - o.x2))
                is BoxVectorObject -> {
                    val flipped = flipObjectHorizontal(o) as BoxVectorObject
                    val ocx = o.x + o.w / 2f
                    val newCx = round(2f * gcx - ocx)
                    flipped.withBox(x = round(newCx - o.w / 2f), y = o.y, w = o.w, h = o.h, rot = flipped.rot)
                }
            }
        }
    }

    fun flipObjectsVerticalAroundCenter(objects: List<VectorObject>): List<VectorObject> {
        if (objects.isEmpty()) return objects
        if (objects.size == 1) return listOf(flipObjectVertical(objects[0]))
        val bounds = computeCombinedBounds(objects) ?: return objects
        val gcy = bounds.centerY
        return objects.map { o ->
            when (o) {
                is LineObj -> o.copy(y1 = round(2f * gcy - o.y1), y2 = round(2f * gcy - o.y2))
                is CurveObj -> o.copy(y1 = round(2f * gcy - o.y1), cy = round(2f * gcy - o.cy), y2 = round(2f * gcy - o.y2))
                is BoxVectorObject -> {
                    val flipped = flipObjectVertical(o) as BoxVectorObject
                    val ocy = o.y + o.h / 2f
                    val newCy = round(2f * gcy - ocy)
                    flipped.withBox(x = o.x, y = round(newCy - o.h / 2f), w = o.w, h = o.h, rot = flipped.rot)
                }
            }
        }
    }

    fun findJointConnectedIds(
        seedIds: Set<Int>,
        joints: List<EndpointJoint>,
        validIds: Set<Int>,
    ): Set<Int> {
        val visited = LinkedHashSet<Int>()
        val queue = ArrayDeque<Int>()
        for (id in seedIds) {
            if (id in validIds && visited.add(id)) queue.addLast(id)
        }
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            for (j in joints) {
                val other = when {
                    j.objAId == cur -> j.objBId
                    j.objBId == cur -> j.objAId
                    else -> null
                } ?: continue
                if (other in validIds && visited.add(other)) {
                    queue.addLast(other)
                }
            }
        }
        return visited
    }
}
