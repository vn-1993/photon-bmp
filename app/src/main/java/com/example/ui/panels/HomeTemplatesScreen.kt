package com.example.ui.panels

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.i18n.tr
import com.example.library.GitHubLibraryManager
import com.example.library.GitHubTemplateItem
import com.example.library.LibraryCategory
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.CadPanelBrush
import com.example.ui.theme.PhotonAmber
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.PhotonFuchsia
import com.example.ui.theme.PhotonMagenta
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderAccent
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioOnPrimary
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceMuted
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceVariant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Pantalla inicial estilo PicsArt para Photon BMP:
 * - Muestra las plantillas de las carpetas públicas de GitHub (`SDI`, `DIS`, `PAT`).
 * - Cada tarjeta muestra la foto/portada asociada (`.jpg`/`.png`/`.webp` con el mismo nombre base)
 *   o la vista previa directa del `.bmp`, con un botón para espiar el `.bmp` asociado en la tarjeta;
 *   al tocar la tarjeta siempre descarga y abre el `.bmp` exacto de 8 bits.
 * - En la parte inferior destaca el botón central `+` estilo PicsArt para crear un lienzo limpio,
 *   abrir un archivo BMP/imagen local, abrir la Galería o Vectorizar.
 */
@Composable
fun HomeTemplatesScreen(
    state: StudioUiState,
    viewModel: StudioViewModel,
    isTablet: Boolean,
    onOpenBmpClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onPerfectionClick: () -> Unit = {},
    onBatchCompressClick: () -> Unit = {},
) {
    val context = LocalContext.current
    var showPlusMenu by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.loadGitHubLibraryIfNeeded(context)
    }

    val selectedCat = state.libraryCategory
    val visibleItems = remember(state.libraryItems, selectedCat) {
        if (selectedCat == null) state.libraryItems
        else state.libraryItems.filter { it.category == selectedCat }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground)
            .testTag("home_templates_screen"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Encabezado superior estilo PicsArt + Photon
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CadPanelBrush)
                    .statusBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                .border(1.dp, StudioBorderAccent, RoundedCornerShape(8.dp)),
                        )
                        Column {
                            Text(
                                text = "Photon BMP",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = StudioOnSurface,
                            )
                            Text(
                                text = tr("Biblioteca · SDI / DIS / PAT"),
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioOnSurfaceMuted,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (state.hasEnteredStudio) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = PhotonCyan.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, PhotonCyan.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { viewModel.setShowHomeScreen(false) }
                                    .testTag("btn_home_back_to_studio"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = null,
                                        tint = PhotonCyan,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = tr("Lienzo"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PhotonCyan,
                                    )
                                }
                            }
                        }

                        // Selector de idioma
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = StudioSurfaceElevated,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .clickable { viewModel.setShowLanguageDialog(true) },
                        ) {
                            Text(
                                text = state.effectiveLanguage.flag,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            )
                        }

                        // Refrescar catálogo de GitHub
                        IconButton(
                            onClick = { viewModel.refreshGitHubLibrary(context) },
                            enabled = !state.libraryLoading,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("btn_home_refresh_library"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = tr("Actualizar biblioteca"),
                                tint = PhotonCyan,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                // 2. Pestañas de carpetas GitHub: Todos | SDI | DIS | PAT
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val totalCount = state.libraryItems.size
                    HomeCategoryChip(
                        label = "${tr("Todos")} ($totalCount)",
                        selected = selectedCat == null,
                        accent = PhotonCyan,
                        testTag = "home_cat_all",
                        onClick = { viewModel.setLibraryCategory(null) },
                    )
                    for (cat in LibraryCategory.entries) {
                        val cnt = state.libraryItems.count { it.category == cat }
                        val catAccent = categoryAccentColor(cat)
                        HomeCategoryChip(
                            label = "${cat.label} ($cnt)",
                            selected = selectedCat == cat,
                            accent = catAccent,
                            testTag = "home_cat_${cat.folderName.lowercase()}",
                            onClick = { viewModel.setLibraryCategory(cat) },
                        )
                    }
                }

                // 2B. Accesos estrella: Perfección | Vectorizar | Comprimir Lote (RLE8)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HomeProActionCard(
                        title = tr("Perfección"),
                        subtitle = tr("Auto + Capas"),
                        badge = "✨",
                        accent = PhotonFuchsia,
                        testTag = "btn_home_perfection",
                        modifier = Modifier.weight(1f),
                        onClick = onPerfectionClick,
                    )
                    HomeProActionCard(
                        title = tr("Vectorizar"),
                        subtitle = "PowerTRACE",
                        badge = "✒️",
                        accent = PhotonCyan,
                        testTag = "btn_home_vectorize",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            viewModel.setShowHomeScreen(false)
                            viewModel.setShowVectorizeSourcePicker(true)
                        },
                    )
                    HomeProActionCard(
                        title = tr("Comprimir"),
                        subtitle = "RLE8 Lote",
                        badge = "📦",
                        accent = PhotonEmerald,
                        testTag = "btn_home_batch_compress",
                        modifier = Modifier.weight(1f),
                        onClick = onBatchCompressClick,
                    )
                }

                if (state.libraryLoading) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = PhotonCyan,
                    )
                }
                HorizontalDivider(color = StudioBorder)
            }

            // 3. Grid visual de plantillas (scroll suave con fotos portadas + BMP asociados)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when {
                    state.libraryLoading && visibleItems.isEmpty() -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(color = PhotonCyan)
                            Text(
                                text = tr("Cargando plantillas desde GitHub…"),
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioOnSurfaceMuted,
                            )
                        }
                    }
                    visibleItems.isEmpty() -> {
                        EmptyLibraryState(
                            errorMessage = state.libraryError,
                            selectedCategory = selectedCat,
                            onRetry = { viewModel.refreshGitHubLibrary(context) },
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(if (isTablet) 4 else 2),
                            contentPadding = PaddingValues(
                                start = 12.dp,
                                end = 12.dp,
                                top = 12.dp,
                                bottom = 104.dp, // Espacio libre para la barra inferior con el +
                            ),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(visibleItems, key = { it.id }) { item ->
                                TemplateLibraryCard(
                                    item = item,
                                    canImportAsOverlay = state.hasEnteredStudio,
                                    isOpening = state.libraryOpeningItemId == item.id,
                                    onOpenBmp = {
                                        showPlusMenu = false
                                        viewModel.openGitHubTemplateAsBase(context, item)
                                    },
                                    onImportAsOverlay = {
                                        showPlusMenu = false
                                        viewModel.importGitHubTemplateAsOverlay(context, item)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Scrim + Menú desplegable del botón "+" estilo PicsArt
        AnimatedVisibility(
            visible = showPlusMenu,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.52f))
                    .clickable { showPlusMenu = false },
            )
        }

        AnimatedVisibility(
            visible = showPlusMenu,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 84.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = StudioSurface,
                border = BorderStroke(1.dp, StudioBorderAccent),
                shadowElevation = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_plus_menu"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = tr("Empezar nuevo diseño"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = StudioOnSurface,
                        )
                        IconButton(
                            onClick = { showPlusMenu = false },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = tr("Cerrar"),
                                tint = StudioOnSurfaceMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    PlusMenuActionRow(
                        title = tr("Lienzo limpio"),
                        subtitle = tr("Crear BMP nuevo (1440×4360, etc.)"),
                        icon = Icons.Filled.AddBox,
                        accent = PhotonEmerald,
                        testTag = "btn_plus_new_canvas",
                        onClick = {
                            showPlusMenu = false
                            viewModel.setShowNewDialog(true)
                        },
                    )
                    PlusMenuActionRow(
                        title = tr("Abrir BMP o imagen"),
                        subtitle = tr("Seleccionar archivo desde el dispositivo"),
                        icon = Icons.Filled.FolderOpen,
                        accent = PhotonCyan,
                        testTag = "btn_plus_open_bmp",
                        onClick = {
                            showPlusMenu = false
                            onOpenBmpClick()
                        },
                    )
                    PlusMenuActionRow(
                        title = tr("Galería (Convertir a BMP)"),
                        subtitle = tr("Fotos recientes del teléfono y carpeta SDI/DIS"),
                        icon = Icons.Filled.PhotoLibrary,
                        accent = PhotonAmber,
                        testTag = "btn_plus_gallery",
                        onClick = {
                            showPlusMenu = false
                            onGalleryClick()
                        },
                    )
                    PlusMenuActionRow(
                        title = tr("Vectorizar (Corel)"),
                        subtitle = tr("Importar logos y patterns a curvas limpias"),
                        icon = Icons.Filled.AutoFixHigh,
                        accent = PhotonFuchsia,
                        testTag = "btn_plus_vectorize",
                        onClick = {
                            showPlusMenu = false
                            viewModel.setShowHomeScreen(false)
                            viewModel.setShowVectorizeSourcePicker(true)
                        },
                    )
                }
            }
        }

        // 5. Barra inferior flotante estilo PicsArt con botón central "+"
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            color = StudioSurface.copy(alpha = 0.97f),
            shadowElevation = 18.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CadPanelBrush)
                    .navigationBarsPadding(),
            ) {
                HorizontalDivider(color = StudioBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    BottomShortcutItem(
                        label = tr("Abrir"),
                        icon = Icons.Filled.FolderOpen,
                        accent = PhotonCyan,
                        onClick = {
                            showPlusMenu = false
                            onOpenBmpClick()
                        },
                    )

                    // Botón "+" central destacado estilo PicsArt
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(PhotonCyan, PhotonMagenta),
                                )
                            )
                            .border(2.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                            .clickable { showPlusMenu = !showPlusMenu }
                            .testTag("btn_home_plus"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (showPlusMenu) Icons.Filled.Close else Icons.Filled.Add,
                            contentDescription = tr("Empezar nuevo diseño"),
                            tint = Color.White,
                            modifier = Modifier.size(30.dp),
                        )
                    }

                    BottomShortcutItem(
                        label = tr("Galería"),
                        icon = Icons.Filled.PhotoLibrary,
                        accent = PhotonAmber,
                        onClick = {
                            showPlusMenu = false
                            onGalleryClick()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun TemplateLibraryCard(
    item: GitHubTemplateItem,
    canImportAsOverlay: Boolean,
    isOpening: Boolean,
    onOpenBmp: () -> Unit,
    onImportAsOverlay: () -> Unit,
) {
    val context = LocalContext.current
    var peekBmp by remember(item.id) { mutableStateOf(false) }
    var thumb by remember(item.id, peekBmp) { mutableStateOf<ImageBitmap?>(null) }
    var loadingThumb by remember(item.id, peekBmp) { mutableStateOf(true) }

    LaunchedEffect(item.id, peekBmp) {
        loadingThumb = true
        val bmp = withContext(Dispatchers.IO) {
            GitHubLibraryManager.loadThumbnailBitmap(
                context = context,
                item = item,
                showBmpPreview = peekBmp,
            )
        }
        thumb = bmp?.asImageBitmap()
        loadingThumb = false
    }

    val catAccent = categoryAccentColor(item.category)
    val showingBmp = peekBmp || item.cardThumbIsBmp

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, if (isOpening) PhotonCyan else StudioBorder),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = !isOpening, onClick = onOpenBmp)
            .testTag("template_card_${item.id}"),
    ) {
        Column {
            // Portada visual (foto asociada .jpg/.png/.webp o vista del .bmp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.86f)
                    .background(StudioSurfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                val img = thumb
                if (img != null) {
                    Image(
                        bitmap = img,
                        contentDescription = item.displayTitle,
                        contentScale = if (showingBmp) ContentScale.Fit else ContentScale.Crop,
                        filterQuality = if (showingBmp) FilterQuality.None else FilterQuality.Medium,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else if (loadingThumb) {
                    CircularProgressIndicator(
                        color = catAccent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(24.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Image,
                        contentDescription = null,
                        tint = StudioOnSurfaceMuted,
                        modifier = Modifier.size(32.dp),
                    )
                }

                // Overlay de carga cuando el usuario tocó la tarjeta para descargar el BMP
                if (isOpening) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.5f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(26.dp),
                            )
                            Text(
                                text = tr("Abriendo BMP…"),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                // Badge de carpeta (SDI / DIS / PAT) arriba a la izquierda
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, catAccent.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(7.dp),
                ) {
                    Text(
                        text = item.category.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = catAccent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }

                // Chip arriba a la derecha: si tiene foto asociada, permite alternar foto <-> vista del BMP
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (showingBmp) PhotonCyan.copy(alpha = 0.90f) else Color.Black.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(enabled = item.hasCompanionPhoto) { peekBmp = !peekBmp },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        if (item.hasCompanionPhoto) {
                            Icon(
                                imageVector = Icons.Filled.Visibility,
                                contentDescription = null,
                                tint = if (showingBmp) StudioOnPrimary else Color.White,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                        Text(
                            text = when {
                                !item.hasCompanionPhoto -> "BMP"
                                peekBmp -> tr("Foto")
                                else -> "BMP"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (showingBmp) StudioOnPrimary else Color.White,
                        )
                    }
                }
            }

            // Pie de tarjeta: nombre del diseño + archivo .bmp + botón opcional "+ Capa"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioSurfaceElevated)
                    .padding(horizontal = 9.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.displayTitle,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = StudioOnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val sizeText = GitHubLibraryManager.formatSize(item.bmpSizeBytes)
                    val sub = if (sizeText.isNotEmpty()) "${item.bmpFileName} · $sizeText" else item.bmpFileName
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioOnSurfaceMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (canImportAsOverlay) {
                    IconButton(
                        onClick = onImportAsOverlay,
                        enabled = !isOpening,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Layers,
                            contentDescription = tr("Importar como capa"),
                            tint = PhotonCyan,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeCategoryChip(
    label: String,
    selected: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accent.copy(alpha = 0.20f) else StudioSurfaceVariant,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else StudioBorderSubtle,
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) accent else StudioOnSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun PlusMenuActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(StudioSurfaceVariant)
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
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

@Composable
private fun BottomShortcutItem(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accent,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = StudioOnSurface,
        )
    }
}

@Composable
private fun EmptyLibraryState(
    errorMessage: String?,
    selectedCategory: LibraryCategory?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = if (errorMessage != null) Icons.Filled.CloudOff else Icons.Filled.AddPhotoAlternate,
            contentDescription = null,
            tint = StudioOnSurfaceMuted,
            modifier = Modifier.size(44.dp),
        )
        Text(
            text = when {
                errorMessage != null -> errorMessage
                selectedCategory != null -> "${tr("Aún no hay archivos .bmp en")} ${selectedCategory.folderName}/"
                else -> tr("Aún no hay plantillas .bmp en SDI, DIS o PAT")
            },
            style = MaterialTheme.typography.bodyMedium,
            color = StudioOnSurface,
        )
        Text(
            text = tr("Toca + abajo para empezar un lienzo limpio o abrir un archivo del teléfono."),
            style = MaterialTheme.typography.bodySmall,
            color = StudioOnSurfaceMuted,
        )
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(
                containerColor = PhotonCyan,
                contentColor = StudioOnPrimary,
            ),
        ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(tr("Reintentar"))
        }
    }
}

private fun categoryAccentColor(cat: LibraryCategory): Color = when (cat) {
    LibraryCategory.SDI -> PhotonCyan
    LibraryCategory.DIS -> PhotonAmber
    LibraryCategory.PAT -> PhotonEmerald
}

@Composable
private fun HomeProActionCard(
    title: String,
    subtitle: String,
    badge: String,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(text = badge, style = MaterialTheme.typography.titleMedium)
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = StudioOnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
