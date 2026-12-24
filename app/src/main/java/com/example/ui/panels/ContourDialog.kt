package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.PhotonPalette
import com.example.i18n.tr
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.PhotonAmber
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderAccent
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioOnPrimary
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceMuted
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceVariant

/**
 * Modal de CONTORNO (v6; corregido en v7): se abre desde la herramienta
 * «Contorno» del botón flotante (tocando el color objetivo en el lienzo) o
 * desde el menú de un color. El borde de las regiones del color OBJETIVO se
 * pinta con OTRO color (el COLOR DEL CONTORNO, elegido en el modal). Arriba,
 * el preview ocupa la mitad de la pantalla (con zoom) y se actualiza al
 * cambiar el color del contorno, el grosor o la protección; abajo, la lista
 * de colores afectados con su botón de protección.
 */
@Composable
fun ContourDialog(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    val cu = state.contourUi ?: return
    val target = PhotonPalette.colorForIndex(cu.targetIdx)
    val contourColor = PhotonPalette.colorForIndex(cu.contourIdx)
    val paletteColors = if (state.paletteMode == com.example.engine.PaletteMode.EVO) {
        PhotonPalette.ALL_COLORS
    } else {
        PhotonPalette.TOP2_COLORS
    }

    Dialog(
        onDismissRequest = { viewModel.dismissContourDialog() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.97f)
                .fillMaxHeight(0.96f)
                .testTag("contour_dialog"),
            shape = RoundedCornerShape(12.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorderAccent),
            shadowElevation = 20.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Encabezado: color objetivo
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioSurfaceElevated)
                        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(target.composeColor)
                                .border(1.5.dp, StudioOnSurface.copy(alpha = 0.75f), RoundedCornerShape(6.dp)),
                        )
                        Text(
                            text = "→",
                            style = MaterialTheme.typography.titleLarge,
                            color = PhotonCyan,
                        )
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(contourColor.composeColor)
                                .border(1.5.dp, PhotonCyan, RoundedCornerShape(6.dp)),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Contorno de ${target.name} · IDX ${target.idx}",
                                style = MaterialTheme.typography.titleLarge,
                                color = StudioOnSurface,
                            )
                            Text(
                                text = "Su borde se pinta con ${contourColor.name} · IDX ${contourColor.idx} sobre los colores vecinos, salvo los protegidos",
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioOnSurfaceMuted,
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.dismissContourDialog() }) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar", tint = StudioOnSurfaceMuted)
                    }
                }

                if (cu.working) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = PhotonCyan)
                }

                HorizontalDivider(color = StudioBorderSubtle)

                // PREVIEW: mitad de la pantalla, con zoom
                val preview = cu.previewBitmap
                if (preview != null) {
                    ZoomableBitmapPreview(
                        bitmap = preview,
                        previewKey = "contour_${cu.targetIdx}",
                        contentDescription = "Vista previa del contorno",
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(tr("Calculando vista previa…"), color = StudioOnSurfaceMuted)
                    }
                }

                HorizontalDivider(color = StudioBorderSubtle)

                // Controles + colores afectados: otra mitad, deslizable
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // v7: COLOR DEL CONTORNO — el borde se pinta con ESTE color (otro, no el objetivo)
                    Text(
                        text = tr("COLOR DEL CONTORNO"),
                        style = MaterialTheme.typography.titleSmall,
                        color = PhotonCyan,
                    )
                    Text(
                        text = "El borde de ${target.name} se pinta con el color que elijas aquí. " +
                            "No puede ser el mismo color objetivo (marcado con borde rojo).",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioOnSurfaceMuted,
                    )
                    for (rowColors in paletteColors.chunked(7)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            for (pc in rowColors) {
                                val isTarget = pc.idx == cu.targetIdx
                                val isContour = pc.idx == cu.contourIdx
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(pc.composeColor.copy(alpha = if (isTarget) 0.35f else 1f))
                                        .border(
                                            width = if (isContour || isTarget) 2.5.dp else 1.dp,
                                            color = when {
                                                isContour -> PhotonCyan
                                                isTarget -> MaterialTheme.colorScheme.error
                                                else -> StudioBorder
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                        )
                                        .clickable(enabled = !cu.working) { viewModel.setContourColor(pc.idx) }
                                        .testTag("btn_contour_color_${pc.idx}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isContour) {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = "Color del contorno",
                                            tint = StudioOnSurface,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                            repeat(7 - rowColors.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    Text(
                        text = "Contorno: ${contourColor.name} · IDX ${contourColor.idx}",
                        style = MaterialTheme.typography.labelMedium,
                        color = StudioOnSurface,
                    )

                    // Grosor del contorno
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = tr("GROSOR"),
                            style = MaterialTheme.typography.titleSmall,
                            color = PhotonCyan,
                            modifier = Modifier.weight(1f),
                        )
                        for (t in 1..3) {
                            val sel = cu.thickness == t
                            Button(
                                onClick = { viewModel.setContourThickness(t) },
                                enabled = !cu.working,
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (sel) PhotonCyan else StudioSurfaceVariant,
                                    contentColor = if (sel) StudioOnPrimary else StudioOnSurface,
                                ),
                                modifier = Modifier.testTag("btn_contour_thickness_$t"),
                            ) {
                                Text("${t}px")
                            }
                        }
                    }

                    val visibleAffected = cu.affectedColors.filter { it != cu.contourIdx && it != cu.targetIdx }
                    Text(
                        text = "COLORES QUE SE VERÁN AFECTADOS (${visibleAffected.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = PhotonCyan,
                    )
                    Text(
                        text = "Toca «Proteger» en los colores que el contorno NO debe tocar. " +
                            "El preview de arriba se actualiza y puedes hacerle zoom para ver cómo va quedando.",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioOnSurfaceMuted,
                    )

                    if (visibleAffected.isEmpty() && !cu.working) {
                        Text(
                            text = "Este color no toca a ningún otro color en el BMP (sin vecinos).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StudioOnSurfaceMuted,
                        )
                    }
                    for (affIdx in visibleAffected) {
                        val affColor = PhotonPalette.colorForIndex(affIdx)
                        val isProt = affIdx in cu.protectedInModal
                        val px = cu.changedByColor[affIdx] ?: 0
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = StudioSurfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (isProt) PhotonAmber else StudioBorder,
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(affColor.composeColor)
                                        .border(1.dp, StudioBorder, RoundedCornerShape(6.dp)),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${affColor.name} · idx ${affColor.idx}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = StudioOnSurface,
                                    )
                                    Text(
                                        text = if (isProt) {
                                            tr("Protegido: el contorno no lo toca")
                                        } else {
                                            tr("Se tocarían $px píxeles")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isProt) PhotonAmber else StudioOnSurfaceMuted,
                                    )
                                }
                                Button(
                                    onClick = { viewModel.toggleContourProtection(affIdx) },
                                    enabled = !cu.working,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isProt) StudioSurfaceElevated else PhotonAmber,
                                        contentColor = if (isProt) StudioOnSurface else StudioOnPrimary,
                                    ),
                                    modifier = Modifier.testTag("btn_contour_protect_$affIdx"),
                                ) {
                                    Icon(
                                        imageVector = if (isProt) Icons.Filled.LockOpen else Icons.Filled.Shield,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isProt) tr("Quitar protección") else tr("Proteger"))
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                }

                HorizontalDivider(color = StudioBorder)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { viewModel.dismissContourDialog() },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, StudioBorder),
                    ) {
                        Text(tr("Cancelar"), color = StudioOnSurfaceMuted)
                    }
                    Button(
                        onClick = { viewModel.applyContour() },
                        enabled = !cu.working && cu.totalChanged > 0,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PhotonEmerald,
                            contentColor = StudioOnPrimary,
                        ),
                        modifier = Modifier
                            .weight(1.5f)
                            .testTag("btn_apply_contour"),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("Aplicar contorno (${cu.totalChanged} px)"))
                    }
                }
            }
        }
    }
}
