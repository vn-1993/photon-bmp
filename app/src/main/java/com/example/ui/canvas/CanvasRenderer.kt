package com.example.ui.canvas

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.engine.AreaSelectionRect
import com.example.engine.BoxVectorObject
import com.example.engine.CurveObj
import com.example.engine.EllipseObj
import com.example.engine.EndpointJoint
import com.example.engine.FreehandObj
import com.example.engine.HandleKind
import com.example.engine.ImageImportProcessor
import com.example.engine.ImageOverlayObj
import com.example.engine.LineObj
import com.example.engine.PatternFillSpec
import com.example.engine.PhotonPalette
import com.example.engine.RectObj
import com.example.engine.TriangleObj
import com.example.engine.VectorGeometry
import com.example.engine.VectorObject
import com.example.engine.VectorPathObj
import com.example.studio.CurveJoinState
import com.example.studio.OverlayLongPressState
import com.example.ui.theme.CanvasFrameColor
import com.example.ui.theme.GuideCenterColor
import com.example.ui.theme.GuideQuarterColor
import com.example.ui.theme.PhotonAmber
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.PhotonFuchsia
import com.example.ui.theme.StudioSurface
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Lightweight LRU bitmap & shader cache for crisp nearest-neighbor rendering of
 * tiled StitchPatterns and transparent ImageOverlayObjs at 60 FPS.
 */
object RenderBitmapCache {
    private const val MAX_PATTERN_CACHE = 24
    private const val MAX_OVERLAY_CACHE = 16

    private val patternShaders = object : LinkedHashMap<String, BitmapShader>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, BitmapShader>?): Boolean =
            size > MAX_PATTERN_CACHE
    }

    private val overlayBitmaps = object : LinkedHashMap<String, ImageBitmap>(20, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?): Boolean =
            size > MAX_OVERLAY_CACHE
    }

    fun getPatternShader(spec: PatternFillSpec, palette: ByteArray): BitmapShader {
        val p = spec.pattern
        val key = "${p.id}_${p.width}x${p.height}_${spec.color1Idx}_${spec.color2Idx}_${spec.transparentBg}_${p.fastContentHash()}"
        return patternShaders.getOrPut(key) {
            val bmp: Bitmap = p.toPreviewBitmap(palette, spec.color1Idx, spec.color2Idx, spec.transparentBg, maxDim = 1024)
            BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT).also { shader ->
                if (bmp.width != p.width || bmp.height != p.height) {
                    val m = android.graphics.Matrix()
                    m.setScale(p.width.toFloat() / bmp.width.coerceAtLeast(1), p.height.toFloat() / bmp.height.coerceAtLeast(1))
                    shader.setLocalMatrix(m)
                }
            }
        }
    }

    fun getOverlayImageBitmap(overlay: ImageOverlayObj, palette: ByteArray): ImageBitmap {
        val key = "${overlay.id}_v${overlay.version}_${overlay.srcWidth}x${overlay.srcHeight}"
        return overlayBitmaps.getOrPut(key) {
            ImageImportProcessor.buildOverlayBitmap(
                width = overlay.srcWidth,
                height = overlay.srcHeight,
                colorIndices = overlay.colorIndices,
                transparentMask = overlay.transparentMask,
                palette = palette,
            ).asImageBitmap()
        }
    }
    private var checkerboardShader: BitmapShader? = null

    fun getTransparencyCheckerShader(): BitmapShader {
        checkerboardShader?.let { return it }
        val cell = 16
        val bmp = Bitmap.createBitmap(cell * 2, cell * 2, Bitmap.Config.ARGB_8888)
        val cLight = android.graphics.Color.rgb(241, 245, 249)
        val cDark = android.graphics.Color.rgb(203, 213, 225)
        for (y in 0 until cell * 2) {
            for (x in 0 until cell * 2) {
                val odd = ((x / cell) + (y / cell)) % 2 == 1
                bmp.setPixel(x, y, if (odd) cLight else cDark)
            }
        }
        return BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT).also {
            checkerboardShader = it
        }
    }
}

fun DrawScope.drawPhotonImageAndVectors(
    baseBitmap: ImageBitmap?,
    protectedMaskBitmap: ImageBitmap?,
    canvasWidth: Int,
    canvasHeight: Int,
    objects: List<VectorObject>,
    draftObject: VectorObject?,
    palette: ByteArray,
    zoom: Float,
    showGuides: Boolean,
    showFrame: Boolean,
    hasTransparentCutouts: Boolean = false,
) {
    if (hasTransparentCutouts) {
        val checkerPaint = AndroidPaint().apply {
            isAntiAlias = false
            isFilterBitmap = false
            style = AndroidPaint.Style.FILL
            shader = RenderBitmapCache.getTransparencyCheckerShader()
        }
        drawIntoCanvas { canvas ->
            canvas.nativeCanvas.drawRect(0f, 0f, canvasWidth.toFloat(), canvasHeight.toFloat(), checkerPaint)
        }
    }

    if (baseBitmap != null) {
        drawImage(
            image = baseBitmap,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(baseBitmap.width, baseBitmap.height),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(canvasWidth, canvasHeight),
            filterQuality = FilterQuality.None,
        )
    }

    // Draw all vector shapes, patterns, and imported overlay images
    for (o in objects) {
        drawVectorObject(o, palette)
    }
    if (draftObject != null) {
        drawVectorObject(draftObject, palette)
    }

    // Shield protected base BMP colors ON TOP so protected pixels stay 100% untouched in real time!
    if (protectedMaskBitmap != null) {
        drawImage(
            image = protectedMaskBitmap,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(protectedMaskBitmap.width, protectedMaskBitmap.height),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(canvasWidth, canvasHeight),
            filterQuality = FilterQuality.None,
        )
    }

    if (showFrame) {
        drawRect(
            color = CanvasFrameColor,
            topLeft = Offset.Zero,
            size = Size(canvasWidth.toFloat(), canvasHeight.toFloat()),
            style = Stroke(width = 1.5f / max(0.05f, zoom)),
        )
    }

    if (showGuides) {
        val invZ = 1f / max(0.05f, zoom)
        val w = canvasWidth.toFloat()
        val h = canvasHeight.toFloat()

        val quarterEffect = PathEffect.dashPathEffect(floatArrayOf(8f * invZ, 7f * invZ))
        val centerEffect = PathEffect.dashPathEffect(floatArrayOf(12f * invZ, 7f * invZ))

        drawLine(
            color = GuideQuarterColor,
            start = Offset(w * 0.25f, 0f),
            end = Offset(w * 0.25f, h),
            strokeWidth = 1.4f * invZ,
            pathEffect = quarterEffect,
        )
        drawLine(
            color = GuideCenterColor,
            start = Offset(w * 0.50f, 0f),
            end = Offset(w * 0.50f, h),
            strokeWidth = 1.6f * invZ,
            pathEffect = centerEffect,
        )
        drawLine(
            color = GuideQuarterColor,
            start = Offset(w * 0.75f, 0f),
            end = Offset(w * 0.75f, h),
            strokeWidth = 1.4f * invZ,
            pathEffect = quarterEffect,
        )
    }
}

fun DrawScope.drawVectorObject(o: VectorObject, palette: ByteArray) {
    if (o.hidden) return

    // ImageOverlayObj uses nearest-neighbor stretched ImageBitmap with transparency
    if (o is ImageOverlayObj) {
        val imgBmp = RenderBitmapCache.getOverlayImageBitmap(o, palette)
        val cx = o.x + o.w / 2f
        val cy = o.y + o.h / 2f
        val deg = (o.rot * 180.0 / PI).toFloat()
        val absW = max(1f, abs(o.w))
        val absH = max(1f, abs(o.h))
        withTransform({
            translate(left = cx, top = cy)
            rotate(degrees = deg, pivot = Offset.Zero)
            if (o.flippedX || o.flippedY) {
                scale(
                    scaleX = if (o.flippedX) -1f else 1f,
                    scaleY = if (o.flippedY) -1f else 1f,
                    pivot = Offset.Zero,
                )
            }
        }) {
            drawImage(
                image = imgBmp,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(imgBmp.width, imgBmp.height),
                dstOffset = IntOffset((-absW / 2f).toInt(), (-absH / 2f).toInt()),
                dstSize = IntSize(absW.toInt().coerceAtLeast(1), absH.toInt().coerceAtLeast(1)),
                alpha = o.previewAlpha.coerceIn(0.05f, 1f),
                filterQuality = FilterQuality.None,
            )
        }
        return
    }

    // Pattern-filled objects render with razor-sharp Android BitmapShader (zero blur, world-aligned!)
    val patSpec = o.patternFill
    if (patSpec != null) {
        drawPatternVectorObject(o, patSpec, palette)
        return
    }

    val color = PhotonPalette.rgbColorFromPalette(palette, o.colorIdx)
    val sw = max(1f, o.strokeWidth.toFloat())
    val strokeStyle = Stroke(
        width = sw,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
    )

    when (o) {
        is LineObj -> {
            drawLine(
                color = color,
                start = Offset(o.x1, o.y1),
                end = Offset(o.x2, o.y2),
                strokeWidth = sw,
                cap = StrokeCap.Round,
            )
        }

        is CurveObj -> {
            val path = Path().apply {
                moveTo(o.x1, o.y1)
                quadraticTo(o.cx, o.cy, o.x2, o.y2)
            }
            drawPath(path = path, color = color, style = strokeStyle)
        }

        is FreehandObj -> {
            val pts = VectorGeometry.getTransformedPoints(o)
            if (pts.size == 1) {
                drawCircle(color = color, radius = sw / 2f, center = Offset(pts[0].x, pts[0].y))
            } else if (pts.size > 1) {
                val path = Path().apply {
                    moveTo(pts[0].x, pts[0].y)
                    for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                }
                drawPath(path = path, color = color, style = strokeStyle)
            }
        }

        is BoxVectorObject -> {
            val cx = o.x + o.w / 2f
            val cy = o.y + o.h / 2f
            val deg = (o.rot * 180.0 / PI).toFloat()
            val hw = o.w / 2f
            val hh = o.h / 2f

            withTransform({
                translate(left = cx, top = cy)
                rotate(degrees = deg, pivot = Offset.Zero)
            }) {
                when (o) {
                    is RectObj -> {
                        drawRect(
                            color = color,
                            topLeft = Offset(-hw, -hh),
                            size = Size(o.w, o.h),
                            style = if (o.filled) Fill else strokeStyle,
                        )
                    }
                    is EllipseObj -> {
                        val absW = max(2f, abs(o.w))
                        val absH = max(2f, abs(o.h))
                        drawOval(
                            color = color,
                            topLeft = Offset(-absW / 2f, -absH / 2f),
                            size = Size(absW, absH),
                            style = if (o.filled) Fill else strokeStyle,
                        )
                    }
                    is TriangleObj -> {
                        val path = Path().apply {
                            moveTo(0f, -hh)
                            lineTo(hw, hh)
                            lineTo(-hw, hh)
                            close()
                        }
                        drawPath(
                            path = path,
                            color = color,
                            style = if (o.filled) Fill else strokeStyle,
                        )
                    }
                    is VectorPathObj -> {
                        val ow = max(1e-3f, o.origW)
                        val oh = max(1e-3f, o.origH)
                        fun lx(px: Float): Float {
                            val u = if (o.flippedX) (ow - px) / ow else px / ow
                            return (u - 0.5f) * o.w
                        }
                        fun ly(py: Float): Float {
                            val v = if (o.flippedY) (oh - py) / oh else py / oh
                            return (v - 0.5f) * o.h
                        }
                        val path = Path().apply {
                            fillType = PathFillType.EvenOdd
                            for (sp in o.subpaths) {
                                if (sp.segments.isEmpty()) continue
                                moveTo(lx(sp.startX), ly(sp.startY))
                                for (seg in sp.segments) {
                                    if (seg.isCubic) {
                                        cubicTo(
                                            lx(seg.c1x), ly(seg.c1y),
                                            lx(seg.c2x), ly(seg.c2y),
                                            lx(seg.x), ly(seg.y),
                                        )
                                    } else {
                                        lineTo(lx(seg.x), ly(seg.y))
                                    }
                                }
                                if (sp.closed) close()
                            }
                        }
                        drawPath(
                            path = path,
                            color = color,
                            style = if (o.filled) Fill else strokeStyle,
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawPatternVectorObject(
    o: VectorObject,
    spec: PatternFillSpec,
    palette: ByteArray,
) {
    val shader = RenderBitmapCache.getPatternShader(spec, palette)
    val sw = max(1f, o.strokeWidth.toFloat())
    val fillPaint = AndroidPaint().apply {
        isAntiAlias = false
        isFilterBitmap = false
        style = AndroidPaint.Style.FILL
        this.shader = shader
    }
    val strokePaint = AndroidPaint().apply {
        isAntiAlias = false
        isFilterBitmap = false
        style = AndroidPaint.Style.STROKE
        strokeWidth = sw
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
        this.shader = shader
    }

    drawIntoCanvas { canvas ->
        val nc = canvas.nativeCanvas
        when (o) {
            is LineObj -> nc.drawLine(o.x1, o.y1, o.x2, o.y2, strokePaint)
            is CurveObj -> {
                val p = AndroidPath().apply {
                    moveTo(o.x1, o.y1)
                    quadTo(o.cx, o.cy, o.x2, o.y2)
                }
                nc.drawPath(p, strokePaint)
            }
            is FreehandObj -> {
                val pts = VectorGeometry.getTransformedPoints(o)
                if (pts.size == 1) {
                    nc.drawCircle(pts[0].x, pts[0].y, sw / 2f, fillPaint)
                } else if (pts.size > 1) {
                    val p = AndroidPath().apply {
                        moveTo(pts[0].x, pts[0].y)
                        for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                    }
                    nc.drawPath(p, strokePaint)
                }
            }
            is RectObj -> {
                val cx = o.x + o.w / 2f
                val cy = o.y + o.h / 2f
                val hw = abs(o.w) / 2f
                val hh = abs(o.h) / 2f
                val cosR = cos(o.rot.toDouble()).toFloat()
                val sinR = sin(o.rot.toDouble()).toFloat()
                val path = AndroidPath().apply {
                    val pts = listOf(-hw to -hh, hw to -hh, hw to hh, -hw to hh)
                    pts.forEachIndexed { idx, (lx, ly) ->
                        val wx = cx + lx * cosR - ly * sinR
                        val wy = cy + lx * sinR + ly * cosR
                        if (idx == 0) moveTo(wx, wy) else lineTo(wx, wy)
                    }
                    close()
                }
                nc.drawPath(path, if (o.filled) fillPaint else strokePaint)
            }
            is EllipseObj -> {
                val cx = o.x + o.w / 2f
                val cy = o.y + o.h / 2f
                val absW = max(2f, abs(o.w))
                val absH = max(2f, abs(o.h))
                val deg = (o.rot * 180.0 / PI).toFloat()
                // Keep shader aligned to world image grid by inversely transforming shader matrix or rotating path
                val ovalPath = AndroidPath().apply {
                    addOval(RectF(-absW / 2f, -absH / 2f, absW / 2f, absH / 2f), AndroidPath.Direction.CW)
                    val m = android.graphics.Matrix()
                    m.postRotate(deg)
                    m.postTranslate(cx, cy)
                    transform(m)
                }
                nc.drawPath(ovalPath, if (o.filled) fillPaint else strokePaint)
            }
            is TriangleObj -> {
                val cx = o.x + o.w / 2f
                val cy = o.y + o.h / 2f
                val hw = o.w / 2f
                val hh = o.h / 2f
                val cosR = cos(o.rot.toDouble()).toFloat()
                val sinR = sin(o.rot.toDouble()).toFloat()
                val path = AndroidPath().apply {
                    val pts = listOf(0f to -hh, hw to hh, -hw to hh)
                    pts.forEachIndexed { idx, (lx, ly) ->
                        val wx = cx + lx * cosR - ly * sinR
                        val wy = cy + lx * sinR + ly * cosR
                        if (idx == 0) moveTo(wx, wy) else lineTo(wx, wy)
                    }
                    close()
                }
                nc.drawPath(path, if (o.filled) fillPaint else strokePaint)
            }
            is VectorPathObj -> {
                val path = AndroidPath().apply {
                    fillType = AndroidPath.FillType.EVEN_ODD
                    for (sp in o.subpaths) {
                        if (sp.segments.isEmpty()) continue
                        val start = VectorGeometry.transformPathPoint(o, sp.startX, sp.startY)
                        moveTo(start.x, start.y)
                        for (seg in sp.segments) {
                            val p3 = VectorGeometry.transformPathPoint(o, seg.x, seg.y)
                            if (seg.isCubic) {
                                val p1 = VectorGeometry.transformPathPoint(o, seg.c1x, seg.c1y)
                                val p2 = VectorGeometry.transformPathPoint(o, seg.c2x, seg.c2y)
                                cubicTo(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y)
                            } else {
                                lineTo(p3.x, p3.y)
                            }
                        }
                        if (sp.closed) close()
                    }
                }
                nc.drawPath(path, if (o.filled) fillPaint else strokePaint)
            }
            else -> Unit
        }
    }
}

/**
 * Draws subtle magnetic snap rings on endpoints of existing curves/lines while in CURVE mode
 * so the user can visually target a clean curve-to-curve connection.
 */
fun DrawScope.drawCurveSnapTargets(
    objects: List<VectorObject>,
    excludeObjId: Int?,
    zoom: Float,
    panX: Float,
    panY: Float,
    densityPx: Float,
) {
    val endpoints = VectorGeometry.collectConnectableEndpoints(objects, excludeObjId = excludeObjId ?: -1)
    if (endpoints.isEmpty()) return
    val outerR = 11f * densityPx
    val innerR = 4.5f * densityPx
    val dash = PathEffect.dashPathEffect(floatArrayOf(4f * densityPx, 3f * densityPx))
    for (ep in endpoints) {
        val sp = Offset(ep.x * zoom + panX, ep.y * zoom + panY)
        drawCircle(
            color = PhotonCyan.copy(alpha = 0.22f),
            radius = outerR,
            center = sp,
        )
        drawCircle(
            color = PhotonCyan.copy(alpha = 0.75f),
            radius = outerR,
            center = sp,
            style = Stroke(width = 1.5f * densityPx, pathEffect = dash),
        )
        drawCircle(
            color = Color.White,
            radius = innerR,
            center = sp,
        )
        drawCircle(
            color = PhotonCyan,
            radius = innerR,
            center = sp,
            style = Stroke(width = 1.5f * densityPx),
        )
    }
}

/**
 * Draws crisp screen-space selection handles, dashed bounding box, curve tangent lines,
 * rotation knob, and curve join pin/snap markers.
 */
fun DrawScope.drawSelectionGizmo(
    obj: VectorObject,
    zoom: Float,
    panX: Float,
    panY: Float,
    densityPx: Float,
    pinnedHandleIds: Set<String> = emptySet(),
    pendingCurveJoin: CurveJoinState? = null,
) {
    if (obj.locked || obj.hidden) return
    fun imgToScr(ix: Float, iy: Float) = Offset(ix * zoom + panX, iy * zoom + panY)

    val dash = PathEffect.dashPathEffect(floatArrayOf(6f * densityPx, 5f * densityPx))

    when (obj) {
        is LineObj, is CurveObj -> {
            if (obj is CurveObj) {
                val p1 = imgToScr(obj.x1, obj.y1)
                val pc = imgToScr(obj.cx, obj.cy)
                val p2 = imgToScr(obj.x2, obj.y2)
                drawLine(
                    color = PhotonFuchsia.copy(alpha = 0.8f),
                    start = p1,
                    end = pc,
                    strokeWidth = 1.6f * densityPx,
                    pathEffect = dash,
                )
                drawLine(
                    color = PhotonFuchsia.copy(alpha = 0.8f),
                    start = pc,
                    end = p2,
                    strokeWidth = 1.6f * densityPx,
                    pathEffect = dash,
                )
            }
            val handles = VectorGeometry.getSelectionHandles(obj, zoom)
            for (h in handles) {
                val sp = imgToScr(h.x, h.y)
                val isPinned = h.id in pinnedHandleIds
                val isPendingJoin = pendingCurveJoin != null &&
                    !pendingCurveJoin.confirmed &&
                    pendingCurveJoin.curveId == obj.id &&
                    pendingCurveJoin.handleId == h.id

                if (isPendingJoin) {
                    // Prominent amber snap-halo signaling proposed curve union awaiting Confirmar/Anular unión
                    drawCircle(
                        color = PhotonAmber.copy(alpha = 0.28f),
                        radius = 18f * densityPx,
                        center = sp,
                    )
                    drawCircle(
                        color = PhotonAmber,
                        radius = 15f * densityPx,
                        center = sp,
                        style = Stroke(width = 2.4f * densityPx, pathEffect = dash),
                    )
                }

                if (isPinned) {
                    // Fixed/Locked joined endpoint: bold emerald pin circle + crisp white inner diamond
                    val pinR = 11f * densityPx
                    drawCircle(
                        color = PhotonEmerald.copy(alpha = 0.25f),
                        radius = 16f * densityPx,
                        center = sp,
                    )
                    drawCircle(color = PhotonEmerald, radius = pinR, center = sp)
                    drawCircle(
                        color = Color.White,
                        radius = pinR,
                        center = sp,
                        style = Stroke(width = 2.2f * densityPx),
                    )
                    val d = 4.2f * densityPx
                    val diamond = Path().apply {
                        moveTo(sp.x, sp.y - d)
                        lineTo(sp.x + d, sp.y)
                        lineTo(sp.x, sp.y + d)
                        lineTo(sp.x - d, sp.y)
                        close()
                    }
                    drawPath(path = diamond, color = Color.White)
                } else {
                    val r = (if (h.kind == HandleKind.CONTROL) 9f else 8f) * densityPx
                    drawCircle(
                        color = when {
                            isPendingJoin -> PhotonAmber
                            h.kind == HandleKind.CONTROL -> PhotonFuchsia
                            else -> PhotonCyan
                        },
                        radius = r,
                        center = sp,
                    )
                    drawCircle(
                        color = Color.White,
                        radius = r,
                        center = sp,
                        style = Stroke(width = 2f * densityPx),
                    )
                }
            }
        }

        is BoxVectorObject -> {
            val cx = obj.x + obj.w / 2f
            val cy = obj.y + obj.h / 2f
            val hw = obj.w / 2f
            val hh = obj.h / 2f
            val cosR = cos(obj.rot.toDouble()).toFloat()
            val sinR = sin(obj.rot.toDouble()).toFloat()
            fun toS(lx: Float, ly: Float) = imgToScr(cx + lx * cosR - ly * sinR, cy + lx * sinR + ly * cosR)

            val c0 = toS(-hw, -hh)
            val c1 = toS(hw, -hh)
            val c2 = toS(hw, hh)
            val c3 = toS(-hw, hh)
            val topMid = toS(0f, -hh)
            val rotH = toS(0f, -hh - 36f / max(0.05f, zoom))

            val accent = if (obj is ImageOverlayObj) PhotonEmerald else PhotonCyan

            // Franjas verdes de alineación horizontal y vertical (estilo Photon CAD / captura de referencia)
            if (abs(obj.rot) < 0.01f) {
                val bandLeft = minOf(c0.x, c1.x, c2.x, c3.x)
                val bandRight = maxOf(c0.x, c1.x, c2.x, c3.x)
                val bandTop = minOf(c0.y, c1.y, c2.y, c3.y)
                val bandBottom = maxOf(c0.y, c1.y, c2.y, c3.y)
                val bandFill = Color(0xFF22C55E).copy(alpha = 0.22f)
                val bandEdge = Color(0xFF16A34A).copy(alpha = 0.55f)
                // Franja vertical (cubre toda la altura visible del lienzo)
                drawRect(
                    color = bandFill,
                    topLeft = Offset(bandLeft, 0f),
                    size = Size(max(1f, bandRight - bandLeft), size.height),
                )
                // Franja horizontal (cubre todo el ancho visible del lienzo)
                drawRect(
                    color = bandFill,
                    topLeft = Offset(0f, bandTop),
                    size = Size(size.width, max(1f, bandBottom - bandTop)),
                )
                val edgeSw = 1f * densityPx
                drawLine(bandEdge, Offset(bandLeft, 0f), Offset(bandLeft, size.height), strokeWidth = edgeSw)
                drawLine(bandEdge, Offset(bandRight, 0f), Offset(bandRight, size.height), strokeWidth = edgeSw)
                drawLine(bandEdge, Offset(0f, bandTop), Offset(size.width, bandTop), strokeWidth = edgeSw)
                drawLine(bandEdge, Offset(0f, bandBottom), Offset(size.width, bandBottom), strokeWidth = edgeSw)
            }

            val boxPath = Path().apply {
                moveTo(c0.x, c0.y)
                lineTo(c1.x, c1.y)
                lineTo(c2.x, c2.y)
                lineTo(c3.x, c3.y)
                close()
            }
            drawPath(
                path = boxPath,
                color = accent,
                style = Stroke(width = 1.8f * densityPx, pathEffect = dash),
            )
            drawLine(
                color = accent,
                start = topMid,
                end = rotH,
                strokeWidth = 1.6f * densityPx,
            )

            val handles = VectorGeometry.getSelectionHandles(obj, zoom)
            val boxHalf = 6.5f * densityPx
            for (h in handles) {
                val sp = imgToScr(h.x, h.y)
                when {
                    h.kind == HandleKind.ROTATE -> {
                        val r = 8.5f * densityPx
                        drawCircle(color = PhotonAmber, radius = r, center = sp)
                        drawCircle(
                            color = Color.White,
                            radius = r,
                            center = sp,
                            style = Stroke(width = 2f * densityPx),
                        )
                    }
                    // Edge midpoint handles (horizontal & vertical stretch points) highlighted as pills/circles!
                    h.id == "e" || h.id == "w" || h.id == "n" || h.id == "s" -> {
                        val r = 7.5f * densityPx
                        drawCircle(color = accent, radius = r, center = sp)
                        drawCircle(
                            color = Color.White,
                            radius = r,
                            center = sp,
                            style = Stroke(width = 2f * densityPx),
                        )
                    }
                    else -> {
                        drawRect(
                            color = StudioSurface,
                            topLeft = Offset(sp.x - boxHalf, sp.y - boxHalf),
                            size = Size(boxHalf * 2f, boxHalf * 2f),
                        )
                        drawRect(
                            color = accent,
                            topLeft = Offset(sp.x - boxHalf, sp.y - boxHalf),
                            size = Size(boxHalf * 2f, boxHalf * 2f),
                            style = Stroke(width = 2f * densityPx),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Draws the active rectangular/full-canvas area selection marquee in screen space.
 * Cyan = Copy mode (default, keeps original intact); Amber = 2-second Cut mode (leaves original transparent).
 */
fun DrawScope.drawAreaSelectionMarquee(
    rect: AreaSelectionRect,
    zoom: Float,
    panX: Float,
    panY: Float,
    densityPx: Float,
    isDraft: Boolean,
) {
    val left = rect.x * zoom + panX
    val top = rect.y * zoom + panY
    val right = rect.right * zoom + panX
    val bottom = rect.bottom * zoom + panY
    val w = max(2f, right - left)
    val h = max(2f, bottom - top)

    val accent = when {
        isDraft -> PhotonCyan
        rect.confirmed -> PhotonCyan
        rect.cutOriginal -> PhotonAmber
        else -> PhotonEmerald
    }

    // Franjas verdes de alineación horizontal y vertical al seleccionar área
    val bandFill = (if (rect.confirmed) PhotonCyan else Color(0xFF22C55E)).copy(alpha = if (rect.confirmed) 0.14f else 0.20f)
    val bandEdge = (if (rect.confirmed) PhotonCyan else Color(0xFF16A34A)).copy(alpha = 0.52f)
    drawRect(
        color = bandFill,
        topLeft = Offset(left, 0f),
        size = Size(w, size.height),
    )
    drawRect(
        color = bandFill,
        topLeft = Offset(0f, top),
        size = Size(size.width, h),
    )
    val edgeSw = 1f * densityPx
    drawLine(bandEdge, Offset(left, 0f), Offset(left, size.height), strokeWidth = edgeSw)
    drawLine(bandEdge, Offset(right, 0f), Offset(right, size.height), strokeWidth = edgeSw)
    drawLine(bandEdge, Offset(0f, top), Offset(size.width, top), strokeWidth = edgeSw)
    drawLine(bandEdge, Offset(0f, bottom), Offset(size.width, bottom), strokeWidth = edgeSw)

    drawRect(
        color = accent.copy(alpha = if (rect.cutOriginal) 0.14f else if (rect.confirmed) 0.12f else 0.08f),
        topLeft = Offset(left, top),
        size = Size(w, h),
    )

    val dash = if (rect.confirmed) null else PathEffect.dashPathEffect(floatArrayOf(8f * densityPx, 5f * densityPx))
    // Dark contrast outline under marquee so it stays legible over bright Santoni colors
    drawRect(
        color = Color.Black.copy(alpha = 0.78f),
        topLeft = Offset(left, top),
        size = Size(w, h),
        style = Stroke(width = (if (rect.confirmed) 4.0f else 3.2f) * densityPx),
    )
    drawRect(
        color = accent,
        topLeft = Offset(left, top),
        size = Size(w, h),
        style = Stroke(width = (if (rect.confirmed) 2.6f else 2.0f) * densityPx, pathEffect = dash),
    )

    // Precision L-shaped corner brackets
    val cornerLen = (14f * densityPx).coerceAtMost(minOf(w, h) * 0.35f)
    val bracketSw = 3.2f * densityPx
    // Top-left
    drawLine(accent, Offset(left, top), Offset(left + cornerLen, top), strokeWidth = bracketSw)
    drawLine(accent, Offset(left, top), Offset(left, top + cornerLen), strokeWidth = bracketSw)
    // Top-right
    drawLine(accent, Offset(right, top), Offset(right - cornerLen, top), strokeWidth = bracketSw)
    drawLine(accent, Offset(right, top), Offset(right, top + cornerLen), strokeWidth = bracketSw)
    // Bottom-left
    drawLine(accent, Offset(left, bottom), Offset(left + cornerLen, bottom), strokeWidth = bracketSw)
    drawLine(accent, Offset(left, bottom), Offset(left, bottom - cornerLen), strokeWidth = bracketSw)
    // Bottom-right
    drawLine(accent, Offset(right, bottom), Offset(right - cornerLen, bottom), strokeWidth = bracketSw)
    drawLine(accent, Offset(right, bottom), Offset(right, bottom - cornerLen), strokeWidth = bracketSw)

    // 8 draggable grab handles when adjusting the unconfirmed frame
    if (!isDraft && !rect.confirmed) {
        val midX = (left + right) / 2f
        val midY = (top + bottom) / 2f
        val hr = 5.5f * densityPx
        val pts = listOf(
            Offset(left, top), Offset(midX, top), Offset(right, top),
            Offset(right, midY), Offset(right, bottom), Offset(midX, bottom),
            Offset(left, bottom), Offset(left, midY),
        )
        for (p in pts) {
            drawCircle(color = Color.Black.copy(alpha = 0.7f), radius = hr + 1.5f * densityPx, center = p)
            drawCircle(color = Color.White, radius = hr, center = p)
            drawCircle(color = accent, radius = hr - 1.5f * densityPx, center = p)
        }
    }
}

fun DrawScope.drawGroupSelectionGizmo(
    objects: List<VectorObject>,
    endpointJoints: List<EndpointJoint>,
    zoom: Float,
    panX: Float,
    panY: Float,
    densityPx: Float,
) {
    if (objects.isEmpty()) return
    fun imgToScr(ix: Float, iy: Float) = Offset(ix * zoom + panX, iy * zoom + panY)
    val dash = PathEffect.dashPathEffect(floatArrayOf(6f * densityPx, 5f * densityPx))
    val memberDash = PathEffect.dashPathEffect(floatArrayOf(4f * densityPx, 4f * densityPx))

    val groupBounds = VectorGeometry.computeCombinedBounds(objects) ?: return
    val left = groupBounds.left * zoom + panX
    val right = groupBounds.right * zoom + panX
    val top = groupBounds.top * zoom + panY
    val bottom = groupBounds.bottom * zoom + panY

    // Green H/V alignment bands for the group
    val bandFill = Color(0xFF22C55E).copy(alpha = 0.16f)
    val bandEdge = Color(0xFF16A34A).copy(alpha = 0.45f)
    drawRect(color = bandFill, topLeft = Offset(left, 0f), size = Size(max(1f, right - left), size.height))
    drawRect(color = bandFill, topLeft = Offset(0f, top), size = Size(size.width, max(1f, bottom - top)))
    drawLine(bandEdge, Offset(left, 0f), Offset(left, size.height), strokeWidth = 1f * densityPx)
    drawLine(bandEdge, Offset(right, 0f), Offset(right, size.height), strokeWidth = 1f * densityPx)
    drawLine(bandEdge, Offset(0f, top), Offset(size.width, top), strokeWidth = 1f * densityPx)
    drawLine(bandEdge, Offset(0f, bottom), Offset(size.width, bottom), strokeWidth = 1f * densityPx)

    // Individual subtle outlines for every member
    val memberIds = objects.map { it.id }.toSet()
    val allSameGroup = objects.first().groupId != null && objects.all { it.groupId == objects.first().groupId }
    val groupAccent = if (allSameGroup) PhotonFuchsia else PhotonCyan
    for (o in objects) {
        val b = VectorGeometry.computeObjectBounds(o)
        val ol = b.left * zoom + panX
        val ot = b.top * zoom + panY
        val ow = max(2f, (b.right - b.left) * zoom)
        val oh = max(2f, (b.bottom - b.top) * zoom)
        drawRect(
            color = groupAccent.copy(alpha = 0.65f),
            topLeft = Offset(ol, ot),
            size = Size(ow, oh),
            style = Stroke(width = 1.2f * densityPx, pathEffect = memberDash),
        )
    }

    // Unified group bounding box
    drawRect(
        color = groupAccent,
        topLeft = Offset(left, top),
        size = Size(max(2f, right - left), max(2f, bottom - top)),
        style = Stroke(width = 2.1f * densityPx, pathEffect = dash),
    )

    // Emerald joint diamonds for active EndpointJoints involving any selected member
    val objMap = objects.associateBy { it.id }
    val pinR = 8f * densityPx
    val d = 3.5f * densityPx
    for (j in endpointJoints) {
        if (j.objAId !in memberIds && j.objBId !in memberIds) continue
        val pt = objMap[j.objAId]?.let { VectorGeometry.getEndpointCoords(it, j.handleA) }
            ?: objMap[j.objBId]?.let { VectorGeometry.getEndpointCoords(it, j.handleB) }
            ?: continue
        val sp = imgToScr(pt.x, pt.y)
        drawCircle(color = PhotonEmerald.copy(alpha = 0.28f), radius = 12f * densityPx, center = sp)
        drawCircle(color = PhotonEmerald, radius = pinR, center = sp)
        drawCircle(color = Color.White, radius = pinR, center = sp, style = Stroke(width = 1.8f * densityPx))
        val diamond = Path().apply {
            moveTo(sp.x, sp.y - d)
            lineTo(sp.x + d, sp.y)
            lineTo(sp.x, sp.y + d)
            lineTo(sp.x - d, sp.y)
            close()
        }
        drawPath(path = diamond, color = Color.White)
    }
}

fun DrawScope.drawOverlayHoldRing(
    hold: OverlayLongPressState,
    densityPx: Float,
    accentColor: Color = PhotonEmerald,
) {
    if (!hold.active || hold.progress <= 0.02f) return
    val radius = 34f * densityPx
    val topLeft = Offset(hold.scrX - radius, hold.scrY - radius)
    val arcSize = Size(radius * 2f, radius * 2f)
    drawCircle(
        color = StudioSurface.copy(alpha = 0.72f),
        radius = radius + 4f * densityPx,
        center = Offset(hold.scrX, hold.scrY),
    )
    drawArc(
        color = accentColor,
        startAngle = -90f,
        sweepAngle = 360f * hold.progress,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = 4.5f * densityPx, cap = StrokeCap.Round),
    )
}
