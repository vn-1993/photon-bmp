package com.example.ui.panels

import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.widget.ImageView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.i18n.tr
import com.example.library.RemoteDocsManager
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceMuted
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceVariant
import java.io.File

private data class ToolHelpInfo(
    val titleEs: String,
    val descriptionEs: String,
)

private fun toolHelpFor(toolId: String): ToolHelpInfo = when (toolId) {
    "select" -> ToolHelpInfo(
        "Seleccionar",
        "Toca cualquier figura o capa para moverla, redimensionarla, girarla, duplicarla o confirmarla sobre el lienzo. Con las flechas ±1 puedes ajustar píxel a píxel.",
    )
    "area" -> ToolHelpInfo(
        "Selección de Área",
        "Dibuja un rectángulo sobre una zona exacta para copiarla, recortarla o rellenarla. Incluye guías verdes y flechas de precisión para no fallar con el dedo.",
    )
    "pan" -> ToolHelpInfo(
        "Mover Lienzo",
        "Desplaza la vista sin dibujar accidentalmente. También puedes mover y hacer zoom hasta 80× con dos dedos en cualquier herramienta.",
    )
    "freehand" -> ToolHelpInfo(
        "Trazo / Lápiz",
        "Dibuja a mano alzada con precisión exacta de 8 bits (cero anti-aliasing). Ajusta el grosor desde el icono de ajustes.",
    )
    "line" -> ToolHelpInfo(
        "Línea Recta",
        "Traza líneas limpias de un punto a otro. Activa «Snap 15°» en grosor para bloquear ángulos horizontales, verticales o diagonales perfectas.",
    )
    "curve" -> ToolHelpInfo(
        "Curva Bézier",
        "Dibuja curvas suaves ajustando sus nodos de control antes de confirmar. Ideal para contornos orgánicos, siluetas y logotipos.",
    )
    "fill" -> ToolHelpInfo(
        "Bote de Pintura",
        "Rellena una región cerrada con el color activo o con un patrón. Usa doble confirmación para revisar el resultado antes de aplicarlo.",
    )
    "fill_color" -> ToolHelpInfo(
        "Reemplazar Color",
        "Cambia todos los píxeles de un mismo color en todo el diseño (o en la zona elegida) por el color activo, respetando los colores protegidos.",
    )
    "eyedropper" -> ToolHelpInfo(
        "Gotero",
        "Copia el color exacto de cualquier píxel del lienzo y lo convierte automáticamente en tu color activo.",
    )
    "contour" -> ToolHelpInfo(
        "Contorno",
        "Pinta un borde alrededor de un color usando otro color. Pasos: 1) mantén presionado el color 2 segundos y toca «Contorno de este color…», 2) elige el color del borde y el grosor (1–3 px), 3) en «Colores afectados» toca «Proteger» en los vecinos que no deben cambiar, y 4) revisa la vista previa y toca «Aplicar contorno». Los colores protegidos nunca se tocan.",
    )
    "rect" -> ToolHelpInfo(
        "Rectángulo",
        "Crea rectángulos editables con borde o rellenos. Al usarlo aparecen opciones rápidas para extender a todo lo alto, ancho o ambos.",
    )
    "ellipse" -> ToolHelpInfo(
        "Elipse / Círculo",
        "Dibuja óvalos y círculos exactos como capa editable antes de fijarlos al lienzo. Incluye guías verdes de alineación.",
    )
    "triangle" -> ToolHelpInfo(
        "Triángulo",
        "Crea triángulos escalables y rotables con borde exacto o relleno, respetando siempre tu paleta de 8 bits.",
    )
    "patterns" -> ToolHelpInfo(
        "Patrones",
        "Explora, edita o crea texturas repetibles (checkers, tramas, puntadas y motivos) para rellenar figuras y áreas.",
    )
    "layers" -> ToolHelpInfo(
        "Capas",
        "Administra las figuras e imágenes flotantes antes de fusionarlas al lienzo: oculta, bloquea, reordena o elimina cada capa.",
    )
    "stroke" -> ToolHelpInfo(
        "Grosor y Relleno",
        "Cambia el grosor en píxeles de las herramientas, alterna entre «Solo borde» y «Relleno: Sí», y activa el bloqueo de ángulos (Snap 15°).",
    )
    "perfection" -> ToolHelpInfo(
        "Perfección (Auto + Capas)",
        "Aplica limpieza automática (De-jag, ortogonales y colisiones) y separa el diseño en capas independientes por color con opacidad y cambio de fondo. Los colores protegidos no se modifican.",
    )
    "vectorize" -> ToolHelpInfo(
        "Vectorizar (PowerTRACE)",
        "Convierte imágenes o el lienzo actual en curvas Bézier limpias estilo CorelDRAW y permite exportar SVG o aplicarlas sin anti-aliasing.",
    )
    "crop" -> ToolHelpInfo(
        "Recortar Lienzo",
        "Ajusta visualmente los 4 bordes del lienzo o escribe las medidas exactas en píxeles para recortar tu diseño sin perder nitidez.",
    )
    "cleanup" -> ToolHelpInfo(
        "Refinar Bordes (De-jag)",
        "Elimina escalones irregulares en diagonales y curvas manteniendo intactas las líneas finas y la paleta exacta de 8 bits.",
    )
    "remove_knit" -> ToolHelpInfo(
        "Quitar pasadas y agujas",
        "Elimina filas (pasadas) o columnas (agujas) en banda exacta o distribuidas uniformemente uniendo el diseño sin costura.",
    )
    "double_mirror" -> ToolHelpInfo(
        "Doble espejo por color",
        "Copia un color ya quemado en el BMP desde las agujas centrales hacia los extremos (361–720 ◀ 1–360 y 721–1080 ▶ 1081–1440) respetando los demás colores y los colores protegidos.",
    )
    else -> ToolHelpInfo(
        "Ayuda de herramienta",
        "Mantén presionado cualquier botón de herramienta para ver su explicación rápida y demostración animada si está disponible.",
    )
}

/**
 * Diálogo de ayuda contextual al mantener presionada cualquier herramienta.
 * Muestra siempre la explicación clara y, si existe `docs/tools/<id>/demo.gif` en GitHub,
 * lo reproduce animado automáticamente.
 */
@Composable
fun ToolHelpDialog(
    toolId: String?,
    onDismiss: () -> Unit,
) {
    if (toolId == null) return
    val context = LocalContext.current
    val info = remember(toolId) { toolHelpFor(toolId) }

    var gifFile by remember(toolId) { mutableStateOf<File?>(null) }
    var checkingGif by remember(toolId) { mutableStateOf(true) }

    LaunchedEffect(toolId) {
        checkingGif = true
        gifFile = RemoteDocsManager.fetchToolGifFile(context, toolId)
        checkingGif = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurfaceElevated,
        shape = RoundedCornerShape(16.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = PhotonCyan,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = tr(info.titleEs),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = StudioOnSurface,
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = tr("Cerrar"), tint = StudioOnSurfaceMuted, modifier = Modifier.size(18.dp))
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = tr(info.descriptionEs),
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioOnSurface,
                )

                val file = gifFile
                if (file != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StudioSurfaceVariant,
                        border = BorderStroke(1.dp, StudioBorderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 240.dp),
                    ) {
                        AndroidView(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp, max = 240.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            factory = { ctx ->
                                ImageView(ctx).apply {
                                    scaleType = ImageView.ScaleType.FIT_CENTER
                                    adjustViewBounds = true
                                }
                            },
                            update = { imageView ->
                                runCatching {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                        val source = ImageDecoder.createSource(file)
                                        val drawable = ImageDecoder.decodeDrawable(source)
                                        imageView.setImageDrawable(drawable)
                                        if (drawable is AnimatedImageDrawable) {
                                            drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                                            drawable.start()
                                        }
                                    } else {
                                        val bmp = BitmapFactory.decodeFile(file.absolutePath)
                                        imageView.setImageBitmap(bmp)
                                    }
                                }
                            },
                        )
                    }
                } else if (checkingGif) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(StudioSurfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            color = PhotonCyan,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Entendido"), color = PhotonCyan, fontWeight = FontWeight.Bold)
            }
        },
    )
}
