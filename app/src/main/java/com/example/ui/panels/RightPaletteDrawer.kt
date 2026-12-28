package com.example.ui.panels

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.PaletteMode
import com.example.i18n.tr
import com.example.engine.PhotonColor
import com.example.engine.PhotonPalette
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.CadPanelBrush
import com.example.ui.theme.CadTabBrush
import com.example.ui.theme.PhotonAmber
import com.example.ui.theme.PhotonAmberContainer
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonCyanContainer
import com.example.ui.theme.PhotonFuchsia
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderAccent
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioOnPrimary
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceMuted
import com.example.ui.theme.StudioOnSurfaceSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceVariant
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun BoxScope.RightEdgeTab(
    isOpen: Boolean,
    activeColorIdx: Int,
    protectedCount: Int,
    onToggle: () -> Unit,
) {
    val activeColor = PhotonPalette.colorForIndex(activeColorIdx)
    val tabShape = RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp)

    AnimatedVisibility(
        visible = !isOpen,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.CenterEnd),
    ) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("tab_right")
                .clip(tabShape)
                .clickable(onClick = onToggle),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Box(
                modifier = Modifier
                    .width(38.dp)
                    .height(112.dp)
                    .clip(tabShape)
                    .background(CadTabBrush)
                    .border(
                        width = 1.dp,
                        color = if (protectedCount > 0) PhotonAmber.copy(alpha = 0.85f) else StudioBorderAccent,
                        shape = tabShape,
                    ),
            ) {
                // Machined right accent rail
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(3.dp)
                        .height(54.dp)
                        .clip(RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp))
                        .background(if (protectedCount > 0) PhotonAmber else PhotonCyan),
                )
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth()
                        .padding(end = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(activeColor.composeColor)
                            .border(1.5.dp, StudioOnSurface.copy(alpha = 0.85f), RoundedCornerShape(5.dp)),
                    )
                    if (protectedCount > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = "Colores protegidos",
                                tint = PhotonAmber,
                                modifier = Modifier.size(11.dp),
                            )
                            Text(
                                text = "$protectedCount",
                                style = MaterialTheme.typography.labelSmall,
                                color = PhotonAmber,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(11.dp))
                    Text(
                        text = stringResource(R.string.tab_right_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioOnSurfaceMuted,
                        modifier = Modifier.rotate(90f),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
fun BoxScope.RightPaletteDrawer(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    val activeColor = PhotonPalette.colorForIndex(state.colorIdx)
    val paletteList = if (state.paletteMode == PaletteMode.TOP2) {
        PhotonPalette.TOP2_COLORS
    } else {
        PhotonPalette.ALL_COLORS
    }
    val drawerShape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp)

    AnimatedVisibility(
        visible = state.rightDrawerOpen,
        enter = slideInHorizontally(
            initialOffsetX = { it },
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        ) + fadeIn(),
        exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(top = 48.dp, bottom = 14.dp),
    ) {
        Surface(
            modifier = Modifier
                .width(294.dp)
                .fillMaxHeight(),
            shape = drawerShape,
            color = Color.Transparent,
            shadowElevation = 18.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .background(CadPanelBrush)
                    .border(1.dp, StudioBorder, drawerShape),
            ) {
                // CAD Elevated Header Band
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioSurfaceElevated)
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(14.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (state.paletteMode == PaletteMode.TOP2) PhotonCyan else PhotonFuchsia
                                ),
                        )
                        Text(
                            text = stringResource(R.string.section_palette).uppercase(),
                            style = MaterialTheme.typography.titleSmall,
                            color = PhotonCyan,
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(StudioSurfaceVariant)
                                .border(1.dp, StudioBorder, RoundedCornerShape(4.dp))
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = if (state.paletteMode == PaletteMode.TOP2) "TOP2 · 21" else "EVO · 57",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.paletteMode == PaletteMode.TOP2) PhotonCyan else PhotonFuchsia,
                            )
                        }
                    }
                    IconButton(
                        onClick = { viewModel.toggleRightDrawer(false) },
                        modifier = Modifier.testTag("btn_close_right"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.action_close_panel),
                            tint = StudioOnSurfaceMuted,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                HorizontalDivider(color = StudioBorderSubtle)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // 1. Color Protection Console Module
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (state.protectedColors.isNotEmpty()) {
                            PhotonAmberContainer
                        } else {
                            StudioBackground
                        },
                        border = BorderStroke(
                            1.dp,
                            if (state.protectedColors.isNotEmpty()) PhotonAmber.copy(alpha = 0.85f) else StudioBorder,
                        ),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_protect_all_active")
                                    .clip(RoundedCornerShape(7.dp))
                                    .clickable { viewModel.protectAllActiveColors() },
                                shape = RoundedCornerShape(7.dp),
                                color = PhotonAmber.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, PhotonAmber.copy(alpha = 0.9f)),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Shield,
                                        contentDescription = null,
                                        tint = PhotonAmber,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.action_protect_all_active),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = StudioOnSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Text(
                                text = tr("Para proteger un solo color: mantén presionado 2 segundos cualquier color de la paleta y toca «Proteger este color». Los colores protegidos no los modifican el contorno, el relleno ni las limpiezas."),
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioOnSurfaceMuted,
                            )

                            if (state.protectedColors.isNotEmpty()) {
                                val sortedProtected = remember(state.protectedColors) {
                                    state.protectedColors.sorted()
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.label_protected_colors_header,
                                            sortedProtected.size,
                                        ).uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PhotonAmber,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("btn_clear_protected")
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(StudioSurfaceVariant)
                                            .border(1.dp, StudioBorder, RoundedCornerShape(5.dp))
                                            .clickable { viewModel.clearProtectedColors() }
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_unprotect_all_colors),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StudioOnSurface,
                                        )
                                    }
                                }

                                val chipRows = sortedProtected.chunked(2)
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    for (chipRow in chipRows) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            for (pIdx in chipRow) {
                                                val pColor = PhotonPalette.colorForIndex(pIdx)
                                                ProtectedColorRemovableChip(
                                                    color = pColor,
                                                    onRemove = { viewModel.unprotectSingleColor(pIdx) },
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                            if (chipRow.size == 1) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Active Pattern 2-Color Slot OR Active Color Telemetry Card
                    val activePat = state.activePattern
                    if (activePat != null && !activePat.isMultiColor) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = PhotonCyanContainer,
                            border = BorderStroke(1.dp, PhotonCyan),
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "PATTERN // ${activePat.name}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = StudioOnSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(5.dp))
                                            .clickable { viewModel.clearActivePattern() }
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("Salir", style = MaterialTheme.typography.labelSmall, color = PhotonCyan)
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    val c1 = PhotonPalette.colorForIndex(state.patternColor1Idx)
                                    val c2 = PhotonPalette.colorForIndex(state.patternColor2Idx)
                                    PatternMiniSlot(
                                        label = "Col 1",
                                        color = c1.composeColor,
                                        selected = state.activePatternColorSlot == 1,
                                        onClick = { viewModel.setActivePatternColorSlot(1) },
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(onClick = { viewModel.swapPatternColors() }) {
                                        Icon(
                                            imageVector = Icons.Filled.SwapHoriz,
                                            contentDescription = "Intercambiar colores",
                                            tint = PhotonCyan,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    PatternMiniSlot(
                                        label = "Col 2",
                                        color = c2.composeColor,
                                        selected = state.activePatternColorSlot == 2,
                                        onClick = { viewModel.setActivePatternColorSlot(2) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = StudioBackground,
                            border = BorderStroke(1.dp, StudioBorder),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(activeColor.composeColor)
                                        .border(1.5.dp, StudioOnSurface.copy(alpha = 0.78f), RoundedCornerShape(7.dp)),
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = activeColor.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = StudioOnSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(PhotonCyanContainer)
                                                .padding(horizontal = 5.dp, vertical = 1.dp),
                                        ) {
                                            Text(
                                                text = "IDX ${activeColor.idx}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = PhotonCyan,
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${activeColor.hex}  ·  ${if (activeColor.isEvo) "EVO" else "TOP2"}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = StudioOnSurfaceSubtle,
                                    )
                                }
                            }
                        }
                    }

                    // 3. TOP2 / EVO Machined Segmented Switcher
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = StudioBackground,
                        border = BorderStroke(1.dp, StudioBorder),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            val top2Selected = state.paletteMode == PaletteMode.TOP2
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_palette_top2")
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (top2Selected) PhotonCyan else Color.Transparent)
                                    .clickable { viewModel.setPaletteMode(PaletteMode.TOP2) }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.palette_top2),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (top2Selected) StudioOnPrimary else StudioOnSurfaceMuted,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_palette_evo")
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (!top2Selected) PhotonFuchsia else Color.Transparent)
                                    .clickable { viewModel.setPaletteMode(PaletteMode.EVO) }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.palette_evo),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (!top2Selected) StudioOnPrimary else StudioOnSurfaceMuted,
                                )
                            }
                        }
                    }

                    // 4. 4-Column Photon Indexed Swatch Matrix
                    val rows = paletteList.chunked(4)
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        for (row in rows) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                for (color in row) {
                                    val isSel = if (state.activePattern != null && !state.activePattern.isMultiColor) {
                                        if (state.activePatternColorSlot == 1) color.idx == state.patternColor1Idx
                                        else color.idx == state.patternColor2Idx
                                    } else {
                                        color.idx == state.colorIdx
                                    }
                                    PhotonSwatchCell(
                                        color = color,
                                        selected = isSel,
                                        isProtected = color.idx in state.protectedColors,
                                        onTap = { viewModel.setActiveColor(color.idx, applyToSelected = true) },
                                        onHoldTwoSeconds = { viewModel.openColorOptions(color.idx) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                repeat(4 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                            }
                        }
                    }

                    HorizontalDivider(color = StudioBorderSubtle)

                    Text(
                        text = "Mantén presionado 2s cualquier color para protegerlo, proteger todo menos ese color o bloquear sus objetos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioOnSurfaceSubtle,
                    )
                }
            }
        }
    }
}

@Composable
private fun PatternMiniSlot(
    label: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(6.dp)
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (selected) StudioSurface else StudioSurfaceVariant,
        border = BorderStroke(1.5.dp, if (selected) PhotonCyan else StudioBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
                    .border(1.dp, StudioOnSurface.copy(alpha = 0.6f), RoundedCornerShape(3.dp)),
            )
            Text(label, style = MaterialTheme.typography.labelSmall, color = StudioOnSurface)
        }
    }
}

@Composable
private fun PhotonSwatchCell(
    color: PhotonColor,
    selected: Boolean,
    isProtected: Boolean,
    onTap: () -> Unit,
    onHoldTwoSeconds: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val latestTap by rememberUpdatedState(onTap)
    val latestHold by rememberUpdatedState(onHoldTwoSeconds)
    var holdProgress by remember { mutableFloatStateOf(0f) }
    val shape = RoundedCornerShape(6.dp)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(46.dp)
            .testTag("swatch_${color.idx}")
            .clip(shape)
            .background(color.composeColor)
            .border(
                width = if (selected) 2.5.dp else if (isProtected) 2.dp else 1.dp,
                color = when {
                    selected -> StudioOnSurface
                    isProtected -> PhotonAmber
                    else -> StudioOnSurface.copy(alpha = 0.24f)
                },
                shape = shape,
            )
            .then(
                if (selected) Modifier.border(1.5.dp, PhotonCyan, shape)
                else Modifier
            )
            .pointerInput(color.idx) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var firedHold = false
                    val holdJob = scope.launch {
                        val startMs = System.currentTimeMillis()
                        val targetMs = 2000L
                        while (true) {
                            delay(30L)
                            val elapsed = System.currentTimeMillis() - startMs
                            if (elapsed >= 250L) {
                                holdProgress = ((elapsed - 250f) / (targetMs - 250f)).coerceIn(0f, 1f)
                            }
                            if (elapsed >= targetMs) {
                                firedHold = true
                                holdProgress = 0f
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                latestHold()
                                break
                            }
                        }
                    }

                    val up = waitForUpOrCancellation()
                    holdJob.cancel()
                    holdProgress = 0f
                    if (up != null && !firedHold) {
                        latestTap()
                    }
                }
            },
    ) {
        if (isProtected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(3.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.Black.copy(alpha = 0.8f))
                    .padding(2.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Protegido",
                    tint = PhotonAmber,
                    modifier = Modifier.size(11.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(3.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.Black.copy(alpha = 0.76f))
                .padding(horizontal = 4.dp, vertical = 1.dp),
        ) {
            Text(
                text = "${color.idx}",
                style = MaterialTheme.typography.labelSmall,
                color = StudioOnSurface,
            )
        }

        if (holdProgress > 0.01f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(holdProgress)
                    .height(4.dp)
                    .background(PhotonAmber),
            )
        }
    }
}

@Composable
private fun ProtectedColorRemovableChip(
    color: PhotonColor,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(6.dp)
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("chip_protected_${color.idx}")
            .clip(shape)
            .clickable(onClick = onRemove),
        shape = shape,
        color = StudioSurfaceVariant,
        border = BorderStroke(1.dp, PhotonAmber.copy(alpha = 0.7f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color.composeColor)
                    .border(1.dp, StudioOnSurface.copy(alpha = 0.65f), RoundedCornerShape(3.dp)),
            )
            Text(
                text = "${color.name} · ${color.idx}",
                style = MaterialTheme.typography.labelSmall,
                color = StudioOnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Quitar protección a ${color.name}",
                tint = PhotonAmber,
                modifier = Modifier.size(13.dp),
            )
        }
    }
}
