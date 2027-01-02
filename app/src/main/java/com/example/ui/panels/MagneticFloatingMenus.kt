package com.example.ui.panels

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BorderOuter
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.DrawTool
import com.example.engine.PaletteMode
import com.example.engine.PhotonPalette
import com.example.i18n.tr
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.PhotonAmber
import com.example.ui.theme.PhotonAmberContainer
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonCyanContainer
import com.example.ui.theme.PhotonDrawToolIcon
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.PhotonEmeraldContainer
import com.example.ui.theme.PhotonFuchsia
import com.example.ui.theme.PhotonMagenta
import com.example.ui.theme.PhotonRose
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderAccent
import com.example.ui.theme.StudioOnPrimary
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceMuted
import com.example.ui.theme.StudioOnSurfaceSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceVariant
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 8 posiciones magnéticas de anclaje para los 2 menús flotantes (Herramientas y Colores):
 * - 4 lados: se despliegan como barra minimalista tipo píldora.
 * - 4 esquinas: se despliegan en **Modo Abanico Radial pegado a la esquina**, con 3 anillos
 *   concéntricos giratorios independientes controlados por un único detector de gestos a 60fps.
 */
enum class MagneticAnchor(val id: String, val isCorner: Boolean) {
    LEFT("left", false),
    RIGHT("right", false),
    TOP("top", false),
    BOTTOM("bottom", false),
    TOP_LEFT("top_left", true),
    TOP_RIGHT("top_right", true),
    BOTTOM_LEFT("bottom_left", true),
    BOTTOM_RIGHT("bottom_right", true);

    val isHorizontalSide: Boolean get() = this == TOP || this == BOTTOM
    val isVerticalSide: Boolean get() = this == LEFT || this == RIGHT

    /** Ángulos inicial y final (en grados) del abanico radial hacia el interior de la pantalla. */
    fun fanAngleRangeDeg(): Pair<Float, Float> = when (this) {
        BOTTOM_LEFT -> -88f to -2f
        BOTTOM_RIGHT -> -178f to -92f
        TOP_LEFT -> 2f to 88f
        TOP_RIGHT -> 92f to 178f
        else -> -88f to -2f
    }

    /** Ángulo medio de la esquina hacia el interior de la pantalla. */
    fun fanMidDeg(): Float = when (this) {
        BOTTOM_LEFT -> -45f
        BOTTOM_RIGHT -> -135f
        TOP_LEFT -> 45f
        TOP_RIGHT -> 135f
        else -> -45f
    }

    /** Ángulo inicial para arcos Compose (0° = derecha, sentido horario). */
    fun startArcDeg(): Float = when (this) {
        BOTTOM_LEFT -> -90f
        BOTTOM_RIGHT -> -180f
        TOP_LEFT -> 0f
        TOP_RIGHT -> 90f
        else -> -90f
    }

    val isLeftCorner: Boolean get() = this == TOP_LEFT || this == BOTTOM_LEFT
    val isTopCorner: Boolean get() = this == TOP_LEFT || this == TOP_RIGHT

    companion object {
        fun fromId(id: String?, fallback: MagneticAnchor): MagneticAnchor =
            entries.firstOrNull { it.id == id } ?: fallback

        fun snapTo(x: Float, y: Float, width: Float, height: Float): MagneticAnchor {
            if (width <= 1f || height <= 1f) return LEFT
            val nx = (x / width).coerceIn(0f, 1f)
            val ny = (y / height).coerceIn(0f, 1f)
            val cornerZone = 0.26f
            val nearL = nx <= cornerZone
            val nearR = nx >= 1f - cornerZone
            val nearT = ny <= cornerZone
            val nearB = ny >= 1f - cornerZone
            return when {
                nearL && nearT -> TOP_LEFT
                nearR && nearT -> TOP_RIGHT
                nearL && nearB -> BOTTOM_LEFT
                nearR && nearB -> BOTTOM_RIGHT
                else -> {
                    val dLeft = nx
                    val dRight = 1f - nx
                    val dTop = ny
                    val dBottom = 1f - ny
                    val m = min(min(dLeft, dRight), min(dTop, dBottom))
                    when (m) {
                        dLeft -> LEFT
                        dRight -> RIGHT
                        dTop -> TOP
                        else -> BOTTOM
                    }
                }
            }
        }

        fun computeArcOffsetsDp(
            anchor: MagneticAnchor,
            radiusDp: Float,
            count: Int,
        ): List<Pair<Float, Float>> {
            if (count <= 0) return emptyList()
            val (startDeg, endDeg) = anchor.fanAngleRangeDeg()
            return List(count) { idx ->
                val t = if (count > 1) idx.toFloat() / (count - 1) else 0.5f
                val rad = (startDeg + (endDeg - startDeg) * t) * (PI / 180.0)
                (cos(rad) * radiusDp).toFloat() to (sin(rad) * radiusDp).toFloat()
            }
        }
    }
}

object MagneticDockPreferences {
    private const val PREFS = "photon_magnetic_docks_v26"
    private const val KEY_TOOLS = "tools_anchor"
    private const val KEY_COLORS = "colors_anchor"

    fun loadToolsAnchor(context: Context): MagneticAnchor =
        MagneticAnchor.fromId(
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_TOOLS, null),
            MagneticAnchor.LEFT,
        )

    fun loadColorsAnchor(context: Context): MagneticAnchor =
        MagneticAnchor.fromId(
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_COLORS, null),
            MagneticAnchor.RIGHT,
        )

    fun saveToolsAnchor(context: Context, anchor: MagneticAnchor) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_TOOLS, anchor.id).apply()
    }

    fun saveColorsAnchor(context: Context, anchor: MagneticAnchor) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_COLORS, anchor.id).apply()
    }
}

private sealed interface FanItem {
    val id: String
    val label: String
    val tag: String
}

private data class DrawToolFanItem(
    val tool: DrawTool,
    override val id: String,
    override val label: String,
    override val tag: String,
) : FanItem

private data class ActionFanItem(
    override val id: String,
    override val label: String,
    override val tag: String,
    val icon: ImageVector,
    val accent: Color,
    val isActive: Boolean = false,
    val isHighlighted: Boolean = false,
    val badgeCount: Int = 0,
    val onClick: () -> Unit,
) : FanItem

private data class PlacedOrb(
    val centerX: Float,
    val centerY: Float,
    val onTap: () -> Unit,
    val onLongPress: () -> Unit,
)

private val DOCK_DRAW_TOOLS = listOf(
    DrawToolFanItem(DrawTool.SELECT, "select", "Seleccionar", "fab_tool_select"),
    DrawToolFanItem(DrawTool.AREA_SELECT, "area", "Área", "fab_tool_area"),
    DrawToolFanItem(DrawTool.PAN, "pan", "Mover", "fab_tool_pan"),
    DrawToolFanItem(DrawTool.FREEHAND, "freehand", "Trazo", "fab_tool_brush"),
    DrawToolFanItem(DrawTool.LINE, "line", "Línea", "fab_tool_line"),
    DrawToolFanItem(DrawTool.CURVE, "curve", "Curva", "fab_tool_curve"),
    DrawToolFanItem(DrawTool.FILL, "fill", "Relleno", "fab_tool_flood_fill"),
    DrawToolFanItem(DrawTool.FILL_COLOR, "fill_color", "Reemplazar", "fab_tool_fill_color"),
    DrawToolFanItem(DrawTool.EYEDROPPER, "eyedropper", "Gotero", "fab_tool_eyedropper"),
    DrawToolFanItem(DrawTool.CONTOUR, "contour", "Contorno", "fab_tool_contour"),
    DrawToolFanItem(DrawTool.RECT, "rect", "Cuadro", "fab_tool_rect"),
    DrawToolFanItem(DrawTool.ELLIPSE, "ellipse", "Elipse", "fab_tool_ellipse"),
    DrawToolFanItem(DrawTool.TRIANGLE, "triangle", "Triángulo", "fab_tool_triangle"),
)

private val STROKE_PRESETS = listOf(1, 2, 4, 8, 12, 20)

private const val RING_1_DP = 88f
private const val RING_2_DP = 148f
private const val RING_3_DP = 208f
private const val FAN_BACKDROP_RADIUS_DP = 246f
private const val ORB_SIZE_DP = 38f

private const val RING_1_STEP_DEG = 34f
private const val RING_2_STEP_DEG = 23f
private const val RING_3_STEP_DEG = 16f

private const val FAN_VISIBLE_HALF_DEG = 42f
private const val FAN_FADE_START_DEG = 34f

private fun shortestAngleDeltaDeg(fromDeg: Float, toDeg: Float): Float {
    var d = (toDeg - fromDeg) % 360f
    if (d > 180f) d -= 360f
    if (d < -180f) d += 360f
    return d
}

private fun wrapConveyorRelDeg(index: Int, stepDeg: Float, ringDeg: Float, itemCount: Int): Float {
    if (itemCount <= 0) return 0f
    val totalTrack = itemCount * stepDeg
    var rel = ((index * stepDeg + ringDeg) % totalTrack + totalTrack) % totalTrack
    if (rel > totalTrack * 0.5f) rel -= totalTrack
    return rel
}

/**
 * Comprueba si un punto en pantalla cae dentro del área de cristal esmerilado pegada a la esquina.
 */
private fun isInsideCornerFan(
    pos: Offset,
    anchor: MagneticAnchor,
    centerX: Float,
    centerY: Float,
    outerRadiusPx: Float,
    wallX: Float,
    wallY: Float,
): Boolean {
    val dx = pos.x - centerX
    val dy = pos.y - centerY
    val dist = hypot(dx, dy)
    val inRadius = dist <= outerRadiusPx
    val inHoriz = if (anchor.isLeftCorner) pos.x >= wallX - 2f else pos.x <= wallX + 2f
    val inVert = if (anchor.isTopCorner) pos.y >= wallY - 2f else pos.y <= wallY + 2f
    return inRadius && inHoriz && inVert
}

/**
 * Dibuja un abanico radial de cristal esmerilado **perfectamente alineado y pegado a la esquina**
 * sobre un `Canvas` de pantalla completa (evitando el recorte de Compose cuando `2 * R > ancho pantalla`).
 */
@Composable
private fun CornerFlushFrostedBackdrop(
    anchor: MagneticAnchor,
    centerX: Float,
    centerY: Float,
    wallX: Float,
    wallY: Float,
    progress: Float,
) {
    val density = LocalDensity.current
    val rOuterPx = with(density) { (FAN_BACKDROP_RADIUS_DP * progress).dp.toPx() }
    val r1Px = with(density) { (RING_1_DP * progress).dp.toPx() }
    val r2Px = with(density) { (RING_2_DP * progress).dp.toPx() }
    val r3Px = with(density) { (RING_3_DP * progress).dp.toPx() }

    val isDark = StudioSurface.luminance() < 0.5f
    val glassFill = if (isDark) {
        Color(0xFF141C27).copy(alpha = 0.88f * progress)
    } else {
        Color(0xFFF8FAFC).copy(alpha = 0.92f * progress)
    }
    val guideStroke = if (isDark) {
        Color.White.copy(alpha = 0.14f * progress)
    } else {
        Color(0xFF0F172A).copy(alpha = 0.12f * progress)
    }
    val outerBorder = if (isDark) {
        Color.White.copy(alpha = 0.24f * progress)
    } else {
        Color(0xFF0F172A).copy(alpha = 0.20f * progress)
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        if (rOuterPx <= 4f) return@Canvas
        val signX = if (anchor.isLeftCorner) 1f else -1f
        val signY = if (anchor.isTopCorner) 1f else -1f

        val startDeg = anchor.startArcDeg()
        val endDeg = startDeg + 90f
        val steps = 36

        val bgPath = Path().apply {
            moveTo(wallX, wallY)
            // Desde la esquina hacia el punto inicial del arco sobre una pared
            val a0 = startDeg * (PI / 180.0)
            val px0 = (centerX + cos(a0) * rOuterPx).toFloat()
            val py0 = (centerY + sin(a0) * rOuterPx).toFloat()
            if (anchor == MagneticAnchor.BOTTOM_LEFT || anchor == MagneticAnchor.TOP_RIGHT) {
                lineTo(wallX, py0)
            } else {
                lineTo(px0, wallY)
            }
            for (s in 0..steps) {
                val a = (startDeg + (endDeg - startDeg) * (s.toFloat() / steps)) * (PI / 180.0)
                val px = (centerX + cos(a) * rOuterPx).toFloat()
                val py = (centerY + sin(a) * rOuterPx).toFloat()
                val clampedX = if (signX > 0f) px.coerceAtLeast(wallX) else px.coerceAtMost(wallX)
                val clampedY = if (signY > 0f) py.coerceAtLeast(wallY) else py.coerceAtMost(wallY)
                lineTo(clampedX, clampedY)
            }
            val a1 = endDeg * (PI / 180.0)
            val px1 = (centerX + cos(a1) * rOuterPx).toFloat()
            val py1 = (centerY + sin(a1) * rOuterPx).toFloat()
            if (anchor == MagneticAnchor.BOTTOM_LEFT || anchor == MagneticAnchor.TOP_RIGHT) {
                lineTo(px1, wallY)
            } else {
                lineTo(wallX, py1)
            }
            close()
        }
        drawPath(bgPath, color = glassFill)

        // Borde exterior suave del arco
        val borderPath = Path()
        for (s in 0..steps) {
            val a = (startDeg + (endDeg - startDeg) * (s.toFloat() / steps)) * (PI / 180.0)
            val px = (centerX + cos(a) * rOuterPx).toFloat()
            val py = (centerY + sin(a) * rOuterPx).toFloat()
            val clampedX = if (signX > 0f) px.coerceAtLeast(wallX) else px.coerceAtMost(wallX)
            val clampedY = if (signY > 0f) py.coerceAtLeast(wallY) else py.coerceAtMost(wallY)
            if (s == 0) borderPath.moveTo(clampedX, clampedY) else borderPath.lineTo(clampedX, clampedY)
        }
        drawPath(borderPath, color = outerBorder, style = Stroke(width = 1.5.dp.toPx()))

        // 3 guías de anillos concéntricos alineadas exactamente al centro del botón
        listOf(r1Px, r2Px, r3Px).forEach { rr ->
            val guidePath = Path()
            for (s in 0..steps) {
                val a = (startDeg + (endDeg - startDeg) * (s.toFloat() / steps)) * (PI / 180.0)
                val px = (centerX + cos(a) * rr).toFloat()
                val py = (centerY + sin(a) * rr).toFloat()
                val clampedX = if (signX > 0f) px.coerceAtLeast(wallX) else px.coerceAtMost(wallX)
                val clampedY = if (signY > 0f) py.coerceAtLeast(wallY) else py.coerceAtMost(wallY)
                if (s == 0) guidePath.moveTo(clampedX, clampedY) else guidePath.lineTo(clampedX, clampedY)
            }
            drawPath(guidePath, color = guideStroke, style = Stroke(width = 1.dp.toPx()))
        }
    }
}

/**
 * Capa unificada de gestos para cualquier abanico abierto:
 * - Tocar fuera del abanico lo cierra.
 * - Tocar el centro `X` lo cierra.
 * - Tocar un icono lo activa.
 * - Mantener presionado un icono (500ms) abre ayuda / opciones de color.
 * - Arrastrar en cualquier parte de un anillo gira **SOLO ese anillo** a 60fps sin trabarse.
 */
@Composable
private fun FanUnifiedGestureLayer(
    anchor: MagneticAnchor,
    centerX: Float,
    centerY: Float,
    wallX: Float,
    wallY: Float,
    fabSizePx: Float,
    outerRadiusPx: Float,
    placedOrbs: List<PlacedOrb>,
    onClose: () -> Unit,
    onRotateRing: (ringIndex: Int, deltaDeg: Float) -> Unit,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val hit12Px = with(density) { 118.dp.toPx() }
    val hit23Px = with(density) { 178.dp.toPx() }
    val orbHitRadiusPx = with(density) { 24.dp.toPx() }

    val curOrbs by rememberUpdatedState(placedOrbs)
    val curOnClose by rememberUpdatedState(onClose)
    val curOnRotate by rememberUpdatedState(onRotateRing)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(anchor, centerX, centerY, wallX, wallY) {
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startPos = down.position
                    val dx0 = startPos.x - centerX
                    val dy0 = startPos.y - centerY
                    val dist0 = hypot(dx0, dy0)
                    val insideFan = isInsideCornerFan(startPos, anchor, centerX, centerY, outerRadiusPx, wallX, wallY)

                    if (!insideFan) {
                        // Tap fuera del abanico -> cerrar limpiamente
                        down.consume()
                        var up = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                up = true
                                change.consume()
                                break
                            }
                            change.consume()
                        }
                        if (up) curOnClose()
                        return@awaitEachGesture
                    }

                    down.consume()
                    val hitClose = dist0 <= fabSizePx * 0.56f
                    val ringIndex = when {
                        dist0 < hit12Px -> 1
                        dist0 < hit23Px -> 2
                        else -> 3
                    }
                    val hitOrb = if (hitClose) null else curOrbs
                        .map { it to hypot(startPos.x - it.centerX, startPos.y - it.centerY) }
                        .filter { it.second <= orbHitRadiusPx }
                        .minByOrNull { it.second }
                        ?.first

                    var dragged = false
                    var longPressed = false
                    var lastAngleDeg = (atan2(dy0, dx0) * 180.0 / PI).toFloat()

                    val lpJob = if (hitOrb != null) {
                        scope.launch {
                            delay(500L)
                            longPressed = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            hitOrb.onLongPress()
                        }
                    } else null

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        val curPos = change.position
                        if (!dragged && hypot(curPos.x - startPos.x, curPos.y - startPos.y) > touchSlop) {
                            dragged = true
                            lpJob?.cancel()
                            lastAngleDeg = (atan2(curPos.y - centerY, curPos.x - centerX) * 180.0 / PI).toFloat()
                        }
                        if (dragged && !hitClose) {
                            val newAngle = (atan2(curPos.y - centerY, curPos.x - centerX) * 180.0 / PI).toFloat()
                            val delta = shortestAngleDeltaDeg(lastAngleDeg, newAngle)
                            lastAngleDeg = newAngle
                            curOnRotate(ringIndex, delta)
                        }
                        change.consume()
                    }
                    lpJob?.cancel()

                    if (!dragged && !longPressed) {
                        if (hitClose) {
                            curOnClose()
                        } else {
                            hitOrb?.onTap()
                        }
                    }
                }
            },
    )
}

/**
 * Contenedor de los **2 únicos menús flotantes magnéticos** de la interfaz móvil:
 * 1) Menú de Herramientas (dibujo, formas, relleno, gotero, contorno, pro tools, patterns, capas, grosor).
 * 2) Menú de Colores (paleta limpia sin números visibles; mantén presionado para índice y protección).
 */
@Composable
fun BoxScope.MagneticFloatingMenusOverlay(
    state: StudioUiState,
    viewModel: StudioViewModel,
    toolsExpanded: Boolean,
    onToolsExpandedChange: (Boolean) -> Unit,
    colorsExpanded: Boolean,
    onColorsExpandedChange: (Boolean) -> Unit,
    showLayersSheet: Boolean,
    onShowLayersSheetChange: (Boolean) -> Unit,
    onToolsAnchorBounds: (Rect) -> Unit,
    onColorsAnchorBounds: (Rect) -> Unit,
    onPerfectionClick: () -> Unit = {},
    onVectorizeClick: () -> Unit = {},
    onCropClick: () -> Unit = {},
    onRemoveKnitClick: () -> Unit = {},
    onDoubleMirrorClick: () -> Unit = {},
    onEdgeCleanupClick: () -> Unit = {},
) {
    if (state.aligningOverlay != null) return
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var toolsAnchor by remember { mutableStateOf(MagneticDockPreferences.loadToolsAnchor(context)) }
    var colorsAnchor by remember { mutableStateOf(MagneticDockPreferences.loadColorsAnchor(context)) }

    var draggingWhich by remember { mutableStateOf<String?>(null) }
    var dragPreviewAnchor by remember { mutableStateOf<MagneticAnchor?>(null) }
    var dragPosX by remember { mutableFloatStateOf(0f) }
    var dragPosY by remember { mutableFloatStateOf(0f) }

    var showStrokePopover by remember { mutableStateOf(false) }
    var helpToolId by remember { mutableStateOf<String?>(null) }

    val pulseScale by rememberInfiniteTransition(label = "contextual_tool_pulse").animateFloat(
        initialValue = 1.0f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
    )

    val isShapeOrVectorTool = state.tool == DrawTool.RECT ||
        state.tool == DrawTool.ELLIPSE ||
        state.tool == DrawTool.TRIANGLE ||
        state.tool == DrawTool.LINE ||
        state.tool == DrawTool.CURVE ||
        state.selectedObject != null
    val isFillTool = state.tool == DrawTool.FILL || state.tool == DrawTool.FILL_COLOR
    val highlightLayers = isShapeOrVectorTool
    val highlightPatterns = isShapeOrVectorTool || isFillTool
    val highlightStroke = isShapeOrVectorTool || state.tool == DrawTool.FREEHAND

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        val screenWpx = with(density) { maxWidth.toPx() }
        val screenHpx = with(density) { maxHeight.toPx() }
        val topSafePx = with(density) { 86.dp.toPx() }
        val botSafePx = with(density) { 12.dp.toPx() }
        val sidePadPx = with(density) { 10.dp.toPx() }

        fun anchorOriginPx(anchor: MagneticAnchor, itemSizePx: Float): Pair<Float, Float> = when (anchor) {
            MagneticAnchor.TOP_LEFT -> sidePadPx to topSafePx
            MagneticAnchor.TOP_RIGHT -> (screenWpx - itemSizePx - sidePadPx) to topSafePx
            MagneticAnchor.BOTTOM_LEFT -> sidePadPx to (screenHpx - itemSizePx - botSafePx)
            MagneticAnchor.BOTTOM_RIGHT -> (screenWpx - itemSizePx - sidePadPx) to (screenHpx - itemSizePx - botSafePx)
            MagneticAnchor.LEFT -> sidePadPx to ((screenHpx - itemSizePx) * 0.45f)
            MagneticAnchor.RIGHT -> (screenWpx - itemSizePx - sidePadPx) to ((screenHpx - itemSizePx) * 0.45f)
            MagneticAnchor.TOP -> ((screenWpx - itemSizePx) * 0.5f) to topSafePx
            MagneticAnchor.BOTTOM -> ((screenWpx - itemSizePx) * 0.5f) to (screenHpx - itemSizePx - botSafePx)
        }

        val bottomClearance = if (
            toolsAnchor == MagneticAnchor.BOTTOM ||
            colorsAnchor == MagneticAnchor.BOTTOM ||
            toolsAnchor == MagneticAnchor.BOTTOM_LEFT ||
            toolsAnchor == MagneticAnchor.BOTTOM_RIGHT ||
            colorsAnchor == MagneticAnchor.BOTTOM_LEFT ||
            colorsAnchor == MagneticAnchor.BOTTOM_RIGHT
        ) 74.dp else 10.dp

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = bottomClearance),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                InlineAreaSelectionBar(state = state, viewModel = viewModel)
                InlineSelectionQuickBar(state = state, viewModel = viewModel)
            }
        }

        AnimatedVisibility(
            visible = draggingWhich != null,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            MagneticZonesPreviewOverlay(
                highlighted = dragPreviewAnchor,
                topMarginDp = 86.dp,
            )
        }

        // 1) MENÚ FLOTANTE DE COLORES
        FloatingColorsDock(
            state = state,
            viewModel = viewModel,
            anchor = colorsAnchor,
            expanded = colorsExpanded,
            isDragging = draggingWhich == "colors",
            screenWpx = screenWpx,
            screenHpx = screenHpx,
            topSafePx = topSafePx,
            botSafePx = botSafePx,
            sidePadPx = sidePadPx,
            onToggleExpanded = {
                val next = !colorsExpanded
                onColorsExpandedChange(next)
                if (next && toolsAnchor.isCorner) onToolsExpandedChange(false)
            },
            onStartDrag = {
                val sizePx = with(density) { 56.dp.toPx() }
                val (ox, oy) = anchorOriginPx(colorsAnchor, sizePx)
                dragPosX = ox
                dragPosY = oy
                draggingWhich = "colors"
                dragPreviewAnchor = colorsAnchor
                onColorsExpandedChange(false)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            },
            onDragDelta = { dx, dy ->
                dragPosX = (dragPosX + dx).coerceIn(0f, screenWpx - 56f)
                dragPosY = (dragPosY + dy).coerceIn(topSafePx * 0.4f, screenHpx - 56f)
                dragPreviewAnchor = MagneticAnchor.snapTo(dragPosX + 28f, dragPosY + 28f, screenWpx, screenHpx)
            },
            onEndDrag = {
                val target = dragPreviewAnchor ?: colorsAnchor
                colorsAnchor = target
                MagneticDockPreferences.saveColorsAnchor(context, target)
                draggingWhich = null
                dragPreviewAnchor = null
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            onAnchorBounds = onColorsAnchorBounds,
        )

        // 2) MENÚ FLOTANTE DE HERRAMIENTAS
        FloatingToolsDock(
            state = state,
            viewModel = viewModel,
            anchor = toolsAnchor,
            expanded = toolsExpanded,
            isDragging = draggingWhich == "tools",
            screenWpx = screenWpx,
            screenHpx = screenHpx,
            topSafePx = topSafePx,
            botSafePx = botSafePx,
            sidePadPx = sidePadPx,
            pulseScale = pulseScale,
            highlightStroke = highlightStroke,
            highlightLayers = highlightLayers,
            highlightPatterns = highlightPatterns,
            showStrokePopover = showStrokePopover,
            onToggleStrokePopover = { showStrokePopover = !showStrokePopover },
            onToggleLayers = {
                onShowLayersSheetChange(!showLayersSheet)
                if (!showLayersSheet) onToolsExpandedChange(false)
            },
            onPerfectionClick = { onToolsExpandedChange(false); onPerfectionClick() },
            onVectorizeClick = { onToolsExpandedChange(false); onVectorizeClick() },
            onCropClick = { onToolsExpandedChange(false); onCropClick() },
            onRemoveKnitClick = { onToolsExpandedChange(false); onRemoveKnitClick() },
            onDoubleMirrorClick = { onToolsExpandedChange(false); onDoubleMirrorClick() },
            onEdgeCleanupClick = { onToolsExpandedChange(false); onEdgeCleanupClick() },
            onShowHelp = { id ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                helpToolId = id
            },
            onToggleExpanded = {
                val next = !toolsExpanded
                onToolsExpandedChange(next)
                if (next && colorsAnchor.isCorner) onColorsExpandedChange(false)
            },
            onStartDrag = {
                val sizePx = with(density) { 56.dp.toPx() }
                val (ox, oy) = anchorOriginPx(toolsAnchor, sizePx)
                dragPosX = ox
                dragPosY = oy
                draggingWhich = "tools"
                dragPreviewAnchor = toolsAnchor
                onToolsExpandedChange(false)
                showStrokePopover = false
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            },
            onDragDelta = { dx, dy ->
                dragPosX = (dragPosX + dx).coerceIn(0f, screenWpx - 56f)
                dragPosY = (dragPosY + dy).coerceIn(topSafePx * 0.4f, screenHpx - 56f)
                dragPreviewAnchor = MagneticAnchor.snapTo(dragPosX + 28f, dragPosY + 28f, screenWpx, screenHpx)
            },
            onEndDrag = {
                val target = dragPreviewAnchor ?: toolsAnchor
                toolsAnchor = target
                MagneticDockPreferences.saveToolsAnchor(context, target)
                draggingWhich = null
                dragPreviewAnchor = null
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            onAnchorBounds = onToolsAnchorBounds,
        )

        // Fantasma flotante visible bajo el dedo durante el arrastre
        if (draggingWhich == "tools") {
            Surface(
                modifier = Modifier
                    .offset { IntOffset(dragPosX.roundToInt(), dragPosY.roundToInt()) }
                    .size(56.dp),
                shape = CircleShape,
                color = PhotonCyanContainer,
                border = BorderStroke(2.5.dp, PhotonCyan),
                shadowElevation = 16.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    PhotonDrawToolIcon(tool = state.tool, size = 25.dp, tint = PhotonCyan)
                }
            }
        } else if (draggingWhich == "colors") {
            val activeColor = PhotonPalette.colorForIndex(state.colorIdx)
            Surface(
                modifier = Modifier
                    .offset { IntOffset(dragPosX.roundToInt(), dragPosY.roundToInt()) }
                    .size(56.dp),
                shape = CircleShape,
                color = activeColor.composeColor,
                border = BorderStroke(2.5.dp, PhotonCyan),
                shadowElevation = 16.dp,
            ) {}
        }

        if (showStrokePopover) {
            StrokeQuickPopover(
                state = state,
                viewModel = viewModel,
                onDismiss = { showStrokePopover = false },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 82.dp),
            )
        }

        if (showLayersSheet) {
            CompactLayersPopover(
                state = state,
                viewModel = viewModel,
                onDismiss = { onShowLayersSheetChange(false) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 10.dp, vertical = 82.dp),
            )
        }
    }

    ToolHelpDialog(
        toolId = helpToolId,
        onDismiss = { helpToolId = null },
    )
}

@Composable
private fun MagneticZonesPreviewOverlay(
    highlighted: MagneticAnchor?,
    topMarginDp: androidx.compose.ui.unit.Dp,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = topMarginDp, bottom = 10.dp, start = 8.dp, end = 8.dp),
    ) {
        @Composable
        fun ZonePill(anchor: MagneticAnchor, label: String, alignment: Alignment) {
            val active = highlighted == anchor
            Surface(
                modifier = Modifier.align(alignment),
                shape = RoundedCornerShape(if (anchor.isCorner) 20.dp else 10.dp),
                color = if (active) PhotonCyan.copy(alpha = 0.32f) else StudioSurface.copy(alpha = 0.85f),
                border = BorderStroke(
                    width = if (active) 2.5.dp else 1.dp,
                    color = if (active) PhotonCyan else StudioBorder,
                ),
                shadowElevation = if (active) 8.dp else 2.dp,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = if (active) PhotonCyan else StudioOnSurfaceMuted,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                )
            }
        }

        val fanTxt = tr("Abanico")
        ZonePill(MagneticAnchor.TOP_LEFT, "◤ $fanTxt", Alignment.TopStart)
        ZonePill(MagneticAnchor.TOP, "▲ ${tr("Arr")}", Alignment.TopCenter)
        ZonePill(MagneticAnchor.TOP_RIGHT, "$fanTxt ◥", Alignment.TopEnd)
        ZonePill(MagneticAnchor.LEFT, "◀ ${tr("Izq")}", Alignment.CenterStart)
        ZonePill(MagneticAnchor.RIGHT, "${tr("Der")} ▶", Alignment.CenterEnd)
        ZonePill(MagneticAnchor.BOTTOM_LEFT, "◣ $fanTxt", Alignment.BottomStart)
        ZonePill(MagneticAnchor.BOTTOM, "▼ ${tr("Abj")}", Alignment.BottomCenter)
        ZonePill(MagneticAnchor.BOTTOM_RIGHT, "$fanTxt ◢", Alignment.BottomEnd)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BoxScope.FloatingToolsDock(
    state: StudioUiState,
    viewModel: StudioViewModel,
    anchor: MagneticAnchor,
    expanded: Boolean,
    isDragging: Boolean,
    screenWpx: Float,
    screenHpx: Float,
    topSafePx: Float,
    botSafePx: Float,
    sidePadPx: Float,
    pulseScale: Float,
    highlightStroke: Boolean,
    highlightLayers: Boolean,
    highlightPatterns: Boolean,
    showStrokePopover: Boolean,
    onToggleStrokePopover: () -> Unit,
    onToggleLayers: () -> Unit,
    onPerfectionClick: () -> Unit,
    onVectorizeClick: () -> Unit,
    onCropClick: () -> Unit,
    onRemoveKnitClick: () -> Unit,
    onDoubleMirrorClick: () -> Unit,
    onEdgeCleanupClick: () -> Unit,
    onShowHelp: (String) -> Unit,
    onToggleExpanded: () -> Unit,
    onStartDrag: () -> Unit,
    onDragDelta: (Float, Float) -> Unit,
    onEndDrag: () -> Unit,
    onAnchorBounds: (Rect) -> Unit,
) {
    val density = LocalDensity.current
    val curStartDrag by rememberUpdatedState(onStartDrag)
    val curDragDelta by rememberUpdatedState(onDragDelta)
    val curEndDrag by rememberUpdatedState(onEndDrag)

    var ring1Deg by remember { mutableFloatStateOf(0f) }
    var ring2Deg by remember { mutableFloatStateOf(0f) }
    var ring3Deg by remember { mutableFloatStateOf(0f) }

    val fanProgress by animateFloatAsState(
        targetValue = if (expanded && anchor.isCorner && !isDragging) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "tools_fan_progress",
    )

    val proAndUtilityItems = remember(
        state.activePattern,
        state.objects.size,
        state.pickingDoubleMirrorColor,
        showStrokePopover,
        highlightStroke,
        highlightLayers,
        highlightPatterns,
    ) {
        listOf(
            ActionFanItem("stroke", "Grosor", "fab_tool_stroke", Icons.Filled.Tune, PhotonAmber, isActive = showStrokePopover, isHighlighted = highlightStroke, onClick = onToggleStrokePopover),
            ActionFanItem("layers", "Capas", "fab_tool_layers", Icons.Filled.Layers, PhotonMagenta, isHighlighted = highlightLayers, badgeCount = state.objects.size, onClick = onToggleLayers),
            ActionFanItem("patterns", "Patterns", "fab_tool_patterns", Icons.Filled.GridView, PhotonEmerald, isActive = state.activePattern != null, isHighlighted = highlightPatterns, onClick = { viewModel.setShowPatternLibrary(true) }),
            ActionFanItem("cleanup", "Refinar Bordes", "fab_tool_cleanup", Icons.Filled.AutoFixHigh, PhotonEmerald, onClick = onEdgeCleanupClick),
            ActionFanItem("vectorize", "Vectorizar", "fab_tool_vectorize", Icons.Filled.BorderOuter, PhotonCyan, onClick = onVectorizeClick),
            ActionFanItem("crop", "Recortar", "fab_tool_crop", Icons.Filled.Crop, PhotonCyan, onClick = onCropClick),
            ActionFanItem("remove_knit", "Quitar pas/ag", "fab_tool_remove_knit", Icons.Filled.UnfoldLess, PhotonAmber, onClick = onRemoveKnitClick),
            ActionFanItem("double_mirror", "Doble espejo", "fab_tool_double_mirror", Icons.Filled.Flip, PhotonCyan, isActive = state.pickingDoubleMirrorColor, onClick = onDoubleMirrorClick),
        )
    }

    if (anchor.isCorner) {
        val fabSizeDp = 56.dp
        val fabSizePx = with(density) { fabSizeDp.toPx() }
        val (originX, originY) = when (anchor) {
            MagneticAnchor.TOP_LEFT -> sidePadPx to topSafePx
            MagneticAnchor.TOP_RIGHT -> (screenWpx - fabSizePx - sidePadPx) to topSafePx
            MagneticAnchor.BOTTOM_LEFT -> sidePadPx to (screenHpx - fabSizePx - botSafePx)
            else -> (screenWpx - fabSizePx - sidePadPx) to (screenHpx - fabSizePx - botSafePx)
        }
        val centerX = originX + fabSizePx / 2f
        val centerY = originY + fabSizePx / 2f
        val wallX = if (anchor.isLeftCorner) 0f else screenWpx
        val wallY = if (anchor.isTopCorner) (topSafePx - with(density) { 10.dp.toPx() }).coerceAtLeast(0f) else screenHpx

        if (fanProgress > 0.02f) {
            CornerFlushFrostedBackdrop(
                anchor = anchor,
                centerX = centerX,
                centerY = centerY,
                wallX = wallX,
                wallY = wallY,
                progress = fanProgress,
            )

            // 5 + 6 + 9 = 20 ítems perfectamente distribuidos
            val ring1Items: List<FanItem> = DOCK_DRAW_TOOLS.take(5)
            val ring2Items: List<FanItem> = DOCK_DRAW_TOOLS.drop(5).take(6)
            val ring3Items: List<FanItem> = DOCK_DRAW_TOOLS.drop(11) + proAndUtilityItems

            val midDeg = anchor.fanMidDeg()
            val orbPx = with(density) { ORB_SIZE_DP.dp.toPx() }
            val isDark = StudioSurface.luminance() < 0.5f

            val placedOrbs = ArrayList<PlacedOrb>(16)

            data class VisibleToolOrb(
                val item: FanItem,
                val cx: Float,
                val cy: Float,
                val edgeFactor: Float,
            )

            val visibleOrbs = ArrayList<VisibleToolOrb>(16)
            fun collectRing(items: List<FanItem>, radiusDp: Float, ringDeg: Float, stepDeg: Float) {
                val rPx = with(density) { (radiusDp * fanProgress).dp.toPx() }
                items.forEachIndexed { idx, item ->
                    val rel = wrapConveyorRelDeg(idx, stepDeg, ringDeg, items.size)
                    val absRel = abs(rel)
                    if (absRel <= FAN_VISIBLE_HALF_DEG) {
                        val edgeFactor = if (absRel <= FAN_FADE_START_DEG) 1f
                        else ((FAN_VISIBLE_HALF_DEG - absRel) / (FAN_VISIBLE_HALF_DEG - FAN_FADE_START_DEG)).coerceIn(0f, 1f)
                        val rad = (midDeg + rel) * (PI / 180.0)
                        val ox = centerX + (cos(rad) * rPx).toFloat()
                        val oy = centerY + (sin(rad) * rPx).toFloat()
                        visibleOrbs.add(VisibleToolOrb(item, ox, oy, edgeFactor))
                        placedOrbs.add(
                            PlacedOrb(
                                centerX = ox,
                                centerY = oy,
                                onTap = {
                                    when (item) {
                                        is DrawToolFanItem -> {
                                            viewModel.setTool(item.tool)
                                            onToggleExpanded()
                                        }
                                        is ActionFanItem -> item.onClick()
                                    }
                                },
                                onLongPress = { onShowHelp(item.id) },
                            )
                        )
                    }
                }
            }

            collectRing(ring1Items, RING_1_DP, ring1Deg, RING_1_STEP_DEG)
            collectRing(ring2Items, RING_2_DP, ring2Deg, RING_2_STEP_DEG)
            collectRing(ring3Items, RING_3_DP, ring3Deg, RING_3_STEP_DEG)

            // Render visual puro (cero listeners individuales para evitar bloqueos al girar!)
            visibleOrbs.forEach { vo ->
                val item = vo.item
                val isSelected = item is DrawToolFanItem && state.tool == item.tool
                val isActionHighlighted = item is ActionFanItem && item.isHighlighted
                val isActionActive = item is ActionFanItem && item.isActive
                val accentColor = when {
                    isSelected -> PhotonCyan
                    item is ActionFanItem -> item.accent
                    else -> if (isDark) Color.White.copy(alpha = 0.28f) else StudioBorder
                }
                val bgColor = when {
                    isSelected -> PhotonCyan
                    isActionActive -> accentColor.copy(alpha = 0.26f)
                    isActionHighlighted -> accentColor.copy(alpha = 0.22f)
                    isDark -> Color(0xFF1F2A38)
                    else -> Color.White
                }
                val iconTint = when {
                    isSelected -> Color(0xFF0A1420)
                    isDark -> Color.White.copy(alpha = 0.94f)
                    else -> Color(0xFF1E293B)
                }
                val effScale = fanProgress * vo.edgeFactor * (if (isActionHighlighted) pulseScale else 1f)

                Box(
                    modifier = Modifier
                        .offset { IntOffset((vo.cx - orbPx / 2f).roundToInt(), (vo.cy - orbPx / 2f).roundToInt()) }
                        .scale(effScale)
                        .alpha(vo.edgeFactor)
                        .size(ORB_SIZE_DP.dp),
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag(item.tag),
                        shape = CircleShape,
                        color = bgColor,
                        border = BorderStroke(
                            width = if (isSelected || isActionHighlighted || item is ActionFanItem) 1.8.dp else 1.dp,
                            color = accentColor,
                        ),
                        shadowElevation = if (isSelected || isActionHighlighted) 8.dp else 3.dp,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            when (item) {
                                is DrawToolFanItem -> PhotonDrawToolIcon(
                                    tool = item.tool,
                                    contentDescription = tr(item.label),
                                    size = 19.dp,
                                    tint = iconTint,
                                )
                                is ActionFanItem -> Icon(
                                    imageVector = item.icon,
                                    contentDescription = tr(item.label),
                                    tint = item.accent,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }
                    if (item is ActionFanItem && item.badgeCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .clip(CircleShape)
                                .background(PhotonCyan)
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                        ) {
                            Text("${item.badgeCount}", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0A1420))
                        }
                    }
                }
            }

            // Capa unificada de gestos a 60fps para rotación independiente de cada anillo
            FanUnifiedGestureLayer(
                anchor = anchor,
                centerX = centerX,
                centerY = centerY,
                wallX = wallX,
                wallY = wallY,
                fabSizePx = fabSizePx,
                outerRadiusPx = with(density) { (FAN_BACKDROP_RADIUS_DP + 18f).dp.toPx() },
                placedOrbs = placedOrbs,
                onClose = onToggleExpanded,
                onRotateRing = { ring, delta ->
                    when (ring) {
                        1 -> ring1Deg += delta
                        2 -> ring2Deg += delta
                        3 -> ring3Deg += delta
                    }
                },
            )
        }

        // Botón ancla circular (permanece vivo en el árbol para no perder pointerInput)
        val anchorBg = if (expanded) PhotonCyan else StudioSurfaceElevated
        val anchorIconTint = if (expanded) Color(0xFF0A1420) else StudioOnSurface
        Surface(
            modifier = Modifier
                .offset { IntOffset(originX.roundToInt(), originY.roundToInt()) }
                .size(fabSizeDp)
                .alpha(if (isDragging) 0.2f else 1f)
                .onGloballyPositioned { onAnchorBounds(it.boundsInRoot()) }
                .testTag("btn_floating_tools_anchor")
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { curStartDrag() },
                        onDragEnd = { curEndDrag() },
                        onDragCancel = { curEndDrag() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            curDragDelta(dragAmount.x, dragAmount.y)
                        },
                    )
                }
                .clip(CircleShape)
                .combinedClickable(
                    onClick = { onToggleExpanded() },
                    onLongClick = { onShowHelp(DOCK_DRAW_TOOLS.firstOrNull { it.tool == state.tool }?.id ?: "select") },
                ),
            shape = CircleShape,
            color = anchorBg,
            border = BorderStroke(2.dp, if (expanded) Color.White.copy(alpha = 0.7f) else PhotonCyan),
            shadowElevation = 12.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (expanded) {
                    Icon(Icons.Filled.Close, contentDescription = tr("Cerrar"), tint = anchorIconTint, modifier = Modifier.size(24.dp))
                } else {
                    PhotonDrawToolIcon(tool = state.tool, size = 24.dp, tint = anchorIconTint)
                }
            }
        }
    } else {
        // MODO BARRA PÍLDORA MINIMALISTA (4 LADOS)
        val alignment = when (anchor) {
            MagneticAnchor.LEFT -> Alignment.CenterStart
            MagneticAnchor.RIGHT -> Alignment.CenterEnd
            MagneticAnchor.TOP -> Alignment.TopCenter
            else -> Alignment.BottomCenter
        }
        val padModifier = when (anchor) {
            MagneticAnchor.TOP -> Modifier.padding(top = 84.dp, start = 8.dp, end = 8.dp)
            MagneticAnchor.BOTTOM -> Modifier.padding(bottom = 8.dp, start = 8.dp, end = 8.dp)
            MagneticAnchor.LEFT -> Modifier.padding(start = 6.dp, top = 88.dp, bottom = 78.dp)
            else -> Modifier.padding(end = 6.dp, top = 88.dp, bottom = 78.dp)
        }
        val isDark = StudioSurface.luminance() < 0.5f
        val barShape = RoundedCornerShape(22.dp)
        val barBg = if (isDark) Color(0xFF1A2230).copy(alpha = 0.94f) else Color(0xFFFFFFFF).copy(alpha = 0.96f)
        val barBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color(0xFFE2E8F0)

        Surface(
            modifier = Modifier
                .align(alignment)
                .then(padModifier)
                .alpha(if (isDragging) 0.25f else 1f)
                .onGloballyPositioned { onAnchorBounds(it.boundsInRoot()) }
                .testTag("btn_floating_tools_anchor"),
            shape = barShape,
            color = barBg,
            border = BorderStroke(1.dp, barBorder),
            shadowElevation = 12.dp,
        ) {
            if (anchor.isHorizontalSide) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    DragGripChip(onStartDrag, onDragDelta, onEndDrag)
                    SideDockToolsContent(
                        state = state,
                        viewModel = viewModel,
                        actions = proAndUtilityItems,
                        pulseScale = pulseScale,
                        onShowHelp = onShowHelp,
                        isHorizontal = true,
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 5.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    DragGripChip(onStartDrag, onDragDelta, onEndDrag)
                    SideDockToolsContent(
                        state = state,
                        viewModel = viewModel,
                        actions = proAndUtilityItems,
                        pulseScale = pulseScale,
                        onShowHelp = onShowHelp,
                        isHorizontal = false,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SideDockToolsContent(
    state: StudioUiState,
    viewModel: StudioViewModel,
    actions: List<ActionFanItem>,
    pulseScale: Float,
    onShowHelp: (String) -> Unit,
    isHorizontal: Boolean,
) {
    val isDark = StudioSurface.luminance() < 0.5f
    val defaultTint = if (isDark) Color(0xFFE2E8F0) else Color(0xFF1E293B)

    for (entry in DOCK_DRAW_TOOLS) {
        val selected = state.tool == entry.tool
        Box(
            modifier = Modifier
                .size(36.dp)
                .testTag(entry.tag)
                .clip(CircleShape)
                .background(if (selected) PhotonCyan.copy(alpha = 0.20f) else Color.Transparent)
                .combinedClickable(
                    onClick = { viewModel.setTool(entry.tool) },
                    onLongClick = { onShowHelp(entry.id) },
                ),
            contentAlignment = Alignment.Center,
        ) {
            PhotonDrawToolIcon(
                tool = entry.tool,
                contentDescription = tr(entry.label),
                size = 20.dp,
                tint = if (selected) PhotonCyan else defaultTint,
            )
        }
    }

    if (!isHorizontal) {
        HorizontalDivider(
            modifier = Modifier.width(24.dp).padding(vertical = 2.dp),
            color = if (isDark) Color.White.copy(alpha = 0.14f) else Color(0xFFE2E8F0),
        )
    }

    for (act in actions) {
        val scale = if (act.isHighlighted) pulseScale else 1f
        Box(
            modifier = Modifier
                .size(36.dp)
                .scale(scale)
                .testTag(act.tag)
                .clip(CircleShape)
                .background(
                    when {
                        act.isActive -> act.accent.copy(alpha = 0.24f)
                        act.isHighlighted -> act.accent.copy(alpha = 0.18f)
                        else -> Color.Transparent
                    }
                )
                .border(
                    width = if (act.isHighlighted) 1.5.dp else 0.dp,
                    color = if (act.isHighlighted) act.accent else Color.Transparent,
                    shape = CircleShape,
                )
                .combinedClickable(
                    onClick = act.onClick,
                    onLongClick = { onShowHelp(act.id) },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = act.icon,
                contentDescription = tr(act.label),
                tint = act.accent,
                modifier = Modifier.size(19.dp),
            )
            if (act.badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(PhotonCyan)
                        .padding(horizontal = 3.dp),
                ) {
                    Text("${act.badgeCount}", fontSize = 7.sp, color = Color(0xFF0A1420), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BoxScope.FloatingColorsDock(
    state: StudioUiState,
    viewModel: StudioViewModel,
    anchor: MagneticAnchor,
    expanded: Boolean,
    isDragging: Boolean,
    screenWpx: Float,
    screenHpx: Float,
    topSafePx: Float,
    botSafePx: Float,
    sidePadPx: Float,
    onToggleExpanded: () -> Unit,
    onStartDrag: () -> Unit,
    onDragDelta: (Float, Float) -> Unit,
    onEndDrag: () -> Unit,
    onAnchorBounds: (Rect) -> Unit,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val curStartDrag by rememberUpdatedState(onStartDrag)
    val curDragDelta by rememberUpdatedState(onDragDelta)
    val curEndDrag by rememberUpdatedState(onEndDrag)

    val activeColor = PhotonPalette.colorForIndex(state.colorIdx)
    val paletteColors = if (state.paletteMode == PaletteMode.EVO) PhotonPalette.ALL_COLORS else PhotonPalette.TOP2_COLORS

    var ring1Deg by remember { mutableFloatStateOf(0f) }
    var ring2Deg by remember { mutableFloatStateOf(0f) }
    var ring3Deg by remember { mutableFloatStateOf(0f) }

    val fanProgress by animateFloatAsState(
        targetValue = if (expanded && anchor.isCorner && !isDragging) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "colors_fan_progress",
    )

    if (anchor.isCorner) {
        val fabSizeDp = 56.dp
        val fabSizePx = with(density) { fabSizeDp.toPx() }
        val (originX, originY) = when (anchor) {
            MagneticAnchor.TOP_LEFT -> sidePadPx to topSafePx
            MagneticAnchor.TOP_RIGHT -> (screenWpx - fabSizePx - sidePadPx) to topSafePx
            MagneticAnchor.BOTTOM_LEFT -> sidePadPx to (screenHpx - fabSizePx - botSafePx)
            else -> (screenWpx - fabSizePx - sidePadPx) to (screenHpx - fabSizePx - botSafePx)
        }
        val centerX = originX + fabSizePx / 2f
        val centerY = originY + fabSizePx / 2f
        val wallX = if (anchor.isLeftCorner) 0f else screenWpx
        val wallY = if (anchor.isTopCorner) (topSafePx - with(density) { 10.dp.toPx() }).coerceAtLeast(0f) else screenHpx

        if (fanProgress > 0.02f) {
            CornerFlushFrostedBackdrop(
                anchor = anchor,
                centerX = centerX,
                centerY = centerY,
                wallX = wallX,
                wallY = wallY,
                progress = fanProgress,
            )

            // Distribución equilibrada: TOP2 (21) -> 5/7/9 | EVO (57) -> 13/19/25
            val isEvo = state.paletteMode == PaletteMode.EVO
            val r1Count = if (isEvo) 13 else 5
            val r2Count = if (isEvo) 19 else 7
            val ring1Colors = paletteColors.take(r1Count)
            val ring2Colors = paletteColors.drop(r1Count).take(r2Count)
            val ring3Colors = paletteColors.drop(r1Count + r2Count)

            val midDeg = anchor.fanMidDeg()
            val orbPx = with(density) { ORB_SIZE_DP.dp.toPx() }

            data class VisibleColorOrb(
                val pc: com.example.engine.PhotonColor,
                val cx: Float,
                val cy: Float,
                val edgeFactor: Float,
            )

            val visibleOrbs = ArrayList<VisibleColorOrb>(20)
            val placedOrbs = ArrayList<PlacedOrb>(20)

            fun collectRing(colors: List<com.example.engine.PhotonColor>, radiusDp: Float, ringDeg: Float, stepDeg: Float) {
                val rPx = with(density) { (radiusDp * fanProgress).dp.toPx() }
                colors.forEachIndexed { idx, pc ->
                    val rel = wrapConveyorRelDeg(idx, stepDeg, ringDeg, colors.size)
                    val absRel = abs(rel)
                    if (absRel <= FAN_VISIBLE_HALF_DEG) {
                        val edgeFactor = if (absRel <= FAN_FADE_START_DEG) 1f
                        else ((FAN_VISIBLE_HALF_DEG - absRel) / (FAN_VISIBLE_HALF_DEG - FAN_FADE_START_DEG)).coerceIn(0f, 1f)
                        val rad = (midDeg + rel) * (PI / 180.0)
                        val ox = centerX + (cos(rad) * rPx).toFloat()
                        val oy = centerY + (sin(rad) * rPx).toFloat()
                        visibleOrbs.add(VisibleColorOrb(pc, ox, oy, edgeFactor))
                        placedOrbs.add(
                            PlacedOrb(
                                centerX = ox,
                                centerY = oy,
                                onTap = {
                                    viewModel.setActiveColor(pc.idx, applyToSelected = true)
                                    onToggleExpanded()
                                },
                                onLongPress = {
                                    viewModel.openColorOptions(pc.idx)
                                },
                            )
                        )
                    }
                }
            }

            collectRing(ring1Colors, RING_1_DP, ring1Deg, RING_1_STEP_DEG)
            collectRing(ring2Colors, RING_2_DP, ring2Deg, RING_2_STEP_DEG)
            collectRing(ring3Colors, RING_3_DP, ring3Deg, RING_3_STEP_DEG)

            visibleOrbs.forEach { vo ->
                val pc = vo.pc
                val selected = pc.idx == state.colorIdx
                val isProtected = pc.idx in state.protectedColors
                Surface(
                    modifier = Modifier
                        .offset { IntOffset((vo.cx - orbPx / 2f).roundToInt(), (vo.cy - orbPx / 2f).roundToInt()) }
                        .scale(fanProgress * vo.edgeFactor)
                        .alpha(vo.edgeFactor)
                        .size(ORB_SIZE_DP.dp),
                    shape = CircleShape,
                    color = pc.composeColor,
                    border = BorderStroke(
                        width = if (selected) 2.8.dp else 1.4.dp,
                        color = when {
                            selected -> PhotonCyan
                            isProtected -> PhotonAmber
                            else -> Color.White.copy(alpha = 0.7f)
                        },
                    ),
                    shadowElevation = if (selected) 9.dp else 4.dp,
                ) {
                    if (isProtected) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = PhotonAmber,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                }
            }

            FanUnifiedGestureLayer(
                anchor = anchor,
                centerX = centerX,
                centerY = centerY,
                wallX = wallX,
                wallY = wallY,
                fabSizePx = fabSizePx,
                outerRadiusPx = with(density) { (FAN_BACKDROP_RADIUS_DP + 18f).dp.toPx() },
                placedOrbs = placedOrbs,
                onClose = onToggleExpanded,
                onRotateRing = { ring, delta ->
                    when (ring) {
                        1 -> ring1Deg += delta
                        2 -> ring2Deg += delta
                        3 -> ring3Deg += delta
                    }
                },
            )
        }

        // Botón circular limpio de color (sin números visibles; mantén presionado para índice y protección)
        Surface(
            modifier = Modifier
                .offset { IntOffset(originX.roundToInt(), originY.roundToInt()) }
                .size(fabSizeDp)
                .alpha(if (isDragging) 0.2f else 1f)
                .onGloballyPositioned { onAnchorBounds(it.boundsInRoot()) }
                .testTag("btn_floating_colors_anchor")
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { curStartDrag() },
                        onDragEnd = { curEndDrag() },
                        onDragCancel = { curEndDrag() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            curDragDelta(dragAmount.x, dragAmount.y)
                        },
                    )
                }
                .clip(CircleShape)
                .combinedClickable(
                    onClick = { onToggleExpanded() },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.openColorOptions(state.colorIdx)
                    },
                ),
            shape = CircleShape,
            color = if (expanded) StudioSurfaceElevated else activeColor.composeColor,
            border = BorderStroke(2.5.dp, if (expanded) PhotonCyan else Color.White.copy(alpha = 0.85f)),
            shadowElevation = 12.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (expanded) {
                    Icon(Icons.Filled.Close, contentDescription = tr("Cerrar"), tint = PhotonCyan, modifier = Modifier.size(24.dp))
                }
                if (state.protectedColors.isNotEmpty() && !expanded) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = PhotonAmber,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(14.dp),
                    )
                }
            }
        }
    } else {
        // MODO RIEL MINIMALISTA DE COLORES (sin números visibles)
        val alignment = when (anchor) {
            MagneticAnchor.LEFT -> Alignment.CenterStart
            MagneticAnchor.RIGHT -> Alignment.CenterEnd
            MagneticAnchor.TOP -> Alignment.TopCenter
            else -> Alignment.BottomCenter
        }
        val padModifier = when (anchor) {
            MagneticAnchor.TOP -> Modifier.padding(top = 84.dp, start = 8.dp, end = 8.dp)
            MagneticAnchor.BOTTOM -> Modifier.padding(bottom = 8.dp, start = 8.dp, end = 8.dp)
            MagneticAnchor.LEFT -> Modifier.padding(start = 6.dp, top = 88.dp, bottom = 78.dp)
            else -> Modifier.padding(end = 6.dp, top = 88.dp, bottom = 78.dp)
        }
        val isDark = StudioSurface.luminance() < 0.5f
        val railShape = RoundedCornerShape(22.dp)
        val railBg = if (isDark) Color(0xFF1A2230).copy(alpha = 0.94f) else Color(0xFFFFFFFF).copy(alpha = 0.96f)
        val railBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color(0xFFE2E8F0)

        Surface(
            modifier = Modifier
                .align(alignment)
                .then(padModifier)
                .alpha(if (isDragging) 0.25f else 1f)
                .onGloballyPositioned { onAnchorBounds(it.boundsInRoot()) }
                .testTag("btn_floating_colors_anchor"),
            shape = railShape,
            color = railBg,
            border = BorderStroke(1.dp, railBorder),
            shadowElevation = 12.dp,
        ) {
            if (anchor.isHorizontalSide) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    DragGripChip(onStartDrag, onDragDelta, onEndDrag)
                    SideRailColorModePill(state, viewModel)
                    for (pc in paletteColors) {
                        SideRailSwatch(
                            color = pc.composeColor,
                            selected = pc.idx == state.colorIdx,
                            isProtected = pc.idx in state.protectedColors,
                            onClick = { viewModel.setActiveColor(pc.idx, applyToSelected = true) },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.openColorOptions(pc.idx)
                            },
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .width(46.dp)
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    DragGripChip(onStartDrag, onDragDelta, onEndDrag)
                    SideRailColorModePill(state, viewModel)
                    for (pc in paletteColors) {
                        SideRailSwatch(
                            color = pc.composeColor,
                            selected = pc.idx == state.colorIdx,
                            isProtected = pc.idx in state.protectedColors,
                            onClick = { viewModel.setActiveColor(pc.idx, applyToSelected = true) },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.openColorOptions(pc.idx)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SideRailColorModePill(state: StudioUiState, viewModel: StudioViewModel) {
    val isEvo = state.paletteMode == PaletteMode.EVO
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (isEvo) PhotonFuchsia.copy(alpha = 0.2f) else PhotonCyanContainer)
            .border(1.dp, if (isEvo) PhotonFuchsia else PhotonCyan, RoundedCornerShape(6.dp))
            .clickable {
                viewModel.setPaletteMode(if (isEvo) PaletteMode.TOP2 else PaletteMode.EVO)
            }
            .padding(horizontal = 4.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (isEvo) "EVO" else "TOP2",
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            color = if (isEvo) PhotonFuchsia else PhotonCyan,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SideRailSwatch(
    color: Color,
    selected: Boolean,
    isProtected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = when {
                    selected -> PhotonCyan
                    isProtected -> PhotonAmber
                    else -> Color.Black.copy(alpha = 0.22f)
                },
                shape = CircleShape,
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center,
    ) {
        if (isProtected) {
            Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = null,
                tint = PhotonAmber,
                modifier = Modifier.size(12.dp),
            )
        }
    }
}

@Composable
private fun DragGripChip(
    onStartDrag: () -> Unit,
    onDragDelta: (Float, Float) -> Unit,
    onEndDrag: () -> Unit,
) {
    val curStart by rememberUpdatedState(onStartDrag)
    val curDelta by rememberUpdatedState(onDragDelta)
    val curEnd by rememberUpdatedState(onEndDrag)
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(StudioSurfaceVariant.copy(alpha = 0.7f))
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { curStart() },
                    onDragEnd = { curEnd() },
                    onDragCancel = { curEnd() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        curDelta(dragAmount.x, dragAmount.y)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.DragIndicator,
            contentDescription = tr("Arrastra a un lado o esquina"),
            tint = StudioOnSurfaceMuted,
            modifier = Modifier.size(17.dp),
        )
    }
}

@Composable
private fun StrokeQuickPopover(
    state: StudioUiState,
    viewModel: StudioViewModel,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = StudioSurfaceElevated,
        border = BorderStroke(1.dp, StudioBorderAccent),
        shadowElevation = 14.dp,
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "${tr("Grosor")}: ${state.strokeWidth} px",
                    style = MaterialTheme.typography.labelLarge,
                    color = PhotonCyan,
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = tr("Cerrar"), tint = StudioOnSurfaceMuted, modifier = Modifier.size(16.dp))
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                for (w in STROKE_PRESETS) {
                    val sel = state.strokeWidth == w
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = if (sel) PhotonCyanContainer else StudioBackground,
                        border = BorderStroke(1.dp, if (sel) PhotonCyan else StudioBorder),
                        modifier = Modifier.clip(RoundedCornerShape(7.dp)).clickable { viewModel.setStrokeWidth(w) },
                    ) {
                        Text(
                            text = "${w}px",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (sel) PhotonCyan else StudioOnSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = if (state.filled) PhotonEmeraldContainer else StudioBackground,
                    border = BorderStroke(1.dp, if (state.filled) PhotonEmerald else StudioBorder),
                    modifier = Modifier.clip(RoundedCornerShape(7.dp)).clickable { viewModel.setFilled(!state.filled) },
                ) {
                    Text(
                        text = if (state.filled) tr("Relleno: Sí") else tr("Solo borde"),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (state.filled) PhotonEmerald else StudioOnSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = if (state.snapAngle) PhotonCyanContainer else StudioBackground,
                    border = BorderStroke(1.dp, if (state.snapAngle) PhotonCyan else StudioBorder),
                    modifier = Modifier.clip(RoundedCornerShape(7.dp)).clickable { viewModel.setSnapAngle(!state.snapAngle) },
                ) {
                    Text(
                        text = tr("Snap 15°"),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (state.snapAngle) PhotonCyan else StudioOnSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactLayersPopover(
    state: StudioUiState,
    viewModel: StudioViewModel,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = StudioSurfaceElevated,
        border = BorderStroke(1.dp, StudioBorderAccent),
        shadowElevation = 14.dp,
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = tr("${state.objects.size} capas activas"),
                    style = MaterialTheme.typography.labelLarge,
                    color = PhotonCyan,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (state.objects.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = PhotonEmeraldContainer,
                            border = BorderStroke(1.dp, PhotonEmerald),
                            modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { viewModel.bakeAllObjectsToBase() },
                        ) {
                            Text(tr("Aplicar todo"), style = MaterialTheme.typography.labelSmall, color = PhotonEmerald, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = tr("Cerrar"), tint = StudioOnSurfaceMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }
            if (state.objects.isEmpty()) {
                Text(
                    text = tr("No hay capas flotantes aún. Dibuja una figura o importa una imagen encima."),
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioOnSurfaceSubtle,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (obj in state.objects.asReversed()) {
                        val sel = obj.id == state.selectedId
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (sel) PhotonCyanContainer else StudioBackground,
                            border = BorderStroke(1.dp, if (sel) PhotonCyan else StudioBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "${tr(obj.displayName)} #${obj.id}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioOnSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.clickable { viewModel.selectObjectFromLayer(obj.id) },
                                )
                                Icon(
                                    imageVector = if (obj.locked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                    contentDescription = null,
                                    tint = if (obj.locked) PhotonAmber else StudioOnSurfaceMuted,
                                    modifier = Modifier.size(15.dp).clickable { viewModel.toggleObjectLock(obj.id) },
                                )
                                Icon(
                                    imageVector = if (obj.hidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = null,
                                    tint = StudioOnSurfaceMuted,
                                    modifier = Modifier.size(15.dp).clickable { viewModel.toggleObjectHidden(obj.id) },
                                )
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = null,
                                    tint = PhotonRose,
                                    modifier = Modifier.size(15.dp).clickable { viewModel.deleteObject(obj.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
