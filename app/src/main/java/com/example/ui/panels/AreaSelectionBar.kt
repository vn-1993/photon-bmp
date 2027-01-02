package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.CropBounds
import com.example.engine.DoubleMirrorSides
import com.example.engine.DrawTool
import com.example.engine.PhotonPalette
import com.example.i18n.tr
import com.example.studio.AreaTargetMode
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.CadPanelBrush
import com.example.ui.theme.PhotonActionIcon
import com.example.ui.theme.PhotonActionIconKind
import com.example.ui.theme.PhotonAmber
import com.example.ui.theme.PhotonAmberContainer
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonCyanContainer
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.PhotonEmeraldContainer
import com.example.ui.theme.PhotonFuchsia
import com.example.ui.theme.PhotonRose
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderAccent
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceMuted

/**
 * Contextual Area Selection bar shown directly above the bottom dock when
 * [DrawTool.AREA_SELECT] is active, an [AreaSelectionRect] is present, or picking bg color.
 *
 * Phase 1 (unconfirmed): full canvas / full width / full height, exact W×H editor, ✓ Confirmar.
 * Phase 2 (confirmed): Estirar/Achicar (prompts bg color), Capturar Pattern (unlimited non-square),
 * Quitar pasadas/agujas, Copiar/Cortar a capa, Espejo H/V, Rotar 90°, Recortar, Editar marco.
 */
@Composable
fun InlineAreaSelectionBar(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    if (state.aligningOverlay != null) return
    val area = state.areaSelection
    if (area == null && state.tool != DrawTool.AREA_SELECT && !state.pickingAreaBgColor && !state.pickingDoubleMirrorColor) return
    if (area != null && state.areaTargetMode == AreaTargetMode.FLOATING_LAYERS && !state.pickingAreaBgColor && !state.pickingDoubleMirrorColor) return
    var showPrecisionEditor by remember { mutableStateOf(false) }

    val barShape = RoundedCornerShape(12.dp)

    // Mode 0: Picking target color for Double Quarter Color Mirror (tap color bar OR canvas drawing!)
    if (state.pickingDoubleMirrorColor) {
        val cw = state.canvasWidth
        val mid = cw / 2
        val q1 = mid / 2
        val q3 = mid + (cw - mid) / 2
        val yRange = state.doubleMirrorYRange
        val bandSuffix = if (yRange != null) " · Y:${yRange.first + 1}–${yRange.second}" else ""
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .testTag("double_mirror_color_picker_bar"),
            shape = barShape,
            color = Color.Transparent,
            shadowElevation = 14.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(barShape)
                    .background(CadPanelBrush)
                    .border(width = 1.6.dp, color = PhotonCyan, shape = barShape)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Flip, contentDescription = null, tint = PhotonCyan, modifier = Modifier.size(18.dp))
                    Text(
                        text = "${tr("Doble espejo")} (${q1 + 1}–$mid ◀ | ▶ ${mid + 1}–$q3)$bandSuffix: ${tr("toca el color en la barra o en el dibujo")}",
                        style = MaterialTheme.typography.labelLarge,
                        color = StudioOnSurface,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AreaActionChip(
                        label = "◀ ▶ ${tr("Ambos")}",
                        icon = Icons.Filled.Flip,
                        accent = PhotonCyan,
                        selected = state.doubleMirrorSides == DoubleMirrorSides.BOTH,
                        testTag = "btn_double_mirror_both",
                        onClick = { viewModel.setDoubleMirrorSides(DoubleMirrorSides.BOTH) },
                    )
                    AreaActionChip(
                        label = "◀ ${tr("Izq")}",
                        icon = Icons.Filled.Flip,
                        accent = PhotonCyan,
                        selected = state.doubleMirrorSides == DoubleMirrorSides.LEFT_ONLY,
                        testTag = "btn_double_mirror_left",
                        onClick = { viewModel.setDoubleMirrorSides(DoubleMirrorSides.LEFT_ONLY) },
                    )
                    AreaActionChip(
                        label = "${tr("Der")} ▶",
                        icon = Icons.Filled.Flip,
                        accent = PhotonAmber,
                        selected = state.doubleMirrorSides == DoubleMirrorSides.RIGHT_ONLY,
                        testTag = "btn_double_mirror_right",
                        onClick = { viewModel.setDoubleMirrorSides(DoubleMirrorSides.RIGHT_ONLY) },
                    )
                    AreaActionChip(
                        label = if (state.doubleMirrorAsLayer) tr("Como capa") else tr("Quemar en BMP"),
                        icon = Icons.Filled.Layers,
                        accent = if (state.doubleMirrorAsLayer) PhotonEmerald else PhotonAmber,
                        selected = state.doubleMirrorAsLayer,
                        testTag = "btn_double_mirror_layer_mode",
                        onClick = { viewModel.setDoubleMirrorAsLayer(!state.doubleMirrorAsLayer) },
                    )
                    AreaActionChip(
                        label = tr("Cancelar"),
                        icon = Icons.Filled.Close,
                        accent = PhotonRose,
                        selected = false,
                        testTag = "btn_double_mirror_cancel",
                        onClick = { viewModel.cancelDoubleMirrorColorPick() },
                    )
                }
            }
        }
        return
    }

    // Mode A: Picking background color for Stretch / Shrink (tap color rail OR tap canvas drawing!)
    if (state.pickingAreaBgColor) {
        val domIdx = remember(area, state.canvasWidth, state.canvasHeight) {
            viewModel.dominantBgCandidateForArea()
        }
        val domColor = PhotonPalette.colorForIndex(domIdx)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .testTag("area_bg_color_picker_bar"),
            shape = barShape,
            color = Color.Transparent,
            shadowElevation = 14.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(barShape)
                    .background(CadPanelBrush)
                    .border(width = 1.6.dp, color = PhotonAmber, shape = barShape)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Palette, contentDescription = null, tint = PhotonAmber, modifier = Modifier.size(18.dp))
                    Text(
                        text = tr("Elige el color de fondo: toca un color en la barra o sobre el dibujo"),
                        style = MaterialTheme.typography.labelLarge,
                        color = StudioOnSurface,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { viewModel.applyAreaStretchShrinkWithBgColor(domIdx) }
                            .testTag("btn_area_bg_dominant"),
                        shape = RoundedCornerShape(8.dp),
                        color = PhotonCyanContainer,
                        border = BorderStroke(1.dp, PhotonCyan),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(domColor.composeColor)
                                    .border(1.dp, Color.White, RoundedCornerShape(4.dp)),
                            )
                            Text(
                                text = "${tr("Usar")} #${domColor.idx}",
                                style = MaterialTheme.typography.labelMedium,
                                color = PhotonCyan,
                            )
                        }
                    }
                    AreaActionChip(
                        label = tr("Transparente"),
                        icon = Icons.Filled.ContentCut,
                        accent = PhotonAmber,
                        selected = true,
                        testTag = "btn_area_bg_transparent",
                        onClick = { viewModel.applyAreaStretchShrinkWithBgColor(null) },
                    )
                    AreaActionChip(
                        label = tr("Cancelar"),
                        icon = Icons.Filled.Close,
                        accent = PhotonRose,
                        selected = false,
                        testTag = "btn_area_bg_cancel",
                        onClick = { viewModel.cancelAreaBgColorPick() },
                    )
                }
            }
        }
        return
    }

    if (area != null && state.areaTargetMode == AreaTargetMode.ASK_USER) {
        val count = state.areaDetectedLayerIds.size
        val layersDetectedTitle = tr("Capas detectadas en el área")
        val whereWorkTitle = tr("¿Dónde deseas trabajar?")
        val baseLabel = tr("Lienzo principal (quemadas)")
        val overLabel = tr("Capas por encima")
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .testTag("area_layer_choice_bar"),
            shape = barShape,
            color = Color.Transparent,
            shadowElevation = 12.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(barShape)
                    .background(CadPanelBrush)
                    .border(width = 1.4.dp, color = PhotonCyan, shape = barShape)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "$layersDetectedTitle ($count) · $whereWorkTitle",
                        style = MaterialTheme.typography.labelLarge,
                        color = StudioOnSurface,
                        modifier = Modifier.weight(1f),
                    )
                    AreaActionChip(
                        label = tr("Quitar"),
                        icon = Icons.Filled.Close,
                        accent = PhotonRose,
                        selected = false,
                        testTag = "btn_area_choice_cancel",
                        onClick = { viewModel.clearAreaSelection() },
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AreaActionChip(
                        label = baseLabel,
                        icon = Icons.Filled.CropFree,
                        accent = PhotonAmber,
                        selected = true,
                        testTag = "btn_area_choose_base",
                        onClick = { viewModel.chooseAreaTargetBaseCanvas() },
                    )
                    AreaActionChip(
                        label = "$overLabel ($count)",
                        icon = Icons.Filled.ContentCopy,
                        accent = PhotonEmerald,
                        selected = true,
                        testTag = "btn_area_choose_layers",
                        onClick = { viewModel.chooseAreaTargetFloatingLayers() },
                    )
                }
            }
        }
        return
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        shape = barShape,
        color = Color.Transparent,
        shadowElevation = 12.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(barShape)
                .background(CadPanelBrush)
                .border(
                    width = if (area?.confirmed == true) 1.5.dp else 1.dp,
                    color = when {
                        area?.confirmed == true -> PhotonCyan
                        area?.cutOriginal == true -> PhotonAmber
                        else -> StudioBorderAccent
                    },
                    shape = barShape,
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (area != null && area.confirmed) {
                // Phase 2: Confirmed Area Options bar!
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "✓ ${tr("Área confirmada")} · ↔${area.width} × ↕${area.height} px",
                        style = MaterialTheme.typography.labelMedium,
                        color = PhotonCyan,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        AreaActionChip(
                            label = tr("Editar marco"),
                            icon = Icons.Filled.Edit,
                            accent = StudioOnSurfaceMuted,
                            selected = false,
                            testTag = "btn_area_reopen_frame",
                            onClick = { viewModel.reopenAreaSelectionFrame() },
                        )
                        AreaActionChip(
                            label = tr("Cerrar"),
                            icon = Icons.Filled.Close,
                            accent = PhotonRose,
                            selected = false,
                            testTag = "btn_area_clear",
                            onClick = { viewModel.clearAreaSelection() },
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AreaActionChip(
                        label = tr("Estirar / Achicar"),
                        icon = Icons.Filled.OpenWith,
                        accent = PhotonAmber,
                        selected = true,
                        testTag = "btn_area_stretch_shrink",
                        onClick = { viewModel.startAreaStretchShrinkBgPick() },
                    )
                    AreaActionChip(
                        label = tr("Capturar Pattern"),
                        icon = Icons.Filled.GridView,
                        accent = PhotonEmerald,
                        selected = true,
                        testTag = "btn_area_capture_pattern",
                        onClick = { viewModel.requestCaptureAreaToPattern() },
                    )
                    AreaActionChip(
                        label = tr("Quitar pas/ag"),
                        icon = Icons.Filled.UnfoldLess,
                        accent = PhotonFuchsia,
                        selected = true,
                        testTag = "btn_area_remove_knit",
                        onClick = { viewModel.openRemoveCoursesNeedlesDialog(area) },
                    )
                    AreaActionChip(
                        label = tr("Doble espejo"),
                        icon = Icons.Filled.Flip,
                        accent = PhotonCyan,
                        selected = true,
                        testTag = "btn_area_double_mirror",
                        onClick = { viewModel.startDoubleMirrorColorPick(area.y to area.bottom) },
                    )
                    AreaActionChip(
                        label = tr("Copiar → Capa"),
                        icon = Icons.Filled.ContentCopy,
                        accent = PhotonCyan,
                        selected = false,
                        testTag = "btn_area_copy_layer",
                        onClick = { viewModel.materializeConfirmedAreaAsLayer(cutOriginal = false) },
                    )
                    AreaActionChip(
                        label = tr("Cortar → Capa"),
                        icon = Icons.Filled.ContentCut,
                        accent = PhotonAmber,
                        selected = false,
                        testTag = "btn_area_cut_layer",
                        onClick = { viewModel.materializeConfirmedAreaAsLayer(cutOriginal = true) },
                    )
                    AreaActionChip(
                        label = tr("Espejo H"),
                        photonKind = PhotonActionIconKind.MIRROR_H,
                        accent = PhotonEmerald,
                        selected = false,
                        testTag = "btn_area_flip_h",
                        onClick = { viewModel.transformAreaSelection(StudioViewModel.AreaTransformAction.FLIP_H) },
                    )
                    AreaActionChip(
                        label = tr("Espejo V"),
                        photonKind = PhotonActionIconKind.MIRROR_V,
                        accent = PhotonEmerald,
                        selected = false,
                        testTag = "btn_area_flip_v",
                        onClick = { viewModel.transformAreaSelection(StudioViewModel.AreaTransformAction.FLIP_V) },
                    )
                    AreaActionChip(
                        label = tr("Rotar 90°"),
                        photonKind = PhotonActionIconKind.ROTATE_90,
                        accent = PhotonCyan,
                        selected = false,
                        testTag = "btn_area_rotate_90",
                        onClick = { viewModel.transformAreaSelection(StudioViewModel.AreaTransformAction.ROTATE_90) },
                    )
                    AreaActionChip(
                        label = tr("Recortar"),
                        icon = Icons.Filled.Crop,
                        accent = PhotonEmerald,
                        selected = false,
                        testTag = "btn_area_crop_canvas",
                        onClick = {
                            viewModel.openCropDialog(
                                initialBounds = CropBounds(
                                    left = area.x,
                                    top = area.y,
                                    right = area.x + area.width,
                                    bottom = area.y + area.height,
                                )
                            )
                        },
                    )
                }
            } else {
                // Phase 1: Frame adjustment bar (Full area, Full width, Full height, WxH editor, Confirm!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AreaActionChip(
                        label = tr("Área entera"),
                        photonKind = PhotonActionIconKind.FULL_AREA,
                        accent = PhotonEmerald,
                        selected = area != null && area.width == state.canvasWidth && area.height == state.canvasHeight,
                        testTag = "btn_area_select_all",
                        onClick = { viewModel.selectEntireCanvasArea() },
                    )
                    AreaActionChip(
                        label = tr("A todo lo ancho"),
                        icon = Icons.Filled.SwapHoriz,
                        accent = PhotonCyan,
                        selected = area != null && area.width == state.canvasWidth && area.height < state.canvasHeight,
                        testTag = "btn_area_full_width",
                        onClick = { viewModel.extendAreaSelectionFullWidth() },
                    )
                    AreaActionChip(
                        label = tr("A todo lo largo"),
                        icon = Icons.Filled.Height,
                        accent = PhotonCyan,
                        selected = area != null && area.height == state.canvasHeight && area.width < state.canvasWidth,
                        testTag = "btn_area_full_height",
                        onClick = { viewModel.extendAreaSelectionFullHeight() },
                    )

                    if (area != null) {
                        AreaActionChip(
                            label = "${area.width}×${area.height} px",
                            icon = Icons.Filled.Tune,
                            accent = PhotonCyan,
                            selected = showPrecisionEditor,
                            testTag = "btn_area_precision_toggle",
                            onClick = { showPrecisionEditor = !showPrecisionEditor },
                        )
                        AreaActionChip(
                            label = tr("Confirmar"),
                            icon = Icons.Filled.Check,
                            accent = PhotonEmerald,
                            selected = true,
                            testTag = "btn_area_confirm_inline",
                            onClick = { viewModel.confirmAreaSelection() },
                        )
                        AreaActionChip(
                            label = tr("Quitar"),
                            icon = Icons.Filled.Close,
                            accent = PhotonRose,
                            selected = false,
                            testTag = "btn_area_clear",
                            onClick = { viewModel.clearAreaSelection() },
                        )
                    } else {
                        Text(
                            text = tr("Arrastra o elige ancho/largo"),
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioOnSurfaceMuted,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                        AreaActionChip(
                            label = tr("Cerrar"),
                            icon = Icons.Filled.Close,
                            accent = PhotonRose,
                            selected = false,
                            testTag = "btn_area_exit_tool",
                            onClick = { viewModel.setTool(DrawTool.SELECT) },
                        )
                    }
                }
            }

            // Row 1B: Ajuste numérico exacto al píxel de los 4 lados de la selección (evita saltos al soltar el dedo)
            if (area != null && showPrecisionEditor && !area.confirmed) {
                val left = area.x
                val top = area.y
                val right = (area.x + area.width).coerceAtMost(state.canvasWidth)
                val bottom = (area.y + area.height).coerceAtMost(state.canvasHeight)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CropEdgeNumericRow(
                        label = tr("Izquierda (X1)"),
                        value = left,
                        maxValue = right - 1,
                        onChange = { nl -> viewModel.setExactAreaSelectionBounds(nl, top, right, bottom) },
                    )
                    CropEdgeNumericRow(
                        label = tr("Arriba (Y1)"),
                        value = top,
                        maxValue = bottom - 1,
                        onChange = { nt -> viewModel.setExactAreaSelectionBounds(left, nt, right, bottom) },
                    )
                    CropEdgeNumericRow(
                        label = tr("Derecha (X2)"),
                        value = right,
                        minValue = left + 1,
                        maxValue = state.canvasWidth,
                        onChange = { nr -> viewModel.setExactAreaSelectionBounds(left, top, nr, bottom) },
                    )
                    CropEdgeNumericRow(
                        label = tr("Abajo (Y2)"),
                        value = bottom,
                        minValue = top + 1,
                        maxValue = state.canvasHeight,
                        onChange = { nb -> viewModel.setExactAreaSelectionBounds(left, top, right, nb) },
                    )
                }
            }

            // Row 2: Single-Color Transparency Filter ("todo transparente menos el corte")
            if (area != null) {
                val filterColors = rememberColorChipList(
                    detected = area.detectedColors,
                    activeColorIdx = state.colorIdx,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = tr("VISIBLE:"),
                        style = MaterialTheme.typography.labelSmall,
                        color = PhotonCyan,
                        modifier = Modifier.padding(end = 2.dp),
                    )
                    FilterColorPill(
                        label = tr("Todos"),
                        swatch = null,
                        selected = area.keepOnlyColorIdx == null,
                        testTag = "btn_area_filter_all",
                        onClick = { viewModel.setAreaKeepOnlyColor(null) },
                    )
                    for (ci in filterColors) {
                        val swatchColor = PhotonPalette.rgbColorFromPalette(viewModel.palette, ci)
                        val isActive = ci == state.colorIdx
                        FilterColorPill(
                            label = if (isActive) "${tr("Solo")} #$ci ★" else "${tr("Solo")} #$ci",
                            swatch = swatchColor,
                            selected = area.keepOnlyColorIdx == ci,
                            testTag = "btn_area_filter_$ci",
                            onClick = {
                                val next = if (area.keepOnlyColorIdx == ci) null else ci
                                viewModel.setAreaKeepOnlyColor(next)
                            },
                        )
                    }
                }
            }
        }
    }
}

private fun rememberColorChipList(detected: List<Int>, activeColorIdx: Int): List<Int> {
    val out = LinkedHashSet<Int>()
    out.add(activeColorIdx)
    for (ci in detected) out.add(ci)
    return out.toList().take(10)
}

@Composable
private fun AreaActionChip(
    label: String,
    icon: ImageVector? = null,
    photonKind: PhotonActionIconKind? = null,
    accent: Color,
    selected: Boolean,
    testTag: String,
    iconRotation: Float = 0f,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(5.dp)
    val bg = when {
        selected && accent == PhotonAmber -> PhotonAmberContainer
        selected && accent == PhotonEmerald -> PhotonEmeraldContainer
        selected -> PhotonCyanContainer
        else -> StudioBackground
    }
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = bg,
        border = BorderStroke(1.dp, if (selected) accent else StudioBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (photonKind != null) {
                PhotonActionIcon(kind = photonKind, size = 16.dp)
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier
                        .size(15.dp)
                        .rotate(iconRotation),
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
private fun FilterColorPill(
    label: String,
    swatch: Color?,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(7.dp)
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(shape)
            .background(if (selected) PhotonEmeraldContainer else StudioBackground)
            .border(
                width = if (selected) 1.3.dp else 1.dp,
                color = if (selected) PhotonEmerald else StudioBorder,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (swatch != null) {
            Box(
                modifier = Modifier
                    .size(13.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(swatch)
                    .border(1.dp, StudioOnSurface.copy(alpha = 0.65f), RoundedCornerShape(3.dp)),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) StudioOnSurface else StudioOnSurfaceMuted,
            maxLines = 1,
        )
    }
}
