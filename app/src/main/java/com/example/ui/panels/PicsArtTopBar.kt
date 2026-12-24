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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.MirrorMode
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
import com.example.ui.theme.PhotonFuchsia
import com.example.ui.theme.PhotonLedGreen
import com.example.ui.theme.PhotonMagentaContainer
import com.example.ui.theme.PhotonRose
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceMuted
import kotlin.math.roundToInt

/**
 * Classic Santoni Photon CAD styled top studio bar for compact/phone screens:
 * Photon logo + Undo/Redo + Zoom chip on left; Folder Open, Import and the 💾 Save hub on right
 * (the hub asks: convertir a DIS, guardar el diseño en SDI, or guardar BMP clásico),
 * plus a crisp Photon CAD telemetry strip underneath.
 * [onSaveBmpClick] se conserva en la firma por compatibilidad; el guardado clásico
 * ahora se lanza desde el hub de guardado en StudioScreen.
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
) {
    Column(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth(),
    ) {
        // Crisp classic silver Photon toolbar chrome
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CadPanelBrush)
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Left: Mini Photon emblem + Undo / Redo + Compact Zoom/Fit chip
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_photon_logo),
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier
                            .padding(start = 2.dp, end = 1.dp)
                            .size(26.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .border(1.dp, StudioBorder, RoundedCornerShape(5.dp))
                            .clickable { viewModel.setShowHomeScreen(true) }
                            .testTag("btn_open_home_templates"),
                    )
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

                    // Zoom / Fit-to-screen chip
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("btn_zoom_fit")
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { viewModel.fitToScreen() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = StudioBackground,
                            border = BorderStroke(1.dp, StudioBorder),
                        ) {
                            Text(
                                text = "${(state.zoom * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = PhotonCyan,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                // Right: Language, Gallery, Folder Open, Import Overlay, 💾 Save hub (todos caben en 360dp+)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    // 🌐 Selector instantáneo de idioma (8 idiomas textiles)
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("btn_language")
                            .clip(RoundedCornerShape(5.dp))
                            .clickable { viewModel.setShowLanguageDialog(true) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = StudioBackground,
                            border = BorderStroke(1.dp, StudioBorder),
                        ) {
                            Text(
                                text = state.effectiveLanguage.flag,
                                style = MaterialTheme.typography.bodyLarge,
                                color = StudioOnSurface,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp),
                            )
                        }
                    }
                    // 🖼️ Galería v5: carpeta base + fotos del equipo, recientes primero
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("btn_gallery")
                            .clip(RoundedCornerShape(5.dp))
                            .clickable(onClick = onGalleryClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = StudioBackground,
                            border = BorderStroke(1.dp, StudioBorder),
                        ) {
                            Text(
                                text = "🖼️",
                                style = MaterialTheme.typography.bodyLarge,
                                color = StudioOnSurface,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenBmpClick,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("btn_open_bmp"),
                    ) {
                        PhotonActionIcon(
                            kind = PhotonActionIconKind.OPEN_BMP,
                            contentDescription = stringResource(R.string.action_open_bmp),
                            size = 20.dp,
                        )
                    }
                    IconButton(
                        onClick = onImportOverlayClick,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("btn_import_overlay"),
                    ) {
                        PhotonActionIcon(
                            kind = PhotonActionIconKind.IMPORT_OVERLAY,
                            contentDescription = "Importar encima",
                            size = 20.dp,
                        )
                    }

                    // 💾 Centro de guardado: pregunta si convertir a DIS,
                    // guardar el diseño actual en SDI o guardar el BMP clásico
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("btn_convert_dis")
                            .clip(RoundedCornerShape(5.dp))
                            .clickable(onClick = onConvertClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = PhotonCyanContainer,
                            border = BorderStroke(1.dp, PhotonCyan),
                        ) {
                            Text(
                                text = "💾",
                                style = MaterialTheme.typography.bodyLarge,
                                color = StudioOnSurface,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = StudioBorder)
        }

        // Compact classic Photon CAD telemetry strip tucked neatly top-left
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
                val measure = state.measureText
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
