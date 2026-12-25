package com.example.ui.panels

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
 * Compresión masiva sin pérdida (BMP 8-bit → BI_RLE8):
 * Elige una carpeta del teléfono con archivos `.bmp`, los comprime 100% sin pérdida
 * y guarda las copias en una subcarpeta `RLE8_Comprimidos` sin sobrescribir los originales.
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

    val errNoBmp = tr("No se encontraron archivos .bmp en esa carpeta")
    val errNoFolder = tr("No se pudo crear la carpeta RLE8_Comprimidos")
    val errGeneric = tr("Error al comprimir carpeta")

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { treeUri ->
        if (treeUri == null) return@rememberLauncherForActivityResult
        working = true
        finished = false
        errorMsg = null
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
                            text = tr("Compresión Masiva (RLE8)"),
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
                        text = tr("Elige una carpeta con archivos .bmp. Todos los BMP 8-bit se comprimirán 100% sin pérdida dentro de la subcarpeta RLE8_Comprimidos (sin tocar los originales)."),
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
                                    text = "→ RLE8_Comprimidos/",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioOnSurfaceMuted,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onDismiss,
                            enabled = !working,
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, StudioBorder),
                        ) {
                            Text(tr("Cerrar"), color = StudioOnSurfaceMuted)
                        }
                        Button(
                            onClick = { folderPicker.launch(null) },
                            enabled = !working,
                            colors = ButtonDefaults.buttonColors(containerColor = PhotonEmerald, contentColor = StudioOnPrimary),
                            modifier = Modifier.weight(1.5f).testTag("btn_pick_batch_folder"),
                        ) {
                            Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("Elegir carpeta"))
                        }
                    }
                }
            }
        }
    }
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
        val decoded = BmpCodec.tryDecodeNativeBmp(rawBytes) ?: return null
        val out = ByteArrayOutputStream(rawBytes.size / 2)
        BmpCodec.writeBmp8BitRle8(decoded.indices, decoded.width, decoded.height, decoded.palette, out)
        val rleBytes = out.toByteArray()
        val finalBytes = if (rleBytes.size < rawBytes.size) rleBytes else rawBytes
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
