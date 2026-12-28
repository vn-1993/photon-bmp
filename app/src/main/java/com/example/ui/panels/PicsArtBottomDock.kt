package com.example.ui.panels

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ChangeHistory
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Square
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.DrawTool
import com.example.engine.EdgeCleanupMode
import com.example.engine.MirrorMode
import com.example.engine.PhotonPalette
import com.example.engine.RectExtendMode
import com.example.engine.RectObj
import com.example.engine.VectorObject
import com.example.i18n.tr
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.CadPanelBrush
import com.example.ui.theme.PhotonActionIcon
import com.example.ui.theme.PhotonActionIconKind
import com.example.ui.theme.PhotonAmber
import com.example.ui.theme.PhotonAmberContainer
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonCyanContainer
import com.example.ui.theme.PhotonDrawToolIcon
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.PhotonEmeraldContainer
import com.example.ui.theme.PhotonFuchsia
import com.example.ui.theme.PhotonGold
import com.example.ui.theme.PhotonLime
import com.example.ui.theme.PhotonMagenta
import com.example.ui.theme.PhotonMagentaContainer
import com.example.ui.theme.PhotonMint
import com.example.ui.theme.PhotonOrange
import com.example.ui.theme.PhotonPink
import com.example.ui.theme.PhotonRose
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderAccent
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioOnPrimary
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceMuted
import com.example.ui.theme.StudioOnSurfaceSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceVariant
import kotlin.math.roundToInt

enum class BottomToolCategory(
    val label: String,
    val icon: ImageVector,
    val tag: String,
) {
    DRAW("Dibujar", Icons.Filled.Draw, "dock_draw"),
    SHAPES("Figuras", Icons.Filled.CropSquare, "dock_shapes"),
    FILL("Relleno", Icons.Filled.FormatColorFill, "dock_fill"),
    PATTERNS("Patterns", Icons.Filled.GridView, "dock_patterns"),
    IMPORT("Importar", Icons.Filled.AddPhotoAlternate, "dock_import"),
    VIEW("Vista", Icons.Filled.Tune, "dock_view"),
    LAYERS("Capas", Icons.Filled.Layers, "dock_layers"),
}

private val DOCK_STROKE_PRESETS = listOf(1, 2, 4, 8, 14, 18, 36)
private val DOCK_LOUPE_MAGS = listOf(4, 6, 10)

/**
 * Production PicsArt-style bottom navigation dock with pop-up Sub-Tool Trays.
 * Every main category sits cleanly along the bottom edge; tapping any category opens its
 * contextual sub-tools tray directly above it.
 */
@Composable
fun BoxScope.PicsArtBottomDock(
    state: StudioUiState,
    viewModel: StudioViewModel,
    openCategory: BottomToolCategory?,
    onSelectCategory: (BottomToolCategory?) -> Unit,
    onOpenBmpClick: () -> Unit,
    onImportOverlayClick: () -> Unit,
) {
    if (state.aligningOverlay != null) return

    val activeToolCategory = when (state.tool) {
        DrawTool.FREEHAND, DrawTool.LINE, DrawTool.CURVE, DrawTool.EYEDROPPER -> BottomToolCategory.DRAW
        DrawTool.RECT, DrawToolCategoryPlaceholder -> BottomToolCategory.SHAPES
        DrawTool.ELLIPSE, DrawTool.TRIANGLE -> BottomToolCategory.SHAPES
        DrawTool.FILL, DrawTool.FILL_COLOR, DrawTool.CONTOUR -> BottomToolCategory.FILL
        DrawTool.SELECT, DrawTool.AREA_SELECT, DrawTool.PAN -> BottomToolCategory.VIEW
    }

    Column(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 1A. Contextual Area Selection Bar (Full Area, Copy/2s-Cut, Single-Color Transparency, Mirror/Rotate)
        if (openCategory == null && (state.areaSelection != null || state.tool == DrawTool.AREA_SELECT)) {
            InlineAreaSelectionBar(state = state, viewModel = viewModel)
            Spacer(modifier = Modifier.height(6.dp))
        }

        // 1B. Contextual Selection Quick Bar (shown when an object is selected and no sub-tray is overriding)
        if (openCategory == null && state.selectedObject != null) {
            InlineSelectionQuickBar(state = state, viewModel = viewModel)
            Spacer(modifier = Modifier.height(6.dp))
        }

        // 2. Animated Pop-Up Sub-Tools Tray for the active PicsArt bottom tab
        AnimatedVisibility(
            visible = openCategory != null,
            enter = slideInVertically(
                initialOffsetY = { it / 2 },
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            ) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
        ) {
            if (openCategory != null) {
                SubToolsTrayCard(
                    category = openCategory,
                    state = state,
                    viewModel = viewModel,
                    onCollapse = { onSelectCategory(null) },
                    onOpenBmpClick = onOpenBmpClick,
                    onImportOverlayClick = onImportOverlayClick,
                )
            }
        }

        // 3. Main PicsArt Bottom Category Dock Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = StudioSurface.copy(alpha = 0.98f),
            shadowElevation = 18.dp,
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
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    for (cat in BottomToolCategory.entries) {
                        val isTrayOpen = openCategory == cat
                        val isCategoryActive = isTrayOpen ||
                            (cat == BottomToolCategory.PATTERNS && state.activePattern != null) ||
                            (openCategory == null && cat == activeToolCategory)
                        val badgeCount = when (cat) {
                            BottomToolCategory.LAYERS -> state.objects.size
                            BottomToolCategory.FILL -> state.protectedColors.size
                            else -> 0
                        }
                        val accentColor = when {
                            cat == BottomToolCategory.PATTERNS && state.activePattern != null -> PhotonLime
                            cat == BottomToolCategory.FILL && state.protectedColors.isNotEmpty() -> PhotonAmber
                            cat == BottomToolCategory.IMPORT -> PhotonMagenta
                            else -> PhotonCyan
                        }
                        BottomCategoryItem(
                            category = cat,
                            isTrayOpen = isTrayOpen,
                            isActive = isCategoryActive,
                            accentColor = accentColor,
                            badgeCount = badgeCount,
                            onClick = {
                                onSelectCategory(if (openCategory == cat) null else cat)
                            },
                        )
                    }
                }
            }
        }
    }
}

// Helper constant so when() remains clean without unused branches
private val DrawToolCategoryPlaceholder: DrawTool = DrawTool.RECT

@Composable
private fun BottomCategoryItem(
    category: BottomToolCategory,
    isTrayOpen: Boolean,
    isActive: Boolean,
    accentColor: Color,
    badgeCount: Int,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(category.tag)
            .clip(shape)
            .background(if (isTrayOpen) accentColor.copy(alpha = 0.16f) else Color.Transparent)
            .then(
                if (isTrayOpen) Modifier.border(1.dp, accentColor.copy(alpha = 0.7f), shape)
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                when (category) {
                    BottomToolCategory.DRAW -> PhotonDrawToolIcon(DrawTool.FREEHAND, category.label, 22.dp)
                    BottomToolCategory.SHAPES -> PhotonDrawToolIcon(DrawTool.RECT, category.label, 22.dp)
                    BottomToolCategory.FILL -> PhotonDrawToolIcon(DrawTool.FILL, category.label, 22.dp)
                    BottomToolCategory.PATTERNS -> PhotonActionIcon(PhotonActionIconKind.PATTERNS, category.label, 21.dp)
                    BottomToolCategory.IMPORT -> PhotonActionIcon(PhotonActionIconKind.IMPORT_OVERLAY, category.label, 21.dp)
                    BottomToolCategory.VIEW -> PhotonActionIcon(PhotonActionIconKind.LOUPE, category.label, 21.dp)
                    BottomToolCategory.LAYERS -> PhotonActionIcon(PhotonActionIconKind.LAYERS, category.label, 21.dp)
                }
                if (badgeCount > 0) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(accentColor)
                            .padding(horizontal = 4.dp, vertical = 0.5.dp),
                    ) {
                        Text(
                            text = "$badgeCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioOnPrimary,
                        )
                    }
                }
            }
            Text(
                text = tr(category.label),
                style = MaterialTheme.typography.labelSmall,
                color = if (isActive) StudioOnSurface else StudioOnSurfaceSubtle,
                maxLines = 1,
            )
            // Subtle PicsArt active indicator bar
            Box(
                modifier = Modifier
                    .width(if (isTrayOpen) 20.dp else if (isActive) 10.dp else 0.dp)
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(if (isActive) accentColor else Color.Transparent),
            )
        }
    }
}

@Composable
private fun SubToolsTrayCard(
    category: BottomToolCategory,
    state: StudioUiState,
    viewModel: StudioViewModel,
    onCollapse: () -> Unit,
    onOpenBmpClick: () -> Unit,
    onImportOverlayClick: () -> Unit,
) {
    val trayShape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp),
        shape = trayShape,
        color = Color.Transparent,
        shadowElevation = 14.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(trayShape)
                .background(StudioSurfaceElevated.copy(alpha = 0.97f))
                .border(1.dp, StudioBorderAccent.copy(alpha = 0.65f), trayShape),
        ) {
            // Tray Header with Category Name + Quick Close
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioSurface.copy(alpha = 0.65f))
                    .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(13.dp)
                            .clip(CircleShape)
                            .background(PhotonCyan),
                    )
                    Text(
                        text = tr(category.label).uppercase(),
                        style = MaterialTheme.typography.titleSmall,
                        color = PhotonCyan,
                    )
                    if (category == BottomToolCategory.DRAW) {
                        Text(
                            text = "· ${state.strokeWidth} px",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioOnSurfaceMuted,
                        )
                    }
                }
                IconButton(
                    onClick = onCollapse,
                    modifier = Modifier.testTag("btn_collapse_subtray"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.action_close_panel),
                        tint = StudioOnSurfaceMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            HorizontalDivider(color = StudioBorderSubtle)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (category) {
                    BottomToolCategory.DRAW -> DrawSubTools(state, viewModel)
                    BottomToolCategory.SHAPES -> ShapesSubTools(state, viewModel)
                    BottomToolCategory.FILL -> FillSubTools(state, viewModel)
                    BottomToolCategory.PATTERNS -> PatternsSubTools(state, viewModel)
                    BottomToolCategory.IMPORT -> ImportSubTools(
                        viewModel = viewModel,
                        onOpenBmpClick = {
                            onCollapse()
                            onOpenBmpClick()
                        },
                        onImportOverlayClick = {
                            onCollapse()
                            onImportOverlayClick()
                        },
                    )
                    BottomToolCategory.VIEW -> ViewSubTools(state, viewModel)
                    BottomToolCategory.LAYERS -> LayersSubTools(state, viewModel)
                }
            }
        }
    }
}

@Composable
private fun DrawSubTools(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SubToolChip(
            label = tr("Trazo Libre"),
            drawToolIcon = DrawTool.FREEHAND,
            tint = PhotonGold,
            selected = state.tool == DrawTool.FREEHAND,
            testTag = "tool_freehand",
            onClick = { viewModel.setTool(DrawTool.FREEHAND) },
        )
        SubToolChip(
            label = tr("Línea V6"),
            drawToolIcon = DrawTool.LINE,
            tint = PhotonEmerald,
            selected = state.tool == DrawTool.LINE,
            testTag = "tool_line",
            onClick = { viewModel.setTool(DrawTool.LINE) },
        )
        SubToolChip(
            label = tr("Curva Bézier"),
            drawToolIcon = DrawTool.CURVE,
            tint = PhotonFuchsia,
            selected = state.tool == DrawTool.CURVE,
            testTag = "tool_curve",
            onClick = { viewModel.setTool(DrawTool.CURVE) },
        )
        SubToolChip(
            label = tr("Gotero"),
            drawToolIcon = DrawTool.EYEDROPPER,
            tint = PhotonPink,
            selected = state.tool == DrawTool.EYEDROPPER,
            testTag = "tool_eyedropper",
            onClick = { viewModel.setTool(DrawTool.EYEDROPPER) },
        )
        SubToolChip(
            label = tr("Snap 15°"),
            photonActionIcon = PhotonActionIconKind.SNAP_ANGLE,
            tint = PhotonCyan,
            selected = state.snapAngle,
            testTag = "btn_toggle_snap",
            onClick = { viewModel.setSnapAngle(!state.snapAngle) },
        )
    }

    // Inline Stroke Width slider + quick presets
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = tr("Grosor"),
                style = MaterialTheme.typography.labelSmall,
                color = StudioOnSurfaceMuted,
            )
            Slider(
                value = state.strokeWidth.toFloat(),
                onValueChange = { viewModel.setStrokeWidth(it.roundToInt()) },
                valueRange = 1f..120f,
                colors = SliderDefaults.colors(
                    thumbColor = PhotonCyan,
                    activeTrackColor = PhotonCyan,
                    inactiveTrackColor = StudioSurfaceVariant,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp)
                    .testTag("slider_stroke_width"),
            )
            Text(
                text = "${state.strokeWidth}px",
                style = MaterialTheme.typography.labelMedium,
                color = PhotonCyan,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (preset in DOCK_STROKE_PRESETS) {
                val isCurrent = state.strokeWidth == preset
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isCurrent) PhotonCyanContainer else StudioBackground)
                        .border(
                            1.dp,
                            if (isCurrent) PhotonCyan else StudioBorderSubtle,
                            RoundedCornerShape(6.dp),
                        )
                        .clickable { viewModel.setStrokeWidth(preset) }
                        .padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "$preset",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isCurrent) PhotonCyan else StudioOnSurfaceMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun ShapesSubTools(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SubToolChip(
            label = tr("Rectángulo"),
            drawToolIcon = DrawTool.RECT,
            tint = PhotonCyan,
            selected = state.tool == DrawTool.RECT,
            testTag = "tool_rect",
            onClick = { viewModel.setTool(DrawTool.RECT) },
        )
        SubToolChip(
            label = tr("Elipse"),
            drawToolIcon = DrawTool.ELLIPSE,
            tint = PhotonMagenta,
            selected = state.tool == DrawTool.ELLIPSE,
            testTag = "tool_ellipse",
            onClick = { viewModel.setTool(DrawTool.ELLIPSE) },
        )
        SubToolChip(
            label = tr("Triángulo"),
            drawToolIcon = DrawTool.TRIANGLE,
            tint = PhotonRose,
            selected = state.tool == DrawTool.TRIANGLE,
            testTag = "tool_triangle",
            onClick = { viewModel.setTool(DrawTool.TRIANGLE) },
        )
        SubToolChip(
            label = if (state.filled) tr("Relleno: Sí") else tr("Solo borde"),
            icon = Icons.Filled.Square,
            tint = PhotonEmerald,
            selected = state.filled,
            testTag = "btn_toggle_filled",
            onClick = { viewModel.setFilled(!state.filled) },
        )
    }

    // Rectangle Extend Controls (A todo lo alto / A todo lo ancho / Ambos)
    if (state.tool == DrawTool.RECT || state.selectedObject is RectObj) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = tr("EXTENDER:"),
                style = MaterialTheme.typography.labelSmall,
                color = PhotonCyan,
            )
            SubToolActionPill(
                label = stringResource(R.string.action_extend_full_height),
                photonActionIcon = PhotonActionIconKind.EXTEND_HEIGHT,
                accent = PhotonCyan,
                testTag = "btn_rect_full_height",
                onClick = { viewModel.extendSelectedOrNewRect(RectExtendMode.FULL_HEIGHT) },
            )
            SubToolActionPill(
                label = stringResource(R.string.action_extend_full_width),
                photonActionIcon = PhotonActionIconKind.EXTEND_WIDTH,
                accent = PhotonCyan,
                testTag = "btn_rect_full_width",
                onClick = { viewModel.extendSelectedOrNewRect(RectExtendMode.FULL_WIDTH) },
            )
            SubToolActionPill(
                label = stringResource(R.string.action_extend_both),
                photonActionIcon = PhotonActionIconKind.EXTEND_BOTH,
                accent = PhotonEmerald,
                testTag = "btn_rect_full_both",
                onClick = { viewModel.extendSelectedOrNewRect(RectExtendMode.BOTH) },
            )
        }
    }
}

@Composable
private fun FillSubTools(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SubToolChip(
            label = tr("Bote de Pintura"),
            drawToolIcon = DrawTool.FILL,
            tint = PhotonOrange,
            selected = state.tool == DrawTool.FILL,
            testTag = "tool_fill",
            onClick = { viewModel.setTool(DrawTool.FILL) },
        )
        SubToolChip(
            label = tr("Reemplazar Color"),
            drawToolIcon = DrawTool.FILL_COLOR,
            tint = PhotonMint,
            selected = state.tool == DrawTool.FILL_COLOR,
            testTag = "tool_fill_color",
            onClick = { viewModel.setTool(DrawTool.FILL_COLOR) },
        )
        SubToolActionPill(
            label = tr("Refinar Bordes"),
            icon = Icons.Filled.AutoFixHigh,
            accent = PhotonCyan,
            testTag = "btn_subtray_dejag",
            onClick = { viewModel.openEdgeCleanupDialog(EdgeCleanupMode.DEJAG) },
        )
        SubToolActionPill(
            label = tr("Colisiones 8S"),
            icon = Icons.Filled.AutoFixHigh,
            accent = PhotonMagenta,
            testTag = "btn_subtray_clash_8s",
            onClick = { viewModel.openEdgeCleanupDialog(EdgeCleanupMode.CLASH) },
        )
        SubToolActionPill(
            label = stringResource(R.string.action_protect_all_active),
            photonActionIcon = PhotonActionIconKind.PROTECT_SHIELD,
            accent = PhotonAmber,
            testTag = "btn_subtray_protect_all",
            onClick = { viewModel.protectAllActiveColors() },
        )
        if (state.protectedColors.isNotEmpty()) {
            SubToolActionPill(
                label = tr("Desproteger todos (${state.protectedColors.size})"),
                icon = Icons.Filled.Close,
                accent = PhotonRose,
                testTag = "btn_subtray_clear_protected",
                onClick = { viewModel.clearProtectedColors() },
            )
        }
    }
}

@Composable
private fun PatternsSubTools(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SubToolActionPill(
            label = tr("Carpetas (${state.containers.size})"),
            icon = Icons.Filled.GridView,
            accent = PhotonLime,
            testTag = "btn_open_patterns",
            onClick = { viewModel.setShowPatternLibrary(true) },
        )

        val activePat = state.activePattern
        if (activePat != null) {
            if (!activePat.isMultiColor) {
                val c1 = PhotonPalette.colorForIndex(state.patternColor1Idx)
                val c2 = PhotonPalette.colorForIndex(state.patternColor2Idx)
                PatternDockColorSlot(
                    label = tr("Col 1"),
                    swatch = c1.composeColor,
                    selected = state.activePatternColorSlot == 1,
                    onClick = { viewModel.setActivePatternColorSlot(1) },
                )
                IconButton(onClick = { viewModel.swapPatternColors() }) {
                    Icon(
                        imageVector = Icons.Filled.SwapHoriz,
                        contentDescription = tr("Intercambiar colores"),
                        tint = PhotonCyan,
                        modifier = Modifier.size(18.dp),
                    )
                }
                PatternDockColorSlot(
                    label = tr("Col 2"),
                    swatch = c2.composeColor,
                    selected = state.activePatternColorSlot == 2,
                    onClick = { viewModel.setActivePatternColorSlot(2) },
                )
            }
            SubToolActionPill(
                label = tr("Quitar Pattern"),
                icon = Icons.Filled.Close,
                accent = PhotonRose,
                testTag = "btn_clear_active_pattern",
                onClick = { viewModel.clearActivePattern() },
            )
        } else {
            // Quick 1-tap starter/recent pattern chips
            for (pat in state.patterns.take(5)) {
                SubToolActionPill(
                    label = "${pat.name} (${pat.width}×${pat.height})",
                    icon = Icons.Filled.GridView,
                    accent = PhotonCyan,
                    testTag = "quick_pat_${pat.id}",
                    onClick = {
                        viewModel.selectPatternForUse(pat, state.patternColor1Idx, state.patternColor2Idx)
                    },
                )
            }
        }
    }
}

@Composable
private fun ImportSubTools(
    viewModel: StudioViewModel,
    onOpenBmpClick: () -> Unit,
    onImportOverlayClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SubToolActionPill(
            label = tr("Trazado Vectorial"),
            photonActionIcon = PhotonActionIconKind.VECTORIZE,
            accent = PhotonCyan,
            testTag = "btn_dock_vectorize",
            onClick = { viewModel.setShowVectorizeSourcePicker(true) },
        )
        SubToolActionPill(
            label = tr("Importar encima (PNG/JPG/BMP)"),
            icon = Icons.Filled.AddPhotoAlternate,
            accent = PhotonMagenta,
            testTag = "btn_dock_import_overlay",
            onClick = onImportOverlayClick,
        )
        SubToolActionPill(
            label = stringResource(R.string.action_open_bmp),
            icon = Icons.Filled.FolderOpen,
            accent = PhotonCyan,
            testTag = "btn_dock_open_bmp",
            onClick = onOpenBmpClick,
        )
        SubToolActionPill(
            label = stringResource(R.string.action_new_canvas),
            icon = Icons.Filled.AddBox,
            accent = PhotonEmerald,
            testTag = "btn_new_canvas",
            onClick = { viewModel.setShowNewDialog(true) },
        )
    }
}

@Composable
private fun ViewSubTools(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SubToolChip(
            label = tr("Seleccionar"),
            drawToolIcon = DrawTool.SELECT,
            tint = PhotonCyan,
            selected = state.tool == DrawTool.SELECT,
            testTag = "tool_select",
            onClick = { viewModel.setTool(DrawTool.SELECT) },
        )
        SubToolChip(
            label = tr("Sel. Área"),
            drawToolIcon = DrawTool.AREA_SELECT,
            tint = PhotonEmerald,
            selected = state.tool == DrawTool.AREA_SELECT,
            testTag = "tool_area_select",
            onClick = { viewModel.setTool(DrawTool.AREA_SELECT) },
        )
        SubToolActionPill(
            label = tr("Área entera"),
            photonActionIcon = PhotonActionIconKind.FULL_AREA,
            accent = PhotonEmerald,
            testTag = "btn_view_select_all_area",
            onClick = { viewModel.selectEntireCanvasArea() },
        )
        SubToolActionPill(
            label = tr("Recortar"),
            icon = Icons.Filled.Crop,
            accent = PhotonCyan,
            testTag = "btn_view_crop_canvas",
            onClick = { viewModel.openCropDialog() },
        )
        SubToolActionPill(
            label = tr("Tema"),
            icon = Icons.Filled.Palette,
            accent = PhotonAmber,
            testTag = "btn_view_appearance",
            onClick = { viewModel.setShowAppearanceDialog(true) },
        )
        SubToolChip(
            label = tr("Mover Vista"),
            drawToolIcon = DrawTool.PAN,
            tint = PhotonAmber,
            selected = state.tool == DrawTool.PAN,
            testTag = "tool_pan",
            onClick = { viewModel.setTool(DrawTool.PAN) },
        )
        val nextMirror = when (state.mirrorMode) {
            MirrorMode.NONE -> MirrorMode.FACE
            MirrorMode.FACE -> MirrorMode.CYLINDER
            MirrorMode.CYLINDER -> MirrorMode.NONE
        }
        val mirrorLabel = when (state.mirrorMode) {
            MirrorMode.NONE -> tr("Sin espejo")
            MirrorMode.FACE -> tr("Cara 360|360")
            MirrorMode.CYLINDER -> tr("Cilindro 720|720")
        }
        SubToolChip(
            label = mirrorLabel,
            photonActionIcon = PhotonActionIconKind.MIRROR_H,
            tint = PhotonCyan,
            selected = state.mirrorMode != MirrorMode.NONE,
            testTag = "btn_mirror_mode",
            onClick = { viewModel.setMirrorMode(nextMirror) },
        )
        SubToolChip(
            label = stringResource(R.string.action_guides),
            photonActionIcon = PhotonActionIconKind.GUIDES_GRID,
            tint = PhotonCyan,
            selected = state.showGuides,
            testTag = "btn_toggle_guides",
            onClick = { viewModel.toggleGuides() },
        )
        SubToolChip(
            label = stringResource(R.string.action_loupe),
            photonActionIcon = PhotonActionIconKind.LOUPE,
            tint = PhotonCyan,
            selected = state.loupeEnabled,
            testTag = "btn_toggle_loupe",
            onClick = { viewModel.toggleLoupe() },
        )
    }

    // Second compact row: Loupe magnification + Zoom controls
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = tr("LUPA:"),
            style = MaterialTheme.typography.labelSmall,
            color = StudioOnSurfaceSubtle,
        )
        for (mag in DOCK_LOUPE_MAGS) {
            val sel = state.loupeMag == mag
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (sel) PhotonCyanContainer else StudioBackground)
                    .border(1.dp, if (sel) PhotonCyan else StudioBorderSubtle, RoundedCornerShape(6.dp))
                    .clickable { viewModel.setLoupeMag(mag) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "${mag}×",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (sel) PhotonCyan else StudioOnSurfaceMuted,
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        SubToolActionPill(
            label = tr("Zoom -"),
            icon = Icons.Filled.ZoomOut,
            accent = StudioOnSurfaceMuted,
            testTag = "btn_zoom_out",
            onClick = { viewModel.zoomBy(1f / 1.35f) },
        )
        SubToolActionPill(
            label = tr("Ajustar"),
            icon = Icons.Filled.Fullscreen,
            accent = PhotonCyan,
            testTag = "btn_dock_zoom_fit",
            onClick = { viewModel.fitToScreen() },
        )
        SubToolActionPill(
            label = tr("Zoom +"),
            icon = Icons.Filled.ZoomIn,
            accent = StudioOnSurfaceMuted,
            testTag = "btn_zoom_in",
            onClick = { viewModel.zoomBy(1.35f) },
        )
        SubToolActionPill(
            label = "${state.effectiveLanguage.flag} ${tr("Idioma")}",
            icon = Icons.Filled.Language,
            accent = PhotonCyan,
            testTag = "btn_dock_language",
            onClick = { viewModel.setShowLanguageDialog(true) },
        )
        SubToolActionPill(
            label = if (state.checkingUpdates) tr("Buscando…") else tr("Actualizar"),
            icon = Icons.Filled.SystemUpdate,
            accent = PhotonEmerald,
            testTag = "btn_check_github_updates",
            onClick = { viewModel.checkForGitHubUpdates(manual = true) },
        )
    }
}

@Composable
private fun LayersSubTools(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = tr("${state.objects.size} capas activas"),
            style = MaterialTheme.typography.labelMedium,
            color = StudioOnSurfaceMuted,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (state.objects.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("btn_bake_all_objects")
                        .clip(RoundedCornerShape(6.dp))
                        .background(StudioBackground)
                        .border(1.dp, PhotonEmerald.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                        .clickable { viewModel.bakeAllObjectsToBase() }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(tr("Aplicar todo"), style = MaterialTheme.typography.labelSmall, color = PhotonEmerald)
                }
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("btn_unlock_all")
                    .clip(RoundedCornerShape(6.dp))
                    .background(StudioBackground)
                    .border(1.dp, PhotonAmber.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                    .clickable { viewModel.unlockAllObjects() }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(tr("Desbloquear"), style = MaterialTheme.typography.labelSmall, color = PhotonAmber)
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("btn_clear_objects")
                    .clip(RoundedCornerShape(6.dp))
                    .background(StudioBackground)
                    .border(1.dp, PhotonRose.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                    .clickable { viewModel.clearAllObjects() }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.action_clear_objects), style = MaterialTheme.typography.labelSmall, color = PhotonRose)
            }
        }
    }

    if (state.objects.isEmpty()) {
        Text(
            text = stringResource(R.string.empty_objects_hint),
            style = MaterialTheme.typography.bodySmall,
            color = StudioOnSurfaceSubtle,
            modifier = Modifier.padding(vertical = 6.dp),
        )
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (obj in state.objects.asReversed()) {
                DockLayerCard(
                    obj = obj,
                    isSelected = obj.id == state.selectedId,
                    palette = viewModel.palette,
                    onSelect = { viewModel.selectObjectFromLayer(obj.id) },
                    onToggleLock = { viewModel.toggleObjectLock(obj.id) },
                    onToggleHide = { viewModel.toggleObjectHidden(obj.id) },
                    onDelete = { viewModel.deleteObject(obj.id) },
                )
            }
        }
    }
}

@Composable
private fun DockLayerCard(
    obj: VectorObject,
    isSelected: Boolean,
    palette: ByteArray,
    onSelect: () -> Unit,
    onToggleLock: () -> Unit,
    onToggleHide: () -> Unit,
    onDelete: () -> Unit,
) {
    val shape = RoundedCornerShape(8.dp)
    Surface(
        shape = shape,
        color = if (isSelected) PhotonCyanContainer else StudioBackground,
        border = BorderStroke(1.dp, if (isSelected) PhotonCyan else StudioBorder),
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onSelect)
                    .padding(horizontal = 4.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(PhotonPalette.rgbColorFromPalette(palette, obj.colorIdx))
                        .border(1.dp, StudioOnSurface.copy(alpha = 0.55f), RoundedCornerShape(3.dp)),
                )
                Text(
                    text = "${tr(obj.displayName)} #${obj.id}",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (obj.locked) PhotonAmber else StudioOnSurface,
                    maxLines = 1,
                )
            }
            IconButton(onClick = onToggleLock) {
                Icon(
                    imageVector = if (obj.locked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                    contentDescription = stringResource(
                        if (obj.locked) R.string.cd_unlock_object else R.string.cd_lock_object
                    ),
                    tint = if (obj.locked) PhotonAmber else StudioOnSurfaceSubtle,
                    modifier = Modifier.size(16.dp),
                )
            }
            IconButton(onClick = onToggleHide) {
                Icon(
                    imageVector = if (obj.hidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = stringResource(
                        if (obj.hidden) R.string.cd_show_object else R.string.cd_hide_object
                    ),
                    tint = if (obj.hidden) StudioOnSurfaceSubtle.copy(alpha = 0.4f) else StudioOnSurfaceMuted,
                    modifier = Modifier.size(16.dp),
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.cd_delete_object),
                    tint = PhotonRose,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun SubToolChip(
    label: String,
    icon: ImageVector? = null,
    drawToolIcon: DrawTool? = null,
    photonActionIcon: PhotonActionIconKind? = null,
    tint: Color,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(5.dp)
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (selected) PhotonCyanContainer else StudioBackground,
        border = BorderStroke(1.dp, if (selected) PhotonCyan else StudioBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            when {
                drawToolIcon != null -> PhotonDrawToolIcon(tool = drawToolIcon, size = 18.dp)
                photonActionIcon != null -> PhotonActionIcon(kind = photonActionIcon, size = 17.dp)
                icon != null -> Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) StudioOnSurface else StudioOnSurfaceMuted,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SubToolActionPill(
    label: String,
    icon: ImageVector? = null,
    photonActionIcon: PhotonActionIconKind? = null,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(5.dp)
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = StudioBackground,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.78f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            when {
                photonActionIcon != null -> PhotonActionIcon(kind = photonActionIcon, size = 16.dp)
                icon != null -> Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = StudioOnSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PatternDockColorSlot(
    label: String,
    swatch: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(8.dp)
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (selected) PhotonCyanContainer else StudioBackground,
        border = BorderStroke(1.5.dp, if (selected) PhotonCyan else StudioBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(swatch)
                    .border(1.dp, StudioOnSurface.copy(alpha = 0.65f), RoundedCornerShape(4.dp)),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = StudioOnSurface,
            )
        }
    }
}
