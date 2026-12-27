package com.example.ui.panels

import android.content.Context
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.tr
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.StudioBorderAccent
import com.example.ui.theme.StudioOnPrimary
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceMuted
import com.example.ui.theme.StudioSurfaceElevated

enum class GuidedTourStep(
    val stepNumber: Int,
    val titleEs: String,
    val bodyEs: String,
    val actionHintEs: String,
) {
    HAMBURGER_MENU(
        stepNumber = 1,
        titleEs = "1/5 · Menú Principal (☰)",
        bodyEs = "Aquí encuentras Inicio y Recientes, Nuevo lienzo, Abrir, Guardar, Compresión masiva, Temas, Idioma, Manual/Tutorial (cuando están activos) y Acerca de.",
        actionHintEs = "Toca el ícono iluminado arriba a la izquierda",
    ),
    FLOATING_TOOLS(
        stepNumber = 2,
        titleEs = "2/5 · Herramientas (y ayuda al mantener presionado)",
        bodyEs = "Incluye dibujo, formas, Refinar Bordes, Vectorizar, Recortar y Capas. Arrástralo a cualquier lado o esquina: en esquina se abre en Modo Abanico y cada anillo gira de forma independiente con el dedo. Mantén presionada cualquier herramienta para ver su explicación y demo.",
        actionHintEs = "Toca el botón iluminado para probarlo",
    ),
    FLOATING_COLORS(
        stepNumber = 3,
        titleEs = "3/5 · Colores limpios (mantén presionado)",
        bodyEs = "Toca un color para pintar. Mantén presionado cualquier color para abrir su menú con número de índice (IDX), selector TOP2/EVO, protección y bloqueo de capas. También se pega a los 4 lados y 4 esquinas con 3 anillos giratorios independientes.",
        actionHintEs = "Toca la paleta iluminada para continuar",
    ),
    ZOOM_AND_GRID(
        stepNumber = 4,
        titleEs = "4/5 · Zoom 80× y Cuadrícula de Píxeles",
        bodyEs = "Pellizca la pantalla para acercar hasta 80× y ver cada píxel con líneas guía. Toca el porcentaje de zoom para encajar todo el diseño.",
        actionHintEs = "Toca el botón de Zoom iluminado",
    ),
    SAVE_EXPORT(
        stepNumber = 5,
        titleEs = "5/5 · Guardar / Exportar",
        bodyEs = "Guarda tu trabajo en BMP 8-bit exacto o comprimido sin pérdida (RLE8, hasta 85% más ligero). ¡Listo para crear!",
        actionHintEs = "Toca el botón Guardar o «¡Empezar!»",
    );

    fun next(): GuidedTourStep? = entries.getOrNull(ordinal + 1)
}

object GuidedTourPreferences {
    private const val PREFS = "photon_guided_tour_prefs"
    private const val KEY_SEEN_VERSION = "tour_seen_version"
    const val CURRENT_TOUR_VERSION = 28

    fun shouldAutoShow(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_SEEN_VERSION, 0) < CURRENT_TOUR_VERSION

    fun markCompleted(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_SEEN_VERSION, CURRENT_TOUR_VERSION)
            .apply()
    }
}

/**
 * Visita guiada interactiva paso a paso (Coach Marks con reflector real):
 * Oscurece el resto de la app, ilumina el botón objetivo y responde al toque real sobre ese botón
 * para que el usuario nuevo aprenda haciendo.
 */
@Composable
fun InteractiveTourOverlay(
    step: GuidedTourStep?,
    targetRect: Rect?,
    onTargetTapped: (GuidedTourStep) -> Unit,
    onSkip: () -> Unit,
) {
    if (step == null) return

    val pulse by rememberInfiniteTransition(label = "tour_pulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "tour_ring",
    )

    val paddedTarget = targetRect?.let { r ->
        val pad = 16f
        Rect(
            left = (r.left - pad).coerceAtLeast(4f),
            top = (r.top - pad).coerceAtLeast(4f),
            right = r.right + pad,
            bottom = r.bottom + pad,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("interactive_tour_overlay")
            .pointerInput(step, paddedTarget) {
                detectTapGestures { offset ->
                    if (paddedTarget != null && paddedTarget.contains(offset)) {
                        onTargetTapped(step)
                    }
                }
            },
    ) {
        // Scrim con recorte transparente real sobre el botón iluminado + halo pulsante
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen),
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.72f))
            if (paddedTarget != null) {
                val radius = CornerRadius(24f, 24f)
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(paddedTarget.left, paddedTarget.top),
                    size = Size(paddedTarget.width, paddedTarget.height),
                    cornerRadius = radius,
                    blendMode = BlendMode.Clear,
                )
                val ringExpand = 6f + pulse * 10f
                drawRoundRect(
                    color = PhotonCyan.copy(alpha = 0.95f - pulse * 0.35f),
                    topLeft = Offset(paddedTarget.left - ringExpand, paddedTarget.top - ringExpand),
                    size = Size(paddedTarget.width + ringExpand * 2f, paddedTarget.height + ringExpand * 2f),
                    cornerRadius = CornerRadius(28f + ringExpand, 28f + ringExpand),
                    style = Stroke(width = 4.5f),
                )
            }
        }

        // Tarjeta explicativa posicionada inteligentemente lejos del objetivo iluminado
        val placeAtBottom = (paddedTarget == null) || (paddedTarget.center.y < 700f)
        Surface(
            modifier = Modifier
                .align(if (placeAtBottom) Alignment.BottomCenter else Alignment.TopCenter)
                .fillMaxWidth()
                .padding(
                    horizontal = 16.dp,
                    vertical = if (placeAtBottom) 92.dp else 110.dp,
                ),
            shape = RoundedCornerShape(16.dp),
            color = StudioSurfaceElevated,
            border = BorderStroke(1.5.dp, StudioBorderAccent),
            shadowElevation = 20.dp,
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = tr(step.titleEs),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PhotonCyan,
                )
                Text(
                    text = tr(step.bodyEs),
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioOnSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.TouchApp,
                        contentDescription = null,
                        tint = PhotonEmerald,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = tr(step.actionHintEs),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = PhotonEmerald,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onSkip) {
                        Text(tr("Omitir guía"), color = StudioOnSurfaceMuted)
                    }
                    Button(
                        onClick = { onTargetTapped(step) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (step.next() == null) PhotonEmerald else PhotonCyan,
                            contentColor = StudioOnPrimary,
                        ),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(if (step.next() == null) tr("¡Empezar!") else tr("Siguiente"))
                    }
                }
            }
        }
    }
}
