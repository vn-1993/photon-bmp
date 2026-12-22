package com.example.ui.panels

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.MirrorMode
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.CadPanelBrush
import com.example.ui.theme.CadTabBrush
import com.example.ui.theme.PhotonAmber
import com.example.ui.theme.PhotonAmberContainer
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
import com.example.ui.theme.StudioOnSurfaceSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceVariant
import kotlin.math.roundToInt

@Composable
fun BoxScope.TopEdgeTab(
    isOpen: Boolean,
    fileName: String,
    mirrorMode: MirrorMode,
    onToggle: () -> Unit,
) {
    AnimatedVisibility(
        visible = !isOpen,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .align(Alignment.TopCenter)
            .statusBarsPadding(),
    ) {
        val tabShape = RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp)
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("tab_top")
                .clip(tabShape)
                .clickable(onClick = onToggle),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .clip(tabShape)
                    .background(CadTabBrush)
                    .border(1.dp, StudioBorderAccent, tabShape)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(PhotonCyan),
                    )
                    Text(
                        text = "PHOTON CAD",
                        style = MaterialTheme.typography.titleSmall,
                        color = StudioOnSurface,
                    )
                    if (mirrorMode != MirrorMode.NONE) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(PhotonCyanContainer)
                                .border(1.dp, PhotonCyan.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = if (mirrorMode == MirrorMode.CYLINDER) "720|720" else "360|360",
                                style = MaterialTheme.typography.labelSmall,
                                color = PhotonCyan,
                            )
                        }
                    } else if (fileName.isNotBlank()) {
                        Text(
                            text = fileName.take(14),
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioOnSurfaceSubtle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.tab_top_label),
                        tint = PhotonCyan,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun BoxScope.TopStudioDrawer(
    state: StudioUiState,
    viewModel: StudioViewModel,
    onOpenBmpClick: () -> Unit,
    onImportOverlayClick: () -> Unit,
    onSaveBmpClick: () -> Unit,
) {
    var mirrorMenuExpanded by remember { mutableStateOf(false) }
    val drawerShape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)

    AnimatedVisibility(
        visible = state.topDrawerOpen,
        enter = slideInVertically(
            initialOffsetY = { -it },
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        ) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = Modifier.align(Alignment.TopCenter),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = drawerShape,
            color = Color.Transparent,
            shadowElevation = 16.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CadPanelBrush)
                    .border(1.dp, StudioBorder, drawerShape),
            ) {
                // CAD Command Bar Telemetry Header Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioSurfaceElevated)
                        .statusBarsPadding()
                        .padding(start = 12.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(PhotonCyan),
                        )
                        Text(
                            text = "PHOTON // CAD",
                            style = MaterialTheme.typography.titleSmall,
                            color = PhotonCyan,
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(12.dp)
                                .background(StudioBorder),
                        )
                        Text(
                            text = state.fileName,
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioOnSurfaceMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (state.protectedColors.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(PhotonAmberContainer)
                                    .border(1.dp, PhotonAmber.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    text = "PROT:${state.protectedColors.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PhotonAmber,
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { viewModel.toggleTopDrawer(false) },
                        modifier = Modifier.testTag("btn_close_top"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowUp,
                            contentDescription = stringResource(R.string.action_close_panel),
                            tint = StudioOnSurfaceMuted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                HorizontalDivider(color = StudioBorderSubtle)

                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Row 1: File & Overlay Command Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CadCommandButton(
                            label = stringResource(R.string.action_open_bmp),
                            icon = Icons.Filled.FolderOpen,
                            containerColor = PhotonCyanContainer,
                            contentColor = StudioOnSurface,
                            iconTint = PhotonCyan,
                            borderColor = PhotonCyan.copy(alpha = 0.8f),
                            testTag = "btn_open_bmp",
                            onClick = onOpenBmpClick,
                        )
                        CadCommandButton(
                            label = "Importar encima",
                            icon = Icons.Filled.AddPhotoAlternate,
                            containerColor = PhotonMagentaContainer,
                            contentColor = StudioOnSurface,
                            iconTint = PhotonMagenta,
                            borderColor = PhotonMagenta.copy(alpha = 0.8f),
                            testTag = "btn_import_overlay",
                            onClick = onImportOverlayClick,
                        )
                        CadCommandButton(
                            label = stringResource(R.string.action_new_canvas),
                            icon = Icons.Filled.AddBox,
                            containerColor = StudioSurfaceVariant,
                            contentColor = StudioOnSurface,
                            iconTint = StudioOnSurfaceMuted,
                            borderColor = StudioBorder,
                            testTag = "btn_new_canvas",
                            onClick = { viewModel.setShowNewDialog(true) },
                        )
                        CadVerticalDivider()
                        CadCommandButton(
                            label = stringResource(R.string.action_save_bmp),
                            icon = Icons.Filled.Download,
                            containerColor = PhotonEmerald,
                            contentColor = StudioOnPrimary,
                            iconTint = StudioOnPrimary,
                            borderColor = PhotonEmerald,
                            testTag = "btn_save_bmp",
                            onClick = onSaveBmpClick,
                        )
                    }

                    // Row 2: Undo/Redo, Mirror, Guides, Loupe, Zoom
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        // Undo / Redo machined capsule
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = StudioBackground,
                            border = BorderStroke(1.dp, StudioBorder),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { viewModel.undo() },
                                    enabled = state.canUndo,
                                    modifier = Modifier.testTag("btn_undo"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Undo,
                                        contentDescription = stringResource(R.string.action_undo),
                                        tint = if (state.canUndo) StudioOnSurface else StudioOnSurfaceSubtle.copy(alpha = 0.35f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(20.dp)
                                        .background(StudioBorderSubtle),
                                )
                                IconButton(
                                    onClick = { viewModel.redo() },
                                    enabled = state.canRedo,
                                    modifier = Modifier.testTag("btn_redo"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Redo,
                                        contentDescription = stringResource(R.string.action_redo),
                                        tint = if (state.canRedo) StudioOnSurface else StudioOnSurfaceSubtle.copy(alpha = 0.35f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        CadVerticalDivider()

                        // Mirror Mode Selector
                        Box {
                            val mirrorLabel = when (state.mirrorMode) {
                                MirrorMode.NONE -> stringResource(R.string.mirror_none)
                                MirrorMode.FACE -> stringResource(R.string.mirror_face)
                                MirrorMode.CYLINDER -> stringResource(R.string.mirror_cylinder)
                            }
                            val mirrorActive = state.mirrorMode != MirrorMode.NONE
                            CadCommandButton(
                                label = mirrorLabel,
                                icon = Icons.Filled.Flip,
                                containerColor = if (mirrorActive) PhotonCyanContainer else StudioSurfaceVariant,
                                contentColor = if (mirrorActive) PhotonCyan else StudioOnSurface,
                                iconTint = if (mirrorActive) PhotonCyan else StudioOnSurfaceMuted,
                                borderColor = if (mirrorActive) PhotonCyan else StudioBorder,
                                testTag = "btn_mirror_mode",
                                onClick = { mirrorMenuExpanded = true },
                            )
                            DropdownMenu(
                                expanded = mirrorMenuExpanded,
                                onDismissRequest = { mirrorMenuExpanded = false },
                                containerColor = StudioSurfaceElevated,
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.mirror_none)) },
                                    onClick = {
                                        mirrorMenuExpanded = false
                                        viewModel.setMirrorMode(MirrorMode.NONE)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Espejo cara 360|360") },
                                    onClick = {
                                        mirrorMenuExpanded = false
                                        viewModel.setMirrorMode(MirrorMode.FACE)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Espejo cilindro 720|720") },
                                    onClick = {
                                        mirrorMenuExpanded = false
                                        viewModel.setMirrorMode(MirrorMode.CYLINDER)
                                    },
                                )
                            }
                        }

                        CadCommandButton(
                            label = stringResource(R.string.action_guides),
                            icon = Icons.Filled.GridOn,
                            containerColor = if (state.showGuides) PhotonCyanContainer else StudioSurfaceVariant,
                            contentColor = if (state.showGuides) PhotonCyan else StudioOnSurfaceMuted,
                            iconTint = if (state.showGuides) PhotonCyan else StudioOnSurfaceSubtle,
                            borderColor = if (state.showGuides) PhotonCyan else StudioBorder,
                            testTag = "btn_toggle_guides",
                            onClick = { viewModel.toggleGuides() },
                        )

                        CadCommandButton(
                            label = stringResource(R.string.action_loupe),
                            icon = Icons.Filled.Search,
                            containerColor = if (state.loupeEnabled) PhotonCyanContainer else StudioSurfaceVariant,
                            contentColor = if (state.loupeEnabled) PhotonCyan else StudioOnSurfaceMuted,
                            iconTint = if (state.loupeEnabled) PhotonCyan else StudioOnSurfaceSubtle,
                            borderColor = if (state.loupeEnabled) PhotonCyan else StudioBorder,
                            testTag = "btn_toggle_loupe",
                            onClick = { viewModel.toggleLoupe() },
                        )

                        CadVerticalDivider()

                        // Zoom controls group
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = StudioBackground,
                            border = BorderStroke(1.dp, StudioBorder),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { viewModel.zoomBy(1f / 1.35f) },
                                    modifier = Modifier.testTag("btn_zoom_out"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ZoomOut,
                                        contentDescription = stringResource(R.string.action_zoom_out),
                                        tint = StudioOnSurface,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("btn_zoom_fit")
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { viewModel.fitToScreen() }
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${(state.zoom * 100f).roundToInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PhotonCyan,
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.zoomBy(1.35f) },
                                    modifier = Modifier.testTag("btn_zoom_in"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ZoomIn,
                                        contentDescription = stringResource(R.string.action_zoom_in),
                                        tint = StudioOnSurface,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom laser accent hairline
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(PhotonCyan.copy(alpha = 0.35f)),
                )
            }
        }
    }
}

@Composable
private fun CadVerticalDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(24.dp)
            .background(StudioBorder),
    )
}

@Composable
private fun CadCommandButton(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    iconTint: Color,
    borderColor: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(7.dp)
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor,
                    maxLines = 1,
                )
            }
        }
    }
}
