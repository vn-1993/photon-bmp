package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File

/**
 * Guarda archivos BMP 8-bit automáticamente dentro de `Pictures/Photon/`
 * sin pedirle al usuario elegir carpeta cada vez.
 */
object AutoPicturesSaver {
    private const val SUBFOLDER_NAME = "Photon"

    fun sanitizeBmpFileName(rawName: String): String {
        val base = rawName.trim()
            .removeSuffix(".bmp")
            .removeSuffix(".BMP")
            .replace(Regex("[^a-zA-Z0-9._ -]"), "_")
            .trim(' ', '.', '_')
            .ifBlank { "diseno_photon" }
        return "$base.bmp"
    }

    /**
     * Guarda [bmpBytes] en `Pictures/Photon/<nombre>.bmp`.
     * Devuelve `(uriGuardada, nombreArchivoFinal)` o `(null, nombreArchivoFinal)` si falló.
     */
    fun saveBmpToPicturesPhoton(
        context: Context,
        rawName: String,
        bmpBytes: ByteArray,
    ): Pair<Uri?, String> {
        val fileName = sanitizeBmpFileName(rawName)
        val appContext = context.applicationContext

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val cr = appContext.contentResolver
            val relativePath = "${Environment.DIRECTORY_PICTURES}/$SUBFOLDER_NAME"
            val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI

            // 1. Intentar sobrescribir si ya existe un archivo con el mismo nombre en Pictures/Photon
            val existingUri = runCatching {
                cr.query(
                    collection,
                    arrayOf(MediaStore.Images.Media._ID),
                    "${MediaStore.Images.Media.DISPLAY_NAME} = ? AND ${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?",
                    arrayOf(fileName, "%$relativePath%"),
                    null,
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val id = cursor.getLong(0)
                        Uri.withAppendedPath(collection, id.toString())
                    } else null
                }
            }.getOrNull()

            if (existingUri != null) {
                val overwritten = runCatching {
                    cr.openOutputStream(existingUri, "wt")?.use { out ->
                        out.write(bmpBytes)
                        out.flush()
                    } != null
                }.getOrDefault(false)
                if (overwritten) {
                    return existingUri to fileName
                }
            }

            // 2. Insertar nuevo archivo en MediaStore Pictures/Photon
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/bmp")
                put(MediaStore.Images.Media.RELATIVE_PATH, relativePath)
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val newUri = runCatching { cr.insert(collection, values) }.getOrNull()
            if (newUri != null) {
                val wrote = runCatching {
                    cr.openOutputStream(newUri)?.use { out ->
                        out.write(bmpBytes)
                        out.flush()
                    } != null
                }.getOrDefault(false)
                if (wrote) {
                    runCatching {
                        val doneValues = ContentValues().apply {
                            put(MediaStore.Images.Media.IS_PENDING, 0)
                        }
                        cr.update(newUri, doneValues, null, null)
                    }
                    return newUri to fileName
                } else {
                    runCatching { cr.delete(newUri, null, null) }
                }
            }
            return null to fileName
        }

        // Fallback Android 7–9 (API 24–28)
        return runCatching {
            val publicPics = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            val publicDir = File(publicPics, SUBFOLDER_NAME)
            val targetDir = if (publicDir.exists() || publicDir.mkdirs()) {
                publicDir
            } else {
                File(appContext.getExternalFilesDir(Environment.DIRECTORY_PICTURES), SUBFOLDER_NAME).apply {
                    mkdirs()
                }
            }
            val target = File(targetDir, fileName)
            target.writeBytes(bmpBytes)
            MediaScannerConnection.scanFile(
                appContext,
                arrayOf(target.absolutePath),
                arrayOf("image/bmp"),
                null,
            )
            Uri.fromFile(target) to fileName
        }.getOrElse { null to fileName }
    }
}
