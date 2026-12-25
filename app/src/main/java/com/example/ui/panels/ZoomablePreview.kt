package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.geometry.Offset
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
import kotlin.math.roundToInt

/**
 * Preview de imagen AMPLIABLE con zoom (v6, pedido de Jesús: «hay previews en
 * los que no permite hacer zoom… quisiera que en todos permita»).
 *
 * - Pellizcar = zoom (0.5×–40×), arrastrar = pan, doble toque = restablecer.
 * - Botón ⤢ = ver a pantalla completa, también con zoom.
 * Se usa en el modal de Contorno, en Importar Encima y en Convertir a BMP.
 */
@Composable
fun ZoomableBitmapPreview(
    bitmap: ImageBitmap,
    previewKey: String,
    modifier: Modifier = Modifier,
    contentDescription: String = "Vista previa",
    showCheckerboard: Boolean = true,
) {
    var scale by remember(previewKey) { mutableFloatStateOf(1f) }
    var offset by remember(previewKey) { mutableStateOf(Offset.Zero) }
    var showFullscreen by remember(previewKey) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, PhotonCyan.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .background(StudioBackground)
            .pointerInput(previewKey) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(0.5f, 40f)
                    offset += pan
                }
            }
            .pointerInput(previewKey) {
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
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = StudioSurfaceElevated,
            border = BorderStroke(1.dp, StudioBorder),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(6.dp),
        ) {
            Text(
                text = "${(scale * 100).roundToInt()}% · ${tr("doble toque = restablecer")}",
                style = MaterialTheme.typography.labelSmall,
                color = PhotonCyan,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            )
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
                    contentDescription = "Ver a pantalla completa",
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
            onDismiss = { showFullscreen = false },
        )
    }
}

/** Visor a pantalla completa con el mismo zoom (pinch + pan + doble toque). */
@Composable
fun ZoomableBitmapFullscreenDialog(
    bitmap: ImageBitmap,
    contentDescription: String = "Vista previa",
    showCheckerboard: Boolean = true,
    onDismiss: () -> Unit,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(StudioBackground)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(0.5f, 60f)
                        offset += pan
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = {
                        scale = 1f
                        offset = Offset.Zero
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
                        contentDescription = "Cerrar",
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
