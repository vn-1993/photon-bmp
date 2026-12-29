package dev.frijol.photonbmp.desktop

import java.io.ByteArrayInputStream
import java.io.File
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.time.Duration
import java.util.Base64
import java.util.Locale
import java.util.Properties
import java.util.UUID
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element
import org.w3c.dom.Node

enum class DesktopCloudProvider(val label: String) {
    WEBDAV("WebDAV / NAS / Koofr / Nextcloud / pCloud"),
    GITHUB("GitHub Repo (Privado o Público)"),
}

data class DesktopCloudProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val provider: DesktopCloudProvider,
    val url: String,
    val username: String = "",
    val secret: String = "",
    val branch: String = "main",
    val basePath: String = "",
)

data class DesktopCloudEntry(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long = 0L,
    val lastModified: String = "",
    val sha: String? = null,
    val downloadUrl: String? = null,
)

data class DesktopLocalCloudMount(
    val providerName: String,
    val displayName: String,
    val rootDir: File,
)

sealed class DesktopCloudResult<out T> {
    data class Ok<T>(val value: T) : DesktopCloudResult<T>()
    data class Err(val message: String) : DesktopCloudResult<Nothing>()
}

/**
 * Autodetecta carpetas sincronizadas en Windows/PC (OneDrive, Google Drive, Dropbox, iCloud, Nextcloud, MEGA, pCloud)
 * sin requerir OAuth ni claves en el repositorio.
 */
object DesktopLocalCloudDetector {

    fun detect(
        env: Map<String, String> = System.getenv(),
        userHome: File = File(System.getProperty("user.home")),
        roots: List<File> = File.listRoots()?.toList().orEmpty(),
    ): List<DesktopLocalCloudMount> {
        val out = ArrayList<DesktopLocalCloudMount>()
        val seen = HashSet<String>()

        fun addIfValid(provider: String, display: String, dir: File?) {
            if (dir == null || !dir.isDirectory) return
            val canonical = runCatching { dir.canonicalPath }.getOrElse { dir.absolutePath }
            if (seen.add(canonical)) {
                out.add(DesktopLocalCloudMount(provider, display, dir))
            }
        }

        // OneDrive (variables de entorno + subcarpetas en user.home)
        for (key in listOf("OneDrive", "OneDriveConsumer", "OneDriveCommercial")) {
            val v = env[key]?.trim().orEmpty()
            if (v.isNotEmpty()) {
                val f = File(v)
                addIfValid("OneDrive", f.name.ifBlank { "OneDrive" }, f)
            }
        }
        addIfValid("OneDrive", "OneDrive", File(userHome, "OneDrive"))
        userHome.listFiles()?.forEach { f ->
            if (f.isDirectory && f.name.startsWith("OneDrive", ignoreCase = true)) {
                addIfValid("OneDrive", f.name, f)
            }
        }

        // Google Drive (carpeta local y unidades virtuales de Drive for Desktop)
        for (name in listOf("Google Drive", "My Drive", "Mi unidad")) {
            addIfValid("Google Drive", "Google Drive ($name)", File(userHome, name))
        }
        val driveSubNames = listOf("My Drive", "Mi unidad", "Shared drives", "Unidades compartidas")
        for (root in roots) {
            if (!root.exists()) continue
            val rootPath = root.absolutePath
            for (sub in driveSubNames) {
                val candidate = File(root, sub)
                if (candidate.isDirectory) {
                    val label = if (rootPath.length <= 3) "Google Drive (${rootPath.trimEnd('\\', '/')}/$sub)" else "Google Drive ($sub)"
                    addIfValid("Google Drive", label, candidate)
                }
            }
        }

        // Dropbox (carpeta en home + %APPDATA%/Dropbox/info.json)
        addIfValid("Dropbox", "Dropbox", File(userHome, "Dropbox"))
        val appData = env["APPDATA"]?.trim().orEmpty()
        val dropboxInfoCandidates = listOfNotNull(
            appData.takeIf { it.isNotEmpty() }?.let { File(it, "Dropbox/info.json") },
            File(userHome, ".dropbox/info.json"),
        )
        for (infoFile in dropboxInfoCandidates) {
            if (!infoFile.isFile) continue
            runCatching {
                val parsed = DesktopMiniJson.parse(infoFile.readText(StandardCharsets.UTF_8)) as? Map<*, *>
                for (acct in listOf("personal", "business")) {
                    val path = (parsed?.get(acct) as? Map<*, *>)?.get("path") as? String ?: continue
                    val dir = File(path)
                    addIfValid("Dropbox", if (acct == "business") "Dropbox (Trabajo)" else "Dropbox", dir)
                }
            }
        }

        // Otras nubes sincronizadas comunes
        addIfValid("iCloud Drive", "iCloud Drive", File(userHome, "iCloudDrive"))
        addIfValid("Nextcloud", "Nextcloud", File(userHome, "Nextcloud"))
        addIfValid("MEGA", "MEGA", File(userHome, "MEGA"))
        addIfValid("pCloud", "pCloud Drive", File(userHome, "pCloudDrive"))

        return out
    }
}

/**
 * Almacén local de perfiles remotos en `~/.photon-bmp/cloud-profiles.properties`
 * con permisos restringidos al usuario actual y secretos codificados en Base64.
 */
object DesktopCloudProfileStore {
    var storeFile: File = File(File(System.getProperty("user.home")), ".photon-bmp/cloud-profiles.properties")

    fun load(): List<DesktopCloudProfile> {
        if (!storeFile.exists()) return emptyList()
        val props = Properties()
        runCatching { storeFile.inputStream().use { props.load(it) } }.onFailure { return emptyList() }
        val count = props.getProperty("profile.count", "0").toIntOrNull() ?: 0
        val out = ArrayList<DesktopCloudProfile>(count.coerceAtLeast(0))
        for (i in 0 until count) {
            val id = props.getProperty("profile.$i.id")?.trim().orEmpty()
            val name = props.getProperty("profile.$i.name")?.trim().orEmpty()
            val provRaw = props.getProperty("profile.$i.provider")?.trim().orEmpty()
            val url = props.getProperty("profile.$i.url")?.trim().orEmpty()
            if (name.isEmpty() || url.isEmpty()) continue
            val provider = DesktopCloudProvider.entries.firstOrNull { it.name == provRaw }
                ?: DesktopCloudProvider.WEBDAV
            val secretRaw = props.getProperty("profile.$i.secret").orEmpty()
            val secret = decodeSecret(secretRaw)
            out.add(
                DesktopCloudProfile(
                    id = id.ifEmpty { UUID.randomUUID().toString() },
                    name = name,
                    provider = provider,
                    url = url,
                    username = props.getProperty("profile.$i.username").orEmpty(),
                    secret = secret,
                    branch = props.getProperty("profile.$i.branch", "main").ifBlank { "main" },
                    basePath = props.getProperty("profile.$i.basePath").orEmpty(),
                )
            )
        }
        return out
    }

    fun save(profiles: List<DesktopCloudProfile>) {
        runCatching {
            storeFile.parentFile?.mkdirs()
            val props = Properties()
            props.setProperty("profile.count", profiles.size.toString())
            profiles.forEachIndexed { i, p ->
                props.setProperty("profile.$i.id", p.id)
                props.setProperty("profile.$i.name", p.name)
                props.setProperty("profile.$i.provider", p.provider.name)
                props.setProperty("profile.$i.url", p.url)
                props.setProperty("profile.$i.username", p.username)
                props.setProperty("profile.$i.secret", encodeSecret(p.secret))
                props.setProperty("profile.$i.branch", p.branch.ifBlank { "main" })
                props.setProperty("profile.$i.basePath", p.basePath)
            }
            storeFile.outputStream().use { props.store(it, "Photon BMP Cloud Profiles (local only)") }
            storeFile.setReadable(false, false)
            storeFile.setReadable(true, true)
            storeFile.setWritable(false, false)
            storeFile.setWritable(true, true)
        }
    }

    private fun encodeSecret(raw: String): String {
        if (raw.isEmpty()) return ""
        return "b64:" + Base64.getEncoder().encodeToString(raw.toByteArray(StandardCharsets.UTF_8))
    }

    private fun decodeSecret(stored: String): String {
        if (stored.isEmpty()) return ""
        if (!stored.startsWith("b64:")) return stored
        return runCatching {
            String(Base64.getDecoder().decode(stored.removePrefix("b64:")), StandardCharsets.UTF_8)
        }.getOrDefault("")
    }
}

/**
 * Convierte enlaces compartidos de Google Drive / Dropbox en URLs de descarga directa.
 */
object DesktopCloudUrlResolver {
    private val GDRIVE_FILE_RE = Regex("""https?://drive\.google\.com/file/d/([a-zA-Z0-9_-]+)""", RegexOption.IGNORE_CASE)
    private val GDRIVE_ID_RE = Regex("""[?&]id=([a-zA-Z0-9_-]+)""")

    fun resolveDirectDownloadUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        val uri = runCatching { URI.create(trimmed) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
        if (scheme != "http" && scheme != "https") return null
        val host = uri.host?.lowercase(Locale.ROOT) ?: return null

        // Google Drive
        if (host == "drive.google.com" || host == "docs.google.com") {
            val fileMatch = GDRIVE_FILE_RE.find(trimmed)
            if (fileMatch != null) {
                val id = fileMatch.groupValues[1]
                return "https://drive.google.com/uc?export=download&id=$id"
            }
            val path = uri.path.orEmpty()
            if (path.startsWith("/open") || path.startsWith("/uc")) {
                val id = GDRIVE_ID_RE.find(trimmed)?.groupValues?.get(1)
                if (!id.isNullOrBlank()) {
                    return "https://drive.google.com/uc?export=download&id=$id"
                }
            }
        }

        // Dropbox
        if (host.endsWith("dropbox.com")) {
            return when {
                trimmed.contains("dl=0") -> trimmed.replace("dl=0", "dl=1")
                trimmed.contains("dl=1") -> trimmed
                trimmed.contains("?") -> "$trimmed&dl=1"
                else -> "$trimmed?dl=1"
            }
        }

        return trimmed
    }

    fun downloadDirectUrl(rawUrl: String): DesktopCloudResult<Pair<String, ByteArray>> {
        val resolved = resolveDirectDownloadUrl(rawUrl)
            ?: return DesktopCloudResult.Err("URL inválida. Usa un enlace http:// o https:// (por ejemplo de Google Drive o Dropbox).")
        return try {
            val req = HttpRequest.newBuilder(URI.create(resolved))
                .timeout(Duration.ofSeconds(45))
                .header("User-Agent", "PhotonBMP-Windows/${DesktopUpdateManager.currentVersionName}")
                .GET()
                .build()
            val resp = DesktopCloudClient.httpClient.send(req, HttpResponse.BodyHandlers.ofByteArray())
            if (resp.statusCode() !in 200..299) {
                return DesktopCloudResult.Err("HTTP ${resp.statusCode()} al descargar el enlace.")
            }
            val bytes = resp.body()
            val contentType = resp.headers().firstValue("content-type").orElse("").lowercase(Locale.ROOT)
            val headText = String(bytes.copyOfRange(0, minOf(bytes.size, 256)), StandardCharsets.UTF_8)
                .trimStart().lowercase(Locale.ROOT)
            if (contentType.contains("text/html") || headText.startsWith("<!doctype html") || headText.startsWith("<html")) {
                return DesktopCloudResult.Err(
                    "El servidor devolvió una página HTML en vez del archivo. Si es Google Drive, asegúrate de compartirlo como 'Cualquier persona con el enlace'."
                )
            }
            val fileName = extractFileName(
                contentDisposition = resp.headers().firstValue("content-disposition").orElse(null),
                fallbackUrl = resp.uri()?.toString() ?: rawUrl,
            )
            DesktopCloudResult.Ok(fileName to bytes)
        } catch (e: Throwable) {
            DesktopCloudResult.Err(e.localizedMessage ?: "Error al descargar el enlace.")
        }
    }

    private fun extractFileName(contentDisposition: String?, fallbackUrl: String): String {
        if (!contentDisposition.isNullOrBlank()) {
            val utf8Match = Regex("""filename\*=UTF-8''([^;\r\n]+)""", RegexOption.IGNORE_CASE).find(contentDisposition)
            if (utf8Match != null) {
                val decoded = runCatching { URLDecoder.decode(utf8Match.groupValues[1], StandardCharsets.UTF_8) }.getOrNull()
                if (!decoded.isNullOrBlank()) return DesktopCloudClient.sanitizeSegment(decoded)
            }
            val plainMatch = Regex("""filename="?([^";\r\n]+)"?""", RegexOption.IGNORE_CASE).find(contentDisposition)
            if (plainMatch != null) {
                val cleaned = DesktopCloudClient.sanitizeSegment(plainMatch.groupValues[1])
                if (cleaned.isNotBlank()) return cleaned
            }
        }
        val pathSeg = runCatching { URI.create(fallbackUrl).path }.getOrNull()
            ?.substringAfterLast('/')
            ?.let { runCatching { URLDecoder.decode(it, StandardCharsets.UTF_8) }.getOrNull() }
            .orEmpty()
        val cleaned = DesktopCloudClient.sanitizeSegment(pathSeg)
        return if (cleaned.contains('.')) cleaned else "descarga_nube.bmp"
    }
}

/**
 * Cliente universal para nubes remotas (WebDAV y GitHub Repos privados/públicos)
 * y utilidades de sincronización de biblioteca de Patterns compatible con Android.
 */
object DesktopCloudClient {

    internal val httpClient: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(15))
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build()

    fun sanitizeSegment(name: String): String {
        val noCtrl = name.filter { it >= ' ' && it != '\u007F' }.trim()
        val cleaned = noCtrl
            .replace('\\', '_')
            .replace('/', '_')
            .replace("..", "_")
            .trim()
            .trim('.')
        return cleaned.ifBlank { "archivo" }
    }

    fun normalizeRelativePath(raw: String): String {
        if (raw.isBlank()) return ""
        return raw.replace('\\', '/')
            .split('/')
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != "." && it != ".." }
            .joinToString("/")
    }

    fun joinRelativePath(base: String, child: String): String {
        val a = normalizeRelativePath(base)
        val b = normalizeRelativePath(child)
        return when {
            a.isEmpty() -> b
            b.isEmpty() -> a
            else -> "$a/$b"
        }
    }

    private fun encodePathSegments(relPath: String): String =
        normalizeRelativePath(relPath)
            .split('/')
            .filter { it.isNotEmpty() }
            .joinToString("/") { seg ->
                URLEncoder.encode(seg, StandardCharsets.UTF_8).replace("+", "%20")
            }

    private fun parseGitHubOwnerRepo(raw: String): Pair<String, String>? {
        val trimmed = raw.trim().removeSuffix("/").removeSuffix(".git")
        val cleaned = when {
            trimmed.startsWith("https://github.com/", ignoreCase = true) ->
                trimmed.substringAfter("github.com/", "")
            trimmed.startsWith("http://github.com/", ignoreCase = true) ->
                trimmed.substringAfter("github.com/", "")
            else -> trimmed.trimStart('/')
        }
        val parts = cleaned.split('/').filter { it.isNotBlank() }
        if (parts.size < 2) return null
        return parts[0] to parts[1]
    }

    private fun basicAuthHeader(username: String, password: String): String {
        val creds = "$username:$password".toByteArray(StandardCharsets.UTF_8)
        return "Basic " + Base64.getEncoder().encodeToString(creds)
    }

    private fun webDavUrl(profile: DesktopCloudProfile, relPath: String, trailingSlash: Boolean = false): String? {
        val base = profile.url.trim().trimEnd('/')
        val uri = runCatching { URI.create(base) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
        if (scheme != "http" && scheme != "https") return null
        val fullRel = joinRelativePath(profile.basePath, relPath)
        val encoded = encodePathSegments(fullRel)
        val url = if (encoded.isEmpty()) base else "$base/$encoded"
        return if (trailingSlash && !url.endsWith("/")) "$url/" else url
    }

    // ── Parsers puros y seguros (testeables sin red) ───────────────────

    fun parseWebDavPropfindXml(xmlText: String, requestUrlOrPath: String): List<DesktopCloudEntry> {
        if (xmlText.contains("<!DOCTYPE", ignoreCase = true) || xmlText.contains("<!ENTITY", ignoreCase = true)) {
            throw SecurityException("XML WebDAV rechazado por contener DOCTYPE/ENTITY.")
        }
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            isXIncludeAware = false
            isExpandEntityReferences = false
            runCatching { setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            runCatching { setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
        }
        val doc = factory.newDocumentBuilder().parse(ByteArrayInputStream(xmlText.toByteArray(StandardCharsets.UTF_8)))
        val reqPathDecoded = normalizeSlashPath(extractDecodedPath(requestUrlOrPath))
        val out = ArrayList<DesktopCloudEntry>()

        val nodes = doc.getElementsByTagNameNS("*", "response")
        val count = if (nodes.length > 0) nodes.length else doc.getElementsByTagName("response").length
        val list = if (nodes.length > 0) nodes else doc.getElementsByTagName("response")

        for (i in 0 until count) {
            val respEl = list.item(i) as? Element ?: continue
            val hrefRaw = firstElementText(respEl, "href") ?: continue
            val decodedHrefPath = normalizeSlashPath(extractDecodedPath(hrefRaw))
            if (decodedHrefPath == reqPathDecoded) continue

            val isDir = hasElement(respEl, "collection")
            val size = firstElementText(respEl, "getcontentlength")?.trim()?.toLongOrNull() ?: 0L
            val mod = firstElementText(respEl, "getlastmodified")?.trim().orEmpty()
            val displayName = firstElementText(respEl, "displayname")?.trim().orEmpty()
            val segName = decodedHrefPath.trimEnd('/').substringAfterLast('/').ifBlank { displayName }
            if (segName.isBlank()) continue
            val relName = sanitizeSegment(segName)
            val entryPath = decodedHrefPath.trimStart('/')
            out.add(
                DesktopCloudEntry(
                    name = relName,
                    path = entryPath,
                    isDirectory = isDir,
                    sizeBytes = if (isDir) 0L else size,
                    lastModified = mod,
                )
            )
        }
        return out.sortedWith(compareByDescending<DesktopCloudEntry> { it.isDirectory }.thenBy { it.name.lowercase(Locale.ROOT) })
    }

    private fun extractDecodedPath(urlOrPath: String): String {
        val rawPath = runCatching {
            val u = URI.create(urlOrPath.trim())
            u.rawPath ?: urlOrPath
        }.getOrElse { urlOrPath }
        return runCatching { URLDecoder.decode(rawPath, StandardCharsets.UTF_8) }.getOrElse { rawPath }
    }

    private fun normalizeSlashPath(p: String): String {
        val trimmed = p.replace('\\', '/').trimEnd('/')
        return if (trimmed.isEmpty()) "/" else if (trimmed.startsWith("/")) trimmed else "/$trimmed"
    }

    private fun firstElementText(parent: Element, localName: String): String? {
        val ns = parent.getElementsByTagNameNS("*", localName)
        if (ns.length > 0) return ns.item(0)?.textContent
        val all = parent.getElementsByTagName("*")
        for (i in 0 until all.length) {
            val n = all.item(i) as? Element ?: continue
            val tag = n.localName ?: n.nodeName.substringAfter(':')
            if (tag.equals(localName, ignoreCase = true)) return n.textContent
        }
        return null
    }

    private fun hasElement(parent: Element, localName: String): Boolean {
        val ns = parent.getElementsByTagNameNS("*", localName)
        if (ns.length > 0) return true
        val all = parent.getElementsByTagName("*")
        for (i in 0 until all.length) {
            val n: Node = all.item(i)
            val tag = n.localName ?: n.nodeName.substringAfter(':')
            if (tag.equals(localName, ignoreCase = true)) return true
        }
        return false
    }

    @Suppress("UNCHECKED_CAST")
    fun parseGitHubContentsJson(jsonText: String): List<DesktopCloudEntry> {
        val parsed = DesktopMiniJson.parse(jsonText)
        val arr = when (parsed) {
            is List<*> -> parsed
            is Map<*, *> -> listOf(parsed)
            else -> return emptyList()
        }
        val out = ArrayList<DesktopCloudEntry>()
        for (item in arr) {
            val m = item as? Map<String, Any?> ?: continue
            val name = (m["name"] as? String)?.trim().orEmpty()
            val path = (m["path"] as? String)?.trim().orEmpty()
            val type = (m["type"] as? String)?.trim().orEmpty()
            if (name.isEmpty() || path.isEmpty()) continue
            if (type != "dir" && type != "file") continue
            out.add(
                DesktopCloudEntry(
                    name = name,
                    path = normalizeRelativePath(path),
                    isDirectory = type == "dir",
                    sizeBytes = (m["size"] as? Number)?.toLong() ?: 0L,
                    sha = (m["sha"] as? String)?.trim(),
                    downloadUrl = (m["download_url"] as? String)?.trim(),
                )
            )
        }
        return out.sortedWith(compareByDescending<DesktopCloudEntry> { it.isDirectory }.thenBy { it.name.lowercase(Locale.ROOT) })
    }

    // ── Operaciones de red ──────────────────────────────────────────────

    fun testConnection(profile: DesktopCloudProfile): DesktopCloudResult<String> = when (profile.provider) {
        DesktopCloudProvider.WEBDAV -> {
            val url = webDavUrl(profile, "", trailingSlash = true)
                ?: return DesktopCloudResult.Err("URL WebDAV inválida (usa http:// o https://).")
            try {
                val reqBuilder = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(15))
                    .header("Depth", "0")
                    .method("PROPFIND", HttpRequest.BodyPublishers.noBody())
                if (profile.username.isNotBlank() || profile.secret.isNotBlank()) {
                    reqBuilder.header("Authorization", basicAuthHeader(profile.username, profile.secret))
                }
                val resp = httpClient.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                if (resp.statusCode() in listOf(200, 207)) {
                    DesktopCloudResult.Ok("Conexión WebDAV correcta (HTTP ${resp.statusCode()}).")
                } else {
                    DesktopCloudResult.Err("WebDAV respondió HTTP ${resp.statusCode()}. Revisa URL, usuario y contraseña de aplicación.")
                }
            } catch (e: Throwable) {
                DesktopCloudResult.Err(e.localizedMessage ?: "No se pudo conectar al servidor WebDAV.")
            }
        }
        DesktopCloudProvider.GITHUB -> {
            val (owner, repo) = parseGitHubOwnerRepo(profile.url)
                ?: return DesktopCloudResult.Err("Usa formato usuario/repositorio o https://github.com/usuario/repo")
            try {
                val reqBuilder = HttpRequest.newBuilder(URI.create("https://api.github.com/repos/$owner/$repo"))
                    .timeout(Duration.ofSeconds(15))
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "PhotonBMP-Windows/${DesktopUpdateManager.currentVersionName}")
                    .GET()
                if (profile.secret.isNotBlank()) {
                    reqBuilder.header("Authorization", "Bearer ${profile.secret.trim()}")
                }
                val resp = httpClient.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                if (resp.statusCode() == 200) {
                    DesktopCloudResult.Ok("Conectado a GitHub: $owner/$repo")
                } else {
                    DesktopCloudResult.Err("GitHub respondió HTTP ${resp.statusCode()}. Si el repo es privado, pega un Personal Access Token con permiso Contents.")
                }
            } catch (e: Throwable) {
                DesktopCloudResult.Err(e.localizedMessage ?: "No se pudo conectar a GitHub.")
            }
        }
    }

    fun listDirectory(profile: DesktopCloudProfile, subPath: String): DesktopCloudResult<List<DesktopCloudEntry>> =
        when (profile.provider) {
            DesktopCloudProvider.WEBDAV -> listWebDav(profile, subPath)
            DesktopCloudProvider.GITHUB -> listGitHub(profile, subPath)
        }

    private fun listWebDav(profile: DesktopCloudProfile, subPath: String): DesktopCloudResult<List<DesktopCloudEntry>> {
        val url = webDavUrl(profile, subPath, trailingSlash = true)
            ?: return DesktopCloudResult.Err("URL WebDAV inválida.")
        return try {
            val propBody = """<?xml version="1.0" encoding="utf-8"?><d:propfind xmlns:d="DAV:"><d:prop><d:resourcetype/><d:getcontentlength/><d:getlastmodified/><d:displayname/></d:prop></d:propfind>"""
            val reqBuilder = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(25))
                .header("Depth", "1")
                .header("Content-Type", "application/xml; charset=utf-8")
                .method("PROPFIND", HttpRequest.BodyPublishers.ofString(propBody, StandardCharsets.UTF_8))
            if (profile.username.isNotBlank() || profile.secret.isNotBlank()) {
                reqBuilder.header("Authorization", basicAuthHeader(profile.username, profile.secret))
            }
            val resp = httpClient.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
            if (resp.statusCode() !in listOf(200, 207)) {
                return DesktopCloudResult.Err("WebDAV HTTP ${resp.statusCode()} al listar carpeta.")
            }
            val entries = parseWebDavPropfindXml(resp.body(), url).map { e ->
                e.copy(path = joinRelativePath(subPath, e.name))
            }
            DesktopCloudResult.Ok(entries)
        } catch (e: Throwable) {
            DesktopCloudResult.Err(e.localizedMessage ?: "Error listando carpeta WebDAV.")
        }
    }

    private fun listGitHub(profile: DesktopCloudProfile, subPath: String): DesktopCloudResult<List<DesktopCloudEntry>> {
        val (owner, repo) = parseGitHubOwnerRepo(profile.url)
            ?: return DesktopCloudResult.Err("Repositorio GitHub inválido.")
        val rel = joinRelativePath(profile.basePath, subPath)
        val encodedPath = encodePathSegments(rel)
        val branchEnc = URLEncoder.encode(profile.branch.ifBlank { "main" }, StandardCharsets.UTF_8)
        val url = if (encodedPath.isEmpty()) {
            "https://api.github.com/repos/$owner/$repo/contents?ref=$branchEnc"
        } else {
            "https://api.github.com/repos/$owner/$repo/contents/$encodedPath?ref=$branchEnc"
        }
        return try {
            val reqBuilder = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(25))
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "PhotonBMP-Windows/${DesktopUpdateManager.currentVersionName}")
                .GET()
            if (profile.secret.isNotBlank()) {
                reqBuilder.header("Authorization", "Bearer ${profile.secret.trim()}")
            }
            val resp = httpClient.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
            if (resp.statusCode() == 404) return DesktopCloudResult.Ok(emptyList())
            if (resp.statusCode() != 200) {
                return DesktopCloudResult.Err("GitHub HTTP ${resp.statusCode()} al listar $rel.")
            }
            val basePrefix = normalizeRelativePath(profile.basePath)
            val entries = parseGitHubContentsJson(resp.body()).map { e ->
                val relToBase = if (basePrefix.isNotEmpty() && e.path.startsWith("$basePrefix/")) {
                    e.path.removePrefix("$basePrefix/")
                } else e.path
                e.copy(path = relToBase)
            }
            DesktopCloudResult.Ok(entries)
        } catch (e: Throwable) {
            DesktopCloudResult.Err(e.localizedMessage ?: "Error listando carpeta de GitHub.")
        }
    }

    fun downloadFile(profile: DesktopCloudProfile, entry: DesktopCloudEntry): DesktopCloudResult<ByteArray> =
        when (profile.provider) {
            DesktopCloudProvider.WEBDAV -> {
                val url = webDavUrl(profile, entry.path, trailingSlash = false)
                    ?: return DesktopCloudResult.Err("URL WebDAV inválida.")
                try {
                    val reqBuilder = HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(45))
                        .GET()
                    if (profile.username.isNotBlank() || profile.secret.isNotBlank()) {
                        reqBuilder.header("Authorization", basicAuthHeader(profile.username, profile.secret))
                    }
                    val resp = httpClient.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofByteArray())
                    if (resp.statusCode() !in 200..299) {
                        DesktopCloudResult.Err("HTTP ${resp.statusCode()} al descargar ${entry.name}")
                    } else {
                        DesktopCloudResult.Ok(resp.body())
                    }
                } catch (e: Throwable) {
                    DesktopCloudResult.Err(e.localizedMessage ?: "Error descargando archivo.")
                }
            }
            DesktopCloudProvider.GITHUB -> {
                val (owner, repo) = parseGitHubOwnerRepo(profile.url)
                    ?: return DesktopCloudResult.Err("Repositorio GitHub inválido.")
                val fullRel = joinRelativePath(profile.basePath, entry.path)
                val enc = encodePathSegments(fullRel)
                val branchEnc = URLEncoder.encode(profile.branch.ifBlank { "main" }, StandardCharsets.UTF_8)
                val url = "https://api.github.com/repos/$owner/$repo/contents/$enc?ref=$branchEnc"
                try {
                    val reqBuilder = HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(45))
                        .header("Accept", "application/vnd.github.raw+json")
                        .header("User-Agent", "PhotonBMP-Windows/${DesktopUpdateManager.currentVersionName}")
                        .GET()
                    if (profile.secret.isNotBlank()) {
                        reqBuilder.header("Authorization", "Bearer ${profile.secret.trim()}")
                    }
                    val resp = httpClient.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofByteArray())
                    if (resp.statusCode() !in 200..299) {
                        DesktopCloudResult.Err("GitHub HTTP ${resp.statusCode()} al descargar ${entry.name}")
                    } else {
                        DesktopCloudResult.Ok(resp.body())
                    }
                } catch (e: Throwable) {
                    DesktopCloudResult.Err(e.localizedMessage ?: "Error descargando desde GitHub.")
                }
            }
        }

    fun uploadFile(
        profile: DesktopCloudProfile,
        subPath: String,
        fileName: String,
        bytes: ByteArray,
    ): DesktopCloudResult<String> {
        val safeName = sanitizeSegment(fileName)
        val rel = joinRelativePath(subPath, safeName)
        return when (profile.provider) {
            DesktopCloudProvider.WEBDAV -> {
                val url = webDavUrl(profile, rel, trailingSlash = false)
                    ?: return DesktopCloudResult.Err("URL WebDAV inválida.")
                try {
                    val reqBuilder = HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(60))
                        .header("Content-Type", guessMimeType(safeName))
                        .PUT(HttpRequest.BodyPublishers.ofByteArray(bytes))
                    if (profile.username.isNotBlank() || profile.secret.isNotBlank()) {
                        reqBuilder.header("Authorization", basicAuthHeader(profile.username, profile.secret))
                    }
                    val resp = httpClient.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                    if (resp.statusCode() in 200..299) {
                        DesktopCloudResult.Ok("Subido: $safeName")
                    } else {
                        DesktopCloudResult.Err("WebDAV HTTP ${resp.statusCode()} al subir $safeName")
                    }
                } catch (e: Throwable) {
                    DesktopCloudResult.Err(e.localizedMessage ?: "Error subiendo a WebDAV.")
                }
            }
            DesktopCloudProvider.GITHUB -> {
                if (profile.secret.isBlank()) {
                    return DesktopCloudResult.Err("Para subir a GitHub necesitas pegar tu Personal Access Token en el perfil.")
                }
                val (owner, repo) = parseGitHubOwnerRepo(profile.url)
                    ?: return DesktopCloudResult.Err("Repositorio GitHub inválido.")
                val fullRel = joinRelativePath(profile.basePath, rel)
                val enc = encodePathSegments(fullRel)
                val branch = profile.branch.ifBlank { "main" }
                val existingSha = fetchGitHubFileSha(owner, repo, enc, branch, profile.secret)
                val b64 = Base64.getEncoder().encodeToString(bytes)
                val payload = buildString {
                    append('{')
                    append("\"message\":").append(jsonStr("Photon BMP: $safeName")).append(',')
                    append("\"content\":").append(jsonStr(b64)).append(',')
                    append("\"branch\":").append(jsonStr(branch))
                    if (!existingSha.isNullOrBlank()) {
                        append(",\"sha\":").append(jsonStr(existingSha))
                    }
                    append('}')
                }
                try {
                    val req = HttpRequest.newBuilder(URI.create("https://api.github.com/repos/$owner/$repo/contents/$enc"))
                        .timeout(Duration.ofSeconds(60))
                        .header("Accept", "application/vnd.github+json")
                        .header("Content-Type", "application/json; charset=utf-8")
                        .header("User-Agent", "PhotonBMP-Windows/${DesktopUpdateManager.currentVersionName}")
                        .header("Authorization", "Bearer ${profile.secret.trim()}")
                        .PUT(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                        .build()
                    val resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                    if (resp.statusCode() in 200..299) {
                        DesktopCloudResult.Ok("Subido a GitHub: $safeName")
                    } else {
                        DesktopCloudResult.Err("GitHub HTTP ${resp.statusCode()} al subir $safeName")
                    }
                } catch (e: Throwable) {
                    DesktopCloudResult.Err(e.localizedMessage ?: "Error subiendo a GitHub.")
                }
            }
        }
    }

    private fun fetchGitHubFileSha(owner: String, repo: String, encodedPath: String, branch: String, token: String): String? {
        val branchEnc = URLEncoder.encode(branch, StandardCharsets.UTF_8)
        return runCatching {
            val req = HttpRequest.newBuilder(URI.create("https://api.github.com/repos/$owner/$repo/contents/$encodedPath?ref=$branchEnc"))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "PhotonBMP-Windows/${DesktopUpdateManager.currentVersionName}")
                .header("Authorization", "Bearer ${token.trim()}")
                .GET()
                .build()
            val resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
            if (resp.statusCode() == 200) {
                (DesktopMiniJson.parse(resp.body()) as? Map<*, *>)?.get("sha") as? String
            } else null
        }.getOrNull()
    }

    fun createFolder(profile: DesktopCloudProfile, subPath: String, folderName: String): DesktopCloudResult<String> {
        val safeDir = sanitizeSegment(folderName)
        return when (profile.provider) {
            DesktopCloudProvider.WEBDAV -> {
                val url = webDavUrl(profile, joinRelativePath(subPath, safeDir), trailingSlash = true)
                    ?: return DesktopCloudResult.Err("URL WebDAV inválida.")
                try {
                    val reqBuilder = HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(20))
                        .method("MKCOL", HttpRequest.BodyPublishers.noBody())
                    if (profile.username.isNotBlank() || profile.secret.isNotBlank()) {
                        reqBuilder.header("Authorization", basicAuthHeader(profile.username, profile.secret))
                    }
                    val resp = httpClient.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                    if (resp.statusCode() in listOf(200, 201, 204, 405)) {
                        DesktopCloudResult.Ok("Carpeta lista: $safeDir")
                    } else {
                        DesktopCloudResult.Err("WebDAV HTTP ${resp.statusCode()} al crear carpeta.")
                    }
                } catch (e: Throwable) {
                    DesktopCloudResult.Err(e.localizedMessage ?: "Error creando carpeta WebDAV.")
                }
            }
            DesktopCloudProvider.GITHUB -> {
                uploadFile(profile, joinRelativePath(subPath, safeDir), ".gitkeep", ByteArray(0))
            }
        }
    }

    fun deleteEntry(profile: DesktopCloudProfile, entry: DesktopCloudEntry): DesktopCloudResult<String> =
        when (profile.provider) {
            DesktopCloudProvider.WEBDAV -> {
                val url = webDavUrl(profile, entry.path, trailingSlash = entry.isDirectory)
                    ?: return DesktopCloudResult.Err("URL WebDAV inválida.")
                try {
                    val reqBuilder = HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(20))
                        .DELETE()
                    if (profile.username.isNotBlank() || profile.secret.isNotBlank()) {
                        reqBuilder.header("Authorization", basicAuthHeader(profile.username, profile.secret))
                    }
                    val resp = httpClient.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                    if (resp.statusCode() in listOf(200, 202, 204)) {
                        DesktopCloudResult.Ok("Eliminado: ${entry.name}")
                    } else {
                        DesktopCloudResult.Err("WebDAV HTTP ${resp.statusCode()} al eliminar ${entry.name}")
                    }
                } catch (e: Throwable) {
                    DesktopCloudResult.Err(e.localizedMessage ?: "Error eliminando en WebDAV.")
                }
            }
            DesktopCloudProvider.GITHUB -> {
                if (entry.isDirectory) {
                    return DesktopCloudResult.Err("Por seguridad, las carpetas de GitHub se eliminan desde GitHub.com.")
                }
                if (profile.secret.isBlank()) {
                    return DesktopCloudResult.Err("Se requiere token para eliminar archivos en GitHub.")
                }
                val (owner, repo) = parseGitHubOwnerRepo(profile.url)
                    ?: return DesktopCloudResult.Err("Repositorio GitHub inválido.")
                val fullRel = joinRelativePath(profile.basePath, entry.path)
                val enc = encodePathSegments(fullRel)
                val branch = profile.branch.ifBlank { "main" }
                val sha = entry.sha ?: fetchGitHubFileSha(owner, repo, enc, branch, profile.secret)
                    ?: return DesktopCloudResult.Err("No se encontró el SHA de ${entry.name}.")
                val payload = """{"message":${jsonStr("Photon BMP: eliminar ${entry.name}")},"sha":${jsonStr(sha)},"branch":${jsonStr(branch)}}"""
                try {
                    val req = HttpRequest.newBuilder(URI.create("https://api.github.com/repos/$owner/$repo/contents/$enc"))
                        .timeout(Duration.ofSeconds(25))
                        .header("Accept", "application/vnd.github+json")
                        .header("Content-Type", "application/json; charset=utf-8")
                        .header("User-Agent", "PhotonBMP-Windows/${DesktopUpdateManager.currentVersionName}")
                        .header("Authorization", "Bearer ${profile.secret.trim()}")
                        .method("DELETE", HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                        .build()
                    val resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                    if (resp.statusCode() in 200..299) {
                        DesktopCloudResult.Ok("Eliminado de GitHub: ${entry.name}")
                    } else {
                        DesktopCloudResult.Err("GitHub HTTP ${resp.statusCode()} al eliminar ${entry.name}")
                    }
                } catch (e: Throwable) {
                    DesktopCloudResult.Err(e.localizedMessage ?: "Error eliminando en GitHub.")
                }
            }
        }

    private fun guessMimeType(fileName: String): String = when (fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)) {
        "bmp" -> "image/bmp"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "svg" -> "image/svg+xml"
        "json" -> "application/json; charset=utf-8"
        else -> "application/octet-stream"
    }

    // ── Sincronización de biblioteca de Patterns (formato compartido Android/Windows) ──

    fun encodePatternsToSharedJson(
        containers: List<DesktopPatternContainer>,
        patterns: List<DesktopStitchPattern>,
    ): String {
        val b64 = Base64.getEncoder()
        return buildString {
            append("{\"viewMode\":\"GALLERY\",\"containers\":[")
            containers.forEachIndexed { i, c ->
                if (i > 0) append(',')
                append('{')
                append("\"id\":").append(jsonStr(c.id)).append(',')
                append("\"name\":").append(jsonStr(c.name)).append(',')
                append("\"width\":").append(c.width).append(',')
                append("\"height\":").append(c.height).append(',')
                append("\"isBuiltIn\":").append(c.isBuiltIn)
                append('}')
            }
            append("],\"patterns\":[")
            patterns.forEachIndexed { i, p ->
                if (i > 0) append(',')
                append('{')
                append("\"id\":").append(jsonStr(p.id)).append(',')
                append("\"containerId\":").append(jsonStr(p.containerId)).append(',')
                append("\"name\":").append(jsonStr(p.name)).append(',')
                append("\"width\":").append(p.width).append(',')
                append("\"height\":").append(p.height).append(',')
                append("\"cells\":").append(jsonStr(b64.encodeToString(p.cells))).append(',')
                append("\"isMultiColor\":").append(p.isMultiColor)
                if (p.transparentMask != null) {
                    append(",\"transparentMask\":").append(jsonStr(b64.encodeToString(p.transparentMask)))
                }
                if (p.defaultColor1Idx != null) {
                    append(",\"defaultColor1Idx\":").append(p.defaultColor1Idx)
                }
                if (p.defaultColor2Idx != null) {
                    append(",\"defaultColor2Idx\":").append(p.defaultColor2Idx)
                }
                append(",\"savedTransparentBg\":").append(p.savedTransparentBg)
                append('}')
            }
            append("]}")
        }
    }

    @Suppress("UNCHECKED_CAST")
    fun decodePatternsFromSharedJson(jsonText: String): Pair<List<DesktopPatternContainer>, List<DesktopStitchPattern>>? {
        val root = DesktopMiniJson.parse(jsonText) as? Map<String, Any?> ?: return null
        val dec = Base64.getDecoder()
        val containers = ArrayList<DesktopPatternContainer>()
        val cArr = root["containers"] as? List<Any?> ?: emptyList()
        for (raw in cArr) {
            val m = raw as? Map<String, Any?> ?: continue
            val id = (m["id"] as? String)?.trim().orEmpty()
            val name = (m["name"] as? String)?.trim().orEmpty()
            val w = (m["width"] as? Number)?.toInt() ?: continue
            val h = (m["height"] as? Number)?.toInt() ?: continue
            if (id.isEmpty() || name.isEmpty() || w <= 0 || h <= 0) continue
            containers.add(
                DesktopPatternContainer(
                    id = id,
                    name = name,
                    width = w,
                    height = h,
                    isBuiltIn = (m["isBuiltIn"] as? Boolean) ?: false,
                )
            )
        }
        val patterns = ArrayList<DesktopStitchPattern>()
        val pArr = root["patterns"] as? List<Any?> ?: emptyList()
        for (raw in pArr) {
            val m = raw as? Map<String, Any?> ?: continue
            val id = (m["id"] as? String)?.trim().orEmpty()
            val cid = (m["containerId"] as? String)?.trim().orEmpty()
            val name = (m["name"] as? String)?.trim().orEmpty()
            val w = (m["width"] as? Number)?.toInt() ?: continue
            val h = (m["height"] as? Number)?.toInt() ?: continue
            val cellsB64 = m["cells"] as? String ?: continue
            val cells = runCatching { dec.decode(cellsB64) }.getOrNull() ?: continue
            if (id.isEmpty() || cid.isEmpty() || cells.size != w * h) continue
            val mask = (m["transparentMask"] as? String)?.takeIf { it.isNotEmpty() }
                ?.let { runCatching { dec.decode(it) }.getOrNull() }
            val c1 = (m["defaultColor1Idx"] as? Number)?.toInt()?.takeIf { it in 0..255 }
            val c2 = (m["defaultColor2Idx"] as? Number)?.toInt()?.takeIf { it in 0..255 }
            patterns.add(
                DesktopStitchPattern(
                    id = id,
                    containerId = cid,
                    name = name.ifEmpty { id },
                    width = w,
                    height = h,
                    cells = cells,
                    isMultiColor = (m["isMultiColor"] as? Boolean) ?: false,
                    transparentMask = mask,
                    defaultColor1Idx = c1,
                    defaultColor2Idx = c2,
                    savedTransparentBg = (m["savedTransparentBg"] as? Boolean) ?: false,
                )
            )
        }
        return containers to patterns
    }

    internal fun jsonStr(value: String): String = buildString(value.length + 2) {
        append('"')
        for (ch in value) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch < ' ') append(String.format(Locale.ROOT, "\\u%04x", ch.code)) else append(ch)
            }
        }
        append('"')
    }
}
