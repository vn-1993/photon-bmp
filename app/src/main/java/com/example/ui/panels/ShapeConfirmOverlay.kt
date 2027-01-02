package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.i18n.tr
import com.example.studio.AreaTargetMode
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.PhotonAmber
import com.example.ui.theme.PhotonAmberContainer
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonCyanContainer
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.PhotonRose
import com.example.ui.theme.StudioOnPrimary
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceMuted
import com.example.ui.theme.StudioSurfaceElevated

/**
 * Floating corner Confirm button + separate Curve Join Confirm/Cancel HUD.
 *
 * - Corner Confirm (`Confirmar ✓`): finalizes the currently editable curve/line/shape so the next
 *   canvas stroke creates a brand-new object. While unconfirmed, touching handles or the shape body
 *   manipulates it directly like SELECT without leaving the drawing tool.
 * - Curve Join Prompt (`Confirmar unión` / `Anular unión`): shown separately when a curve endpoint
 *   snaps onto a nearby curve/line endpoint. Confirming the join locks/pins that joined point in
 *   place while letting the user continue bending the middle control point and moving the other end
 *   until they tap the corner Confirm button.
 */
@Composable
fun BoxScope.ShapeConfirmOverlay(
    state: StudioUiState,
    viewModel: StudioViewModel,
    topPadding: Dp = 104.dp,
    endPadding: Dp = 74.dp,
    applyStatusBarPadding: Boolean = true,
) {
    if (state.pickingAreaBgColor || state.pickingDoubleMirrorColor) return
    val pendingObj = state.pendingConfirmObject
    val area = state.areaSelection
    val dimPair = state.persistentNeedlesCourses
    val showConfirm = pendingObj != null || (area != null && !area.confirmed)
    if (!showConfirm && dimPair == null) return
    val join = state.pendingCurveJoin
    val agLabel = tr("ag")
    val pasLabel = tr("pas")
    val dimReadout = dimPair?.let { (ag, pas) ->
        val base = "↔$ag $agLabel × ↕$pas $pasLabel"
        val extra = state.persistentLineExtra
        if (extra != null) "$base · $extra" else base
    }
    val confirmSubtitle = when {
        pendingObj != null -> "${tr(pendingObj.displayName)} #${pendingObj.id}"
        area != null && state.areaTargetMode == AreaTargetMode.FLOATING_LAYERS ->
            "${state.selectedObjects.size} ${tr("capas")}"
        else -> tr("Selección de área")
    }

    // 1. Corner Confirm Button + Persistent Needles × Courses Readout
    Column(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .then(if (applyStatusBarPadding) Modifier.statusBarsPadding() else Modifier)
            .padding(top = topPadding, end = endPadding),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (showConfirm) {
            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("btn_confirm_pending_shape")
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { viewModel.confirmActiveWork() },
                shape = RoundedCornerShape(10.dp),
                color = PhotonEmerald,
                border = BorderStroke(1.5.dp, StudioOnPrimary.copy(alpha = 0.85f)),
                shadowElevation = 8.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "${tr("Confirmar")} $confirmSubtitle",
                        tint = StudioOnPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Column {
                        Text(
                            text = tr("Confirmar"),
                            style = MaterialTheme.typography.labelLarge,
                            color = StudioOnPrimary,
                        )
                        Text(
                            text = confirmSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioOnPrimary.copy(alpha = 0.88f),
                        )
                    }
                }
            }
        }

        // Persistent needles × courses badge — disappears ONLY when confirmed or tool changed
        if (dimReadout != null) {
            Surface(
                modifier = Modifier.testTag("badge_persistent_needles_courses"),
                shape = RoundedCornerShape(8.dp),
                color = StudioSurfaceElevated,
                border = BorderStroke(1.2.dp, PhotonEmerald),
                shadowElevation = 6.dp,
            ) {
                Text(
                    text = dimReadout,
                    style = MaterialTheme.typography.labelMedium,
                    color = PhotonEmerald,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }

        // Compact status badge when a curve/line join is already confirmed/pinned
        if (join != null && join.confirmed && state.pinnedCurveHandleIds.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("btn_unpin_curve_join")
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { viewModel.cancelCurveJoin() },
                shape = RoundedCornerShape(8.dp),
                color = PhotonCyanContainer,
                border = BorderStroke(1.dp, PhotonCyan),
                shadowElevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = tr("Unión fija"),
                        tint = PhotonCyan,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = tr("Unión fija · Anular"),
                        style = MaterialTheme.typography.labelSmall,
                        color = PhotonCyan,
                    )
                }
            }
        }
    }

    // 2. Separate Curve Join Confirmation Card ("Confirmar unión" vs "Anular unión")
    if (join != null && !join.confirmed) {
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .then(if (applyStatusBarPadding) Modifier.statusBarsPadding() else Modifier)
                .padding(top = topPadding, start = 10.dp, end = endPadding + 124.dp)
                .testTag("card_curve_join_prompt"),
            shape = RoundedCornerShape(10.dp),
            color = StudioSurfaceElevated,
            border = BorderStroke(1.5.dp, PhotonAmber),
            shadowElevation = 10.dp,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Link,
                        contentDescription = null,
                        tint = PhotonAmber,
                        modifier = Modifier.size(16.dp),
                    )
                    Column {
                        Text(
                            text = tr("Unión con trazo #${join.targetObjId}"),
                            style = MaterialTheme.typography.labelMedium,
                            color = StudioOnSurface,
                        )
                        Text(
                            text = tr("¿Fijar este punto de unión?"),
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioOnSurfaceMuted,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("btn_confirm_curve_join")
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { viewModel.confirmCurveJoin() },
                        shape = RoundedCornerShape(8.dp),
                        color = PhotonCyan,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = tr("Confirmar unión"),
                                tint = StudioOnPrimary,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = tr("Confirmar unión"),
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioOnPrimary,
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("btn_cancel_curve_join")
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { viewModel.cancelCurveJoin() },
                        shape = RoundedCornerShape(8.dp),
                        color = PhotonAmberContainer,
                        border = BorderStroke(1.dp, PhotonRose),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LinkOff,
                                contentDescription = tr("Anular unión"),
                                tint = PhotonRose,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = tr("Anular"),
                                style = MaterialTheme.typography.labelSmall,
                                color = PhotonRose,
                            )
                        }
                    }
                }
            }
        }
    }
}
