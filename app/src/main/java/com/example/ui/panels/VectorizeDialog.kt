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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.PhotonPalette
import com.example.engine.TracePreset
import com.example.engine.TracePreviewMode
import com.example.i18n.AppTranslations
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.studio.VectorizeSourceKind
import com.example.ui.theme.PhotonAmber
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonCyanContainer
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.PhotonFuchsia
import com.example.ui.theme.PhotonMagenta
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderAccent
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioOnPrimary
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceMuted
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceVariant
import kotlin.math.roundToInt

private val TRACE_COLOR_PRESETS = listOf(2, 3, 4, 5, 6, 8, 12)

/**
 * Selector rápido que aparece al pulsar «Vectorizar»: permite vectorizar el lienzo actual
 * o abrir una imagen externa (PNG/JPG/BMP) al estilo CorelDRAW PowerTRACE.
 */
@Composable
fun VectorizeSourcePickerDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onVectorizeCurrentCanvas: () -> Unit,
    onPickImageToVectorize: () -> Unit,
) {
    if (!visible) return
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        title = {
            Text(
                text = tr("Vectorizar (PowerTRACE)"),
                style = MaterialTheme.typography.titleLarge,
                color = StudioOnSurface,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = tr("Convierte mapas de bits a curvas Bézier cúbicas suaves (como CorelDRAW): control de detalle, suavizado, esquinas, eliminación de fondo y exportación SVG o BMP limpio."),
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioOnSurfaceMuted,
                )
                Button(
                    onClick = onPickImageToVectorize,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PhotonCyan,
                        contentColor = StudioOnPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_vectorize_pick_image"),
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(tr("Vectorizar imagen (PNG / JPG / BMP)…"))
                }
                Button(
                    onClick = onVectorizeCurrentCanvas,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PhotonCyanContainer,
                        contentColor = StudioOnSurface,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_vectorize_current_canvas"),
                ) {
                    Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(tr("Vectorizar lienzo actual"))
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancelar"), color = StudioOnSurfaceMuted)
            }
        },
    )
}

/**
 * Estudio completo de Vectorización estilo CorelDRAW PowerTRACE («Vectorización por contorno»):
 * - Vista previa ampliable con zoom en 4 modos: Antes/Después, Resultado, Líneas (Nodos), Original
 * - Presets CorelDRAW: Logotipo, Logo detallado, Clipart, Dibujo lineal, Alta calidad
 * - Controles de Detalle, Suavizado, Suavizado de esquinas, Eliminar color de fondo y Anti-JPEG
 * - Pestaña de Colores Photon: reducir cantidad, fusionar colores similares, ocultar o cambiar índice
 * - Salida: Insertar vectores editables en lienzo, Aplicar a BMP limpio (0 AA) o Exportar .SVG
 */
@Composable
fun VectorizeDialog(
    state: StudioUiState,
    viewModel: StudioViewModel,
    onExportSvgClick: () -> Unit,
) {
    val ui = state.vectorizeUi ?: return
    val draft = ui.draft
    val params = ui.params
    val trace = ui.traceResult

    var activeTab by remember(draft.sourceName) { mutableIntStateOf(0) } // 0 = Configuración, 1 = Colores
    var editingSlotId by remember(draft.sourceName, draft.slots.size) { mutableIntStateOf(-1) }
    var detailF by remember(params.detail, draft.sourceName) { mutableFloatStateOf(params.detail.toFloat()) }
    var smoothF by remember(params.smoothing, draft.sourceName) { mutableFloatStateOf(params.smoothing.toFloat()) }
    var cornerF by remember(params.cornerSmoothness, draft.sourceName) { mutableFloatStateOf(params.cornerSmoothness.toFloat()) }
    var widthText by remember(draft.sourceName) { mutableStateOf(draft.targetWidth.toString()) }
    var heightText by remember(draft.sourceName) { mutableStateOf(draft.targetHeight.toString()) }

    Dialog(
        onDismissRequest = { viewModel.dismissVectorizeDialog() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.97f)
                .fillMaxHeight(0.96f)
                .testTag("vectorize_dialog"),
            shape = RoundedCornerShape(12.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorderAccent),
            shadowElevation = 20.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header estilo CorelDRAW PowerTRACE
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioSurfaceElevated)
                        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(28.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(PhotonCyan),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Vectorizar · PowerTRACE"),
                                style = MaterialTheme.typography.titleLarge,
                                color = StudioOnSurface,
                            )
                            val statsText = if (trace != null) {
                                "${trace.layers.size} ${tr("Colores").lowercase()} · ${trace.totalCurves} · ${trace.elapsedMs}ms"
                            } else {
                                tr("Calculando contornos Bézier…")
                            }
                            Text(
                                text = "${draft.sourceName} · $statsText",
                                style = MaterialTheme.typography.bodySmall,
                                color = PhotonCyan,
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.dismissVectorizeDialog() }) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar", tint = StudioOnSurfaceMuted)
                    }
                }

                if (ui.working) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = PhotonCyan)
                }

                HorizontalDivider(color = StudioBorderSubtle)

                // Selector de modo de vista previa (Resultado / Antes-Después / Líneas / Original)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (mode in TracePreviewMode.entries) {
                        val sel = ui.previewMode == mode
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (sel) PhotonCyanContainer else StudioSurfaceVariant)
                                .border(
                                    1.dp,
                                    if (sel) PhotonCyan else StudioBorder,
                                    RoundedCornerShape(7.dp),
                                )
                                .clickable { viewModel.setVectorizePreviewMode(mode) }
                                .testTag("btn_trace_view_${mode.name.lowercase()}")
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = tr(mode.label),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (sel) PhotonCyan else StudioOnSurface,
                            )
                        }
                    }
                }

                // Vista previa ampliable con zoom (pinch + pan + pantalla completa)
                val preview = ui.previewBitmap
                if (preview != null) {
                    ZoomableBitmapPreview(
                        bitmap = preview,
                        previewKey = "vec_${draft.sourceName}",
                        contentDescription = "Vista previa de vectorización",
                        showCheckerboard = ui.previewMode != TracePreviewMode.WIREFRAME,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .padding(horizontal = 12.dp),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .padding(horizontal = 12.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioBackground)
                            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(tr("Trazando curvas Bézier…"), color = StudioOnSurfaceMuted)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Pestañas PowerTRACE: Configuración | Colores
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TraceTabButton(
                        label = tr("Configuración"),
                        selected = activeTab == 0,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tab_trace_settings"),
                        onClick = { activeTab = 0 },
                    )
                    TraceTabButton(
                        label = tr("Colores (${draft.slots.count { !it.transparent }}/${draft.slots.size})"),
                        selected = activeTab == 1,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tab_trace_colors"),
                        onClick = { activeTab = 1 },
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (activeTab == 0) {
                        // 1. Presets estilo CorelDRAW PowerTRACE
                        Text(
                            text = tr("TIPO DE VECTORIZACIÓN (COREL)"),
                            style = MaterialTheme.typography.titleSmall,
                            color = PhotonCyan,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            for (preset in TracePreset.entries) {
                                val sel = params.preset == preset
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (sel) PhotonCyanContainer else StudioSurfaceVariant)
                                        .border(
                                            1.dp,
                                            if (sel) PhotonCyan else StudioBorder,
                                            RoundedCornerShape(9.dp),
                                        )
                                        .clickable(enabled = !ui.working) {
                                            viewModel.applyVectorizePreset(preset)
                                        }
                                        .testTag("btn_trace_preset_${preset.name.lowercase()}")
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                ) {
                                    Text(
                                        text = tr(preset.label),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (sel) PhotonCyan else StudioOnSurface,
                                    )
                                    Text(
                                        text = tr(preset.subtitle),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StudioOnSurfaceMuted,
                                    )
                                }
                            }
                        }

                        // 2. Sliders clásicos de CorelDRAW: Detalle, Suavizado, Suavizado de esquinas
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StudioBackground,
                            border = BorderStroke(1.dp, StudioBorder),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                TraceSliderRow(
                                    label = tr("Detalle"),
                                    hint = tr("Conserva formas pequeñas y precisión del contorno"),
                                    value = detailF,
                                    enabled = !ui.working,
                                    testTag = "slider_trace_detail",
                                    onValueChange = { detailF = it },
                                    onValueChangeFinished = {
                                        viewModel.updateVectorizeSliders(
                                            detailF.roundToInt(),
                                            smoothF.roundToInt(),
                                            cornerF.roundToInt(),
                                        )
                                    },
                                )
                                TraceSliderRow(
                                    label = tr("Suavizado"),
                                    hint = tr("Elimina dientes de sierra y suaviza curvas Bézier"),
                                    value = smoothF,
                                    enabled = !ui.working,
                                    testTag = "slider_trace_smoothing",
                                    onValueChange = { smoothF = it },
                                    onValueChangeFinished = {
                                        viewModel.updateVectorizeSliders(
                                            detailF.roundToInt(),
                                            smoothF.roundToInt(),
                                            cornerF.roundToInt(),
                                        )
                                    },
                                )
                                TraceSliderRow(
                                    label = tr("Suavizado de esquinas"),
                                    hint = tr("Bajo = esquinas rectas vivas · Alto = esquinas redondeadas"),
                                    value = cornerF,
                                    enabled = !ui.working,
                                    testTag = "slider_trace_corners",
                                    onValueChange = { cornerF = it },
                                    onValueChangeFinished = {
                                        viewModel.updateVectorizeSliders(
                                            detailF.roundToInt(),
                                            smoothF.roundToInt(),
                                            cornerF.roundToInt(),
                                        )
                                    },
                                )
                            }
                        }

                        // 3. Opciones de fondo y limpieza
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StudioBackground,
                            border = BorderStroke(1.dp, StudioBorder),
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(enabled = !ui.working) {
                                            viewModel.toggleVectorizeRemoveBackground(!params.removeBackground)
                                        },
                                ) {
                                    Checkbox(
                                        checked = params.removeBackground,
                                        onCheckedChange = { viewModel.toggleVectorizeRemoveBackground(it) },
                                        enabled = !ui.working,
                                        colors = CheckboxDefaults.colors(checkedColor = PhotonCyan),
                                        modifier = Modifier.testTag("chk_trace_remove_bg"),
                                    )
                                    Text(
                                        text = tr("Eliminar color de fondo automáticamente"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StudioOnSurface,
                                    )
                                }
                                if (!draft.isNative8BitBmp && draft.rawPixelsArgb != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(enabled = !ui.working) {
                                                viewModel.reprocessVectorizeColors(params.maxColors, !params.enhance)
                                            },
                                    ) {
                                        Checkbox(
                                            checked = params.enhance,
                                            onCheckedChange = {
                                                viewModel.reprocessVectorizeColors(params.maxColors, it)
                                            },
                                            enabled = !ui.working,
                                            colors = CheckboxDefaults.colors(checkedColor = PhotonCyan),
                                        )
                                        Text(
                                            text = tr("Realzar bordes y limpiar ruido JPEG antes de vectorizar"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = StudioOnSurface,
                                        )
                                    }
                                }
                            }
                        }

                        // 4. Tamaño de salida (agujas × pasadas)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = widthText,
                                onValueChange = { v ->
                                    val clean = v.filter(Char::isDigit).take(4)
                                    widthText = clean
                                    clean.toIntOrNull()?.let { w ->
                                        viewModel.updateVectorizeTargetDimensions(
                                            w,
                                            heightText.toIntOrNull() ?: draft.targetHeight,
                                        )
                                    }
                                },
                                label = { Text(tr("Ancho salida (agujas)")) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                textStyle = MaterialTheme.typography.labelMedium,
                            )
                            OutlinedTextField(
                                value = heightText,
                                onValueChange = { v ->
                                    val clean = v.filter(Char::isDigit).take(4)
                                    heightText = clean
                                    clean.toIntOrNull()?.let { h ->
                                        viewModel.updateVectorizeTargetDimensions(
                                            widthText.toIntOrNull() ?: draft.targetWidth,
                                            h,
                                        )
                                    }
                                },
                                label = { Text(tr("Alto salida (pasadas)")) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                textStyle = MaterialTheme.typography.labelMedium,
                            )
                        }
                    } else {
                        // PESTAÑA COLORES (igual que PowerTRACE -> Colores)
                        if (!draft.isNative8BitBmp && draft.rawPixelsArgb != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    text = tr("N.º colores:"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StudioOnSurfaceMuted,
                                )
                                for (cnt in TRACE_COLOR_PRESETS) {
                                    val sel = params.maxColors == cnt
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (sel) PhotonCyanContainer else StudioSurfaceVariant)
                                            .border(
                                                1.dp,
                                                if (sel) PhotonCyan else StudioBorder,
                                                RoundedCornerShape(8.dp),
                                            )
                                            .clickable(enabled = !ui.working) {
                                                editingSlotId = -1
                                                viewModel.reprocessVectorizeColors(cnt, params.enhance)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "$cnt",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (sel) PhotonCyan else StudioOnSurface,
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "PALETA DE VECTORIZACIÓN (${state.paletteMode.name})",
                                style = MaterialTheme.typography.titleSmall,
                                color = PhotonCyan,
                            )
                            if (ui.selectedSlotIds.size >= 2) {
                                Button(
                                    onClick = { viewModel.mergeSelectedVectorizeSlots() },
                                    enabled = !ui.working,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PhotonCyanContainer,
                                        contentColor = StudioOnSurface,
                                    ),
                                    modifier = Modifier.testTag("btn_trace_merge_colors"),
                                ) {
                                    Text(tr("Fusionar ${ui.selectedSlotIds.size}"))
                                }
                            }
                        }
                        Text(
                            text = tr("Marca 2+ colores para fusionarlos, toca el ojo para ocultar/quitar fondo o toca el color Photon para cambiar su índice."),
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioOnSurfaceMuted,
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (slot in draft.slots) {
                                val mappedColor = PhotonPalette.colorForIndex(slot.mappedPhotonIdx)
                                val isPicking = editingSlotId == slot.slotId
                                val isSelected = slot.slotId in ui.selectedSlotIds
                                val isBg = ui.detectedBackgroundSlotId == slot.slotId
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = StudioSurfaceVariant,
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            isPicking || isSelected -> PhotonCyan
                                            slot.transparent -> StudioBorderSubtle
                                            else -> StudioBorder
                                        },
                                    ),
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Checkbox(
                                                checked = isSelected,
                                                onCheckedChange = {
                                                    viewModel.toggleVectorizeSlotSelection(slot.slotId)
                                                },
                                                colors = CheckboxDefaults.colors(checkedColor = PhotonCyan),
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(RoundedCornerShape(5.dp))
                                                    .background(
                                                        if (slot.sourceArgb == 0) Color.White
                                                        else Color(slot.sourceArgb)
                                                    )
                                                    .border(1.dp, StudioBorder, RoundedCornerShape(5.dp)),
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(StudioBackground)
                                                    .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        editingSlotId = if (isPicking) -1 else slot.slotId
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(18.dp)
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(
                                                            if (slot.transparent) Color.Transparent
                                                            else mappedColor.composeColor
                                                        )
                                                        .border(1.dp, StudioBorder, RoundedCornerShape(4.dp)),
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    val curLang = LocalAppLanguage.current
                                                    Text(
                                                        text = if (slot.transparent) {
                                                            tr("Eliminado / Transparente")
                                                        } else {
                                                            "${AppTranslations.translateColorName(mappedColor.name, curLang)} · idx ${mappedColor.idx}"
                                                        },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = if (slot.transparent) StudioOnSurfaceMuted else StudioOnSurface,
                                                    )
                                                    Text(
                                                        text = "${slot.pixelPercent.roundToInt()}%" +
                                                            if (isBg) " · Fondo detectado" else "",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isBg) PhotonAmber else StudioOnSurfaceMuted,
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = { viewModel.toggleVectorizeSlotTransparent(slot.slotId) },
                                                enabled = !ui.working,
                                            ) {
                                                Icon(
                                                    imageVector = if (slot.transparent) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                                    contentDescription = if (slot.transparent) "Mostrar color" else "Quitar color",
                                                    tint = if (slot.transparent) StudioOnSurfaceMuted else PhotonCyan,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                        if (isPicking) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            CompactPhotonSwatchPicker(
                                                selectedIdx = slot.mappedPhotonIdx,
                                                onPick = { chosenIdx ->
                                                    viewModel.updateVectorizeSlotColor(slot.slotId, chosenIdx)
                                                    editingSlotId = -1
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }

                HorizontalDivider(color = StudioBorder)

                // Barra de acciones finales: Exportar SVG + Aplicar a BMP limpio + Insertar Vectores
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onExportSvgClick,
                            enabled = !ui.working && trace != null && trace.layers.isNotEmpty(),
                            border = BorderStroke(1.dp, PhotonFuchsia),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_trace_export_svg"),
                        ) {
                            Icon(
                                Icons.Filled.Download,
                                contentDescription = null,
                                tint = PhotonFuchsia,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(tr("Exportar SVG"), color = PhotonFuchsia)
                        }
                        OutlinedButton(
                            onClick = { viewModel.commitVectorizeToBase() },
                            enabled = !ui.working && trace != null && trace.layers.isNotEmpty(),
                            border = BorderStroke(1.dp, PhotonMagenta),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_trace_to_base_bmp"),
                        ) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                tint = PhotonMagenta,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(tr("Usar como BMP"), color = PhotonMagenta)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.dismissVectorizeDialog() },
                            modifier = Modifier.weight(0.75f),
                            border = BorderStroke(1.dp, StudioBorder),
                        ) {
                            Text(tr("Cancelar"), color = StudioOnSurfaceMuted)
                        }
                        Button(
                            onClick = { viewModel.commitVectorizeAsObjects() },
                            enabled = !ui.working && trace != null && trace.layers.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PhotonEmerald,
                                contentColor = StudioOnPrimary,
                            ),
                            modifier = Modifier
                                .weight(1.5f)
                                .testTag("btn_trace_insert_vectors"),
                        ) {
                            Icon(Icons.Filled.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (ui.sourceKind == VectorizeSourceKind.EXISTING_OVERLAY) {
                                    tr("Reemplazar con Vectores")
                                } else {
                                    tr("Insertar Vectores")
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TraceTabButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) PhotonCyanContainer else StudioSurfaceVariant)
            .border(1.dp, if (selected) PhotonCyan else StudioBorder, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) PhotonCyan else StudioOnSurfaceMuted,
        )
    }
}

@Composable
private fun TraceSliderRow(
    label: String,
    hint: String,
    value: Float,
    enabled: Boolean,
    testTag: String,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = StudioOnSurface,
                )
                Text(
                    text = hint,
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioOnSurfaceMuted,
                )
            }
            Text(
                text = "${value.roundToInt()}",
                style = MaterialTheme.typography.titleSmall,
                color = PhotonCyan,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = 0f..100f,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = PhotonCyan,
                activeTrackColor = PhotonCyan,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}
