package com.example.engine

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Receta de conversión SDI → DIS: asocia cada índice de color sólido del machote (SDI)
 * con el id del patrón de puntada que debe aplicarse sobre ese color en el diseño (DIS).
 * Las recetas se guardan para reutilizarlas en otros modelos con los mismos colores.
 */
data class ConversionProfile(
    val name: String,
    val patternByColorIdx: Map<Int, String>, // idx de color sólido → id de patrón
)

/**
 * Local repository persisting [ConversionProfile] recipes as JSON in app-private storage.
 */
class ConversionRepository(context: Context) {

    private val storageFile = File(context.filesDir, "photon_conversion_profiles_v1.json")

    fun load(): List<ConversionProfile> {
        if (!storageFile.exists()) return emptyList()
        return try {
            val root = JSONObject(storageFile.readText(Charsets.UTF_8))
            val arr = root.optJSONArray("profiles") ?: JSONArray()
            val out = ArrayList<ConversionProfile>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val mapObj = obj.optJSONObject("patternByColorIdx") ?: JSONObject()
                val map = LinkedHashMap<Int, String>()
                val keys = mapObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val idx = key.toIntOrNull() ?: continue
                    map[idx] = mapObj.getString(key)
                }
                out.add(
                    ConversionProfile(
                        name = obj.getString("name"),
                        patternByColorIdx = map,
                    )
                )
            }
            out
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun save(list: List<ConversionProfile>) {
        try {
            val root = JSONObject()
            val arr = JSONArray()
            for (profile in list) {
                val mapObj = JSONObject()
                for ((idx, patternId) in profile.patternByColorIdx) {
                    mapObj.put(idx.toString(), patternId)
                }
                arr.put(
                    JSONObject().apply {
                        put("name", profile.name)
                        put("patternByColorIdx", mapObj)
                    }
                )
            }
            root.put("profiles", arr)
            val tmpFile = File(storageFile.parentFile, "${storageFile.name}.tmp")
            tmpFile.writeText(root.toString(), Charsets.UTF_8)
            tmpFile.renameTo(storageFile)
        } catch (_: Throwable) {
            // Best-effort atomic write
        }
    }
}

/**
 * Carpetas de trabajo SDI / DIS sobre una carpeta base elegida por el usuario (SAF).
 *
 * El URI del árbol base se guarda en SharedPreferences. Dentro de esa carpeta se crean
 * (o reutilizan) las subcarpetas "SDI" (machotes de colores sólidos) y "DIS" (diseños
 * de trabajo ya convertidos con puntadas), usando DocumentsContract directamente.
 */
object SdiDisFolders {

    private const val PREFS_NAME = "photon_sdi_dis"
    private const val KEY_TREE_URI = "tree_uri"
    private const val BMP_MIME = "image/bmp"

    fun getTreeUri(context: Context): Uri? {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TREE_URI, null)
        return raw?.let { Uri.parse(it) }
    }

    fun setTreeUri(context: Context, uri: Uri) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TREE_URI, uri.toString())
            .apply()
    }

    /**
     * Escribe [bytes] como [fileName] dentro de la subcarpeta [subfolder] ("SDI" o "DIS")
     * de la carpeta base elegida. Devuelve false si no hay carpeta o algo falla.
     */
    fun writeBmpToSubfolder(
        context: Context,
        subfolder: String,
        fileName: String,
        bytes: ByteArray,
    ): Boolean {
        return try {
            val treeUri = getTreeUri(context) ?: return false
            val cr = context.contentResolver
            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val folderDocId = findOrCreateChildFolder(cr, treeUri, treeDocId, subfolder) ?: return false
            val folderUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, folderDocId)
            val fileUri = DocumentsContract.createDocument(cr, folderUri, BMP_MIME, fileName)
                ?: return false
            cr.openOutputStream(fileUri)?.use { out -> out.write(bytes) } ?: return false
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun findOrCreateChildFolder(
        cr: ContentResolver,
        treeUri: Uri,
        parentDocId: String,
        name: String,
    ): String? {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
        )
        cr.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            if (idCol < 0 || nameCol < 0) return@use
            while (cursor.moveToNext()) {
                val displayName = cursor.getString(nameCol)
                val mime = if (mimeCol >= 0) cursor.getString(mimeCol) else null
                if (displayName == name && mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                    return cursor.getString(idCol)
                }
            }
        }
        val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
        val created = DocumentsContract.createDocument(
            cr,
            parentUri,
            DocumentsContract.Document.MIME_TYPE_DIR,
            name,
        ) ?: return null
        return DocumentsContract.getDocumentId(created)
    }
}
