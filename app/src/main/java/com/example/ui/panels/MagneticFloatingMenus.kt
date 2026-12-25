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
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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
 * - 4 esquinas: se despliegan en **Modo Abanico Radial con cristal esmerilado y 3 anillos giratorios independientes**.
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

    /** Ángulo de inicio para drawArc (Compose usa 0° = derecha, sentido horario). */
    fun startArcDeg(): Float = when (this) {
        BOTTOM_LEFT -> -90f
        BOTTOM_RIGHT -> -180f
        TOP_LEFT -> 0f
        TOP_RIGHT -> 90f
        else -> -90f
    }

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

private const val RING_1_DP = 84f
private const val RING_2_DP = 150f
private const val RING_3_DP = 216f
private const val FAN_BACKDROP_RADIUS_DP = 250f

/**
 * Envuelve un ángulo en grados dentro de [0, 360).
 */
private fun normDeg360(deg: Float): Float {
    var d = deg % 360f
    if (d < 0f) d += 360f
    return d
}

/**
 * Calcula la diferencia angular más corta entre dos ángulos en grados (-180..180).
 */
private fun shortestAngleDeltaDeg(fromDeg: Float, toDeg: Float): Float {
    var d = (toDeg - fromDeg) % 360f
    if (d > 180f) d -= 360f
    if (d < -180f) d += 360f
    return d
}

/**
 * Distancia angular mínima desde [angleDeg] hacia el intervalo visible [startDeg..endDeg].
 * Devuelve 0f si está dentro del rango visible.
 */
private fun angularDistToSpan(angleDeg: Float, startDeg: Float, endDeg: Float): Float {
    val mid = (startDeg + endDeg) * 0.5f
    val halfSpan = abs(endDeg - startDeg) * 0.5f
    val dist = abs(shortestAngleDeltaDeg(mid, angleDeg))
    return (dist - halfSpan).coerceAtLeast(0f)
}

/**
 * Contenedor de los **2 únicos menús flotantes magnéticos** de la interfaz móvil:
 * 1) Menú de Herramientas (dibujo, formas, relleno, gotero, contorno, pro tools, patterns, capas, grosor).
 * 2) Menú de Colores (paleta limpia sin números visibles; mantén presionado para índice y protección).
 *
 * Ambos se arrastran suavemente a los **4 lados** o a las **4 esquinas**, donde se despliegan en
 * **Modo Abanico con cristal esmerilado y 3 anillos concéntricos que giran de forma independiente**.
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

    // Animación suave de pulso para iconos contextuales asociados a la herramienta actual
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

        // 1) MENÚ FLOTANTE DE COLORES (sin números; cristal esmerilado + 3 anillos giratorios independientes)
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

        // 2) MENÚ FLOTANTE DE HERRAMIENTAS (minimalista + Pro tools + 3 anillos giratorios independientes + ayuda long-press)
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

    // Diálogo de ayuda al mantener presionada cualquier herramienta
    ToolHelpDialog(
        toolId = helpToolId,
        onDismiss = { helpToolId = null },
    )
}

/**
 * Fondo de cristal esmerilado con 3 anillos concéntricos guía y manejo de arrastre rotacional
 * **independiente por anillo** (girar el anillo 1 no mueve el 2 ni el 3).
 */
@Composable
private fun FanFrostedBackdrop(
    anchor: MagneticAnchor,
    centerX: Float,
    centerY: Float,
    progress: Float,
    onRotateRing: (ringIndex: Int, deltaDeg: Float) -> Unit,
) {
    val density = LocalDensity.current
    val rPx = with(density) { (FAN_BACKDROP_RADIUS_DP * progress).dp.toPx() }
    val r1Px = with(density) { (RING_1_DP * progress).dp.toPx() }
    val r2Px = with(density) { (RING_2_DP * progress).dp.toPx() }
    val r3Px = with(density) { (RING_3_DP * progress).dp.toPx() }
    val hit12Px = with(density) { 117.dp.toPx() }
    val hit23Px = with(density) { 183.dp.toPx() }

    val isDark = StudioSurface.luminance() < 0.5f
    val glassFill = if (isDark) Color(0xFF141C27).copy(alpha = 0.86f * progress) else Color(0xFFF8FAFC).copy(alpha = 0.90f * progress)
    val guideStroke = if (isDark) Color.White.copy(alpha = 0.14f * progress) else Color(0xFF0F172A).copy(alpha = 0.12f * progress)
    val outerBorder = if (isDark) Color.White.copy(alpha = 0.22f * progress) else Color(0xFF0F172A).copy(alpha = 0.18f * progress)

    val boxLeft = (centerX - rPx).roundToInt()
    val boxTop = (centerY - rPx).roundToInt()
    val boxSizeDp = with(density) { (rPx * 2f).toDp() }
    val curRotate by rememberUpdatedState(onRotateRing)

    var activeRing by remember { mutableIntStateOf(-1) }
    var lastAngleDeg by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .offset { IntOffset(boxLeft, boxTop) }
            .size(boxSizeDp)
            .pointerInput(anchor) {
                detectDragGestures(
                    onDragStart = { startOffset ->
                        val localCx = size.width / 2f
                        val localCy = size.height / 2f
                        val dx = startOffset.x - localCx
                        val dy = startOffset.y - localCy
                        val dist = hypot(dx, dy)
                        activeRing = when {
                            dist < hit12Px -> 1
                            dist < hit23Px -> 2
                            else -> 3
                        }
                        lastAngleDeg = (atan2(dy, dx) * 180.0 / PI).toFloat()
                    },
                    onDragEnd = { activeRing = -1 },
                    onDragCancel = { activeRing = -1 },
                    onDrag = { change, _ ->
                        if (activeRing in 1..3) {
                            change.consume()
                            val localCx = size.width / 2f
                            val localCy = size.height / 2f
                            val dx = change.position.x - localCx
                            val dy = change.position.y - localCy
                            val newAngle = (atan2(dy, dx) * 180.0 / PI).toFloat()
                            val delta = shortestAngleDeltaDeg(lastAngleDeg, newAngle)
                            lastAngleDeg = newAngle
                            curRotate(activeRing, delta)
                        }
                    },
                )
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val start = anchor.startArcDeg()
            val c = Offset(size.width / 2f, size.height / 2f)
            // Cuarto de círculo de cristal esmerilado
            drawArc(
                color = glassFill,
                startAngle = start,
                sweepAngle = 90f,
                useCenter = true,
                topLeft = Offset(c.x - rPx, c.y - rPx),
                size = Size(rPx * 2f, rPx * 2f),
            )
            // Borde exterior sutil
            drawArc(
                color = outerBorder,
                startAngle = start,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(c.x - rPx, c.y - rPx),
                size = Size(rPx * 2f, rPx * 2f),
                style = Stroke(width = 1.5.dp.toPx()),
            )
            // 3 guías de anillos concéntricos
            listOf(r1Px, r2Px, r3Px).forEach { rr ->
                drawArc(
                    color = guideStroke,
                    startAngle = start,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(c.x - rr, c.y - rr),
                    size = Size(rr * 2f, rr * 2f),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        }
    }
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

    // 3 rotaciones 100% independientes para cada anillo del abanico de herramientas
    var ring1Deg by remember { mutableFloatStateOf(0f) }
    var ring2Deg by remember { mutableFloatStateOf(0f) }
    var ring3Deg by remember { mutableFloatStateOf(0f) }

    val fanProgress by animateFloatAsState(
        targetValue = if (expanded && anchor.isCorner && !isDragging) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "tools_fan_progress",
    )

    val proAndUtilityItems = remember(
        state.activePattern,
        state.objects.size,
        showStrokePopover,
        highlightStroke,
        highlightLayers,
        highlightPatterns,
    ) {
        listOf(
            ActionFanItem("stroke", "Grosor", "fab_tool_stroke", Icons.Filled.Tune, PhotonAmber, isActive = showStrokePopover, isHighlighted = highlightStroke, onClick = onToggleStrokePopover),
            ActionFanItem("layers", "Capas", "fab_tool_layers", Icons.Filled.Layers, PhotonMagenta, isHighlighted = highlightLayers, badgeCount = state.objects.size, onClick = onToggleLayers),
            ActionFanItem("patterns", "Patterns", "fab_tool_patterns", Icons.Filled.GridView, PhotonEmerald, isActive = state.activePattern != null, isHighlighted = highlightPatterns, onClick = { viewModel.setShowPatternLibrary(true) }),
            ActionFanItem("perfection", "Perfección", "fab_tool_perfection", Icons.Filled.AutoAwesome, PhotonFuchsia, onClick = onPerfectionClick),
            ActionFanItem("vectorize", "Vectorizar", "fab_tool_vectorize", Icons.Filled.BorderOuter, PhotonCyan, onClick = onVectorizeClick),
            ActionFanItem("crop", "Recortar", "fab_tool_crop", Icons.Filled.Crop, PhotonCyan, onClick = onCropClick),
            ActionFanItem("cleanup", "Refinar", "fab_tool_cleanup", Icons.Filled.AutoFixHigh, PhotonEmerald, onClick = onEdgeCleanupClick),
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

        if (fanProgress > 0.02f) {
            // Fondo de cristal esmerilado + 3 anillos giratorios independientes con el dedo
            FanFrostedBackdrop(
                anchor = anchor,
                centerX = centerX,
                centerY = centerY,
                progress = fanProgress,
                onRotateRing = { ring, delta ->
                    when (ring) {
                        1 -> ring1Deg += delta
                        2 -> ring2Deg += delta
                        3 -> ring3Deg += delta
                    }
                },
            )

            // Anillo 1: Selección / Navegación (4 ítems sobre 360° -> gira independiente)
            val ring1Items: List<FanItem> = listOf(
                DOCK_DRAW_TOOLS[0], // Select
                DOCK_DRAW_TOOLS[1], // Area
                DOCK_DRAW_TOOLS[2], // Pan
                DOCK_DRAW_TOOLS[3], // Freehand
            )
            // Anillo 2: Dibujo y Relleno (6 ítems sobre 360° -> gira independiente)
            val ring2Items: List<FanItem> = DOCK_DRAW_TOOLS.drop(4).take(6)
            // Anillo 3: Formas + Pro Tools + Utilidades (10 ítems -> gira independiente!)
            val ring3Items: List<FanItem> = DOCK_DRAW_TOOLS.drop(10) + proAndUtilityItems

            val (spanStart, spanEnd) = anchor.fanAngleRangeDeg()
            val orbSizeDp = 42.dp
            val orbPx = with(density) { orbSizeDp.toPx() }
            val isDark = StudioSurface.luminance() < 0.5f

            @Composable
            fun RenderToolRing(items: List<FanItem>, radiusDp: Float, rotationDeg: Float, stepDeg: Float) {
                val baseStart = (spanStart + spanEnd) * 0.5f - ((items.size - 1).coerceAtLeast(1) * stepDeg) * 0.5f
                val totalLoop = (items.size * stepDeg).coerceAtLeast(360f)
                items.forEachIndexed { idx, item ->
                    val rawAngle = baseStart + idx * stepDeg + rotationDeg
                    // Envuelve suavemente en un ciclo de totalLoop centrado en el abanico visible
                    val mid = (spanStart + spanEnd) * 0.5f
                    var rel = (rawAngle - mid) % totalLoop
                    if (rel > totalLoop * 0.5f) rel -= totalLoop
                    if (rel < -totalLoop * 0.5f) rel += totalLoop
                    val finalDeg = mid + rel

                    val distOutside = angularDistToSpan(finalDeg, spanStart, spanEnd)
                    if (distOutside <= 16f) {
                        val edgeFactor = (1f - (distOutside / 16f)).coerceIn(0f, 1f)
                        val rad = normDeg360(finalDeg) * (PI / 180.0)
                        val r = radiusDp * fanProgress
                        val px = centerX + with(density) { (cos(rad) * r).toFloat().dp.toPx() } - orbPx / 2f
                        val py = centerY + with(density) { (sin(rad) * r).toFloat().dp.toPx() } - orbPx / 2f

                        val isSelected = item is DrawToolFanItem && state.tool == item.tool
                        val isActionHighlighted = item is ActionFanItem && item.isHighlighted
                        val isActionActive = item is ActionFanItem && item.isActive
                        val accentColor = when {
                            isSelected -> PhotonCyan
                            item is ActionFanItem -> item.accent
                            else -> if (isDark) Color.White.copy(alpha = 0.25f) else StudioBorder
                        }
                        val bgColor = when {
                            isSelected -> PhotonCyan
                            isActionActive -> accentColor.copy(alpha = 0.25f)
                            isActionHighlighted -> accentColor.copy(alpha = 0.22f)
                            isDark -> Color(0xFF1F2A38)
                            else -> Color.White
                        }
                        val iconTint = when {
                            isSelected -> Color(0xFF0A1420)
                            isDark -> Color.White.copy(alpha = 0.92f)
                            else -> Color(0xFF1E293B)
                        }
                        val effectiveScale = fanProgress * edgeFactor * (if (isActionHighlighted) pulseScale else 1f)

                        Box(
                            modifier = Modifier
                                .offset { IntOffset(px.roundToInt(), py.roundToInt()) }
                                .scale(effectiveScale)
                                .alpha(edgeFactor)
                                .size(orbSizeDp),
                        ) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag(item.tag)
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        onClick = {
                                            when (item) {
                                                is DrawToolFanItem -> {
                                                    viewModel.setTool(item.tool)
                                                    onToggleExpanded()
                                                }
                                                is ActionFanItem -> {
                                                    item.onClick()
                                                }
                                            }
                                        },
                                        onLongClick = { onShowHelp(item.id) },
                                    ),
                                shape = CircleShape,
                                color = bgColor,
                                border = BorderStroke(
                                    width = if (isSelected || isActionHighlighted || item is ActionFanItem) 1.8.dp else 1.dp,
                                    color = accentColor,
                                ),
                                shadowElevation = if (isSelected || isActionHighlighted) 10.dp else 4.dp,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    when (item) {
                                        is DrawToolFanItem -> PhotonDrawToolIcon(
                                            tool = item.tool,
                                            contentDescription = tr(item.label),
                                            size = 20.dp,
                                            tint = iconTint,
                                        )
                                        is ActionFanItem -> Icon(
                                            imageVector = item.icon,
                                            contentDescription = tr(item.label),
                                            tint = if (isActionActive || isActionHighlighted) item.accent else item.accent.copy(alpha = 0.95f),
                                            modifier = Modifier.size(20.dp),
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
                }
            }

            RenderToolRing(ring1Items, RING_1_DP, ring1Deg, stepDeg = 27f)
            RenderToolRing(ring2Items, RING_2_DP, ring2Deg, stepDeg = 20f)
            RenderToolRing(ring3Items, RING_3_DP, ring3Deg, stepDeg = 18f)
        }

        // Botón ancla circular (permanece montado durante el arrastre para no perder pointerInput)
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
        // MODO BARRA PÍLDORA MINIMALISTA (4 LADOS) — matching reference media_1798241827217_a7cd9e6e.jpg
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

    // 3 rotaciones 100% independientes para cada anillo del abanico de colores
    var ring1Deg by remember { mutableFloatStateOf(0f) }
    var ring2Deg by remember { mutableFloatStateOf(0f) }
    var ring3Deg by remember { mutableFloatStateOf(0f) }

    val fanProgress by animateFloatAsState(
        targetValue = if (expanded && anchor.isCorner && !isDragging) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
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

        if (fanProgress > 0.02f) {
            // Mismo fondo de cristal esmerilado + 3 anillos concéntricos giratorios independientes
            FanFrostedBackdrop(
                anchor = anchor,
                centerX = centerX,
                centerY = centerY,
                progress = fanProgress,
                onRotateRing = { ring, delta ->
                    when (ring) {
                        1 -> ring1Deg += delta
                        2 -> ring2Deg += delta
                        3 -> ring3Deg += delta
                    }
                },
            )

            // Divide TODOS los colores de la paleta activa (21 TOP2 o 57 EVO) en los 3 anillos independientes
            val total = paletteColors.size
            val r1Count = (total * 0.22f).roundToInt().coerceAtLeast(4)
            val r2Count = (total * 0.34f).roundToInt().coerceAtLeast(6)
            val ring1Colors = paletteColors.take(r1Count)
            val ring2Colors = paletteColors.drop(r1Count).take(r2Count)
            val ring3Colors = paletteColors.drop(r1Count + r2Count)

            val (spanStart, spanEnd) = anchor.fanAngleRangeDeg()
            val orbSizeDp = 38.dp
            val orbPx = with(density) { orbSizeDp.toPx() }

            @Composable
            fun RenderColorRing(colors: List<com.example.engine.PhotonColor>, radiusDp: Float, rotationDeg: Float, stepDeg: Float) {
                if (colors.isEmpty()) return
                val totalLoop = (colors.size * stepDeg).coerceAtLeast(360f)
                val mid = (spanStart + spanEnd) * 0.5f
                val baseStart = mid - ((colors.size - 1) * stepDeg) * 0.5f
                colors.forEachIndexed { idx, pc ->
                    val rawAngle = baseStart + idx * stepDeg + rotationDeg
                    var rel = (rawAngle - mid) % totalLoop
                    if (rel > totalLoop * 0.5f) rel -= totalLoop
                    if (rel < -totalLoop * 0.5f) rel += totalLoop
                    val finalDeg = mid + rel

                    val distOutside = angularDistToSpan(finalDeg, spanStart, spanEnd)
                    if (distOutside <= 14f) {
                        val edgeFactor = (1f - (distOutside / 14f)).coerceIn(0f, 1f)
                        val rad = normDeg360(finalDeg) * (PI / 180.0)
                        val r = radiusDp * fanProgress
                        val px = centerX + with(density) { (cos(rad) * r).toFloat().dp.toPx() } - orbPx / 2f
                        val py = centerY + with(density) { (sin(rad) * r).toFloat().dp.toPx() } - orbPx / 2f
                        FanColorOrb(
                            color = pc.composeColor,
                            selected = pc.idx == state.colorIdx,
                            isProtected = pc.idx in state.protectedColors,
                            scale = fanProgress * edgeFactor,
                            alpha = edgeFactor,
                            modifier = Modifier.offset { IntOffset(px.roundToInt(), py.roundToInt()) },
                            onClick = { viewModel.setActiveColor(pc.idx, applyToSelected = true); onToggleExpanded() },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.openColorOptions(pc.idx)
                            },
                        )
                    }
                }
            }

            RenderColorRing(ring1Colors, RING_1_DP, ring1Deg, stepDeg = 27f)
            RenderColorRing(ring2Colors, RING_2_DP, ring2Deg, stepDeg = 19f)
            RenderColorRing(ring3Colors, RING_3_DP, ring3Deg, stepDeg = 15f)
        }

        // Botón circular limpio de color (sin números visibles; mantén presionado para menú de color y protección!)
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
        // MODO RIEL MINIMALISTA DE COLORES (sin números visibles!)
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FanColorOrb(
    color: Color,
    selected: Boolean,
    isProtected: Boolean,
    scale: Float,
    alpha: Float,
    modifier: Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .scale(scale)
            .alpha(alpha)
            .size(38.dp)
            .clip(CircleShape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = CircleShape,
        color = color,
        border = BorderStroke(
            width = if (selected) 2.8.dp else 1.4.dp,
            color = when {
                selected -> PhotonCyan
                isProtected -> PhotonAmber
                else -> Color.White.copy(alpha = 0.65f)
            },
        ),
        shadowElevation = if (selected) 10.dp else 5.dp,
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
