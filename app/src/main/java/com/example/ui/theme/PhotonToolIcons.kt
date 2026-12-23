package com.example.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.engine.DrawTool

enum class PhotonActionIconKind {
    NEW_CANVAS,
    OPEN_BMP,
    SAVE_BMP,
    IMPORT_OVERLAY,
    UNDO,
    REDO,
    ZOOM_IN,
    ZOOM_OUT,
    ZOOM_FIT,
    LOUPE,
    GUIDES_GRID,
    PATTERNS,
    LAYERS,
    MIRROR_H,
    MIRROR_V,
    ROTATE_90,
    DUPLICATE,
    FULL_AREA,
    EXTEND_HEIGHT,
    EXTEND_WIDTH,
    EXTEND_BOTH,
    PROTECT_SHIELD,
    AI_SPARKLE,
    SNAP_ANGLE,
    VECTORIZE,
}

// Authentic Santoni Photon desktop CAD multi-color icon palette
private val InkNavy = Color(0xFF142959)
private val InkBlack = Color(0xFF1A1E26)
private val CobaltBlue = Color(0xFF1459B8)
private val SkyBlue = Color(0xFF5FA8F5)
private val PencilRed = Color(0xFFD61F1F)
private val PencilDarkRed = Color(0xFF8F0D0D)
private val PencilYellow = Color(0xFFF5D000)
private val FolderYellow = Color(0xFFF3C63F)
private val FolderGold = Color(0xFFC99214)
private val BucketFill = Color(0xFFDFE6F0)
private val EmeraldOk = Color(0xFF16A34A)
private val VioletAi = Color(0xFF7C3AED)

/**
 * Multi-color crisp CAD tool icon faithfully modeled after the Santoni Photon SM8-832 left toolbar.
 */
@Composable
fun PhotonDrawToolIcon(
    tool: DrawTool,
    contentDescription: String? = null,
    size: Dp = 20.dp,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val alpha = if (enabled) 1f else 0.35f
    val semanticsMod = if (contentDescription != null) {
        Modifier.semantics {
            this.contentDescription = contentDescription
            this.role = Role.Image
        }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .then(semanticsMod)
            .size(size),
    ) {
        val w = this.size.width
        val h = this.size.height
        val s = minOf(w, h)
        val strokeThin = (s * 0.085f).coerceAtLeast(1.3f)
        val strokeMed = (s * 0.11f).coerceAtLeast(1.7f)

        when (tool) {
            DrawTool.AREA_SELECT -> {
                val pad = s * 0.16f
                val box = s - pad * 2f
                val dash = PathEffect.dashPathEffect(floatArrayOf(s * 0.13f, s * 0.09f))
                drawRect(
                    color = InkBlack.copy(alpha = alpha),
                    topLeft = Offset(pad, pad),
                    size = Size(box, box),
                    style = Stroke(width = strokeThin, pathEffect = dash),
                )
                // Tiny blue corner ticks
                val c = s * 0.12f
                drawRect(CobaltBlue.copy(alpha = alpha), Offset(pad - c * 0.3f, pad - c * 0.3f), Size(c, c))
                drawRect(CobaltBlue.copy(alpha = alpha), Offset(w - pad - c * 0.7f, h - pad - c * 0.7f), Size(c, c))
            }

            DrawTool.SELECT -> {
                val p = Path().apply {
                    moveTo(s * 0.22f, s * 0.12f)
                    lineTo(s * 0.22f, s * 0.80f)
                    lineTo(s * 0.42f, s * 0.63f)
                    lineTo(s * 0.56f, s * 0.88f)
                    lineTo(s * 0.67f, s * 0.82f)
                    lineTo(s * 0.53f, s * 0.58f)
                    lineTo(s * 0.78f, s * 0.56f)
                    close()
                }
                drawPath(p, Color.White.copy(alpha = alpha), style = Fill)
                drawPath(
                    p,
                    InkBlack.copy(alpha = alpha),
                    style = Stroke(width = strokeThin, join = StrokeJoin.Miter),
                )
            }

            DrawTool.PAN -> {
                // Classic 4-way CAD crosshair arrows (Photon left rail)
                val cx = w * 0.5f
                val cy = h * 0.5f
                val m = s * 0.14f
                val ah = s * 0.14f
                val col = InkNavy.copy(alpha = alpha)
                drawLine(col, Offset(m, cy), Offset(w - m, cy), strokeMed, StrokeCap.Square)
                drawLine(col, Offset(cx, m), Offset(cx, h - m), strokeMed, StrokeCap.Square)
                // Arrowheads
                val arrows = Path().apply {
                    moveTo(cx, m * 0.6f); lineTo(cx - ah, m + ah * 0.7f); lineTo(cx + ah, m + ah * 0.7f); close()
                    moveTo(cx, h - m * 0.6f); lineTo(cx - ah, h - m - ah * 0.7f); lineTo(cx + ah, h - m - ah * 0.7f); close()
                    moveTo(m * 0.6f, cy); lineTo(m + ah * 0.7f, cy - ah); lineTo(m + ah * 0.7f, cy + ah); close()
                    moveTo(w - m * 0.6f, cy); lineTo(w - m - ah * 0.7f, cy - ah); lineTo(w - m - ah * 0.7f, cy + ah); close()
                }
                drawPath(arrows, CobaltBlue.copy(alpha = alpha), style = Fill)
            }

            DrawTool.LINE -> {
                // Crisp diagonal navy CAD line with subtle pixel endpoints
                drawLine(
                    color = InkNavy.copy(alpha = alpha),
                    start = Offset(s * 0.17f, s * 0.83f),
                    end = Offset(s * 0.83f, s * 0.17f),
                    strokeWidth = strokeMed * 1.1f,
                    cap = StrokeCap.Square,
                )
                val node = s * 0.13f
                drawRect(CobaltBlue.copy(alpha = alpha), Offset(s * 0.12f, s * 0.76f), Size(node, node))
                drawRect(CobaltBlue.copy(alpha = alpha), Offset(s * 0.76f, s * 0.12f), Size(node, node))
            }

            DrawTool.CURVE -> {
                // Classic smooth cobalt Bezier S-curve wave
                val p = Path().apply {
                    moveTo(s * 0.15f, s * 0.78f)
                    cubicTo(s * 0.18f, s * 0.16f, s * 0.56f, s * 0.18f, s * 0.52f, s * 0.52f)
                    cubicTo(s * 0.48f, s * 0.84f, s * 0.82f, s * 0.84f, s * 0.86f, s * 0.22f)
                }
                drawPath(
                    path = p,
                    color = CobaltBlue.copy(alpha = alpha),
                    style = Stroke(width = strokeMed, cap = StrokeCap.Round),
                )
                val r = s * 0.08f
                drawCircle(PencilRed.copy(alpha = alpha), r, Offset(s * 0.15f, s * 0.78f))
                drawCircle(PencilRed.copy(alpha = alpha), r, Offset(s * 0.86f, s * 0.22f))
            }

            DrawTool.RECT -> {
                val pad = s * 0.16f
                drawRect(
                    color = Color.White.copy(alpha = 0.65f * alpha),
                    topLeft = Offset(pad, pad),
                    size = Size(s - pad * 2f, s - pad * 2f),
                )
                drawRect(
                    color = CobaltBlue.copy(alpha = alpha),
                    topLeft = Offset(pad, pad),
                    size = Size(s - pad * 2f, s - pad * 2f),
                    style = Stroke(width = strokeMed),
                )
            }

            DrawTool.ELLIPSE -> {
                val padX = s * 0.14f
                val padY = s * 0.18f
                drawOval(
                    color = Color.White.copy(alpha = 0.65f * alpha),
                    topLeft = Offset(padX, padY),
                    size = Size(s - padX * 2f, s - padY * 2f),
                )
                drawOval(
                    color = CobaltBlue.copy(alpha = alpha),
                    topLeft = Offset(padX, padY),
                    size = Size(s - padX * 2f, s - padY * 2f),
                    style = Stroke(width = strokeMed),
                )
            }

            DrawTool.TRIANGLE -> {
                val p = Path().apply {
                    moveTo(s * 0.5f, s * 0.15f)
                    lineTo(s * 0.86f, s * 0.83f)
                    lineTo(s * 0.14f, s * 0.83f)
                    close()
                }
                drawPath(p, Color.White.copy(alpha = 0.65f * alpha), style = Fill)
                drawPath(p, CobaltBlue.copy(alpha = alpha), style = Stroke(width = strokeMed, join = StrokeJoin.Miter))
            }

            DrawTool.FREEHAND -> {
                // Signature Photon tilted Red / Yellow / Blue pixel-style pencil!
                val body = Path().apply {
                    moveTo(s * 0.25f, s * 0.16f)
                    lineTo(s * 0.72f, s * 0.63f)
                    lineTo(s * 0.59f, s * 0.76f)
                    lineTo(s * 0.12f, s * 0.29f)
                    close()
                }
                drawPath(body, PencilRed.copy(alpha = alpha), style = Fill)
                val shade = Path().apply {
                    moveTo(s * 0.12f, s * 0.29f)
                    lineTo(s * 0.59f, s * 0.76f)
                    lineTo(s * 0.54f, s * 0.81f)
                    lineTo(s * 0.09f, s * 0.35f)
                    close()
                }
                drawPath(shade, PencilDarkRed.copy(alpha = alpha), style = Fill)
                val tip = Path().apply {
                    moveTo(s * 0.72f, s * 0.63f)
                    lineTo(s * 0.87f, s * 0.87f)
                    lineTo(s * 0.59f, s * 0.76f)
                    close()
                }
                drawPath(tip, PencilYellow.copy(alpha = alpha), style = Fill)
                val lead = Path().apply {
                    moveTo(s * 0.80f, s * 0.76f)
                    lineTo(s * 0.89f, s * 0.89f)
                    lineTo(s * 0.74f, s * 0.83f)
                    close()
                }
                drawPath(lead, CobaltBlue.copy(alpha = alpha), style = Fill)
                drawPath(body, InkBlack.copy(alpha = 0.65f * alpha), style = Stroke(width = strokeThin * 0.75f))
            }

            DrawTool.FILL -> {
                drawPhotonPaintBucket(s = s, alpha = alpha, splashColor = CobaltBlue, showSecondDrop = false)
            }

            DrawTool.CONTOUR -> {
                // Cuadro interior con su borde en OTRO color (el concepto v7):
                // región azul rodeada por un contorno rojo grueso hacia afuera.
                val pad = s * 0.30f
                drawRect(
                    color = CobaltBlue.copy(alpha = alpha),
                    topLeft = Offset(pad, pad),
                    size = Size(s - pad * 2f, s - pad * 2f),
                )
                val outPad = s * 0.10f
                drawRect(
                    color = PencilRed.copy(alpha = alpha),
                    topLeft = Offset(outPad, outPad),
                    size = Size(s - outPad * 2f, s - outPad * 2f),
                    style = Stroke(width = strokeMed * 1.5f),
                )
            }

            DrawTool.FILL_COLOR -> {
                drawPhotonPaintBucket(s = s, alpha = alpha, splashColor = PencilRed, showSecondDrop = true)
            }

            DrawTool.EYEDROPPER -> {
                // Classic diagonal CAD pipette dropper
                val bulb = Path().apply {
                    moveTo(s * 0.64f, s * 0.15f)
                    lineTo(s * 0.85f, s * 0.36f)
                    lineTo(s * 0.71f, s * 0.50f)
                    lineTo(s * 0.50f, s * 0.29f)
                    close()
                }
                drawPath(bulb, InkNavy.copy(alpha = alpha), style = Fill)
                val tube = Path().apply {
                    moveTo(s * 0.53f, s * 0.34f)
                    lineTo(s * 0.66f, s * 0.47f)
                    lineTo(s * 0.34f, s * 0.79f)
                    lineTo(s * 0.17f, s * 0.83f)
                    lineTo(s * 0.21f, s * 0.66f)
                    close()
                }
                drawPath(tube, Color.White.copy(alpha = alpha), style = Fill)
                drawPath(tube, InkBlack.copy(alpha = alpha), style = Stroke(width = strokeThin))
                // Color drop at pipette tip
                drawCircle(PencilYellow.copy(alpha = alpha), s * 0.09f, Offset(s * 0.18f, s * 0.85f))
                drawCircle(InkBlack.copy(alpha = 0.7f * alpha), s * 0.09f, Offset(s * 0.18f, s * 0.85f), style = Stroke(strokeThin * 0.65f))
            }
        }
    }
}

private fun DrawScope.drawPhotonPaintBucket(
    s: Float,
    alpha: Float,
    splashColor: Color,
    showSecondDrop: Boolean,
) {
    val sw = (s * 0.085f).coerceAtLeast(1.3f)
    // Tilted bucket body
    val bucket = Path().apply {
        moveTo(s * 0.24f, s * 0.46f)
        lineTo(s * 0.55f, s * 0.17f)
        lineTo(s * 0.84f, s * 0.46f)
        lineTo(s * 0.53f, s * 0.75f)
        close()
    }
    drawPath(bucket, BucketFill.copy(alpha = alpha), style = Fill)
    drawPath(bucket, InkBlack.copy(alpha = alpha), style = Stroke(width = sw, join = StrokeJoin.Round))
    // Wire handle
    drawArc(
        color = InkNavy.copy(alpha = alpha),
        startAngle = 210f,
        sweepAngle = 120f,
        useCenter = false,
        topLeft = Offset(s * 0.32f, s * 0.08f),
        size = Size(s * 0.36f, s * 0.30f),
        style = Stroke(width = sw * 0.9f),
    )
    // Pouring paint stream & droplet
    val pour = Path().apply {
        moveTo(s * 0.24f, s * 0.46f)
        quadraticTo(s * 0.12f, s * 0.58f, s * 0.15f, s * 0.78f)
        quadraticTo(s * 0.20f, s * 0.89f, s * 0.27f, s * 0.78f)
        quadraticTo(s * 0.29f, s * 0.62f, s * 0.31f, s * 0.53f)
        close()
    }
    drawPath(pour, splashColor.copy(alpha = alpha), style = Fill)
    if (showSecondDrop) {
        drawCircle(CobaltBlue.copy(alpha = alpha), s * 0.11f, Offset(s * 0.76f, s * 0.78f))
        drawCircle(PencilYellow.copy(alpha = alpha), s * 0.08f, Offset(s * 0.56f, s * 0.84f))
    }
}

/**
 * Multi-color classic Photon desktop CAD toolbar action icons (File, Mirror, Stitch Grid, Zoom, etc.).
 */
@Composable
fun PhotonActionIcon(
    kind: PhotonActionIconKind,
    contentDescription: String? = null,
    size: Dp = 19.dp,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val alpha = if (enabled) 1f else 0.35f
    val semanticsMod = if (contentDescription != null) {
        Modifier.semantics {
            this.contentDescription = contentDescription
            this.role = Role.Image
        }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .then(semanticsMod)
            .size(size),
    ) {
        val w = this.size.width
        val h = this.size.height
        val s = minOf(w, h)
        val sw = (s * 0.085f).coerceAtLeast(1.3f)

        when (kind) {
            PhotonActionIconKind.NEW_CANVAS -> {
                val p = Path().apply {
                    moveTo(s * 0.22f, s * 0.12f)
                    lineTo(s * 0.62f, s * 0.12f)
                    lineTo(s * 0.80f, s * 0.30f)
                    lineTo(s * 0.80f, s * 0.88f)
                    lineTo(s * 0.22f, s * 0.88f)
                    close()
                }
                drawPath(p, Color.White.copy(alpha = alpha), style = Fill)
                drawPath(p, InkBlack.copy(alpha = alpha), style = Stroke(sw))
                drawLine(InkBlack.copy(alpha = alpha), Offset(s * 0.62f, s * 0.12f), Offset(s * 0.62f, s * 0.30f), sw)
                drawLine(InkBlack.copy(alpha = alpha), Offset(s * 0.62f, s * 0.30f), Offset(s * 0.80f, s * 0.30f), sw)
            }

            PhotonActionIconKind.OPEN_BMP -> {
                // Classic yellow open desktop folder
                val back = Path().apply {
                    moveTo(s * 0.12f, s * 0.26f)
                    lineTo(s * 0.42f, s * 0.26f)
                    lineTo(s * 0.50f, s * 0.36f)
                    lineTo(s * 0.82f, s * 0.36f)
                    lineTo(s * 0.82f, s * 0.78f)
                    lineTo(s * 0.12f, s * 0.78f)
                    close()
                }
                drawPath(back, FolderGold.copy(alpha = alpha), style = Fill)
                val front = Path().apply {
                    moveTo(s * 0.12f, s * 0.78f)
                    lineTo(s * 0.22f, s * 0.46f)
                    lineTo(s * 0.90f, s * 0.46f)
                    lineTo(s * 0.80f, s * 0.78f)
                    close()
                }
                drawPath(front, FolderYellow.copy(alpha = alpha), style = Fill)
                drawPath(back, InkBlack.copy(alpha = 0.75f * alpha), style = Stroke(sw * 0.85f))
                drawPath(front, InkBlack.copy(alpha = 0.85f * alpha), style = Stroke(sw * 0.85f))
            }

            PhotonActionIconKind.SAVE_BMP -> {
                // Classic cobalt 3.5" CAD floppy disk
                drawRoundRect(
                    color = CobaltBlue.copy(alpha = alpha),
                    topLeft = Offset(s * 0.14f, s * 0.14f),
                    size = Size(s * 0.72f, s * 0.72f),
                    cornerRadius = CornerRadius(s * 0.08f, s * 0.08f),
                )
                drawRect(Color.White.copy(alpha = alpha), Offset(s * 0.28f, s * 0.16f), Size(s * 0.40f, s * 0.24f))
                drawRect(InkNavy.copy(alpha = alpha), Offset(s * 0.54f, s * 0.19f), Size(s * 0.09f, s * 0.18f))
                drawRect(Color.White.copy(alpha = alpha), Offset(s * 0.24f, s * 0.50f), Size(s * 0.52f, s * 0.32f))
                drawLine(PencilRed.copy(alpha = alpha), Offset(s * 0.30f, s * 0.62f), Offset(s * 0.70f, s * 0.62f), sw * 0.9f)
                drawLine(CobaltBlue.copy(alpha = alpha), Offset(s * 0.30f, s * 0.73f), Offset(s * 0.62f, s * 0.73f), sw * 0.8f)
            }

            PhotonActionIconKind.IMPORT_OVERLAY -> {
                drawRect(Color.White.copy(alpha = alpha), Offset(s * 0.12f, s * 0.18f), Size(s * 0.66f, s * 0.58f))
                drawRect(InkNavy.copy(alpha = alpha), Offset(s * 0.12f, s * 0.18f), Size(s * 0.66f, s * 0.58f), style = Stroke(sw))
                val mtn = Path().apply {
                    moveTo(s * 0.16f, s * 0.72f)
                    lineTo(s * 0.36f, s * 0.44f)
                    lineTo(s * 0.52f, s * 0.60f)
                    lineTo(s * 0.64f, s * 0.48f)
                    lineTo(s * 0.74f, s * 0.72f)
                    close()
                }
                drawPath(mtn, SkyBlue.copy(alpha = alpha), style = Fill)
                drawCircle(FolderYellow.copy(alpha = alpha), s * 0.08f, Offset(s * 0.60f, s * 0.32f))
                // Green + badge bottom-right
                drawCircle(EmeraldOk.copy(alpha = alpha), s * 0.18f, Offset(s * 0.78f, s * 0.76f))
                drawLine(Color.White.copy(alpha = alpha), Offset(s * 0.70f, s * 0.76f), Offset(s * 0.86f, s * 0.76f), sw)
                drawLine(Color.White.copy(alpha = alpha), Offset(s * 0.78f, s * 0.68f), Offset(s * 0.78f, s * 0.84f), sw)
            }

            PhotonActionIconKind.UNDO -> {
                val p = Path().apply {
                    moveTo(s * 0.24f, s * 0.42f)
                    lineTo(s * 0.60f, s * 0.42f)
                    cubicTo(s * 0.84f, s * 0.42f, s * 0.84f, s * 0.78f, s * 0.58f, s * 0.78f)
                    lineTo(s * 0.36f, s * 0.78f)
                }
                drawPath(p, CobaltBlue.copy(alpha = alpha), style = Stroke(sw * 1.25f, cap = StrokeCap.Round))
                val head = Path().apply {
                    moveTo(s * 0.14f, s * 0.42f)
                    lineTo(s * 0.38f, s * 0.22f)
                    lineTo(s * 0.38f, s * 0.62f)
                    close()
                }
                drawPath(head, CobaltBlue.copy(alpha = alpha), style = Fill)
            }

            PhotonActionIconKind.REDO -> {
                val p = Path().apply {
                    moveTo(s * 0.76f, s * 0.42f)
                    lineTo(s * 0.40f, s * 0.42f)
                    cubicTo(s * 0.16f, s * 0.42f, s * 0.16f, s * 0.78f, s * 0.42f, s * 0.78f)
                    lineTo(s * 0.64f, s * 0.78f)
                }
                drawPath(p, CobaltBlue.copy(alpha = alpha), style = Stroke(sw * 1.25f, cap = StrokeCap.Round))
                val head = Path().apply {
                    moveTo(s * 0.86f, s * 0.42f)
                    lineTo(s * 0.62f, s * 0.22f)
                    lineTo(s * 0.62f, s * 0.62f)
                    close()
                }
                drawPath(head, CobaltBlue.copy(alpha = alpha), style = Fill)
            }

            PhotonActionIconKind.ZOOM_IN, PhotonActionIconKind.ZOOM_OUT, PhotonActionIconKind.ZOOM_FIT, PhotonActionIconKind.LOUPE -> {
                val c = Offset(s * 0.43f, s * 0.43f)
                val r = s * 0.28f
                drawCircle(SkyBlue.copy(alpha = 0.28f * alpha), r, c)
                drawCircle(InkNavy.copy(alpha = alpha), r, c, style = Stroke(sw * 1.05f))
                drawLine(InkBlack.copy(alpha = alpha), Offset(s * 0.64f, s * 0.64f), Offset(s * 0.87f, s * 0.87f), sw * 1.55f, StrokeCap.Round)
                when (kind) {
                    PhotonActionIconKind.ZOOM_IN -> {
                        drawLine(CobaltBlue.copy(alpha = alpha), Offset(c.x - r * 0.5f, c.y), Offset(c.x + r * 0.5f, c.y), sw)
                        drawLine(CobaltBlue.copy(alpha = alpha), Offset(c.x, c.y - r * 0.5f), Offset(c.x, c.y + r * 0.5f), sw)
                    }
                    PhotonActionIconKind.ZOOM_OUT -> {
                        drawLine(PencilRed.copy(alpha = alpha), Offset(c.x - r * 0.5f, c.y), Offset(c.x + r * 0.5f, c.y), sw)
                    }
                    PhotonActionIconKind.ZOOM_FIT -> {
                        drawRect(CobaltBlue.copy(alpha = alpha), Offset(c.x - r * 0.4f, c.y - r * 0.4f), Size(r * 0.8f, r * 0.8f), style = Stroke(sw * 0.8f))
                    }
                    else -> {
                        drawLine(PencilRed.copy(alpha = alpha), Offset(c.x - r * 0.45f, c.y), Offset(c.x + r * 0.45f, c.y), sw * 0.75f)
                        drawLine(PencilRed.copy(alpha = alpha), Offset(c.x, c.y - r * 0.45f), Offset(c.x, c.y + r * 0.45f), sw * 0.75f)
                    }
                }
            }

            PhotonActionIconKind.GUIDES_GRID -> {
                val pad = s * 0.14f
                val box = s - pad * 2f
                drawRect(Color.White.copy(alpha = alpha), Offset(pad, pad), Size(box, box))
                val step = box / 3f
                for (i in 1..2) {
                    drawLine(SkyBlue.copy(alpha = alpha), Offset(pad + step * i, pad), Offset(pad + step * i, pad + box), sw * 0.75f)
                    drawLine(SkyBlue.copy(alpha = alpha), Offset(pad, pad + step * i), Offset(pad + box, pad + step * i), sw * 0.75f)
                }
                drawLine(PencilRed.copy(alpha = alpha), Offset(w * 0.5f, pad), Offset(w * 0.5f, pad + box), sw * 0.85f)
                drawRect(InkNavy.copy(alpha = alpha), Offset(pad, pad), Size(box, box), style = Stroke(sw))
            }

            PhotonActionIconKind.PATTERNS -> {
                // Classic Photon stitch-matrix checkerboard icon (seen in top toolbar!)
                val pad = s * 0.14f
                val cell = (s - pad * 2f) / 4f
                for (ry in 0..3) {
                    for (rx in 0..3) {
                        val filled = (rx + ry) % 2 == 0
                        drawRect(
                            color = if (filled) CobaltBlue.copy(alpha = alpha) else Color.White.copy(alpha = alpha),
                            topLeft = Offset(pad + rx * cell, pad + ry * cell),
                            size = Size(cell, cell),
                        )
                    }
                }
                drawRect(InkNavy.copy(alpha = alpha), Offset(pad, pad), Size(cell * 4f, cell * 4f), style = Stroke(sw))
            }

            PhotonActionIconKind.LAYERS -> {
                val back = Path().apply {
                    moveTo(s * 0.14f, s * 0.62f); lineTo(s * 0.50f, s * 0.82f)
                    lineTo(s * 0.86f, s * 0.62f); lineTo(s * 0.50f, s * 0.44f); close()
                }
                drawPath(back, SkyBlue.copy(alpha = alpha), style = Fill)
                drawPath(back, InkNavy.copy(alpha = alpha), style = Stroke(sw * 0.85f))
                val front = Path().apply {
                    moveTo(s * 0.14f, s * 0.38f); lineTo(s * 0.50f, s * 0.58f)
                    lineTo(s * 0.86f, s * 0.38f); lineTo(s * 0.50f, s * 0.18f); close()
                }
                drawPath(front, Color.White.copy(alpha = alpha), style = Fill)
                drawPath(front, CobaltBlue.copy(alpha = alpha), style = Stroke(sw))
            }

            PhotonActionIconKind.MIRROR_H -> {
                // Signature Photon top-bar Horizontal Mirror (blue left triangle | white right triangle)
                drawLine(PencilRed.copy(alpha = alpha), Offset(w * 0.5f, s * 0.12f), Offset(w * 0.5f, s * 0.88f), sw)
                val leftTri = Path().apply {
                    moveTo(s * 0.42f, s * 0.22f); lineTo(s * 0.14f, s * 0.78f); lineTo(s * 0.42f, s * 0.78f); close()
                }
                val rightTri = Path().apply {
                    moveTo(s * 0.58f, s * 0.22f); lineTo(s * 0.86f, s * 0.78f); lineTo(s * 0.58f, s * 0.78f); close()
                }
                drawPath(leftTri, CobaltBlue.copy(alpha = alpha), style = Fill)
                drawPath(rightTri, Color.White.copy(alpha = alpha), style = Fill)
                drawPath(rightTri, CobaltBlue.copy(alpha = alpha), style = Stroke(sw * 0.9f))
            }

            PhotonActionIconKind.MIRROR_V -> {
                drawLine(PencilRed.copy(alpha = alpha), Offset(s * 0.12f, h * 0.5f), Offset(s * 0.88f, h * 0.5f), sw)
                val topTri = Path().apply {
                    moveTo(s * 0.22f, s * 0.42f); lineTo(s * 0.78f, s * 0.14f); lineTo(s * 0.78f, s * 0.42f); close()
                }
                val botTri = Path().apply {
                    moveTo(s * 0.22f, s * 0.58f); lineTo(s * 0.78f, s * 0.86f); lineTo(s * 0.78f, s * 0.58f); close()
                }
                drawPath(topTri, CobaltBlue.copy(alpha = alpha), style = Fill)
                drawPath(botTri, Color.White.copy(alpha = alpha), style = Fill)
                drawPath(botTri, CobaltBlue.copy(alpha = alpha), style = Stroke(sw * 0.9f))
            }

            PhotonActionIconKind.ROTATE_90 -> {
                drawArc(
                    color = CobaltBlue.copy(alpha = alpha),
                    startAngle = -60f,
                    sweepAngle = 265f,
                    useCenter = false,
                    topLeft = Offset(s * 0.18f, s * 0.18f),
                    size = Size(s * 0.64f, s * 0.64f),
                    style = Stroke(width = sw * 1.15f, cap = StrokeCap.Round),
                )
                val head = Path().apply {
                    moveTo(s * 0.76f, s * 0.14f)
                    lineTo(s * 0.84f, s * 0.40f)
                    lineTo(s * 0.58f, s * 0.34f)
                    close()
                }
                drawPath(head, CobaltBlue.copy(alpha = alpha), style = Fill)
            }

            PhotonActionIconKind.DUPLICATE -> {
                drawRect(BucketFill.copy(alpha = alpha), Offset(s * 0.14f, s * 0.14f), Size(s * 0.50f, s * 0.56f))
                drawRect(InkNavy.copy(alpha = alpha), Offset(s * 0.14f, s * 0.14f), Size(s * 0.50f, s * 0.56f), style = Stroke(sw * 0.9f))
                drawRect(Color.White.copy(alpha = alpha), Offset(s * 0.36f, s * 0.30f), Size(s * 0.50f, s * 0.56f))
                drawRect(CobaltBlue.copy(alpha = alpha), Offset(s * 0.36f, s * 0.30f), Size(s * 0.50f, s * 0.56f), style = Stroke(sw))
            }

            PhotonActionIconKind.FULL_AREA -> {
                val pad = s * 0.14f
                val box = s - pad * 2f
                val dash = PathEffect.dashPathEffect(floatArrayOf(s * 0.12f, s * 0.08f))
                drawRect(EmeraldOk.copy(alpha = 0.15f * alpha), Offset(pad, pad), Size(box, box))
                drawRect(InkNavy.copy(alpha = alpha), Offset(pad, pad), Size(box, box), style = Stroke(sw * 0.9f, pathEffect = dash))
                val c = s * 0.18f
                val col = EmeraldOk.copy(alpha = alpha)
                drawLine(col, Offset(pad, pad), Offset(pad + c, pad), sw * 1.2f)
                drawLine(col, Offset(pad, pad), Offset(pad, pad + c), sw * 1.2f)
                drawLine(col, Offset(w - pad, h - pad), Offset(w - pad - c, h - pad), sw * 1.2f)
                drawLine(col, Offset(w - pad, h - pad), Offset(w - pad, h - pad - c), sw * 1.2f)
            }

            PhotonActionIconKind.EXTEND_WIDTH -> {
                // Classic Photon blue horizontal ↔ dimension arrow
                val cy = h * 0.5f
                val col = CobaltBlue.copy(alpha = alpha)
                drawLine(col, Offset(s * 0.16f, cy), Offset(s * 0.84f, cy), sw * 1.2f)
                val l = Path().apply { moveTo(s * 0.10f, cy); lineTo(s * 0.30f, cy - s * 0.18f); lineTo(s * 0.30f, cy + s * 0.18f); close() }
                val r = Path().apply { moveTo(s * 0.90f, cy); lineTo(s * 0.70f, cy - s * 0.18f); lineTo(s * 0.70f, cy + s * 0.18f); close() }
                drawPath(l, col, style = Fill)
                drawPath(r, col, style = Fill)
            }

            PhotonActionIconKind.EXTEND_HEIGHT -> {
                // Classic Photon red vertical ↕ dimension arrow (just like bottom status bar!)
                val cx = w * 0.5f
                val col = PencilRed.copy(alpha = alpha)
                drawLine(col, Offset(cx, s * 0.16f), Offset(cx, s * 0.84f), sw * 1.2f)
                val t = Path().apply { moveTo(cx, s * 0.10f); lineTo(cx - s * 0.18f, s * 0.30f); lineTo(cx + s * 0.18f, s * 0.30f); close() }
                val b = Path().apply { moveTo(cx, s * 0.90f); lineTo(cx - s * 0.18f, s * 0.70f); lineTo(cx + s * 0.18f, s * 0.70f); close() }
                drawPath(t, col, style = Fill)
                drawPath(b, col, style = Fill)
            }

            PhotonActionIconKind.EXTEND_BOTH -> {
                val cx = w * 0.5f
                val cy = h * 0.5f
                drawLine(CobaltBlue.copy(alpha = alpha), Offset(s * 0.14f, cy), Offset(s * 0.86f, cy), sw * 1.1f)
                drawLine(PencilRed.copy(alpha = alpha), Offset(cx, s * 0.14f), Offset(cx, s * 0.86f), sw * 1.1f)
                drawRect(InkNavy.copy(alpha = alpha), Offset(s * 0.32f, s * 0.32f), Size(s * 0.36f, s * 0.36f), style = Stroke(sw * 0.8f))
            }

            PhotonActionIconKind.PROTECT_SHIELD -> {
                val p = Path().apply {
                    moveTo(s * 0.50f, s * 0.12f)
                    lineTo(s * 0.84f, s * 0.26f)
                    lineTo(s * 0.80f, s * 0.62f)
                    quadraticTo(s * 0.50f, s * 0.90f, s * 0.50f, s * 0.90f)
                    quadraticTo(s * 0.20f, s * 0.62f, s * 0.20f, s * 0.62f)
                    lineTo(s * 0.16f, s * 0.26f)
                    close()
                }
                drawPath(p, FolderYellow.copy(alpha = alpha), style = Fill)
                drawPath(p, FolderGold.copy(alpha = alpha), style = Stroke(sw))
            }

            PhotonActionIconKind.AI_SPARKLE -> {
                val p = Path().apply {
                    moveTo(s * 0.50f, s * 0.10f)
                    quadraticTo(s * 0.54f, s * 0.46f, s * 0.90f, s * 0.50f)
                    quadraticTo(s * 0.54f, s * 0.54f, s * 0.50f, s * 0.90f)
                    quadraticTo(s * 0.46f, s * 0.54f, s * 0.10f, s * 0.50f)
                    quadraticTo(s * 0.46f, s * 0.46f, s * 0.50f, s * 0.10f)
                    close()
                }
                drawPath(p, VioletAi.copy(alpha = alpha), style = Fill)
            }

            PhotonActionIconKind.SNAP_ANGLE -> {
                drawLine(InkNavy.copy(alpha = alpha), Offset(s * 0.16f, s * 0.80f), Offset(s * 0.84f, s * 0.80f), sw * 1.1f)
                drawLine(CobaltBlue.copy(alpha = alpha), Offset(s * 0.16f, s * 0.80f), Offset(s * 0.72f, s * 0.24f), sw * 1.1f)
                drawArc(
                    color = PencilRed.copy(alpha = alpha),
                    startAngle = -45f,
                    sweepAngle = 45f,
                    useCenter = false,
                    topLeft = Offset(s * 0.02f, s * 0.50f),
                    size = Size(s * 0.58f, s * 0.58f),
                    style = Stroke(sw),
                )
            }

            PhotonActionIconKind.VECTORIZE -> {
                // CorelDRAW-style Bézier curve with anchor nodes and tangent handle
                val p = Path().apply {
                    moveTo(s * 0.16f, s * 0.80f)
                    cubicTo(s * 0.16f, s * 0.24f, s * 0.84f, s * 0.76f, s * 0.84f, s * 0.20f)
                }
                drawLine(
                    color = SkyBlue.copy(alpha = alpha),
                    start = Offset(s * 0.16f, s * 0.80f),
                    end = Offset(s * 0.16f, s * 0.28f),
                    strokeWidth = sw * 0.75f,
                )
                drawLine(
                    color = SkyBlue.copy(alpha = alpha),
                    start = Offset(s * 0.84f, s * 0.20f),
                    end = Offset(s * 0.84f, s * 0.72f),
                    strokeWidth = sw * 0.75f,
                )
                drawPath(
                    path = p,
                    color = InkNavy.copy(alpha = alpha),
                    style = Stroke(width = sw * 1.25f, cap = StrokeCap.Round),
                )
                // Control handles (circles)
                drawCircle(VioletAi.copy(alpha = alpha), radius = s * 0.075f, center = Offset(s * 0.16f, s * 0.28f))
                drawCircle(VioletAi.copy(alpha = alpha), radius = s * 0.075f, center = Offset(s * 0.84f, s * 0.72f))
                // Square Bézier anchor nodes
                val ns = s * 0.16f
                drawRect(Color.White.copy(alpha = alpha), Offset(s * 0.16f - ns / 2f, s * 0.80f - ns / 2f), Size(ns, ns))
                drawRect(CobaltBlue.copy(alpha = alpha), Offset(s * 0.16f - ns / 2f, s * 0.80f - ns / 2f), Size(ns, ns), style = Stroke(sw * 0.9f))
                drawRect(Color.White.copy(alpha = alpha), Offset(s * 0.84f - ns / 2f, s * 0.20f - ns / 2f), Size(ns, ns))
                drawRect(CobaltBlue.copy(alpha = alpha), Offset(s * 0.84f - ns / 2f, s * 0.20f - ns / 2f), Size(ns, ns), style = Stroke(sw * 0.9f))
            }
        }
    }
}
