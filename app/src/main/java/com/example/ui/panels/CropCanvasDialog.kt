package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.CropBounds
import com.example.i18n.tr
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.PhotonAmber
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonEmerald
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
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private enum class CropDragTarget { NONE, LEFT, RIGHT, TOP, BOTTOM, TL, TR, BL, BR, MOVE }

/**
 * Herramienta visual + numérica de **Recortar Lienzo (Crop Canvas)**:
 * - Arrastra visualmente cualquiera de los 4 bordes o esquinas con el dedo.
 * - Ajusta con precisión al píxel en los 4 campos numéricos (`Izq / Arr / Der / Abj`) + botones `-10 / -1 / +1 / +10`.
 * - Botón 1-toque **Auto-recortar márgenes** para quitar espacio sobrante al instante.
 */
@Composable
fun CropCanvasDialog(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    val crop = state.cropBounds ?: return
    val canvasW = max(1, state.canvasWidth)
    val canvasH = max(1, state.canvasHeight)
    val bmp = state.baseBitmap

    Dialog(
        onDismissRequest = { viewModel.dismissCropDialog() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.97f)
                .fillMaxHeight(0.95f)
                .testTag("crop_canvas_dialog"),
            shape = RoundedCornerShape(12.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorderAccent),
            shadowElevation = 20.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Encabezado
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioSurfaceElevated)
                        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.Crop, contentDescription = null, tint = PhotonCyan, modifier = Modifier.size(22.dp))
                        Column {
                            Text(
                                text = tr("Recortar Lienzo (Crop)"),
                                style = MaterialTheme.typography.titleMedium,
                                color = StudioOnSurface,
                            )
                            Text(
                                text = "${tr("Original")}: ${canvasW}×${canvasH} → ${crop.width}×${crop.height} px",
                                style = MaterialTheme.typography.labelSmall,
                                color = PhotonCyan,
                            )
                            Text(
                                text = tr("Arrastra los bordes o las esquinas del recuadro, o ajusta los valores numéricos de abajo, y al final toca «Recortar»."),
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioOnSurfaceMuted,
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.dismissCropDialog() }) {
                        Icon(Icons.Filled.Close, contentDescription = tr("Cerrar"), tint = StudioOnSurfaceMuted)
                    }
                }

                HorizontalDivider(color = StudioBorderSubtle)

                // Área visual interactiva de recorte (arrastre de 4 bordes + 4 esquinas)
                var activeTarget by remember { mutableStateOf(CropDragTarget.NONE) }
                var startBounds by remember { mutableStateOf(crop) }
                var dragAccumX by remember { mutableStateOf(0f) }
                var dragAccumY by remember { mutableStateOf(0f) }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.05f)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1A202C))
                        .border(1.dp, StudioBorder, RoundedCornerShape(10.dp)),
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(canvasW, canvasH, crop) {
                                val pad = 28f
                                val availW = max(1f, size.width - pad * 2f)
                                val availH = max(1f, size.height - pad * 2f)
                                val scale = min(availW / canvasW, availH / canvasH)
                                val drawW = canvasW * scale
                                val drawH = canvasH * scale
                                val ox = (size.width - drawW) / 2f
                                val oy = (size.height - drawH) / 2f

                                detectDragGestures(
                                    onDragStart = { pos ->
                                        val c = state.cropBounds
                                        startBounds = c
                                        dragAccumX = 0f
                                        dragAccumY = 0f
                                        val lX = ox + c.left * scale
                                        val rX = ox + c.right * scale
                                        val tY = oy + c.top * scale
                                        val bY = oy + c.bottom * scale
                                        val tol = 44f
                                        val nearL = abs(pos.x - lX) <= tol
                                        val nearR = abs(pos.x - rX) <= tol
                                        val nearT = abs(pos.y - tY) <= tol
                                        val nearB = abs(pos.y - bY) <= tol
                                        activeTarget = when {
                                            nearL && nearT -> CropDragTarget.TL
                                            nearR && nearT -> CropDragTarget.TR
                                            nearL && nearB -> CropDragTarget.BL
                                            nearR && nearB -> CropDragTarget.BR
                                            nearL -> CropDragTarget.LEFT
                                            nearR -> CropDragTarget.RIGHT
                                            nearT -> CropDragTarget.TOP
                                            nearB -> CropDragTarget.BOTTOM
                                            pos.x in lX..rX && pos.y in tY..bY -> CropDragTarget.MOVE
                                            else -> CropDragTarget.NONE
                                        }
                                    },
                                    onDragEnd = { activeTarget = CropDragTarget.NONE },
                                    onDragCancel = { activeTarget = CropDragTarget.NONE },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        if (activeTarget == CropDragTarget.NONE) return@detectDragGestures
                                        dragAccumX += amount.x
                                        dragAccumY += amount.y
                                        val dx = (dragAccumX / max(0.001f, scale)).roundToInt()
                                        val dy = (dragAccumY / max(0.001f, scale)).roundToInt()
                                        val s = startBounds
                                        val next = when (activeTarget) {
                                            CropDragTarget.LEFT -> s.copy(left = (s.left + dx).coerceIn(0, s.right - 1))
                                            CropDragTarget.RIGHT -> s.copy(right = (s.right + dx).coerceIn(s.left + 1, canvasW))
                                            CropDragTarget.TOP -> s.copy(top = (s.top + dy).coerceIn(0, s.bottom - 1))
                                            CropDragTarget.BOTTOM -> s.copy(bottom = (s.bottom + dy).coerceIn(s.top + 1, canvasH))
                                            CropDragTarget.TL -> s.copy(
                                                left = (s.left + dx).coerceIn(0, s.right - 1),
                                                top = (s.top + dy).coerceIn(0, s.bottom - 1),
                                            )
                                            CropDragTarget.TR -> s.copy(
                                                right = (s.right + dx).coerceIn(s.left + 1, canvasW),
                                                top = (s.top + dy).coerceIn(0, s.bottom - 1),
                                            )
                                            CropDragTarget.BL -> s.copy(
                                                left = (s.left + dx).coerceIn(0, s.right - 1),
                                                bottom = (s.bottom + dy).coerceIn(s.top + 1, canvasH),
                                            )
                                            CropDragTarget.BR -> s.copy(
                                                right = (s.right + dx).coerceIn(s.left + 1, canvasW),
                                                bottom = (s.bottom + dy).coerceIn(s.top + 1, canvasH),
                                            )
                                            CropDragTarget.MOVE -> {
                                                val w = s.width
                                                val h = s.height
                                                val nl = (s.left + dx).coerceIn(0, canvasW - w)
                                                val nt = (s.top + dy).coerceIn(0, canvasH - h)
                                                CropBounds(nl, nt, nl + w, nt + h)
                                            }
                                            CropDragTarget.NONE -> s
                                        }
                                        viewModel.updateCropBounds(next)
                                    },
                                )
                            },
                    ) {
                        val pad = 28f
                        val availW = max(1f, size.width - pad * 2f)
                        val availH = max(1f, size.height - pad * 2f)
                        val scale = min(availW / canvasW, availH / canvasH)
                        val drawW = canvasW * scale
                        val drawH = canvasH * scale
                        val ox = (size.width - drawW) / 2f
                        val oy = (size.height - drawH) / 2f

                        if (bmp != null) {
                            drawImage(
                                image = bmp,
                                srcOffset = IntOffset.Zero,
                                srcSize = IntSize(bmp.width, bmp.height),
                                dstOffset = IntOffset(ox.roundToInt(), oy.roundToInt()),
                                dstSize = IntSize(max(1, drawW.roundToInt()), max(1, drawH.roundToInt())),
                                filterQuality = FilterQuality.None,
                            )
                        }

                        val cL = ox + crop.left * scale
                        val cT = oy + crop.top * scale
                        val cR = ox + crop.right * scale
                        val cB = oy + crop.bottom * scale
                        val scrim = Color.Black.copy(alpha = 0.62f)

                        // Oscurecer las 4 zonas exteriores recortadas
                        if (cT > oy) drawRect(scrim, Offset(ox, oy), Size(drawW, cT - oy))
                        if (cB < oy + drawH) drawRect(scrim, Offset(ox, cB), Size(drawW, oy + drawH - cB))
                        if (cL > ox) drawRect(scrim, Offset(ox, cT), Size(cL - ox, cB - cT))
                        if (cR < ox + drawW) drawRect(scrim, Offset(cR, cT), Size(ox + drawW - cR, cB - cT))

                        // Marco de recorte + guías de tercios
                        drawRect(
                            color = Color(0xFF38BDF8),
                            topLeft = Offset(cL, cT),
                            size = Size(max(1f, cR - cL), max(1f, cB - cT)),
                            style = Stroke(width = 3f),
                        )
                        val handleR = 11f
                        val corners = listOf(
                            Offset(cL, cT),
                            Offset(cR, cT),
                            Offset(cL, cB),
                            Offset(cR, cB),
                            Offset((cL + cR) / 2f, cT),
                            Offset((cL + cR) / 2f, cB),
                            Offset(cL, (cT + cB) / 2f),
                            Offset(cR, (cT + cB) / 2f),
                        )
                        for (pt in corners) {
                            drawCircle(Color.White, radius = handleR, center = pt)
                            drawCircle(Color(0xFF0284C7), radius = handleR - 2.5f, center = pt)
                        }
                    }

                    // Etiqueta flotante con los 4 valores exactos sobre la esquina superior
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.78f),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp),
                    ) {
                        Text(
                            text = "${tr("Izq")}:${crop.left} · ${tr("Arr")}:${crop.top} · ${tr("Der")}:${crop.right} · ${tr("Abj")}:${crop.bottom}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF38BDF8),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }

                HorizontalDivider(color = StudioBorderSubtle)

                // Controles numéricos exactos de los 4 bordes + Auto-recortar márgenes
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.95f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.autoTrimCropBounds() },
                            modifier = Modifier.weight(1.2f),
                            border = BorderStroke(1.dp, PhotonEmerald),
                        ) {
                            Icon(Icons.Filled.AutoFixHigh, contentDescription = null, tint = PhotonEmerald, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(tr("Auto-recortar márgenes"), style = MaterialTheme.typography.labelSmall, color = PhotonEmerald)
                        }
                        OutlinedButton(
                            onClick = { viewModel.updateCropBounds(CropBounds(0, 0, canvasW, canvasH)) },
                            modifier = Modifier.weight(0.8f),
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = StudioOnSurfaceMuted, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(tr("Todo"), style = MaterialTheme.typography.labelSmall, color = StudioOnSurface)
                        }
                    }

                    CropEdgeNumericRow(
                        label = tr("Izquierda (X1)"),
                        value = crop.left,
                        maxValue = crop.right - 1,
                        onChange = { v -> viewModel.updateCropBounds(crop.copy(left = v.coerceIn(0, crop.right - 1))) },
                    )
                    CropEdgeNumericRow(
                        label = tr("Arriba (Y1)"),
                        value = crop.top,
                        maxValue = crop.bottom - 1,
                        onChange = { v -> viewModel.updateCropBounds(crop.copy(top = v.coerceIn(0, crop.bottom - 1))) },
                    )
                    CropEdgeNumericRow(
                        label = tr("Derecha (X2)"),
                        value = crop.right,
                        minValue = crop.left + 1,
                        maxValue = canvasW,
                        onChange = { v -> viewModel.updateCropBounds(crop.copy(right = v.coerceIn(crop.left + 1, canvasW))) },
                    )
                    CropEdgeNumericRow(
                        label = tr("Abajo (Y2)"),
                        value = crop.bottom,
                        minValue = crop.top + 1,
                        maxValue = canvasH,
                        onChange = { v -> viewModel.updateCropBounds(crop.copy(bottom = v.coerceIn(crop.top + 1, canvasH))) },
                    )
                }

                HorizontalDivider(color = StudioBorderSubtle)

                // Pie: Cancelar / Aplicar Recorte
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioSurfaceElevated)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { viewModel.dismissCropDialog() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(tr("Cancelar"), color = StudioOnSurface)
                    }
                    Button(
                        onClick = { viewModel.applyCropCanvas() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PhotonCyan,
                            contentColor = StudioOnPrimary,
                        ),
                        modifier = Modifier
                            .weight(1.5f)
                            .testTag("btn_confirm_crop_canvas"),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("${tr("Recortar")} (${crop.width}×${crop.height})")
                    }
                }
            }
        }
    }
}

@Composable
internal fun CropEdgeNumericRow(
    label: String,
    value: Int,
    minValue: Int = 0,
    maxValue: Int,
    onChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(StudioSurfaceVariant)
            .border(1.dp, StudioBorderSubtle, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = StudioOnSurface,
            modifier = Modifier.weight(1f),
        )
        NudgePill("-10") { onChange((value - 10).coerceIn(minValue, maxValue)) }
        NudgePill("-1") { onChange((value - 1).coerceIn(minValue, maxValue)) }
        var text by remember(value) { mutableStateOf(value.toString()) }
        Box(
            modifier = Modifier
                .width(56.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(StudioBackground)
                .border(1.dp, PhotonCyan.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                .padding(horizontal = 4.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            BasicTextField(
                value = text,
                onValueChange = { raw ->
                    val clean = raw.filter(Char::isDigit).take(5)
                    text = clean
                    clean.toIntOrNull()?.let { parsed ->
                        if (parsed in minValue..maxValue) onChange(parsed)
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = MaterialTheme.typography.labelMedium.copy(
                    color = StudioOnSurface,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold,
                ),
                cursorBrush = SolidColor(PhotonCyan),
            )
        }
        NudgePill("+1") { onChange((value + 1).coerceIn(minValue, maxValue)) }
        NudgePill("+10") { onChange((value + 10).coerceIn(minValue, maxValue)) }
    }
}

@Composable
private fun NudgePill(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(StudioSurfaceElevated)
            .border(1.dp, StudioBorder, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = PhotonCyan,
        )
    }
}
