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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Tune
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
import com.example.ui.theme.PhotonRose
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderAccent
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceMuted

/**
 * Contextual Area Selection bar shown directly above the bottom dock when
 * [DrawTool.AREA_SELECT] is active or an [AreaSelectionRect] is present.
 *
 * Supports:
 * - 1-tap "Área entera" (select full canvas)
 * - Copy mode (default) vs Cut-to-Transparent mode (2s hold or tap toggle)
 * - Single-color transparency filter ("todo transparente menos [color]")
 * - Instant Mirror H / Mirror V / Rotate 90° acting just like moving (copy or cut)
 */
@Composable
fun InlineAreaSelectionBar(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    if (state.aligningOverlay != null) return
    val area = state.areaSelection
    if (area == null && state.tool != DrawTool.AREA_SELECT) return
    if (area != null && state.areaTargetMode == AreaTargetMode.FLOATING_LAYERS) return
    var showPrecisionEditor by remember { mutableStateOf(false) }

    val barShape = RoundedCornerShape(12.dp)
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
                    width = 1.dp,
                    color = if (area?.cutOriginal == true) PhotonAmber else StudioBorderAccent,
                    shape = barShape,
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Row 1: Full-Area button, Copy/Cut indicator, and instant Mirror/Rotate transforms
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
                    AreaActionChip(
                        label = if (area.cutOriginal) tr("CORTE (transp.)") else tr("COPIA (mantiene)"),
                        icon = if (area.cutOriginal) Icons.Filled.ContentCut else Icons.Filled.ContentCopy,
                        accent = if (area.cutOriginal) PhotonAmber else PhotonCyan,
                        selected = true,
                        testTag = "btn_area_toggle_cut",
                        onClick = { viewModel.toggleAreaCutMode() },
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
                        label = tr("Quitar"),
                        icon = Icons.Filled.Close,
                        accent = PhotonRose,
                        selected = false,
                        testTag = "btn_area_clear",
                        onClick = { viewModel.clearAreaSelection() },
                    )
                } else {
                    Text(
                        text = tr("Arrastra en el lienzo o pulsa Área entera"),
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

            // Row 1B: Ajuste numérico exacto al píxel de los 4 lados de la selección (evita saltos al soltar el dedo)
            if (area != null && showPrecisionEditor) {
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
