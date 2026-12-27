package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.MirrorMode
import com.example.i18n.tr
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.CadPanelBrush
import com.example.ui.theme.PhotonActionIcon
import com.example.ui.theme.PhotonActionIconKind
import com.example.ui.theme.PhotonAmber
import com.example.ui.theme.PhotonAmberContainer
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonCyanContainer
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.PhotonLedGreen
import com.example.ui.theme.PhotonRose
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioOnSurface
import kotlin.math.roundToInt

/**
 * Barra superior minimalista y sin duplicados para móvil:
 * - Izquierda: Menú Hamburguesa (lápiz Photon + ☰), Deshacer, Rehacer y Zoom %.
 * - Derecha: Guardar / Exportar 💾.
 * Todas las demás funciones (Plantillas, Abrir, Galería, Importar, Vectorizar, Recortar,
 * Limpieza 1:1, Tema, Idioma, Acerca de) viven exclusivamente en el Menú Hamburguesa.
 */
@Composable
fun BoxScope.PicsArtTopBar(
    state: StudioUiState,
    viewModel: StudioViewModel,
    onOpenBmpClick: () -> Unit,
    onImportOverlayClick: () -> Unit,
    onConvertClick: () -> Unit,
    onSaveBmpClick: () -> Unit,
    onGalleryClick: () -> Unit = {},
    onMenuBounds: (Rect) -> Unit = {},
    onZoomBounds: (Rect) -> Unit = {},
    onSaveBounds: (Rect) -> Unit = {},
) {
    Column(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CadPanelBrush)
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Izquierda: Botón Menú Hamburguesa + Deshacer + Rehacer + Zoom %
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(
                        modifier = Modifier
                            .height(34.dp)
                            .onGloballyPositioned { onMenuBounds(it.boundsInRoot()) }
                            .testTag("btn_open_studio_menu")
                            .clip(RoundedCornerShape(7.dp))
                            .clickable { viewModel.setShowStudioMenu(true) },
                        shape = RoundedCornerShape(7.dp),
                        color = StudioBackground,
                        border = BorderStroke(1.dp, PhotonCyan.copy(alpha = 0.7f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_photon_logo),
                                contentDescription = stringResource(R.string.app_name),
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                contentDescription = tr("Menú"),
                                tint = PhotonCyan,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = { viewModel.undo() },
                        enabled = state.canUndo,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("btn_undo"),
                    ) {
                        PhotonActionIcon(
                            kind = PhotonActionIconKind.UNDO,
                            contentDescription = stringResource(R.string.action_undo),
                            size = 19.dp,
                            enabled = state.canUndo,
                        )
                    }
                    IconButton(
                        onClick = { viewModel.redo() },
                        enabled = state.canRedo,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("btn_redo"),
                    ) {
                        PhotonActionIcon(
                            kind = PhotonActionIconKind.REDO,
                            contentDescription = stringResource(R.string.action_redo),
                            size = 19.dp,
                            enabled = state.canRedo,
                        )
                    }

                    // Chip de Zoom / Ajustar a pantalla
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .onGloballyPositioned { onZoomBounds(it.boundsInRoot()) }
                            .testTag("btn_zoom_fit")
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { viewModel.fitToScreen() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = StudioBackground,
                            border = BorderStroke(1.dp, StudioBorder),
                        ) {
                            Text(
                                text = "${(state.zoom * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = PhotonCyan,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                // Derecha: Botón único y claro de Guardar / Exportar
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .onGloballyPositioned { onSaveBounds(it.boundsInRoot()) }
                        .testTag("btn_convert_dis")
                        .clip(RoundedCornerShape(7.dp))
                        .clickable(onClick = onConvertClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = PhotonCyanContainer,
                        border = BorderStroke(1.dp, PhotonCyan),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "💾",
                                style = MaterialTheme.typography.bodyMedium,
                                color = StudioOnSurface,
                            )
                            Text(
                                text = tr("Guardar"),
                                style = MaterialTheme.typography.labelMedium,
                                color = PhotonCyan,
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = StudioBorder)
        }

        // Tira compacta de telemetría CAD (agujas × pasadas | X,Y | espejo | protegidos)
        Row(
            modifier = Modifier
                .padding(start = 8.dp, end = 64.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            val hudShape = RoundedCornerShape(4.dp)
            Row(
                modifier = Modifier
                    .clip(hudShape)
                    .background(CadPanelBrush)
                    .border(1.dp, StudioBorder, hudShape)
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(PhotonLedGreen),
                )
                Text(
                    text = "↔${state.canvasWidth}",
                    style = MaterialTheme.typography.labelSmall,
                    color = PhotonCyan,
                )
                Text(
                    text = "↕${state.canvasHeight}",
                    style = MaterialTheme.typography.labelSmall,
                    color = PhotonRose,
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(10.dp)
                        .background(StudioBorder),
                )
                Text(
                    text = "${state.pointerX},${state.pointerY}",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioOnSurface,
                )
                val agLabel = tr("ag")
                val pasLabel = tr("pas")
                val persistentMeasure = state.persistentNeedlesCourses?.let { (ag, pas) ->
                    val base = "↔$ag $agLabel × ↕$pas $pasLabel"
                    val extra = state.persistentLineExtra
                    if (extra != null) "$base · $extra" else base
                }
                val measure = persistentMeasure ?: state.measureText
                if (measure != null) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(10.dp)
                            .background(StudioBorder),
                    )
                    Text(
                        text = measure,
                        style = MaterialTheme.typography.labelSmall,
                        color = PhotonEmerald,
                    )
                }
            }

            if (state.mirrorMode != MirrorMode.NONE) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(PhotonCyanContainer)
                        .border(1.dp, PhotonCyan, RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 2.5.dp),
                ) {
                    Text(
                        text = if (state.mirrorMode == MirrorMode.CYLINDER) "720|720" else "360|360",
                        style = MaterialTheme.typography.labelSmall,
                        color = PhotonCyan,
                    )
                }
            }

            if (state.protectedColors.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(PhotonAmberContainer)
                        .border(1.dp, PhotonAmber, RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 2.5.dp),
                ) {
                    Text(
                        text = "PROT ${state.protectedColors.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = PhotonAmber,
                    )
                }
            }
        }
    }
}
