package com.example.library

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

data class RecentWorkItem(
    val id: String,
    val name: String,
    val width: Int,
    val height: Int,
    val uriString: String = "",
    val templateId: String = "",
    val thumbPath: String = "",
    val timestamp: Long = System.currentTimeMillis(),
)

/**
 * Persiste los últimos trabajos abiertos por el usuario en SharedPreferences + miniaturas PNG locales.
 * Reemplaza a la antigua «Galería» en la pantalla de inicio minimalista.
 */
object RecentWorksManager {
    private const val PREFS = "photon_recent_works_v28"
    private const val KEY_LIST = "recent_list_json"
    private const val MAX_ITEMS = 12
    private const val THUMB_MAX_DIM = 220

    fun loadAll(context: Context): List<RecentWorkItem> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LIST, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").ifBlank { continue }
                    add(
                        RecentWorkItem(
                            id = id,
                            name = o.optString("name", id),
                            width = o.optInt("width", 0),
                            height = o.optInt("height", 0),
                            uriString = o.optString("uriString", ""),
                            templateId = o.optString("templateId", ""),
                            thumbPath = o.optString("thumbPath", ""),
                            timestamp = o.optLong("timestamp", 0L),
                        )
                    )
                }
            }.sortedByDescending { it.timestamp }
        }.getOrDefault(emptyList())
    }

    fun record(
        context: Context,
        name: String,
        width: Int,
        height: Int,
        bitmap: Bitmap? = null,
        uriString: String = "",
        templateId: String = "",
    ) {
        val appContext = context.applicationContext
        val safeKey = (templateId.ifBlank { uriString.ifBlank { "${name}_${width}x${height}" } })
        val id = safeKey.hashCode().toUInt().toString(16)
        val thumbDir = File(appContext.filesDir, "recent_thumbs").apply { mkdirs() }
        val thumbFile = File(thumbDir, "thumb_$id.png")

        if (bitmap != null && !bitmap.isRecycled && bitmap.width > 0 && bitmap.height > 0) {
            runCatching {
                val maxSide = max(bitmap.width, bitmap.height)
                val scale = if (maxSide > THUMB_MAX_DIM) THUMB_MAX_DIM.toFloat() / maxSide else 1f
                val tw = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
                val th = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(bitmap, tw, th, false)
                FileOutputStream(thumbFile).use { out ->
                    scaled.compress(Bitmap.CompressFormat.PNG, 90, out)
                }
                if (scaled !== bitmap) scaled.recycle()
            }
        }

        val current = loadAll(appContext).toMutableList()
        current.removeAll { it.id == id || (it.name == name && it.uriString == uriString && it.templateId == templateId) }
        current.add(
            0,
            RecentWorkItem(
                id = id,
                name = name.ifBlank { "Sin título" },
                width = width,
                height = height,
                uriString = uriString,
                templateId = templateId,
                thumbPath = if (thumbFile.exists()) thumbFile.absolutePath else "",
                timestamp = System.currentTimeMillis(),
            ),
        )
        val trimmed = current.take(MAX_ITEMS)
        saveList(appContext, trimmed)
    }

    fun remove(context: Context, id: String) {
        val appContext = context.applicationContext
        val current = loadAll(appContext).toMutableList()
        val removed = current.filter { it.id == id }
        removed.forEach { if (it.thumbPath.isNotBlank()) runCatching { File(it.thumbPath).delete() } }
        current.removeAll { it.id == id }
        saveList(appContext, current)
    }

    fun loadThumbBitmap(item: RecentWorkItem): Bitmap? {
        if (item.thumbPath.isBlank()) return null
        val f = File(item.thumbPath)
        if (!f.exists()) return null
        return runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()
    }

    private fun saveList(context: Context, list: List<RecentWorkItem>) {
        val arr = JSONArray()
        for (item in list) {
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("width", item.width)
                    put("height", item.height)
                    put("uriString", item.uriString)
                    put("templateId", item.templateId)
                    put("thumbPath", item.thumbPath)
                    put("timestamp", item.timestamp)
                }
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LIST, arr.toString())
            .apply()
    }
}
