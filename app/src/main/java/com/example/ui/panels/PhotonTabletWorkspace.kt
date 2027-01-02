package com.example.ui.panels

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.DrawTool
import com.example.engine.EdgeCleanupMode
import com.example.engine.MirrorMode
import com.example.engine.PaletteMode
import com.example.engine.PhotonColor
import com.example.engine.PhotonPalette
import com.example.engine.RectExtendMode
import com.example.engine.RectObj
import com.example.i18n.tr
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.canvas.LoupeOverlay
import com.example.ui.canvas.StudioCanvas
import com.example.ui.theme.CadPanelBrush
import com.example.ui.theme.PhotonActionIcon
import com.example.ui.theme.PhotonActionIconKind
import com.example.ui.theme.PhotonAmber
import com.example.ui.theme.PhotonAmberContainer
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonCyanContainer
import com.example.ui.theme.PhotonDrawToolIcon
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.PhotonFuchsia
import com.example.ui.theme.PhotonLedGreen
import com.example.ui.theme.PhotonMagentaContainer
import com.example.ui.theme.PhotonRose
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceMuted
import com.example.ui.theme.StudioOnSurfaceSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val TABLET_LEFT_TOOLS = listOf(
    DrawTool.AREA_SELECT to "Sel. Área",
    DrawTool.SELECT to "Seleccionar",
    DrawTool.LINE to "Línea",
    DrawTool.RECT to "Rectángulo",
    DrawTool.ELLIPSE to "Elipse",
    DrawTool.TRIANGLE to "Triángulo",
    DrawTool.CURVE to "Curva",
    DrawTool.FREEHAND to "Lápiz",
    DrawTool.PAN to "Mover Vista",
    DrawTool.FILL to "Relleno Área",
    DrawTool.FILL_COLOR to "Relleno Color",
    DrawTool.EYEDROPPER to "Gotero",
)

private val TABLET_STROKE_PRESETS = listOf(1, 2, 4, 8, 18)

/**
 * Adaptive Tablet Workstation modeled directly on the classic desktop Santoni Photon SM8-832 CAD UI:
 * - Double-row classic silver CAD top toolbar (File, Undo/Redo, Zoom, Mirror, Patterns, Protect + Properties row)
 * - Fixed left vertical tool rail with custom multi-color Photon CAD icons
 * - Unobstructed central white drafting Canvas
 * - Fixed right 2-column classic Photon color palette with overlapping Primary/Secondary box
 * - Classic bottom status bar with (1) Capa Base / (2) Objetos tabs, zoom, coordinates, ↔W ↕H arrows & green LED
 */
@Composable
fun PhotonTabletWorkspace(
    state: StudioUiState,
    viewModel: StudioViewModel,
    onOpenBmpClick: () -> Unit,
    onImportOverlayClick: () -> Unit,
    onConvertClick: () -> Unit,
    onSaveBmpClick: () -> Unit,
    onGalleryClick: () -> Unit = {},
) {
    var showLayersPopover by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground)
            .testTag("photon_tablet_workspace"),
    ) {
        // 1. Classic Photon Double-Row Top CAD Toolbar
        PhotonTabletTopBars(
            state = state,
            viewModel = viewModel,
            onOpenBmpClick = onOpenBmpClick,
            onImportOverlayClick = onImportOverlayClick,
            onConvertClick = onConvertClick,
            onSaveBmpClick = onSaveBmpClick,
            onGalleryClick = onGalleryClick,
        )

        // 2. Main 3-Pane Workstation Row: Left Tool Rail | White Canvas Viewport | Right 2-Col Palette
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            PhotonTabletLeftToolRail(
                state = state,
                viewModel = viewModel,
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(StudioBackground),
            ) {
                StudioCanvas(
                    state = state,
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize(),
                )

                // Contextual inline quick bars anchored neatly at bottom of canvas pane
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (state.aligningOverlay == null) {
                        if (state.areaSelection != null || state.tool == DrawTool.AREA_SELECT || state.pickingAreaBgColor || state.pickingDoubleMirrorColor) {
                            InlineAreaSelectionBar(state = state, viewModel = viewModel)
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        if (state.selectedObjects.isNotEmpty() && state.areaTargetMode != com.example.studio.AreaTargetMode.ASK_USER) {
                            InlineSelectionQuickBar(state = state, viewModel = viewModel)
                        }
                    }
                }

                // Precision Overlay Alignment Panel
                OverlayAlignmentPanel(state = state, viewModel = viewModel)

                // Compact Floating Layers Popover toggled from "(2) Objetos" bottom status tab
                androidx.compose.animation.AnimatedVisibility(
                    visible = showLayersPopover,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp),
                ) {
                    PhotonTabletLayersPopover(
                        state = state,
                        viewModel = viewModel,
                        onClose = { showLayersPopover = false },
                    )
                }

                // Corner Confirm Button + Curve Join Confirmation HUD
                ShapeConfirmOverlay(
                    state = state,
                    viewModel = viewModel,
                    topPadding = 12.dp,
                    endPadding = 12.dp,
                    applyStatusBarPadding = false,
                )

                // Precision Loupe, Toast, and Busy Indicator inside canvas viewport
                LoupeOverlay(state = state, palette = viewModel.palette)
                FillConfirmOverlay(state = state, viewModel = viewModel)
                StudioToastOverlay(message = state.toastMessage, topDrawerOpen = false)
                BusyOverlay(isBusy = state.isBusy)
            }

            PhotonTabletRightPaletteDock(
                state = state,
                viewModel = viewModel,
            )
        }

        // 3. Classic Photon Bottom Status Bar
        PhotonTabletStatusBar(
            state = state,
            viewModel = viewModel,
            layersOpen = showLayersPopover,
            onToggleLayers = { showLayersPopover = !showLayersPopover },
        )
    }
}

@Composable
private fun PhotonTabletTopBars(
    state: StudioUiState,
    viewModel: StudioViewModel,
    onOpenBmpClick: () -> Unit,
    onImportOverlayClick: () -> Unit,
    onConvertClick: () -> Unit,
    onSaveBmpClick: () -> Unit,
    onGalleryClick: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CadPanelBrush)
            .statusBarsPadding(),
    ) {
        // Row 1: Primary Desktop CAD Action Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            // Photon Brand Emblem + File Title (tocar abre pantalla de plantillas SDI/DIS/PAT)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { viewModel.setShowHomeScreen(true) }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .testTag("btn_tablet_open_home"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_photon_logo),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .border(1.dp, StudioBorder, RoundedCornerShape(3.dp)),
                )
                Text(
                    text = "Photon",
                    style = MaterialTheme.typography.titleMedium,
                    color = StudioOnSurface,
                )
            }

            CadToolbarSeparator()

            // File Operations (New, Open BMP, Import Overlay, Save BMP)
            CadIconToolButton(
                kind = PhotonActionIconKind.NEW_CANVAS,
                contentDescription = stringResource(R.string.action_new_canvas),
                testTag = "btn_new_canvas",
                onClick = { viewModel.setShowNewDialog(true) },
            )
            CadIconToolButton(
                kind = PhotonActionIconKind.OPEN_BMP,
                contentDescription = stringResource(R.string.action_open_bmp),
                testTag = "btn_open_bmp",
                onClick = onOpenBmpClick,
            )
            CadIconToolButton(
                kind = PhotonActionIconKind.IMPORT_OVERLAY,
                contentDescription = "Importar encima",
                testTag = "btn_import_overlay",
                onClick = onImportOverlayClick,
            )
            CadIconToolButton(
                kind = PhotonActionIconKind.SAVE_BMP,
                contentDescription = stringResource(R.string.action_save_bmp),
                testTag = "btn_save_bmp",
                onClick = onSaveBmpClick,
            )
            CadSmallToggleChip(
                label = tr("Limpiar Dentado"),
                selected = state.edgeCleanupUi?.mode == EdgeCleanupMode.DEJAG,
                testTag = "btn_tablet_dejag",
                onClick = { viewModel.openEdgeCleanupDialog(EdgeCleanupMode.DEJAG) },
            )
            CadSmallToggleChip(
                label = tr("Choques 8S"),
                selected = state.edgeCleanupUi?.mode == EdgeCleanupMode.CLASH,
                testTag = "btn_tablet_clash_8s",
                onClick = { viewModel.openEdgeCleanupDialog(EdgeCleanupMode.CLASH) },
            )
            CadSmallToggleChip(
                label = tr("Vectorizar"),
                selected = state.vectorizeUi != null,
                testTag = "btn_tablet_vectorize",
                onClick = { viewModel.setShowVectorizeSourcePicker(true) },
            )
            CadSmallToggleChip(
                label = tr("Quitar pas/ag"),
                selected = state.removeKnitUi != null,
                testTag = "btn_tablet_remove_knit",
                onClick = { viewModel.openRemoveCoursesNeedlesDialog() },
            )
            CadSmallToggleChip(
                label = tr("Doble espejo"),
                selected = state.pickingDoubleMirrorColor,
                testTag = "btn_tablet_double_mirror",
                onClick = { viewModel.startDoubleMirrorColorPick() },
            )
            CadSmallToggleChip(
                label = tr("Galería"),
                selected = false,
                testTag = "btn_gallery",
                onClick = onGalleryClick,
            )
            CadSmallToggleChip(
                label = if (state.checkingUpdates) tr("Buscando…") else tr("Actualizar"),
                selected = state.updateUi != null,
                testTag = "btn_tablet_check_updates",
                onClick = { viewModel.checkForGitHubUpdates(manual = true) },
            )
            CadSmallToggleChip(
                label = "${state.effectiveLanguage.flag} ${state.effectiveLanguage.code.uppercase()}",
                selected = state.showLanguageDialog,
                testTag = "btn_tablet_language",
                onClick = { viewModel.setShowLanguageDialog(true) },
            )

            CadToolbarSeparator()

            // Undo / Redo
            CadIconToolButton(
                kind = PhotonActionIconKind.UNDO,
                contentDescription = stringResource(R.string.action_undo),
                enabled = state.canUndo,
                testTag = "btn_undo",
                onClick = { viewModel.undo() },
            )
            CadIconToolButton(
                kind = PhotonActionIconKind.REDO,
                contentDescription = stringResource(R.string.action_redo),
                enabled = state.canRedo,
                testTag = "btn_redo",
                onClick = { viewModel.redo() },
            )

            CadToolbarSeparator()

            // Zoom, Loupe, Guides
            CadIconToolButton(
                kind = PhotonActionIconKind.ZOOM_OUT,
                contentDescription = stringResource(R.string.action_zoom_out),
                testTag = "btn_zoom_out",
                onClick = { viewModel.zoomBy(1f / 1.35f) },
            )
            CadIconToolButton(
                kind = PhotonActionIconKind.ZOOM_FIT,
                contentDescription = stringResource(R.string.action_zoom_fit),
                testTag = "btn_zoom_fit",
                onClick = { viewModel.fitToScreen() },
            )
            CadIconToolButton(
                kind = PhotonActionIconKind.ZOOM_IN,
                contentDescription = stringResource(R.string.action_zoom_in),
                testTag = "btn_zoom_in",
                onClick = { viewModel.zoomBy(1.35f) },
            )
            CadIconToolButton(
                kind = PhotonActionIconKind.LOUPE,
                contentDescription = stringResource(R.string.action_loupe),
                selected = state.loupeEnabled,
                testTag = "btn_toggle_loupe",
                onClick = { viewModel.toggleLoupe() },
            )
            CadIconToolButton(
                kind = PhotonActionIconKind.GUIDES_GRID,
                contentDescription = stringResource(R.string.action_guides),
                selected = state.showGuides,
                testTag = "btn_toggle_guides",
                onClick = { viewModel.toggleGuides() },
            )

            CadToolbarSeparator()

            // Area / Transform / Symmetry Shortcuts
            CadIconToolButton(
                kind = PhotonActionIconKind.FULL_AREA,
                contentDescription = "Seleccionar área entera",
                selected = state.areaSelection != null,
                testTag = "btn_tablet_full_area",
                onClick = { viewModel.selectEntireCanvasArea() },
            )
            val nextMirror = when (state.mirrorMode) {
                MirrorMode.NONE -> MirrorMode.FACE
                MirrorMode.FACE -> MirrorMode.CYLINDER
                MirrorMode.CYLINDER -> MirrorMode.NONE
            }
            val mirrorTagText = when (state.mirrorMode) {
                MirrorMode.NONE -> "Espejo"
                MirrorMode.FACE -> "360|360"
                MirrorMode.CYLINDER -> "720|720"
            }
            CadTextActionButton(
                kind = PhotonActionIconKind.MIRROR_H,
                label = mirrorTagText,
                selected = state.mirrorMode != MirrorMode.NONE,
                testTag = "btn_mirror_mode",
                onClick = { viewModel.setMirrorMode(nextMirror) },
            )

            CadToolbarSeparator()

            // Patterns Library + Protect All Active
            CadTextActionButton(
                kind = PhotonActionIconKind.PATTERNS,
                label = state.activePattern?.name ?: "Patterns",
                selected = state.activePattern != null,
                testTag = "btn_open_patterns",
                onClick = { viewModel.setShowPatternLibrary(true) },
            )
            CadTextActionButton(
                kind = PhotonActionIconKind.PROTECT_SHIELD,
                label = if (state.protectedColors.isNotEmpty()) tr("Protegidos (${state.protectedColors.size})") else tr("Proteger"),
                selected = state.protectedColors.isNotEmpty(),
                accent = PhotonAmber,
                testTag = "btn_protect_all_active",
                onClick = { viewModel.protectAllActiveColors() },
            )
        }

        HorizontalDivider(color = StudioBorderSubtle)

        // Row 2: Classic Photon Context / Properties Bar (Palette cfg, Stroke px, Fill, Snap, Rect Extend, Active Pattern)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioSurface)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Classic "0.cfg" style Palette Mode Switcher (TOP2 / EVO)
            val isTop2 = state.paletteMode == PaletteMode.TOP2
            CadDropdownChip(
                label = if (isTop2) "TOP2.cfg (21)" else "EVO.cfg (57)",
                testTag = "btn_tablet_palette_mode",
                onClick = {
                    viewModel.setPaletteMode(if (isTop2) PaletteMode.EVO else PaletteMode.TOP2)
                },
            )

            CadToolbarSeparator()

            // Stroke Width Presets (matching the numeric brush-size dropdown in Photon)
            Text(
                text = "Grosor:",
                style = MaterialTheme.typography.labelSmall,
                color = StudioOnSurfaceMuted,
            )
            for (preset in TABLET_STROKE_PRESETS) {
                val active = state.strokeWidth == preset
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (active) PhotonCyanContainer else StudioBackground)
                        .border(1.dp, if (active) PhotonCyan else StudioBorder, RoundedCornerShape(3.dp))
                        .clickable { viewModel.setStrokeWidth(preset) }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "$preset",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) PhotonCyan else StudioOnSurface,
                    )
                }
            }

            CadToolbarSeparator()

            // Fill & Snap toggles
            CadSmallToggleChip(
                label = if (state.filled) "Relleno: Sí" else "Borde",
                selected = state.filled,
                testTag = "btn_toggle_filled",
                onClick = { viewModel.setFilled(!state.filled) },
            )
            CadSmallToggleChip(
                label = "Snap 15°",
                selected = state.snapAngle,
                testTag = "btn_toggle_snap",
                onClick = { viewModel.setSnapAngle(!state.snapAngle) },
            )

            // Rectangle Extend Controls directly accessible when Rect tool/object active
            if (state.tool == DrawTool.RECT || state.selectedObject is RectObj) {
                CadToolbarSeparator()
                CadTextActionButton(
                    kind = PhotonActionIconKind.EXTEND_HEIGHT,
                    label = "Alto",
                    selected = false,
                    testTag = "btn_rect_full_height",
                    onClick = { viewModel.extendSelectedOrNewRect(RectExtendMode.FULL_HEIGHT) },
                )
                CadTextActionButton(
                    kind = PhotonActionIconKind.EXTEND_WIDTH,
                    label = "Ancho",
                    selected = false,
                    testTag = "btn_rect_full_width",
                    onClick = { viewModel.extendSelectedOrNewRect(RectExtendMode.FULL_WIDTH) },
                )
                CadTextActionButton(
                    kind = PhotonActionIconKind.EXTEND_BOTH,
                    label = "Ambos",
                    selected = false,
                    testTag = "btn_rect_full_both",
                    onClick = { viewModel.extendSelectedOrNewRect(RectExtendMode.BOTH) },
                )
            }

            // Active Pattern Quick Bar
            val activePat = state.activePattern
            if (activePat != null) {
                CadToolbarSeparator()
                Text(
                    text = "Pat: ${activePat.name}",
                    style = MaterialTheme.typography.labelSmall,
                    color = PhotonCyan,
                )
                CadSmallToggleChip(
                    label = "Quitar Pat",
                    selected = false,
                    accent = PhotonRose,
                    testTag = "btn_clear_active_pattern",
                    onClick = { viewModel.clearActivePattern() },
                )
            }

            // Active Protected Colors Quick Unlock
            if (state.protectedColors.isNotEmpty()) {
                CadToolbarSeparator()
                CadSmallToggleChip(
                    label = tr("Desproteger todos (${state.protectedColors.size})"),
                    selected = true,
                    accent = PhotonAmber,
                    testTag = "btn_clear_protected",
                    onClick = { viewModel.clearProtectedColors() },
                )
            }
        }

        HorizontalDivider(color = StudioBorder)
    }
}

@Composable
private fun PhotonTabletLeftToolRail(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    Row(modifier = Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .width(54.dp)
                .fillMaxHeight()
                .background(CadPanelBrush)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 4.dp, horizontal = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            for ((tool, label) in TABLET_LEFT_TOOLS) {
                val selected = state.tool == tool
                val shape = RoundedCornerShape(3.dp)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("tablet_tool_${tool.name.lowercase()}")
                        .clip(shape)
                        .background(if (selected) PhotonCyanContainer else Color.Transparent)
                        .then(
                            if (selected) Modifier.border(1.dp, PhotonCyan, shape)
                            else Modifier
                        )
                        .clickable { viewModel.setTool(tool) }
                        .padding(8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    PhotonDrawToolIcon(
                        tool = tool,
                        contentDescription = label,
                        size = 22.dp,
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(StudioBorder),
        )
    }
}

@Composable
private fun PhotonTabletRightPaletteDock(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    val paletteList = if (state.paletteMode == PaletteMode.TOP2) {
        PhotonPalette.TOP2_COLORS
    } else {
        PhotonPalette.ALL_COLORS
    }
    val primaryColor = PhotonPalette.colorForIndex(
        if (state.activePattern != null && !state.activePattern.isMultiColor && state.activePatternColorSlot == 2) {
            state.patternColor2Idx
        } else {
            state.colorIdx
        }
    )
    val secondaryColor = PhotonPalette.colorForIndex(state.patternColor2Idx)

    Row(modifier = Modifier.fillMaxHeight()) {
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(StudioBorder),
        )
        Column(
            modifier = Modifier
                .width(108.dp)
                .fillMaxHeight()
                .background(CadPanelBrush)
                .padding(horizontal = 4.dp, vertical = 6.dp)
                .testTag("tablet_right_palette_dock"),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Iconic Photon Overlapping Primary/Secondary Color Box (exact top-right look from screenshot!)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(56.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(StudioSurfaceElevated)
                    .border(1.dp, StudioBorder, RoundedCornerShape(3.dp))
                    .clickable { viewModel.swapPatternColors() }
                    .padding(6.dp),
            ) {
                // Secondary / Color 2 box (back bottom-right)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(24.dp)
                        .background(secondaryColor.composeColor)
                        .border(1.dp, StudioOnSurface),
                )
                // Primary color box (front top-left)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .size(26.dp)
                        .background(primaryColor.composeColor)
                        .border(1.5.dp, StudioOnSurface),
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Classic "> [idx]" readout right below the dual-color box (matching screenshot's "> (1)")
            Text(
                text = "▸ (${primaryColor.idx})",
                style = MaterialTheme.typography.labelMedium,
                color = StudioOnSurface,
            )

            Spacer(modifier = Modifier.height(5.dp))
            HorizontalDivider(color = StudioBorderSubtle)
            Spacer(modifier = Modifier.height(5.dp))

            // Classic Photon 2-Column Scrollable Square Swatch Grid
            val pairedRows = remember(paletteList) { paletteList.chunked(2) }
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(pairedRows, key = { row -> row.first().idx }) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        for (c in pair) {
                            TabletPaletteSwatch(
                                color = c,
                                isPrimary = c.idx == primaryColor.idx,
                                isProtected = c.idx in state.protectedColors,
                                onSingleTap = { viewModel.setActiveColor(c.idx, applyToSelected = true) },
                                onSecondaryAction = { viewModel.openColorOptions(c.idx) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun TabletPaletteSwatch(
    color: PhotonColor,
    isPrimary: Boolean,
    isProtected: Boolean,
    onSingleTap: () -> Unit,
    onSecondaryAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val latestSingle by rememberUpdatedState(onSingleTap)
    val latestSecondary by rememberUpdatedState(onSecondaryAction)
    var lastTapMs by remember { mutableLongStateOf(0L) }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(34.dp)
            .testTag("swatch_${color.idx}")
            .background(color.composeColor)
            .border(
                width = if (isPrimary) 2.5.dp else if (isProtected) 2.dp else 1.dp,
                color = when {
                    isPrimary -> PhotonCyan
                    isProtected -> PhotonAmber
                    else -> StudioOnSurface.copy(alpha = 0.7f)
                },
            )
            .pointerInput(color.idx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (currentEvent.buttons.isSecondaryPressed) {
                        down.consume()
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        latestSecondary()
                        waitForUpOrCancellation()
                        return@awaitEachGesture
                    }
                    var firedHold = false
                    val job = scope.launch {
                        delay(1200L)
                        firedHold = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        latestSecondary()
                    }
                    val up = waitForUpOrCancellation()
                    job.cancel()
                    if (up != null && !firedHold) {
                        val now = System.currentTimeMillis()
                        if (now - lastTapMs <= 340L) {
                            lastTapMs = 0L
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            latestSecondary()
                        } else {
                            lastTapMs = now
                            latestSingle()
                        }
                    }
                }
            },
    ) {
        if (isProtected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(1.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Protegido",
                    tint = PhotonAmber,
                    modifier = Modifier.size(9.dp),
                )
            }
        }
        Text(
            text = "${color.idx}",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .background(Color.Black.copy(alpha = 0.6f))
                .padding(horizontal = 2.dp),
        )
    }
}

@Composable
private fun PhotonTabletStatusBar(
    state: StudioUiState,
    viewModel: StudioViewModel,
    layersOpen: Boolean,
    onToggleLayers: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CadPanelBrush)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(color = StudioBorder)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Left: Classic Photon Plane Switcher Tabs ("(1) Capa Base" / "(2) Objetos")
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = StudioBackground,
                    border = BorderStroke(1.dp, StudioBorder),
                ) {
                    Text(
                        text = "(1) Capa Base BMP",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioOnSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    )
                }
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("btn_tablet_layers_tab")
                        .clip(RoundedCornerShape(3.dp))
                        .clickable(onClick = onToggleLayers),
                    shape = RoundedCornerShape(3.dp),
                    color = if (layersOpen) PhotonCyanContainer else StudioSurfaceElevated,
                    border = BorderStroke(1.dp, if (layersOpen) PhotonCyan else StudioBorder),
                ) {
                    Text(
                        text = "(2) Objetos (${state.objects.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (layersOpen) PhotonCyan else StudioOnSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    )
                }
                val measure = state.measureText
                val agLabel = tr("ag")
                val pasLabel = tr("pas")
                val persistentMeasure = state.persistentNeedlesCourses?.let { (ag, pas) ->
                    val base = "↔$ag $agLabel × ↕$pas $pasLabel"
                    val extra = state.persistentLineExtra
                    if (extra != null) "$base · $extra" else base
                }
                val effMeasure = persistentMeasure ?: measure
                if (effMeasure != null) {
                    Text(
                        text = effMeasure,
                        style = MaterialTheme.typography.labelSmall,
                        color = PhotonEmerald,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }

            // Right: Classic Photon Zoom, Cursor Coords, Blue ↔ Width, Red ↕ Height, Green LED!
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(3.dp))
                        .clickable { viewModel.fitToScreen() }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PhotonActionIcon(PhotonActionIconKind.LOUPE, size = 14.dp)
                    Text(
                        text = "${(state.zoom * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioOnSurface,
                    )
                }
                StatusCellDivider()
                Text(
                    text = "${state.pointerX}, ${state.pointerY}",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioOnSurface,
                )
                StatusCellDivider()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    PhotonActionIcon(PhotonActionIconKind.EXTEND_WIDTH, size = 13.dp)
                    Text(
                        text = "${state.canvasWidth}",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioOnSurface,
                    )
                }
                StatusCellDivider()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    PhotonActionIcon(PhotonActionIconKind.EXTEND_HEIGHT, size = 13.dp)
                    Text(
                        text = "${state.canvasHeight}",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioOnSurface,
                    )
                }
                StatusCellDivider()
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(PhotonLedGreen)
                        .border(1.dp, StudioOnSurface.copy(alpha = 0.55f), CircleShape),
                )
            }
        }
    }
}

@Composable
private fun PhotonTabletLayersPopover(
    state: StudioUiState,
    viewModel: StudioViewModel,
    onClose: () -> Unit,
) {
    val shape = RoundedCornerShape(6.dp)
    Surface(
        modifier = Modifier
            .widthIn(min = 240.dp, max = 320.dp)
            .heightIn(max = 280.dp),
        shape = shape,
        color = StudioSurfaceElevated,
        border = BorderStroke(1.dp, StudioBorder),
        shadowElevation = 10.dp,
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "OBJETOS (${state.objects.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = PhotonCyan,
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar capas", modifier = Modifier.size(18.dp))
                }
            }
            HorizontalDivider(color = StudioBorderSubtle)
            if (state.objects.isEmpty()) {
                Text(
                    text = stringResource(R.string.empty_objects_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioOnSurfaceSubtle,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(state.objects.asReversed(), key = { it.id }) { obj ->
                        val isSel = obj.id == state.selectedId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (isSel) PhotonCyanContainer else StudioBackground)
                                .border(1.dp, if (isSel) PhotonCyan else StudioBorderSubtle, RoundedCornerShape(4.dp))
                                .clickable { viewModel.selectObjectFromLayer(obj.id) }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .background(PhotonPalette.rgbColorFromPalette(viewModel.palette, obj.colorIdx))
                                    .border(1.dp, StudioOnSurface.copy(alpha = 0.6f)),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${obj.displayName} #${obj.id}",
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioOnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { viewModel.toggleObjectLock(obj.id) }) {
                                Icon(
                                    imageVector = if (obj.locked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                    contentDescription = "Bloquear",
                                    tint = if (obj.locked) PhotonAmber else StudioOnSurfaceSubtle,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            IconButton(onClick = { viewModel.toggleObjectHidden(obj.id) }) {
                                Icon(
                                    imageVector = if (obj.hidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "Visibilidad",
                                    tint = StudioOnSurfaceMuted,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            IconButton(onClick = { viewModel.deleteObject(obj.id) }) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Eliminar",
                                    tint = PhotonRose,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CadIconToolButton(
    kind: PhotonActionIconKind,
    contentDescription: String,
    selected: Boolean = false,
    enabled: Boolean = true,
    testTag: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(3.dp)
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(shape)
            .background(if (selected) PhotonCyanContainer else Color.Transparent)
            .then(if (selected) Modifier.border(1.dp, PhotonCyan, shape) else Modifier)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(6.dp),
        contentAlignment = Alignment.Center,
    ) {
        PhotonActionIcon(
            kind = kind,
            contentDescription = contentDescription,
            size = 20.dp,
            enabled = enabled,
        )
    }
}

@Composable
private fun CadTextActionButton(
    kind: PhotonActionIconKind,
    label: String,
    selected: Boolean,
    accent: Color = PhotonCyan,
    containerColor: Color = PhotonCyanContainer,
    testTag: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(4.dp)
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(shape)
            .background(if (selected) containerColor else StudioBackground)
            .border(1.dp, if (selected) accent else StudioBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        PhotonActionIcon(kind = kind, size = 16.dp)
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = StudioOnSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun CadDropdownChip(
    label: String,
    testTag: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(3.dp)
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(shape)
            .background(StudioBackground)
            .border(1.dp, StudioBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = StudioOnSurface,
        )
        Text(
            text = "▾",
            style = MaterialTheme.typography.labelSmall,
            color = StudioOnSurfaceMuted,
        )
    }
}

@Composable
private fun CadSmallToggleChip(
    label: String,
    selected: Boolean,
    accent: Color = PhotonCyan,
    testTag: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(3.dp)
    val bg = when {
        selected && accent == PhotonAmber -> PhotonAmberContainer
        selected -> PhotonCyanContainer
        else -> StudioBackground
    }
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(shape)
            .background(bg)
            .border(1.dp, if (selected) accent else StudioBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) StudioOnSurface else StudioOnSurfaceMuted,
            maxLines = 1,
        )
    }
}

@Composable
private fun CadToolbarSeparator() {
    Box(
        modifier = Modifier
            .padding(horizontal = 3.dp)
            .width(1.dp)
            .height(22.dp)
            .background(StudioBorder),
    )
}

@Composable
private fun StatusCellDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(14.dp)
            .background(StudioBorder),
    )
}
