package com.example.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import com.example.engine.AreaSelectionRect
import com.example.engine.BoxVectorObject
import com.example.engine.CurveObj
import com.example.engine.DoubleMirrorSides
import com.example.engine.DrawTool
import com.example.engine.HandleKind
import com.example.engine.ImageOverlayObj
import com.example.engine.LineObj
import com.example.engine.Vec2
import com.example.engine.VectorGeometry
import com.example.engine.VectorObject
import com.example.studio.AreaTargetMode
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.CanvasDotColor
import com.example.ui.theme.PhotonAmber
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.StudioBackground
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.round
import kotlin.math.roundToInt

private sealed interface ActiveDrag {
    data class Pan(val startScrX: Float, val startScrY: Float, val origPanX: Float, val origPanY: Float) : ActiveDrag
    data object Eyedropper : ActiveDrag
    data object ContourPick : ActiveDrag
    data class DoubleMirrorPick(var lastImg: Vec2) : ActiveDrag
    data class Create(val startImg: Vec2) : ActiveDrag
    data class AreaDraw(val startImg: Vec2) : ActiveDrag
    data class AreaPendingMove(val rect: AreaSelectionRect, val startImg: Vec2, val startScr: Offset) : ActiveDrag
    data class AreaMoveFrame(val origRect: AreaSelectionRect, val startImg: Vec2) : ActiveDrag
    data class AreaResizeHandle(val origRect: AreaSelectionRect, val handleId: String) : ActiveDrag
    data class Move(
        val origObj: VectorObject,
        val startImg: Vec2,
        val startScr: Offset,
        val isMaterializedArea: Boolean = false,
        val didCutBase: Boolean = false,
    ) : ActiveDrag
    data class GroupMove(
        val origMap: Map<Int, VectorObject>,
        val startImg: Vec2,
        val startScr: Offset,
    ) : ActiveDrag
    data class PointHandle(val origObj: VectorObject, val handleId: String) : ActiveDrag
    data class RotateHandle(
        val origObj: BoxVectorObject,
        val cx: Float,
        val cy: Float,
        val startAngle: Float,
        val origRot: Float,
    ) : ActiveDrag
    data class ScaleHandle(val origObj: BoxVectorObject, val handleId: String) : ActiveDrag
}

private data class PinchState(
    val startDist: Float,
    val startMidX: Float,
    val startMidY: Float,
    val startZoom: Float,
    val startPanX: Float,
    val startPanY: Float,
)

@Composable
fun StudioCanvas(
    state: StudioUiState,
    viewModel: StudioViewModel,
    modifier: Modifier = Modifier,
) {
    val latestState by rememberUpdatedState(state)
    val density = LocalDensity.current.density
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("studio_canvas")
            .onSizeChanged { size ->
                viewModel.onViewportSized(size.width.toFloat(), size.height.toFloat())
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val firstDown = awaitFirstDown(requireUnconsumed = false)
                    val pointers = LinkedHashMap<PointerId, Offset>()
                    pointers[firstDown.id] = firstDown.position

                    var activeDrag: ActiveDrag? = null
                    var pinchState: PinchState? = null
                    var liveObj: VectorObject? = null
                    var holdJob: Job? = null
                    var holdTriggered = false

                    fun cancelHoldTimer() {
                        holdJob?.cancel()
                        holdJob = null
                        viewModel.updateOverlayHoldProgress(active = false)
                    }

                    val st0 = latestState
                    fun scrToImg(pos: Offset, s: StudioUiState): Vec2 = Vec2(
                        x = (pos.x - s.panX) / max(0.05f, s.zoom),
                        y = (pos.y - s.panY) / max(0.05f, s.zoom),
                    )
                    fun imgToScr(ix: Float, iy: Float, s: StudioUiState): Offset = Offset(
                        x = ix * s.zoom + s.panX,
                        y = iy * s.zoom + s.panY,
                    )

                    val startScr = firstDown.position
                    val startImg = scrToImg(startScr, st0)

                    // Picking background color for Area Stretch / Shrink directly from the canvas drawing!
                    if (st0.pickingAreaBgColor) {
                        val pickedIdx = viewModel.sampleCompositeColorAt(startImg.x, startImg.y)
                        if (pickedIdx != null) {
                            viewModel.applyAreaStretchShrinkWithBgColor(pickedIdx)
                        } else {
                            viewModel.showToast("Toca dentro del dibujo o elige un color de la barra")
                        }
                        firstDown.consume()
                        return@awaitEachGesture
                    }

                    fun hitTestAreaHandle(rect: AreaSelectionRect, imgPt: Vec2, tolImg: Float): String? {
                        val l = rect.x.toFloat()
                        val t = rect.y.toFloat()
                        val r = rect.right.toFloat()
                        val b = rect.bottom.toFloat()
                        val mx = (l + r) / 2f
                        val my = (t + b) / 2f
                        val handles = listOf(
                            "nw" to Offset(l, t), "n" to Offset(mx, t), "ne" to Offset(r, t),
                            "e" to Offset(r, my), "se" to Offset(r, b), "s" to Offset(mx, b),
                            "sw" to Offset(l, b), "w" to Offset(l, my),
                        )
                        var bestId: String? = null
                        var bestDist = tolImg.toDouble()
                        for ((id, pt) in handles) {
                            val d = hypot((imgPt.x - pt.x).toDouble(), (imgPt.y - pt.y).toDouble())
                            if (d <= bestDist) {
                                bestDist = d
                                bestId = id
                            }
                        }
                        return bestId
                    }

                    if (st0.pickingDoubleMirrorColor) {
                        activeDrag = ActiveDrag.DoubleMirrorPick(startImg)
                        viewModel.updatePointerHud(startImg.x, startImg.y, startScr.x, startScr.y, showLoupe = true)
                    } else when (st0.tool) {
                        DrawTool.PAN -> {
                            activeDrag = ActiveDrag.Pan(startScr.x, startScr.y, st0.panX, st0.panY)
                        }
                        DrawTool.EYEDROPPER -> {
                            viewModel.pickColorAt(startImg.x, startImg.y)
                            viewModel.updatePointerHud(startImg.x, startImg.y, startScr.x, startScr.y, showLoupe = true)
                            activeDrag = ActiveDrag.Eyedropper
                        }
                        DrawTool.CONTOUR -> {
                            // Herramienta Contorno (v7): el toque elige el color objetivo y abre su modal
                            viewModel.pickContourTargetAt(startImg.x, startImg.y)
                            viewModel.updatePointerHud(startImg.x, startImg.y, startScr.x, startScr.y, showLoupe = true)
                            activeDrag = ActiveDrag.ContourPick
                        }
                        DrawTool.FILL -> {
                            viewModel.requestFloodFill(startImg.x, startImg.y, startScr.x, startScr.y, globalColor = false)
                            firstDown.consume()
                        }
                        DrawTool.FILL_COLOR -> {
                            viewModel.requestFloodFill(startImg.x, startImg.y, startScr.x, startScr.y, globalColor = true)
                            firstDown.consume()
                        }
                        DrawTool.AREA_SELECT -> {
                            val existingArea = st0.areaSelection
                            val handleTolImg = (22f * density) / max(0.05f, st0.zoom)
                            if (existingArea != null && st0.areaTargetMode == AreaTargetMode.FLOATING_LAYERS) {
                                val selList = st0.selectedObjects
                                val tolImg = (20f * density) / max(0.05f, st0.zoom)
                                val hitsGroup = selList.any { o ->
                                    VectorGeometry.hitTestObject(o, startImg.x, startImg.y, tolImg)
                                } || existingArea.contains(startImg.x, startImg.y)
                                if (hitsGroup && selList.isNotEmpty()) {
                                    activeDrag = ActiveDrag.GroupMove(selList.associateBy { it.id }, startImg, startScr)
                                } else {
                                    viewModel.clearAreaSelection()
                                    activeDrag = ActiveDrag.AreaDraw(startImg)
                                    viewModel.updateDraftAreaSelection(startImg.x, startImg.y, startImg.x, startImg.y)
                                }
                            } else if (existingArea != null && st0.areaTargetMode == AreaTargetMode.ASK_USER) {
                                if (existingArea.contains(startImg.x, startImg.y)) {
                                    viewModel.showToast("Elige abajo: Lienzo principal o Capas por encima", 2200)
                                } else {
                                    activeDrag = ActiveDrag.Pan(startScr.x, startScr.y, st0.panX, st0.panY)
                                }
                            } else if (existingArea != null && !existingArea.confirmed) {
                                val hId = hitTestAreaHandle(existingArea, startImg, handleTolImg)
                                if (hId != null) {
                                    activeDrag = ActiveDrag.AreaResizeHandle(existingArea, hId)
                                } else if (existingArea.contains(startImg.x, startImg.y)) {
                                    // Phase 1: dragging inside unconfirmed area moves ONLY the frame, never extracts!
                                    activeDrag = ActiveDrag.AreaMoveFrame(existingArea, startImg)
                                } else {
                                    viewModel.clearAreaSelection()
                                    activeDrag = ActiveDrag.AreaDraw(startImg)
                                    viewModel.updateDraftAreaSelection(startImg.x, startImg.y, startImg.x, startImg.y)
                                }
                            } else if (existingArea != null && existingArea.confirmed && existingArea.contains(startImg.x, startImg.y)) {
                                activeDrag = ActiveDrag.AreaPendingMove(existingArea, startImg, startScr)
                                if (!existingArea.cutOriginal) {
                                    holdJob = scope.launch {
                                        val startTime = System.currentTimeMillis()
                                        val totalMs = 2000L
                                        while (true) {
                                            delay(30L)
                                            val elapsed = System.currentTimeMillis() - startTime
                                            if (elapsed >= 300L) {
                                                val prog = ((elapsed - 300f) / (totalMs - 300f)).coerceIn(0f, 1f)
                                                viewModel.updateOverlayHoldProgress(
                                                    active = true,
                                                    scrX = startScr.x,
                                                    scrY = startScr.y,
                                                    progress = prog,
                                                )
                                            }
                                            if (elapsed >= totalMs) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                viewModel.activateAreaCutMode()
                                                break
                                            }
                                        }
                                    }
                                }
                            } else {
                                viewModel.clearAreaSelection()
                                activeDrag = ActiveDrag.AreaDraw(startImg)
                                viewModel.updateDraftAreaSelection(startImg.x, startImg.y, startImg.x, startImg.y)
                            }
                        }
                        DrawTool.SELECT -> {
                            val activeArea = st0.areaSelection
                            val handleTolImg = (22f * density) / max(0.05f, st0.zoom)
                            if (activeArea != null && st0.areaTargetMode == AreaTargetMode.BASE_CANVAS && !activeArea.confirmed) {
                                val hId = hitTestAreaHandle(activeArea, startImg, handleTolImg)
                                if (hId != null) {
                                    activeDrag = ActiveDrag.AreaResizeHandle(activeArea, hId)
                                } else if (activeArea.contains(startImg.x, startImg.y)) {
                                    activeDrag = ActiveDrag.AreaMoveFrame(activeArea, startImg)
                                } else {
                                    activeDrag = ActiveDrag.Pan(startScr.x, startScr.y, st0.panX, st0.panY)
                                }
                            } else if (activeArea != null && st0.areaTargetMode == AreaTargetMode.BASE_CANVAS && activeArea.confirmed && activeArea.contains(startImg.x, startImg.y)) {
                                activeDrag = ActiveDrag.AreaPendingMove(activeArea, startImg, startScr)
                                if (!activeArea.cutOriginal) {
                                    holdJob = scope.launch {
                                        val startTime = System.currentTimeMillis()
                                        val totalMs = 2000L
                                        while (true) {
                                            delay(30L)
                                            val elapsed = System.currentTimeMillis() - startTime
                                            if (elapsed >= 300L) {
                                                val prog = ((elapsed - 300f) / (totalMs - 300f)).coerceIn(0f, 1f)
                                                viewModel.updateOverlayHoldProgress(
                                                    active = true,
                                                    scrX = startScr.x,
                                                    scrY = startScr.y,
                                                    progress = prog,
                                                )
                                            }
                                            if (elapsed >= totalMs) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                viewModel.activateAreaCutMode()
                                                break
                                            }
                                        }
                                    }
                                }
                            } else {
                            val selList = st0.selectedObjects
                            val sel = st0.selectedObject
                            val tolImg = (20f * density) / max(0.05f, st0.zoom)
                            if (selList.size > 1) {
                                val grpBounds = VectorGeometry.computeCombinedBounds(selList)
                                val hitMember = selList.any { o -> VectorGeometry.hitTestObject(o, startImg.x, startImg.y, tolImg) }
                                val insideGroupBox = grpBounds != null &&
                                    startImg.x in (grpBounds.left - tolImg)..(grpBounds.right + tolImg) &&
                                    startImg.y in (grpBounds.top - tolImg)..(grpBounds.bottom + tolImg)
                                if (hitMember || insideGroupBox) {
                                    activeDrag = ActiveDrag.GroupMove(selList.associateBy { it.id }, startImg, startScr)
                                } else {
                                    val hitObj = st0.objects.lastOrNull { o ->
                                        VectorGeometry.hitTestObject(o, startImg.x, startImg.y, tolImg)
                                    }
                                    viewModel.selectObjectById(hitObj?.id)
                                    if (hitObj != null) {
                                        val nextSel = latestState.selectedObjects
                                        if (nextSel.size > 1) {
                                            activeDrag = ActiveDrag.GroupMove(nextSel.associateBy { it.id }, startImg, startScr)
                                        } else {
                                            liveObj = hitObj
                                            activeDrag = ActiveDrag.Move(hitObj, startImg, startScr)
                                        }
                                    } else {
                                        activeDrag = ActiveDrag.Pan(startScr.x, startScr.y, st0.panX, st0.panY)
                                    }
                                }
                            } else {
                            val handleHitRadius = 24f * density
                            val hitHandle = if (sel != null) {
                                VectorGeometry.getSelectionHandles(sel, st0.zoom).lastOrNull { h ->
                                    val sp = imgToScr(h.x, h.y, st0)
                                    hypot((startScr.x - sp.x).toDouble(), (startScr.y - sp.y).toDouble()) <= handleHitRadius
                                }
                            } else {
                                null
                            }

                            if (sel != null && hitHandle != null) {
                                liveObj = sel
                                when (hitHandle.kind) {
                                    HandleKind.POINT, HandleKind.CONTROL -> {
                                        activeDrag = ActiveDrag.PointHandle(sel, hitHandle.id)
                                        viewModel.updatePointerHud(hitHandle.x, hitHandle.y, startScr.x, startScr.y, showLoupe = true)
                                    }
                                    HandleKind.ROTATE -> {
                                        val box = sel as BoxVectorObject
                                        val cx = box.x + box.w / 2f
                                        val cy = box.y + box.h / 2f
                                        val ang = atan2((startImg.y - cy).toDouble(), (startImg.x - cx).toDouble()).toFloat()
                                        activeDrag = ActiveDrag.RotateHandle(box, cx, cy, ang, box.rot)
                                    }
                                    HandleKind.SCALE -> {
                                        val box = sel as BoxVectorObject
                                        activeDrag = ActiveDrag.ScaleHandle(box, hitHandle.id)
                                        viewModel.updatePointerHud(hitHandle.x, hitHandle.y, startScr.x, startScr.y, showLoupe = true)
                                    }
                                }
                            } else {
                                val hitObj = st0.objects.lastOrNull { o ->
                                    VectorGeometry.hitTestObject(o, startImg.x, startImg.y, tolImg)
                                }
                                if (hitObj != null || st0.aligningOverlayId == null) {
                                    viewModel.selectObjectById(hitObj?.id)
                                }
                                if (hitObj != null) {
                                    val postSelectGroup = if (hitObj.groupId != null) {
                                        st0.objects.filter { !it.hidden && !it.locked && it.groupId == hitObj.groupId }
                                    } else emptyList()
                                    if (postSelectGroup.size > 1) {
                                        activeDrag = ActiveDrag.GroupMove(postSelectGroup.associateBy { it.id }, startImg, startScr)
                                    } else {
                                        liveObj = hitObj
                                        activeDrag = ActiveDrag.Move(hitObj, startImg, startScr)
                                    }

                                    // 2-second long-press on an ImageOverlayObj saves it to Pattern Containers!
                                    if (hitObj is ImageOverlayObj && postSelectGroup.size <= 1) {
                                        val overlayId = hitObj.id
                                        holdJob = scope.launch {
                                            val startTime = System.currentTimeMillis()
                                            val totalMs = 2000L
                                            while (true) {
                                                delay(30L)
                                                val elapsed = System.currentTimeMillis() - startTime
                                                if (elapsed >= 350L) {
                                                    val prog = ((elapsed - 350f) / (totalMs - 350f)).coerceIn(0f, 1f)
                                                    viewModel.updateOverlayHoldProgress(
                                                        active = true,
                                                        scrX = startScr.x,
                                                        scrY = startScr.y,
                                                        progress = prog,
                                                    )
                                                }
                                                if (elapsed >= totalMs) {
                                                    holdTriggered = true
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    viewModel.requestSaveOverlayToPattern(overlayId)
                                                    break
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    activeDrag = ActiveDrag.Pan(startScr.x, startScr.y, st0.panX, st0.panY)
                                }
                            }
                            }
                            }
                        }
                        else -> {
                            val pendingObj = st0.pendingConfirmObject
                            if (pendingObj != null) {
                                // Stay in current drawing tool, but manipulate the unconfirmed curve/line/shape directly like SELECT!
                                val handleHitRadius = 26f * density
                                val hitHandle = VectorGeometry.getSelectionHandles(pendingObj, st0.zoom).lastOrNull { h ->
                                    val sp = imgToScr(h.x, h.y, st0)
                                    hypot((startScr.x - sp.x).toDouble(), (startScr.y - sp.y).toDouble()) <= handleHitRadius
                                }
                                if (hitHandle != null) {
                                    if (hitHandle.id in st0.pinnedCurveHandleIds) {
                                        viewModel.showToast("Punto unido fijo · Ajusta el centro o el otro extremo (o anula unión)", 2600)
                                    } else {
                                        liveObj = pendingObj
                                        when (hitHandle.kind) {
                                            HandleKind.POINT, HandleKind.CONTROL -> {
                                                activeDrag = ActiveDrag.PointHandle(pendingObj, hitHandle.id)
                                                viewModel.updatePointerHud(hitHandle.x, hitHandle.y, startScr.x, startScr.y, showLoupe = true)
                                            }
                                            HandleKind.ROTATE -> {
                                                val box = pendingObj as BoxVectorObject
                                                val cx = box.x + box.w / 2f
                                                val cy = box.y + box.h / 2f
                                                val ang = atan2((startImg.y - cy).toDouble(), (startImg.x - cx).toDouble()).toFloat()
                                                activeDrag = ActiveDrag.RotateHandle(box, cx, cy, ang, box.rot)
                                            }
                                            HandleKind.SCALE -> {
                                                val box = pendingObj as BoxVectorObject
                                                activeDrag = ActiveDrag.ScaleHandle(box, hitHandle.id)
                                                viewModel.updatePointerHud(hitHandle.x, hitHandle.y, startScr.x, startScr.y, showLoupe = true)
                                            }
                                        }
                                    }
                                } else {
                                    val tolImg = (20f * density) / max(0.05f, st0.zoom)
                                    if (VectorGeometry.hitTestObject(pendingObj, startImg.x, startImg.y, tolImg)) {
                                        if (st0.pinnedCurveHandleIds.isNotEmpty()) {
                                            viewModel.showToast("Punto unido fijo · Arrastra los nodos libres o anula la unión", 2400)
                                        } else {
                                            liveObj = pendingObj
                                            activeDrag = ActiveDrag.Move(pendingObj, startImg, startScr)
                                        }
                                    } else {
                                        // Do NOT start a new curve/shape until the user taps the corner Confirm button!
                                        activeDrag = ActiveDrag.Pan(startScr.x, startScr.y, st0.panX, st0.panY)
                                    }
                                }
                            } else {
                                val snapRadiusImg = if (st0.tool == DrawTool.CURVE || st0.tool == DrawTool.LINE) {
                                    (28f * density) / max(0.05f, st0.zoom)
                                } else {
                                    0f
                                }
                                val draft = viewModel.startDraftObject(st0.tool, startImg, snapRadiusImg = snapRadiusImg)
                                if (draft != null) {
                                    activeDrag = ActiveDrag.Create(Vec2(round(startImg.x), round(startImg.y)))
                                    viewModel.updatePointerHud(startImg.x, startImg.y, startScr.x, startScr.y, showLoupe = true)
                                }
                            }
                        }
                    }

                    firstDown.consume()

                    while (true) {
                        val event = awaitPointerEvent()
                        for (change in event.changes) {
                            if (change.pressed) {
                                pointers[change.id] = change.position
                            } else {
                                pointers.remove(change.id)
                            }
                            change.consume()
                        }

                        if (pointers.isEmpty()) break

                        if (holdTriggered) continue

                        if (pointers.size >= 2) {
                            cancelHoldTimer()
                            val list = pointers.values.toList()
                            val p0 = list[0]
                            val p1 = list[1]
                            val dist = max(1f, hypot((p1.x - p0.x).toDouble(), (p1.y - p0.y).toDouble()).toFloat())
                            val midX = (p0.x + p1.x) / 2f
                            val midY = (p0.y + p1.y) / 2f

                            val curPinch = pinchState
                            if (curPinch == null) {
                                if (activeDrag is ActiveDrag.Create) {
                                    viewModel.cancelDraft()
                                }
                                activeDrag = null
                                viewModel.hideLoupeAndMeasure()
                                val cur = latestState
                                pinchState = PinchState(
                                    startDist = dist,
                                    startMidX = midX,
                                    startMidY = midY,
                                    startZoom = cur.zoom,
                                    startPanX = cur.panX,
                                    startPanY = cur.panY,
                                )
                            } else {
                                val scale = dist / curPinch.startDist
                                val newZoom = (curPinch.startZoom * scale).coerceIn(0.05f, 80f)
                                val imgMidX = (curPinch.startMidX - curPinch.startPanX) / curPinch.startZoom
                                val imgMidY = (curPinch.startMidY - curPinch.startPanY) / curPinch.startZoom
                                viewModel.setTransform(
                                    zoom = newZoom,
                                    panX = midX - imgMidX * newZoom,
                                    panY = midY - imgMidY * newZoom,
                                )
                            }
                            continue
                        } else if (pinchState != null) {
                            pinchState = null
                            continue
                        }

                        val scrPos = pointers.values.first()
                        val curState = latestState
                        val imgPt = scrToImg(scrPos, curState)
                        val drag = activeDrag ?: continue

                        when (drag) {
                            is ActiveDrag.Pan -> {
                                viewModel.setTransform(
                                    zoom = curState.zoom,
                                    panX = drag.origPanX + (scrPos.x - drag.startScrX),
                                    panY = drag.origPanY + (scrPos.y - drag.startScrY),
                                )
                            }
                            is ActiveDrag.Eyedropper -> {
                                viewModel.pickColorAt(imgPt.x, imgPt.y)
                                viewModel.updatePointerHud(imgPt.x, imgPt.y, scrPos.x, scrPos.y, showLoupe = true)
                            }
                            is ActiveDrag.ContourPick -> {
                                // El modal ya se abrió con el toque inicial; solo sigue la lupa
                                viewModel.updatePointerHud(imgPt.x, imgPt.y, scrPos.x, scrPos.y, showLoupe = true)
                            }
                            is ActiveDrag.DoubleMirrorPick -> {
                                drag.lastImg = imgPt
                                viewModel.updatePointerHud(imgPt.x, imgPt.y, scrPos.x, scrPos.y, showLoupe = true)
                            }
                            is ActiveDrag.Create -> {
                                viewModel.updateDraftObject(drag.startImg, imgPt, scrPos.x, scrPos.y)
                            }
                            is ActiveDrag.AreaDraw -> {
                                viewModel.updateDraftAreaSelection(drag.startImg.x, drag.startImg.y, imgPt.x, imgPt.y)
                            }
                            is ActiveDrag.AreaMoveFrame -> {
                                val dx = round(imgPt.x - drag.startImg.x).toInt()
                                val dy = round(imgPt.y - drag.startImg.y).toInt()
                                viewModel.moveAreaSelectionFrame(drag.origRect, dx, dy)
                            }
                            is ActiveDrag.AreaResizeHandle -> {
                                val o = drag.origRect
                                var l = o.x
                                var t = o.y
                                var r = o.right
                                var b = o.bottom
                                val ix = round(imgPt.x).toInt()
                                val iy = round(imgPt.y).toInt()
                                if ('w' in drag.handleId) l = ix.coerceIn(0, r - 2)
                                if ('e' in drag.handleId) r = ix.coerceIn(l + 2, curState.canvasWidth)
                                if ('n' in drag.handleId) t = iy.coerceIn(0, b - 2)
                                if ('s' in drag.handleId) b = iy.coerceIn(t + 2, curState.canvasHeight)
                                viewModel.setExactAreaSelectionBoundsLive(l, t, r, b)
                            }
                            is ActiveDrag.AreaPendingMove -> {
                                val moveScrDist = hypot(
                                    (scrPos.x - drag.startScr.x).toDouble(),
                                    (scrPos.y - drag.startScr.y).toDouble(),
                                )
                                if (moveScrDist > 10.0 * density) {
                                    cancelHoldTimer()
                                    val mat = viewModel.materializeAreaSelectionForDrag()
                                    if (mat != null) {
                                        val (createdOverlay, didCutBase) = mat
                                        val newMove = ActiveDrag.Move(
                                            origObj = createdOverlay,
                                            startImg = drag.startImg,
                                            startScr = drag.startScr,
                                            isMaterializedArea = true,
                                            didCutBase = didCutBase,
                                        )
                                        activeDrag = newMove
                                        val dx = round(imgPt.x - drag.startImg.x)
                                        val dy = round(imgPt.y - drag.startImg.y)
                                        val moved = createdOverlay.translated(dx, dy)
                                        liveObj = moved
                                        viewModel.replaceObjectLive(moved)
                                        viewModel.updatePointerHud(imgPt.x, imgPt.y, scrPos.x, scrPos.y, showLoupe = false)
                                    } else {
                                        activeDrag = null
                                    }
                                }
                            }
                            is ActiveDrag.GroupMove -> {
                                val dx = round(imgPt.x - drag.startImg.x)
                                val dy = round(imgPt.y - drag.startImg.y)
                                viewModel.translateObjectsLive(drag.origMap, dx, dy, imgPt.x, imgPt.y, scrPos.x, scrPos.y)
                            }
                            is ActiveDrag.Move -> {
                                val moveScrDist = hypot(
                                    (scrPos.x - drag.startScr.x).toDouble(),
                                    (scrPos.y - drag.startScr.y).toDouble(),
                                )
                                if (moveScrDist > 12.0 * density) {
                                    cancelHoldTimer()
                                }
                                if (holdJob == null || moveScrDist > 12.0 * density) {
                                    val dx = round(imgPt.x - drag.startImg.x)
                                    val dy = round(imgPt.y - drag.startImg.y)
                                    val moved = drag.origObj.translated(dx, dy)
                                    liveObj = moved
                                    viewModel.translateObjectsLive(
                                        origObjects = mapOf(drag.origObj.id to drag.origObj),
                                        dx = dx,
                                        dy = dy,
                                        ptrX = imgPt.x,
                                        ptrY = imgPt.y,
                                        scrX = scrPos.x,
                                        scrY = scrPos.y,
                                    )
                                }
                            }
                            is ActiveDrag.PointHandle -> {
                                val current = liveObj ?: drag.origObj
                                var tx = round(imgPt.x)
                                var ty = round(imgPt.y)
                                var measure: String? = null
                                val updated: VectorObject = when (current) {
                                    is LineObj -> {
                                        if (curState.snapAngle) {
                                            val ax = if (drag.handleId == "p1") current.x2 else current.x1
                                            val ay = if (drag.handleId == "p1") current.y2 else current.y1
                                            val sn = VectorGeometry.applySnapAngle(ax, ay, tx, ty, true)
                                            tx = round(sn.x)
                                            ty = round(sn.y)
                                        }
                                        val nextLine = if (drag.handleId == "p1") {
                                            current.copy(x1 = tx, y1 = ty)
                                        } else {
                                            current.copy(x2 = tx, y2 = ty)
                                        }
                                        val len = hypot((nextLine.x2 - nextLine.x1).toDouble(), (nextLine.y2 - nextLine.y1).toDouble()).roundToInt()
                                        val ang = (atan2((nextLine.y2 - nextLine.y1).toDouble(), (nextLine.x2 - nextLine.x1).toDouble()) * 180.0 / PI).roundToInt()
                                        measure = "L:${len}px · $ang°"
                                        nextLine
                                    }
                                    is CurveObj -> when (drag.handleId) {
                                        "p1" -> current.copy(x1 = tx, y1 = ty)
                                        "pc" -> current.copy(cx = tx, cy = ty)
                                        else -> current.copy(x2 = tx, y2 = ty)
                                    }
                                    else -> current
                                }
                                liveObj = updated
                                if (drag.handleId == "p1" || drag.handleId == "p2") {
                                    viewModel.moveEndpointHandleLive(
                                        updated = updated,
                                        handleId = drag.handleId,
                                        tx = tx,
                                        ty = ty,
                                        scrX = scrPos.x,
                                        scrY = scrPos.y,
                                        measure = measure,
                                    )
                                } else {
                                    viewModel.replaceObjectLive(
                                        updated = updated,
                                        loupeImg = Vec2(tx, ty),
                                        scrX = scrPos.x,
                                        scrY = scrPos.y,
                                        measure = measure,
                                    )
                                }
                            }
                            is ActiveDrag.RotateHandle -> {
                                val ang = atan2((imgPt.y - drag.cy).toDouble(), (imgPt.x - drag.cx).toDouble()).toFloat()
                                var newRot = drag.origRot + (ang - drag.startAngle)
                                if (curState.snapAngle) {
                                    val step = (PI / 12.0).toFloat()
                                    newRot = round(newRot / step) * step
                                }
                                val updated = drag.origObj.withBox(
                                    x = drag.origObj.x,
                                    y = drag.origObj.y,
                                    w = drag.origObj.w,
                                    h = drag.origObj.h,
                                    rot = newRot,
                                )
                                liveObj = updated
                                val deg = (newRot * 180.0 / PI).roundToInt()
                                viewModel.replaceObjectLive(updated = updated, measure = "Rot: $deg°")
                            }
                            is ActiveDrag.ScaleHandle -> {
                                val updated = VectorGeometry.scaleBoxObject(drag.origObj, drag.handleId, imgPt)
                                liveObj = updated
                                val measure = "${abs(updated.w).roundToInt()}×${abs(updated.h).roundToInt()}px"
                                viewModel.replaceObjectLive(
                                    updated = updated,
                                    loupeImg = imgPt,
                                    scrX = scrPos.x,
                                    scrY = scrPos.y,
                                    measure = measure,
                                )
                            }
                        }
                    }

                    cancelHoldTimer()

                    if (!holdTriggered) {
                        val snapRadiusImg = (28f * density) / max(0.05f, latestState.zoom)
                        when (val finished = activeDrag) {
                            is ActiveDrag.Create -> viewModel.commitDraft(snapRadiusImg = snapRadiusImg)
                            is ActiveDrag.AreaDraw -> viewModel.commitDraftAreaSelection()
                            is ActiveDrag.AreaMoveFrame,
                            is ActiveDrag.AreaResizeHandle -> viewModel.finishMoveOrResizeAreaFrame()
                            is ActiveDrag.AreaPendingMove -> viewModel.hideLoupeAndMeasure()
                            is ActiveDrag.GroupMove -> viewModel.commitTransform()
                            is ActiveDrag.Move -> {
                                if (finished.isMaterializedArea) {
                                    viewModel.commitMaterializedAreaDrag(finished.didCutBase)
                                } else if (liveObj != null && liveObj != finished.origObj) {
                                    viewModel.commitTransform()
                                } else {
                                    viewModel.hideLoupeAndMeasure()
                                }
                            }
                            is ActiveDrag.PointHandle -> {
                                viewModel.commitTransform()
                                val movedObj = liveObj
                                if ((movedObj is CurveObj || movedObj is LineObj) && (finished.handleId == "p1" || finished.handleId == "p2")) {
                                    viewModel.checkCurveHandleJoinOnRelease(
                                        curveId = movedObj.id,
                                        handleId = finished.handleId,
                                        snapRadiusImg = snapRadiusImg,
                                    )
                                }
                            }
                            is ActiveDrag.RotateHandle,
                            is ActiveDrag.ScaleHandle -> viewModel.commitTransform()
                            is ActiveDrag.DoubleMirrorPick -> {
                                viewModel.hideLoupeAndMeasure()
                                val pickedIdx = viewModel.sampleCompositeColorAt(finished.lastImg.x, finished.lastImg.y)
                                if (pickedIdx != null) {
                                    viewModel.applyDoubleQuarterColorMirror(pickedIdx)
                                } else {
                                    viewModel.showToast("Toca dentro del dibujo o elige un color de la barra")
                                }
                            }
                            else -> {
                                // Con un relleno en dos toques pendiente, la lupa se queda visible
                                // hasta confirmar (botón ✓ o Space) o cancelar el relleno.
                                if (latestState.pendingFill == null) viewModel.hideLoupeAndMeasure()
                            }
                        }
                    }
                }
            },
    ) {
        // 1. Precision CAD drafting table backdrop (customizable theme & backdrop color)
        val appearance = state.appearance
        drawRect(color = appearance.effectiveBackdropColor)
        if (appearance.showDraftingGrid) {
            val minorStep = 24f * density
            val minorSw = 0.75f * density
            val majorSw = 1.0f * density
            var colIdx = 0
            var gx = 0f
            while (gx <= size.width) {
                val isMajor = colIdx % 4 == 0
                drawLine(
                    color = if (isMajor) appearance.theme.gridMajor else appearance.theme.gridMinor,
                    start = Offset(gx, 0f),
                    end = Offset(gx, size.height),
                    strokeWidth = if (isMajor) majorSw else minorSw,
                )
                gx += minorStep
                colIdx++
            }
            var rowIdx = 0
            var gy = 0f
            while (gy <= size.height) {
                val isMajor = rowIdx % 4 == 0
                drawLine(
                    color = if (isMajor) appearance.theme.gridMajor else appearance.theme.gridMinor,
                    start = Offset(0f, gy),
                    end = Offset(size.width, gy),
                    strokeWidth = if (isMajor) majorSw else minorSw,
                )
                gy += minorStep
                rowIdx++
            }
        }

        // 2. Transformed BMP + Vectors + Overlays + Protected Colors Shield + Guides
        withTransform({
            translate(left = state.panX, top = state.panY)
            scale(scaleX = state.zoom, scaleY = state.zoom, pivot = Offset.Zero)
        }) {
            drawPhotonImageAndVectors(
                baseBitmap = state.baseBitmap,
                protectedMaskBitmap = state.protectedMaskBitmap,
                canvasWidth = state.canvasWidth,
                canvasHeight = state.canvasHeight,
                objects = state.objects,
                draftObject = state.draftObject,
                palette = viewModel.palette,
                zoom = state.zoom,
                showGuides = state.showGuides || state.pickingDoubleMirrorColor,
                showFrame = true,
                hasTransparentCutouts = state.hasTransparentCutouts,
            )

            // Double Quarter Mirror visual guide overlay (Q2 -> Q1 cyan, Q3 -> Q4 amber)
            if (state.pickingDoubleMirrorColor && state.canvasWidth >= 4 && state.canvasHeight > 0) {
                val cw = state.canvasWidth
                val ch = state.canvasHeight
                val mid = cw / 2
                val q1 = mid / 2
                val q3 = mid + (cw - mid) / 2
                val y0 = (state.doubleMirrorYRange?.first ?: 0).coerceIn(0, ch - 1).toFloat()
                val y1 = (state.doubleMirrorYRange?.second ?: ch).coerceIn(y0.toInt() + 1, ch).toFloat()
                val bandH = (y1 - y0).coerceAtLeast(1f)
                val midY = y0 + bandH * 0.5f
                val invZ = 1f / max(0.05f, state.zoom)
                val doLeft = state.doubleMirrorSides == DoubleMirrorSides.BOTH || state.doubleMirrorSides == DoubleMirrorSides.LEFT_ONLY
                val doRight = state.doubleMirrorSides == DoubleMirrorSides.BOTH || state.doubleMirrorSides == DoubleMirrorSides.RIGHT_ONLY
                val arrowHalfW = 14f * density * invZ
                val arrowHalfH = 10f * density * invZ
                val arrowStroke = 2.6f * density * invZ

                if (doLeft) {
                    drawRect(
                        color = PhotonCyan.copy(alpha = 0.14f),
                        topLeft = Offset(q1.toFloat(), y0),
                        size = Size((mid - q1).toFloat(), bandH),
                    )
                    drawRect(
                        color = PhotonCyan.copy(alpha = 0.8f),
                        topLeft = Offset(q1.toFloat(), y0),
                        size = Size((mid - q1).toFloat(), bandH),
                        style = Stroke(width = 1.6f * density * invZ),
                    )
                    val ax = q1.toFloat()
                    drawLine(PhotonCyan, Offset(ax + arrowHalfW, midY), Offset(ax - arrowHalfW, midY), strokeWidth = arrowStroke)
                    val head = Path().apply {
                        moveTo(ax - arrowHalfW, midY)
                        lineTo(ax - arrowHalfW + arrowHalfH, midY - arrowHalfH * 0.7f)
                        lineTo(ax - arrowHalfW + arrowHalfH, midY + arrowHalfH * 0.7f)
                        close()
                    }
                    drawPath(head, PhotonCyan)
                }
                if (doRight) {
                    drawRect(
                        color = PhotonAmber.copy(alpha = 0.14f),
                        topLeft = Offset(mid.toFloat(), y0),
                        size = Size((q3 - mid).toFloat(), bandH),
                    )
                    drawRect(
                        color = PhotonAmber.copy(alpha = 0.8f),
                        topLeft = Offset(mid.toFloat(), y0),
                        size = Size((q3 - mid).toFloat(), bandH),
                        style = Stroke(width = 1.6f * density * invZ),
                    )
                    val ax = q3.toFloat()
                    drawLine(PhotonAmber, Offset(ax - arrowHalfW, midY), Offset(ax + arrowHalfW, midY), strokeWidth = arrowStroke)
                    val head = Path().apply {
                        moveTo(ax + arrowHalfW, midY)
                        lineTo(ax + arrowHalfW - arrowHalfH, midY - arrowHalfH * 0.7f)
                        lineTo(ax + arrowHalfW - arrowHalfH, midY + arrowHalfH * 0.7f)
                        close()
                    }
                    drawPath(head, PhotonAmber)
                }
            }
        }

        // 2A. Cuadrícula de píxeles estilo MS Paint / Photoshop (visible al hacer zoom >= 5.5x)
        if (appearance.showPixelGrid && state.zoom >= 5.5f) {
            val z = state.zoom
            val visX0 = kotlin.math.floor((-state.panX) / z).toInt().coerceIn(0, state.canvasWidth)
            val visX1 = kotlin.math.ceil((size.width - state.panX) / z).toInt().coerceIn(0, state.canvasWidth)
            val visY0 = kotlin.math.floor((-state.panY) / z).toInt().coerceIn(0, state.canvasHeight)
            val visY1 = kotlin.math.ceil((size.height - state.panY) / z).toInt().coerceIn(0, state.canvasHeight)
            val yTop = (state.panY + visY0 * z).coerceIn(0f, size.height)
            val yBot = (state.panY + visY1 * z).coerceIn(0f, size.height)
            val xLeft = (state.panX + visX0 * z).coerceIn(0f, size.width)
            val xRight = (state.panX + visX1 * z).coerceIn(0f, size.width)
            val gridAlpha = ((z - 5.5f) / 6f).coerceIn(0.22f, 0.52f)
            val gridColor = androidx.compose.ui.graphics.Color(0xFF7A8599).copy(alpha = gridAlpha)
            val lineStroke = max(1f, 0.65f * density)
            if (visX1 - visX0 <= 260) {
                for (px in visX0..visX1) {
                    val sx = state.panX + px * z
                    drawLine(
                        color = gridColor,
                        start = Offset(sx, yTop),
                        end = Offset(sx, yBot),
                        strokeWidth = lineStroke,
                    )
                }
            }
            if (visY1 - visY0 <= 360) {
                for (py in visY0..visY1) {
                    val sy = state.panY + py * z
                    drawLine(
                        color = gridColor,
                        start = Offset(xLeft, sy),
                        end = Offset(xRight, sy),
                        strokeWidth = lineStroke,
                    )
                }
            }
        }

        // 2B. Connectable curve/line endpoint markers when using CURVE or LINE tool
        if ((state.tool == DrawTool.CURVE || state.tool == DrawTool.LINE) && state.objects.isNotEmpty()) {
            drawCurveSnapTargets(
                objects = state.objects,
                excludeObjId = state.pendingConfirmObjectId ?: state.draftObject?.id,
                zoom = state.zoom,
                panX = state.panX,
                panY = state.panY,
                densityPx = density,
            )
        }

        // 3. Selection Gizmo (single object OR grouped multi-selection + joint diamonds)
        val selList = state.selectedObjects
        if (selList.size > 1 && state.areaTargetMode != AreaTargetMode.ASK_USER) {
            drawGroupSelectionGizmo(
                objects = selList,
                endpointJoints = state.endpointJoints,
                zoom = state.zoom,
                panX = state.panX,
                panY = state.panY,
                densityPx = density,
            )
        } else {
            val sel = selList.firstOrNull()
            if (sel != null) {
                val isPending = sel.id == state.pendingConfirmObjectId
                val joinedHandles = state.endpointJoints
                    .mapNotNull { j ->
                        when {
                            j.objAId == sel.id -> j.handleA
                            j.objBId == sel.id -> j.handleB
                            else -> null
                        }
                    }
                    .toSet()
                val pinSet = if (isPending) state.pinnedCurveHandleIds + joinedHandles else joinedHandles
                drawSelectionGizmo(
                    obj = sel,
                    zoom = state.zoom,
                    panX = state.panX,
                    panY = state.panY,
                    densityPx = density,
                    pinnedHandleIds = pinSet,
                    pendingCurveJoin = if (isPending) state.pendingCurveJoin else null,
                )
            }
        }

        // 4. Area Selection Marquee (Copy = Emerald/Cyan, 2-Second Cut = Amber)
        val marquee = state.draftAreaRect ?: state.areaSelection
        if (marquee != null) {
            drawAreaSelectionMarquee(
                rect = marquee,
                zoom = state.zoom,
                panX = state.panX,
                panY = state.panY,
                densityPx = density,
                isDraft = state.draftAreaRect != null,
            )
        }

        // 5. 2-Second Hold Progress Ring (Amber = Area Cut Mode, Emerald = Save Overlay to Pattern)
        drawOverlayHoldRing(
            hold = state.overlayHoldState,
            densityPx = density,
            accentColor = if (state.areaSelection != null) PhotonAmber else PhotonEmerald,
        )
    }
}
