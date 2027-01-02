package com.example.ui.panels

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.engine.MirrorMode
import com.example.i18n.tr
import com.example.library.RemoteDocsManager
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.PhotonAmber
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.PhotonFuchsia
import com.example.ui.theme.PhotonMagenta
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderAccent
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceMuted
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceVariant

/**
 * Menú principal minimalista (reducido y limpio):
 * Las herramientas de dibujo y edición pro viven en el menú flotante en pantalla.
 * `Manual de usuario` y `Video tutorial` aparecen automáticamente solo cuando
 * tienen un enlace configurado en `docs/links.json` en GitHub.
 */
@Composable
fun StudioMenuDialog(
    state: StudioUiState,
    viewModel: StudioViewModel,
    onOpenBmpClick: () -> Unit,
    onImportOverlayClick: () -> Unit,
    onSaveHubClick: () -> Unit,
    onGalleryClick: () -> Unit = {},
    onStartGuidedTour: () -> Unit = {},
    onPerfectionClick: () -> Unit = {},
    onBatchCompressClick: () -> Unit = {},
    onCloudStorageClick: () -> Unit = {},
) {
    if (!state.showStudioMenu) return
    val context = LocalContext.current
    var expandedInfoId by remember { mutableStateOf<String?>(null) }
    var docLinks by remember { mutableStateOf(RemoteDocsManager.getCachedLinks(context)) }

    LaunchedEffect(state.showStudioMenu) {
        docLinks = RemoteDocsManager.fetchLinks(context)
    }

    Dialog(
        onDismissRequest = { viewModel.setShowStudioMenu(false) },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .fillMaxHeight(0.88f)
                .testTag("studio_menu_dialog"),
            shape = RoundedCornerShape(18.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorderAccent),
            shadowElevation = 24.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Encabezado compacto con nuevo ícono del lápiz
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioSurfaceElevated)
                        .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_photon_logo),
                            contentDescription = "Photon BMP",
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, StudioBorder, RoundedCornerShape(8.dp)),
                        )
                        Column {
                            Text(
                                text = "Photon BMP · v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = StudioOnSurface,
                            )
                            Text(
                                text = "${state.canvasWidth}×${state.canvasHeight} px",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioOnSurfaceMuted,
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.setShowStudioMenu(false) }) {
                        Icon(Icons.Filled.Close, contentDescription = tr("Cerrar"), tint = StudioOnSurfaceMuted)
                    }
                }

                state.courseColorStats?.let { stats ->
                    Surface(
                        color = PhotonCyan.copy(alpha = 0.08f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "${tr("Colores en diseño")}: ${stats.totalUniqueColors} · ${tr("Máx. por fila")}: ${stats.maxColorsInSingleRow} (Y=${stats.busiestRowY})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = PhotonCyan,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                }

                HorizontalDivider(color = StudioBorderSubtle)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    MenuSectionTitle(tr("ARCHIVO"))
                    MenuOptionCard(
                        id = "home",
                        title = tr("Inicio · Galería y Recientes"),
                        info = tr("Vuelve a la pantalla principal con tu galería local, filtros por tipo y últimos trabajos."),
                        icon = Icons.Filled.Home,
                        accent = PhotonCyan,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.setShowStudioMenu(false)
                            viewModel.setShowHomeScreen(true)
                        },
                    )
                    MenuOptionCard(
                        id = "new",
                        title = tr("Nuevo Lienzo"),
                        info = tr("Crea un BMP 8-bit exacto desde cero eligiendo el ancho y alto en píxeles."),
                        icon = Icons.Filled.AddBox,
                        accent = PhotonEmerald,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.setShowStudioMenu(false)
                            viewModel.setShowNewDialog(true)
                        },
                    )
                    MenuOptionCard(
                        id = "open",
                        title = tr("Abrir BMP / Imagen"),
                        info = tr("Abre cualquier BMP 8-bit sin pérdida (estándar o RLE8) o convierte una imagen JPG/PNG a paleta exacta."),
                        icon = Icons.Filled.FolderOpen,
                        accent = PhotonCyan,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.setShowStudioMenu(false)
                            onOpenBmpClick()
                        },
                    )
                    MenuOptionCard(
                        id = "import",
                        title = tr("Importar Capa Encima"),
                        info = tr("Coloca un logo, dibujo o motivo sobre tu diseño actual con alineación píxel a píxel."),
                        icon = Icons.Filled.AddPhotoAlternate,
                        accent = PhotonMagenta,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.setShowStudioMenu(false)
                            onImportOverlayClick()
                        },
                    )
                    MenuOptionCard(
                        id = "save",
                        title = tr("Guardar BMP (Pictures/Photon)"),
                        info = tr("Guarda tu diseño automáticamente en la carpeta Pictures/Photon sin pedir carpeta cada vez."),
                        icon = Icons.Filled.Save,
                        accent = PhotonEmerald,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.setShowStudioMenu(false)
                            onSaveHubClick()
                        },
                    )
                    MenuOptionCard(
                        id = "batch_compress",
                        title = tr("Compresión BMP (Individual / Masiva)"),
                        info = "Comprime 1 archivo .bmp, varios seleccionados o una carpeta completa a RLE8 sin pérdida sin modificar los originales.",
                        icon = Icons.Filled.Compress,
                        accent = PhotonEmerald,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.setShowStudioMenu(false)
                            onBatchCompressClick()
                        },
                    )
                    MenuOptionCard(
                        id = "cloud_storage",
                        title = tr("Nube · Drive / WebDAV / GitHub"),
                        info = tr("Conecta Google Drive, OneDrive, Dropbox, enlaces compartidos, WebDAV (Koofr/Nextcloud/pCloud/NAS) o un repositorio GitHub privado y sincroniza tus Patterns."),
                        icon = Icons.Filled.Cloud,
                        accent = PhotonCyan,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.setShowStudioMenu(false)
                            onCloudStorageClick()
                        },
                    )
                    MenuOptionCard(
                        id = "remove_knit",
                        title = tr("Quitar pasadas / agujas"),
                        info = tr("Elimina filas (pasadas) o columnas (agujas) en banda exacta o distribuidas uniformemente uniendo el diseño sin costura."),
                        icon = Icons.Filled.UnfoldLess,
                        accent = PhotonAmber,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.setShowStudioMenu(false)
                            viewModel.openRemoveCoursesNeedlesDialog()
                        },
                    )
                    MenuOptionCard(
                        id = "double_color_mirror",
                        title = tr("Doble espejo por color"),
                        info = tr("Copia un color ya quemado en el BMP desde 361–720 hacia la izquierda (1–360) y desde 721–1080 hacia la derecha (1081–1440). Toca el color en la barra o en el dibujo."),
                        icon = Icons.Filled.Flip,
                        accent = PhotonCyan,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.setShowStudioMenu(false)
                            viewModel.startDoubleMirrorColorPick()
                        },
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    MenuSectionTitle(tr("VISTA Y APARIENCIA"))
                    MenuOptionCard(
                        id = "pixelgrid",
                        title = if (state.appearance.showPixelGrid) "${tr("Cuadrícula de Píxeles")}: ON" else "${tr("Cuadrícula de Píxeles")}: OFF",
                        info = tr("Muestra líneas divisorias entre cada píxel al hacer zoom, igual que MS Paint y Photoshop."),
                        icon = Icons.Filled.GridOn,
                        accent = PhotonCyan,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.updateAppearance(context) { it.copy(showPixelGrid = !it.showPixelGrid) }
                        },
                    )
                    MenuOptionCard(
                        id = "guides",
                        title = if (state.showGuides) "${tr("Guías de Simetría")}: ON" else "${tr("Guías de Simetría")}: OFF",
                        info = tr("Muestra el eje central (50%) y los cuartos (25% / 75%) sobre el lienzo."),
                        icon = Icons.Filled.ViewColumn,
                        accent = PhotonCyan,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = { viewModel.toggleGuides() },
                    )
                    val mirrorText = when (state.mirrorMode) {
                        MirrorMode.NONE -> tr("Sin espejo")
                        MirrorMode.FACE -> tr("Mitad")
                        MirrorMode.CYLINDER -> tr("Completo")
                    }
                    MenuOptionCard(
                        id = "mirror",
                        title = "${tr("Espejo")}: $mirrorText",
                        info = tr("Dibuja simultáneamente en simetría sobre el eje vertical."),
                        icon = Icons.Filled.Flip,
                        accent = PhotonEmerald,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            val next = when (state.mirrorMode) {
                                MirrorMode.NONE -> MirrorMode.FACE
                                MirrorMode.FACE -> MirrorMode.CYLINDER
                                MirrorMode.CYLINDER -> MirrorMode.NONE
                            }
                            viewModel.setMirrorMode(next)
                        },
                    )
                    MenuOptionCard(
                        id = "keep_screen_on",
                        title = if (state.appearance.keepScreenOn) "${tr("Pantalla activa")}: ON" else "${tr("Pantalla activa")}: OFF",
                        info = tr("Mantiene encendida la pantalla del celular mientras trabajas en tu diseño."),
                        icon = Icons.Filled.ScreenLockPortrait,
                        accent = PhotonEmerald,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.updateAppearance(context) { it.copy(keepScreenOn = !it.keepScreenOn) }
                        },
                    )
                    MenuOptionCard(
                        id = "theme",
                        title = tr("Apariencia y Tema"),
                        info = tr("Personaliza el tema visual de toda la aplicación y el fondo del lienzo."),
                        icon = Icons.Filled.Palette,
                        accent = PhotonAmber,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.setShowStudioMenu(false)
                            viewModel.setShowAppearanceDialog(true)
                        },
                    )
                    MenuOptionCard(
                        id = "lang",
                        title = "${tr("Idioma")}: ${state.effectiveLanguage.flag} ${state.effectiveLanguage.nativeName}",
                        info = tr("Cambia entre 9 idiomas en tiempo real (Español, English, اردو, Français, Português, Italiano, Türkçe, العربية, 中文)."),
                        icon = Icons.Filled.Language,
                        accent = PhotonCyan,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.setShowStudioMenu(false)
                            viewModel.setShowLanguageDialog(true)
                        },
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    MenuSectionTitle(tr("AYUDA Y ENLACES"))
                    MenuOptionCard(
                        id = "guided_tour",
                        title = tr("Visita guiada interactiva"),
                        info = tr("Recorrido paso a paso que te enseña los menús flotantes, el abanico giratorio y los gestos de pulsación larga."),
                        icon = Icons.AutoMirrored.Filled.HelpOutline,
                        accent = PhotonMagenta,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.setShowStudioMenu(false)
                            onStartGuidedTour()
                        },
                    )

                    // Enlaces condicionales: solo visibles cuando existe URL en docs/links.json!
                    if (docLinks.manualUrl.isNotBlank()) {
                        MenuOptionCard(
                            id = "manual_url",
                            title = tr("Manual de usuario"),
                            info = tr("Abre la guía completa oficial de Photon BMP."),
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            accent = PhotonFuchsia,
                            expandedId = expandedInfoId,
                            onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                            onClick = {
                                viewModel.setShowStudioMenu(false)
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(docLinks.manualUrl)))
                                }
                            },
                        )
                    }
                    if (docLinks.videoTutorialUrl.isNotBlank()) {
                        MenuOptionCard(
                            id = "video_tutorial",
                            title = tr("Video tutorial"),
                            info = tr("Abre el video tutorial oficial paso a paso."),
                            icon = Icons.Filled.PlayCircle,
                            accent = PhotonAmber,
                            expandedId = expandedInfoId,
                            onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                            onClick = {
                                viewModel.setShowStudioMenu(false)
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(docLinks.videoTutorialUrl)))
                                }
                            },
                        )
                    }

                    val sharePcTitle = tr("Enviar versión PC (Windows .exe)")
                    val sharePcLead = tr("Descarga Photon BMP para PC (Windows .exe instalable)")
                    val sharePcAll = tr("Todas las versiones")
                    MenuOptionCard(
                        id = "share_pc",
                        title = sharePcTitle,
                        info = tr("Comparte el enlace directo para descargar Photon BMP en Windows."),
                        icon = Icons.Filled.DesktopWindows,
                        accent = PhotonCyan,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.setShowStudioMenu(false)
                            val shareText = "$sharePcLead:\n" +
                                "https://github.com/vn-1993/photon-bmp/releases/latest/download/PhotonBMP-win64-setup.exe\n\n" +
                                "$sharePcAll:\nhttps://github.com/vn-1993/photon-bmp/releases/latest"
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Photon BMP · Windows PC (.exe)")
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(intent, sharePcTitle))
                            }
                        },
                    )
                    MenuOptionCard(
                        id = "update",
                        title = tr("Buscar actualizaciones"),
                        info = tr("Comprueba si hay una versión nueva en GitHub Releases y la instala directamente."),
                        icon = Icons.Filled.SystemUpdate,
                        accent = PhotonEmerald,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.setShowStudioMenu(false)
                            viewModel.checkForGitHubUpdates(manual = true)
                        },
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    MenuSectionTitle(tr("ACERCA DE"))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StudioSurfaceVariant,
                        border = BorderStroke(1.dp, StudioBorderSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Photon BMP · v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = StudioOnSurface,
                            )
                            Text(
                                text = tr("Estudio de diseño pixel-exacto 8-bit y trazado vectorial sin anti-aliasing. Ideal para creadores digitales y perfecto para el rubro textil."),
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioOnSurfaceMuted,
                            )
                            AboutLinkRow(
                                icon = Icons.Filled.Email,
                                accent = PhotonCyan,
                                title = tr("Correo electrónico"),
                                subtitle = "jesusvallejomplvt@gmail.com",
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:jesusvallejomplvt@gmail.com"))
                                        )
                                    }
                                },
                            )
                            AboutLinkRow(
                                icon = Icons.Filled.OpenInBrowser,
                                accent = PhotonMagenta,
                                title = "GitHub · vn-1993/photon-bmp",
                                subtitle = "https://github.com/vn-1993/photon-bmp",
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/vn-1993/photon-bmp"))
                                        )
                                    }
                                },
                            )
                            AboutLinkRow(
                                icon = Icons.AutoMirrored.Filled.Chat,
                                accent = PhotonEmerald,
                                title = "WhatsApp · +52 445 122 9267",
                                subtitle = tr("Solo soporte técnico (no ventas ni spam)"),
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/524451229267"))
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = PhotonCyan,
        modifier = Modifier.padding(start = 4.dp, top = 2.dp),
    )
}

@Composable
private fun MenuOptionCard(
    id: String,
    title: String,
    info: String,
    icon: ImageVector,
    accent: Color,
    expandedId: String?,
    onToggleInfo: (String) -> Unit,
    onClick: () -> Unit,
) {
    val showInfo = expandedId == id
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(StudioSurfaceVariant)
            .border(1.dp, StudioBorderSubtle, RoundedCornerShape(10.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = StudioOnSurface,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = { onToggleInfo(id) },
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = "Info",
                    tint = if (showInfo) PhotonCyan else StudioOnSurfaceMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        AnimatedVisibility(visible = showInfo) {
            Text(
                text = info,
                style = MaterialTheme.typography.labelSmall,
                color = StudioOnSurfaceMuted,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioSurfaceElevated)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun AboutLinkRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(StudioSurfaceElevated)
            .border(1.dp, StudioBorderSubtle, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(17.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = StudioOnSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = StudioOnSurfaceMuted,
            )
        }
    }
}
