package com.example.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.max

data class GitHubReleaseInfo(
    val tagName: String,
    val title: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val publishedAt: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val apkSizeBytes: Long,
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: GitHubReleaseInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String, val latestTag: String?) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

/**
 * Gestor de actualizaciones OTA vía GitHub Releases para `vn-1993/photon-bmp`.
 * Sin dependencias externas: usa HttpURLConnection + org.json + FileProvider nativo de Android.
 */
object GitHubUpdateManager {

    const val GITHUB_OWNER = "vn-1993"
    const val GITHUB_REPO = "photon-bmp"
    const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    const val RELEASES_PAGE_URL =
        "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases"

    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 25_000
    private val VERSION_NUMBER_REGEX = Regex("\\d+")
    private val BODY_VERSION_CODE_REGEX = Regex("(?i)versionCode\\s*[:=]\\s*(\\d+)")

    /**
     * Consulta la API pública de GitHub Releases para verificar si hay una versión más reciente.
     */
    fun checkForUpdate(
        currentVersionName: String,
        currentVersionCode: Int,
    ): UpdateCheckResult {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(LATEST_RELEASE_API_URL)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "PhotonBMP-Android/$currentVersionName")
            }
            val code = conn.responseCode
            when (code) {
                HttpURLConnection.HTTP_OK -> {
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val release = parseReleaseJson(body)
                        ?: return UpdateCheckResult.Error("No se pudo interpretar la respuesta de GitHub")
                    if (isNewerVersion(release.tagName, release.releaseNotes, currentVersionName, currentVersionCode)) {
                        UpdateCheckResult.UpdateAvailable(release)
                    } else {
                        UpdateCheckResult.UpToDate(currentVersionName, release.tagName)
                    }
                }
                HttpURLConnection.HTTP_NOT_FOUND -> {
                    // El repositorio todavía no tiene ningún Release publicado
                    UpdateCheckResult.UpToDate(currentVersionName, latestTag = null)
                }
                403 -> {
                    UpdateCheckResult.Error("Límite temporal de consultas a GitHub alcanzado. Intenta en unos minutos.")
                }
                else -> {
                    UpdateCheckResult.Error("GitHub respondió con código HTTP $code")
                }
            }
        } catch (e: Throwable) {
            UpdateCheckResult.Error("Sin conexión con GitHub (${e.localizedMessage ?: "error de red"})")
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * Parsea el JSON devuelto por `GET /repos/{owner}/{repo}/releases/latest`.
     */
    @Suppress("UNCHECKED_CAST")
    fun parseReleaseJson(jsonText: String): GitHubReleaseInfo? {
        return try {
            val root = MiniJson.parse(jsonText) as? Map<String, Any?> ?: return null
            val tag = (root["tag_name"] as? String)?.trim().orEmpty()
            if (tag.isEmpty()) return null
            val title = (root["name"] as? String)?.trim().orEmpty().ifEmpty { tag }
            val notes = (root["body"] as? String)?.trim().orEmpty()
            val htmlUrl = (root["html_url"] as? String)?.trim().orEmpty().ifEmpty { RELEASES_PAGE_URL }
            val publishedAt = (root["published_at"] as? String)?.trim().orEmpty()

            var apkUrl: String? = null
            var apkName: String? = null
            var apkSize = 0L

            val assets = root["assets"] as? List<Any?>
            if (assets != null) {
                var fallbackUrl: String? = null
                var fallbackName: String? = null
                var fallbackSize = 0L
                for (entry in assets) {
                    val asset = entry as? Map<String, Any?> ?: continue
                    val name = (asset["name"] as? String).orEmpty()
                    if (!name.endsWith(".apk", ignoreCase = true)) continue
                    val dlUrl = (asset["browser_download_url"] as? String)?.trim().orEmpty()
                    if (dlUrl.isEmpty()) continue
                    val size = (asset["size"] as? Number)?.toLong() ?: 0L
                    if (name.contains("release", ignoreCase = true) || !name.contains("debug", ignoreCase = true)) {
                        apkUrl = dlUrl
                        apkName = name
                        apkSize = size
                        break
                    } else if (fallbackUrl == null) {
                        fallbackUrl = dlUrl
                        fallbackName = name
                        fallbackSize = size
                    }
                }
                if (apkUrl == null && fallbackUrl != null) {
                    apkUrl = fallbackUrl
                    apkName = fallbackName
                    apkSize = fallbackSize
                }
            }

            GitHubReleaseInfo(
                tagName = tag,
                title = title,
                releaseNotes = notes,
                htmlUrl = htmlUrl,
                publishedAt = publishedAt,
                apkDownloadUrl = apkUrl,
                apkFileName = apkName,
                apkSizeBytes = apkSize,
            )
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Compara un tag remoto de GitHub (ej. `v18.0`, `v17.1`, `18.0-v9`) con la versión instalada.
     * Si las notas del release incluyen `versionCode: N`, también lo respeta directamente.
     */
    fun isNewerVersion(
        remoteTag: String,
        releaseNotes: String,
        currentVersionName: String,
        currentVersionCode: Int,
    ): Boolean {
        val explicitCode = BODY_VERSION_CODE_REGEX.find(releaseNotes)?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (explicitCode != null) {
            return explicitCode > currentVersionCode
        }
        val remoteParts = extractNumericParts(remoteTag)
        val currentParts = extractNumericParts(currentVersionName)
        if (remoteParts.isEmpty()) return false
        if (currentParts.isEmpty()) return remoteTag.trim() != currentVersionName.trim()

        val maxLen = max(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    internal fun extractNumericParts(version: String): List<Int> =
        VERSION_NUMBER_REGEX.findAll(version).mapNotNull { it.value.toIntOrNull() }.toList()

    /**
     * Descarga el archivo APK a `cacheDir/updates/photon-update.apk` siguiendo redirecciones
     * de GitHub y reportando progreso en vivo. Valida la cabecera ZIP (`PK`) antes de terminar.
     */
    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        expectedBytes: Long,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): File {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val tmpFile = File(dir, "photon-update.apk.tmp")
        val finalFile = File(dir, "photon-update.apk")
        if (tmpFile.exists()) tmpFile.delete()

        var currentUrl = downloadUrl
        var redirects = 0
        var conn: HttpURLConnection? = null

        try {
            while (true) {
                currentCoroutineContext().ensureActive()
                conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("Accept", "application/octet-stream")
                    setRequestProperty("User-Agent", "PhotonBMP-Android-Updater")
                }
                val code = conn.responseCode
                if (code in listOf(
                        HttpURLConnection.HTTP_MOVED_TEMP,
                        HttpURLConnection.HTTP_MOVED_PERM,
                        HttpURLConnection.HTTP_SEE_OTHER,
                        307,
                        308,
                    )
                ) {
                    val loc = conn.getHeaderField("Location")
                        ?: throw IllegalStateException("Redirección sin destino")
                    conn.disconnect()
                    conn = null
                    redirects++
                    if (redirects > 8) throw IllegalStateException("Demasiadas redirecciones")
                    currentUrl = URL(URL(currentUrl), loc).toString()
                    continue
                }
                if (code != HttpURLConnection.HTTP_OK) {
                    throw IllegalStateException("Error HTTP $code al descargar APK")
                }
                break
            }

            val activeConn = conn
            val contentLength = activeConn.contentLengthLong.takeIf { it > 0L } ?: expectedBytes
            var downloaded = 0L
            var lastEmit = 0L
            val header = ByteArray(4)
            var headerRead = 0

            activeConn.inputStream.use { input ->
                FileOutputStream(tmpFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = input.read(buf)
                        if (n <= 0) break
                        if (headerRead < 4) {
                            val toCopy = minOf(4 - headerRead, n)
                            System.arraycopy(buf, 0, header, headerRead, toCopy)
                            headerRead += toCopy
                        }
                        output.write(buf, 0, n)
                        downloaded += n
                        val now = System.currentTimeMillis()
                        if (now - lastEmit >= 120L || downloaded == contentLength) {
                            lastEmit = now
                            onProgress(downloaded, contentLength)
                        }
                    }
                    output.flush()
                }
            }

            if (downloaded < 1024L || header[0] != 0x50.toByte() || header[1] != 0x4B.toByte()) {
                tmpFile.delete()
                throw IllegalStateException("El archivo descargado no es un APK válido")
            }

            if (finalFile.exists()) finalFile.delete()
            if (!tmpFile.renameTo(finalFile)) {
                tmpFile.copyTo(finalFile, overwrite = true)
                tmpFile.delete()
            }
            onProgress(downloaded, max(downloaded, contentLength))
            return finalFile
        } finally {
            conn?.disconnect()
        }
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }

    fun openReleasesInBrowser(context: Context, url: String = RELEASES_PAGE_URL) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

/**
 * Parser JSON mínimo en Kotlin puro (RFC 8259) sin depender de stubs Android `org.json`
 * para funcionar de forma idéntica en Android y en pruebas unitarias JVM.
 */
internal class MiniJson(private val s: String) {
    private var i = 0

    companion object {
        fun parse(text: String): Any? = MiniJson(text).parseValue()
    }

    private fun skipWs() {
        while (i < s.length && s[i].isWhitespace()) i++
    }

    private fun parseValue(): Any? {
        skipWs()
        if (i >= s.length) return null
        return when (s[i]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't' -> { i += 4; true }
            'f' -> { i += 5; false }
            'n' -> { i += 4; null }
            else -> parseNumber()
        }
    }

    private fun parseObject(): Map<String, Any?> {
        val map = LinkedHashMap<String, Any?>()
        i++ // '{'
        skipWs()
        if (i < s.length && s[i] == '}') { i++; return map }
        while (i < s.length) {
            skipWs()
            val key = parseString()
            skipWs()
            if (i < s.length && s[i] == ':') i++
            map[key] = parseValue()
            skipWs()
            if (i < s.length && s[i] == ',') {
                i++
            } else {
                if (i < s.length && s[i] == '}') i++
                break
            }
        }
        return map
    }

    private fun parseArray(): List<Any?> {
        val list = ArrayList<Any?>()
        i++ // '['
        skipWs()
        if (i < s.length && s[i] == ']') { i++; return list }
        while (i < s.length) {
            list.add(parseValue())
            skipWs()
            if (i < s.length && s[i] == ',') {
                i++
            } else {
                if (i < s.length && s[i] == ']') i++
                break
            }
        }
        return list
    }

    private fun parseString(): String {
        val sb = StringBuilder()
        i++ // '"'
        while (i < s.length) {
            val ch = s[i++]
            if (ch == '"') break
            if (ch == '\\' && i < s.length) {
                when (val esc = s[i++]) {
                    '"', '\\', '/' -> sb.append(esc)
                    'b' -> sb.append('\b')
                    'f' -> sb.append('\u000C')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    'u' -> if (i + 4 <= s.length) {
                        sb.append(s.substring(i, i + 4).toInt(16).toChar())
                        i += 4
                    }
                    else -> sb.append(esc)
                }
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun parseNumber(): Number {
        val start = i
        while (i < s.length && (s[i].isDigit() || s[i] in "+-.eE")) i++
        val token = s.substring(start, i)
        return token.toLongOrNull() ?: token.toDoubleOrNull() ?: 0L
    }
}
