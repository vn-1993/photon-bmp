package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.tr
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.CanvasBackdropPreset
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonCyanContainer
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceMuted
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceVariant
import com.example.ui.theme.StudioThemePreset

/**
 * Diálogo de **Apariencia y Tema del Estudio**:
 * Permite personalizar el tema visual (Claro CAD, Oscuro Photoshop, Medianoche, Gris Neutro),
 * el color de fondo alrededor del lienzo y las cuadrículas (mesa de trabajo y cuadrícula de píxeles estilo Paint).
 */
@Composable
fun AppearanceDialog(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    if (!state.showAppearanceDialog) return
    val context = LocalContext.current
    val cfg = state.appearance

    AlertDialog(
        onDismissRequest = { viewModel.setShowAppearanceDialog(false) },
        containerColor = StudioSurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.testTag("appearance_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Filled.Palette, contentDescription = null, tint = PhotonCyan)
                Text(
                    text = tr("Apariencia y Tema"),
                    style = MaterialTheme.typography.titleLarge,
                    color = StudioOnSurface,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = tr("TEMA DEL ESTUDIO"),
                    style = MaterialTheme.typography.labelSmall,
                    color = PhotonCyan,
                    fontWeight = FontWeight.Bold,
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (preset in StudioThemePreset.entries) {
                        val sel = cfg.theme == preset
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (sel) PhotonCyanContainer else StudioSurfaceVariant)
                                .border(
                                    width = if (sel) 1.6.dp else 1.dp,
                                    color = if (sel) PhotonCyan else StudioBorderSubtle,
                                    shape = RoundedCornerShape(9.dp),
                                )
                                .clickable {
                                    viewModel.updateAppearance(context) { it.copy(theme = preset) }
                                }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(preset.defaultBackdrop)
                                    .border(1.5.dp, StudioBorder, CircleShape),
                            )
                            Text(
                                text = tr(preset.label),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                color = StudioOnSurface,
                                modifier = Modifier.weight(1f),
                            )
                            if (sel) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = PhotonCyan, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                HorizontalDivider(color = StudioBorderSubtle)

                Text(
                    text = tr("FONDO ALREDEDOR DEL LIENZO"),
                    style = MaterialTheme.typography.labelSmall,
                    color = PhotonCyan,
                    fontWeight = FontWeight.Bold,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (bp in CanvasBackdropPreset.entries) {
                        val sel = cfg.backdrop == bp
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    viewModel.updateAppearance(context) { it.copy(backdrop = bp) }
                                }
                                .padding(4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(bp.color ?: cfg.theme.defaultBackdrop)
                                    .border(
                                        width = if (sel) 2.5.dp else 1.dp,
                                        color = if (sel) PhotonCyan else StudioBorder,
                                        shape = CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (sel) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = if ((bp.color ?: cfg.theme.defaultBackdrop) == Color.White) Color.Black else Color.White,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Text(
                                text = tr(bp.label),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sel) PhotonCyan else StudioOnSurfaceMuted,
                            )
                        }
                    }
                }

                HorizontalDivider(color = StudioBorderSubtle)

                // Cuadrícula de píxeles estilo Paint / Photoshop
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Cuadrícula de Píxeles"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = StudioOnSurface,
                        )
                        Text(
                            text = tr("Líneas entre cada píxel al hacer zoom (como Paint / Photoshop)"),
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioOnSurfaceMuted,
                        )
                    }
                    Switch(
                        checked = cfg.showPixelGrid,
                        onCheckedChange = { checked ->
                            viewModel.updateAppearance(context) { it.copy(showPixelGrid = checked) }
                        },
                    )
                }

                // Cuadrícula de fondo de la mesa de trabajo
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Cuadrícula de mesa CAD"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = StudioOnSurface,
                        )
                        Text(
                            text = tr("Rejilla sutil sobre el fondo fuera del BMP"),
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioOnSurfaceMuted,
                        )
                    }
                    Switch(
                        checked = cfg.showDraftingGrid,
                        onCheckedChange = { checked ->
                            viewModel.updateAppearance(context) { it.copy(showDraftingGrid = checked) }
                        },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { viewModel.setShowAppearanceDialog(false) }) {
                Text(tr("Listo"), color = PhotonCyan, fontWeight = FontWeight.Bold)
            }
        },
    )
}
