package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.i18n.tr
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurfaceElevated
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Preview de imagen AMPLIABLE con zoom (hasta 80×) + contorno de píxeles automático
 * cuando el píxel en pantalla mide >= 6 px (ideal para calcetería y limpieza 1:1).
 *
 * - Pellizcar = zoom (0.5×–80×), arrastrar = pan, doble toque = restablecer.
 * - Botón ⤢ = ver a pantalla completa, también con zoom y cuadrícula de píxeles.
 */
@Composable
fun ZoomableBitmapPreview(
    bitmap: ImageBitmap,
    previewKey: String,
    modifier: Modifier = Modifier,
    contentDescription: String = "Vista previa",
    showCheckerboard: Boolean = true,
    showPixelGrid: Boolean = true,
) {
    var scale by remember(previewKey, bitmap.width, bitmap.height) { mutableFloatStateOf(1f) }
    var offset by remember(previewKey, bitmap.width, bitmap.height) { mutableStateOf(Offset.Zero) }
    var showFullscreen by remember(previewKey) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, PhotonCyan.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .background(StudioBackground)
            .clipToBounds()
            .pointerInput(previewKey, bitmap.width, bitmap.height) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(0.5f, 80f)
                    offset += pan
                }
            }
            .pointerInput(previewKey, bitmap.width, bitmap.height) {
                detectTapGestures(onDoubleTap = {
                    scale = 1f
                    offset = Offset.Zero
                })
            }
            .testTag("zoomable_preview"),
    ) {
        if (showCheckerboard) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCheckerboard(cellPx = 12f)
            }
        }
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            filterQuality = FilterQuality.None,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
        )
        if (showPixelGrid) {
            PreviewPixelGridOverlay(
                imgWidth = bitmap.width,
                imgHeight = bitmap.height,
                scale = scale,
                offset = offset,
                modifier = Modifier.matchParentSize(),
            )
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = StudioSurfaceElevated,
                border = BorderStroke(1.dp, StudioBorder),
            ) {
                Text(
                    text = "${(scale * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = PhotonCyan,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                )
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = StudioSurfaceElevated,
                border = BorderStroke(1.dp, PhotonCyan.copy(alpha = 0.6f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable {
                        scale = 1f
                        offset = Offset.Zero
                    }
                    .testTag("zoomable_preview_reset"),
            ) {
                Text(
                    text = "100%",
                    style = MaterialTheme.typography.labelSmall,
                    color = PhotonCyan,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                )
            }
        }
        IconButton(
            onClick = { showFullscreen = true },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(36.dp)
                .testTag("zoomable_preview_expand"),
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = StudioSurfaceElevated,
                border = BorderStroke(1.dp, StudioBorder),
            ) {
                Icon(
                    imageVector = Icons.Filled.OpenInFull,
                    contentDescription = tr("Ver a pantalla completa"),
                    tint = PhotonCyan,
                    modifier = Modifier
                        .padding(7.dp)
                        .size(20.dp),
                )
            }
        }
    }

    if (showFullscreen) {
        ZoomableBitmapFullscreenDialog(
            bitmap = bitmap,
            contentDescription = contentDescription,
            showCheckerboard = showCheckerboard,
            showPixelGrid = showPixelGrid,
            initialScale = scale,
            initialOffset = offset,
            onTransformChanged = { s, o ->
                scale = s
                offset = o
            },
            onDismiss = { showFullscreen = false },
        )
    }
}

/** Visor a pantalla completa con el mismo zoom (pinch hasta 80× + pan + doble toque + cuadrícula de píxeles). */
@Composable
fun ZoomableBitmapFullscreenDialog(
    bitmap: ImageBitmap,
    contentDescription: String = "Vista previa",
    showCheckerboard: Boolean = true,
    showPixelGrid: Boolean = true,
    initialScale: Float = 1f,
    initialOffset: Offset = Offset.Zero,
    onTransformChanged: ((Float, Offset) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    var scale by remember(bitmap.width, bitmap.height) { mutableFloatStateOf(initialScale) }
    var offset by remember(bitmap.width, bitmap.height) { mutableStateOf(initialOffset) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(StudioBackground)
                .clipToBounds()
                .pointerInput(bitmap.width, bitmap.height) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(0.5f, 80f)
                        offset += pan
                        onTransformChanged?.invoke(scale, offset)
                    }
                }
                .pointerInput(bitmap.width, bitmap.height) {
                    detectTapGestures(onDoubleTap = {
                        scale = 1f
                        offset = Offset.Zero
                        onTransformChanged?.invoke(scale, offset)
                    })
                }
                .testTag("zoomable_preview_fullscreen"),
        ) {
            if (showCheckerboard) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawCheckerboard(cellPx = 14f)
                }
            }
            Image(
                bitmap = bitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                filterQuality = FilterQuality.None,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    },
            )
            if (showPixelGrid) {
                PreviewPixelGridOverlay(
                    imgWidth = bitmap.width,
                    imgHeight = bitmap.height,
                    scale = scale,
                    offset = offset,
                    modifier = Modifier.matchParentSize(),
                )
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = StudioSurfaceElevated,
                border = BorderStroke(1.dp, StudioBorder),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp),
            ) {
                Text(
                    text = "${(scale * 100).roundToInt()}% · ${tr("pellizca para zoom · doble toque = restablecer")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = PhotonCyan,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = StudioSurfaceElevated,
                    border = BorderStroke(1.dp, StudioBorder),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = tr("Cerrar"),
                        tint = PhotonCyan,
                        modifier = Modifier
                            .padding(7.dp)
                            .size(22.dp),
                    )
                }
            }
        }
    }
}

/**
 * Dibuja líneas sutiles de contorno alrededor de cada píxel cuando el preview está suficientemente
 * ampliado (>= 6 px en pantalla por píxel de imagen), sincronizado exactamente con ContentScale.Fit
 * y la transformación graphicsLayer(scaleX, scaleY, translationX, translationY).
 */
@Composable
private fun PreviewPixelGridOverlay(
    imgWidth: Int,
    imgHeight: Int,
    scale: Float,
    offset: Offset,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (imgWidth <= 0 || imgHeight <= 0) return@Canvas
        val viewW = size.width
        val viewH = size.height
        val fitScale = min(viewW / imgWidth.toFloat(), viewH / imgHeight.toFloat())
        val effPx = fitScale * scale
        if (effPx < 6f) return@Canvas

        // Centro de la caja: graphicsLayer escala alrededor del centro (pivot 0.5, 0.5)
        val cx = viewW / 2f
        val cy = viewH / 2f
        val drawW = imgWidth * effPx
        val drawH = imgHeight * effPx
        val left = cx - drawW / 2f + offset.x
        val top = cy - drawH / 2f + offset.y
        val right = left + drawW
        val bottom = top + drawH

        val visLeft = max(0f, left)
        val visRight = min(viewW, right)
        val visTop = max(0f, top)
        val visBottom = min(viewH, bottom)
        if (visRight <= visLeft || visBottom <= visTop) return@Canvas

        val startX = max(0, floor((visLeft - left) / effPx).toInt())
        val endX = min(imgWidth, ceil((visRight - left) / effPx).toInt())
        val startY = max(0, floor((visTop - top) / effPx).toInt())
        val endY = min(imgHeight, ceil((visBottom - top) / effPx).toInt())

        // Límite de seguridad de líneas para fluidez 60fps
        if ((endX - startX) > 220 || (endY - startY) > 220) return@Canvas

        val gridAlpha = ((effPx - 6f) / 14f).coerceIn(0.16f, 0.42f)
        val gridColor = Color(0xFF64748B).copy(alpha = gridAlpha)

        for (x in startX..endX) {
            val sx = left + x * effPx
            drawLine(gridColor, Offset(sx, visTop), Offset(sx, visBottom), strokeWidth = 1f)
        }
        for (y in startY..endY) {
            val sy = top + y * effPx
            drawLine(gridColor, Offset(visLeft, sy), Offset(visRight, sy), strokeWidth = 1f)
        }
    }
}
