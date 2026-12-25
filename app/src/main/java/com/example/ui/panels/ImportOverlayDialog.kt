package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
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
import kotlin.math.min
import kotlin.math.roundToInt

private val COLOR_COUNT_PRESETS = listOf(2, 3, 4, 5, 6, 8, 12)

/**
 * Mini Import Studio panel opened whenever importing an image (PNG, JPG, BMP) on top of the base BMP.
 * Supports non-BMP image enhancement & color reduction, per-color Photon remapping, per-color transparency,
 * and exact target dimensions before placing on the canvas.
 */
@Composable
fun ImportOverlayDialog(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    val ui = state.importOverlayUi ?: return
    val draft = ui.draft

    var editingSlotId by remember(draft.slots.size) { mutableIntStateOf(-1) }
    var widthText by remember(draft.sourceName) { mutableStateOf(draft.targetWidth.toString()) }
    var heightText by remember(draft.sourceName) { mutableStateOf(draft.targetHeight.toString()) }

    Dialog(
        onDismissRequest = { viewModel.dismissImportOverlayDialog() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f),
            shape = RoundedCornerShape(12.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorderAccent),
            shadowElevation = 20.dp,
        ) {
            Column(modifier = Modifier.fillMaxHeight()) {
                // CAD Elevated Header Band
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
                                text = if (ui.editingExistingOverlayId != null) {
                                    tr("Colores y Tamaño de Imagen")
                                } else {
                                    tr("Importar Encima del BMP")
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = StudioOnSurface,
                            )
                            Text(
                                text = "${draft.sourceName} · ${draft.rawWidth}×${draft.rawHeight}px" +
                                    if (draft.isNative8BitBmp) " (BMP 8-bit)" else " (Convertido a Photon)",
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioOnSurfaceMuted,
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.dismissImportOverlayDialog() }) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar", tint = StudioOnSurfaceMuted)
                    }
                }

                HorizontalDivider(color = StudioBorderSubtle)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // 1. Live Preview over Checkerboard (shows exact transparency!)
                    // v6: ahora con zoom (pinch + pan + pantalla completa), antes era fijo.
                    ZoomableBitmapPreview(
                        bitmap = ui.previewBitmap,
                        previewKey = "import_${draft.sourceName}",
                        contentDescription = "Vista previa de la imagen a importar",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp),
                    )

                    // 2. Dimensions Input (Ancho x Alto in needles / courses)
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
                                    viewModel.updateImportTargetDimensions(w, heightText.toIntOrNull() ?: draft.targetHeight)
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
                                    viewModel.updateImportTargetDimensions(widthText.toIntOrNull() ?: draft.targetWidth, h)
                                }
                            },
                            label = { Text(tr("Alto (pasadas)")) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            textStyle = MaterialTheme.typography.labelMedium,
                        )
                    }

                    // 3. Non-BMP Enhancement & Quantization Color Count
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
                                        .clickable {
                                            viewModel.reprocessImportOverlay(draft.maxColors, !draft.enhanceEnabled)
                                        },
                                ) {
                                    Checkbox(
                                        checked = draft.enhanceEnabled,
                                        onCheckedChange = {
                                            viewModel.reprocessImportOverlay(draft.maxColors, it)
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = PhotonCyan),
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.AutoFixHigh,
                                        contentDescription = null,
                                        tint = PhotonAmber,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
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
                                    for (cnt in COLOR_COUNT_PRESETS) {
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
                                                .clickable {
                                                    editingSlotId = -1
                                                    viewModel.reprocessImportOverlay(cnt, draft.enhanceEnabled)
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
                            }
                        }
                    }

                    // 4. Detected Colors List with Photon Mapping & Per-Color Transparency Toggle
                    Text(
                        text = "${tr("COLORES DETECTADOS")} (${draft.slots.size}) — ${tr("Toca para cambiar color o hacer transparente")}",
                        style = MaterialTheme.typography.titleSmall,
                        color = PhotonCyan,
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (slot in draft.slots) {
                            val mappedColor = PhotonPalette.colorForIndex(slot.mappedPhotonIdx)
                            val isPicking = editingSlotId == slot.slotId
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (slot.transparent) StudioBackground.copy(alpha = 0.55f) else StudioSurfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (isPicking) PhotonCyan else StudioBorder,
                                ),
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        // Original swatch
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    if (slot.sourceArgb == 0) Color.Transparent
                                                    else Color(slot.sourceArgb)
                                                )
                                                .border(1.dp, StudioBorder, RoundedCornerShape(6.dp)),
                                        )

                                        // Arrow + Mapped Photon Color Chip (clickable to remap)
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
                                                    .background(
                                                        if (slot.transparent) Color.Transparent
                                                        else mappedColor.composeColor
                                                    )
                                                    .border(1.dp, StudioBorder, RoundedCornerShape(5.dp)),
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (slot.transparent) {
                                                        tr("Transparente")
                                                    } else {
                                                        "${tr(mappedColor.name)} · idx ${mappedColor.idx}"
                                                    },
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = if (slot.transparent) {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                )
                                                Text(
                                                    text = "${slot.pixelPercent.roundToInt()}% ${tr("del área")}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }

                                        // Transparency toggle button
                                        IconButton(
                                            onClick = { viewModel.toggleImportSlotTransparency(slot.slotId) },
                                            modifier = Modifier.testTag("btn_slot_transparent_${slot.slotId}"),
                                        ) {
                                            Icon(
                                                imageVector = if (slot.transparent) {
                                                    Icons.Filled.VisibilityOff
                                                } else {
                                                    Icons.Filled.Visibility
                                                },
                                                contentDescription = if (slot.transparent) "Hacer visible" else "Hacer transparente",
                                                tint = if (slot.transparent) PhotonAmber else PhotonCyan,
                                            )
                                        }
                                    }

                                    if (isPicking) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        CompactPhotonSwatchPicker(
                                            selectedIdx = slot.mappedPhotonIdx,
                                            onPick = { chosenIdx ->
                                                viewModel.updateImportSlotColor(slot.slotId, chosenIdx)
                                                editingSlotId = -1
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = StudioBorder)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { viewModel.dismissImportOverlayDialog() },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, StudioBorder),
                    ) {
                        Text(tr("Cancelar"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(
                        onClick = { viewModel.commitImportOverlay() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PhotonEmerald,
                            contentColor = StudioOnPrimary,
                        ),
                        modifier = Modifier
                            .weight(1.5f)
                            .testTag("btn_commit_import_overlay"),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (ui.editingExistingOverlayId != null) tr("Guardar cambios")
                            else tr("Colocar en lienzo")
                        )
                    }
                }
            }
        }
    }
}
