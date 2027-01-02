package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.example.i18n.tr
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.engine.PhotonPalette
import com.example.engine.StitchPattern
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonCyanContainer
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
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

private data class GridRect(val x0: Int, val y0: Int, val x1: Int, val y1: Int)

/**
 * Interactive touch pixel-grid editor to create and edit custom stitch patterns
 * inside any PatternContainer (4x4 .. 64x64 or custom W x H).
 * Supports freehand brush, rectangle tool with extend (full height / full width / both),
 * rotate, and horizontal/vertical mirror transforms.
 */
@Composable
fun PatternEditorDialog(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    val target = state.editingPatternTarget ?: return
    val (container, existing) = target
    val gridW = existing?.width ?: container.width
    val gridH = existing?.height ?: container.height

    if (gridW > com.example.engine.PatternLimits.MAX_GRID_EDITOR_DIM ||
        gridH > com.example.engine.PatternLimits.MAX_GRID_EDITOR_DIM
    ) {
        LargePatternInfoDialog(
            existing = existing,
            width = gridW,
            height = gridH,
            palette = viewModel.palette,
            color1Idx = state.patternColor1Idx,
            color2Idx = state.patternColor2Idx,
            onDismiss = { viewModel.closePatternEditor() },
            onRenameSave = { newName ->
                if (existing != null) {
                    viewModel.saveCustomPattern(existing.copy(name = newName.trim().ifEmpty { existing.name }))
                } else {
                    viewModel.closePatternEditor()
                }
            },
            onUse = {
                if (existing != null) {
                    viewModel.closePatternEditor()
                    viewModel.selectPatternForUse(existing)
                }
            },
        )
        return
    }

    var cells by remember(target) {
        mutableStateOf(
            existing?.cells?.copyOf() ?: ByteArray(gridW * gridH)
        )
    }
    var revision by remember(target) { mutableIntStateOf(0) }
    var nameText by remember(target) {
        mutableStateOf(existing?.name ?: "Puntada ${gridW}×${gridH}")
    }
    var paintValue by remember { mutableIntStateOf(1) } // 1 = Color 1 (Puntada), 0 = Color 2 (Fondo)
    var showBigPreview by remember(target) { mutableStateOf(false) } // v6: preview 2×2 ampliable con zoom
    var rectToolActive by remember { mutableStateOf(false) }
    var draftRect by remember(target) { mutableStateOf<GridRect?>(null) }
    var lastRect by remember(target) { mutableStateOf<GridRect?>(null) }

    val c1 = PhotonPalette.colorForIndex(state.patternColor1Idx).composeColor
    val c2 = PhotonPalette.colorForIndex(state.patternColor2Idx).composeColor

    fun fillGridRect(r: GridRect, value: Byte) {
        val minX = min(r.x0, r.x1).coerceIn(0, gridW - 1)
        val maxX = max(r.x0, r.x1).coerceIn(0, gridW - 1)
        val minY = min(r.y0, r.y1).coerceIn(0, gridH - 1)
        val maxY = max(r.y0, r.y1).coerceIn(0, gridH - 1)
        for (y in minY..maxY) {
            val row = y * gridW
            for (x in minX..maxX) {
                cells[row + x] = value
            }
        }
        revision++
    }

    Dialog(
        onDismissRequest = { viewModel.closePatternEditor() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f),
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
                                .size(width = 3.dp, height = 28.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(PhotonCyan),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${tr("Editor de Puntada")} (${gridW}×${gridH})",
                                style = MaterialTheme.typography.titleLarge,
                                color = StudioOnSurface,
                            )
                            Text(
                                text = if (rectToolActive) {
                                    "${tr("Carpeta")}: ${container.name} · ${tr("Arrastra para trazar un cuadro")}"
                                } else {
                                    "${tr("Carpeta")}: ${container.name} · ${tr("Toca o desliza para pintar")}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioOnSurfaceMuted,
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.closePatternEditor() }) {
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
                    OutlinedTextField(
                        value = nameText,
                        onValueChange = { nameText = it },
                        label = { Text(tr("Nombre de la puntada")) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_pattern_name"),
                    )

                    // Paint / Erase toggle + Brush / Rect toggle + Live 2x2 repeat preview
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PaintModeButton(
                                    label = tr("Color 1"),
                                    swatch = c1,
                                    selected = paintValue == 1,
                                    onClick = { paintValue = 1 },
                                    modifier = Modifier.weight(1f),
                                )
                                PaintModeButton(
                                    label = tr("Color 2"),
                                    swatch = c2,
                                    selected = paintValue == 0,
                                    onClick = { paintValue = 0 },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PatternToolChip(
                                    label = stringResource(R.string.pattern_tool_brush),
                                    icon = Icons.Filled.Draw,
                                    selected = !rectToolActive,
                                    testTag = "btn_pattern_tool_brush",
                                    onClick = { rectToolActive = false },
                                    modifier = Modifier.weight(1f),
                                )
                                PatternToolChip(
                                    label = stringResource(R.string.pattern_tool_rect),
                                    icon = Icons.Filled.CropSquare,
                                    selected = rectToolActive,
                                    testTag = "btn_pattern_tool_rect",
                                    onClick = { rectToolActive = true },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        // Live 2x2 Tiled Repeat Preview (v6: toca para ampliar con zoom)
                        Box(
                            modifier = Modifier
                                .size(86.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.5.dp, PhotonCyan, RoundedCornerShape(10.dp))
                                .clickable { showBigPreview = true }
                                .testTag("pattern_preview_2x2"),
                        ) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val rev = revision // force redraw on cell edit
                                val tileW = size.width / 2f
                                val tileH = size.height / 2f
                                val cw = tileW / gridW
                                val ch = tileH / gridH
                                if (rev >= 0) {
                                    for (ty in 0..1) {
                                        for (tx in 0..1) {
                                            val ox = tx * tileW
                                            val oy = ty * tileH
                                            for (y in 0 until gridH) {
                                                val row = y * gridW
                                                for (x in 0 until gridW) {
                                                    drawRect(
                                                        color = if (cells[row + x].toInt() != 0) c1 else c2,
                                                        topLeft = Offset(ox + x * cw, oy + y * ch),
                                                        size = Size(cw + 0.5f, ch + 0.5f),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Rectangle Extend Bar inside Pattern Editor when Cuadro tool is active
                    if (rectToolActive) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = tr("Extender cuadro:"),
                                style = MaterialTheme.typography.labelSmall,
                                color = PhotonCyan,
                            )
                            PatternExtendChip(
                                label = stringResource(R.string.action_extend_full_height),
                                icon = Icons.Filled.Height,
                                testTag = "btn_pattern_rect_full_height",
                                onClick = {
                                    val base = lastRect ?: GridRect(gridW / 2, 0, gridW / 2, gridH - 1)
                                    val extended = GridRect(min(base.x0, base.x1), 0, max(base.x0, base.x1), gridH - 1)
                                    fillGridRect(extended, paintValue.toByte())
                                    lastRect = extended
                                },
                            )
                            PatternExtendChip(
                                label = stringResource(R.string.action_extend_full_width),
                                icon = Icons.Filled.SwapHoriz,
                                testTag = "btn_pattern_rect_full_width",
                                onClick = {
                                    val base = lastRect ?: GridRect(0, gridH / 2, gridW - 1, gridH / 2)
                                    val extended = GridRect(0, min(base.y0, base.y1), gridW - 1, max(base.y0, base.y1))
                                    fillGridRect(extended, paintValue.toByte())
                                    lastRect = extended
                                },
                            )
                            PatternExtendChip(
                                label = stringResource(R.string.action_extend_both),
                                icon = Icons.Filled.Fullscreen,
                                accent = PhotonEmerald,
                                testTag = "btn_pattern_rect_full_both",
                                onClick = {
                                    val full = GridRect(0, 0, gridW - 1, gridH - 1)
                                    fillGridRect(full, paintValue.toByte())
                                    lastRect = full
                                },
                            )
                        }
                    }

                    // Quick transforms (Rotar, Espejo H, Espejo V, Invertir, Limpiar, Llenar)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        MiniGridAction(tr("Rotar 90°")) {
                            val next = ByteArray(gridW * gridH)
                            if (gridW == gridH) {
                                for (y in 0 until gridH) {
                                    for (x in 0 until gridW) {
                                        val nx = gridH - 1 - y
                                        val ny = x
                                        next[ny * gridW + nx] = cells[y * gridW + x]
                                    }
                                }
                            } else {
                                for (y in 0 until gridH) {
                                    for (x in 0 until gridW) {
                                        next[(gridH - 1 - y) * gridW + (gridW - 1 - x)] = cells[y * gridW + x]
                                    }
                                }
                            }
                            cells = next
                            revision++
                        }
                        MiniGridAction(tr("Espejo H")) {
                            val next = cells.copyOf()
                            for (y in 0 until gridH) {
                                for (x in 0 until gridW) {
                                    next[y * gridW + (gridW - 1 - x)] = cells[y * gridW + x]
                                }
                            }
                            cells = next
                            revision++
                        }
                        MiniGridAction(tr("Espejo V")) {
                            val next = cells.copyOf()
                            for (y in 0 until gridH) {
                                for (x in 0 until gridW) {
                                    next[(gridH - 1 - y) * gridW + x] = cells[y * gridW + x]
                                }
                            }
                            cells = next
                            revision++
                        }
                        MiniGridAction(tr("Invertir")) {
                            cells = ByteArray(cells.size) { i -> if (cells[i].toInt() == 0) 1 else 0 }
                            revision++
                        }
                        MiniGridAction(tr("Limpiar")) {
                            cells = ByteArray(gridW * gridH)
                            lastRect = null
                            revision++
                        }
                        MiniGridAction(tr("Llenar")) {
                            cells = ByteArray(gridW * gridH) { 1 }
                            lastRect = GridRect(0, 0, gridW - 1, gridH - 1)
                            revision++
                        }
                    }

                    // Interactive Pixel Grid Canvas
                    val aspect = (gridW.toFloat() / gridH.toFloat()).coerceIn(0.45f, 2.2f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(aspect)
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioBackground)
                            .border(1.5.dp, PhotonCyan.copy(alpha = 0.7f), RoundedCornerShape(12.dp)),
                    ) {
                        Canvas(
                            modifier = Modifier
                                .matchParentSize()
                                .testTag("pattern_editor_grid")
                                .pointerInput(gridW, gridH, paintValue, rectToolActive) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        fun toCell(pos: Offset): Pair<Int, Int> {
                                            val gx = ((pos.x / size.width) * gridW).toInt().coerceIn(0, gridW - 1)
                                            val gy = ((pos.y / size.height) * gridH).toInt().coerceIn(0, gridH - 1)
                                            return gx to gy
                                        }

                                        if (rectToolActive) {
                                            val (sx, sy) = toCell(down.position)
                                            var cur = GridRect(sx, sy, sx, sy)
                                            draftRect = cur
                                            down.consume()

                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull() ?: break
                                                if (!change.pressed) break
                                                val (ex, ey) = toCell(change.position)
                                                cur = GridRect(sx, sy, ex, ey)
                                                draftRect = cur
                                                change.consume()
                                            }

                                            fillGridRect(cur, paintValue.toByte())
                                            lastRect = cur
                                            draftRect = null
                                        } else {
                                            fun paintAt(pos: Offset) {
                                                val (gx, gy) = toCell(pos)
                                                val idx = gy * gridW + gx
                                                val targetByte = paintValue.toByte()
                                                if (cells[idx] != targetByte) {
                                                    cells[idx] = targetByte
                                                    revision++
                                                }
                                            }
                                            paintAt(down.position)
                                            down.consume()

                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull() ?: break
                                                if (!change.pressed) break
                                                paintAt(change.position)
                                                change.consume()
                                            }
                                        }
                                    }
                                },
                        ) {
                            val rev = revision
                            val cw = size.width / gridW
                            val ch = size.height / gridH
                            if (rev >= 0) {
                                for (y in 0 until gridH) {
                                    val row = y * gridW
                                    for (x in 0 until gridW) {
                                        drawRect(
                                            color = if (cells[row + x].toInt() != 0) c1 else c2,
                                            topLeft = Offset(x * cw, y * ch),
                                            size = Size(cw + 0.4f, ch + 0.4f),
                                        )
                                    }
                                }
                            }
                            // Grid lines (subtle, hide when cells are tiny)
                            if (cw >= 5f && ch >= 5f) {
                                val lineCol = Color.Black.copy(alpha = 0.35f)
                                for (x in 1 until gridW) {
                                    drawLine(lineCol, Offset(x * cw, 0f), Offset(x * cw, size.height), strokeWidth = 1f)
                                }
                                for (y in 1 until gridH) {
                                    drawLine(lineCol, Offset(0f, y * ch), Offset(size.width, y * ch), strokeWidth = 1f)
                                }
                            }
                            // Active rectangle highlight (draft or last drawn while in Cuadro mode)
                            val highlight = draftRect ?: if (rectToolActive) lastRect else null
                            if (highlight != null) {
                                val minX = min(highlight.x0, highlight.x1)
                                val maxX = max(highlight.x0, highlight.x1)
                                val minY = min(highlight.y0, highlight.y1)
                                val maxY = max(highlight.y0, highlight.y1)
                                val left = minX * cw
                                val top = minY * ch
                                val rw = (maxX - minX + 1) * cw
                                val rh = (maxY - minY + 1) * ch
                                if (draftRect != null) {
                                    drawRect(
                                        color = (if (paintValue == 1) c1 else c2).copy(alpha = 0.55f),
                                        topLeft = Offset(left, top),
                                        size = Size(rw, rh),
                                    )
                                }
                                drawRect(
                                    color = PhotonCyan,
                                    topLeft = Offset(left, top),
                                    size = Size(rw, rh),
                                    style = Stroke(width = 2.5f),
                                )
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
                        onClick = { viewModel.closePatternEditor() },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, StudioBorder),
                    ) {
                        Text(tr("Cancelar"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(
                        onClick = {
                            val pat = StitchPattern(
                                id = existing?.id ?: "pat_${UUID.randomUUID().toString().take(8)}",
                                containerId = container.id,
                                name = nameText.trim().ifEmpty { "Puntada ${gridW}×${gridH}" },
                                width = gridW,
                                height = gridH,
                                cells = cells.copyOf(),
                                isMultiColor = false,
                                transparentMask = null,
                                defaultColor1Idx = existing?.defaultColor1Idx ?: state.patternColor1Idx,
                                defaultColor2Idx = existing?.defaultColor2Idx ?: state.patternColor2Idx,
                                savedTransparentBg = existing?.savedTransparentBg ?: state.patternTransparentBg,
                            )
                            viewModel.saveCustomPattern(pat)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PhotonEmerald,
                            contentColor = StudioOnPrimary,
                        ),
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("btn_save_pattern"),
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("Guardar Puntada"))
                    }
                }
            }
        }
    }

    // v6: Preview 2×2 a pantalla completa con zoom (pinch + pan + doble toque)
    if (showBigPreview) {
        var bigScale by remember { mutableFloatStateOf(1f) }
        var bigOffset by remember { mutableStateOf(Offset.Zero) }
        Dialog(
            onDismissRequest = { showBigPreview = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(StudioBackground)
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            bigScale = (bigScale * zoom).coerceIn(0.5f, 40f)
                            bigOffset += pan
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = {
                            bigScale = 1f
                            bigOffset = Offset.Zero
                        })
                    }
                    .testTag("pattern_preview_fullscreen"),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = bigScale
                            scaleY = bigScale
                            translationX = bigOffset.x
                            translationY = bigOffset.y
                        },
                ) {
                    val rev = revision
                    val tileW = size.width / 2f
                    val tileH = size.height / 2f
                    val cw = tileW / gridW
                    val ch = tileH / gridH
                    if (rev >= 0) {
                        for (ty in 0..1) {
                            for (tx in 0..1) {
                                val ox = tx * tileW
                                val oy = ty * tileH
                                for (y in 0 until gridH) {
                                    val row = y * gridW
                                    for (x in 0 until gridW) {
                                        drawRect(
                                            color = if (cells[row + x].toInt() != 0) c1 else c2,
                                            topLeft = Offset(ox + x * cw, oy + y * ch),
                                            size = Size(cw + 0.5f, ch + 0.5f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                IconButton(
                    onClick = { showBigPreview = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = StudioSurfaceElevated,
                        border = BorderStroke(1.dp, StudioBorder),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Cerrar preview",
                            tint = PhotonCyan,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(22.dp),
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = StudioSurfaceElevated,
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp),
                ) {
                    Text(
                        text = "Repetición 2×2 · pellizca para zoom · doble toque = restablecer",
                        style = MaterialTheme.typography.labelSmall,
                        color = PhotonCyan,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PaintModeButton(
    label: String,
    swatch: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) PhotonCyanContainer else StudioSurfaceVariant,
        border = BorderStroke(1.5.dp, if (selected) PhotonCyan else StudioBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(swatch)
                    .border(1.dp, StudioBorder, RoundedCornerShape(4.dp)),
            )
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun PatternToolChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) PhotonCyanContainer else StudioSurfaceVariant,
        border = BorderStroke(1.5.dp, if (selected) PhotonCyan else StudioBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) PhotonCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PatternExtendChip(
    label: String,
    icon: ImageVector,
    testTag: String,
    accent: Color = PhotonCyan,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = PhotonCyanContainer.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, accent),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun MiniGridAction(
    label: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(StudioSurfaceVariant)
            .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun LargePatternInfoDialog(
    existing: StitchPattern?,
    width: Int,
    height: Int,
    palette: ByteArray,
    color1Idx: Int,
    color2Idx: Int,
    onDismiss: () -> Unit,
    onRenameSave: (String) -> Unit,
    onUse: () -> Unit,
) {
    var nameText by remember(existing?.id, width, height) {
        mutableStateOf(existing?.name ?: "Pattern ${width}×${height}")
    }
    val previewBmp = remember(existing, color1Idx, color2Idx) {
        existing?.toPreviewBitmap(
            palette = palette,
            color1Idx = existing.defaultColor1Idx ?: color1Idx,
            color2Idx = existing.defaultColor2Idx ?: color2Idx,
            transparentBg = existing.savedTransparentBg,
            maxDim = 512,
        )
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(16.dp),
            shape = RoundedCornerShape(14.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorderAccent),
            shadowElevation = 20.dp,
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${tr("Pattern grande")} · ${width}×${height} px",
                        style = MaterialTheme.typography.titleMedium,
                        color = StudioOnSurface,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = tr("Cerrar"), tint = StudioOnSurfaceMuted)
                    }
                }
                Text(
                    text = tr("Los patterns mayores a 128×128 se muestran en vista previa optimizada (sin cuadrícula celda por celda) para mantener fluidez y evitar falta de memoria."),
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioOnSurfaceMuted,
                )
                if (previewBmp != null) {
                    val imgBmp = remember(previewBmp) { previewBmp.asImageBitmap() }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(StudioBackground, RoundedCornerShape(8.dp))
                            .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.foundation.Image(
                            bitmap = imgBmp,
                            contentDescription = nameText,
                            filterQuality = androidx.compose.ui.graphics.FilterQuality.None,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio((previewBmp.width.toFloat() / previewBmp.height.coerceAtLeast(1)).coerceIn(0.25f, 4f)),
                        )
                    }
                }
                if (existing != null) {
                    OutlinedTextField(
                        value = nameText,
                        onValueChange = { nameText = it },
                        label = { Text(tr("Nombre del pattern")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    OutlinedButton(onClick = onDismiss) {
                        Text(tr("Cerrar"))
                    }
                    if (existing != null) {
                        Button(
                            onClick = { onRenameSave(nameText) },
                            colors = ButtonDefaults.buttonColors(containerColor = PhotonCyan, contentColor = StudioOnPrimary),
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("Guardar nombre"))
                        }
                        Button(
                            onClick = onUse,
                            colors = ButtonDefaults.buttonColors(containerColor = PhotonEmerald, contentColor = StudioOnPrimary),
                        ) {
                            Text(tr("Usar"))
                        }
                    }
                }
            }
        }
    }
}

