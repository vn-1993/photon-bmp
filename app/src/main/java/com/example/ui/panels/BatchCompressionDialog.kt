package com.example.ui.panels

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.FolderOpen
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.AutoPicturesSaver
import com.example.engine.BmpCodec
import com.example.i18n.tr
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.PhotonEmeraldContainer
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale

private data class BatchBmpEntry(val docId: String, val name: String, val size: Long)

/**
 * Utilidades puras y testeables de compresión BMP 8-bit → BI_RLE8 sin pérdida.
 */
object BatchRle8Compressor {
    fun buildRle8BaseName(originalName: String): String {
        val base = originalName.trim()
            .removeSuffix(".bmp")
            .removeSuffix(".BMP")
            .trim()
            .ifBlank { "diseno_photon" }
        return if (base.endsWith("_rle8", ignoreCase = true)) base else "${base}_rle8"
    }

    fun compressNativeBmpBytes(rawBytes: ByteArray): ByteArray? {
        val decoded = BmpCodec.tryDecodeNativeBmp(rawBytes) ?: return null
        val out = ByteArrayOutputStream(rawBytes.size / 2)
        BmpCodec.writeBmp8BitRle8(decoded.indices, decoded.width, decoded.height, decoded.palette, out)
        val rleBytes = out.toByteArray()
        return if (rleBytes.size < rawBytes.size) rleBytes else rawBytes
    }
}

/**
 * Compresión Individual o Masiva sin pérdida (BMP 8-bit → BI_RLE8):
 * - 1 o varios archivos `.bmp`: se guardan en `Pictures/Photon/` como `<nombre>_rle8.bmp`
 *   (y en caso de 1 archivo ofrece guardar copia en Drive u otra carpeta).
 * - Carpeta completa: se guarda en la subcarpeta `RLE8_Comprimidos/` sin tocar los originales.
 */
@Composable
fun BatchCompressionDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
) {
    if (!visible) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var working by remember { mutableStateOf(false) }
    var totalCount by remember { mutableIntStateOf(0) }
    var doneCount by remember { mutableIntStateOf(0) }
    var compressedCount by remember { mutableIntStateOf(0) }
    var skippedCount by remember { mutableIntStateOf(0) }
    var origBytesTotal by remember { mutableLongStateOf(0L) }
    var newBytesTotal by remember { mutableLongStateOf(0L) }
    var currentFile by remember { mutableStateOf("") }
    var finished by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var outputDestLabel by remember { mutableStateOf("→ RLE8_Comprimidos/") }
    var lastSingleResult by remember { mutableStateOf<Pair<String, ByteArray>?>(null) }

    val errNoBmp = tr("No se encontraron archivos .bmp en esa carpeta")
    val errNoFolder = tr("No se pudo crear la carpeta RLE8_Comprimidos")
    val errGeneric = tr("Error al comprimir carpeta")
    val errSingleInvalid = "No se pudo comprimir (asegúrate de elegir archivos BMP 8-bit válidos)"

    val saveSingleCopyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/bmp"),
    ) { targetUri ->
        val pending = lastSingleResult ?: return@rememberLauncherForActivityResult
        if (targetUri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(targetUri)?.use { out ->
                        out.write(pending.second)
                    } != null
                }.getOrDefault(false)
            }
            if (ok) {
                outputDestLabel = "→ Copia guardada: ${pending.first}"
            } else {
                errorMsg = "No se pudo guardar la copia comprimida"
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        working = true
        finished = false
        errorMsg = null
        lastSingleResult = null
        doneCount = 0
        compressedCount = 0
        skippedCount = 0
        origBytesTotal = 0L
        newBytesTotal = 0L
        totalCount = uris.size

        scope.launch {
            try {
                val cr = context.contentResolver
                var singleSavedName = ""
                var singleBytes: ByteArray? = null

                for (uri in uris) {
                    val displayName = withContext(Dispatchers.IO) { resolveUriDisplayName(cr, uri) }
                    currentFile = displayName
                    val outcome = withContext(Dispatchers.IO) {
                        runCatching {
                            val rawBytes = cr.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
                            val finalBytes = BatchRle8Compressor.compressNativeBmpBytes(rawBytes) ?: return@runCatching null
                            val baseOut = BatchRle8Compressor.buildRle8BaseName(displayName)
                            val (savedUri, savedName) = AutoPicturesSaver.saveBmpToPicturesPhoton(context, baseOut, finalBytes)
                            if (savedUri == null) return@runCatching null
                            Triple(rawBytes.size.toLong() to finalBytes.size.toLong(), savedName, finalBytes)
                        }.getOrNull()
                    }
                    if (outcome != null) {
                        compressedCount++
                        origBytesTotal += outcome.first.first
                        newBytesTotal += outcome.first.second
                        if (uris.size == 1) {
                            singleSavedName = outcome.second
                            singleBytes = outcome.third
                        }
                    } else {
                        skippedCount++
                    }
                    doneCount++
                }

                if (compressedCount == 0) {
                    errorMsg = errSingleInvalid
                } else {
                    if (uris.size == 1 && singleBytes != null) {
                        lastSingleResult = singleSavedName to singleBytes
                        outputDestLabel = "→ Pictures/Photon/$singleSavedName"
                    } else {
                        outputDestLabel = "→ Pictures/Photon/ (*_rle8.bmp)"
                    }
                    finished = true
                }
            } catch (t: Throwable) {
                errorMsg = t.message ?: errSingleInvalid
            } finally {
                working = false
                currentFile = ""
            }
        }
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { treeUri ->
        if (treeUri == null) return@rememberLauncherForActivityResult
        working = true
        finished = false
        errorMsg = null
        lastSingleResult = null
        outputDestLabel = "→ RLE8_Comprimidos/"
        doneCount = 0
        compressedCount = 0
        skippedCount = 0
        origBytesTotal = 0L
        newBytesTotal = 0L

        scope.launch {
            try {
                val cr = context.contentResolver
                val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
                val bmpFiles = withContext(Dispatchers.IO) {
                    listBmpFilesInFolder(cr, treeUri, parentDocId)
                }
                if (bmpFiles.isEmpty()) {
                    errorMsg = errNoBmp
                    working = false
                    return@launch
                }
                totalCount = bmpFiles.size
                val outFolderDocId = withContext(Dispatchers.IO) {
                    findOrCreateSubfolder(cr, treeUri, parentDocId, "RLE8_Comprimidos")
                } ?: run {
                    errorMsg = errNoFolder
                    working = false
                    return@launch
                }
                val outFolderUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, outFolderDocId)

                for (entry in bmpFiles) {
                    currentFile = entry.name
                    val result = withContext(Dispatchers.IO) {
                        compressSingleSafBmp(cr, treeUri, outFolderUri, entry)
                    }
                    if (result != null) {
                        compressedCount++
                        origBytesTotal += result.first
                        newBytesTotal += result.second
                    } else {
                        skippedCount++
                    }
                    doneCount++
                }
                finished = true
            } catch (t: Throwable) {
                errorMsg = t.message ?: errGeneric
            } finally {
                working = false
                currentFile = ""
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!working) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("batch_compression_dialog"),
            shape = RoundedCornerShape(14.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorderAccent),
            shadowElevation = 20.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioSurfaceElevated)
                        .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Compress, contentDescription = null, tint = PhotonEmerald, modifier = Modifier.size(22.dp))
                        Text(
                            text = tr("Compresión RLE8 (Individual / Masiva)"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = StudioOnSurface,
                        )
                    }
                    IconButton(onClick = { if (!working) onDismiss() }, enabled = !working) {
                        Icon(Icons.Filled.Close, contentDescription = tr("Cerrar"), tint = StudioOnSurfaceMuted)
                    }
                }

                HorizontalDivider(color = StudioBorderSubtle)

                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Elige 1 o varios archivos .bmp (se guardan en Pictures/Photon) o una carpeta completa (en RLE8_Comprimidos), 100% sin pérdida y sin tocar los originales.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioOnSurfaceMuted,
                    )

                    if (working) {
                        val frac = if (totalCount > 0) doneCount.toFloat() / totalCount.toFloat() else 0f
                        LinearProgressIndicator(
                            progress = { frac },
                            modifier = Modifier.fillMaxWidth(),
                            color = PhotonEmerald,
                        )
                        Text(
                            text = "$doneCount / $totalCount · $currentFile",
                            style = MaterialTheme.typography.labelSmall,
                            color = PhotonCyan,
                        )
                    }

                    errorMsg?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = StudioSurfaceVariant,
                            border = BorderStroke(1.dp, PhotonCyan),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(err, style = MaterialTheme.typography.labelSmall, color = StudioOnSurface, modifier = Modifier.padding(10.dp))
                        }
                    }

                    if (finished) {
                        val savedBytes = (origBytesTotal - newBytesTotal).coerceAtLeast(0L)
                        val savedPct = if (origBytesTotal > 0L) (savedBytes * 100.0 / origBytesTotal) else 0.0
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PhotonEmeraldContainer,
                            border = BorderStroke(1.dp, PhotonEmerald),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "${tr("Listo")}: $compressedCount ${tr("comprimidos")} · $skippedCount ${tr("omitidos")}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = PhotonEmerald,
                                )
                                Text(
                                    text = "${formatSizeMb(origBytesTotal)} → ${formatSizeMb(newBytesTotal)} (-${String.format(Locale.US, "%.1f", savedPct)}%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StudioOnSurface,
                                )
                                Text(
                                    text = outputDestLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioOnSurfaceMuted,
                                )
                                val singleCopy = lastSingleResult
                                if (singleCopy != null) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    OutlinedButton(
                                        onClick = { saveSingleCopyLauncher.launch(singleCopy.first) },
                                        enabled = !working,
                                        border = BorderStroke(1.dp, PhotonCyan),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text("Guardar copia en Drive / otra carpeta…", color = PhotonCyan, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                filePicker.launch(arrayOf("image/bmp", "image/x-ms-bmp", "image/x-bmp", "image/*", "*/*"))
                            },
                            enabled = !working,
                            colors = ButtonDefaults.buttonColors(containerColor = PhotonCyan, contentColor = StudioOnPrimary),
                            modifier = Modifier.weight(1f).testTag("btn_pick_single_bmp"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.InsertDriveFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Archivo(s) .bmp", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = { folderPicker.launch(null) },
                            enabled = !working,
                            colors = ButtonDefaults.buttonColors(containerColor = PhotonEmerald, contentColor = StudioOnPrimary),
                            modifier = Modifier.weight(1f).testTag("btn_pick_batch_folder"),
                        ) {
                            Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Carpeta (Masiva)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !working,
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, StudioBorder),
                    ) {
                        Text(tr("Cerrar"), color = StudioOnSurfaceMuted)
                    }
                }
            }
        }
    }
}

private fun resolveUriDisplayName(cr: ContentResolver, uri: Uri): String {
    runCatching {
        cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val n = c.getString(0)
                if (!n.isNullOrBlank()) return n
            }
        }
    }
    return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "diseno.bmp"
}

private fun listBmpFilesInFolder(cr: ContentResolver, treeUri: Uri, parentDocId: String): List<BatchBmpEntry> {
    val out = ArrayList<BatchBmpEntry>()
    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
    val proj = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
        DocumentsContract.Document.COLUMN_SIZE,
    )
    cr.query(childrenUri, proj, null, null, null)?.use { c ->
        val idCol = c.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
        val nameCol = c.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        val mimeCol = c.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
        val sizeCol = c.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
        while (c.moveToNext()) {
            val name = c.getString(nameCol) ?: continue
            val mime = if (mimeCol >= 0) c.getString(mimeCol) else null
            if (mime == DocumentsContract.Document.MIME_TYPE_DIR) continue
            if (name.endsWith(".bmp", ignoreCase = true)) {
                val sz = if (sizeCol >= 0) c.getLong(sizeCol) else 0L
                out.add(BatchBmpEntry(c.getString(idCol), name, sz))
            }
        }
    }
    return out
}

private fun findOrCreateSubfolder(cr: ContentResolver, treeUri: Uri, parentDocId: String, name: String): String? {
    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
    val proj = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
    )
    cr.query(childrenUri, proj, null, null, null)?.use { c ->
        val idCol = c.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
        val nameCol = c.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        val mimeCol = c.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
        while (c.moveToNext()) {
            if (c.getString(nameCol) == name && c.getString(mimeCol) == DocumentsContract.Document.MIME_TYPE_DIR) {
                return c.getString(idCol)
            }
        }
    }
    val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
    val created = DocumentsContract.createDocument(cr, parentUri, DocumentsContract.Document.MIME_TYPE_DIR, name) ?: return null
    return DocumentsContract.getDocumentId(created)
}

private fun compressSingleSafBmp(
    cr: ContentResolver,
    treeUri: Uri,
    outFolderUri: Uri,
    entry: BatchBmpEntry,
): Pair<Long, Long>? {
    return try {
        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, entry.docId)
        val rawBytes = cr.openInputStream(docUri)?.use { it.readBytes() } ?: return null
        val finalBytes = BatchRle8Compressor.compressNativeBmpBytes(rawBytes) ?: return null
        val targetUri = DocumentsContract.createDocument(cr, outFolderUri, "image/bmp", entry.name) ?: return null
        cr.openOutputStream(targetUri)?.use { it.write(finalBytes) } ?: return null
        rawBytes.size.toLong() to finalBytes.size.toLong()
    } catch (_: Throwable) {
        null
    }
}

private fun formatSizeMb(bytes: Long): String {
    return if (bytes < 1024L * 1024L) {
        String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    } else {
        String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    }
}
