package com.example.ui.canvas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.i18n.tr
import com.example.studio.StudioUiState
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioOnSurfaceMuted
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import kotlin.math.roundToInt

/**
 * Precision CAD optical magnifier scope.
 * Auto-dodges the user's fingertip between top-left and top-right corners.
 */
@Composable
fun BoxScope.LoupeOverlay(
    state: StudioUiState,
    palette: ByteArray,
) {
    val loupe = state.loupe
    if (!state.loupeEnabled || !loupe.active) return

    val density = LocalDensity.current.density
    val nearTopLeft = loupe.scrX < 210f * density && loupe.scrY < 240f * density
    val alignment = if (nearTopLeft) Alignment.TopEnd else Alignment.TopStart

    Surface(
        modifier = Modifier
            .align(alignment)
            .statusBarsPadding()
            .padding(top = 88.dp, start = 14.dp, end = 60.dp)
            .width(152.dp),
        shape = RoundedCornerShape(10.dp),
        color = StudioSurface.copy(alpha = 0.97f),
        border = BorderStroke(1.5.dp, PhotonCyan.copy(alpha = 0.9f)),
        shadowElevation = 16.dp,
    ) {
        Column {
            // Slim CAD scope header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioSurfaceElevated)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(PhotonCyan),
                    )
                    Text(
                        text = tr("LUPA"),
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioOnSurfaceMuted,
                    )
                }
                Text(
                    text = "${state.loupeMag}×",
                    style = MaterialTheme.typography.labelSmall,
                    color = PhotonCyan,
                )
            }

            HorizontalDivider(color = StudioBorderSubtle)

            Box(
                modifier = Modifier
                    .size(148.dp)
                    .align(Alignment.CenterHorizontally)
                    .background(StudioBackground),
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val mag = state.loupeMag.toFloat() * density
                    val cx = size.width / 2f
                    val cy = size.height / 2f

                    clipRect {
                        drawRect(color = StudioBackground)
                        withTransform({
                            translate(left = cx, top = cy)
                            scale(scaleX = mag, scaleY = mag, pivot = Offset.Zero)
                            translate(left = -loupe.imgX, top = -loupe.imgY)
                        }) {
                            drawPhotonImageAndVectors(
                                baseBitmap = state.baseBitmap,
                                protectedMaskBitmap = state.protectedMaskBitmap,
                                canvasWidth = state.canvasWidth,
                                canvasHeight = state.canvasHeight,
                                objects = state.objects,
                                draftObject = state.draftObject,
                                palette = palette,
                                zoom = mag,
                                showGuides = false,
                                showFrame = true,
                            )
                        }
                    }

                    // Precision CAD crosshair reticle
                    val halfBox = mag / 2f
                    val gap = halfBox + 2f * density
                    val crossColor = Color(0xFF14181F).copy(alpha = 0.72f)
                    val sw = 1f * density

                    drawLine(crossColor, Offset(cx, 0f), Offset(cx, (cy - gap).coerceAtLeast(0f)), sw)
                    drawLine(crossColor, Offset(cx, (cy + gap).coerceAtMost(size.height)), Offset(cx, size.height), sw)
                    drawLine(crossColor, Offset(0f, cy), Offset((cx - gap).coerceAtLeast(0f), cy), sw)
                    drawLine(crossColor, Offset((cx + gap).coerceAtMost(size.width), cy), Offset(size.width, cy), sw)

                    drawRect(
                        color = PhotonCyan,
                        topLeft = Offset(cx - halfBox, cy - halfBox),
                        size = Size(mag, mag),
                        style = Stroke(width = 1.5f * density),
                    )
                }
            }

            HorizontalDivider(color = StudioBorderSubtle)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .background(StudioSurfaceElevated)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "X:${loupe.imgX.roundToInt()} Y:${loupe.imgY.roundToInt()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioOnSurfaceMuted,
                )
                Text(
                    text = loupe.pixelIdx?.let { "IDX $it" } ?: stringResource(R.string.loupe_outside),
                    style = MaterialTheme.typography.labelSmall,
                    color = PhotonCyan,
                )
            }
        }
    }
}
