package com.example.ui.panels

import android.graphics.Bitmap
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.ColorLayerState
import com.example.engine.LayerBackdrop
import com.example.engine.PerfectionConfig
import com.example.engine.PerfectionEngine
import com.example.engine.PerfectionPreset
import com.example.engine.PerfectionResult
import com.example.engine.PhotonPalette
import com.example.i18n.tr
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.PhotonAmber
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonCyanContainer
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.PhotonEmeraldContainer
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Estudio «Perfección»:
 * - Panel izquierdo: pipeline automatizado (Motas, De-jag, Ortogonales H/V, Colisiones 8S, Auto-recorte)
 *   + separador interactivo de **Capas por Color** (visibilidad, aislar "Solo", opacidad y fondo).
 * - Panel derecho: vista global ampliable hasta 80× con contorno automático de píxeles.
 */
@Composable
fun PerfectionStudioDialog(
    visible: Boolean,
    state: StudioUiState,
    viewModel: StudioViewModel,
    onDismiss: () -> Unit,
) {
    if (!visible) return
    val scope = rememberCoroutineScope()

    val baseSnapshot = remember(visible, state.canvasWidth, state.canvasHeight) {
        viewModel.buildCompositeIndexBufferForExport()
    }
    var workingIndices by remember(baseSnapshot) { mutableStateOf(baseSnapshot) }
    var workingW by remember(baseSnapshot) { mutableStateOf(state.canvasWidth) }
    var workingH by remember(baseSnapshot) { mutableStateOf(state.canvasHeight) }
    var preset by remember { mutableStateOf(PerfectionPreset.AUTO_PRO) }
    var config by remember { mutableStateOf(PerfectionConfig.forPreset(PerfectionPreset.AUTO_PRO)) }
    var lastResult by remember { mutableStateOf<PerfectionResult?>(null) }
    var running by remember { mutableStateOf(false) }

    var layers by remember(workingIndices) {
        mutableStateOf(PerfectionEngine.extractColorLayers(workingIndices))
    }
    var backdrop by remember { mutableStateOf(LayerBackdrop.WHITE) }
    var previewBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var previewRev by remember { mutableStateOf(0) }

    // Re-renderizar la vista global cuando cambien las capas, transparencia, fondo o el resultado
    LaunchedEffect(workingIndices, workingW, workingH, layers, backdrop) {
        val palCopy = viewModel.palette.copyOf()
        val idxSnap = workingIndices
        val w = workingW
        val h = workingH
        val laySnap = layers
        val bgSnap = backdrop
        val img = withContext(Dispatchers.Default) {
            if (w <= 0 || h <= 0 || idxSnap.size != w * h) return@withContext null
            val argb = PerfectionEngine.compositeColorLayersToArgb(idxSnap, w, h, palCopy, laySnap, bgSnap)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            bmp.setPixels(argb, 0, w, 0, 0, w, h)
            bmp.asImageBitmap()
        }
        previewBitmap = img
    }

    fun runAutoPerfection() {
        if (running || baseSnapshot.isEmpty()) return
        val src = baseSnapshot
        val sw = state.canvasWidth
        val sh = state.canvasHeight
        val prot = state.protectedColors.toSet()
        val cfg = config
        running = true
        scope.launch {
            val res = withContext(Dispatchers.Default) {
                PerfectionEngine.runAutomatedPerfection(src, sw, sh, prot, cfg)
            }
            workingIndices = res.indices
            workingW = res.width
            workingH = res.height
            lastResult = res
            previewRev++
            running = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.98f)
                .fillMaxHeight(0.95f)
                .testTag("perfection_studio_dialog"),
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
                        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = PhotonFuchsia, modifier = Modifier.size(22.dp))
                        Column {
                            Text(
                                text = tr("Perfección · Automático y Capas"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = StudioOnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${workingW}×${workingH} px · ${layers.size} ${tr("colores")} · 0% anti-aliasing",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioOnSurfaceMuted,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = tr("Cerrar"), tint = StudioOnSurfaceMuted)
                    }
                }

                if (running) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = PhotonFuchsia)
                }

                HorizontalDivider(color = StudioBorderSubtle)

                // Cuerpo dividido: Izquierda = Controles + Capas por color | Derecha = Vista global zoomable 80x
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    // PANEL IZQUIERDO (~45%)
                    Column(
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = tr("LIMPIEZA AUTOMATIZADA"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = PhotonCyan,
                        )

                        // Presets rápidos
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            for (p in PerfectionPreset.entries) {
                                val sel = preset == p
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = if (sel) PhotonCyanContainer else StudioSurfaceVariant,
                                    border = BorderStroke(1.dp, if (sel) PhotonCyan else StudioBorder),
                                    modifier = Modifier.clip(RoundedCornerShape(7.dp)).clickable {
                                        preset = p
                                        config = PerfectionConfig.forPreset(p)
                                    },
                                ) {
                                    Text(
                                        text = tr(p.labelEs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (sel) PhotonCyan else StudioOnSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }

                        // Toggles del pipeline
                        PerfectionCheckRow(
                            label = tr("Limpiar motas"),
                            checked = config.removeSpeckles,
                            onChange = { config = config.copy(removeSpeckles = it) },
                        )
                        PerfectionCheckRow(
                            label = tr("Refinar Bordes (De-jag)"),
                            checked = config.dejag,
                            onChange = { config = config.copy(dejag = it) },
                        )
                        PerfectionCheckRow(
                            label = tr("Alinear Ortogonales (H/V)"),
                            checked = config.straightenHV,
                            onChange = { config = config.copy(straightenHV = it) },
                        )
                        PerfectionCheckRow(
                            label = tr("Colisiones 8S"),
                            checked = config.closeClashes8S,
                            onChange = { config = config.copy(closeClashes8S = it) },
                        )
                        PerfectionCheckRow(
                            label = tr("Auto-recortar márgenes"),
                            checked = config.autoTrim,
                            onChange = { config = config.copy(autoTrim = it) },
                        )

                        Button(
                            onClick = { runAutoPerfection() },
                            enabled = !running,
                            colors = ButtonDefaults.buttonColors(containerColor = PhotonFuchsia, contentColor = StudioOnPrimary),
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.fillMaxWidth().testTag("btn_run_perfection"),
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("Perfeccionar"), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }

                        lastResult?.let { res ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = PhotonEmeraldContainer,
                                border = BorderStroke(1.dp, PhotonEmerald),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(7.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${tr("Corregidos")}: ${res.totalPixelsChanged} px",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PhotonEmerald,
                                    )
                                    Text(
                                        text = "M:${res.specklesRemoved} · D:${res.dejagFixed} · HV:${res.straightenFixed} · 8S:${res.clashesClosed}",
                                        fontSize = 10.sp,
                                        color = StudioOnSurfaceMuted,
                                    )
                                }
                            }
                        }

                        if (lastResult != null) {
                            OutlinedButton(
                                onClick = {
                                    workingIndices = baseSnapshot
                                    workingW = state.canvasWidth
                                    workingH = state.canvasHeight
                                    lastResult = null
                                    previewRev++
                                },
                                border = BorderStroke(1.dp, StudioBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(tr("Restaurar original"), style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        HorizontalDivider(color = StudioBorderSubtle)

                        // CAPAS POR COLOR
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Filled.Layers, contentDescription = null, tint = PhotonMagenta, modifier = Modifier.size(15.dp))
                                Text(
                                    text = tr("CAPAS POR COLOR"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PhotonMagenta,
                                )
                            }
                            Text(
                                text = tr("Todos"),
                                style = MaterialTheme.typography.labelSmall,
                                color = PhotonCyan,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable {
                                        layers = layers.map { it.copy(visible = true, alpha = 1f) }
                                    }
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                            )
                        }

                        // Selector de fondo para alternar y ver mejor cada capa
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            for (bg in LayerBackdrop.entries) {
                                val sel = backdrop == bg
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (sel) PhotonCyanContainer else StudioSurfaceVariant,
                                    border = BorderStroke(1.dp, if (sel) PhotonCyan else StudioBorder),
                                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { backdrop = bg },
                                ) {
                                    Text(
                                        text = tr(bg.labelEs),
                                        fontSize = 10.sp,
                                        color = if (sel) PhotonCyan else StudioOnSurface,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        // Lista de capas por color con Ojo + "Solo" + Transparencia
                        for (layer in layers) {
                            val pc = PhotonPalette.colorForIndex(layer.colorIdx)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = StudioSurfaceVariant,
                                border = BorderStroke(1.dp, if (layer.visible) StudioBorder else StudioBorderSubtle),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(pc.composeColor)
                                                .border(1.dp, StudioOnSurface.copy(alpha = 0.5f), RoundedCornerShape(4.dp)),
                                        )
                                        Text(
                                            text = "#${pc.idx} ${tr(pc.name)}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = StudioOnSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = tr("Solo"),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PhotonAmber,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(PhotonAmber.copy(alpha = 0.14f))
                                                .clickable {
                                                    layers = layers.map { it.copy(visible = it.colorIdx == layer.colorIdx, alpha = 1f) }
                                                }
                                                .padding(horizontal = 5.dp, vertical = 2.dp),
                                        )
                                        Icon(
                                            imageVector = if (layer.visible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                            contentDescription = null,
                                            tint = if (layer.visible) PhotonCyan else StudioOnSurfaceMuted,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clickable {
                                                    layers = layers.map {
                                                        if (it.colorIdx == layer.colorIdx) it.copy(visible = !it.visible) else it
                                                    }
                                                },
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = "${(layer.alpha * 100f).roundToInt()}%",
                                            fontSize = 9.sp,
                                            color = StudioOnSurfaceMuted,
                                            modifier = Modifier.width(28.dp),
                                        )
                                        Slider(
                                            value = layer.alpha,
                                            onValueChange = { v ->
                                                layers = layers.map {
                                                    if (it.colorIdx == layer.colorIdx) it.copy(alpha = v, visible = v > 0.01f) else it
                                                }
                                            },
                                            colors = SliderDefaults.colors(thumbColor = PhotonCyan, activeTrackColor = PhotonCyan),
                                            modifier = Modifier.weight(1f).height(24.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Divisor vertical
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(StudioBorderSubtle),
                    )

                    // PANEL DERECHO (~54%): Vista global ampliable hasta 80× con contorno de píxeles
                    Box(
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight()
                            .padding(8.dp),
                    ) {
                        val bmp = previewBitmap
                        if (bmp != null) {
                            ZoomableBitmapPreview(
                                bitmap = bmp,
                                previewKey = "perfection_${workingW}x${workingH}_$previewRev",
                                contentDescription = tr("Vista global"),
                                showCheckerboard = backdrop == LayerBackdrop.CHECKER,
                                showPixelGrid = true,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(tr("Calculando vista previa…"), color = StudioOnSurfaceMuted)
                            }
                        }
                    }
                }

                HorizontalDivider(color = StudioBorder)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, StudioBorder),
                    ) {
                        Text(tr("Cancelar"), color = StudioOnSurfaceMuted)
                    }
                    Button(
                        onClick = {
                            viewModel.applyPerfectionResult(workingIndices, workingW, workingH, lastResult?.totalPixelsChanged ?: 0)
                            onDismiss()
                        },
                        enabled = !running,
                        colors = ButtonDefaults.buttonColors(containerColor = PhotonEmerald, contentColor = StudioOnPrimary),
                        modifier = Modifier.weight(1.4f).testTag("btn_apply_perfection"),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("Aplicar al BMP"))
                    }
                }
            }
        }
    }
}

@Composable
private fun PerfectionCheckRow(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .background(StudioSurfaceVariant)
            .clickable { onChange(!checked) }
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onChange,
            colors = CheckboxDefaults.colors(checkedColor = PhotonFuchsia),
            modifier = Modifier.size(28.dp),
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = StudioOnSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
