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
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.SwapHoriz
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.PatternContainer
import com.example.engine.PatternViewMode
import com.example.engine.PhotonPalette
import com.example.i18n.tr
import com.example.engine.StitchPattern
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonCyanContainer
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.PhotonFuchsia
import com.example.ui.theme.PhotonGold
import com.example.ui.theme.PhotonRose
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderAccent
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioCheckerDark
import com.example.ui.theme.StudioCheckerLight
import com.example.ui.theme.StudioOnPrimary
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceMuted
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceVariant

@Composable
fun PatternLibraryDialog(
    state: StudioUiState,
    viewModel: StudioViewModel,
    onExportPatternBmp: (StitchPattern, Int, Int) -> Unit = { _, _, _ -> },
) {
    if (!state.showPatternLibrary) return

    var selectedContainerId by remember(state.containers) {
        mutableStateOf(
            state.activePattern?.containerId
                ?: state.containers.firstOrNull()?.id
                ?: "c_4x4"
        )
    }
    val selectedContainer = state.containers.firstOrNull { it.id == selectedContainerId }
        ?: state.containers.firstOrNull()

    var showNewContainerForm by remember { mutableStateOf(false) }
    var newWText by remember { mutableStateOf("10") }
    var newHText by remember { mutableStateOf("10") }
    var newNameText by remember { mutableStateOf("") }

    // Inline 2-color picker state synced with active .dis color
    var color1Idx by remember(state.showPatternLibrary) {
        mutableIntStateOf(if (state.activePattern != null) state.patternColor1Idx else state.colorIdx)
    }
    var color2Idx by remember(state.showPatternLibrary) {
        mutableIntStateOf(state.patternColor2Idx)
    }
    var userPickedCustomColors by remember(state.showPatternLibrary) { mutableStateOf(false) }
    var pickingSlot by remember { mutableIntStateOf(0) } // 0 = closed, 1 = Color 1, 2 = Color 2

    val containerPatterns = remember(state.patterns, selectedContainer?.id) {
        if (selectedContainer == null) emptyList()
        else state.patterns.filter { it.containerId == selectedContainer.id }
    }

    Dialog(
        onDismissRequest = { viewModel.setShowPatternLibrary(false) },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f),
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
                                .background(PhotonCyan),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Contenedores de Patterns",
                                style = MaterialTheme.typography.titleLarge,
                                color = StudioOnSurface,
                            )
                            Text(
                                text = "Al elegir una puntada se sincroniza y guarda su color en el .dis",
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioOnSurfaceMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.setShowPatternLibrary(false) }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Cerrar",
                            tint = StudioOnSurfaceMuted,
                        )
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
                    // 1. 2-Color Selector Bar (Color 1 = Puntada / .dis, Color 2 = Fondo)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StudioBackground,
                        border = BorderStroke(1.dp, StudioBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                PatternColorSlotChip(
                                    label = "Color 1 (.dis)",
                                    colorIdx = color1Idx,
                                    selected = pickingSlot == 1,
                                    onClick = { pickingSlot = if (pickingSlot == 1) 0 else 1 },
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = {
                                        val tmp = color1Idx
                                        color1Idx = color2Idx
                                        color2Idx = tmp
                                        userPickedCustomColors = true
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SwapHoriz,
                                        contentDescription = "Intercambiar colores",
                                        tint = PhotonCyan,
                                    )
                                }
                                PatternColorSlotChip(
                                    label = tr("Color 2"),
                                    colorIdx = color2Idx,
                                    selected = pickingSlot == 2,
                                    onClick = { pickingSlot = if (pickingSlot == 2) 0 else 2 },
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            userPickedCustomColors = true
                                            viewModel.togglePatternTransparentBg()
                                        },
                                ) {
                                    Checkbox(
                                        checked = state.patternTransparentBg,
                                        onCheckedChange = {
                                            userPickedCustomColors = true
                                            viewModel.togglePatternTransparentBg()
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = PhotonCyan),
                                    )
                                    Text(
                                        text = tr("Color 2 transparente"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (userPickedCustomColors) {
                                    Surface(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { userPickedCustomColors = false },
                                        shape = RoundedCornerShape(8.dp),
                                        color = PhotonCyanContainer,
                                        border = BorderStroke(1.dp, PhotonCyan),
                                    ) {
                                        Text(
                                            text = tr("Usar color guardado"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PhotonCyan,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }

                            if (pickingSlot != 0) {
                                Text(
                                    text = "Elige Color $pickingSlot (TOP2 / EVO) — se guardará en la puntada y el .dis:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PhotonCyan,
                                )
                                CompactPhotonSwatchPicker(
                                    selectedIdx = if (pickingSlot == 1) color1Idx else color2Idx,
                                    onPick = { chosen ->
                                        if (pickingSlot == 1) color1Idx = chosen else color2Idx = chosen
                                        userPickedCustomColors = true
                                        pickingSlot = 0
                                    },
                                )
                            }
                        }
                    }

                    // 2. Containers Folder Row + Create New Container Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${tr("CARPETAS")} (${state.containers.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = PhotonCyan,
                        )
                        OutlinedButton(
                            onClick = { showNewContainerForm = !showNewContainerForm },
                            border = BorderStroke(1.dp, PhotonCyan),
                            modifier = Modifier.testTag("btn_new_container"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CreateNewFolder,
                                contentDescription = null,
                                tint = PhotonCyan,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("Nuevo contenedor"), color = PhotonCyan, style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    if (showNewContainerForm) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StudioBackground,
                            border = BorderStroke(1.dp, PhotonCyan.copy(alpha = 0.6f)),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = newWText,
                                        onValueChange = { newWText = it.filter(Char::isDigit).take(5) },
                                        label = { Text(tr("Ancho")) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedTextField(
                                        value = newHText,
                                        onValueChange = { newHText = it.filter(Char::isDigit).take(5) },
                                        label = { Text(tr("Alto")) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                OutlinedTextField(
                                    value = newNameText,
                                    onValueChange = { newNameText = it },
                                    label = { Text(tr("Nombre (opcional, ej. Jacquard 1440×6000)")) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Button(
                                    onClick = {
                                        val w = (newWText.toIntOrNull() ?: 10).coerceIn(1, com.example.engine.PatternLimits.MAX_WIDTH)
                                        val h = (newHText.toIntOrNull() ?: 10).coerceIn(1, com.example.engine.PatternLimits.MAX_HEIGHT)
                                        val created = viewModel.createPatternContainer(w, h, newNameText)
                                        selectedContainerId = created.id
                                        showNewContainerForm = false
                                        newNameText = ""
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PhotonCyan,
                                        contentColor = StudioOnPrimary,
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("${tr("Crear carpeta")} ${newWText}×${newHText}")
                                }
                            }
                        }
                    }

                    // Horizontal scrollable folder strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        for (c in state.containers) {
                            val isSel = c.id == selectedContainer?.id
                            val count = state.patterns.count { it.containerId == c.id }
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("container_${c.width}x${c.height}")
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedContainerId = c.id },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSel) PhotonCyanContainer else StudioSurfaceVariant,
                                border = BorderStroke(1.dp, if (isSel) PhotonCyan else StudioBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isSel) Icons.Filled.FolderOpen else Icons.Filled.Folder,
                                        contentDescription = null,
                                        tint = if (isSel) PhotonCyan else PhotonGold,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = c.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSel) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (count > 0) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isSel) PhotonCyan else StudioBackground)
                                                .padding(horizontal = 5.dp, vertical = 1.dp),
                                        ) {
                                            Text(
                                                text = "$count",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSel) StudioOnPrimary else PhotonCyan,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. Selected Container Contents + 3-Way View Mode Selector (Detallada / Íconos / Galería)
                    if (selectedContainer != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${tr("Carpeta")} ${selectedContainer.name} (${selectedContainer.width}×${selectedContainer.height})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { viewModel.openPatternEditor(selectedContainer, null) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PhotonEmerald,
                                    contentColor = StudioOnPrimary,
                                ),
                                modifier = Modifier.testTag("btn_create_pattern"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(tr("Nueva puntada"), style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        // Classic Photon 3-Mode View Bar: Vista detallada (puro texto) | Vista íconos | Vista galería
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PatternViewModeButton(
                                label = tr("Detallada"),
                                icon = Icons.AutoMirrored.Filled.ViewList,
                                selected = state.patternViewMode == PatternViewMode.DETAILED,
                                testTag = "btn_pat_view_detailed",
                                onClick = { viewModel.setPatternViewMode(PatternViewMode.DETAILED) },
                                modifier = Modifier.weight(1f),
                            )
                            PatternViewModeButton(
                                label = tr("Íconos"),
                                icon = Icons.Filled.Apps,
                                selected = state.patternViewMode == PatternViewMode.ICONS,
                                testTag = "btn_pat_view_icons",
                                onClick = { viewModel.setPatternViewMode(PatternViewMode.ICONS) },
                                modifier = Modifier.weight(1f),
                            )
                            PatternViewModeButton(
                                label = tr("Galería"),
                                icon = Icons.Filled.GridView,
                                selected = state.patternViewMode == PatternViewMode.GALLERY,
                                testTag = "btn_pat_view_gallery",
                                onClick = { viewModel.setPatternViewMode(PatternViewMode.GALLERY) },
                                modifier = Modifier.weight(1f),
                            )
                        }

                        if (containerPatterns.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StudioBackground,
                                border = BorderStroke(1.dp, StudioBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "${tr("Carpeta vacía")} (${selectedContainer.width}×${selectedContainer.height})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = tr("Toca «Nueva puntada» para diseñar un pattern o mantén presionada 2s una imagen importada para guardarla aquí."),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    )
                                }
                            }
                        } else {
                            fun resolveColorsFor(pat: StitchPattern): Triple<Int, Int, Boolean> {
                                val effC1 = if (userPickedCustomColors) color1Idx else (pat.defaultColor1Idx ?: color1Idx)
                                val effC2 = if (userPickedCustomColors) color2Idx else (pat.defaultColor2Idx ?: color2Idx)
                                val effTrans = if (userPickedCustomColors) {
                                    state.patternTransparentBg
                                } else if (pat.defaultColor1Idx != null) {
                                    pat.savedTransparentBg
                                } else {
                                    state.patternTransparentBg
                                }
                                return Triple(effC1, effC2, effTrans)
                            }

                            when (state.patternViewMode) {
                                PatternViewMode.DETAILED -> {
                                    // Text-only detailed table view
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = StudioBackground,
                                        border = BorderStroke(1.dp, StudioBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("pattern_list_detailed"),
                                    ) {
                                        Column {
                                            // Table header
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(StudioSurfaceElevated)
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = tr("PUNTADA"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = StudioOnSurfaceMuted,
                                                    modifier = Modifier.weight(1.4f),
                                                )
                                                Text(
                                                    text = "COLOR .DIS",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = StudioOnSurfaceMuted,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                Text(
                                                    text = tr("ACCIONES"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = StudioOnSurfaceMuted,
                                                )
                                            }
                                            HorizontalDivider(color = StudioBorderSubtle)
                                            containerPatterns.forEachIndexed { idx, pat ->
                                                val (effC1, effC2, effTrans) = resolveColorsFor(pat)
                                                PatternDetailedTextRow(
                                                    pattern = pat,
                                                    isActive = state.activePattern?.id == pat.id,
                                                    color1Idx = effC1,
                                                    color2Idx = effC2,
                                                    transparentBg = effTrans,
                                                    hasSavedColor = pat.defaultColor1Idx != null,
                                                    onUse = {
                                                        viewModel.selectPatternForUse(pat, effC1, effC2, effTrans)
                                                    },
                                                    onDownload = { onExportPatternBmp(pat, effC1, effC2) },
                                                    onEdit = { viewModel.openPatternEditor(selectedContainer, pat) },
                                                    onDelete = { viewModel.deletePattern(pat.id) },
                                                )
                                                if (idx < containerPatterns.lastIndex) {
                                                    HorizontalDivider(color = StudioBorderSubtle)
                                                }
                                            }
                                        }
                                    }
                                }

                                PatternViewMode.ICONS -> {
                                    // Compact 3-column icon grid view
                                    val iconRows = containerPatterns.chunked(3)
                                    Column(
                                        modifier = Modifier.testTag("pattern_list_icons"),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        for (row in iconRows) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                for (pat in row) {
                                                    val (effC1, effC2, effTrans) = resolveColorsFor(pat)
                                                    PatternIconTile(
                                                        pattern = pat,
                                                        isActive = state.activePattern?.id == pat.id,
                                                        palette = viewModel.palette,
                                                        color1Idx = effC1,
                                                        color2Idx = effC2,
                                                        transparentBg = effTrans,
                                                        onUse = {
                                                            viewModel.selectPatternForUse(pat, effC1, effC2, effTrans)
                                                        },
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                }
                                                repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                                            }
                                        }
                                    }
                                }

                                PatternViewMode.GALLERY -> {
                                    // Large 2-column tiled gallery cards
                                    val rows = containerPatterns.chunked(2)
                                    Column(
                                        modifier = Modifier.testTag("pattern_list_gallery"),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        for (row in rows) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                for (pat in row) {
                                                    val (effC1, effC2, effTrans) = resolveColorsFor(pat)
                                                    PatternTileCard(
                                                        pattern = pat,
                                                        isActive = state.activePattern?.id == pat.id,
                                                        palette = viewModel.palette,
                                                        color1Idx = effC1,
                                                        color2Idx = effC2,
                                                        transparentBg = effTrans,
                                                        onUse = {
                                                            viewModel.selectPatternForUse(pat, effC1, effC2, effTrans)
                                                        },
                                                        onDownload = { onExportPatternBmp(pat, effC1, effC2) },
                                                        onEdit = { viewModel.openPatternEditor(selectedContainer, pat) },
                                                        onDelete = { viewModel.deletePattern(pat.id) },
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                }
                                                if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom footer: return to Solid Color mode button if a pattern is active
                if (state.activePattern != null) {
                    HorizontalDivider(color = StudioBorder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Activo: ${state.activePattern.name} (#${state.patternColor1Idx})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PhotonCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(
                            onClick = {
                                viewModel.clearActivePattern()
                                viewModel.setShowPatternLibrary(false)
                            },
                            border = BorderStroke(1.dp, PhotonRose),
                        ) {
                            Text(tr("Usar Color Sólido"), color = PhotonRose, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PatternViewModeButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(8.dp)
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (selected) PhotonCyanContainer else StudioBackground,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) PhotonCyan else StudioBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) PhotonCyan else StudioOnSurfaceMuted,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) PhotonCyan else StudioOnSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PatternDetailedTextRow(
    pattern: StitchPattern,
    isActive: Boolean,
    color1Idx: Int,
    color2Idx: Int,
    transparentBg: Boolean,
    hasSavedColor: Boolean,
    onUse: () -> Unit,
    onDownload: () -> Unit = {},
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val c1 = PhotonPalette.colorForIndex(color1Idx)
    val c2 = PhotonPalette.colorForIndex(color2Idx)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isActive) PhotonCyanContainer else StudioBackground)
            .clickable(onClick = onUse)
            .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1.4f)) {
            Text(
                text = pattern.name,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isActive) PhotonCyan else StudioOnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${pattern.width}×${pattern.height} · ${if (pattern.isMultiColor) "Multi" else "2 col"}${if (transparentBg) " · Fondo transp." else ""}",
                style = MaterialTheme.typography.labelSmall,
                color = StudioOnSurfaceMuted,
                maxLines = 1,
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp),
        ) {
            Text(
                text = if (pattern.isMultiColor) "Paleta propia" else "#${c1.idx} ${c1.name}",
                style = MaterialTheme.typography.labelSmall,
                color = StudioOnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (pattern.isMultiColor) {
                    "Guardado"
                } else if (hasSavedColor) {
                    "C2: #${c2.idx} · Guardado"
                } else {
                    "C2: #${c2.idx} · Auto"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (hasSavedColor) PhotonEmerald else StudioOnSurfaceMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDownload) {
                Icon(
                    imageVector = Icons.Filled.Download,
                    contentDescription = "Descargar puntada BMP",
                    tint = PhotonCyan,
                    modifier = Modifier.size(18.dp),
                )
            }
            if (!pattern.isMultiColor) {
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Editar puntada",
                        tint = StudioOnSurfaceMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Eliminar puntada",
                    tint = PhotonRose,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun PatternIconTile(
    pattern: StitchPattern,
    isActive: Boolean,
    palette: ByteArray,
    color1Idx: Int,
    color2Idx: Int,
    transparentBg: Boolean,
    onUse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tileImg = remember(pattern, color1Idx, color2Idx, transparentBg) {
        pattern.toPreviewBitmap(palette, color1Idx, color2Idx, transparentBg, maxDim = 256).asImageBitmap()
    }
    val c1 = PhotonPalette.colorForIndex(color1Idx)
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onUse),
        shape = RoundedCornerShape(10.dp),
        color = if (isActive) PhotonCyanContainer else StudioBackground,
        border = BorderStroke(if (isActive) 2.dp else 1.dp, if (isActive) PhotonCyan else StudioBorder),
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .border(1.dp, StudioBorder, RoundedCornerShape(6.dp)),
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawCheckerboard(cellPx = 8f)
                    val halfW = (size.width / 2f).toInt().coerceAtLeast(1)
                    val halfH = (size.height / 2f).toInt().coerceAtLeast(1)
                    for (ry in 0..1) {
                        for (rx in 0..1) {
                            drawImage(
                                image = tileImg,
                                srcOffset = IntOffset.Zero,
                                srcSize = IntSize(tileImg.width, tileImg.height),
                                dstOffset = IntOffset(rx * halfW, ry * halfH),
                                dstSize = IntSize(halfW, halfH),
                                filterQuality = FilterQuality.None,
                            )
                        }
                    }
                }
                if (!pattern.isMultiColor) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(2.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(c1.composeColor)
                            .border(1.dp, Color.White, RoundedCornerShape(3.dp))
                            .padding(horizontal = 3.dp),
                    ) {
                        Text(
                            text = "${c1.idx}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.background(Color.Black.copy(alpha = 0.45f)),
                        )
                    }
                }
            }
            Text(
                text = pattern.name,
                style = MaterialTheme.typography.labelSmall,
                color = if (isActive) PhotonCyan else StudioOnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PatternTileCard(
    pattern: StitchPattern,
    isActive: Boolean,
    palette: ByteArray,
    color1Idx: Int,
    color2Idx: Int,
    transparentBg: Boolean,
    onUse: () -> Unit,
    onDownload: () -> Unit = {},
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tileImg = remember(pattern, color1Idx, color2Idx, transparentBg) {
        pattern.toPreviewBitmap(palette, color1Idx, color2Idx, transparentBg, maxDim = 256).asImageBitmap()
    }
    val c1 = PhotonPalette.colorForIndex(color1Idx)
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onUse),
        shape = RoundedCornerShape(12.dp),
        color = if (isActive) PhotonCyanContainer else StudioBackground,
        border = BorderStroke(if (isActive) 2.dp else 1.dp, if (isActive) PhotonCyan else StudioBorder),
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // 2x2 tiled preview over checkerboard
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, StudioBorder, RoundedCornerShape(8.dp)),
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawCheckerboard(cellPx = 10f)
                    val halfW = (size.width / 2f).toInt().coerceAtLeast(1)
                    val halfH = (size.height / 2f).toInt().coerceAtLeast(1)
                    for (ry in 0..1) {
                        for (rx in 0..1) {
                            drawImage(
                                image = tileImg,
                                srcOffset = IntOffset.Zero,
                                srcSize = IntSize(tileImg.width, tileImg.height),
                                dstOffset = IntOffset(rx * halfW, ry * halfH),
                                dstSize = IntSize(halfW, halfH),
                                filterQuality = FilterQuality.None,
                            )
                        }
                    }
                }
            }

            Text(
                text = pattern.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (!pattern.isMultiColor) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(c1.composeColor)
                                .border(1.dp, StudioBorder, RoundedCornerShape(3.dp)),
                        )
                        Text(
                            text = "#${c1.idx}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PhotonCyan,
                        )
                    } else {
                        Text(
                            text = "Multi",
                            style = MaterialTheme.typography.labelSmall,
                            color = PhotonFuchsia,
                        )
                    }
                }
                Row {
                    IconButton(onClick = onDownload) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = "Descargar puntada BMP",
                            tint = PhotonCyan,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    if (!pattern.isMultiColor) {
                        IconButton(onClick = onEdit) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Editar puntada",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Eliminar puntada",
                            tint = PhotonRose,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PatternColorSlotChip(
    label: String,
    colorIdx: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = PhotonPalette.colorForIndex(colorIdx)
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
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(c.composeColor)
                    .border(1.dp, StudioBorder, RoundedCornerShape(6.dp)),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = PhotonCyan)
                Text(
                    text = "idx ${c.idx}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun CompactPhotonSwatchPicker(
    selectedIdx: Int,
    onPick: (Int) -> Unit,
) {
    val rows = PhotonPalette.ALL_COLORS.chunked(7)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (row in rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                for (c in row) {
                    val isSel = c.idx == selectedIdx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .height(34.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(c.composeColor)
                            .border(
                                width = if (isSel) 2.5.dp else 1.dp,
                                color = if (isSel) PhotonCyan else StudioBorder,
                                shape = RoundedCornerShape(6.dp),
                            )
                            .clickable { onPick(c.idx) },
                        contentAlignment = Alignment.BottomEnd,
                    ) {
                        Text(
                            text = "${c.idx}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier
                                .background(Color.Black.copy(alpha = 0.65f))
                                .padding(horizontal = 2.dp),
                        )
                    }
                }
                repeat(7 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCheckerboard(cellPx: Float) {
    val light = StudioCheckerLight
    val dark = StudioCheckerDark
    var y = 0f
    var row = 0
    while (y < size.height) {
        var x = 0f
        var col = 0
        while (x < size.width) {
            drawRect(
                color = if ((row + col) % 2 == 0) light else dark,
                topLeft = Offset(x, y),
                size = Size(cellPx, cellPx),
            )
            x += cellPx
            col++
        }
        y += cellPx
        row++
    }
}
