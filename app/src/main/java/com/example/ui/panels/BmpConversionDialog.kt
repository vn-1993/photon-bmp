package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.PhotonPalette
import com.example.i18n.tr
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.PhotonAmber
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonCyanContainer
import com.example.ui.theme.PhotonEmerald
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

private val CONV_COLOR_COUNT_PRESETS = listOf(2, 3, 4, 5, 6, 8, 12)

/**
 * Flujo v5 «Convertir a BMP»: vista previa cuantizada a la paleta Photon del
 * modo activo (TOP2/EVO) con zoom de inspección, agrupación manual de colores,
 * sliders de brillo (luces) y sombras pre-cuantización, limpieza de motas con
 * el algoritmo validado y suavizado de bordes casi-vectorizado. Al confirmar,
 * el resultado queda como lienzo base del estudio.
 */
@Composable
fun BmpConversionDialog(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    val conv = state.conversionUi ?: return
    val draft = conv.draft
    val context = LocalContext.current

    var editingSlotId by remember(draft.sourceName, draft.slots.size) { mutableIntStateOf(-1) }
    var widthText by remember(draft.sourceName) { mutableStateOf(draft.targetWidth.toString()) }
    var heightText by remember(draft.sourceName) { mutableStateOf(draft.targetHeight.toString()) }
    var brightnessF by remember(conv.brightness, draft.sourceName) { mutableFloatStateOf(conv.brightness.toFloat()) }
    var shadowsF by remember(conv.shadows, draft.sourceName) { mutableFloatStateOf(conv.shadows.toFloat()) }

    Dialog(
        onDismissRequest = { viewModel.dismissConversion() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.97f)
                .fillMaxHeight(0.95f)
                .testTag("conversion_dialog"),
            shape = RoundedCornerShape(12.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorderAccent),
            shadowElevation = 20.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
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
                                .background(PhotonMagenta),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Convertir a BMP Photon"),
                                style = MaterialTheme.typography.titleLarge,
                                color = StudioOnSurface,
                            )
                            Text(
                                text = "${draft.sourceName} · ${draft.rawWidth}×${draft.rawHeight}px · " +
                                    if (draft.isNative8BitBmp) {
                                        "BMP 8-bit nativo (índices exactos)"
                                    } else {
                                        "Paleta ${state.paletteMode.name} · Pellizca para hacer zoom y revisar defectos"
                                    },
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioOnSurfaceMuted,
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.dismissConversion() }) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar", tint = StudioOnSurfaceMuted)
                    }
                }

                if (conv.working) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = PhotonCyan,
                    )
                }

                HorizontalDivider(color = StudioBorderSubtle)

                // Vista previa con zoom (pinch + pan, doble toque = restablecer, ⤢ = pantalla completa)
                ZoomableBitmapPreview(
                    bitmap = conv.previewBitmap,
                    previewKey = draft.sourceName + draft.slots.size.toString(),
                    contentDescription = "Vista previa de la conversión",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // BMP nativo: abrir directo sin reconvertir
                    if (draft.isNative8BitBmp && conv.sourceUriString != null) {
                        Button(
                            onClick = { viewModel.openDirectFromConversion(context.contentResolver) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PhotonCyanContainer,
                                contentColor = StudioOnSurface,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_conv_open_direct"),
                        ) {
                            Text(tr("Abrir directo (BMP nativo, sin reconvertir)"))
                        }
                        Text(
                            text = tr("O ajusta grupos/limpieza abajo y usa «Usar como lienzo» para guardar una copia reconvertida."),
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioOnSurfaceMuted,
                        )
                    }

                    // Cuantización: nitidez + número de colores (solo no nativos)
                    if (!draft.isNative8BitBmp && draft.rawPixelsArgb != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StudioBackground,
                            border = BorderStroke(1.dp, StudioBorder),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(enabled = !conv.working) {
                                            viewModel.reprocessConversion(draft.maxColors, !draft.enhanceEnabled)
                                        },
                                ) {
                                    Checkbox(
                                        checked = draft.enhanceEnabled,
                                        onCheckedChange = {
                                            viewModel.reprocessConversion(draft.maxColors, it)
                                        },
                                        enabled = !conv.working,
                                        colors = CheckboxDefaults.colors(checkedColor = PhotonCyan),
                                    )
                                    Text(
                                        text = tr("Mejorar nitidez y limpiar ruido (anti-JPEG)"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Text(
                                        text = tr("Colores:"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    for (cnt in CONV_COLOR_COUNT_PRESETS) {
                                        val sel = draft.maxColors == cnt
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
                                                .clickable(enabled = !conv.working) {
                                                    editingSlotId = -1
                                                    viewModel.reprocessConversion(cnt, draft.enhanceEnabled)
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "$cnt",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (sel) PhotonCyan else MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }

                                // Brillo (luces) y Sombras
                                ToneSliderRow(
                                    label = tr("Brillo · limpia claros contaminados de oscuros"),
                                    value = brightnessF,
                                    enabled = !conv.working,
                                    onValueChange = { brightnessF = it },
                                    onValueChangeFinished = {
                                        viewModel.setConversionTone(brightnessF.roundToInt(), shadowsF.roundToInt())
                                    },
                                )
                                ToneSliderRow(
                                    label = tr("Sombras · limpia oscuros contaminados de claros"),
                                    value = shadowsF,
                                    enabled = !conv.working,
                                    onValueChange = { shadowsF = it },
                                    onValueChangeFinished = {
                                        viewModel.setConversionTone(brightnessF.roundToInt(), shadowsF.roundToInt())
                                    },
                                )
                            }
                        }
                    }

                    // Limpieza profesional sobre los índices ya cuantizados
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StudioBackground,
                        border = BorderStroke(1.dp, StudioBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = tr("LIMPIEZA PROFESIONAL"),
                                style = MaterialTheme.typography.titleSmall,
                                color = PhotonCyan,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.applyConversionSpeckleClean() },
                                    enabled = !conv.working,
                                    border = BorderStroke(1.dp, StudioBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("btn_conv_speckles"),
                                ) {
                                    Text(tr("Limpiar motas"), color = PhotonAmber)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.applyConversionEdgeSmooth() },
                                    enabled = !conv.working,
                                    border = BorderStroke(1.dp, StudioBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("btn_conv_smooth"),
                                ) {
                                    Text(tr("Suavizar bordes"), color = PhotonAmber)
                                }
                            }
                            OutlinedButton(
                                onClick = { viewModel.startVectorizeFromConversion() },
                                enabled = !conv.working,
                                border = BorderStroke(1.dp, PhotonCyan),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("btn_conv_vectorize"),
                            ) {
                                Text(tr("Vectorizar como CorelDRAW (PowerTRACE)…"), color = PhotonCyan)
                            }
                            val label = conv.lastCleanupLabel
                            if (label != null) {
                                Text(
                                    text = "$label: ${conv.lastCleanupChanged} px corregidos (puedes repetir)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioOnSurfaceMuted,
                                )
                            }
                            Text(
                                text = tr("Las motas absorben solo píxeles aislados; la textura (canalé, malla, puntillismo) no se toca."),
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioOnSurfaceMuted,
                            )
                        }
                    }

                    // Tamaño destino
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
                                    viewModel.updateConversionTargetDimensions(w, heightText.toIntOrNull() ?: draft.targetHeight)
                                }
                            },
                            label = { Text(tr("Ancho (agujas)")) },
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
                                    viewModel.updateConversionTargetDimensions(widthText.toIntOrNull() ?: draft.targetWidth, h)
                                }
                            },
                            label = { Text(tr("Alto (pasadas)")) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            textStyle = MaterialTheme.typography.labelMedium,
                        )
                    }

                    // Grupos de color: seleccionar para unir + cambiar índice Photon
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${tr("GRUPOS DE COLOR")} (${draft.slots.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = PhotonCyan,
                        )
                        if (conv.selectedSlotIds.size >= 2) {
                            Button(
                                onClick = { viewModel.mergeSelectedConversionSlots() },
                                enabled = !conv.working,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PhotonCyanContainer,
                                    contentColor = StudioOnSurface,
                                ),
                                modifier = Modifier.testTag("btn_conv_merge"),
                            ) {
                                Text(tr("Unir ${conv.selectedSlotIds.size} grupos"))
                            }
                        }
                    }
                    Text(
                        text = tr("Marca la casilla de 2 o más grupos parecidos y únelos en uno solo; toca el color Photon para cambiar su índice destino."),
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioOnSurfaceMuted,
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (slot in draft.slots) {
                            val mappedColor = PhotonPalette.colorForIndex(slot.mappedPhotonIdx)
                            val isPicking = editingSlotId == slot.slotId
                            val isSelected = slot.slotId in conv.selectedSlotIds
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StudioSurfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (isPicking || isSelected) PhotonCyan else StudioBorder,
                                ),
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Checkbox(
                                            checked = isSelected,
                                            onCheckedChange = {
                                                viewModel.toggleConversionSlotSelection(slot.slotId)
                                            },
                                            colors = CheckboxDefaults.colors(checkedColor = PhotonCyan),
                                            modifier = Modifier.testTag("chk_conv_slot_${slot.slotId}"),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    if (slot.sourceArgb == 0) Color.White
                                                    else Color(slot.sourceArgb)
                                                )
                                                .border(1.dp, StudioBorder, RoundedCornerShape(6.dp)),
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
                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(RoundedCornerShape(5.dp))
                                                    .background(mappedColor.composeColor)
                                                    .border(1.dp, StudioBorder, RoundedCornerShape(5.dp)),
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${tr(mappedColor.name)} · idx ${mappedColor.idx}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text(
                                                    text = "${slot.pixelPercent.roundToInt()}% ${tr("del área")}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                    if (isPicking) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        CompactPhotonSwatchPicker(
                                            selectedIdx = slot.mappedPhotonIdx,
                                            onPick = { chosenIdx ->
                                                viewModel.updateConversionSlotColor(slot.slotId, chosenIdx)
                                                editingSlotId = -1
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                }

                HorizontalDivider(color = StudioBorder)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { viewModel.dismissConversion() },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, StudioBorder),
                    ) {
                        Text(tr("Cancelar"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(
                        onClick = { viewModel.commitConversionToBase() },
                        enabled = !conv.working,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PhotonEmerald,
                            contentColor = StudioOnPrimary,
                        ),
                        modifier = Modifier
                            .weight(1.5f)
                            .testTag("btn_commit_conversion"),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("Usar como lienzo"))
                    }
                }
            }
        }
    }
}

@Composable
private fun ToneSliderRow(
    label: String,
    value: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "${value.roundToInt()}",
                style = MaterialTheme.typography.labelMedium,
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
        )
    }
}
