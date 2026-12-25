package com.example.library

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class RemoteDocLinks(
    val manualUrl: String = "",
    val videoTutorialUrl: String = "",
)

/**
 * Conecta Photon BMP con `docs/links.json` y `docs/tools/<id>/demo.gif` en GitHub.
 * - Si `manual_url` o `video_tutorial_url` están vacíos, los botones permanecen ocultos en el menú.
 * - Si una carpeta de herramienta no tiene `demo.gif`, solo se muestra la explicación de texto.
 */
object RemoteDocsManager {
    private const val LINKS_URL = "https://raw.githubusercontent.com/vn-1993/photon-bmp/main/docs/links.json"
    private const val TOOL_GIF_BASE = "https://raw.githubusercontent.com/vn-1993/photon-bmp/main/docs/tools"
    private const val PREFS = "photon_remote_docs_v28"
    private const val KEY_MANUAL = "manual_url"
    private const val KEY_VIDEO = "video_tutorial_url"

    @Volatile
    private var cachedLinks: RemoteDocLinks? = null

    fun getCachedLinks(context: Context): RemoteDocLinks {
        cachedLinks?.let { return it }
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val loaded = RemoteDocLinks(
            manualUrl = prefs.getString(KEY_MANUAL, "")?.trim().orEmpty(),
            videoTutorialUrl = prefs.getString(KEY_VIDEO, "")?.trim().orEmpty(),
        )
        cachedLinks = loaded
        return loaded
    }

    suspend fun fetchLinks(context: Context): RemoteDocLinks = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(LINKS_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 3500
                readTimeout = 3500
                requestMethod = "GET"
                setRequestProperty("Cache-Control", "no-cache")
            }
            try {
                if (conn.responseCode in 200..299) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(body)
                    val manual = sanitizeUrl(json.optString("manual_url", ""))
                    val video = sanitizeUrl(json.optString("video_tutorial_url", ""))
                    val links = RemoteDocLinks(manualUrl = manual, videoTutorialUrl = video)
                    cachedLinks = links
                    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                        .edit()
                        .putString(KEY_MANUAL, manual)
                        .putString(KEY_VIDEO, video)
                        .apply()
                    return@withContext links
                }
            } finally {
                conn.disconnect()
            }
        }
        getCachedLinks(context)
    }

    private fun sanitizeUrl(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else ""
    }

    /**
     * Descarga y cachea `docs/tools/<toolId>/demo.gif` desde GitHub si existe.
     * Devuelve `null` si aún no se ha subido un GIF para esa herramienta.
     */
    suspend fun fetchToolGifFile(context: Context, toolId: String): File? = withContext(Dispatchers.IO) {
        val safeId = toolId.lowercase().filter { it.isLetterOrDigit() || it == '_' }
        if (safeId.isBlank()) return@withContext null

        val cacheDir = File(context.cacheDir, "tool_gifs").apply { mkdirs() }
        val target = File(cacheDir, "$safeId.gif")
        val url = "$TOOL_GIF_BASE/$safeId/demo.gif"

        val freshEnough = target.exists() && target.length() > 100L &&
            (System.currentTimeMillis() - target.lastModified() < 12 * 60 * 60 * 1000L)
        if (freshEnough) return@withContext target

        runCatching {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 3000
                readTimeout = 4500
                requestMethod = "GET"
            }
            try {
                if (conn.responseCode == 200) {
                    val bytes = conn.inputStream.use { it.readBytes() }
                    if (bytes.size > 100) {
                        target.writeBytes(bytes)
                        return@withContext target
                    }
                } else if (conn.responseCode == 404 && target.exists()) {
                    target.delete()
                }
            } finally {
                conn.disconnect()
            }
        }

        if (target.exists() && target.length() > 100L) target else null
    }
}
