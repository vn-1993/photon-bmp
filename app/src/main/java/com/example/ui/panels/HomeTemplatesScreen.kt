package com.example.ui.panels

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.LruCache
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.engine.BmpCodec
import com.example.engine.SdiDisFolders
import com.example.i18n.tr
import com.example.library.RecentWorkItem
import com.example.library.RecentWorksManager
import com.example.studio.GalleryItem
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
import kotlin.math.max
import kotlin.math.roundToInt

private enum class HomeGalleryFilter {
    ALL,
    BMP_ONLY,
    IMAGES_ONLY,
    RECENTS,
}

private object HomeThumbCache {
    private val cache = LruCache<String, Bitmap>(120)
    fun get(key: String): Bitmap? = cache.get(key)
    fun put(key: String, bmp: Bitmap) { cache.put(key, bmp) }
}

private fun requiredStoragePermissions(): Array<String> = when {
    Build.VERSION.SDK_INT >= 34 -> arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
    )
    Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
    else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

private fun hasAnyStoragePermission(context: Context): Boolean = when {
    Build.VERSION.SDK_INT >= 34 ->
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED
    Build.VERSION.SDK_INT >= 33 ->
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED
    else ->
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
}

private fun decodeLocalGalleryThumb(context: Context, uriString: String, fileName: String, targetPx: Int = 260): Bitmap? {
    HomeThumbCache.get(uriString)?.let { return it }
    val cr = context.contentResolver
    val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return null
    val isBmp = fileName.endsWith(".bmp", ignoreCase = true)

    var decoded: Bitmap? = null
    if (!isBmp) {
        decoded = runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                var sample = 1
                while (bounds.outWidth / (sample * 2) >= targetPx && bounds.outHeight / (sample * 2) >= targetPx) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            } else null
        }.getOrNull()
    }

    if (decoded == null) {
        decoded = runCatching {
            val bytes = cr.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
            val dec = BmpCodec.decodeImageBytes(bytes)
            val fullBmp = if (dec != null) {
                BmpCodec.indicesToBitmap(dec.indices, dec.width, dec.height, dec.palette)
            } else {
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } ?: return@runCatching null
            val maxSide = max(fullBmp.width, fullBmp.height)
            if (maxSide > targetPx) {
                val scale = targetPx.toFloat() / maxSide
                val tw = (fullBmp.width * scale).roundToInt().coerceAtLeast(1)
                val th = (fullBmp.height * scale).roundToInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(fullBmp, tw, th, false)
                if (scaled !== fullBmp) fullBmp.recycle()
                scaled
            } else {
                fullBmp
            }
        }.getOrNull()
    }

    if (decoded != null) HomeThumbCache.put(uriString, decoded)
    return decoded
}

private fun formatFileSizeShort(bytes: Long): String = when {
    bytes <= 0L -> ""
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
    else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
}

/**
 * Pantalla de inicio minimalista de Photon BMP:
 * - Solicita automáticamente permiso de almacenamiento al abrir por primera vez.
 * - Muestra la galería real del usuario (MediaStore Images + MediaStore Files `.bmp` + carpeta SAF)
 *   con filtros rápidos: **Todos**, **Solo BMP**, **PNG / JPG**, **Recientes** y acceso **Carpeta**.
 * - Sin plantillas vacías de la nube.
 */
@Composable
fun HomeTemplatesScreen(
    state: StudioUiState,
    viewModel: StudioViewModel,
    isTablet: Boolean,
    onOpenBmpClick: () -> Unit,
    onGalleryClick: () -> Unit = {},
    onPickFolderClick: () -> Unit = {},
    onEdgeCleanupClick: () -> Unit = {},
    onBatchCompressClick: () -> Unit = {},
    onCloudStorageClick: () -> Unit = {},
) {
    val context = LocalContext.current
    var showPlusMenu by remember { mutableStateOf(false) }
    var filter by rememberSaveable { mutableStateOf(HomeGalleryFilter.ALL) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var askedPermissionOnce by rememberSaveable { mutableStateOf(false) }
    var permissionDeniedOnce by remember { mutableStateOf(false) }
    var recentWorks by remember { mutableStateOf<List<RecentWorkItem>>(emptyList()) }
    var hasPermission by remember { mutableStateOf(hasAnyStoragePermission(context)) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        val granted = results.values.any { it } || hasAnyStoragePermission(context)
        hasPermission = granted
        permissionDeniedOnce = !granted
        refreshTick++
    }

    // Solicita el permiso automáticamente la primera vez que se abre la pantalla
    LaunchedEffect(Unit) {
        val granted = hasAnyStoragePermission(context)
        hasPermission = granted
        if (!granted && !askedPermissionOnce) {
            askedPermissionOnce = true
            permLauncher.launch(requiredStoragePermissions())
        }
    }

    LaunchedEffect(state.showHomeScreen, refreshTick, hasPermission) {
        if (state.showHomeScreen) {
            hasPermission = hasAnyStoragePermission(context)
            viewModel.refreshGallery(context)
            recentWorks = withContext(Dispatchers.IO) { RecentWorksManager.loadAll(context) }
        }
    }

    val allItems = state.galleryItems
    val filteredItems = remember(allItems, filter) {
        when (filter) {
            HomeGalleryFilter.ALL -> allItems
            HomeGalleryFilter.BMP_ONLY -> allItems.filter { it.name.endsWith(".bmp", ignoreCase = true) }
            HomeGalleryFilter.IMAGES_ONLY -> allItems.filter { !it.name.endsWith(".bmp", ignoreCase = true) }
            HomeGalleryFilter.RECENTS -> emptyList()
        }
    }
    val bmpCount = remember(allItems) { allItems.count { it.name.endsWith(".bmp", ignoreCase = true) } }
    val imgCount = allItems.size - bmpCount
    val hasSafFolder = remember(refreshTick, state.galleryItems) { SdiDisFolders.getTreeUri(context) != null }
    val cols = if (isTablet) 4 else 3

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground)
            .testTag("home_templates_screen"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Encabezado pro minimalista
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioSurface)
                    .statusBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_photon_logo),
                            contentDescription = "Photon BMP",
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, StudioBorderSubtle, RoundedCornerShape(10.dp)),
                        )
                        Column {
                            Text(
                                text = "Photon BMP",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = StudioOnSurface,
                            )
                            Text(
                                text = tr("Estudio 8-bit y Vectorial"),
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioOnSurfaceMuted,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = StudioSurfaceElevated,
                            border = BorderStroke(1.dp, StudioBorderSubtle),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { viewModel.setShowLanguageDialog(true) },
                        ) {
                            Text(
                                text = state.effectiveLanguage.flag,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }

                        IconButton(
                            onClick = { refreshTick++ },
                            enabled = !state.galleryLoading,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("btn_home_refresh_library"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = tr("Actualizar"),
                                tint = PhotonCyan,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }

                // 2. Accesos pro: Refinar Bordes | Vectorizar | Comprimir
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HomeProActionChip(
                        title = tr("Refinar Bordes"),
                        icon = Icons.Filled.AutoFixHigh,
                        accent = PhotonEmerald,
                        testTag = "btn_home_edge_cleanup",
                        modifier = Modifier.weight(1f),
                        onClick = onEdgeCleanupClick,
                    )
                    HomeProActionChip(
                        title = tr("Vectorizar"),
                        icon = Icons.Filled.AutoFixHigh,
                        accent = PhotonCyan,
                        testTag = "btn_home_vectorize",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            viewModel.setShowHomeScreen(false)
                            viewModel.setShowVectorizeSourcePicker(true)
                        },
                    )
                    HomeProActionChip(
                        title = tr("Comprimir"),
                        icon = Icons.Filled.Compress,
                        accent = PhotonEmerald,
                        testTag = "btn_home_batch_compress",
                        modifier = Modifier.weight(1f),
                        onClick = onBatchCompressClick,
                    )
                }

                // 3. Filtros de la galería del usuario: Todos | Solo BMP | PNG / JPG | Recientes | Carpeta
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HomeFilterChip(
                        label = "${tr("Todos")} (${allItems.size})",
                        selected = filter == HomeGalleryFilter.ALL,
                        accent = PhotonCyan,
                        testTag = "home_filter_all",
                        onClick = { filter = HomeGalleryFilter.ALL },
                    )
                    HomeFilterChip(
                        label = "${tr("Solo BMP")} ($bmpCount)",
                        selected = filter == HomeGalleryFilter.BMP_ONLY,
                        accent = PhotonEmerald,
                        testTag = "home_filter_bmp",
                        onClick = { filter = HomeGalleryFilter.BMP_ONLY },
                    )
                    HomeFilterChip(
                        label = "${tr("PNG / JPG")} ($imgCount)",
                        selected = filter == HomeGalleryFilter.IMAGES_ONLY,
                        accent = PhotonAmber,
                        testTag = "home_filter_images",
                        onClick = { filter = HomeGalleryFilter.IMAGES_ONLY },
                    )
                    HomeFilterChip(
                        label = "${tr("Recientes")} (${recentWorks.size})",
                        selected = filter == HomeGalleryFilter.RECENTS,
                        accent = PhotonFuchsia,
                        testTag = "home_filter_recents",
                        onClick = { filter = HomeGalleryFilter.RECENTS },
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = StudioSurfaceVariant,
                        border = BorderStroke(1.dp, StudioBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onPickFolderClick),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CreateNewFolder,
                                contentDescription = null,
                                tint = PhotonCyan,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = tr("Carpeta"),
                                style = MaterialTheme.typography.labelMedium,
                                color = StudioOnSurface,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = StudioSurfaceVariant,
                        border = BorderStroke(1.dp, PhotonCyan.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .testTag("btn_home_cloud_storage")
                            .clickable(onClick = onCloudStorageClick),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Cloud,
                                contentDescription = null,
                                tint = PhotonCyan,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = tr("Nube"),
                                style = MaterialTheme.typography.labelMedium,
                                color = PhotonCyan,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                if (state.galleryLoading) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = PhotonCyan,
                    )
                }
                HorizontalDivider(color = StudioBorderSubtle)
            }

            // 4. Grid de la galería del usuario (o Recientes)
            val recentOpenErrMsg = tr("No se pudo abrir este archivo reciente")
            LazyVerticalGrid(
                columns = GridCells.Fixed(cols),
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = 12.dp,
                    bottom = 104.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                // Banner limpio de permiso cuando el usuario aún no ha concedido acceso al almacenamiento
                if (!hasPermission && filter != HomeGalleryFilter.RECENTS) {
                    item(span = { GridItemSpan(cols) }) {
                        StoragePermissionCard(
                            showSettingsHint = permissionDeniedOnce,
                            onRequestPermission = { permLauncher.launch(requiredStoragePermissions()) },
                            onOpenSettings = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.fromParts("package", context.packageName, null)
                                        }
                                    )
                                }
                            },
                            onPickFolder = onPickFolderClick,
                        )
                    }
                }

                if (filter == HomeGalleryFilter.RECENTS) {
                    if (recentWorks.isEmpty()) {
                        item(span = { GridItemSpan(cols) }) {
                            EmptyGalleryPlaceholder(
                                title = tr("Aún no tienes trabajos recientes"),
                                subtitle = tr("Abre cualquier archivo BMP o imagen para que aparezca aquí."),
                                actionLabel = tr("Abrir archivo"),
                                onAction = onOpenBmpClick,
                            )
                        }
                    } else {
                        items(recentWorks, key = { it.id }) { recent ->
                            RecentWorkGridCard(
                                item = recent,
                                onClick = {
                                    if (recent.uriString.isNotBlank()) {
                                        runCatching {
                                            viewModel.loadImageFromUri(
                                                context.contentResolver,
                                                Uri.parse(recent.uriString),
                                                context.applicationContext,
                                            )
                                        }.onFailure { viewModel.showToast(recentOpenErrMsg) }
                                    } else {
                                        viewModel.showToast(recentOpenErrMsg)
                                    }
                                },
                            )
                        }
                    }
                } else {
                    when {
                        state.galleryLoading && filteredItems.isEmpty() -> {
                            item(span = { GridItemSpan(cols) }) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 48.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    CircularProgressIndicator(color = PhotonCyan)
                                    Text(
                                        text = tr("Buscando imágenes…"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StudioOnSurfaceMuted,
                                    )
                                }
                            }
                        }
                        filteredItems.isEmpty() && (hasPermission || hasSafFolder) -> {
                            item(span = { GridItemSpan(cols) }) {
                                EmptyGalleryPlaceholder(
                                    title = when (filter) {
                                        HomeGalleryFilter.BMP_ONLY -> tr("No se encontraron archivos .bmp")
                                        HomeGalleryFilter.IMAGES_ONLY -> tr("No se encontraron imágenes PNG/JPG")
                                        else -> tr("No se encontraron imágenes.")
                                    },
                                    subtitle = tr("Elige una carpeta con tus archivos o toca + para crear un lienzo nuevo."),
                                    actionLabel = tr("Elegir carpeta"),
                                    onAction = onPickFolderClick,
                                )
                            }
                        }
                        else -> {
                            items(filteredItems, key = { it.uriString }) { item ->
                                LocalGalleryCard(
                                    item = item,
                                    canImportAsOverlay = state.hasEnteredStudio,
                                    onOpen = {
                                        showPlusMenu = false
                                        val uri = Uri.parse(item.uriString)
                                        if (item.name.endsWith(".bmp", ignoreCase = true)) {
                                            viewModel.loadImageFromUri(
                                                context.contentResolver,
                                                uri,
                                                context.applicationContext,
                                            )
                                        } else {
                                            viewModel.startConversionFromUri(context.contentResolver, uri)
                                        }
                                    },
                                    onImportOverlay = {
                                        showPlusMenu = false
                                        viewModel.setShowHomeScreen(false)
                                        viewModel.startImportOverlayFromUri(
                                            context.contentResolver,
                                            Uri.parse(item.uriString),
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Scrim + Menú desplegable del botón "+"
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
                        subtitle = tr("Crear un diseño nuevo con medidas exactas"),
                        icon = Icons.Filled.AddBox,
                        accent = PhotonEmerald,
                        testTag = "btn_plus_new_canvas",
                        onClick = {
                            showPlusMenu = false
                            viewModel.setShowNewDialog(true)
                        },
                    )
                    PlusMenuActionRow(
                        title = tr("Abrir archivo"),
                        subtitle = tr("Seleccionar BMP o imagen desde el dispositivo"),
                        icon = Icons.Filled.FolderOpen,
                        accent = PhotonCyan,
                        testTag = "btn_plus_open_bmp",
                        onClick = {
                            showPlusMenu = false
                            onOpenBmpClick()
                        },
                    )
                    PlusMenuActionRow(
                        title = tr("Vectorizar (PowerTRACE)"),
                        subtitle = tr("Importar logos y dibujos a curvas limpias"),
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

        // 6. Barra inferior minimalista: Abrir · + · Lienzo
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
                HorizontalDivider(color = StudioBorderSubtle)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 8.dp),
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

                    Box(
                        modifier = Modifier
                            .size(54.dp)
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
                            modifier = Modifier.size(28.dp),
                        )
                    }

                    BottomShortcutItem(
                        label = tr("Lienzo"),
                        icon = Icons.Filled.Edit,
                        accent = PhotonEmerald,
                        onClick = {
                            showPlusMenu = false
                            viewModel.setShowHomeScreen(false)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun StoragePermissionCard(
    showSettingsHint: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onPickFolder: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = StudioSurfaceElevated,
        border = BorderStroke(1.dp, PhotonCyan.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.PermMedia,
                    contentDescription = null,
                    tint = PhotonCyan,
                    modifier = Modifier.size(24.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Acceso a tu galería"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = StudioOnSurface,
                    )
                    Text(
                        text = tr("Permite leer tus imágenes y archivos BMP para mostrarlos aquí con filtros."),
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioOnSurfaceMuted,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = if (showSettingsHint) onOpenSettings else onRequestPermission,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PhotonCyan,
                        contentColor = StudioOnPrimary,
                    ),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = if (showSettingsHint) tr("Abrir ajustes") else tr("Permitir acceso al almacenamiento"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onPickFolder,
                    border = BorderStroke(1.dp, StudioBorder),
                ) {
                    Text(tr("Carpeta"), color = StudioOnSurface, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun LocalGalleryCard(
    item: GalleryItem,
    canImportAsOverlay: Boolean,
    onOpen: () -> Unit,
    onImportOverlay: () -> Unit,
) {
    val context = LocalContext.current
    val thumb by produceState<Bitmap?>(initialValue = null, item.uriString) {
        value = withContext(Dispatchers.IO) {
            decodeLocalGalleryThumb(context, item.uriString, item.name)
        }
    }
    val ext = remember(item.name) {
        item.name.substringAfterLast('.', "").uppercase().ifBlank { "IMG" }
    }
    val isBmp = ext == "BMP"
    val badgeColor = if (isBmp) PhotonEmerald else PhotonAmber

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioBorderSubtle),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpen)
            .testTag("gallery_home_card"),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(StudioSurfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                val bmp = thumb
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = item.name,
                        contentScale = if (isBmp) ContentScale.Fit else ContentScale.Crop,
                        filterQuality = if (isBmp) FilterQuality.None else FilterQuality.Medium,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Image,
                        contentDescription = null,
                        tint = StudioOnSurfaceMuted,
                        modifier = Modifier.size(26.dp),
                    )
                }

                // Badge limpio de formato (BMP / PNG / JPG)
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp),
                ) {
                    Text(
                        text = ext,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }

                if (canImportAsOverlay) {
                    IconButton(
                        onClick = onImportOverlay,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                            .size(26.dp)
                            .background(Color.Black.copy(alpha = 0.55f), CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Layers,
                            contentDescription = tr("Importar como capa"),
                            tint = PhotonCyan,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioSurfaceElevated)
                    .padding(horizontal = 6.dp, vertical = 5.dp),
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = StudioOnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val sizeStr = formatFileSizeShort(item.sizeBytes)
                if (sizeStr.isNotEmpty()) {
                    Text(
                        text = sizeStr,
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioOnSurfaceMuted,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentWorkGridCard(
    item: RecentWorkItem,
    onClick: () -> Unit,
) {
    val thumb by produceState<Bitmap?>(initialValue = null, item.id, item.thumbPath) {
        value = withContext(Dispatchers.IO) { RecentWorksManager.loadThumbBitmap(item) }
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioBorderSubtle),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(StudioSurfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                val img = thumb
                if (img != null) {
                    Image(
                        bitmap = img.asImageBitmap(),
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.None,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(Icons.Filled.Image, contentDescription = null, tint = StudioOnSurfaceMuted, modifier = Modifier.size(26.dp))
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioSurfaceElevated)
                    .padding(horizontal = 6.dp, vertical = 5.dp),
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = StudioOnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.width > 0 && item.height > 0) {
                    Text(
                        text = "${item.width}×${item.height}",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioOnSurfaceMuted,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyGalleryPlaceholder(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 42.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.PermMedia,
            contentDescription = null,
            tint = StudioOnSurfaceMuted,
            modifier = Modifier.size(42.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = StudioOnSurface,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = StudioOnSurfaceMuted,
        )
        Button(
            onClick = onAction,
            colors = ButtonDefaults.buttonColors(
                containerColor = PhotonCyan,
                contentColor = StudioOnPrimary,
            ),
        ) {
            Text(actionLabel)
        }
    }
}

@Composable
private fun HomeFilterChip(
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
private fun HomeProActionChip(
    title: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(17.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = StudioOnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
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
            .border(1.dp, accent.copy(alpha = 0.32f), RoundedCornerShape(12.dp))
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
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accent,
            modifier = Modifier.size(21.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = StudioOnSurface,
        )
    }
}
