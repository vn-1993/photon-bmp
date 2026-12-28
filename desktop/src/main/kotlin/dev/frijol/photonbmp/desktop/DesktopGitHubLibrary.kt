package dev.frijol.photonbmp.desktop

import java.awt.Image
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import javax.imageio.ImageIO
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class DesktopLibCategory(val folderName: String) { SDI("SDI"), DIS("DIS"), PAT("PAT") }

data class DesktopTemplateItem(
    val id: String,
    val category: DesktopLibCategory,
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
    val displayTitle: String get() = baseName.replace('_', ' ').replace('-', ' ').trim().ifEmpty { bmpFileName }
}

/**
 * Cliente GitHub para las carpetas públicas `SDI/`, `DIS/` y `PAT/` de `vn-1993/photon-bmp`
 * con asociación automática `.bmp` <-> `.jpg`/`.png`/`.webp` y caché local en `%LOCALAPPDATA%\PhotonBMP\cache`.
 */
object DesktopGitHubLibrary {
    private const val OWNER = "vn-1993"
    private const val REPO = "photon-bmp"
    private const val CATALOG_TTL_MS = 5 * 60 * 1000L
    private val PHOTO_EXTS = listOf("webp", "jpg", "jpeg", "png", "gif")

    private fun cacheDir(): File {
        val base = System.getenv("LOCALAPPDATA")?.takeIf { it.isNotBlank() }
            ?: System.getProperty("user.home")
        return File(base, "PhotonBMP/cache").apply { mkdirs() }
    }

    @Suppress("UNCHECKED_CAST")
    fun pairFolderEntries(cat: DesktopLibCategory, jsonText: String): List<DesktopTemplateItem> {
        val arr = DesktopMiniJson.parse(jsonText) as? List<Any?> ?: return emptyList()
        data class Raw(val name: String, val base: String, val key: String, val ext: String, val url: String, val sha: String, val size: Long)
        val bmps = ArrayList<Raw>()
        val photos = HashMap<String, Raw>()
        for (o in arr) {
            val m = o as? Map<String, Any?> ?: continue
            if ((m["type"] as? String) != "file") continue
            val name = (m["name"] as? String)?.trim().orEmpty()
            val url = (m["download_url"] as? String)?.trim().orEmpty()
            if (name.isEmpty() || !name.contains('.') || url.isEmpty()) continue
            val sha = (m["sha"] as? String)?.trim().orEmpty().ifEmpty { name.hashCode().toString() }
            val size = (m["size"] as? Number)?.toLong() ?: 0L
            val dot = name.lastIndexOf('.')
            val base = name.substring(0, dot)
            val ext = name.substring(dot + 1).lowercase(Locale.ROOT)
            val key = base.lowercase(Locale.ROOT)
            val r = Raw(name, base, key, ext, url, sha, size)
            if (ext == "bmp") bmps.add(r)
            else if (ext in PHOTO_EXTS) {
                val prev = photos[key]
                if (prev == null || PHOTO_EXTS.indexOf(ext) < PHOTO_EXTS.indexOf(prev.ext)) photos[key] = r
            }
        }
        return bmps.map { b ->
            val p = photos[b.key]
            DesktopTemplateItem("${cat.folderName}/${b.key}", cat, b.base, b.name, b.url, b.sha, b.size, p?.name, p?.url, p?.sha)
        }.sortedWith(compareByDescending<DesktopTemplateItem> { it.hasCompanionPhoto }.thenBy { it.baseName.lowercase(Locale.ROOT) })
    }

    fun fetchAll(forceRefresh: Boolean = false): Pair<List<DesktopTemplateItem>, String?> {
        val out = ArrayList<DesktopTemplateItem>()
        var err: String? = null
        for (cat in DesktopLibCategory.entries) {
            val cFile = File(cacheDir(), "catalog_${cat.folderName}.json")
            if (!forceRefresh && cFile.exists() && System.currentTimeMillis() - cFile.lastModified() < CATALOG_TTL_MS) {
                val txt = runCatching { cFile.readText(Charsets.UTF_8) }.getOrNull()
                if (txt != null) { out.addAll(pairFolderEntries(cat, txt)); continue }
            }
            val (body, netErr) = httpGetText("https://api.github.com/repos/$OWNER/$REPO/contents/${cat.folderName}")
            if (body != null) {
                runCatching { cFile.writeText(body, Charsets.UTF_8) }
                out.addAll(pairFolderEntries(cat, body))
            } else {
                if (netErr != null && netErr != "404") err = netErr
                if (cFile.exists()) runCatching { out.addAll(pairFolderEntries(cat, cFile.readText(Charsets.UTF_8))) }
            }
        }
        return out to (if (out.isEmpty()) err else null)
    }

    fun downloadBmpBytes(item: DesktopTemplateItem): ByteArray? {
        val dir = File(cacheDir(), "bmps").apply { mkdirs() }
        val file = File(dir, "${item.bmpSha.replace(Regex("[^a-zA-Z0-9_-]"), "_")}.bmp")
        if (file.exists() && file.length() >= 54L) {
            runCatching { file.readBytes() }.getOrNull()?.let { return it }
        }
        val bytes = httpGetBytes(item.bmpDownloadUrl) ?: return null
        runCatching { file.writeBytes(bytes) }
        return bytes
    }

    fun loadThumbnail(item: DesktopTemplateItem, showBmp: Boolean = false, maxDim: Int = 280): BufferedImage? {
        val useBmp = showBmp || !item.hasCompanionPhoto
        val sha = if (useBmp) item.bmpSha else (item.previewSha ?: item.bmpSha)
        val url = if (useBmp) item.bmpDownloadUrl else (item.previewDownloadUrl ?: item.bmpDownloadUrl)
        val dir = File(cacheDir(), "thumbs").apply { mkdirs() }
        val cached = File(dir, "${sha.replace(Regex("[^a-zA-Z0-9_-]"), "_")}_${if (useBmp) "b" else "p"}.png")
        if (cached.exists() && cached.length() > 0L) {
            runCatching { ImageIO.read(cached) }.getOrNull()?.let { return it }
        }
        val bytes = if (useBmp) downloadBmpBytes(item) else httpGetBytes(url)
        if (bytes == null) return null
        val img = if (useBmp) {
            val dec = DesktopBmpCodec.decodeImageBytes(bytes) ?: return null
            downsampleIndexed(dec.indices, dec.width, dec.height, dec.palette, maxDim)
        } else {
            val raw = runCatching { ImageIO.read(ByteArrayInputStream(bytes)) }.getOrNull() ?: return null
            scaleBuffered(raw, maxDim)
        }
        runCatching { ImageIO.write(img, "png", cached) }
        return img
    }

    private fun downsampleIndexed(idx: ByteArray, w: Int, h: Int, pal: ByteArray, maxDim: Int): BufferedImage {
        val s = min(1f, maxDim.toFloat() / max(1, max(w, h)).toFloat())
        val pw = max(2, (w * s).roundToInt()); val ph = max(2, (h * s).roundToInt())
        val px = IntArray(pw * ph)
        for (py in 0 until ph) {
            val sy = ((py.toLong() * h) / ph).toInt().coerceIn(0, h - 1)
            val sr = sy * w; val dr = py * pw
            for (x in 0 until pw) {
                val sx = ((x.toLong() * w) / pw).toInt().coerceIn(0, w - 1)
                val ci = (idx[sr + sx].toInt() and 0xFF) * 3
                val r = if (ci + 2 < pal.size) pal[ci].toInt() and 0xFF else 0
                val g = if (ci + 2 < pal.size) pal[ci + 1].toInt() and 0xFF else 0
                val b = if (ci + 2 < pal.size) pal[ci + 2].toInt() and 0xFF else 0
                px[dr + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return BufferedImage(pw, ph, BufferedImage.TYPE_INT_ARGB).apply { setRGB(0, 0, pw, ph, px, 0, pw) }
    }

    private fun scaleBuffered(src: BufferedImage, maxDim: Int): BufferedImage {
        val longest = max(src.width, src.height)
        if (longest <= maxDim) return src
        val s = maxDim.toFloat() / longest.toFloat()
        val pw = max(2, (src.width * s).roundToInt()); val ph = max(2, (src.height * s).roundToInt())
        val dst = BufferedImage(pw, ph, BufferedImage.TYPE_INT_ARGB)
        val g = dst.createGraphics()
        g.drawImage(src.getScaledInstance(pw, ph, Image.SCALE_SMOOTH), 0, 0, null)
        g.dispose()
        return dst
    }

    private fun httpGetText(rawUrl: String): Pair<String?, String?> {
        var conn: HttpURLConnection? = null
        return try {
            conn = (java.net.URI.create(rawUrl).toURL().openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"; connectTimeout = 12_000; readTimeout = 25_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "PhotonBMP-Windows/${DesktopUpdateManager.currentVersionName}")
            }
            when (val code = conn.responseCode) {
                200 -> conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() } to null
                404 -> null to "404"
                else -> null to "HTTP $code"
            }
        } catch (e: Throwable) {
            null to (e.localizedMessage ?: "Sin conexión")
        } finally { conn?.disconnect() }
    }

    private fun httpGetBytes(rawUrl: String): ByteArray? {
        var cur = rawUrl; var red = 0
        while (red < 5) {
            var conn: HttpURLConnection? = null
            try {
                conn = (java.net.URI.create(cur).toURL().openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"; instanceFollowRedirects = false
                    connectTimeout = 12_000; readTimeout = 30_000
                    setRequestProperty("User-Agent", "PhotonBMP-Windows/${DesktopUpdateManager.currentVersionName}")
                }
                val code = conn.responseCode
                if (code in 300..399) { cur = conn.getHeaderField("Location") ?: return null; red++; continue }
                if (code != 200) return null
                return conn.inputStream.use { it.readBytes() }
            } catch (_: Throwable) { return null } finally { conn?.disconnect() }
        }
        return null
    }

    fun formatSize(bytes: Long): String = when {
        bytes <= 0L -> ""
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    }
}

internal class DesktopMiniJson(private val s: String) {
    private var i = 0
    companion object { fun parse(text: String): Any? = DesktopMiniJson(text).parseVal() }
    private fun ws() { while (i < s.length && s[i].isWhitespace()) i++ }
    private fun parseVal(): Any? {
        ws(); if (i >= s.length) return null
        return when (s[i]) {
            '{' -> parseObj(); '[' -> parseArr(); '"' -> parseStr()
            't' -> { i += 4; true }; 'f' -> { i += 5; false }; 'n' -> { i += 4; null }
            else -> parseNum()
        }
    }
    private fun parseObj(): Map<String, Any?> {
        val m = LinkedHashMap<String, Any?>(); i++; ws()
        if (i < s.length && s[i] == '}') { i++; return m }
        while (i < s.length) {
            ws(); val k = parseStr(); ws(); if (i < s.length && s[i] == ':') i++
            m[k] = parseVal(); ws()
            if (i < s.length && s[i] == ',') i++ else { if (i < s.length && s[i] == '}') i++; break }
        }
        return m
    }
    private fun parseArr(): List<Any?> {
        val l = ArrayList<Any?>(); i++; ws()
        if (i < s.length && s[i] == ']') { i++; return l }
        while (i < s.length) {
            l.add(parseVal()); ws()
            if (i < s.length && s[i] == ',') i++ else { if (i < s.length && s[i] == ']') i++; break }
        }
        return l
    }
    private fun parseStr(): String {
        val sb = StringBuilder(); i++
        while (i < s.length) {
            val ch = s[i++]
            if (ch == '"') break
            if (ch == '\\' && i < s.length) {
                when (val e = s[i++]) {
                    '"', '\\', '/' -> sb.append(e); 'b' -> sb.append('\b'); 'f' -> sb.append('\u000C')
                    'n' -> sb.append('\n'); 'r' -> sb.append('\r'); 't' -> sb.append('\t')
                    'u' -> if (i + 4 <= s.length) { sb.append(s.substring(i, i + 4).toInt(16).toChar()); i += 4 }
                    else -> sb.append(e)
                }
            } else sb.append(ch)
        }
        return sb.toString()
    }
    private fun parseNum(): Number {
        val st = i; while (i < s.length && (s[i].isDigit() || s[i] in "+-.eE")) i++
        val t = s.substring(st, i); return t.toLongOrNull() ?: t.toDoubleOrNull() ?: 0L
    }
}
