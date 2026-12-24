package com.example.ui.panels

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.engine.SdiDisFolders
import com.example.i18n.tr
import com.example.studio.GalleryItem
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderAccent
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceMuted
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceVariant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Caché pequeña de miniaturas de la galería (clave = URI). */
private object GalleryThumbCache {
    private val cache = LruCache<String, Bitmap>(80)

    fun get(key: String): Bitmap? = cache.get(key)

    fun put(key: String, bmp: Bitmap) {
        cache.put(key, bmp)
    }
}

private fun loadGalleryThumbnail(context: Context, uri: Uri, targetPx: Int = 288): Bitmap? {
    GalleryThumbCache.get(uri.toString())?.let { return it }
    val cr = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    try {
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    } catch (_: Throwable) {
        return null
    }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= targetPx && bounds.outHeight / (sample * 2) >= targetPx) {
        sample *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    val bmp = try {
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    } catch (_: Throwable) {
        null
    } ?: return null
    GalleryThumbCache.put(uri.toString(), bmp)
    return bmp
}

/** Carga una versión grande (para el preview con zoom) sin pisar la caché de miniaturas. */
private fun loadGalleryPreview(context: Context, uri: Uri, targetPx: Int = 1400): Bitmap? {
    val key = uri.toString() + "|big"
    GalleryThumbCache.get(key)?.let { return it }
    val cr = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    try {
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    } catch (_: Throwable) {
        return null
    }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= targetPx && bounds.outHeight / (sample * 2) >= targetPx) {
        sample *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    val bmp = try {
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    } catch (_: Throwable) {
        null
    } ?: return null
    GalleryThumbCache.put(key, bmp)
    return bmp
}

private fun mediaPermissionForSdk(): String =
    if (Build.VERSION.SDK_INT >= 33) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

/**
 * Galería v5: imágenes de la carpeta base SAF (y subcarpetas SDI/DIS) más las
 * fotos del equipo vía MediaStore, ordenadas por fecha de modificación
 * DESCENDENTE (la más reciente primero, la más antigua al final).
 * Tocar un archivo lo manda al flujo «Convertir a BMP».
 */
@Composable
fun GalleryDialog(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    if (!state.showGallery) return
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) refreshTick++
    }

    LaunchedEffect(state.showGallery, refreshTick) {
        if (state.showGallery) viewModel.refreshGallery(context)
    }

    val mediaGranted = remember(refreshTick, state.galleryItems) {
        ContextCompat.checkSelfPermission(context, mediaPermissionForSdk()) ==
            PackageManager.PERMISSION_GRANTED
    }
    val hasSafFolder = remember(refreshTick) { SdiDisFolders.getTreeUri(context) != null }

    Dialog(
        onDismissRequest = { viewModel.setShowGallery(false) },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.97f)
                .fillMaxHeight(0.94f)
                .testTag("gallery_dialog"),
            shape = RoundedCornerShape(12.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorderAccent),
            shadowElevation = 20.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioSurfaceElevated)
                        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Galería"),
                            style = MaterialTheme.typography.titleLarge,
                            color = StudioOnSurface,
                        )
                        Text(
                            text = tr("Más recientes primero · Toca un archivo para convertirlo a BMP"),
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioOnSurfaceMuted,
                        )
                    }
                    IconButton(onClick = { refreshTick++ }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Actualizar", tint = PhotonCyan)
                    }
                    IconButton(onClick = { viewModel.setShowGallery(false) }) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar", tint = StudioOnSurfaceMuted)
                    }
                }

                HorizontalDivider(color = StudioBorderSubtle)

                if (!mediaGranted) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = tr("Faltan las fotos del equipo (MediaStore)."),
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioOnSurfaceMuted,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(
                            onClick = { permissionLauncher.launch(mediaPermissionForSdk()) },
                            border = BorderStroke(1.dp, StudioBorder),
                        ) {
                            Text(tr("Permitir acceso"), color = PhotonCyan)
                        }
                    }
                    HorizontalDivider(color = StudioBorderSubtle)
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when {
                        state.galleryLoading && state.galleryItems.isEmpty() -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                CircularProgressIndicator(color = PhotonCyan)
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = tr("Buscando imágenes…"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = StudioOnSurfaceMuted,
                                )
                            }
                        }

                        state.galleryItems.isEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = tr("No se encontraron imágenes."),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = StudioOnSurface,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (!hasSafFolder && !mediaGranted) {
                                        "Elige tu carpeta base desde el botón 💾 (SDI/DIS) o permite el acceso a las fotos del equipo."
                                    } else if (!hasSafFolder) {
                                        "Tu carpeta base SDI/DIS no tiene imágenes. Elige la carpeta desde el botón 💾 para ver también tus BMP guardados."
                                    } else {
                                        "No hay BMP/PNG/JPG en tu carpeta base ni en el equipo."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StudioOnSurfaceMuted,
                                )
                            }
                        }

                        else -> {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 108.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(state.galleryItems, key = { it.uriString }) { item ->
                                    GalleryItemCard(
                                        item = item,
                                        onClick = {
                                            viewModel.startConversionFromUri(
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

                HorizontalDivider(color = StudioBorder)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Button(
                        onClick = { viewModel.setShowGallery(false) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PhotonEmerald,
                            contentColor = StudioOnSurface,
                        ),
                    ) {
                        Text(tr("Cerrar"))
                    }
                }
            }
        }
    }
}

@Composable
private fun GalleryItemCard(
    item: GalleryItem,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    var showPreview by remember(item.uriString) { mutableStateOf(false) }
    val thumb by produceState<Bitmap?>(initialValue = null, item.uriString) {
        value = withContext(Dispatchers.IO) {
            loadGalleryThumbnail(context, Uri.parse(item.uriString))
        }
    }
    val dateText = remember(item.lastModified) {
        if (item.lastModified > 0L) {
            SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                .format(Date(item.lastModified))
        } else {
            ""
        }
    }
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(StudioSurfaceVariant)
            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("gallery_item")
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(7.dp))
                .background(StudioSurface),
            contentAlignment = Alignment.Center,
        ) {
            val bmp = thumb
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                // v6: botón de preview ampliable con zoom (sin abrir la conversión)
                IconButton(
                    onClick = { showPreview = true },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(32.dp)
                        .testTag("gallery_item_preview"),
                ) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = StudioSurfaceElevated,
                        border = BorderStroke(1.dp, StudioBorder),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Visibility,
                            contentDescription = "Ver con zoom",
                            tint = PhotonCyan,
                            modifier = Modifier
                                .padding(5.dp)
                                .size(18.dp),
                        )
                    }
                }
            } else {
                Text(
                    text = item.name.substringAfterLast('.', "").uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = PhotonCyan,
                )
            }
        }
        Text(
            text = item.name,
            style = MaterialTheme.typography.labelMedium,
            color = StudioOnSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = dateText,
                style = MaterialTheme.typography.labelSmall,
                color = StudioOnSurfaceMuted,
                maxLines = 1,
            )
            if (item.sizeBytes > 0L) {
                Text(
                    text = "${item.sizeBytes / 1024} KB",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioOnSurfaceMuted,
                    maxLines = 1,
                )
            }
        }
        if (item.fromMediaStore) {
            Text(
                text = tr("Equipo"),
                style = MaterialTheme.typography.labelSmall,
                color = PhotonCyan,
            )
        }
    }

    // v6: preview a pantalla completa con zoom de la imagen de la galería
    if (showPreview) {
        val big by produceState<Bitmap?>(initialValue = null, item.uriString, showPreview) {
            value = withContext(Dispatchers.IO) {
                loadGalleryPreview(context, Uri.parse(item.uriString))
            }
        }
        val bigBmp = big
        if (bigBmp != null) {
            ZoomableBitmapFullscreenDialog(
                bitmap = bigBmp.asImageBitmap(),
                contentDescription = item.name,
                showCheckerboard = false,
                onDismiss = { showPreview = false },
            )
        }
    }
}
