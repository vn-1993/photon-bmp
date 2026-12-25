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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BorderOuter
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.engine.EdgeCleanupMode
import com.example.engine.MirrorMode
import com.example.i18n.tr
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
 * Menú organizado del estudio (se abre al tocar el ícono del lápiz Photon en la esquina superior izquierda).
 * Agrupa todas las funciones con nombres técnicos estándar (Photoshop / CorelDRAW / CAD textil)
 * e incluye un botón `ℹ️` en cada opción explicando para qué sirve.
 */
@Composable
fun StudioMenuDialog(
    state: StudioUiState,
    viewModel: StudioViewModel,
    onOpenBmpClick: () -> Unit,
    onImportOverlayClick: () -> Unit,
    onSaveHubClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onStartGuidedTour: () -> Unit = {},
    onPerfectionClick: () -> Unit = {},
    onBatchCompressClick: () -> Unit = {},
) {
    if (!state.showStudioMenu) return
    val context = LocalContext.current
    var expandedInfoId by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = { viewModel.setShowStudioMenu(false) },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.92f)
                .testTag("studio_menu_dialog"),
            shape = RoundedCornerShape(14.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorderAccent),
            shadowElevation = 22.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Encabezado con marca + versión + análisis rápido de colores/pasada
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioSurfaceElevated)
                        .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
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
                                text = "${state.canvasWidth}×${state.canvasHeight} px · ${tr("Toca ℹ️ para ver qué hace cada función")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioOnSurfaceMuted,
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.setShowStudioMenu(false) }) {
                        Icon(Icons.Filled.Close, contentDescription = tr("Cerrar"), tint = StudioOnSurfaceMuted)
                    }
                }

                // Tarjeta de análisis rápido de colores por pasada (muy útil para calcetín / Jacquard!)
                state.courseColorStats?.let { stats ->
                    Surface(
                        color = PhotonCyan.copy(alpha = 0.10f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "${tr("Colores en diseño")}: ${stats.totalUniqueColors} · ${tr("Máx. por pasada (fila)")}: ${stats.maxColorsInSingleRow} (Y=${stats.busiestRowY})",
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
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MenuSectionTitle(tr("ARCHIVO Y PLANTILLAS"))
                    MenuOptionCard(
                        id = "home",
                        title = tr("Inicio · Plantillas (SDI / DIS / PAT)"),
                        info = tr("Abre el catálogo visual conectado a GitHub donde se ven tus fotos asociadas a cada BMP."),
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
                        title = tr("Nuevo Lienzo (Santoni / Calcetín)"),
                        info = tr("Crea un BMP indexado desde cero eligiendo agujas × pasadas (1440×4360, 168×220 calcetín, etc.)."),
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
                        info = tr("Abre cualquier BMP 8-bit sin pérdida (estándar o comprimido RLE8) o convierte PNG/JPG a paleta Photon."),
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
                        info = tr("Coloca un logo, dibujo técnico o motivo sobre tu BMP actual con alineación píxel a píxel."),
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
                        id = "gallery",
                        title = tr("Galería (Convertir a BMP)"),
                        info = tr("Explora las fotos recientes del teléfono y tu carpeta SDI/DIS para cuantizarlas a paleta exacta."),
                        icon = Icons.Filled.PhotoLibrary,
                        accent = PhotonAmber,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.setShowStudioMenu(false)
                            onGalleryClick()
                        },
                    )
                    MenuOptionCard(
                        id = "save",
                        title = tr("Guardar / Exportar BMP (Estándar o RLE8)"),
                        info = tr("Guarda tu archivo en BMP 8-bit clásico, BMP comprimido sin pérdida (RLE8, hasta 85% menos peso), SDI o DIS."),
                        icon = Icons.Filled.Save,
                        accent = PhotonEmerald,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.setShowStudioMenu(false)
                            onSaveHubClick()
                        },
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    MenuSectionTitle(tr("EDICIÓN Y LIMPIEZA PRO (1:1)"))
                    MenuOptionCard(
                        id = "perfection",
                        title = tr("Perfección (Auto + Capas)"),
                        info = tr("Ejecuta toda la limpieza en automático y te permite separar el diseño en capas por color con opacidad y cambio de fondo."),
                        icon = Icons.Filled.AutoAwesome,
                        accent = PhotonFuchsia,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.setShowStudioMenu(false)
                            onPerfectionClick()
                        },
                    )
                    MenuOptionCard(
                        id = "batch_compress",
                        title = tr("Compresión Masiva (RLE8)"),
                        info = tr("Comprime todos los archivos .bmp de una carpeta a RLE8 sin pérdida dentro de RLE8_Comprimidos sin tocar los originales."),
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
                        id = "crop",
                        title = tr("Recortar Lienzo (Crop)"),
                        info = tr("Recorta visualmente los 4 bordes del BMP o escribe las medidas exactas en píxeles (agujas × pasadas)."),
                        icon = Icons.Filled.Crop,
                        accent = PhotonCyan,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.setShowStudioMenu(false)
                            viewModel.openCropDialog()
                        },
                    )
                    MenuOptionCard(
                        id = "dejag",
                        title = tr("Refinar Bordes (De-jag)"),
                        info = tr("Elimina escalones irregulares (dientes de sierra) en diagonales y curvas a 1:1 sin anti-aliasing ni romper líneas finas."),
                        icon = Icons.Filled.AutoFixHigh,
                        accent = PhotonCyan,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.setShowStudioMenu(false)
                            viewModel.openEdgeCleanupDialog(EdgeCleanupMode.DEJAG)
                        },
                    )
                    MenuOptionCard(
                        id = "ortho",
                        title = tr("Alinear Ortogonales (H/V)"),
                        info = tr("Endereza rayas horizontales y verticales con desvíos largos de 1–4 px dejando intactas las diagonales y curvas."),
                        icon = Icons.Filled.Straighten,
                        accent = PhotonEmerald,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.setShowStudioMenu(false)
                            viewModel.openEdgeCleanupDialog(EdgeCleanupMode.STRAIGHTEN_HV)
                        },
                    )
                    MenuOptionCard(
                        id = "clash",
                        title = tr("Colisiones 8S"),
                        info = tr("Cierra automáticamente bloques conectados de un color cuando chocan con una frontera (8 sistemas Santoni)."),
                        icon = Icons.Filled.AutoFixHigh,
                        accent = PhotonMagenta,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.setShowStudioMenu(false)
                            viewModel.openEdgeCleanupDialog(EdgeCleanupMode.CLASH)
                        },
                    )
                    MenuOptionCard(
                        id = "trace",
                        title = tr("Trazado Vectorial (PowerTRACE)"),
                        info = tr("Convierte logos o ilustraciones a curvas Bézier editables (estilo CorelDRAW / Illustrator Image Trace) y exporta SVG."),
                        icon = Icons.Filled.BorderOuter,
                        accent = PhotonFuchsia,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.setShowStudioMenu(false)
                            viewModel.setShowVectorizeSourcePicker(true)
                        },
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    MenuSectionTitle(tr("VISTA, APARIENCIA E IDIOMA"))
                    MenuOptionCard(
                        id = "pixelgrid",
                        title = if (state.appearance.showPixelGrid) "${tr("Cuadrícula de Píxeles")}: ON" else "${tr("Cuadrícula de Píxeles")}: OFF",
                        info = tr("Muestra líneas divisorias entre cada píxel (aguja/pasada) al acercar el zoom, igual que MS Paint y Photoshop."),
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
                        title = if (state.showGuides) "${tr("Guías Santoni")}: ON" else "${tr("Guías Santoni")}: OFF",
                        info = tr("Muestra el eje central (50%) y los cuartos (25% / 75%) del cilindro sobre el lienzo."),
                        icon = Icons.Filled.ViewColumn,
                        accent = PhotonCyan,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = { viewModel.toggleGuides() },
                    )
                    val mirrorText = when (state.mirrorMode) {
                        MirrorMode.NONE -> tr("Sin espejo")
                        MirrorMode.FACE -> tr("Cara 360|360")
                        MirrorMode.CYLINDER -> tr("Cilindro 720|720")
                    }
                    MenuOptionCard(
                        id = "mirror",
                        title = "${tr("Espejo")}: $mirrorText",
                        info = tr("Dibuja en espejo simultáneo por cara (360|360) o cilindro completo (720|720)."),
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
                        id = "loupe",
                        title = if (state.loupeEnabled) "${tr("Lupa")}: ON (${state.loupeMag}×)" else "${tr("Lupa")}: OFF",
                        info = tr("Activa la lupa de precisión al dibujar o rellenar para ver exactamente qué píxel estás tocando."),
                        icon = Icons.Filled.Search,
                        accent = PhotonAmber,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = { viewModel.toggleLoupe() },
                    )
                    MenuOptionCard(
                        id = "theme",
                        title = tr("Apariencia y Tema"),
                        info = tr("Personaliza el tema visual (Claro CAD, Oscuro Photoshop, Gris Neutro) y el color de fondo del lienzo."),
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
                        info = tr("Cambia al instante entre 9 idiomas (Español, English, اردو Urdu, Français, Português, Italiano, Türkçe, العربية, 中文)."),
                        icon = Icons.Filled.Language,
                        accent = PhotonCyan,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.setShowStudioMenu(false)
                            viewModel.setShowLanguageDialog(true)
                        },
                    )
                    MenuOptionCard(
                        id = "guided_tour",
                        title = tr("Visita guiada interactiva"),
                        info = tr("Recorrido paso a paso que señala cada botón y te explica cómo usar los menús flotantes y el modo abanico."),
                        icon = Icons.Filled.HelpOutline,
                        accent = PhotonMagenta,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.setShowStudioMenu(false)
                            onStartGuidedTour()
                        },
                    )
                    val sharePcTitle = tr("Enviar versión PC (Windows .exe)")
                    val sharePcLead = tr("Descarga Photon BMP para PC (Windows .exe portátil)")
                    val sharePcAll = tr("Todas las versiones")
                    MenuOptionCard(
                        id = "share_pc",
                        title = sharePcTitle,
                        info = tr("Te envía por WhatsApp, correo o portapapeles el enlace directo para descargar Photon BMP en tu computadora Windows."),
                        icon = Icons.Filled.DesktopWindows,
                        accent = PhotonCyan,
                        expandedId = expandedInfoId,
                        onToggleInfo = { expandedInfoId = if (expandedInfoId == it) null else it },
                        onClick = {
                            viewModel.setShowStudioMenu(false)
                            val shareText = "$sharePcLead:\n" +
                                "https://github.com/vn-1993/photon-bmp/releases/latest/download/PhotonBMP-win64-portable.zip\n\n" +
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
                        info = tr("Comprueba si hay una versión más reciente en GitHub Releases y la descarga e instala directo en el teléfono."),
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
                                text = tr("Estudio CAD 8-bit exacto para tejido circular Santoni, calcetería y Jacquard. Sin anti-aliasing."),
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
                                icon = Icons.Filled.Chat,
                                accent = PhotonEmerald,
                                title = "WhatsApp · +52 445 122 9267",
                                subtitle = tr("Solo soporte técnico y diseño textil (no ventas ni spam)"),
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
