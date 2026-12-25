package com.example.ui.panels

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.example.ui.theme.CadPanelBrush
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
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 8 posiciones magnéticas de anclaje para los 2 menús flotantes (Herramientas y Colores):
 * - 4 lados: se despliegan como barra compacta vertical u horizontal.
 * - 4 esquinas: se despliegan en **Modo Abanico Radial** en 3 arcos bien espaciados sin encimarse.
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
        BOTTOM_LEFT -> -86f to -4f
        BOTTOM_RIGHT -> -176f to -94f
        TOP_LEFT -> 4f to 86f
        TOP_RIGHT -> 94f to 176f
        else -> -86f to -4f
    }

    companion object {
        fun fromId(id: String?, fallback: MagneticAnchor): MagneticAnchor =
            entries.firstOrNull { it.id == id } ?: fallback

        /** Calcula el imán más cercano (4 esquinas con zona del 26%, o el borde más cercano). */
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

        /**
         * Calcula posiciones (dx, dy) en dp para [count] elementos en un arco de radio [radiusDp],
         * garantizando distribución uniforme y amplia separación en cualquier esquina.
         */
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

    // Por defecto: Herramientas en el borde izquierdo y Colores en el derecho (ambos arrastrables a los 4 lados y 4 esquinas!)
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

private data class CanvasToolEntry(
    val tool: DrawTool,
    val label: String,
    val tag: String,
)

// 3 arcos radiales bien espaciados (3 + 5 + 6 = 14 espacios de 46dp con >= 54dp entre centros: CERO amontonamiento!)
private val FAN_ARC_1_TOOLS = listOf(
    CanvasToolEntry(DrawTool.SELECT, "Selec.", "fab_tool_select"),
    CanvasToolEntry(DrawTool.CURVE, "Curva", "fab_tool_curve"),
    CanvasToolEntry(DrawTool.FREEHAND, "Trazo", "fab_tool_brush"),
)

private val FAN_ARC_2_TOOLS = listOf(
    CanvasToolEntry(DrawTool.AREA_SELECT, "Área", "fab_tool_area"),
    CanvasToolEntry(DrawTool.LINE, "Línea", "fab_tool_line"),
    CanvasToolEntry(DrawTool.RECT, "Cuadro", "fab_tool_rect"),
    CanvasToolEntry(DrawTool.FILL, "Bote de Pintura", "fab_tool_flood_fill"),
    CanvasToolEntry(DrawTool.PAN, "Mover", "fab_tool_pan"),
)

private val FAN_ARC_3_TOOLS = listOf(
    CanvasToolEntry(DrawTool.ELLIPSE, "Elipse", "fab_tool_ellipse"),
    CanvasToolEntry(DrawTool.TRIANGLE, "Triángulo", "fab_tool_triangle"),
    CanvasToolEntry(DrawTool.FILL_COLOR, "Reemplazar Color", "fab_tool_fill_color"),
    CanvasToolEntry(DrawTool.EYEDROPPER, "Gotero", "fab_tool_eyedropper"),
    CanvasToolEntry(DrawTool.CONTOUR, "Contorno", "fab_tool_contour"),
)

private val ALL_DOCK_TOOLS = listOf(
    CanvasToolEntry(DrawTool.SELECT, "Selec.", "fab_tool_select"),
    CanvasToolEntry(DrawTool.AREA_SELECT, "Área", "fab_tool_area"),
    CanvasToolEntry(DrawTool.PAN, "Mover", "fab_tool_pan"),
    CanvasToolEntry(DrawTool.CURVE, "Curva", "fab_tool_curve"),
    CanvasToolEntry(DrawTool.LINE, "Línea", "fab_tool_line"),
    CanvasToolEntry(DrawTool.FREEHAND, "Trazo", "fab_tool_brush"),
    CanvasToolEntry(DrawTool.RECT, "Cuadro", "fab_tool_rect"),
    CanvasToolEntry(DrawTool.ELLIPSE, "Elipse", "fab_tool_ellipse"),
    CanvasToolEntry(DrawTool.TRIANGLE, "Triángulo", "fab_tool_triangle"),
    CanvasToolEntry(DrawTool.FILL, "Bote de Pintura", "fab_tool_flood_fill"),
    CanvasToolEntry(DrawTool.FILL_COLOR, "Reemplazar Color", "fab_tool_fill_color"),
    CanvasToolEntry(DrawTool.EYEDROPPER, "Gotero", "fab_tool_eyedropper"),
    CanvasToolEntry(DrawTool.CONTOUR, "Contorno", "fab_tool_contour"),
)

private val STROKE_PRESETS = listOf(1, 2, 4, 8, 12, 20)

/**
 * Contenedor de los **2 únicos menús flotantes magnéticos** de la interfaz móvil:
 * 1) Menú de Herramientas (dibujo, formas, relleno, gotero, contorno, patterns, capas, grosor).
 * 2) Menú de Colores (paleta Santoni TOP2 / EVO con protección 🛡️).
 *
 * Ambos se arrastran suavemente sin perder el gesto y se pegan a los **4 lados** (barra lineal)
 * o a las **4 esquinas** (**Modo Abanico** en 3 arcos amplios con cero amontonamiento).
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
) {
    if (state.aligningOverlay != null) return
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var toolsAnchor by remember { mutableStateOf(MagneticDockPreferences.loadToolsAnchor(context)) }
    var colorsAnchor by remember { mutableStateOf(MagneticDockPreferences.loadColorsAnchor(context)) }

    var draggingWhich by remember { mutableStateOf<String?>(null) } // "tools" | "colors" | null
    var dragPreviewAnchor by remember { mutableStateOf<MagneticAnchor?>(null) }
    var dragPosX by remember { mutableFloatStateOf(0f) }
    var dragPosY by remember { mutableFloatStateOf(0f) }

    var toolsFanPage by remember { mutableStateOf(0) }
    var colorsFanPage by remember { mutableStateOf(0) }
    var showStrokePopover by remember { mutableStateOf(false) }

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

        // 0) Barras contextuales (Área / Objeto seleccionado) — siempre DEBAJO en Z-order y con margen
        // para que NUNCA tapen ninguno de los 2 menús flotantes!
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

        // Vista previa visual de los 8 imanes mientras el usuario arrastra cualquiera de los 2 menús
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

        // 1) MENÚ FLOTANTE DE COLORES (siempre vivo en el árbol durante el drag para NO cortar pointerInput!)
        FloatingColorsDock(
            state = state,
            viewModel = viewModel,
            anchor = colorsAnchor,
            expanded = colorsExpanded,
            fanPage = colorsFanPage,
            onRotateFan = { colorsFanPage++ },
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

        // 2) MENÚ FLOTANTE DE HERRAMIENTAS (siempre vivo en el árbol durante el drag para NO cortar pointerInput!)
        FloatingToolsDock(
            state = state,
            viewModel = viewModel,
            anchor = toolsAnchor,
            expanded = toolsExpanded,
            fanPage = toolsFanPage,
            onRotateFan = { toolsFanPage++ },
            isDragging = draggingWhich == "tools",
            screenWpx = screenWpx,
            screenHpx = screenHpx,
            topSafePx = topSafePx,
            botSafePx = botSafePx,
            sidePadPx = sidePadPx,
            showStrokePopover = showStrokePopover,
            onToggleStrokePopover = { showStrokePopover = !showStrokePopover },
            onToggleLayers = {
                onShowLayersSheetChange(!showLayersSheet)
                if (!showLayersSheet) onToolsExpandedChange(false)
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

        // Fantasma flotante visible bajo el dedo mientras arrastras (hermano: NO destruye el pointerInput!)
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
                    PhotonDrawToolIcon(tool = state.tool, size = 26.dp)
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
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "#${activeColor.idx}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black.copy(alpha = 0.6f))
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
            }
        }

        // Micro-panel contextual de Grosor / Relleno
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

        // Micro-panel contextual de Capas activas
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

@Composable
private fun BoxScope.FloatingToolsDock(
    state: StudioUiState,
    viewModel: StudioViewModel,
    anchor: MagneticAnchor,
    expanded: Boolean,
    fanPage: Int,
    onRotateFan: () -> Unit,
    isDragging: Boolean,
    screenWpx: Float,
    screenHpx: Float,
    topSafePx: Float,
    botSafePx: Float,
    sidePadPx: Float,
    showStrokePopover: Boolean,
    onToggleStrokePopover: () -> Unit,
    onToggleLayers: () -> Unit,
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

    val fanProgress by animateFloatAsState(
        targetValue = if (expanded && anchor.isCorner && !isDragging) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "tools_fan_progress",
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

        // 3 ARCOS RADIALES AMPLIOS CON ROTACIÓN: permite girar las 3 filas para acceder a TODAS las herramientas + extras!
        if (fanProgress > 0.02f) {
            val orbWpx = with(density) { 52.dp.toPx() }
            val orbHpx = with(density) { 56.dp.toPx() }

            val allToolsShift = if (ALL_DOCK_TOOLS.isNotEmpty()) (fanPage * 3) % ALL_DOCK_TOOLS.size else 0
            val rotatedTools = List(ALL_DOCK_TOOLS.size) { i ->
                ALL_DOCK_TOOLS[(i + allToolsShift) % ALL_DOCK_TOOLS.size]
            }
            val arc1Tools = rotatedTools.take(3)
            val arc2Tools = rotatedTools.drop(3).take(5)
            val arc3Tools = rotatedTools.drop(8).take(5)

            // Arco 1 (r = 82dp, 3 herramientas)
            val arc1Offsets = MagneticAnchor.computeArcOffsetsDp(anchor, 82f * fanProgress, arc1Tools.size)
            arc1Tools.forEachIndexed { i, entry ->
                val (dxDp, dyDp) = arc1Offsets[i]
                val px = centerX + with(density) { dxDp.dp.toPx() } - orbWpx / 2f
                val py = centerY + with(density) { dyDp.dp.toPx() } - orbHpx / 2f
                FanLabeledToolOrb(
                    tool = entry.tool,
                    label = tr(entry.label),
                    selected = state.tool == entry.tool,
                    scale = fanProgress,
                    tag = entry.tag,
                    modifier = Modifier.offset { IntOffset(px.roundToInt(), py.roundToInt()) },
                    onClick = { viewModel.setTool(entry.tool); onToggleExpanded() },
                )
            }

            // Arco 2 (r = 148dp, 5 herramientas)
            val arc2Offsets = MagneticAnchor.computeArcOffsetsDp(anchor, 148f * fanProgress, arc2Tools.size)
            arc2Tools.forEachIndexed { i, entry ->
                val (dxDp, dyDp) = arc2Offsets[i]
                val px = centerX + with(density) { dxDp.dp.toPx() } - orbWpx / 2f
                val py = centerY + with(density) { dyDp.dp.toPx() } - orbHpx / 2f
                FanLabeledToolOrb(
                    tool = entry.tool,
                    label = tr(entry.label),
                    selected = state.tool == entry.tool,
                    scale = fanProgress,
                    tag = entry.tag,
                    modifier = Modifier.offset { IntOffset(px.roundToInt(), py.roundToInt()) },
                    onClick = { viewModel.setTool(entry.tool); onToggleExpanded() },
                )
            }

            // Arco 3 (r = 216dp, 5 herramientas + Patterns + Capas + Grosor)
            val totalArc3 = arc3Tools.size + 3
            val arc3Offsets = MagneticAnchor.computeArcOffsetsDp(anchor, 216f * fanProgress, totalArc3)
            arc3Tools.forEachIndexed { i, entry ->
                val (dxDp, dyDp) = arc3Offsets[i]
                val px = centerX + with(density) { dxDp.dp.toPx() } - orbWpx / 2f
                val py = centerY + with(density) { dyDp.dp.toPx() } - orbHpx / 2f
                FanLabeledToolOrb(
                    tool = entry.tool,
                    label = tr(entry.label),
                    selected = state.tool == entry.tool,
                    scale = fanProgress,
                    tag = entry.tag,
                    modifier = Modifier.offset { IntOffset(px.roundToInt(), py.roundToInt()) },
                    onClick = { viewModel.setTool(entry.tool); onToggleExpanded() },
                )
            }

            val extraSpecs = listOf(
                Triple(Icons.Filled.GridView, PhotonEmerald, tr("Patterns")) to {
                    onToggleExpanded(); viewModel.setShowPatternLibrary(true)
                },
                Triple(Icons.Filled.Layers, PhotonMagenta, tr("Capas")) to {
                    onToggleLayers()
                },
                Triple(Icons.Filled.Tune, PhotonAmber, tr("Grosor")) to {
                    onToggleExpanded(); onToggleStrokePopover()
                },
            )
            extraSpecs.forEachIndexed { eIdx, (spec, action) ->
                val (dxDp, dyDp) = arc3Offsets[arc3Tools.size + eIdx]
                val px = centerX + with(density) { dxDp.dp.toPx() } - orbWpx / 2f
                val py = centerY + with(density) { dyDp.dp.toPx() } - orbHpx / 2f
                Column(
                    modifier = Modifier
                        .offset { IntOffset(px.roundToInt(), py.roundToInt()) }
                        .scale(fanProgress)
                        .width(52.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(onClick = action),
                        shape = CircleShape,
                        color = StudioSurfaceElevated,
                        border = BorderStroke(1.5.dp, spec.second),
                        shadowElevation = 8.dp,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(spec.first, contentDescription = spec.third, tint = spec.second, modifier = Modifier.size(21.dp))
                        }
                    }
                    Text(
                        text = spec.third,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = StudioOnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(StudioSurfaceElevated.copy(alpha = 0.88f))
                            .padding(horizontal = 3.dp),
                    )
                }
            }

            // Botón ↻ para girar las 3 filas del abanico de herramientas
            val rotSideX = if (anchor == MagneticAnchor.BOTTOM_RIGHT || anchor == MagneticAnchor.TOP_RIGHT) {
                originX - with(density) { 42.dp.toPx() }
            } else {
                originX + fabSizePx + with(density) { 6.dp.toPx() }
            }
            val rotSideY = originY + with(density) { 10.dp.toPx() }
            Surface(
                modifier = Modifier
                    .offset { IntOffset(rotSideX.roundToInt(), rotSideY.roundToInt()) }
                    .scale(fanProgress)
                    .size(34.dp)
                    .testTag("btn_rotate_tools_fan")
                    .clip(CircleShape)
                    .clickable(onClick = onRotateFan),
                shape = CircleShape,
                color = PhotonCyanContainer,
                border = BorderStroke(1.5.dp, PhotonCyan),
                shadowElevation = 8.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("↻", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = PhotonCyan)
                }
            }
        }

        // Botón ancla en esquina (permanece en el árbol durante el drag con alpha 0.25f para NO cancelar el gesto!)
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
                .clickable { onToggleExpanded() },
            shape = CircleShape,
            color = if (expanded) PhotonCyan else StudioSurfaceElevated,
            border = BorderStroke(2.dp, if (expanded) StudioOnPrimary else PhotonCyan),
            shadowElevation = 12.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (expanded) {
                    Icon(Icons.Filled.Close, contentDescription = tr("Cerrar"), tint = StudioOnPrimary, modifier = Modifier.size(24.dp))
                } else {
                    PhotonDrawToolIcon(tool = state.tool, size = 25.dp)
                }
            }
        }
    } else {
        // MODO BARRA EN UNO DE LOS 4 LADOS (LEFT / RIGHT / TOP / BOTTOM)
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
        val barShape = RoundedCornerShape(12.dp)
        Surface(
            modifier = Modifier
                .align(alignment)
                .then(padModifier)
                .alpha(if (isDragging) 0.25f else 1f)
                .onGloballyPositioned { onAnchorBounds(it.boundsInRoot()) }
                .testTag("btn_floating_tools_anchor"),
            shape = barShape,
            color = Color.Transparent,
            shadowElevation = 10.dp,
        ) {
            val contentMod = Modifier
                .clip(barShape)
                .background(CadPanelBrush)
                .border(1.dp, StudioBorderAccent, barShape)
                .padding(4.dp)

            if (anchor.isHorizontalSide) {
                Row(
                    modifier = contentMod
                        .widthIn(max = 360.dp)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    DragGripChip(onStartDrag, onDragDelta, onEndDrag)
                    SideDockToolsItems(state, viewModel, showStrokePopover, onToggleStrokePopover, onToggleLayers)
                }
            } else {
                Column(
                    modifier = contentMod
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    DragGripChip(onStartDrag, onDragDelta, onEndDrag)
                    SideDockToolsItems(state, viewModel, showStrokePopover, onToggleStrokePopover, onToggleLayers)
                }
            }
        }
    }
}

@Composable
private fun SideDockToolsItems(
    state: StudioUiState,
    viewModel: StudioViewModel,
    showStrokePopover: Boolean,
    onToggleStrokePopover: () -> Unit,
    onToggleLayers: () -> Unit,
) {
    for (entry in ALL_DOCK_TOOLS) {
        val selected = state.tool == entry.tool
        Box(
            modifier = Modifier
                .size(38.dp)
                .testTag(entry.tag)
                .clip(RoundedCornerShape(8.dp))
                .background(if (selected) PhotonCyanContainer else Color.Transparent)
                .border(1.dp, if (selected) PhotonCyan else Color.Transparent, RoundedCornerShape(8.dp))
                .clickable { viewModel.setTool(entry.tool) },
            contentAlignment = Alignment.Center,
        ) {
            PhotonDrawToolIcon(tool = entry.tool, size = 21.dp)
        }
    }
    Box(
        modifier = Modifier
            .size(38.dp)
            .testTag("fab_tool_patterns")
            .clip(RoundedCornerShape(8.dp))
            .background(if (state.activePattern != null) PhotonEmeraldContainer else Color.Transparent)
            .clickable { viewModel.setShowPatternLibrary(true) },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Filled.GridView, contentDescription = tr("Patterns"), tint = PhotonEmerald, modifier = Modifier.size(20.dp))
    }
    Box(
        modifier = Modifier
            .size(38.dp)
            .testTag("fab_tool_layers")
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onToggleLayers),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Filled.Layers, contentDescription = tr("Capas"), tint = PhotonMagenta, modifier = Modifier.size(20.dp))
        if (state.objects.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(PhotonCyan)
                    .padding(horizontal = 3.dp),
            ) {
                Text("${state.objects.size}", fontSize = 8.sp, color = StudioOnPrimary, fontWeight = FontWeight.Bold)
            }
        }
    }
    Box(
        modifier = Modifier
            .size(38.dp)
            .testTag("fab_tool_stroke")
            .clip(RoundedCornerShape(8.dp))
            .background(if (showStrokePopover) PhotonAmberContainer else Color.Transparent)
            .clickable(onClick = onToggleStrokePopover),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Filled.Tune, contentDescription = tr("Grosor"), tint = PhotonAmber, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun FanLabeledToolOrb(
    tool: DrawTool,
    label: String,
    selected: Boolean,
    scale: Float,
    tag: String,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .scale(scale)
            .width(52.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            modifier = Modifier
                .size(44.dp)
                .testTag(tag)
                .clip(CircleShape)
                .clickable(onClick = onClick),
            shape = CircleShape,
            color = if (selected) PhotonCyanContainer else StudioSurfaceElevated,
            border = BorderStroke(if (selected) 2.dp else 1.2.dp, if (selected) PhotonCyan else StudioBorder),
            shadowElevation = 8.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                PhotonDrawToolIcon(tool = tool, contentDescription = label, size = 21.dp)
            }
        }
        Text(
            text = label,
            fontSize = 8.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = if (selected) PhotonCyan else StudioOnSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(top = 1.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(StudioSurfaceElevated.copy(alpha = 0.88f))
                .padding(horizontal = 3.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BoxScope.FloatingColorsDock(
    state: StudioUiState,
    viewModel: StudioViewModel,
    anchor: MagneticAnchor,
    expanded: Boolean,
    fanPage: Int,
    onRotateFan: () -> Unit,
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

        // 3 ARCOS RADIALES GIRATORIOS: recorre TODOS los 21 colores TOP2 o TODOS los 57 colores EVO sin encimarse!
        if (fanProgress > 0.02f) {
            val pageSize = 14
            val totalPages = ((paletteColors.size + pageSize - 1) / pageSize).coerceAtLeast(1)
            val safePage = ((fanPage % totalPages) + totalPages) % totalPages
            val pageColors = paletteColors.drop(safePage * pageSize).take(pageSize)

            val arc1Colors = pageColors.take(3)
            val arc2Colors = pageColors.drop(3).take(5)
            val arc3Colors = pageColors.drop(8).take(6)
            val orbPx = with(density) { 42.dp.toPx() }

            val o1 = MagneticAnchor.computeArcOffsetsDp(anchor, 82f * fanProgress, arc1Colors.size)
            arc1Colors.forEachIndexed { idx, pc ->
                val (dxDp, dyDp) = o1[idx]
                val px = centerX + with(density) { dxDp.dp.toPx() } - orbPx / 2f
                val py = centerY + with(density) { dyDp.dp.toPx() } - orbPx / 2f
                FanColorOrb(
                    idx = pc.idx,
                    color = pc.composeColor,
                    selected = pc.idx == state.colorIdx,
                    isProtected = pc.idx in state.protectedColors,
                    scale = fanProgress,
                    modifier = Modifier.offset { IntOffset(px.roundToInt(), py.roundToInt()) },
                    onClick = { viewModel.setActiveColor(pc.idx, applyToSelected = true); onToggleExpanded() },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.openColorOptions(pc.idx)
                    },
                )
            }

            if (arc2Colors.isNotEmpty()) {
                val o2 = MagneticAnchor.computeArcOffsetsDp(anchor, 144f * fanProgress, arc2Colors.size)
                arc2Colors.forEachIndexed { idx, pc ->
                    val (dxDp, dyDp) = o2[idx]
                    val px = centerX + with(density) { dxDp.dp.toPx() } - orbPx / 2f
                    val py = centerY + with(density) { dyDp.dp.toPx() } - orbPx / 2f
                    FanColorOrb(
                        idx = pc.idx,
                        color = pc.composeColor,
                        selected = pc.idx == state.colorIdx,
                        isProtected = pc.idx in state.protectedColors,
                        scale = fanProgress,
                        modifier = Modifier.offset { IntOffset(px.roundToInt(), py.roundToInt()) },
                        onClick = { viewModel.setActiveColor(pc.idx, applyToSelected = true); onToggleExpanded() },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.openColorOptions(pc.idx)
                        },
                    )
                }
            }

            val o3 = MagneticAnchor.computeArcOffsetsDp(anchor, 206f * fanProgress, (arc3Colors.size + 1).coerceAtLeast(1))
            arc3Colors.forEachIndexed { idx, pc ->
                val (dxDp, dyDp) = o3[idx]
                val px = centerX + with(density) { dxDp.dp.toPx() } - orbPx / 2f
                val py = centerY + with(density) { dyDp.dp.toPx() } - orbPx / 2f
                FanColorOrb(
                    idx = pc.idx,
                    color = pc.composeColor,
                    selected = pc.idx == state.colorIdx,
                    isProtected = pc.idx in state.protectedColors,
                    scale = fanProgress,
                    modifier = Modifier.offset { IntOffset(px.roundToInt(), py.roundToInt()) },
                    onClick = { viewModel.setActiveColor(pc.idx, applyToSelected = true); onToggleExpanded() },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.openColorOptions(pc.idx)
                    },
                )
            }

            // Último espacio del arco 3: opciones / protección / cambio TOP2-EVO
            val (ldx, ldy) = o3.last()
            val lpx = centerX + with(density) { ldx.dp.toPx() } - orbPx / 2f
            val lpy = centerY + with(density) { ldy.dp.toPx() } - orbPx / 2f
            Surface(
                modifier = Modifier
                    .offset { IntOffset(lpx.roundToInt(), lpy.roundToInt()) }
                    .scale(fanProgress)
                    .size(42.dp)
                    .clip(CircleShape)
                    .clickable { viewModel.openColorOptions(state.colorIdx) },
                shape = CircleShape,
                color = StudioSurfaceElevated,
                border = BorderStroke(1.5.dp, PhotonAmber),
                shadowElevation = 8.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Shield, contentDescription = tr("Proteger"), tint = PhotonAmber, modifier = Modifier.size(20.dp))
                }
            }

            // Botón giratorio ↻ junto al ancla para avanzar por los 21 TOP2 / 57 EVO colores!
            if (totalPages > 1) {
                val rotX = if (anchor == MagneticAnchor.BOTTOM_RIGHT || anchor == MagneticAnchor.TOP_RIGHT) {
                    originX - with(density) { 46.dp.toPx() }
                } else {
                    originX + fabSizePx + with(density) { 6.dp.toPx() }
                }
                val rotY = originY + with(density) { 8.dp.toPx() }
                Surface(
                    modifier = Modifier
                        .offset { IntOffset(rotX.roundToInt(), rotY.roundToInt()) }
                        .scale(fanProgress)
                        .testTag("btn_rotate_colors_fan")
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onRotateFan),
                    shape = RoundedCornerShape(18.dp),
                    color = PhotonCyanContainer,
                    border = BorderStroke(1.5.dp, PhotonCyan),
                    shadowElevation = 8.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text("↻", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = PhotonCyan)
                        Text("${safePage + 1}/$totalPages", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = PhotonCyan)
                    }
                }
            }
        }

        // Botón circular de color en la esquina (permanece vivo durante drag!)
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
            border = BorderStroke(2.5.dp, if (expanded) PhotonCyan else StudioOnSurface.copy(alpha = 0.85f)),
            shadowElevation = 12.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (expanded) {
                    Icon(Icons.Filled.Close, contentDescription = tr("Cerrar"), tint = PhotonCyan, modifier = Modifier.size(24.dp))
                } else {
                    Text(
                        text = "${activeColor.idx}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black.copy(alpha = 0.62f))
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
                if (state.protectedColors.isNotEmpty() && !expanded) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(3.dp)
                            .clip(CircleShape)
                            .background(PhotonAmber)
                            .padding(horizontal = 3.dp),
                    ) {
                        Text("${state.protectedColors.size}", fontSize = 8.sp, color = StudioOnPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    } else {
        // MODO RIEL EN UNO DE LOS 4 LADOS (LEFT / RIGHT / TOP / BOTTOM)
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
        val railShape = RoundedCornerShape(10.dp)
        Surface(
            modifier = Modifier
                .align(alignment)
                .then(padModifier)
                .alpha(if (isDragging) 0.25f else 1f)
                .onGloballyPositioned { onAnchorBounds(it.boundsInRoot()) }
                .testTag("btn_floating_colors_anchor"),
            shape = railShape,
            color = Color.Transparent,
            shadowElevation = 10.dp,
        ) {
            val contentMod = Modifier
                .clip(railShape)
                .background(CadPanelBrush)
                .border(1.dp, StudioBorder, railShape)
                .padding(4.dp)

            if (anchor.isHorizontalSide) {
                Row(
                    modifier = contentMod
                        .widthIn(max = 360.dp)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    DragGripChip(onStartDrag, onDragDelta, onEndDrag)
                    SideRailColorModePill(state, viewModel)
                    for (pc in paletteColors) {
                        SideRailSwatch(
                            idx = pc.idx,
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
                    modifier = contentMod
                        .width(44.dp)
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    DragGripChip(onStartDrag, onDragDelta, onEndDrag)
                    SideRailColorModePill(state, viewModel)
                    for (pc in paletteColors) {
                        SideRailSwatch(
                            idx = pc.idx,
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
            .clip(RoundedCornerShape(5.dp))
            .background(if (isEvo) PhotonFuchsia.copy(alpha = 0.2f) else PhotonCyanContainer)
            .border(1.dp, if (isEvo) PhotonFuchsia else PhotonCyan, RoundedCornerShape(5.dp))
            .clickable {
                viewModel.setPaletteMode(if (isEvo) PaletteMode.TOP2 else PaletteMode.EVO)
            }
            .padding(horizontal = 4.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (isEvo) "EVO" else "TOP2",
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = if (isEvo) PhotonFuchsia else PhotonCyan,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SideRailSwatch(
    idx: Int,
    color: Color,
    selected: Boolean,
    isProtected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(color)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = when {
                    selected -> PhotonCyan
                    isProtected -> PhotonAmber
                    else -> StudioBorder
                },
                shape = RoundedCornerShape(6.dp),
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.BottomEnd,
    ) {
        Text(
            text = "$idx",
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier
                .padding(1.5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.Black.copy(alpha = 0.62f))
                .padding(horizontal = 2.dp),
        )
        if (isProtected) {
            Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = null,
                tint = PhotonAmber,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(1.dp)
                    .size(11.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FanColorOrb(
    idx: Int,
    color: Color,
    selected: Boolean,
    isProtected: Boolean,
    scale: Float,
    modifier: Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .scale(scale)
            .size(42.dp)
            .clip(CircleShape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = CircleShape,
        color = color,
        border = BorderStroke(
            width = if (selected) 2.5.dp else 1.5.dp,
            color = when {
                selected -> PhotonCyan
                isProtected -> PhotonAmber
                else -> StudioSurfaceElevated
            },
        ),
        shadowElevation = 7.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "$idx",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(horizontal = 3.dp),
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
            .size(36.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(StudioSurfaceVariant)
            .border(1.dp, PhotonCyan.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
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
            tint = PhotonCyan,
            modifier = Modifier.size(19.dp),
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
        shape = RoundedCornerShape(12.dp),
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
        shape = RoundedCornerShape(12.dp),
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
