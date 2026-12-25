package com.example.ui.panels

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BorderOuter
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Dock
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.engine.DrawTool
import com.example.engine.EdgeCleanupMode
import com.example.i18n.tr
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.CadPanelBrush
import com.example.ui.theme.PhotonActionIcon
import com.example.ui.theme.PhotonActionIconKind
import com.example.ui.theme.PhotonAmber
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonCyanContainer
import com.example.ui.theme.PhotonDrawToolIcon
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.PhotonFuchsia
import com.example.ui.theme.PhotonGold
import com.example.ui.theme.PhotonOrange
import com.example.ui.theme.PhotonPink
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderAccent
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceMuted
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import kotlin.math.roundToInt

enum class FloatingDockMode {
    FLOATING,
    DOCKED_LEFT,
    DOCKED_TOP,
}

private data class QuickToolItem(
    val tool: DrawTool,
    val shortLabel: String,
    val icon: ImageVector,
    val tint: Color,
    val tag: String,
)

private val FLOATING_QUICK_TOOLS = listOf(
    QuickToolItem(DrawTool.SELECT, "Selec.", Icons.Filled.NearMe, PhotonCyan, "fab_tool_select"),
    QuickToolItem(DrawTool.AREA_SELECT, "Área", Icons.Filled.SelectAll, PhotonEmerald, "fab_tool_area"),
    QuickToolItem(DrawTool.PAN, "Mover", Icons.Filled.PanTool, PhotonAmber, "fab_tool_pan"),
    QuickToolItem(DrawTool.CURVE, "Curva", Icons.Filled.Gesture, PhotonFuchsia, "fab_tool_curve"),
    QuickToolItem(DrawTool.LINE, "Línea", Icons.Filled.HorizontalRule, PhotonEmerald, "fab_tool_line"),
    QuickToolItem(DrawTool.FREEHAND, "Trazo", Icons.Filled.Draw, PhotonGold, "fab_tool_freehand"),
    QuickToolItem(DrawTool.RECT, "Cuadro", Icons.Filled.CropSquare, PhotonCyan, "fab_tool_rect"),
    QuickToolItem(DrawTool.FILL, "Relleno", Icons.Filled.FormatColorFill, PhotonOrange, "fab_tool_fill"),
    QuickToolItem(DrawTool.EYEDROPPER, "Gotero", Icons.Filled.Colorize, PhotonPink, "fab_tool_eyedropper"),
    QuickToolItem(DrawTool.CONTOUR, "Contorno", Icons.Filled.BorderOuter, PhotonPink, "fab_tool_contour"),
)

/**
 * Draggable Floating Quick-Tools Button that snaps & morphs into a Left Vertical
 * or Top Horizontal Nav Bar when dragged to a screen edge (or toggled via 1-tap Dock).
 */
@Composable
fun BoxScope.FloatingToolDock(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    if (state.aligningOverlay != null) return

    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    val viewportW = if (state.viewportWidth > 0f) state.viewportWidth else with(density) { 390.dp.toPx() }
    val viewportH = if (state.viewportHeight > 0f) state.viewportHeight else with(density) { 800.dp.toPx() }

    val fabSizePx = with(density) { 54.dp.toPx() }
    val edgeMarginPx = with(density) { 12.dp.toPx() }
    val topSafePx = with(density) { 114.dp.toPx() }
    val rightSafePx = with(density) { 74.dp.toPx() }
    val bottomSafePx = with(density) { 148.dp.toPx() }
    val leftSnapThresholdPx = with(density) { 42.dp.toPx() }
    val topSnapThresholdPx = with(density) { 136.dp.toPx() }

    var mode by remember { mutableStateOf(FloatingDockMode.FLOATING) }
    var menuOpen by remember { mutableStateOf(false) }
    var offsetX by remember { mutableFloatStateOf(edgeMarginPx) }
    var offsetY by remember { mutableFloatStateOf(with(density) { 210.dp.toPx() }) }
    var snapPreview by remember { mutableStateOf<FloatingDockMode?>(null) }

    val maxX = (viewportW - rightSafePx - fabSizePx).coerceAtLeast(edgeMarginPx)
    val maxY = (viewportH - bottomSafePx - fabSizePx).coerceAtLeast(topSafePx)
    val clampedX = offsetX.coerceIn(edgeMarginPx, maxX)
    val clampedY = offsetY.coerceIn(topSafePx, maxY)

    // Subtle visual snap-zone indicator while dragging the floating button near an edge
    AnimatedVisibility(
        visible = snapPreview == FloatingDockMode.DOCKED_LEFT,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .align(Alignment.CenterStart)
            .padding(start = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(280.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(PhotonCyan.copy(alpha = 0.16f))
                .border(1.5.dp, PhotonCyan.copy(alpha = 0.78f), RoundedCornerShape(14.dp)),
        )
    }

    AnimatedVisibility(
        visible = snapPreview == FloatingDockMode.DOCKED_TOP,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .align(Alignment.TopCenter)
            .statusBarsPadding()
            .padding(top = 98.dp, start = 16.dp, end = 72.dp),
    ) {
        Box(
            modifier = Modifier
                .width(280.dp)
                .height(50.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(PhotonCyan.copy(alpha = 0.16f))
                .border(1.5.dp, PhotonCyan.copy(alpha = 0.78f), RoundedCornerShape(14.dp)),
        )
    }

    when (mode) {
        FloatingDockMode.FLOATING -> {
            val (activeIcon, activeTint) = toolIconFor(state.tool)
            val openLeftSide = clampedX < viewportW * 0.45f

            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) },
            ) {
                Column(
                    horizontalAlignment = if (openLeftSide) Alignment.Start else Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Main Draggable Floating Quick-Tools Button
                    Surface(
                        modifier = Modifier
                            .size(54.dp)
                            .testTag("floating_tool_fab")
                            .pointerInput(viewportW, viewportH) {
                                detectDragGestures(
                                    onDragStart = {
                                        menuOpen = false
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        offsetX = (offsetX + dragAmount.x).coerceIn(0f, maxX)
                                        offsetY = (offsetY + dragAmount.y).coerceIn(topSafePx - 36f, maxY)
                                        snapPreview = when {
                                            offsetX <= leftSnapThresholdPx -> FloatingDockMode.DOCKED_LEFT
                                            offsetY <= topSnapThresholdPx -> FloatingDockMode.DOCKED_TOP
                                            else -> null
                                        }
                                    },
                                    onDragEnd = {
                                        val target = snapPreview
                                        snapPreview = null
                                        if (target != null) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            mode = target
                                            menuOpen = false
                                        }
                                    },
                                    onDragCancel = {
                                        snapPreview = null
                                    },
                                )
                            }
                            .clip(CircleShape)
                            .clickable { menuOpen = !menuOpen },
                        shape = CircleShape,
                        color = StudioSurfaceElevated.copy(alpha = 0.96f),
                        border = BorderStroke(
                            width = 1.6.dp,
                            color = if (menuOpen) PhotonCyan else activeTint.copy(alpha = 0.85f),
                        ),
                        shadowElevation = 14.dp,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            AnimatedContent(
                                targetState = menuOpen,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "fab_icon_swap",
                            ) { isOpen ->
                                if (isOpen) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Cerrar menú rápido",
                                        tint = PhotonCyan,
                                        modifier = Modifier.size(22.dp),
                                    )
                                } else {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        PhotonDrawToolIcon(
                                            tool = state.tool,
                                            contentDescription = "Herramientas rápidas",
                                            size = 24.dp,
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            repeat(3) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(2.5.dp)
                                                        .clip(CircleShape)
                                                        .background(StudioOnSurfaceMuted.copy(alpha = 0.65f)),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Expandable Quick-Tools Floating Popover
                    AnimatedVisibility(
                        visible = menuOpen,
                        enter = scaleIn(
                            initialScale = 0.85f,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        ) + fadeIn(),
                        exit = scaleOut(targetScale = 0.88f) + fadeOut(),
                    ) {
                        val popShape = RoundedCornerShape(14.dp)
                        Surface(
                            shape = popShape,
                            color = Color.Transparent,
                            shadowElevation = 16.dp,
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(214.dp)
                                    .clip(popShape)
                                    .background(CadPanelBrush)
                                    .border(1.dp, StudioBorderAccent, popShape)
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = tr("ACCESO RÁPIDO"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PhotonCyan,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        DockModeTinyButton(
                                            label = tr("Izq"),
                                            icon = Icons.Filled.Dock,
                                            testTag = "btn_dock_left",
                                            onClick = {
                                                menuOpen = false
                                                mode = FloatingDockMode.DOCKED_LEFT
                                            },
                                        )
                                        DockModeTinyButton(
                                            label = tr("Arr"),
                                            icon = Icons.Filled.Dock,
                                            testTag = "btn_dock_top",
                                            onClick = {
                                                menuOpen = false
                                                mode = FloatingDockMode.DOCKED_TOP
                                            },
                                        )
                                    }
                                }

                                // 3x3 compact quick-tool grid
                                for (rowItems in FLOATING_QUICK_TOOLS.chunked(3)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        for (item in rowItems) {
                                            val selected = state.tool == item.tool
                                            FloatingGridToolTile(
                                                item = item,
                                                selected = selected,
                                                modifier = Modifier.weight(1f),
                                                onClick = {
                                                    viewModel.setTool(item.tool)
                                                    menuOpen = false
                                                },
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = StudioBorderSubtle)

                                // 1-tap Limpiar Dentado & Choques 8S shortcuts
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    val cleanShape = RoundedCornerShape(9.dp)
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("fab_clean_dejag")
                                            .clip(cleanShape)
                                            .background(PhotonCyan.copy(alpha = 0.14f))
                                            .border(1.dp, PhotonCyan.copy(alpha = 0.75f), cleanShape)
                                            .clickable {
                                                viewModel.openEdgeCleanupDialog(EdgeCleanupMode.DEJAG)
                                                menuOpen = false
                                            }
                                            .padding(horizontal = 6.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoFixHigh,
                                            contentDescription = null,
                                            tint = PhotonCyan,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = tr("Refinar Bordes"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StudioOnSurface,
                                            maxLines = 1,
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("fab_clash_8s")
                                            .clip(cleanShape)
                                            .background(PhotonFuchsia.copy(alpha = 0.14f))
                                            .border(1.dp, PhotonFuchsia.copy(alpha = 0.75f), cleanShape)
                                            .clickable {
                                                viewModel.openEdgeCleanupDialog(EdgeCleanupMode.CLASH)
                                                menuOpen = false
                                            }
                                            .padding(horizontal = 6.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoFixHigh,
                                            contentDescription = null,
                                            tint = PhotonFuchsia,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = tr("Colisiones 8S"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StudioOnSurface,
                                            maxLines = 1,
                                        )
                                    }
                                }

                                // 1-tap Vectorizar (CorelDRAW PowerTRACE) shortcut
                                val vecShape = RoundedCornerShape(9.dp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("fab_vectorize")
                                        .clip(vecShape)
                                        .background(PhotonCyan.copy(alpha = 0.14f))
                                        .border(1.dp, PhotonCyan.copy(alpha = 0.75f), vecShape)
                                        .clickable {
                                            viewModel.setShowVectorizeSourcePicker(true)
                                            menuOpen = false
                                        }
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    PhotonActionIcon(
                                        kind = PhotonActionIconKind.VECTORIZE,
                                        size = 17.dp,
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = tr("Trazado Vectorial"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = StudioOnSurface,
                                    )
                                }

                                // 1-tap Select Entire Canvas Area shortcut
                                val fullShape = RoundedCornerShape(9.dp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("fab_select_full_area")
                                        .clip(fullShape)
                                        .background(PhotonEmerald.copy(alpha = 0.14f))
                                        .border(1.dp, PhotonEmerald.copy(alpha = 0.7f), fullShape)
                                        .clickable {
                                            viewModel.selectEntireCanvasArea()
                                            menuOpen = false
                                        }
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    PhotonActionIcon(
                                        kind = PhotonActionIconKind.FULL_AREA,
                                        size = 17.dp,
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = tr("Seleccionar área entera"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = StudioOnSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingDockMode.DOCKED_LEFT -> {
            val navShape = RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp)
            var dragAccumX = remember { 0f }
            var dragAccumY = remember { 0f }

            Surface(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(top = 60.dp, bottom = 100.dp)
                    .testTag("docked_left_tool_nav"),
                shape = navShape,
                color = Color.Transparent,
                shadowElevation = 14.dp,
            ) {
                Column(
                    modifier = Modifier
                        .width(54.dp)
                        .heightIn(max = 460.dp)
                        .clip(navShape)
                        .background(CadPanelBrush)
                        .border(1.dp, StudioBorderAccent.copy(alpha = 0.85f), navShape)
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Drag / Tap handle to undock back into floating button
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("btn_undock_left_nav")
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = {
                                        dragAccumX = 0f
                                        dragAccumY = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragAccumX += dragAmount.x
                                        dragAccumY += dragAmount.y
                                        if (dragAccumX > with(density) { 28.dp.toPx() }) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            offsetX = with(density) { 64.dp.toPx() }
                                            offsetY = (viewportH * 0.32f + dragAccumY).coerceIn(topSafePx, maxY)
                                            mode = FloatingDockMode.FLOATING
                                        }
                                    },
                                )
                            }
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                offsetX = with(density) { 24.dp.toPx() }
                                mode = FloatingDockMode.FLOATING
                            }
                            .padding(vertical = 4.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Filled.OpenInFull,
                                contentDescription = "Desacoplar barra flotante",
                                tint = PhotonCyan,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "FLOT",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioOnSurfaceMuted,
                            )
                        }
                    }

                    HorizontalDivider(color = StudioBorderSubtle, modifier = Modifier.padding(horizontal = 6.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        for (item in FLOATING_QUICK_TOOLS) {
                            DockedNavToolButton(
                                item = item,
                                selected = state.tool == item.tool,
                                onClick = { viewModel.setTool(item.tool) },
                            )
                        }
                        // Quick Full Area Selection icon at bottom of left nav bar
                        val fullShape = RoundedCornerShape(9.dp)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("docked_left_full_area")
                                .clip(fullShape)
                                .background(
                                    if (state.areaSelection != null) PhotonEmerald.copy(alpha = 0.2f)
                                    else Color.Transparent
                                )
                                .clickable { viewModel.selectEntireCanvasArea() }
                                .padding(6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            PhotonActionIcon(
                                kind = PhotonActionIconKind.FULL_AREA,
                                contentDescription = "Seleccionar área entera",
                                size = 20.dp,
                            )
                        }
                    }
                }
            }
        }

        FloatingDockMode.DOCKED_TOP -> {
            val navShape = RoundedCornerShape(14.dp)
            var dragAccumY = remember { 0f }

            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(top = 96.dp, start = 8.dp, end = 66.dp)
                    .testTag("docked_top_tool_nav"),
                shape = navShape,
                color = Color.Transparent,
                shadowElevation = 14.dp,
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .clip(navShape)
                        .background(CadPanelBrush)
                        .border(1.dp, StudioBorderAccent.copy(alpha = 0.85f), navShape)
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Drag / Tap handle to undock
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("btn_undock_top_nav")
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { dragAccumY = 0f },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragAccumY += dragAmount.y
                                        if (dragAccumY > with(density) { 28.dp.toPx() }) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            offsetY = with(density) { 170.dp.toPx() }
                                            mode = FloatingDockMode.FLOATING
                                        }
                                    },
                                )
                            }
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                offsetY = with(density) { 170.dp.toPx() }
                                mode = FloatingDockMode.FLOATING
                            }
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DragIndicator,
                            contentDescription = "Desacoplar a botón flotante",
                            tint = PhotonCyan,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        for (item in FLOATING_QUICK_TOOLS) {
                            DockedNavToolButton(
                                item = item,
                                selected = state.tool == item.tool,
                                onClick = { viewModel.setTool(item.tool) },
                            )
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("docked_top_full_area")
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { viewModel.selectEntireCanvasArea() }
                                .padding(6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            PhotonActionIcon(
                                kind = PhotonActionIconKind.FULL_AREA,
                                contentDescription = "Seleccionar área entera",
                                size = 20.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockModeTinyButton(
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(7.dp)
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(shape)
            .background(StudioBackground)
            .border(1.dp, StudioBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = "Fijar barra $label",
            tint = PhotonCyan,
            modifier = Modifier.size(12.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = StudioOnSurfaceMuted,
        )
    }
}

@Composable
private fun FloatingGridToolTile(
    item: QuickToolItem,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(5.dp)
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(item.tag)
            .clip(shape)
            .background(if (selected) PhotonCyanContainer else StudioBackground)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) PhotonCyan else StudioBorderSubtle,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        PhotonDrawToolIcon(
            tool = item.tool,
            contentDescription = item.shortLabel,
            size = 20.dp,
        )
        Text(
            text = tr(item.shortLabel),
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) StudioOnSurface else StudioOnSurfaceMuted,
            maxLines = 1,
        )
    }
}

@Composable
private fun DockedNavToolButton(
    item: QuickToolItem,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("${item.tag}_docked")
            .clip(shape)
            .background(if (selected) PhotonCyanContainer else Color.Transparent)
            .then(
                if (selected) Modifier.border(1.2.dp, PhotonCyan, shape) else Modifier
            )
            .clickable(onClick = onClick)
            .padding(6.dp),
        contentAlignment = Alignment.Center,
    ) {
        PhotonDrawToolIcon(
            tool = item.tool,
            contentDescription = item.shortLabel,
            size = 21.dp,
        )
    }
}
