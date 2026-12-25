package com.example.ui.panels

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import com.example.i18n.tr
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.CadPanelBrush
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonCyanContainer
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioOnPrimary
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceMuted
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceVariant
import kotlin.math.roundToInt

private val ALIGN_STEP_PRESETS = listOf(1, 5, 10, 50)

/**
 * Floating CAD Precision Alignment Console shown while positioning an imported BMP/image overlay
 * over the base BMP.
 */
@Composable
fun BoxScope.OverlayAlignmentPanel(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    val overlay = state.aligningOverlay
    AnimatedVisibility(
        visible = overlay != null,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        if (overlay != null) {
            val curX = overlay.x.roundToInt()
            val curY = overlay.y.roundToInt()
            var xText by remember(overlay.id) { mutableStateOf(curX.toString()) }
            var yText by remember(overlay.id) { mutableStateOf(curY.toString()) }

            LaunchedEffect(curX) {
                if (xText.toIntOrNull() != curX) {
                    xText = curX.toString()
                }
            }
            LaunchedEffect(curY) {
                if (yText.toIntOrNull() != curY) {
                    yText = curY.toString()
                }
            }

            val panelShape = RoundedCornerShape(10.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
                    .testTag("overlay_alignment_panel"),
                shape = panelShape,
                color = Color.Transparent,
                shadowElevation = 18.dp,
            ) {
                Column(
                    modifier = Modifier
                        .clip(panelShape)
                        .background(CadPanelBrush)
                        .border(1.5.dp, PhotonCyan.copy(alpha = 0.85f), panelShape),
                ) {
                    // Header Strip: Telemetry + 1-tap Aguja 1 (0,0) + Confirm Actions
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(StudioSurfaceElevated)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(26.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(PhotonCyan),
                        )
                        Column {
                            Text(
                                text = tr("ALINEACIÓN PX"),
                                style = MaterialTheme.typography.titleSmall,
                                color = PhotonCyan,
                            )
                            Text(
                                text = "${tr("Aguja")} ${curX + 1} · ${tr("Pasada")} ${curY + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioOnSurfaceMuted,
                            )
                        }

                        Spacer(modifier = Modifier.width(2.dp))

                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("btn_align_origin")
                                .clip(RoundedCornerShape(7.dp))
                                .clickable { viewModel.setAligningOverlayPosition(0, 0) },
                            shape = RoundedCornerShape(7.dp),
                            color = PhotonCyanContainer,
                            border = BorderStroke(1.dp, PhotonCyan),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MyLocation,
                                    contentDescription = null,
                                    tint = PhotonCyan,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = stringResource(R.string.action_align_origin),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioOnSurface,
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { viewModel.finishAlignOverlay(bakeToBase = false) },
                            shape = RoundedCornerShape(7.dp),
                            border = BorderStroke(1.dp, StudioBorder),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("btn_align_keep_layer"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Layers,
                                contentDescription = null,
                                tint = PhotonCyan,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.action_keep_as_layer),
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioOnSurface,
                            )
                        }

                        Button(
                            onClick = { viewModel.finishAlignOverlay(bakeToBase = true) },
                            shape = RoundedCornerShape(7.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PhotonEmerald,
                                contentColor = StudioOnPrimary,
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("btn_align_apply_bmp"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.action_apply_to_bmp),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }

                    HorizontalDivider(color = StudioBorderSubtle)

                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        // Row 2: Live Opacity Slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "${stringResource(R.string.label_overlay_opacity).uppercase()}: ${(overlay.previewAlpha * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioOnSurfaceMuted,
                            )
                            Slider(
                                value = overlay.previewAlpha,
                                onValueChange = { viewModel.setAligningOverlayOpacity(it) },
                                valueRange = 0.10f..1.0f,
                                colors = SliderDefaults.colors(
                                    thumbColor = PhotonCyan,
                                    activeTrackColor = PhotonCyan,
                                    inactiveTrackColor = StudioSurfaceVariant,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(28.dp)
                                    .testTag("slider_align_opacity"),
                            )
                        }

                        // Row 3: Pixel-by-pixel Arrows + Step Presets + Numeric X/Y Inputs
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    for (step in ALIGN_STEP_PRESETS) {
                                        val selected = state.alignStepPx == step
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("btn_align_step_$step")
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(if (selected) PhotonCyanContainer else StudioSurfaceVariant)
                                                .border(
                                                    1.dp,
                                                    if (selected) PhotonCyan else StudioBorderSubtle,
                                                    RoundedCornerShape(5.dp),
                                                )
                                                .clickable { viewModel.setAlignStepPx(step) }
                                                .padding(horizontal = 7.dp, vertical = 4.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "${step}px",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) PhotonCyan else StudioOnSurface,
                                            )
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    NudgeArrowButton(
                                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "Mover izquierda",
                                        testTag = "btn_align_left",
                                        onClick = { viewModel.nudgeAligningOverlay(-state.alignStepPx, 0) },
                                    )
                                    NudgeArrowButton(
                                        icon = Icons.Filled.KeyboardArrowUp,
                                        contentDescription = "Mover arriba",
                                        testTag = "btn_align_up",
                                        onClick = { viewModel.nudgeAligningOverlay(0, -state.alignStepPx) },
                                    )
                                    NudgeArrowButton(
                                        icon = Icons.Filled.KeyboardArrowDown,
                                        contentDescription = "Mover abajo",
                                        testTag = "btn_align_down",
                                        onClick = { viewModel.nudgeAligningOverlay(0, state.alignStepPx) },
                                    )
                                    NudgeArrowButton(
                                        icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Mover derecha",
                                        testTag = "btn_align_right",
                                        onClick = { viewModel.nudgeAligningOverlay(state.alignStepPx, 0) },
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                OutlinedTextField(
                                    value = xText,
                                    onValueChange = { raw ->
                                        val clean = sanitizeSignedInt(raw)
                                        xText = clean
                                        clean.toIntOrNull()?.let { nx ->
                                            viewModel.setAligningOverlayPosition(nx, curY)
                                        }
                                    },
                                    label = { Text("X (px)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    textStyle = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("input_align_x"),
                                )
                                OutlinedTextField(
                                    value = yText,
                                    onValueChange = { raw ->
                                        val clean = sanitizeSignedInt(raw)
                                        yText = clean
                                        clean.toIntOrNull()?.let { ny ->
                                            viewModel.setAligningOverlayPosition(curX, ny)
                                        }
                                    },
                                    label = { Text("Y (px)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    textStyle = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("input_align_y"),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun sanitizeSignedInt(raw: String): String {
    val sb = StringBuilder()
    raw.forEachIndexed { idx, ch ->
        if (ch.isDigit() || (ch == '-' && idx == 0)) {
            sb.append(ch)
        }
    }
    return sb.toString().take(5)
}

@Composable
private fun NudgeArrowButton(
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(7.dp)
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(shape)
            .background(StudioBackground)
            .border(1.dp, StudioBorder, shape)
            .clickable(onClick = onClick)
            .padding(8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = PhotonCyan,
            modifier = Modifier.size(19.dp),
        )
    }
}
