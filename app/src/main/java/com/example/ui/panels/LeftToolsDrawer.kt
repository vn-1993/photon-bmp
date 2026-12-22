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
import androidx.compose.material.icons.filled.BorderOuter
import androidx.compose.material.icons.filled.ChangeHistory
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.DrawTool
import com.example.engine.PhotonPalette
import com.example.engine.VectorObject
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.CadPanelBrush
import com.example.ui.theme.CadTabBrush
import com.example.ui.theme.PhotonAmber
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonCyanContainer
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.PhotonFuchsia
import com.example.ui.theme.PhotonGold
import com.example.ui.theme.PhotonLime
import com.example.ui.theme.PhotonMagenta
import com.example.ui.theme.PhotonMint
import com.example.ui.theme.PhotonOrange
import com.example.ui.theme.PhotonPink
import com.example.ui.theme.PhotonRose
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderAccent
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceMuted
import com.example.ui.theme.StudioOnSurfaceSubtle
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceVariant
import kotlin.math.roundToInt

private data class ToolDescriptor(
    val tool: DrawTool,
    val label: String,
    val icon: ImageVector,
    val tint: Color,
)

private val TOOL_ITEMS = listOf(
    ToolDescriptor(DrawTool.SELECT, "Seleccionar", Icons.Filled.NearMe, PhotonCyan),
    ToolDescriptor(DrawTool.AREA_SELECT, "Sel. Área", Icons.Filled.SelectAll, PhotonEmerald),
    ToolDescriptor(DrawTool.PAN, "Mover Vista", Icons.Filled.PanTool, PhotonAmber),
    ToolDescriptor(DrawTool.LINE, "Línea V6", Icons.Filled.HorizontalRule, PhotonEmerald),
    ToolDescriptor(DrawTool.CURVE, "Curva Bézier", Icons.Filled.Gesture, PhotonFuchsia),
    ToolDescriptor(DrawTool.RECT, "Rectángulo", Icons.Filled.CropSquare, PhotonCyan),
    ToolDescriptor(DrawTool.ELLIPSE, "Elipse", Icons.Filled.RadioButtonUnchecked, PhotonMagenta),
    ToolDescriptor(DrawTool.TRIANGLE, "Triángulo", Icons.Filled.ChangeHistory, PhotonRose),
    ToolDescriptor(DrawTool.FREEHAND, "Trazo Libre", Icons.Filled.Draw, PhotonGold),
    ToolDescriptor(DrawTool.FILL, "Relleno Área", Icons.Filled.FormatColorFill, PhotonOrange),
    ToolDescriptor(DrawTool.FILL_COLOR, "Relleno Color", Icons.Filled.FormatPaint, PhotonMint),
    ToolDescriptor(DrawTool.CONTOUR, "Contorno", Icons.Filled.BorderOuter, PhotonPink),
)

private val STROKE_PRESETS = listOf(1, 2, 4, 8, 14, 18, 36)
private val LOUPE_MAGS = listOf(4, 6, 10)

fun toolIconFor(tool: DrawTool): Pair<ImageVector, Color> = when (tool) {
    DrawTool.EYEDROPPER -> Icons.Filled.Colorize to PhotonPink
    DrawTool.AREA_SELECT -> Icons.Filled.SelectAll to PhotonEmerald
    else -> {
        val desc = TOOL_ITEMS.firstOrNull { it.tool == tool }
        (desc?.icon ?: Icons.Filled.NearMe) to (desc?.tint ?: PhotonCyan)
    }
}

@Composable
fun BoxScope.LeftEdgeTab(
    isOpen: Boolean,
    activeTool: DrawTool,
    hasActivePattern: Boolean,
    onToggle: () -> Unit,
) {
    val (toolIcon, toolTint) = toolIconFor(activeTool)
    val tabShape = RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp)

    AnimatedVisibility(
        visible = !isOpen,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.CenterStart),
    ) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("tab_left")
                .clip(tabShape)
                .clickable(onClick = onToggle),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .width(38.dp)
                    .height(108.dp)
                    .clip(tabShape)
                    .background(CadTabBrush)
                    .border(
                        width = 1.dp,
                        color = if (hasActivePattern) PhotonLime.copy(alpha = 0.85f) else StudioBorderAccent,
                        shape = tabShape,
                    ),
            ) {
                // Machined left accent rail
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(3.dp)
                        .height(54.dp)
                        .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                        .background(if (hasActivePattern) PhotonLime else toolTint),
                )
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth()
                        .padding(start = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = if (hasActivePattern) Icons.Filled.GridView else toolIcon,
                        contentDescription = stringResource(R.string.section_tools),
                        tint = if (hasActivePattern) PhotonLime else toolTint,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.tab_left_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioOnSurfaceMuted,
                        modifier = Modifier.rotate(-90f),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
fun BoxScope.LeftToolsDrawer(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    val drawerShape = RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp)
    AnimatedVisibility(
        visible = state.leftDrawerOpen,
        enter = slideInHorizontally(
            initialOffsetX = { -it },
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        ) + fadeIn(),
        exit = slideOutHorizontally(targetOffsetX = { -it }) + fadeOut(),
        modifier = Modifier
            .align(Alignment.CenterStart)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(top = 48.dp, bottom = 14.dp),
    ) {
        Surface(
            modifier = Modifier
                .width(298.dp)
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
                                .background(PhotonCyan),
                        )
                        Text(
                            text = stringResource(R.string.section_tools).uppercase(),
                            style = MaterialTheme.typography.titleSmall,
                            color = PhotonCyan,
                        )
                    }
                    IconButton(
                        onClick = { viewModel.toggleLeftDrawer(false) },
                        modifier = Modifier.testTag("btn_close_left"),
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
                    // 1. CAD 2-column Tool Matrix + Patterns + Eyedropper
                    val rows = TOOL_ITEMS.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        for (row in rows) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                for (item in row) {
                                    ToolButtonTile(
                                        label = item.label,
                                        icon = item.icon,
                                        tint = item.tint,
                                        selected = state.tool == item.tool,
                                        testTag = "tool_${item.tool.name.lowercase()}",
                                        onClick = { viewModel.setTool(item.tool) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            ToolButtonTile(
                                label = "Patterns",
                                icon = Icons.Filled.GridView,
                                tint = PhotonLime,
                                selected = state.activePattern != null,
                                testTag = "btn_open_patterns",
                                onClick = { viewModel.setShowPatternLibrary(true) },
                                modifier = Modifier.weight(1f),
                            )
                            ToolButtonTile(
                                label = "Gotero",
                                icon = Icons.Filled.Colorize,
                                tint = PhotonPink,
                                selected = state.tool == DrawTool.EYEDROPPER,
                                testTag = "tool_eyedropper",
                                onClick = { viewModel.setTool(DrawTool.EYEDROPPER) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // Active Pattern Banner (when Pattern Mode is active)
                    val pat = state.activePattern
                    if (pat != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = PhotonCyanContainer,
                            border = BorderStroke(1.dp, PhotonCyan),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { viewModel.setShowPatternLibrary(true) },
                                ) {
                                    Text(
                                        text = "PATTERN // ${pat.name}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = StudioOnSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${pat.width}×${pat.height} · Toca para cambiar",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PhotonCyan,
                                    )
                                }
                                IconButton(onClick = { viewModel.clearActivePattern() }) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Quitar pattern",
                                        tint = StudioOnSurface,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }
                        }
                    }

                    // 2. Precision Stroke & Loupe Parameters Module
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = StudioBackground,
                        border = BorderStroke(1.dp, StudioBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.label_stroke_width).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioOnSurfaceSubtle,
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(PhotonCyanContainer)
                                        .border(1.dp, PhotonCyan.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = "${state.strokeWidth} PX",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PhotonCyan,
                                    )
                                }
                            }

                            Slider(
                                value = state.strokeWidth.toFloat(),
                                onValueChange = { viewModel.setStrokeWidth(it.roundToInt()) },
                                valueRange = 1f..120f,
                                colors = SliderDefaults.colors(
                                    thumbColor = PhotonCyan,
                                    activeTrackColor = PhotonCyan,
                                    inactiveTrackColor = StudioSurfaceVariant,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("slider_stroke_width"),
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                for (preset in STROKE_PRESETS) {
                                    val isCurrent = state.strokeWidth == preset
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(if (isCurrent) PhotonCyanContainer else StudioSurfaceVariant)
                                            .border(
                                                1.dp,
                                                if (isCurrent) PhotonCyan else StudioBorderSubtle,
                                                RoundedCornerShape(5.dp),
                                            )
                                            .clickable { viewModel.setStrokeWidth(preset) }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "$preset",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isCurrent) PhotonCyan else StudioOnSurface,
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = StudioBorderSubtle)

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { viewModel.setFilled(!state.filled) }
                                    .padding(end = 4.dp),
                            ) {
                                Checkbox(
                                    checked = state.filled,
                                    onCheckedChange = { viewModel.setFilled(it) },
                                    colors = CheckboxDefaults.colors(checkedColor = PhotonCyan),
                                )
                                Text(
                                    text = stringResource(R.string.label_solid_fill),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StudioOnSurfaceMuted,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { viewModel.setSnapAngle(!state.snapAngle) }
                                    .padding(end = 4.dp),
                            ) {
                                Checkbox(
                                    checked = state.snapAngle,
                                    onCheckedChange = { viewModel.setSnapAngle(it) },
                                    colors = CheckboxDefaults.colors(checkedColor = PhotonCyan),
                                )
                                Text(
                                    text = stringResource(R.string.label_snap_angle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StudioOnSurfaceMuted,
                                )
                            }

                            HorizontalDivider(color = StudioBorderSubtle)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.label_loupe_zoom).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioOnSurfaceSubtle,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    for (mag in LOUPE_MAGS) {
                                        val selected = state.loupeMag == mag
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (selected) PhotonCyanContainer else StudioSurfaceVariant)
                                                .border(
                                                    1.dp,
                                                    if (selected) PhotonCyan else StudioBorderSubtle,
                                                    RoundedCornerShape(6.dp),
                                                )
                                                .clickable { viewModel.setLoupeMag(mag) }
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "${mag}×",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) PhotonCyan else StudioOnSurfaceMuted,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. CAD Objects / Layers Inspector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(RoundedCornerShape(1.5.dp))
                                    .background(PhotonCyan),
                            )
                            Text(
                                text = stringResource(R.string.label_objects_header, state.objects.size).uppercase(),
                                style = MaterialTheme.typography.titleSmall,
                                color = StudioOnSurfaceMuted,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_unlock_all")
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(StudioSurfaceVariant)
                                    .border(1.dp, StudioBorder, RoundedCornerShape(6.dp))
                                    .clickable { viewModel.unlockAllObjects() }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Todos",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PhotonAmber,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_clear_objects")
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(StudioSurfaceVariant)
                                    .border(1.dp, StudioBorder, RoundedCornerShape(6.dp))
                                    .clickable { viewModel.clearAllObjects() }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.action_clear_objects),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PhotonRose,
                                )
                            }
                        }
                    }

                    if (state.objects.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = StudioBackground,
                            border = BorderStroke(1.dp, StudioBorderSubtle),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = stringResource(R.string.empty_objects_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioOnSurfaceSubtle,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            for (obj in state.objects.asReversed()) {
                                LayerObjectRow(
                                    obj = obj,
                                    isSelected = obj.id == state.selectedId,
                                    palette = viewModel.palette,
                                    onSelect = { viewModel.selectObjectFromLayer(obj.id) },
                                    onToggleLock = { viewModel.toggleObjectLock(obj.id) },
                                    onToggleHide = { viewModel.toggleObjectHidden(obj.id) },
                                    onDelete = { viewModel.deleteObject(obj.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolButtonTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(7.dp)
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (selected) PhotonCyanContainer else StudioSurfaceVariant.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, if (selected) PhotonCyan else StudioBorderSubtle),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Precision CAD active left accent rail
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(3.dp)
                        .height(22.dp)
                        .clip(RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp))
                        .background(PhotonCyan),
                )
            }
            Row(
                modifier = Modifier.padding(start = 10.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selected) StudioOnSurface else StudioOnSurfaceMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun LayerObjectRow(
    obj: VectorObject,
    isSelected: Boolean,
    palette: ByteArray,
    onSelect: () -> Unit,
    onToggleLock: () -> Unit,
    onToggleHide: () -> Unit,
    onDelete: () -> Unit,
) {
    val shape = RoundedCornerShape(7.dp)
    Surface(
        shape = shape,
        color = if (isSelected) PhotonCyanContainer else StudioBackground,
        border = BorderStroke(1.dp, if (isSelected) PhotonCyan else StudioBorderSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onSelect)
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(PhotonPalette.rgbColorFromPalette(palette, obj.colorIdx))
                        .border(1.dp, StudioOnSurface.copy(alpha = 0.5f), RoundedCornerShape(3.dp)),
                )
                Text(
                    text = obj.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (obj.locked) PhotonAmber else StudioOnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Text(
                    text = "#${obj.id}",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioOnSurfaceSubtle,
                )
            }

            IconButton(onClick = onToggleLock) {
                Icon(
                    imageVector = if (obj.locked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                    contentDescription = stringResource(
                        if (obj.locked) R.string.cd_unlock_object else R.string.cd_lock_object
                    ),
                    tint = if (obj.locked) PhotonAmber else StudioOnSurfaceSubtle,
                    modifier = Modifier.size(16.dp),
                )
            }
            IconButton(onClick = onToggleHide) {
                Icon(
                    imageVector = if (obj.hidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = stringResource(
                        if (obj.hidden) R.string.cd_show_object else R.string.cd_hide_object
                    ),
                    tint = if (obj.hidden) StudioOnSurfaceSubtle.copy(alpha = 0.4f) else StudioOnSurfaceMuted,
                    modifier = Modifier.size(16.dp),
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.cd_delete_object),
                    tint = PhotonRose,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
