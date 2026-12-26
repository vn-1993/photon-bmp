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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.CleanupViewMode
import com.example.engine.DejagAxis
import com.example.engine.EdgeCleanupMode
import com.example.engine.PaletteMode
import com.example.engine.PhotonPalette
import com.example.i18n.tr
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.PhotonAmber
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonCyanContainer
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.PhotonMagenta
import com.example.ui.theme.PhotonMagentaContainer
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

/**
 * Estudio nativo 1:1 para BMPs de Santoni (ZERO anti-aliasing):
 * - Pestaña 1 («Limpiar Dentado»): alisa bordes dentados en rayas diagonales y curvas
 *   a resolución nativa 1:1 sin romper rayas finas ni fusionar rayas paralelas.
 * - Pestaña 2 («Choques 8S»): port nativo del Auto-Cierre de Choques Santoni
 *   (cierra bloques conectados de un color que chocan con una frontera hasta topar con divisores).
 */
@Composable
fun EdgeCleanupDialog(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    val ui = state.edgeCleanupUi ?: return
    val paletteColors = if (state.paletteMode == PaletteMode.EVO) {
        PhotonPalette.ALL_COLORS
    } else {
        PhotonPalette.TOP2_COLORS
    }

    Dialog(
        onDismissRequest = { viewModel.dismissEdgeCleanupDialog() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.97f)
                .fillMaxHeight(0.96f)
                .testTag("edge_cleanup_dialog"),
            shape = RoundedCornerShape(12.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorderAccent),
            shadowElevation = 20.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // 1. Encabezado
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioSurfaceElevated)
                        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoFixHigh,
                            contentDescription = null,
                            tint = if (ui.mode == EdgeCleanupMode.DEJAG) PhotonCyan else PhotonMagenta,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Refinar Bordes · 1:1 Pro"),
                                style = MaterialTheme.typography.titleMedium,
                                color = StudioOnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${state.canvasWidth}×${state.canvasHeight} px · 1:1 · 0% anti-aliasing",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioOnSurfaceMuted,
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.dismissEdgeCleanupDialog() }) {
                        Icon(Icons.Filled.Close, contentDescription = tr("Cerrar"), tint = StudioOnSurfaceMuted)
                    }
                }

                // 2. Pestañas de modo: Dentado | Rectas H/V | Choques 8S
                val activeAccent = when (ui.mode) {
                    EdgeCleanupMode.DEJAG -> PhotonCyan
                    EdgeCleanupMode.STRAIGHTEN_HV -> PhotonEmerald
                    EdgeCleanupMode.CLASH -> PhotonMagenta
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioSurfaceElevated)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CleanupModeTab(
                        label = tr("Refinar Bordes"),
                        selected = ui.mode == EdgeCleanupMode.DEJAG,
                        accent = PhotonCyan,
                        testTag = "tab_cleanup_dejag",
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setEdgeCleanupMode(EdgeCleanupMode.DEJAG) },
                    )
                    CleanupModeTab(
                        label = tr("Ortogonales H/V"),
                        selected = ui.mode == EdgeCleanupMode.STRAIGHTEN_HV,
                        accent = PhotonEmerald,
                        testTag = "tab_cleanup_straighten_hv",
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setEdgeCleanupMode(EdgeCleanupMode.STRAIGHTEN_HV) },
                    )
                    CleanupModeTab(
                        label = tr("Colisiones 8S"),
                        selected = ui.mode == EdgeCleanupMode.CLASH,
                        accent = PhotonMagenta,
                        testTag = "tab_cleanup_clash",
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setEdgeCleanupMode(EdgeCleanupMode.CLASH) },
                    )
                }

                if (ui.working) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = activeAccent,
                    )
                }

                HorizontalDivider(color = StudioBorderSubtle)

                // 3. Vista previa interactiva con Zoom al cambio + Después / Cambios / Antes
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.95f)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val preview = ui.previewBitmap
                    if (preview != null) {
                        val focusKey = "${ui.mode}_${ui.zoomToFocus}_${ui.focusIndex}"
                        ZoomableBitmapPreview(
                            bitmap = preview,
                            previewKey = focusKey,
                            contentDescription = tr("Vista previa de limpieza"),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(StudioBackground),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(tr("Calculando vista previa…"), color = StudioOnSurfaceMuted)
                        }
                    }

                    // Barra compacta: Después / Cambios (magenta) / Antes + Zoom al cambio + Siguiente zona
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CompactFilterChip(
                            label = tr("Después"),
                            selected = ui.viewMode == CleanupViewMode.AFTER,
                            accent = PhotonEmerald,
                            onClick = { viewModel.setEdgeCleanupViewMode(CleanupViewMode.AFTER) },
                        )
                        CompactFilterChip(
                            label = tr("Cambios"),
                            selected = ui.viewMode == CleanupViewMode.DIFF,
                            accent = PhotonMagenta,
                            onClick = { viewModel.setEdgeCleanupViewMode(CleanupViewMode.DIFF) },
                        )
                        CompactFilterChip(
                            label = tr("Antes"),
                            selected = ui.viewMode == CleanupViewMode.BEFORE,
                            accent = PhotonAmber,
                            onClick = { viewModel.setEdgeCleanupViewMode(CleanupViewMode.BEFORE) },
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        CompactFilterChip(
                            label = tr("Zoom cambio"),
                            selected = ui.zoomToFocus,
                            accent = PhotonCyan,
                            leadingIcon = Icons.Filled.ZoomIn,
                            onClick = { viewModel.toggleEdgeCleanupZoomToFocus() },
                        )
                        if (ui.focusPoints.size > 1) {
                            CompactFilterChip(
                                label = "${ui.focusIndex + 1}/${ui.focusPoints.size}",
                                selected = false,
                                accent = PhotonCyan,
                                leadingIcon = Icons.AutoMirrored.Filled.NavigateNext,
                                onClick = { viewModel.nextEdgeCleanupFocus() },
                            )
                        }
                    }

                    // Resumen numérico en vivo
                    val statsText = when {
                        ui.working -> tr("Calculando vista previa…")
                        ui.changedPixels == 0 -> tr("Sin cambios con esta configuración")
                        ui.mode == EdgeCleanupMode.CLASH ->
                            "${tr("Choques cerrados")}: ${ui.regionsAffected} · ${ui.changedPixels} px"
                        else ->
                            "${tr("Corregidos")}: ${ui.changedPixels} px · ${tr("Bordes")}: ${ui.regionsAffected}"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = statsText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (ui.changedPixels > 0) PhotonEmerald else StudioOnSurfaceMuted,
                        )
                        if (state.protectedColors.isNotEmpty()) {
                            Text(
                                text = "🛡️ ${state.protectedColors.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PhotonAmber,
                            )
                        }
                    }
                }

                HorizontalDivider(color = StudioBorderSubtle)

                // 4. Controles del modo activo
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.05f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (ui.mode) {
                        EdgeCleanupMode.DEJAG -> DejagControlsPanel(
                            ui = ui,
                            paletteColors = paletteColors,
                            viewModel = viewModel,
                        )
                        EdgeCleanupMode.STRAIGHTEN_HV -> StraightenHVControlsPanel(
                            ui = ui,
                            paletteColors = paletteColors,
                            viewModel = viewModel,
                        )
                        EdgeCleanupMode.CLASH -> ClashControlsPanel(
                            ui = ui,
                            paletteColors = paletteColors,
                            viewModel = viewModel,
                        )
                    }
                }

                HorizontalDivider(color = StudioBorderSubtle)

                // 5. Pie de diálogo: Cancelar / Aplicar al BMP
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioSurfaceElevated)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = { viewModel.dismissEdgeCleanupDialog() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(tr("Cancelar"), color = StudioOnSurface)
                    }
                    Button(
                        onClick = { viewModel.applyEdgeCleanup() },
                        enabled = !ui.working && ui.changedPixels > 0,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = activeAccent,
                            contentColor = StudioOnPrimary,
                        ),
                        modifier = Modifier
                            .weight(1.5f)
                            .testTag("btn_apply_edge_cleanup"),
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
private fun DejagControlsPanel(
    ui: com.example.studio.EdgeCleanupUiState,
    paletteColors: List<com.example.engine.PhotonColor>,
    viewModel: StudioViewModel,
) {
    val opts = ui.dejagOptions

    Text(
        text = tr("Suaviza escalones y dientes en diagonales o curvas a resolución 1:1 sin romper rayas finas."),
        style = MaterialTheme.typography.bodySmall,
        color = StudioOnSurfaceMuted,
    )

    // Color a limpiar (Todos o un color específico del lienzo)
    OptionalColorSelectorSection(
        title = tr("Color a limpiar (dentado)"),
        noneLabel = tr("Todos"),
        selectedIdx = opts.targetColorIdx,
        canvasColors = ui.canvasColors,
        paletteColors = paletteColors,
        accent = PhotonCyan,
        onSelect = { idx -> viewModel.updateDejagOptions { it.copy(targetColorIdx = idx) } },
    )

    // Color vecino / fondo (Cualquiera o uno específico como #1 Negro)
    OptionalColorSelectorSection(
        title = tr("Solo contra color de fondo (opcional)"),
        noneLabel = tr("Cualquiera"),
        selectedIdx = opts.bgColorIdx,
        canvasColors = ui.canvasColors,
        paletteColors = paletteColors,
        accent = PhotonEmerald,
        onSelect = { idx -> viewModel.updateDejagOptions { it.copy(bgColorIdx = idx) } },
    )

    // Intensidad de suavizado (1..5)
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = "${tr("Intensidad de suavizado")}: ${opts.strength}",
            style = MaterialTheme.typography.labelMedium,
            color = PhotonCyan,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (level in 1..5) {
                val sel = opts.strength == level
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (sel) PhotonCyanContainer else StudioSurfaceVariant)
                        .border(1.dp, if (sel) PhotonCyan else StudioBorderSubtle, RoundedCornerShape(7.dp))
                        .clickable { viewModel.updateDejagOptions { it.copy(strength = level) } }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "$level",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                        color = if (sel) PhotonCyan else StudioOnSurface,
                    )
                }
            }
        }
    }

    // Pasadas (1x / 2x / 3x) y Eje (Ambos / Vertical / Horizontal)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = tr("Pasadas"),
                style = MaterialTheme.typography.labelMedium,
                color = StudioOnSurfaceMuted,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                for (p in 1..3) {
                    CompactFilterChip(
                        label = "${p}x",
                        selected = opts.passes == p,
                        accent = PhotonCyan,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.updateDejagOptions { it.copy(passes = p) } },
                    )
                }
            }
        }
        Column(modifier = Modifier.weight(1.45f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = tr("Dirección"),
                style = MaterialTheme.typography.labelMedium,
                color = StudioOnSurfaceMuted,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                CompactFilterChip(
                    label = tr("Ambos"),
                    selected = opts.axis == DejagAxis.BOTH,
                    accent = PhotonCyan,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.updateDejagOptions { it.copy(axis = DejagAxis.BOTH) } },
                )
                CompactFilterChip(
                    label = "↕",
                    selected = opts.axis == DejagAxis.VERTICAL,
                    accent = PhotonCyan,
                    modifier = Modifier.weight(0.7f),
                    onClick = { viewModel.updateDejagOptions { it.copy(axis = DejagAxis.VERTICAL) } },
                )
                CompactFilterChip(
                    label = "↔",
                    selected = opts.axis == DejagAxis.HORIZONTAL,
                    accent = PhotonCyan,
                    modifier = Modifier.weight(0.7f),
                    onClick = { viewModel.updateDejagOptions { it.copy(axis = DejagAxis.HORIZONTAL) } },
                )
            }
        }
    }

    // Toggles de precisión
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CompactFilterChip(
            label = tr("Quitar dientes 1 px"),
            selected = opts.remove1PxTeeth,
            accent = PhotonEmerald,
            modifier = Modifier.weight(1f),
            onClick = { viewModel.updateDejagOptions { it.copy(remove1PxTeeth = !it.remove1PxTeeth) } },
        )
        CompactFilterChip(
            label = tr("Proteger rayas finas"),
            selected = opts.preserveThinWidth,
            accent = PhotonAmber,
            modifier = Modifier.weight(1f),
            onClick = { viewModel.updateDejagOptions { it.copy(preserveThinWidth = !it.preserveThinWidth) } },
        )
    }
}

@Composable
private fun StraightenHVControlsPanel(
    ui: com.example.studio.EdgeCleanupUiState,
    paletteColors: List<com.example.engine.PhotonColor>,
    viewModel: StudioViewModel,
) {
    val opts = ui.straightenOptions

    Text(
        text = tr("Endereza rayas y bordes casi horizontales o verticales (elimina escalones largos de 1–4 px) sin tocar diagonales ni curvas."),
        style = MaterialTheme.typography.bodySmall,
        color = StudioOnSurfaceMuted,
    )

    // Color a enderezar
    OptionalColorSelectorSection(
        title = tr("Color a enderezar (H/V)"),
        noneLabel = tr("Todos"),
        selectedIdx = opts.targetColorIdx,
        canvasColors = ui.canvasColors,
        paletteColors = paletteColors,
        accent = PhotonEmerald,
        onSelect = { idx -> viewModel.updateStraightenOptions { it.copy(targetColorIdx = idx) } },
    )

    // Color de fondo opcional
    OptionalColorSelectorSection(
        title = tr("Solo contra color de fondo (opcional)"),
        noneLabel = tr("Cualquiera"),
        selectedIdx = opts.bgColorIdx,
        canvasColors = ui.canvasColors,
        paletteColors = paletteColors,
        accent = PhotonCyan,
        onSelect = { idx -> viewModel.updateStraightenOptions { it.copy(bgColorIdx = idx) } },
    )

    // Tolerancia de desvío (1..4 px)
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = "${tr("Tolerancia de desvío")}: ±${opts.tolerancePx} px",
            style = MaterialTheme.typography.labelMedium,
            color = PhotonEmerald,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (tol in 1..4) {
                CompactFilterChip(
                    label = "$tol px",
                    selected = opts.tolerancePx == tol,
                    accent = PhotonEmerald,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.updateStraightenOptions { it.copy(tolerancePx = tol) } },
                )
            }
        }
    }

    // Largo mínimo de tramo recto + Dirección (Ambos / ↕ Vertical / ↔ Horizontal)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1.1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = tr("Largo mínimo"),
                style = MaterialTheme.typography.labelMedium,
                color = StudioOnSurfaceMuted,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (ml in listOf(8, 12, 20)) {
                    CompactFilterChip(
                        label = "${ml}px",
                        selected = opts.minLineLength == ml,
                        accent = PhotonEmerald,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.updateStraightenOptions { it.copy(minLineLength = ml) } },
                    )
                }
            }
        }
        Column(modifier = Modifier.weight(1.35f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = tr("Dirección"),
                style = MaterialTheme.typography.labelMedium,
                color = StudioOnSurfaceMuted,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                CompactFilterChip(
                    label = tr("Ambos"),
                    selected = opts.axis == DejagAxis.BOTH,
                    accent = PhotonEmerald,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.updateStraightenOptions { it.copy(axis = DejagAxis.BOTH) } },
                )
                CompactFilterChip(
                    label = "↕",
                    selected = opts.axis == DejagAxis.VERTICAL,
                    accent = PhotonEmerald,
                    modifier = Modifier.weight(0.65f),
                    onClick = { viewModel.updateStraightenOptions { it.copy(axis = DejagAxis.VERTICAL) } },
                )
                CompactFilterChip(
                    label = "↔",
                    selected = opts.axis == DejagAxis.HORIZONTAL,
                    accent = PhotonEmerald,
                    modifier = Modifier.weight(0.65f),
                    onClick = { viewModel.updateStraightenOptions { it.copy(axis = DejagAxis.HORIZONTAL) } },
                )
            }
        }
    }

    // Toggles de precisión
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CompactFilterChip(
            label = tr("Quitar dientes 1 px"),
            selected = opts.remove1PxTeeth,
            accent = PhotonCyan,
            modifier = Modifier.weight(1f),
            onClick = { viewModel.updateStraightenOptions { it.copy(remove1PxTeeth = !it.remove1PxTeeth) } },
        )
        CompactFilterChip(
            label = tr("Proteger rayas finas"),
            selected = opts.preserveThinWidth,
            accent = PhotonAmber,
            modifier = Modifier.weight(1f),
            onClick = { viewModel.updateStraightenOptions { it.copy(preserveThinWidth = !it.preserveThinWidth) } },
        )
    }
}

@Composable
private fun ClashControlsPanel(
    ui: com.example.studio.EdgeCleanupUiState,
    paletteColors: List<com.example.engine.PhotonColor>,
    viewModel: StudioViewModel,
) {
    val opts = ui.clashOptions

    Text(
        text = tr("Cierra bloques conectados del color objetivo que chocan con la frontera, deteniéndose al topar con divisores."),
        style = MaterialTheme.typography.bodySmall,
        color = StudioOnSurfaceMuted,
    )

    // 1. Color a cerrar (ej. #9 Azul rey)
    RequiredColorSelectorSection(
        title = tr("Color a cerrar (ej. Azul #9)"),
        selectedIdx = opts.targetIdx,
        canvasColors = ui.canvasColors,
        paletteColors = paletteColors,
        accent = PhotonCyan,
        onSelect = { idx -> viewModel.updateClashOptions { it.copy(targetIdx = idx) } },
    )

    // 2. Si choca con (ej. #50 Celeste / Cian)
    RequiredColorSelectorSection(
        title = tr("Si choca con (ej. Cian #50)"),
        selectedIdx = opts.borderIdx,
        canvasColors = ui.canvasColors,
        paletteColors = paletteColors,
        accent = PhotonMagenta,
        onSelect = { idx -> viewModel.updateClashOptions { it.copy(borderIdx = idx) } },
    )

    // 3. Cambiar a (ej. #1 Negro)
    RequiredColorSelectorSection(
        title = tr("Cambiar a (ej. Negro #1)"),
        selectedIdx = opts.replaceIdx,
        canvasColors = ui.canvasColors,
        paletteColors = paletteColors,
        accent = PhotonEmerald,
        onSelect = { idx -> viewModel.updateClashOptions { it.copy(replaceIdx = idx) } },
    )

    // 4. Tolerancia si solo hay color de reemplazo antes del choque (0..3 px)
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = tr("Tolerancia antes del choque"),
            style = MaterialTheme.typography.labelMedium,
            color = PhotonCyan,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (gap in 0..3) {
                val label = if (gap == 0) "0 px" else "$gap px"
                CompactFilterChip(
                    label = label,
                    selected = opts.gapPx == gap,
                    accent = PhotonCyan,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.updateClashOptions { it.copy(gapPx = gap) } },
                )
            }
        }
    }

    // 5. Toque diagonal
    CompactFilterChip(
        label = tr("Incluir toque diagonal"),
        selected = opts.includeDiag,
        accent = PhotonMagenta,
        modifier = Modifier.fillMaxWidth(),
        onClick = { viewModel.updateClashOptions { it.copy(includeDiag = !it.includeDiag) } },
    )
}

@Composable
private fun OptionalColorSelectorSection(
    title: String,
    noneLabel: String,
    selectedIdx: Int?,
    canvasColors: List<Int>,
    paletteColors: List<com.example.engine.PhotonColor>,
    accent: Color,
    onSelect: (Int?) -> Unit,
) {
    var showFullPalette by remember { mutableStateOf(false) }
    val selectedColor = selectedIdx?.let { PhotonPalette.colorForIndex(it) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
            )
            Text(
                text = if (selectedColor != null) "#${selectedColor.idx} ${tr(selectedColor.name)}" else noneLabel,
                style = MaterialTheme.typography.labelSmall,
                color = StudioOnSurface,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompactFilterChip(
                label = noneLabel,
                selected = selectedIdx == null,
                accent = accent,
                onClick = { onSelect(null) },
            )
            for (idx in canvasColors.take(12)) {
                ColorChipItem(
                    idx = idx,
                    selected = selectedIdx == idx,
                    accent = accent,
                    onClick = { onSelect(idx) },
                )
            }
            CompactFilterChip(
                label = if (showFullPalette) tr("Ocultar") else tr("Más"),
                selected = showFullPalette,
                accent = StudioOnSurfaceMuted,
                leadingIcon = Icons.Filled.Tune,
                onClick = { showFullPalette = !showFullPalette },
            )
        }

        if (showFullPalette) {
            FullPaletteMiniGrid(
                paletteColors = paletteColors,
                selectedIdx = selectedIdx,
                accent = accent,
                onSelect = {
                    onSelect(it)
                    showFullPalette = false
                },
            )
        }
    }
}

@Composable
private fun RequiredColorSelectorSection(
    title: String,
    selectedIdx: Int,
    canvasColors: List<Int>,
    paletteColors: List<com.example.engine.PhotonColor>,
    accent: Color,
    onSelect: (Int) -> Unit,
) {
    var showFullPalette by remember { mutableStateOf(false) }
    val selectedColor = PhotonPalette.colorForIndex(selectedIdx)
    val quickList = remember(canvasColors, selectedIdx) {
        val list = ArrayList<Int>(canvasColors.size + 1)
        list.add(selectedIdx)
        for (c in canvasColors) {
            if (c !in list) list.add(c)
        }
        list.take(12)
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(selectedColor.composeColor)
                        .border(1.dp, StudioOnSurface.copy(alpha = 0.6f), RoundedCornerShape(3.dp)),
                )
                Text(
                    text = "#${selectedColor.idx} ${tr(selectedColor.name)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioOnSurface,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (idx in quickList) {
                ColorChipItem(
                    idx = idx,
                    selected = selectedIdx == idx,
                    accent = accent,
                    onClick = { onSelect(idx) },
                )
            }
            CompactFilterChip(
                label = if (showFullPalette) tr("Ocultar") else tr("Paleta"),
                selected = showFullPalette,
                accent = StudioOnSurfaceMuted,
                leadingIcon = Icons.Filled.Tune,
                onClick = { showFullPalette = !showFullPalette },
            )
        }

        if (showFullPalette) {
            FullPaletteMiniGrid(
                paletteColors = paletteColors,
                selectedIdx = selectedIdx,
                accent = accent,
                onSelect = {
                    onSelect(it)
                    showFullPalette = false
                },
            )
        }
    }
}

@Composable
private fun ColorChipItem(
    idx: Int,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val pc = PhotonPalette.colorForIndex(idx)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) accent.copy(alpha = 0.18f) else StudioSurfaceVariant)
            .border(
                width = if (selected) 1.8.dp else 1.dp,
                color = if (selected) accent else StudioBorderSubtle,
                shape = RoundedCornerShape(8.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(pc.composeColor)
                .border(1.dp, StudioOnSurface.copy(alpha = 0.45f), RoundedCornerShape(4.dp)),
        )
        Text(
            text = "#${pc.idx}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) accent else StudioOnSurface,
        )
    }
}

@Composable
private fun FullPaletteMiniGrid(
    paletteColors: List<com.example.engine.PhotonColor>,
    selectedIdx: Int?,
    accent: Color,
    onSelect: (Int) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(StudioBackground)
            .border(1.dp, StudioBorderSubtle, RoundedCornerShape(8.dp))
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        for (rowColors in paletteColors.chunked(7)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                for (pc in rowColors) {
                    val isSel = selectedIdx == pc.idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(5.dp))
                            .background(pc.composeColor)
                            .border(
                                width = if (isSel) 2.5.dp else 1.dp,
                                color = if (isSel) accent else StudioBorder,
                                shape = RoundedCornerShape(5.dp),
                            )
                            .clickable { onSelect(pc.idx) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSel) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = if (pc.r + pc.g + pc.b > 380) Color.Black else Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
                repeat(7 - rowColors.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CleanupModeTab(
    label: String,
    selected: Boolean,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) accent.copy(alpha = 0.18f) else StudioSurfaceVariant)
            .border(
                width = if (selected) 1.6.dp else 1.dp,
                color = if (selected) accent else StudioBorderSubtle,
                shape = RoundedCornerShape(8.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) accent else StudioOnSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CompactFilterChip(
    label: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(if (selected) accent.copy(alpha = 0.18f) else StudioSurfaceVariant)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accent else StudioBorderSubtle,
                shape = RoundedCornerShape(7.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (selected) accent else StudioOnSurfaceMuted,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) accent else StudioOnSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
