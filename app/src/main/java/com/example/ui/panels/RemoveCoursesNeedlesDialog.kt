package com.example.ui.panels

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.CanvasCropEngine
import com.example.engine.KnitRemoveAxis
import com.example.engine.KnitRemoveMode
import com.example.i18n.tr
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.PhotonAmber
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonCyanContainer
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.PhotonRose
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
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Herramienta visual y numérica **Quitar Pasadas y Agujas** (Remove Courses / Rows & Needles / Columns).
 * Permite:
 * - Quitar una banda contigua (`CONTIGUOUS_RANGE`) en Inicio, Centro, Final o cualquier posición exacta.
 * - Quitar pasadas/agujas distribuidas uniformemente (`EVENLY_DISTRIBUTED`) en todo el lienzo o en un rango.
 * - Previsualizar en vivo tanto la zona roja a eliminar como el resultado ya unido sin costura.
 */
@Composable
fun RemoveCoursesNeedlesDialog(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    val ui = state.removeKnitUi ?: return
    val canvasW = max(1, state.canvasWidth)
    val canvasH = max(1, state.canvasHeight)
    val totalLen = if (ui.axis == KnitRemoveAxis.COURSES_Y) canvasH else canvasW
    val maxRemovable = (totalLen - 2).coerceAtLeast(0)
    val unitLabel = if (ui.axis == KnitRemoveAxis.COURSES_Y) tr("pas") else tr("ag")

    val safeStart = ui.start.coerceIn(0, (totalLen - 1).coerceAtLeast(0))
    val safeEnd = ui.endExclusive.coerceIn(safeStart + 1, totalLen)
    val span = if (ui.mode == KnitRemoveMode.CONTIGUOUS_RANGE) totalLen - safeStart else safeEnd - safeStart
    val actualRemove = ui.count.coerceIn(0, min(maxRemovable, span))
    val outW = if (ui.axis == KnitRemoveAxis.NEEDLES_X) canvasW - actualRemove else canvasW
    val outH = if (ui.axis == KnitRemoveAxis.COURSES_Y) canvasH - actualRemove else canvasH

    var showResultPreview by remember { mutableStateOf(false) }
    var resultBmp by remember { mutableStateOf<Bitmap?>(null) }
    var loadingPreview by remember { mutableStateOf(false) }

    LaunchedEffect(ui, showResultPreview) {
        if (!showResultPreview) return@LaunchedEffect
        loadingPreview = true
        delay(120L)
        val built = viewModel.buildRemoveKnitPreviewBitmap(ui, maxDim = 380)
        resultBmp = built
        loadingPreview = false
    }

    Dialog(
        onDismissRequest = { viewModel.dismissRemoveCoursesNeedlesDialog() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.93f)
                .testTag("remove_courses_needles_dialog"),
            shape = RoundedCornerShape(14.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorderAccent),
            shadowElevation = 22.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Encabezado
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioSurfaceElevated)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.UnfoldLess, contentDescription = null, tint = PhotonAmber, modifier = Modifier.size(20.dp))
                        Column {
                            Text(
                                text = tr("Quitar Pasadas y Agujas"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = StudioOnSurface,
                            )
                            Text(
                                text = "${canvasW}×${canvasH} → ${outW}×${outH}  (-$actualRemove $unitLabel)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = PhotonEmerald,
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.dismissRemoveCoursesNeedlesDialog() }) {
                        Icon(Icons.Filled.Close, contentDescription = tr("Cerrar"), tint = StudioOnSurfaceMuted)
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
                    // Selector de eje (Pasadas / Agujas)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SelectPillButton(
                            label = "↕ ${tr("Pasadas (Alto)")}",
                            selected = ui.axis == KnitRemoveAxis.COURSES_Y,
                            accent = PhotonCyan,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val nextTotal = canvasH
                                viewModel.updateRemoveKnitUi {
                                    it.copy(
                                        axis = KnitRemoveAxis.COURSES_Y,
                                        start = (nextTotal / 2).coerceIn(0, (nextTotal - 1).coerceAtLeast(0)),
                                        endExclusive = nextTotal,
                                        count = it.count.coerceIn(1, (nextTotal - 2).coerceAtLeast(1)),
                                    )
                                }
                            },
                        )
                        SelectPillButton(
                            label = "↔ ${tr("Agujas (Ancho)")}",
                            selected = ui.axis == KnitRemoveAxis.NEEDLES_X,
                            accent = PhotonCyan,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val nextTotal = canvasW
                                viewModel.updateRemoveKnitUi {
                                    it.copy(
                                        axis = KnitRemoveAxis.NEEDLES_X,
                                        start = (nextTotal / 2).coerceIn(0, (nextTotal - 1).coerceAtLeast(0)),
                                        endExclusive = nextTotal,
                                        count = it.count.coerceIn(1, (nextTotal - 2).coerceAtLeast(1)),
                                    )
                                }
                            },
                        )
                    }

                    // Selector de modo (Banda contigua / Distribuidas)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SelectPillButton(
                            label = tr("Banda exacta"),
                            selected = ui.mode == KnitRemoveMode.CONTIGUOUS_RANGE,
                            accent = PhotonAmber,
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.updateRemoveKnitUi { it.copy(mode = KnitRemoveMode.CONTIGUOUS_RANGE) } },
                        )
                        SelectPillButton(
                            label = tr("Distribuidas"),
                            selected = ui.mode == KnitRemoveMode.EVENLY_DISTRIBUTED,
                            accent = PhotonAmber,
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.updateRemoveKnitUi { it.copy(mode = KnitRemoveMode.EVENLY_DISTRIBUTED) } },
                        )
                    }

                    // Selector de vista previa (Antes con zona roja / Resultado unido)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SelectPillButton(
                            label = tr("Zona a quitar"),
                            selected = !showResultPreview,
                            accent = PhotonRose,
                            modifier = Modifier.weight(1f),
                            onClick = { showResultPreview = false },
                        )
                        SelectPillButton(
                            label = tr("Resultado unido"),
                            selected = showResultPreview,
                            accent = PhotonEmerald,
                            modifier = Modifier.weight(1f),
                            onClick = { showResultPreview = true },
                        )
                    }

                    // Lienzo de vista previa
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioBackground)
                            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (showResultPreview) {
                            val bmp = resultBmp
                            if (loadingPreview) {
                                CircularProgressIndicator(color = PhotonEmerald, modifier = Modifier.size(30.dp))
                            } else if (bmp != null) {
                                val imgBmp = remember(bmp) { bmp.asImageBitmap() }
                                Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                                    val scale = min(size.width / imgBmp.width, size.height / imgBmp.height)
                                    val dw = (imgBmp.width * scale).roundToInt().coerceAtLeast(1)
                                    val dh = (imgBmp.height * scale).roundToInt().coerceAtLeast(1)
                                    val ox = ((size.width - dw) / 2f).roundToInt()
                                    val oy = ((size.height - dh) / 2f).roundToInt()
                                    drawImage(
                                        image = imgBmp,
                                        srcOffset = IntOffset.Zero,
                                        srcSize = IntSize(imgBmp.width, imgBmp.height),
                                        dstOffset = IntOffset(ox, oy),
                                        dstSize = IntSize(dw, dh),
                                        filterQuality = FilterQuality.None,
                                    )
                                }
                            }
                        } else {
                            val baseBmp = state.baseBitmap
                            val removedFlags = remember(totalLen, safeStart, safeEnd, actualRemove, ui.mode) {
                                CanvasCropEngine.computeRemovedIndices(totalLen, safeStart, safeEnd, actualRemove, ui.mode)
                            }
                            if (baseBmp != null) {
                                Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                                    val scale = min(size.width / baseBmp.width, size.height / baseBmp.height)
                                    val dw = (baseBmp.width * scale).roundToInt().coerceAtLeast(1)
                                    val dh = (baseBmp.height * scale).roundToInt().coerceAtLeast(1)
                                    val ox = (size.width - dw) / 2f
                                    val oy = (size.height - dh) / 2f
                                    drawImage(
                                        image = baseBmp,
                                        srcOffset = IntOffset.Zero,
                                        srcSize = IntSize(baseBmp.width, baseBmp.height),
                                        dstOffset = IntOffset(ox.roundToInt(), oy.roundToInt()),
                                        dstSize = IntSize(dw, dh),
                                        filterQuality = FilterQuality.None,
                                    )
                                    // Pintar líneas/franja roja sobre las pasadas/agujas a eliminar
                                    val bandColor = PhotonRose.copy(alpha = 0.58f)
                                    if (ui.axis == KnitRemoveAxis.COURSES_Y) {
                                        val step = max(1, removedFlags.size / dh)
                                        var py = 0
                                        while (py < dh) {
                                            val srcY = ((py.toLong() * removedFlags.size) / dh).toInt().coerceIn(0, removedFlags.lastIndex)
                                            var hit = false
                                            val lim = min(removedFlags.size, srcY + step)
                                            for (k in srcY until lim) if (removedFlags[k]) { hit = true; break }
                                            if (hit) {
                                                drawRect(bandColor, Offset(ox, oy + py), Size(dw.toFloat(), 1.5f))
                                            }
                                            py++
                                        }
                                    } else {
                                        val step = max(1, removedFlags.size / dw)
                                        var px = 0
                                        while (px < dw) {
                                            val srcX = ((px.toLong() * removedFlags.size) / dw).toInt().coerceIn(0, removedFlags.lastIndex)
                                            var hit = false
                                            val lim = min(removedFlags.size, srcX + step)
                                            for (k in srcX until lim) if (removedFlags[k]) { hit = true; break }
                                            if (hit) {
                                                drawRect(bandColor, Offset(ox + px, oy), Size(1.5f, dh.toFloat()))
                                            }
                                            px++
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Atajos rápidos
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (ui.mode == KnitRemoveMode.CONTIGUOUS_RANGE) {
                            QuickPresetChip(tr("Inicio (0)"), Modifier.weight(1f)) {
                                viewModel.updateRemoveKnitUi { it.copy(start = 0) }
                            }
                            QuickPresetChip(tr("Centro"), Modifier.weight(1f)) {
                                val mid = ((totalLen - actualRemove) / 2).coerceAtLeast(0)
                                viewModel.updateRemoveKnitUi { it.copy(start = mid) }
                            }
                            QuickPresetChip(tr("Final"), Modifier.weight(1f)) {
                                val endS = (totalLen - actualRemove).coerceAtLeast(0)
                                viewModel.updateRemoveKnitUi { it.copy(start = endS) }
                            }
                        } else {
                            QuickPresetChip(tr("Todo el lienzo"), Modifier.weight(1f)) {
                                viewModel.updateRemoveKnitUi { it.copy(start = 0, endExclusive = totalLen) }
                            }
                        }
                    }

                    // Controles numéricos con pasos ±50 / ±10 / ±1
                    NumericStepRow(
                        label = tr("Inicio"),
                        value = safeStart,
                        minVal = 0,
                        maxVal = (totalLen - 1).coerceAtLeast(0),
                        onChange = { nv ->
                            viewModel.updateRemoveKnitUi {
                                it.copy(start = nv, endExclusive = max(it.endExclusive, nv + 1).coerceAtMost(totalLen))
                            }
                        },
                    )
                    if (ui.mode == KnitRemoveMode.EVENLY_DISTRIBUTED) {
                        NumericStepRow(
                            label = tr("Hasta (Fin)"),
                            value = safeEnd,
                            minVal = (safeStart + 1).coerceAtMost(totalLen),
                            maxVal = totalLen,
                            onChange = { nv ->
                                viewModel.updateRemoveKnitUi { it.copy(endExclusive = nv) }
                            },
                        )
                    }
                    NumericStepRow(
                        label = "${tr("Quitar")} ($unitLabel)",
                        value = actualRemove,
                        minVal = 1,
                        maxVal = max(1, min(maxRemovable, span)),
                        onChange = { nv ->
                            viewModel.updateRemoveKnitUi { it.copy(count = nv) }
                        },
                    )
                }

                HorizontalDivider(color = StudioBorderSubtle)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioSurfaceElevated)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                ) {
                    OutlinedButton(onClick = { viewModel.dismissRemoveCoursesNeedlesDialog() }) {
                        Text(tr("Cancelar"), color = StudioOnSurfaceMuted)
                    }
                    Button(
                        enabled = actualRemove > 0,
                        onClick = { viewModel.applyRemoveCoursesOrNeedles() },
                        colors = ButtonDefaults.buttonColors(containerColor = PhotonEmerald, contentColor = StudioOnPrimary),
                        modifier = Modifier.testTag("btn_apply_remove_knit"),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("${tr("Aplicar")} (-$actualRemove $unitLabel)")
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectPillButton(
    label: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) accent.copy(alpha = 0.22f) else StudioSurfaceVariant,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else StudioBorder),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accent else StudioOnSurfaceMuted,
            )
        }
    }
}

@Composable
private fun QuickPresetChip(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = PhotonCyanContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, PhotonCyan.copy(alpha = 0.65f)),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = PhotonCyan, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun NumericStepRow(
    label: String,
    value: Int,
    minVal: Int,
    maxVal: Int,
    onChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(StudioSurfaceVariant)
            .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "$label: $value",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = StudioOnSurface,
            modifier = Modifier.weight(1f),
        )
        for (d in listOf(-50, -10, -1, 1, 10, 50)) {
            val txt = if (d > 0) "+$d" else "$d"
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onChange((value + d).coerceIn(minVal, maxVal)) },
                shape = RoundedCornerShape(6.dp),
                color = StudioSurfaceElevated,
                border = BorderStroke(1.dp, StudioBorder),
            ) {
                Text(
                    text = txt,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (d > 0) PhotonEmerald else PhotonAmber,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                )
            }
        }
    }
}
