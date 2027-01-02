package com.example.ui.panels

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.BoxVectorObject
import com.example.engine.DrawTool
import com.example.engine.ImageOverlayObj
import com.example.engine.PaletteMode
import com.example.engine.PhotonPalette
import com.example.engine.RectExtendMode
import com.example.engine.RectObj
import com.example.engine.VectorGeometry
import com.example.i18n.tr
import com.example.studio.AreaTargetMode
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.CadPanelBrush
import com.example.ui.theme.PhotonAmber
import com.example.ui.theme.PhotonAmberContainer
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonCyanContainer
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.PhotonEmeraldContainer
import com.example.ui.theme.PhotonFuchsia
import com.example.ui.theme.PhotonRose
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
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun InlineSelectionQuickBar(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    if (state.aligningOverlay != null || state.areaTargetMode == AreaTargetMode.ASK_USER) return
    val selList = state.selectedObjects
    if (selList.isEmpty()) return
    val sel = selList.last()
    val showRectExtend = selList.size == 1 && sel is RectObj
    val selIdSet = selList.map { it.id }.toSet()
    val activeJoints = state.endpointJoints.filter { it.objAId in selIdSet || it.objBId in selIdSet }
    val validIds = state.objects.filter { !it.hidden && !it.locked }.map { it.id }.toSet()
    val connectedIds = VectorGeometry.findJointConnectedIds(selIdSet, state.endpointJoints, validIds)
    val allSameGroup = selList.size > 1 && selList.first().groupId != null && selList.all { it.groupId == selList.first().groupId }
    val canGroup = (!allSameGroup && selList.size >= 2) || (selList.size == 1 && sel.groupId == null && connectedIds.size >= 2)
    val canUngroup = selList.any { it.groupId != null } || activeJoints.isNotEmpty() ||
        (selList.size == 1 && sel is com.example.engine.VectorPathObj && sel.subpaths.size > 1)
    val canDisconnectJoint = activeJoints.isNotEmpty()

    val headerTitle = when {
        allSameGroup -> tr("GRUPO")
        selList.size > 1 -> tr("SELECCIÓN")
        else -> tr(sel.displayName).uppercase()
    }
    val headerSubtitle = when {
        allSameGroup -> "#${selList.first().groupId} (${selList.size})"
        selList.size > 1 -> "${selList.size} ${tr("capas")}"
        sel.groupId != null -> "GRP #${sel.groupId}"
        else -> "OBJ #${sel.id}"
    }
    val headerAccent = when {
        allSameGroup -> PhotonFuchsia
        selList.size == 1 && sel is ImageOverlayObj -> PhotonEmerald
        else -> PhotonCyan
    }

    val groupLabel = tr("Agrupar")
    val ungroupLabel = tr("Desagrupar todo")
    val disconnectLabel = tr("Desconectar unión")
    val baseCanvasLabel = tr("Lienzo base")
    val applyLabel = tr("Aplicar")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (showRectExtend) {
            val barShape = RoundedCornerShape(10.dp)
            Surface(
                shape = barShape,
                color = Color.Transparent,
                shadowElevation = 10.dp,
            ) {
                Row(
                    modifier = Modifier
                        .clip(barShape)
                        .background(CadPanelBrush)
                        .border(1.dp, PhotonCyan.copy(alpha = 0.7f), barShape)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = tr("EXTENDER"),
                        style = MaterialTheme.typography.labelSmall,
                        color = PhotonCyan,
                        modifier = Modifier.padding(start = 4.dp, end = 2.dp),
                    )
                    QuickBarDivider()
                    ExtendActionChip(
                        label = stringResource(R.string.action_extend_full_height),
                        icon = Icons.Filled.Height,
                        testTag = "btn_rect_full_height",
                        onClick = { viewModel.extendSelectedOrNewRect(RectExtendMode.FULL_HEIGHT) },
                    )
                    ExtendActionChip(
                        label = stringResource(R.string.action_extend_full_width),
                        icon = Icons.Filled.SwapHoriz,
                        testTag = "btn_rect_full_width",
                        onClick = { viewModel.extendSelectedOrNewRect(RectExtendMode.FULL_WIDTH) },
                    )
                    ExtendActionChip(
                        label = stringResource(R.string.action_extend_both),
                        icon = Icons.Filled.Fullscreen,
                        accent = PhotonEmerald,
                        testTag = "btn_rect_full_both",
                        onClick = { viewModel.extendSelectedOrNewRect(RectExtendMode.BOTH) },
                    )
                }
            }
        }

        val barShape = RoundedCornerShape(10.dp)
        Surface(
            shape = barShape,
            color = Color.Transparent,
            shadowElevation = 12.dp,
        ) {
            Row(
                modifier = Modifier
                    .clip(barShape)
                    .background(CadPanelBrush)
                    .border(1.dp, StudioBorderAccent, barShape)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Column(modifier = Modifier.padding(horizontal = 6.dp)) {
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = headerAccent,
                    )
                    Text(
                        text = headerSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioOnSurfaceSubtle,
                    )
                }
                QuickBarDivider()
                if (state.areaSelection != null && state.areaTargetMode == AreaTargetMode.FLOATING_LAYERS) {
                    QuickBarAction(
                        icon = Icons.Filled.CropSquare,
                        label = baseCanvasLabel,
                        tint = PhotonAmber,
                        testTag = "btn_area_switch_base",
                        onClick = { viewModel.chooseAreaTargetBaseCanvas() },
                    )
                }
                if (canGroup) {
                    QuickBarAction(
                        icon = Icons.Filled.Link,
                        label = groupLabel,
                        tint = PhotonEmerald,
                        testTag = "btn_group_selected",
                        onClick = { viewModel.groupSelectedObjects() },
                    )
                }
                if (canUngroup) {
                    QuickBarAction(
                        icon = Icons.Filled.LinkOff,
                        label = ungroupLabel,
                        tint = PhotonAmber,
                        testTag = "btn_ungroup_selected",
                        onClick = { viewModel.ungroupSelectedObjects() },
                    )
                }
                if (canDisconnectJoint) {
                    QuickBarAction(
                        icon = Icons.Filled.LinkOff,
                        label = disconnectLabel,
                        tint = PhotonFuchsia,
                        testTag = "btn_disconnect_joint",
                        onClick = { viewModel.requestDisconnectJoint() },
                    )
                }
                if (canGroup || canUngroup || canDisconnectJoint) {
                    QuickBarDivider()
                }
                QuickBarAction(
                    icon = Icons.Filled.ContentCopy,
                    label = stringResource(R.string.action_copy),
                    tint = StudioOnSurface,
                    testTag = "btn_duplicate_selected",
                    onClick = { viewModel.duplicateSelectedObject() },
                )
                QuickBarAction(
                    icon = Icons.AutoMirrored.Filled.RotateRight,
                    label = stringResource(R.string.action_rotate_90),
                    tint = PhotonCyan,
                    testTag = "btn_rotate_selected",
                    onClick = { viewModel.rotateSelectedObject(90f) },
                )
                QuickBarAction(
                    icon = Icons.Filled.Flip,
                    label = stringResource(R.string.action_flip_horizontal),
                    tint = PhotonEmerald,
                    testTag = "btn_flip_h_selected",
                    onClick = { viewModel.flipSelectedHorizontal() },
                )
                QuickBarAction(
                    icon = Icons.Filled.Flip,
                    label = stringResource(R.string.action_flip_vertical),
                    tint = PhotonEmerald,
                    iconRotation = 90f,
                    testTag = "btn_flip_v_selected",
                    onClick = { viewModel.flipSelectedVertical() },
                )
                QuickBarDivider()
                if (selList.size == 1 && sel is BoxVectorObject) {
                    QuickBarAction(
                        icon = Icons.Filled.AspectRatio,
                        label = stringResource(R.string.action_dimensions),
                        tint = PhotonCyan,
                        testTag = "btn_resize_selected",
                        onClick = { viewModel.setShowResizeSelectedDialog(true) },
                    )
                }
                QuickBarAction(
                    icon = Icons.Filled.Check,
                    label = applyLabel,
                    tint = PhotonEmerald,
                    testTag = "btn_bake_selected_overlay",
                    onClick = { viewModel.bakeSelectedObjectsToBase() },
                )
                if (selList.size == 1 && sel is ImageOverlayObj) {
                    QuickBarAction(
                        icon = Icons.Filled.AutoFixHigh,
                        label = tr("Vectorizar"),
                        tint = PhotonCyan,
                        testTag = "btn_vectorize_selected_overlay",
                        onClick = { viewModel.startVectorizeOverlay(sel.id) },
                    )
                    QuickBarAction(
                        icon = Icons.Filled.MyLocation,
                        label = stringResource(R.string.action_align_overlay),
                        tint = PhotonCyan,
                        testTag = "btn_align_selected_overlay",
                        onClick = { viewModel.startAlignOverlay(sel.id) },
                    )
                    QuickBarAction(
                        icon = Icons.Filled.Palette,
                        label = tr("Colores"),
                        tint = PhotonFuchsia,
                        testTag = "btn_edit_overlay_colors",
                        onClick = { viewModel.openEditExistingOverlay(sel.id) },
                    )
                    QuickBarAction(
                        icon = Icons.Filled.GridView,
                        label = tr("Pattern"),
                        tint = PhotonEmerald,
                        testTag = "btn_overlay_to_pattern",
                        onClick = { viewModel.requestSaveOverlayToPattern(sel.id) },
                    )
                }
                QuickBarAction(
                    icon = Icons.AutoMirrored.Filled.CompareArrows,
                    label = stringResource(R.string.action_mirror_obj),
                    tint = PhotonFuchsia,
                    testTag = "btn_mirror_selected",
                    onClick = { viewModel.mirrorSelectedObject() },
                )
                QuickBarDivider()
                QuickBarAction(
                    icon = Icons.Filled.Lock,
                    label = stringResource(R.string.action_lock),
                    tint = PhotonAmber,
                    testTag = "btn_lock_selected",
                    onClick = { viewModel.lockSelectedObject() },
                )
                QuickBarAction(
                    icon = Icons.Filled.ArrowUpward,
                    label = stringResource(R.string.action_front_short),
                    tint = StudioOnSurfaceMuted,
                    testTag = "btn_front_selected",
                    onClick = { viewModel.bringSelectedToFront() },
                )
                QuickBarAction(
                    icon = Icons.Filled.ArrowDownward,
                    label = stringResource(R.string.action_back_short),
                    tint = StudioOnSurfaceMuted,
                    testTag = "btn_back_selected",
                    onClick = { viewModel.sendSelectedToBack() },
                )
                QuickBarAction(
                    icon = Icons.Filled.Delete,
                    label = stringResource(R.string.action_delete),
                    tint = PhotonRose,
                    testTag = "btn_delete_selected",
                    onClick = { viewModel.deleteSelectedObject() },
                )
            }
        }
    }
}

@Composable
fun BoxScope.SelectionQuickBar(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    if (state.aligningOverlay != null) return
    val sel = state.selectedObject
    val showRectExtend = sel is RectObj || state.tool == DrawTool.RECT

    Column(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // 1. Dedicated Rectangle Extend Bar ("A todo lo alto" / "A todo lo ancho" / "Ambos")
        AnimatedVisibility(
            visible = showRectExtend,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        ) {
            val barShape = RoundedCornerShape(10.dp)
            Surface(
                shape = barShape,
                color = Color.Transparent,
                shadowElevation = 12.dp,
            ) {
                Row(
                    modifier = Modifier
                        .clip(barShape)
                        .background(CadPanelBrush)
                        .border(1.dp, PhotonCyan.copy(alpha = 0.7f), barShape)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = tr("EXTENDER"),
                        style = MaterialTheme.typography.labelSmall,
                        color = PhotonCyan,
                        modifier = Modifier.padding(start = 4.dp, end = 2.dp),
                    )
                    QuickBarDivider()
                    ExtendActionChip(
                        label = stringResource(R.string.action_extend_full_height),
                        icon = Icons.Filled.Height,
                        testTag = "btn_rect_full_height",
                        onClick = { viewModel.extendSelectedOrNewRect(RectExtendMode.FULL_HEIGHT) },
                    )
                    ExtendActionChip(
                        label = stringResource(R.string.action_extend_full_width),
                        icon = Icons.Filled.SwapHoriz,
                        testTag = "btn_rect_full_width",
                        onClick = { viewModel.extendSelectedOrNewRect(RectExtendMode.FULL_WIDTH) },
                    )
                    ExtendActionChip(
                        label = stringResource(R.string.action_extend_both),
                        icon = Icons.Filled.Fullscreen,
                        accent = PhotonEmerald,
                        testTag = "btn_rect_full_both",
                        onClick = { viewModel.extendSelectedOrNewRect(RectExtendMode.BOTH) },
                    )
                }
            }
        }

        // 2. Selected Object Transform & Actions Bar
        AnimatedVisibility(
            visible = sel != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        ) {
            if (sel != null) {
                val barShape = RoundedCornerShape(10.dp)
                Surface(
                    shape = barShape,
                    color = Color.Transparent,
                    shadowElevation = 14.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .clip(barShape)
                            .background(CadPanelBrush)
                            .border(1.dp, StudioBorderAccent, barShape)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp),
                        ) {
                            Text(
                                text = tr(sel.displayName).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sel is ImageOverlayObj) PhotonEmerald else PhotonCyan,
                            )
                            Text(
                                text = "OBJ #${sel.id}",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioOnSurfaceSubtle,
                            )
                        }
                        QuickBarDivider()
                        QuickBarAction(
                            icon = Icons.Filled.ContentCopy,
                            label = stringResource(R.string.action_copy),
                            tint = StudioOnSurface,
                            testTag = "btn_duplicate_selected",
                            onClick = { viewModel.duplicateSelectedObject() },
                        )
                        QuickBarAction(
                            icon = Icons.AutoMirrored.Filled.RotateRight,
                            label = stringResource(R.string.action_rotate_90),
                            tint = PhotonCyan,
                            testTag = "btn_rotate_selected",
                            onClick = { viewModel.rotateSelectedObject(90f) },
                        )
                        QuickBarAction(
                            icon = Icons.Filled.Flip,
                            label = stringResource(R.string.action_flip_horizontal),
                            tint = PhotonEmerald,
                            testTag = "btn_flip_h_selected",
                            onClick = { viewModel.flipSelectedHorizontal() },
                        )
                        QuickBarAction(
                            icon = Icons.Filled.Flip,
                            label = stringResource(R.string.action_flip_vertical),
                            tint = PhotonEmerald,
                            iconRotation = 90f,
                            testTag = "btn_flip_v_selected",
                            onClick = { viewModel.flipSelectedVertical() },
                        )
                        QuickBarDivider()
                        if (sel is BoxVectorObject) {
                            QuickBarAction(
                                icon = Icons.Filled.AspectRatio,
                                label = stringResource(R.string.action_dimensions),
                                tint = PhotonCyan,
                                testTag = "btn_resize_selected",
                                onClick = { viewModel.setShowResizeSelectedDialog(true) },
                            )
                        }
                        if (sel is ImageOverlayObj) {
                            QuickBarAction(
                                icon = Icons.Filled.AutoFixHigh,
                                label = tr("Vectorizar"),
                                tint = PhotonCyan,
                                testTag = "btn_vectorize_selected_overlay",
                                onClick = { viewModel.startVectorizeOverlay(sel.id) },
                            )
                            QuickBarAction(
                                icon = Icons.Filled.MyLocation,
                                label = stringResource(R.string.action_align_overlay),
                                tint = PhotonCyan,
                                testTag = "btn_align_selected_overlay",
                                onClick = { viewModel.startAlignOverlay(sel.id) },
                            )
                            QuickBarAction(
                                icon = Icons.Filled.Palette,
                                label = tr("Colores"),
                                tint = PhotonFuchsia,
                                testTag = "btn_edit_overlay_colors",
                                onClick = { viewModel.openEditExistingOverlay(sel.id) },
                            )
                            QuickBarAction(
                                icon = Icons.Filled.GridView,
                                label = tr("Pattern"),
                                tint = PhotonEmerald,
                                testTag = "btn_overlay_to_pattern",
                                onClick = { viewModel.requestSaveOverlayToPattern(sel.id) },
                            )
                        }
                        QuickBarAction(
                            icon = Icons.AutoMirrored.Filled.CompareArrows,
                            label = stringResource(R.string.action_mirror_obj),
                            tint = PhotonFuchsia,
                            testTag = "btn_mirror_selected",
                            onClick = { viewModel.mirrorSelectedObject() },
                        )
                        QuickBarDivider()
                        QuickBarAction(
                            icon = Icons.Filled.Lock,
                            label = stringResource(R.string.action_lock),
                            tint = PhotonAmber,
                            testTag = "btn_lock_selected",
                            onClick = { viewModel.lockSelectedObject() },
                        )
                        QuickBarAction(
                            icon = Icons.Filled.ArrowUpward,
                            label = stringResource(R.string.action_front_short),
                            tint = StudioOnSurfaceMuted,
                            testTag = "btn_front_selected",
                            onClick = { viewModel.bringSelectedToFront() },
                        )
                        QuickBarAction(
                            icon = Icons.Filled.ArrowDownward,
                            label = stringResource(R.string.action_back_short),
                            tint = StudioOnSurfaceMuted,
                            testTag = "btn_back_selected",
                            onClick = { viewModel.sendSelectedToBack() },
                        )
                        QuickBarAction(
                            icon = Icons.Filled.Delete,
                            label = stringResource(R.string.action_delete),
                            tint = PhotonRose,
                            testTag = "btn_delete_selected",
                            onClick = { viewModel.deleteSelectedObject() },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickBarDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(24.dp)
            .background(StudioBorder),
    )
}

@Composable
private fun ExtendActionChip(
    label: String,
    icon: ImageVector,
    testTag: String,
    accent: Color = PhotonCyan,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(7.dp)
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (accent == PhotonEmerald) PhotonEmeraldContainer else PhotonCyanContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.85f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = StudioOnSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun QuickBarAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    testTag: String,
    iconRotation: Float = 0f,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier
                .size(18.dp)
                .rotate(iconRotation),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = StudioOnSurfaceMuted,
            maxLines = 1,
        )
    }
}

@Composable
fun BoxScope.BottomHudPill(
    state: StudioUiState,
) {
    val isAligning = state.aligningOverlay != null
    val hasSel = state.selectedObject != null
    val hasRectExtend = state.selectedObject is RectObj || state.tool == DrawTool.RECT
    val targetBottomPad = when {
        isAligning -> 216.dp
        hasSel && hasRectExtend -> 136.dp
        hasSel -> 80.dp
        hasRectExtend -> 70.dp
        else -> 12.dp
    }
    val bottomPad by animateDpAsState(targetValue = targetBottomPad, label = "hud_bottom_pad")
    val hudShape = RoundedCornerShape(8.dp)

    Surface(
        modifier = Modifier
            .align(Alignment.BottomStart)
            .navigationBarsPadding()
            .padding(start = 12.dp, bottom = bottomPad),
        shape = hudShape,
        color = Color.Transparent,
        shadowElevation = 8.dp,
    ) {
        Row(
            modifier = Modifier
                .clip(hudShape)
                .background(CadPanelBrush)
                .border(1.dp, StudioBorder, hudShape)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(PhotonEmerald),
            )
            Text(
                text = "${state.canvasWidth}×${state.canvasHeight}",
                style = MaterialTheme.typography.labelMedium,
                color = StudioOnSurface,
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(12.dp)
                    .background(StudioBorder),
            )
            Text(
                text = "${(state.zoom * 100f).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = PhotonCyan,
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(12.dp)
                    .background(StudioBorder),
            )
            Text(
                text = "X:${state.pointerX}  Y:${state.pointerY}",
                style = MaterialTheme.typography.labelMedium,
                color = StudioOnSurfaceMuted,
            )
            val agLabel = tr("ag")
            val pasLabel = tr("pas")
            val persistentMeasure = state.persistentNeedlesCourses?.let { (ag, pas) ->
                val base = "↔$ag $agLabel × ↕$pas $pasLabel"
                val extra = state.persistentLineExtra
                if (extra != null) "$base · $extra" else base
            }
            val measure = persistentMeasure ?: state.measureText
            if (measure != null) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(12.dp)
                        .background(StudioBorder),
                )
                Text(
                    text = measure,
                    style = MaterialTheme.typography.labelMedium,
                    color = PhotonEmerald,
                )
            }
        }
    }
}

@Composable
fun BoxScope.StudioToastOverlay(
    message: String?,
    topDrawerOpen: Boolean = false,
) {
    val topOffset by animateDpAsState(
        targetValue = if (topDrawerOpen) 156.dp else 88.dp,
        label = "toast_top_offset",
    )
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn() + slideInVertically(initialOffsetY = { -it / 2 }),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { -it / 2 }),
        modifier = Modifier
            .align(Alignment.TopStart)
            .statusBarsPadding()
            .padding(top = topOffset, start = 12.dp, end = 64.dp),
    ) {
        if (message != null) {
            val toastShape = RoundedCornerShape(8.dp)
            Surface(
                modifier = Modifier.widthIn(max = 330.dp),
                shape = toastShape,
                color = Color.Transparent,
                shadowElevation = 14.dp,
            ) {
                Row(
                    modifier = Modifier
                        .height(IntrinsicSize.Min)
                        .clip(toastShape)
                        .background(StudioSurfaceElevated.copy(alpha = 0.97f))
                        .border(1.dp, StudioBorderAccent, toastShape),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.5.dp)
                            .fillMaxHeight()
                            .background(PhotonCyan),
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = StudioOnSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun BoxScope.BusyOverlay(isBusy: Boolean) {
    AnimatedVisibility(
        visible = isBusy,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.Center),
    ) {
        val shape = RoundedCornerShape(10.dp)
        Surface(
            shape = shape,
            color = StudioSurfaceElevated.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, StudioBorderAccent),
            shadowElevation = 16.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator(
                    color = PhotonCyan,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(R.string.toast_generating_bmp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioOnSurface,
                )
            }
        }
    }
}

/**
 * Modal rediseñado de Color y Protección:
 * Muestra el índice del color (oculto en la barra y el abanico para estética limpia),
 * selector segmentado de paleta (TOP2 / EVO), tarjeta de Protección y tarjeta de Acciones.
 */
@Composable
fun ColorProtectionOptionsDialog(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    val idx = state.colorOptionsTargetIdx ?: return
    val color = PhotonPalette.colorForIndex(idx)
    val isProtected = idx in state.protectedColors
    val isTop2 = state.paletteMode == PaletteMode.TOP2

    AlertDialog(
        onDismissRequest = { viewModel.dismissColorOptions() },
        containerColor = StudioSurfaceElevated,
        shape = RoundedCornerShape(18.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(color.composeColor)
                        .border(1.5.dp, StudioOnSurface.copy(alpha = 0.28f), RoundedCornerShape(12.dp)),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = tr(color.name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = StudioOnSurface,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = StudioSurfaceVariant,
                            border = BorderStroke(1.dp, StudioBorder),
                        ) {
                            Text(
                                text = "IDX #${color.idx}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = StudioOnSurface,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isProtected) PhotonAmberContainer else PhotonEmeraldContainer,
                            border = BorderStroke(1.dp, if (isProtected) PhotonAmber else PhotonEmerald),
                        ) {
                            Text(
                                text = if (isProtected) tr("PROTEGIDO") else tr("EDITABLE"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isProtected) PhotonAmber else PhotonEmerald,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Selector segmentado de paleta (TOP2 · 21 | EVO · 57)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StudioSurfaceVariant,
                    border = BorderStroke(1.dp, StudioBorderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Button(
                            onClick = { viewModel.setPaletteMode(PaletteMode.TOP2) },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isTop2) PhotonCyan else Color.Transparent,
                                contentColor = if (isTop2) StudioOnPrimary else StudioOnSurfaceMuted,
                            ),
                            elevation = null,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_palette_top2"),
                        ) {
                            Text("TOP2 · ${PhotonPalette.TOP2_COLORS.size}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { viewModel.setPaletteMode(PaletteMode.EVO) },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!isTop2) PhotonFuchsia else Color.Transparent,
                                contentColor = if (!isTop2) StudioOnPrimary else StudioOnSurfaceMuted,
                            ),
                            elevation = null,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_palette_evo"),
                        ) {
                            Text("EVO · ${PhotonPalette.ALL_COLORS.size}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Tarjeta de Protección
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StudioSurfaceVariant,
                    border = BorderStroke(1.dp, StudioBorderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Text(
                            text = tr("PROTECCIÓN"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = PhotonAmber,
                        )
                        Text(
                            text = tr("Un color protegido no lo tocan el contorno, el relleno ni las limpiezas (Refinar Bordes, Perfección). Quita la protección para volver a editarlo."),
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioOnSurfaceMuted,
                        )
                        Button(
                            onClick = { viewModel.toggleProtectColor(idx) },
                            shape = RoundedCornerShape(9.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isProtected) StudioSurfaceElevated else PhotonAmber,
                                contentColor = if (isProtected) StudioOnSurface else StudioOnPrimary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_toggle_protect_color"),
                        ) {
                            Icon(
                                imageVector = if (isProtected) Icons.Filled.LockOpen else Icons.Filled.Shield,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isProtected) tr("Quitar protección") else tr("Proteger este color"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.protectAllActiveColors() },
                                shape = RoundedCornerShape(9.dp),
                                border = BorderStroke(1.dp, PhotonAmber.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_dialog_protect_all_active"),
                            ) {
                                Text(
                                    text = tr("Todos los activos"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioOnSurface,
                                    maxLines = 1,
                                )
                            }
                            OutlinedButton(
                                onClick = { viewModel.protectAllExcept(idx) },
                                shape = RoundedCornerShape(9.dp),
                                border = BorderStroke(1.dp, PhotonCyan.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_protect_all_except"),
                            ) {
                                Text(
                                    text = tr("Solo este libre"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PhotonCyan,
                                    maxLines = 1,
                                )
                            }
                        }
                        if (state.protectedColors.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { viewModel.clearProtectedColors() },
                                shape = RoundedCornerShape(9.dp),
                                border = BorderStroke(1.dp, PhotonRose.copy(alpha = 0.8f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = tr("Desproteger todos (${state.protectedColors.size})"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PhotonRose,
                                )
                            }
                        }
                    }
                }

                // Tarjeta de Acciones del color
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StudioSurfaceVariant,
                    border = BorderStroke(1.dp, StudioBorderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Text(
                            text = tr("ACCIONES"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = PhotonCyan,
                        )
                        Button(
                            onClick = { viewModel.openContourDialog(idx) },
                            shape = RoundedCornerShape(9.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PhotonEmerald,
                                contentColor = StudioOnPrimary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_open_contour"),
                        ) {
                            Icon(Icons.Filled.CropSquare, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("Contorno de este color…"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = { viewModel.setSecondaryColor(idx) },
                            shape = RoundedCornerShape(9.dp),
                            border = BorderStroke(1.dp, PhotonFuchsia.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_set_secondary_color"),
                        ) {
                            Icon(Icons.Filled.Palette, contentDescription = null, tint = PhotonFuchsia, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("Usar como Color 2 (secundario)"), style = MaterialTheme.typography.labelSmall, color = StudioOnSurface)
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.toggleLockObjectsByColor(idx)
                                viewModel.dismissColorOptions()
                            },
                            shape = RoundedCornerShape(9.dp),
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = PhotonAmber, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("Bloquear / desbloquear capas de este color"), style = MaterialTheme.typography.labelSmall, color = StudioOnSurface)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { viewModel.dismissColorOptions() }) {
                Text(tr("Cerrar"), color = PhotonCyan, fontWeight = FontWeight.Bold)
            }
        },
    )
}

@Composable
fun ResizeObjectDialog(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    if (!state.showResizeSelectedDialog) return
    val box = state.selectedObject as? BoxVectorObject ?: return

    var wText by remember(box.id) { mutableStateOf(abs(box.w).roundToInt().toString()) }
    var hText by remember(box.id) { mutableStateOf(abs(box.h).roundToInt().toString()) }

    AlertDialog(
        onDismissRequest = { viewModel.setShowResizeSelectedDialog(false) },
        containerColor = StudioSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        title = {
            Text(
                text = "${tr("Dimensiones")} (${tr(box.displayName)} #${box.id})",
                style = MaterialTheme.typography.titleLarge,
                color = StudioOnSurface,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = wText,
                        onValueChange = { wText = it.filter(Char::isDigit).take(4) },
                        label = { Text(tr("Ancho (agujas)")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = hText,
                        onValueChange = { hText = it.filter(Char::isDigit).take(4) },
                        label = { Text(tr("Alto (pasadas)")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
                if (box is RectObj) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ExtendActionChip(
                            label = stringResource(R.string.action_extend_full_height),
                            icon = Icons.Filled.Height,
                            testTag = "btn_dialog_rect_full_height",
                            onClick = { viewModel.extendSelectedOrNewRect(RectExtendMode.FULL_HEIGHT) },
                        )
                        ExtendActionChip(
                            label = stringResource(R.string.action_extend_full_width),
                            icon = Icons.Filled.SwapHoriz,
                            testTag = "btn_dialog_rect_full_width",
                            onClick = { viewModel.extendSelectedOrNewRect(RectExtendMode.FULL_WIDTH) },
                        )
                        ExtendActionChip(
                            label = stringResource(R.string.action_extend_both),
                            icon = Icons.Filled.Fullscreen,
                            accent = PhotonEmerald,
                            testTag = "btn_dialog_rect_full_both",
                            onClick = { viewModel.extendSelectedOrNewRect(RectExtendMode.BOTH) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val nw = (wText.toIntOrNull() ?: abs(box.w).roundToInt()).coerceIn(2, 4096)
                    val nh = (hText.toIntOrNull() ?: abs(box.h).roundToInt()).coerceIn(2, 8000)
                    viewModel.resizeSelectedObject(nw, nh)
                },
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PhotonCyan, contentColor = StudioOnPrimary),
            ) {
                Text(tr("Aplicar"))
            }
        },
        dismissButton = {
            TextButton(onClick = { viewModel.setShowResizeSelectedDialog(false) }) {
                Text(tr("Cancelar"), color = StudioOnSurfaceMuted)
            }
        },
    )
}

/**
 * Triggered by holding an imported ImageOverlayObj for 2 seconds (or tapping the quick-bar button).
 * Automatically matches an existing PatternContainer or creates a new custom container for its size!
 */
@Composable
fun SaveOverlayToPatternDialog(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    val overlay = state.saveOverlayCandidate ?: return
    val defaultW = abs(overlay.w).roundToInt().coerceIn(1, com.example.engine.PatternLimits.MAX_WIDTH)
    val defaultH = abs(overlay.h).roundToInt().coerceIn(1, com.example.engine.PatternLimits.MAX_HEIGHT)

    var nameText by remember(overlay.id) { mutableStateOf(overlay.name) }
    var wText by remember(overlay.id) { mutableStateOf(defaultW.toString()) }
    var hText by remember(overlay.id) { mutableStateOf(defaultH.toString()) }

    val parsedW = (wText.toIntOrNull() ?: defaultW).coerceIn(1, com.example.engine.PatternLimits.MAX_WIDTH)
    val parsedH = (hText.toIntOrNull() ?: defaultH).coerceIn(1, com.example.engine.PatternLimits.MAX_HEIGHT)
    val matchingContainer = state.containers.firstOrNull { it.width == parsedW && it.height == parsedH }
    val isHuge = parsedW.toLong() * parsedH.toLong() > com.example.engine.PatternLimits.BINARY_STORAGE_THRESHOLD

    AlertDialog(
        onDismissRequest = { viewModel.dismissSaveOverlayToPattern() },
        containerColor = StudioSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        title = {
            Text(
                text = tr("Guardar imagen en Patterns"),
                style = MaterialTheme.typography.titleLarge,
                color = StudioOnSurface,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = nameText,
                    onValueChange = { nameText = it },
                    label = { Text(tr("Nombre del pattern")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = wText,
                        onValueChange = { wText = it.filter(Char::isDigit).take(5) },
                        label = { Text(tr("Ancho (ag)")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = hText,
                        onValueChange = { hText = it.filter(Char::isDigit).take(5) },
                        label = { Text(tr("Alto (pas)")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (matchingContainer != null) PhotonCyanContainer else PhotonEmeraldContainer,
                    border = BorderStroke(
                        1.dp,
                        if (matchingContainer != null) PhotonCyan else PhotonEmerald,
                    ),
                ) {
                    Text(
                        text = buildString {
                            append(
                                if (matchingContainer != null) {
                                    "${tr("Se guardará en el contenedor existente")}: ${matchingContainer.name}"
                                } else {
                                    "${tr("Se creará un contenedor nuevo")}: ${parsedW}×${parsedH}"
                                }
                            )
                            if (isHuge) append("\n${tr("Almacenamiento GZIP optimizado (sin límite 128×128 ni 1:1)")}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (matchingContainer != null) PhotonCyan else PhotonEmerald,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    viewModel.confirmSaveOverlayToPattern(overlay.id, nameText, parsedW, parsedH)
                },
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PhotonEmerald, contentColor = StudioOnPrimary),
                modifier = Modifier.testTag("btn_confirm_save_overlay_pattern"),
            ) {
                Text(tr("Guardar en Patterns"))
            }
        },
        dismissButton = {
            TextButton(onClick = { viewModel.dismissSaveOverlayToPattern() }) {
                Text(tr("Cancelar"), color = StudioOnSurfaceMuted)
            }
        },
    )
}

/**
 * Captura el área seleccionada confirmada directamente como Pattern reutilizable:
 * sin límite de 128×128 y sin forzar proporción 1:1 (preparado para diseños enormes como 1440×6000).
 */
@Composable
fun CaptureAreaToPatternDialog(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    if (!state.showCaptureAreaPatternDialog) return
    val area = state.areaSelection ?: return
    val origW = area.width.coerceIn(1, com.example.engine.PatternLimits.MAX_WIDTH)
    val origH = area.height.coerceIn(1, com.example.engine.PatternLimits.MAX_HEIGHT)

    var nameText by remember(area.x, area.y, origW, origH) { mutableStateOf("Área ${origW}×${origH}") }
    var wText by remember(area.x, area.y, origW, origH) { mutableStateOf(origW.toString()) }
    var hText by remember(area.x, area.y, origW, origH) { mutableStateOf(origH.toString()) }

    val parsedW = (wText.toIntOrNull() ?: origW).coerceIn(1, com.example.engine.PatternLimits.MAX_WIDTH)
    val parsedH = (hText.toIntOrNull() ?: origH).coerceIn(1, com.example.engine.PatternLimits.MAX_HEIGHT)
    val totalPx = parsedW.toLong() * parsedH.toLong()
    val isHuge = totalPx > com.example.engine.PatternLimits.BINARY_STORAGE_THRESHOLD
    val matchingContainer = state.containers.firstOrNull { it.width == parsedW && it.height == parsedH }

    AlertDialog(
        onDismissRequest = { viewModel.dismissCaptureAreaToPattern() },
        containerColor = StudioSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        title = {
            Text(
                text = tr("Capturar Pattern del área"),
                style = MaterialTheme.typography.titleLarge,
                color = StudioOnSurface,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = nameText,
                    onValueChange = { nameText = it },
                    label = { Text(tr("Nombre del pattern")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = wText,
                        onValueChange = { wText = it.filter(Char::isDigit).take(5) },
                        label = { Text("${tr("Ancho")} (ag)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = hText,
                        onValueChange = { hText = it.filter(Char::isDigit).take(5) },
                        label = { Text("${tr("Alto")} (pas)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
                TextButton(
                    onClick = {
                        wText = origW.toString()
                        hText = origH.toString()
                    },
                ) {
                    Text("${tr("Usar medida exacta del área")}: ${origW}×${origH} px", color = PhotonCyan)
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (matchingContainer != null) PhotonCyanContainer else PhotonEmeraldContainer,
                    border = BorderStroke(1.dp, if (matchingContainer != null) PhotonCyan else PhotonEmerald),
                ) {
                    Text(
                        text = buildString {
                            append(
                                if (matchingContainer != null) "${tr("Contenedor")}: ${matchingContainer.name}"
                                else "${tr("Nuevo contenedor libre")}: ${parsedW}×${parsedH}"
                            )
                            append(" · ${String.format("%,d", totalPx)} px")
                            if (isHuge) append("\n${tr("Se guardará comprimido con GZIP para máximo rendimiento.")}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (matchingContainer != null) PhotonCyan else PhotonEmerald,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { viewModel.confirmCaptureAreaToPattern(nameText, parsedW, parsedH) },
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PhotonEmerald, contentColor = StudioOnPrimary),
                modifier = Modifier.testTag("btn_confirm_capture_area_pattern"),
            ) {
                Text(tr("Capturar Pattern"))
            }
        },
        dismissButton = {
            TextButton(onClick = { viewModel.dismissCaptureAreaToPattern() }) {
                Text(tr("Cancelar"), color = StudioOnSurfaceMuted)
            }
        },
    )
}

@Composable
fun NewCanvasDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onCreate: (width: Int, height: Int) -> Unit,
) {
    if (!visible) return

    var widthText by remember { mutableStateOf("1440") }
    var heightText by remember { mutableStateOf("4360") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        title = {
            Text(
                text = stringResource(R.string.dialog_new_title),
                style = MaterialTheme.typography.titleLarge,
                color = StudioOnSurface,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = widthText,
                        onValueChange = { widthText = it.filter(Char::isDigit).take(4) },
                        label = { Text(stringResource(R.string.label_width_needles)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_new_width"),
                        textStyle = MaterialTheme.typography.labelMedium,
                    )
                    OutlinedTextField(
                        value = heightText,
                        onValueChange = { heightText = it.filter(Char::isDigit).take(4) },
                        label = { Text(stringResource(R.string.label_height_courses)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_new_height"),
                        textStyle = MaterialTheme.typography.labelMedium,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedButton(
                        onClick = { widthText = "1440"; heightText = "4360" },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, StudioBorder),
                    ) {
                        Text("1440×4360", style = MaterialTheme.typography.labelSmall, color = PhotonCyan)
                    }
                    OutlinedButton(
                        onClick = { widthText = "1440"; heightText = "6000" },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, StudioBorder),
                    ) {
                        Text("1440×6000", style = MaterialTheme.typography.labelSmall, color = PhotonCyan)
                    }
                }

                Text(
                    text = com.example.i18n.tr("Calcetín / Jacquard (Agujas × Pasadas)"),
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioOnSurfaceMuted,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedButton(
                        onClick = { widthText = "144"; heightText = "200" },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, StudioBorder),
                    ) {
                        Text("144×200", style = MaterialTheme.typography.labelSmall, color = PhotonEmerald)
                    }
                    OutlinedButton(
                        onClick = { widthText = "168"; heightText = "220" },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, StudioBorder),
                    ) {
                        Text("168×220", style = MaterialTheme.typography.labelSmall, color = PhotonEmerald)
                    }
                    OutlinedButton(
                        onClick = { widthText = "200"; heightText = "260" },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, StudioBorder),
                    ) {
                        Text("200×260", style = MaterialTheme.typography.labelSmall, color = PhotonEmerald)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val w = (widthText.toIntOrNull() ?: 1440).coerceIn(16, 4096)
                    val h = (heightText.toIntOrNull() ?: 4360).coerceIn(16, 8000)
                    onCreate(w, h)
                },
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PhotonCyan,
                    contentColor = StudioOnPrimary,
                ),
                modifier = Modifier.testTag("btn_confirm_new_canvas"),
            ) {
                Text(stringResource(R.string.action_create_canvas))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = StudioOnSurfaceMuted)
            }
        },
    )
}

@Composable
fun DisconnectJointPickerDialog(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    val candidates = state.disconnectJointCandidates ?: return
    val objMap = state.objects.associateBy { it.id }
    val titleText = tr("Seleccionar unión a desconectar")
    val disconnectText = tr("Desconectar")
    val cancelText = tr("Cancelar")

    AlertDialog(
        onDismissRequest = { viewModel.dismissDisconnectJointPicker() },
        containerColor = StudioSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        title = {
            Text(
                text = titleText,
                style = MaterialTheme.typography.titleMedium,
                color = StudioOnSurface,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (joint in candidates) {
                    val objA = objMap[joint.objAId]
                    val objB = objMap[joint.objBId]
                    val ep = objA?.let { VectorGeometry.getEndpointCoords(it, joint.handleA) }
                        ?: objB?.let { VectorGeometry.getEndpointCoords(it, joint.handleB) }
                    val labelA = objA?.let { "${tr(it.displayName)} #${it.id}" } ?: "#${joint.objAId}"
                    val labelB = objB?.let { "${tr(it.displayName)} #${it.id}" } ?: "#${joint.objBId}"
                    val coords = ep?.let { "(${it.x.roundToInt()}, ${it.y.roundToInt()})" } ?: ""
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = StudioSurfaceVariant,
                        border = BorderStroke(1.dp, StudioBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$labelA ↔ $labelB",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = StudioOnSurface,
                                )
                                if (coords.isNotEmpty()) {
                                    Text(
                                        text = coords,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StudioOnSurfaceMuted,
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { viewModel.disconnectSingleJoint(joint.id) },
                                border = BorderStroke(1.dp, PhotonRose),
                                shape = RoundedCornerShape(7.dp),
                                modifier = Modifier.testTag("btn_disconnect_joint_${joint.id}"),
                            ) {
                                Text(disconnectText, color = PhotonRose, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = { viewModel.dismissDisconnectJointPicker() }) {
                Text(cancelText, color = StudioOnSurfaceMuted)
            }
        },
    )
}

@Composable
fun EdgeCleanupSourcePickerDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onPickImage: () -> Unit,
    onUseCurrentCanvas: () -> Unit,
) {
    if (!visible) return
    val titleText = tr("Refinar Bordes · Contornos Limpios")
    val pickText = tr("Abrir BMP / Imagen para limpiar…")
    val currentText = tr("Refinar lienzo actual")
    val cancelText = tr("Cancelar")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        title = {
            Text(
                text = titleText,
                style = MaterialTheme.typography.titleMedium,
                color = StudioOnSurface,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onPickImage,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PhotonEmerald,
                        contentColor = StudioOnPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_cleanup_pick_image"),
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(pickText)
                }
                Button(
                    onClick = onUseCurrentCanvas,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PhotonCyanContainer,
                        contentColor = StudioOnSurface,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_cleanup_current_canvas"),
                ) {
                    Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(currentText)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(cancelText, color = StudioOnSurfaceMuted)
            }
        },
    )
}
