package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.i18n.tr
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.PhotonAmber
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonCyanContainer
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.PhotonRose
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioOnPrimary
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceMuted
import com.example.ui.theme.StudioSurfaceElevated
import com.example.update.GitHubUpdateManager
import java.util.Locale

/**
 * Diálogo de actualización OTA vía GitHub Releases (`vn-1993/photon-bmp`).
 * Muestra versión disponible, notas del release, descarga con barra de progreso
 * y manejo guiado del permiso de instalación en Android 8+.
 */
@Composable
fun GitHubUpdateDialog(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    val upd = state.updateUi ?: return
    val context = LocalContext.current
    val release = upd.release

    AlertDialog(
        onDismissRequest = { if (!upd.downloading) viewModel.dismissUpdateDialog() },
        containerColor = StudioSurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.testTag("github_update_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.SystemUpdate,
                    contentDescription = null,
                    tint = PhotonCyan,
                    modifier = Modifier.size(22.dp),
                )
                Column {
                    Text(
                        text = tr("Nueva actualización disponible"),
                        style = MaterialTheme.typography.titleLarge,
                        color = StudioOnSurface,
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} → ${release.tagName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = PhotonEmerald,
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (release.title.isNotBlank() && release.title != release.tagName) {
                    Text(
                        text = release.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = StudioOnSurface,
                    )
                }

                val notes = release.releaseNotes.ifBlank {
                    "Nueva versión publicada en GitHub (${GitHubUpdateManager.GITHUB_OWNER}/${GitHubUpdateManager.GITHUB_REPO})."
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 180.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioBackground)
                        .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp),
                ) {
                    Text(
                        text = notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioOnSurfaceMuted,
                    )
                }

                if (release.apkSizeBytes > 0L) {
                    Text(
                        text = "Archivo: ${release.apkFileName ?: "PhotonBMP.apk"} · ${formatMb(release.apkSizeBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioOnSurfaceMuted,
                    )
                }

                if (upd.downloading) {
                    val hasTotal = upd.totalBytes > 0L
                    val progress = if (hasTotal) {
                        (upd.downloadedBytes.toFloat() / upd.totalBytes.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (hasTotal) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth(),
                                color = PhotonCyan,
                            )
                            Text(
                                text = "${tr("Descargando…")} ${formatMb(upd.downloadedBytes)} / ${formatMb(upd.totalBytes)} (${(progress * 100).toInt()}%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = PhotonCyan,
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = PhotonCyan,
                            )
                            Text(
                                text = "${tr("Descargando…")} ${formatMb(upd.downloadedBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PhotonCyan,
                            )
                        }
                    }
                }

                if (upd.needsInstallPermission) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(PhotonCyanContainer)
                            .border(1.dp, PhotonAmber, RoundedCornerShape(8.dp))
                            .padding(8.dp),
                    ) {
                        Text(
                            text = tr("APK descargado. Activa «Permitir desde esta fuente» para Photon BMP y luego toca «Instalar ahora»."),
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioOnSurface,
                        )
                    }
                }

                if (upd.errorMessage != null) {
                    Text(
                        text = upd.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = PhotonRose,
                    )
                }
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                when {
                    upd.needsInstallPermission -> {
                        Button(
                            onClick = { GitHubUpdateManager.openInstallPermissionSettings(context) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PhotonAmber,
                                contentColor = StudioOnPrimary,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("Permitir instalación"))
                        }
                        Button(
                            onClick = { viewModel.installDownloadedUpdate(context) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PhotonEmerald,
                                contentColor = StudioOnPrimary,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(tr("Instalar ahora"))
                        }
                    }

                    upd.downloadedApkPath != null && !upd.downloading -> {
                        Button(
                            onClick = { viewModel.installDownloadedUpdate(context) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PhotonEmerald,
                                contentColor = StudioOnPrimary,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(tr("Instalar APK descargado"))
                        }
                    }

                    else -> {
                        Button(
                            onClick = { viewModel.downloadAndInstallUpdate(context) },
                            enabled = !upd.downloading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PhotonEmerald,
                                contentColor = StudioOnPrimary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_download_update"),
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (release.apkDownloadUrl != null) tr("Descargar e instalar")
                                else tr("Ver release en GitHub")
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = { GitHubUpdateManager.openReleasesInBrowser(context, release.htmlUrl) },
                        border = BorderStroke(1.dp, StudioBorder),
                    ) {
                        Icon(
                            Icons.Filled.OpenInBrowser,
                            contentDescription = null,
                            tint = PhotonCyan,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("GitHub", color = PhotonCyan)
                    }
                    TextButton(onClick = { viewModel.dismissUpdateDialog() }) {
                        Text(
                            text = if (upd.downloading) tr("Cancelar") else tr("Más tarde"),
                            color = StudioOnSurfaceMuted,
                        )
                    }
                }
            }
        },
        dismissButton = {},
    )
}

private fun formatMb(bytes: Long): String =
    String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
