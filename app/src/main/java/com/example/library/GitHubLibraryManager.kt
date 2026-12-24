package com.example.library

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.BuildConfig
import com.example.engine.BmpCodec
import com.example.update.GitHubUpdateManager
import com.example.update.MiniJson
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Carpetas públicas de la biblioteca de plantillas en GitHub (`vn-1993/photon-bmp`):
 * - `SDI/`: diseños/machotes SDI
 * - `DIS/`: diseños DIS / 8 sistemas
 * - `PAT/`: patterns / puntadas
 */
enum class LibraryCategory(val folderName: String, val label: String) {
    SDI("SDI", "SDI"),
    DIS("DIS", "DIS"),
    PAT("PAT", "PAT"),
}

/**
 * Una plantilla de la biblioteca de GitHub:
 * Siempre referencia un archivo `.bmp` real y opcionalmente una foto/portada asociada
 * (`.jpg`, `.jpeg`, `.png`, `.webp`, `.gif`, etc.) que comparte el mismo nombre base.
 * En la pantalla inicial se muestra la foto asociada (o el propio BMP si no tiene foto)
 * y al tocarla siempre se abre el `.bmp` exacto de 8 bits.
 */
data class GitHubTemplateItem(
    val id: String,
    val category: LibraryCategory,
    val baseName: String,
    val bmpFileName: String,
    val bmpDownloadUrl: String,
    val bmpSha: String,
    val bmpSizeBytes: Long,
    val previewFileName: String? = null,
    val previewDownloadUrl: String? = null,
    val previewSha: String? = null,
) {
    val hasCompanionPhoto: Boolean get() = !previewDownloadUrl.isNullOrBlank()
    val cardThumbUrl: String get() = previewDownloadUrl ?: bmpDownloadUrl
    val cardThumbSha: String get() = previewSha ?: bmpSha
    val cardThumbIsBmp: Boolean get() = previewDownloadUrl == null

    val displayTitle: String
        get() = baseName
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
            .ifEmpty { bmpFileName }
}

data class LibraryFetchResult(
    val items: List<GitHubTemplateItem>,
    val fromCache: Boolean = false,
    val errorMessage: String? = null,
)

/**
 * Cliente ligero y sin dependencias externas para listar, asociar y cachear plantillas
 * desde las carpetas `SDI/`, `DIS/` y `PAT/` de `vn-1993/photon-bmp`.
 */
object GitHubLibraryManager {

    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 30_000
    private const val CATALOG_TTL_MS = 5 * 60 * 1000L // 5 minutos

    private val COMPANION_IMAGE_EXTENSIONS = listOf("webp", "jpg", "jpeg", "png", "gif")

    fun contentsApiUrl(category: LibraryCategory): String =
        "https://api.github.com/repos/${GitHubUpdateManager.GITHUB_OWNER}/${GitHubUpdateManager.GITHUB_REPO}/contents/${category.folderName}"

    /**
     * Parsea el arreglo JSON devuelto por `GET /repos/{owner}/{repo}/contents/{folder}`
     * y asocia cada `.bmp` con cualquier imagen portada (`.jpg`, `.png`, `.webp`, etc.)
     * que tenga exactamente el mismo nombre base (sin distinguir mayúsculas/minúsculas).
     */
    @Suppress("UNCHECKED_CAST")
    fun pairFolderEntries(category: LibraryCategory, jsonText: String): List<GitHubTemplateItem> {
        val parsed = MiniJson.parse(jsonText) as? List<Any?> ?: return emptyList()

        data class RawEntry(
            val name: String,
            val baseName: String,
            val key: String,
            val ext: String,
            val downloadUrl: String,
            val sha: String,
            val size: Long,
        )

        val bmps = ArrayList<RawEntry>()
        val companionsByKey = HashMap<String, RawEntry>()

        for (item in parsed) {
            val map = item as? Map<String, Any?> ?: continue
            val type = (map["type"] as? String).orEmpty()
            if (type != "file") continue
            val name = (map["name"] as? String)?.trim().orEmpty()
            if (name.isEmpty() || !name.contains('.')) continue
            val downloadUrl = (map["download_url"] as? String)?.trim().orEmpty()
            if (downloadUrl.isEmpty()) continue
            val sha = (map["sha"] as? String)?.trim().orEmpty().ifEmpty { name.hashCode().toString() }
            val size = (map["size"] as? Number)?.toLong() ?: 0L

            val dot = name.lastIndexOf('.')
            val baseName = name.substring(0, dot)
            val ext = name.substring(dot + 1).lowercase(Locale.ROOT)
            if (baseName.isEmpty()) continue
            val key = baseName.lowercase(Locale.ROOT)

            val entry = RawEntry(name, baseName, key, ext, downloadUrl, sha, size)
            if (ext == "bmp") {
                bmps.add(entry)
            } else if (ext in COMPANION_IMAGE_EXTENSIONS) {
                val existing = companionsByKey[key]
                if (existing == null || companionPriority(ext) < companionPriority(existing.ext)) {
                    companionsByKey[key] = entry
                }
            }
        }

        // Ordenar: primero las que traen foto portada asociada, luego alfabéticamente por nombre
        return bmps
            .map { bmp ->
                val photo = companionsByKey[bmp.key]
                GitHubTemplateItem(
                    id = "${category.folderName}/${bmp.key}",
                    category = category,
                    baseName = bmp.baseName,
                    bmpFileName = bmp.name,
                    bmpDownloadUrl = bmp.downloadUrl,
                    bmpSha = bmp.sha,
                    bmpSizeBytes = bmp.size,
                    previewFileName = photo?.name,
                    previewDownloadUrl = photo?.downloadUrl,
                    previewSha = photo?.sha,
                )
            }
            .sortedWith(
                compareByDescending<GitHubTemplateItem> { it.hasCompanionPhoto }
                    .thenBy { it.baseName.lowercase(Locale.ROOT) }
            )
    }

    private fun companionPriority(ext: String): Int {
        val idx = COMPANION_IMAGE_EXTENSIONS.indexOf(ext)
        return if (idx >= 0) idx else 99
    }

    private fun cacheRoot(context: Context): File =
        File(context.cacheDir, "github_bmp_lib").apply { mkdirs() }

    private fun catalogFile(context: Context, category: LibraryCategory): File =
        File(cacheRoot(context), "catalog_${category.folderName}.json")

    private fun thumbFile(context: Context, sha: String, isBmp: Boolean): File {
        val dir = File(cacheRoot(context), "thumbs").apply { mkdirs() }
        val safe = sha.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val tag = if (isBmp) "bmp" else "img"
        return File(dir, "${safe}_${tag}.png")
    }

    private fun bmpFile(context: Context, sha: String): File {
        val dir = File(cacheRoot(context), "bmps").apply { mkdirs() }
        val safe = sha.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(dir, "$safe.bmp")
    }

    /**
     * Carga el catálogo completo de `SDI/`, `DIS/` y `PAT/` desde GitHub con caché local en disco.
     */
    fun fetchAllCategories(
        context: Context,
        forceRefresh: Boolean = false,
    ): LibraryFetchResult {
        val allItems = ArrayList<GitHubTemplateItem>()
        var anyNetworkError: String? = null
        var usedCacheOnly = true

        for (cat in LibraryCategory.entries) {
            val cFile = catalogFile(context, cat)
            val cacheFresh = !forceRefresh && cFile.exists() && (System.currentTimeMillis() - cFile.lastModified() < CATALOG_TTL_MS)
            if (cacheFresh) {
                val cachedText = runCatching { cFile.readText(Charsets.UTF_8) }.getOrNull()
                if (cachedText != null) {
                    allItems.addAll(pairFolderEntries(cat, cachedText))
                    continue
                }
            }

            val fetched = fetchFolderJson(cat)
            if (fetched.first != null) {
                usedCacheOnly = false
                runCatching { cFile.writeText(fetched.first!!, Charsets.UTF_8) }
                allItems.addAll(pairFolderEntries(cat, fetched.first!!))
            } else {
                // Si la carpeta aún no existe (404) no es error fatal; si hay caché previa la usamos
                if (fetched.second != null && fetched.second != "NOT_FOUND") {
                    anyNetworkError = fetched.second
                }
                if (cFile.exists()) {
                    val fallback = runCatching { cFile.readText(Charsets.UTF_8) }.getOrNull()
                    if (fallback != null) {
                        allItems.addAll(pairFolderEntries(cat, fallback))
                    }
                }
            }
        }

        return LibraryFetchResult(
            items = allItems,
            fromCache = usedCacheOnly && allItems.isNotEmpty(),
            errorMessage = if (allItems.isEmpty()) anyNetworkError else null,
        )
    }

    private fun fetchFolderJson(category: LibraryCategory): Pair<String?, String?> {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(contentsApiUrl(category))
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "PhotonBMP-Android/${BuildConfig.VERSION_NAME}")
            }
            when (val code = conn.responseCode) {
                HttpURLConnection.HTTP_OK -> {
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    body to null
                }
                HttpURLConnection.HTTP_NOT_FOUND -> null to "NOT_FOUND"
                403 -> null to "Límite temporal de GitHub alcanzado. Intenta de nuevo en unos minutos."
                else -> null to "GitHub respondió HTTP $code"
            }
        } catch (e: Throwable) {
            null to "Sin conexión con GitHub (${e.localizedMessage ?: "error de red"})"
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * Descarga (o recupera de caché) una miniatura ligera para la tarjeta del grid.
     * - Si [showBmpPreview] es false y existe foto portada (`.jpg`/`.png`/`.webp`), baja la foto.
     * - Si [showBmpPreview] es true o no existe foto portada, genera miniatura directa desde el `.bmp`.
     */
    fun loadThumbnailBitmap(
        context: Context,
        item: GitHubTemplateItem,
        showBmpPreview: Boolean = false,
        maxDim: Int = 480,
    ): Bitmap? {
        val useBmp = showBmpPreview || item.cardThumbIsBmp
        val sha = if (useBmp) item.bmpSha else item.cardThumbSha
        val url = if (useBmp) item.bmpDownloadUrl else item.cardThumbUrl
        val cached = thumbFile(context, sha, isBmp = useBmp)

        if (cached.exists() && cached.length() > 0L) {
            BitmapFactory.decodeFile(cached.absolutePath)?.let { return it }
        }

        val bytes = if (useBmp) {
            // Reutilizar el caché de BMP completo si ya fue descargado
            val cachedBmp = bmpFile(context, item.bmpSha)
            if (cachedBmp.exists() && cachedBmp.length() > 0L) {
                runCatching { cachedBmp.readBytes() }.getOrNull()
            } else {
                downloadBytes(url)
            }
        } else {
            downloadBytes(url)
        } ?: return null

        val bmp: Bitmap = if (useBmp) {
            val decoded = BmpCodec.decodeImageBytes(bytes) ?: return null
            buildDownsampledIndexedPreview(
                indices = decoded.indices,
                width = decoded.width,
                height = decoded.height,
                palette = decoded.palette,
                maxDim = maxDim,
            )
        } else {
            decodeScaledBitmap(bytes, maxDim) ?: return null
        }

        runCatching {
            FileOutputStream(cached).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 90, out)
            }
        }
        return bmp
    }

    /**
     * Descarga (o lee de caché por SHA) los bytes exactos del `.bmp` de 8 bits para abrirlo en el estudio.
     */
    fun downloadBmpBytes(context: Context, item: GitHubTemplateItem): ByteArray? {
        val cached = bmpFile(context, item.bmpSha)
        if (cached.exists() && cached.length() > 0L) {
            val bytes = runCatching { cached.readBytes() }.getOrNull()
            if (bytes != null && bytes.size >= 54) return bytes
        }
        val bytes = downloadBytes(item.bmpDownloadUrl) ?: return null
        runCatching { cached.writeBytes(bytes) }
        return bytes
    }

    private fun downloadBytes(rawUrl: String): ByteArray? {
        var currentUrl = rawUrl
        var redirects = 0
        while (redirects < 5) {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("User-Agent", "PhotonBMP-Android/${BuildConfig.VERSION_NAME}")
                }
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location") ?: return null
                    currentUrl = loc
                    redirects++
                    continue
                }
                if (code != HttpURLConnection.HTTP_OK) return null
                return conn.inputStream.use { it.readBytes() }
            } catch (_: Throwable) {
                return null
            } finally {
                conn?.disconnect()
            }
        }
        return null
    }

    private fun decodeScaledBitmap(bytes: ByteArray, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val bw = bounds.outWidth
        val bh = bounds.outHeight
        if (bw <= 0 || bh <= 0) return null
        var sample = 1
        while (max(bw / sample, bh / sample) > maxDim * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        val longest = max(decoded.width, decoded.height)
        if (longest <= maxDim) return decoded
        val scale = maxDim.toFloat() / longest.toFloat()
        val scaled = Bitmap.createScaledBitmap(
            decoded,
            max(2, (decoded.width * scale).roundToInt()),
            max(2, (decoded.height * scale).roundToInt()),
            true,
        )
        decoded.recycle()
        return scaled
    }

    private fun buildDownsampledIndexedPreview(
        indices: ByteArray,
        width: Int,
        height: Int,
        palette: ByteArray,
        maxDim: Int,
    ): Bitmap {
        val longest = max(width, height)
        val scale = min(1f, maxDim.toFloat() / max(1, longest).toFloat())
        val pw = max(2, (width * scale).roundToInt())
        val ph = max(2, (height * scale).roundToInt())
        val pixels = IntArray(pw * ph)
        for (py in 0 until ph) {
            val sy = ((py.toLong() * height) / ph).toInt().coerceIn(0, height - 1)
            val srcRow = sy * width
            val dstRow = py * pw
            for (px in 0 until pw) {
                val sx = ((px.toLong() * width) / pw).toInt().coerceIn(0, width - 1)
                val ci = (indices[srcRow + sx].toInt() and 0xFF) * 3
                val r = if (ci + 2 < palette.size) palette[ci].toInt() and 0xFF else 0
                val g = if (ci + 2 < palette.size) palette[ci + 1].toInt() and 0xFF else 0
                val b = if (ci + 2 < palette.size) palette[ci + 2].toInt() and 0xFF else 0
                pixels[dstRow + px] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return Bitmap.createBitmap(pixels, pw, ph, Bitmap.Config.ARGB_8888)
    }

    fun formatSize(bytes: Long): String {
        if (bytes <= 0L) return ""
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
            else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        }
    }
}
