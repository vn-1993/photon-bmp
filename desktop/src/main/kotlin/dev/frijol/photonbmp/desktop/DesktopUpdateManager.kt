package dev.frijol.photonbmp.desktop

import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.Properties
import kotlin.math.max

data class DesktopReleaseInfo(
    val tagName: String,
    val title: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val publishedAt: String,
    /** URL de descarga del asset fijo `PhotonBMP-win64-setup.exe`; null si el release no lo trae. */
    val setupDownloadUrl: String?,
    val setupFileName: String?,
    val setupSizeBytes: Long,
)

sealed interface DesktopUpdateCheckResult {
    data class UpdateAvailable(val release: DesktopReleaseInfo) : DesktopUpdateCheckResult
    data class UpToDate(val currentVersion: String, val latestTag: String?) : DesktopUpdateCheckResult
    data class Error(val message: String) : DesktopUpdateCheckResult
}

/**
 * Actualizador de la versión Windows (Desktop) vía GitHub Releases, equivalente al
 * `GitHubUpdateManager` de la APK Android: misma API, mismo criterio de comparación
 * de versiones y mismos mensajes de error.
 *
 * Flujo: consulta `releases/latest` → si el tag es más nuevo que la versión actual,
 * ofrece descargar el instalador fijo `PhotonBMP-win64-setup.exe` → lo descarga a la
 * carpeta temporal → lo lanza y la app se cierra para que el instalador (jpackage,
 * con upgrade-uuid fijo) actualice la app ENCIMA de la instalación anterior.
 *
 * La versión actual sale de `/photon-version.properties`, recurso generado por Gradle
 * desde la fuente única de versión del proyecto (`gradle.properties` raíz:
 * photonVersionName / photonVersionCode). Sin dependencias nuevas: HttpClient del JDK
 * y el parser `DesktopMiniJson` que ya usa la biblioteca GitHub del Desktop.
 */
object DesktopUpdateManager {

    const val GITHUB_OWNER = "vn-1993"
    const val GITHUB_REPO = "photon-bmp"
    const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    const val RELEASES_PAGE_URL =
        "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases"
    const val SETUP_ASSET_NAME = "PhotonBMP-win64-setup.exe"

    private val VERSION_NUMBER_REGEX = Regex("\\d+")
    private val BODY_VERSION_CODE_REGEX = Regex("(?i)versionCode\\s*[:=]\\s*(\\d+)")

    /** Versión actual según el recurso generado por Gradle; "0.0-v0"/0 si el recurso falta (build sin Gradle). */
    val currentVersionName: String
    val currentVersionCode: Int

    init {
        var name = "0.0-v0"
        var code = 0
        runCatching {
            val stream = DesktopUpdateManager::class.java.getResourceAsStream("/photon-version.properties")
            if (stream != null) {
                val props = Properties()
                stream.use { props.load(it) }
                name = props.getProperty("versionName")?.trim()?.takeIf { it.isNotEmpty() } ?: name
                code = props.getProperty("versionCode")?.trim()?.toIntOrNull() ?: code
            }
        }
        currentVersionName = name
        currentVersionCode = code
    }

    private fun httpClient(): HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(12))
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build()

    /**
     * Consulta la API pública de GitHub Releases para verificar si hay una versión más reciente.
     * Pensado para correr fuera del hilo de UI (SwingWorker / hilo en segundo plano).
     */
    fun checkForUpdate(): DesktopUpdateCheckResult {
        return try {
            val request = HttpRequest.newBuilder(URI.create(LATEST_RELEASE_API_URL))
                .timeout(Duration.ofSeconds(25))
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "PhotonBMP-Windows/$currentVersionName")
                .GET()
                .build()
            val response = httpClient().send(request, HttpResponse.BodyHandlers.ofString(Charsets.UTF_8))
            when (response.statusCode()) {
                200 -> {
                    val release = parseReleaseJson(response.body())
                        ?: return DesktopUpdateCheckResult.Error("No se pudo interpretar la respuesta de GitHub")
                    if (isNewerVersion(release.tagName, release.releaseNotes, currentVersionName, currentVersionCode)) {
                        DesktopUpdateCheckResult.UpdateAvailable(release)
                    } else {
                        DesktopUpdateCheckResult.UpToDate(currentVersionName, release.tagName)
                    }
                }
                404 -> {
                    // El repositorio todavía no tiene ningún Release publicado
                    DesktopUpdateCheckResult.UpToDate(currentVersionName, latestTag = null)
                }
                403 -> {
                    DesktopUpdateCheckResult.Error("Límite temporal de consultas a GitHub alcanzado. Intenta en unos minutos.")
                }
                else -> {
                    DesktopUpdateCheckResult.Error("GitHub respondió con código HTTP ${response.statusCode()}")
                }
            }
        } catch (e: Throwable) {
            DesktopUpdateCheckResult.Error("Sin conexión con GitHub (${e.localizedMessage ?: "error de red"})")
        }
    }

    /**
     * Parsea el JSON de `GET /repos/{owner}/{repo}/releases/latest` y localiza el asset
     * EXACTO del instalador Windows ([SETUP_ASSET_NAME]); si el release no lo trae,
     * [DesktopReleaseInfo.setupDownloadUrl] queda null y la UI lo reporta como error claro.
     */
    @Suppress("UNCHECKED_CAST")
    fun parseReleaseJson(jsonText: String): DesktopReleaseInfo? {
        return try {
            val root = DesktopMiniJson.parse(jsonText) as? Map<String, Any?> ?: return null
            val tag = (root["tag_name"] as? String)?.trim().orEmpty()
            if (tag.isEmpty()) return null
            val title = (root["name"] as? String)?.trim().orEmpty().ifEmpty { tag }
            val notes = (root["body"] as? String)?.trim().orEmpty()
            val htmlUrl = (root["html_url"] as? String)?.trim().orEmpty().ifEmpty { RELEASES_PAGE_URL }
            val publishedAt = (root["published_at"] as? String)?.trim().orEmpty()

            var setupUrl: String? = null
            var setupName: String? = null
            var setupSize = 0L
            val assets = root["assets"] as? List<Any?>
            if (assets != null) {
                for (entry in assets) {
                    val asset = entry as? Map<String, Any?> ?: continue
                    val name = (asset["name"] as? String).orEmpty()
                    if (!name.equals(SETUP_ASSET_NAME, ignoreCase = true)) continue
                    val dlUrl = (asset["browser_download_url"] as? String)?.trim().orEmpty()
                    if (dlUrl.isEmpty()) continue
                    setupUrl = dlUrl
                    setupName = name
                    setupSize = (asset["size"] as? Number)?.toLong() ?: 0L
                    break
                }
            }

            DesktopReleaseInfo(
                tagName = tag,
                title = title,
                releaseNotes = notes,
                htmlUrl = htmlUrl,
                publishedAt = publishedAt,
                setupDownloadUrl = setupUrl,
                setupFileName = setupName,
                setupSizeBytes = setupSize,
            )
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Mismo criterio que la APK Android (`GitHubUpdateManager.isNewerVersion`):
     * si las notas del release incluyen `versionCode: N`, manda ese número; si no,
     * se comparan las partes numéricas del tag contra la versión instalada
     * (ej. remoto `v35.0-v26` → [35, 0, 26] vs actual `35.0-v26` → [35, 0, 26]).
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
     * Descarga el instalador a `%TEMP%/PhotonBMP-Update/PhotonBMP-win64-setup.exe`
     * reportando progreso. Valida la cabecera MZ de ejecutable Windows antes de terminar.
     * Corre fuera del hilo de UI.
     */
    fun downloadInstaller(
        release: DesktopReleaseInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): File {
        val url = release.setupDownloadUrl
            ?: throw IllegalStateException("El release ${release.tagName} no incluye el instalador de Windows ($SETUP_ASSET_NAME)")
        val dir = File(System.getProperty("java.io.tmpdir"), "PhotonBMP-Update").apply { mkdirs() }
        val tmpFile = File(dir, "$SETUP_ASSET_NAME.tmp")
        val finalFile = File(dir, SETUP_ASSET_NAME)
        if (tmpFile.exists()) tmpFile.delete()

        val request = HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofMinutes(10))
            .header("Accept", "application/octet-stream")
            .header("User-Agent", "PhotonBMP-Windows-Updater/$currentVersionName")
            .GET()
            .build()
        val response = httpClient().send(request, HttpResponse.BodyHandlers.ofInputStream())
        if (response.statusCode() != 200) {
            runCatching { response.body().close() }
            throw IllegalStateException("Error HTTP ${response.statusCode()} al descargar el instalador")
        }
        val contentLength = response.headers().firstValueAsLong("Content-Length").orElse(-1L)
            .takeIf { it > 0L } ?: release.setupSizeBytes
        var downloaded = 0L
        val header = ByteArray(2)
        var headerRead = 0
        response.body().use { input ->
            tmpFile.outputStream().use { output ->
                val buf = ByteArray(32 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    if (headerRead < 2) {
                        val toCopy = minOf(2 - headerRead, n)
                        System.arraycopy(buf, 0, header, headerRead, toCopy)
                        headerRead += toCopy
                    }
                    output.write(buf, 0, n)
                    downloaded += n
                    onProgress(downloaded, contentLength)
                }
                output.flush()
            }
        }
        // Ejecutable Windows válido: firma "MZ" y un tamaño razonable para un instalador jpackage.
        if (downloaded < 100_000L || header[0] != 'M'.code.toByte() || header[1] != 'Z'.code.toByte()) {
            tmpFile.delete()
            throw IllegalStateException("El archivo descargado no es un instalador válido")
        }
        if (finalFile.exists()) finalFile.delete()
        if (!tmpFile.renameTo(finalFile)) {
            tmpFile.copyTo(finalFile, overwrite = true)
            tmpFile.delete()
        }
        onProgress(downloaded, max(downloaded, contentLength))
        return finalFile
    }

    /** Lanza el instalador descargado; la app debe cerrarse enseguida para que pueda actualizar los archivos. */
    fun launchInstaller(installerFile: File) {
        ProcessBuilder(installerFile.absolutePath)
            .directory(installerFile.parentFile)
            .start()
    }
}
