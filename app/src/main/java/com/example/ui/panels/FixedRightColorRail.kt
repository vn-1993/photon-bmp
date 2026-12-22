package com.example.ui.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.PaletteMode
import com.example.engine.PhotonColor
import com.example.engine.PhotonPalette
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.CadPanelBrush
import com.example.ui.theme.PhotonAmber
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonFuchsia
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioSurfaceElevated
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Fixed vertical color rail docked on the right edge of the studio (phone / portrait).
 * - Always visible at a fixed narrow width (44dp); it never expands.
 * - The header only shows the palette mode label (TOP2/EVO) and, when there are
 *   protected colors, a shield badge with their count. Palette switching and all
 *   protection actions live in the color options dialog (double tap / hold a swatch).
 * - Single tap on a color: immediately selects it as the primary color.
 * - Double tap, right-click (secondary mouse button), or hold: opens quick color options
 *   (Protect color, Protect all active, Protect all except, Secondary color / Color 2,
 *   Lock objects, palette TOP2/EVO).
 *
 * The [expanded] / [onExpandedChange] parameters are kept only for call-site
 * compatibility with StudioScreen; the rail is always in its compact form now.
 */
@Composable
fun BoxScope.FixedRightColorRail(
    state: StudioUiState,
    viewModel: StudioViewModel,
    @Suppress("UNUSED_PARAMETER") expanded: Boolean,
    @Suppress("UNUSED_PARAMETER") onExpandedChange: (Boolean) -> Unit,
    bottomInsetDp: Int = 86,
) {
    val paletteList = if (state.paletteMode == PaletteMode.TOP2) {
        PhotonPalette.TOP2_COLORS
    } else {
        PhotonPalette.ALL_COLORS
    }

    val railShape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp)

    Surface(
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(top = 56.dp, bottom = bottomInsetDp.dp)
            .width(44.dp)
            .fillMaxHeight()
            .testTag("fixed_right_color_rail"),
        shape = railShape,
        color = Color.Transparent,
        shadowElevation = 8.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .clip(railShape)
                .background(CadPanelBrush)
                .border(
                    width = 1.dp,
                    color = if (state.protectedColors.isNotEmpty()) {
                        PhotonAmber.copy(alpha = 0.8f)
                    } else {
                        StudioBorder
                    },
                    shape = railShape,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Fixed header: palette mode label + protected-count shield badge (no controls)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioSurfaceElevated)
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = if (state.paletteMode == PaletteMode.TOP2) "TOP2" else "EVO",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.paletteMode == PaletteMode.TOP2) PhotonCyan else PhotonFuchsia,
                )
                if (state.protectedColors.isNotEmpty()) {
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
                            text = "${state.protectedColors.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PhotonAmber,
                        )
                    }
                }
            }

            HorizontalDivider(color = StudioBorderSubtle)

            // Vertically scrollable Photon color swatches
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                items(paletteList, key = { it.idx }) { color ->
                    val isPrimary = if (state.activePattern != null && !state.activePattern.isMultiColor) {
                        if (state.activePatternColorSlot == 1) color.idx == state.patternColor1Idx
                        else color.idx == state.patternColor2Idx
                    } else {
                        color.idx == state.colorIdx
                    }
                    val isSecondary = color.idx == state.patternColor2Idx && !isPrimary
                    RailColorItem(
                        color = color,
                        isPrimary = isPrimary,
                        isSecondary = isSecondary,
                        isProtected = color.idx in state.protectedColors,
                        onSingleTap = {
                            viewModel.setActiveColor(color.idx, applyToSelected = true)
                        },
                        onSecondaryAction = {
                            viewModel.openColorOptions(color.idx)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun RailColorItem(
    color: PhotonColor,
    isPrimary: Boolean,
    isSecondary: Boolean,
    isProtected: Boolean,
    onSingleTap: () -> Unit,
    onSecondaryAction: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val latestSingleTap by rememberUpdatedState(onSingleTap)
    val latestSecondary by rememberUpdatedState(onSecondaryAction)
    var lastTapMs by remember { mutableLongStateOf(0L) }
    var holdProgress by remember { mutableFloatStateOf(0f) }

    val rowShape = RoundedCornerShape(7.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("swatch_${color.idx}")
            .clip(rowShape)
            .pointerInput(color.idx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val isRightClick = currentEvent.buttons.isSecondaryPressed
                    if (isRightClick) {
                        down.consume()
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        latestSecondary()
                        waitForUpOrCancellation()
                        return@awaitEachGesture
                    }

                    var firedHold = false
                    val holdJob = scope.launch {
                        val startMs = System.currentTimeMillis()
                        val targetMs = 1500L
                        while (true) {
                            delay(30L)
                            val elapsed = System.currentTimeMillis() - startMs
                            if (elapsed >= 320L) {
                                holdProgress = ((elapsed - 320f) / (targetMs - 320f)).coerceIn(0f, 1f)
                            }
                            if (elapsed >= targetMs) {
                                firedHold = true
                                holdProgress = 0f
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                latestSecondary()
                                break
                            }
                        }
                    }

                    val up = waitForUpOrCancellation()
                    holdJob.cancel()
                    holdProgress = 0f

                    if (up != null && !firedHold) {
                        val now = System.currentTimeMillis()
                        if (now - lastTapMs <= 340L) {
                            // Double tap -> open quick color options (protect / secondary / lock / palette)
                            lastTapMs = 0L
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            latestSecondary()
                        } else {
                            // Single tap -> select immediately as primary color with zero lag!
                            lastTapMs = now
                            latestSingleTap()
                        }
                    }
                }
            }
            .padding(horizontal = 3.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Crisp classic Photon square swatch tile
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color.composeColor)
                .border(
                    width = if (isPrimary) 2.5.dp else if (isProtected) 2.dp else 1.dp,
                    color = when {
                        isPrimary -> PhotonCyan
                        isProtected -> PhotonAmber
                        else -> StudioOnSurface.copy(alpha = 0.62f)
                    },
                    shape = RoundedCornerShape(3.dp),
                ),
        ) {
            if (isProtected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(2.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.Black.copy(alpha = 0.78f))
                        .padding(1.5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Protegido",
                        tint = PhotonAmber,
                        modifier = Modifier.size(9.dp),
                    )
                }
            }
            if (isSecondary) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(PhotonFuchsia)
                        .border(1.dp, Color.White, CircleShape),
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(2.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 3.dp, vertical = 0.5.dp),
            ) {
                Text(
                    text = "${color.idx}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
            }
        }

        if (holdProgress > 0.01f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(holdProgress)
                    .height(3.dp)
                    .background(PhotonAmber),
            )
        }
    }
}
