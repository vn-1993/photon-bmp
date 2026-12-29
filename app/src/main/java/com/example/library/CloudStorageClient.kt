package com.example.library

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayInputStream
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

enum class CloudProvider(val label: String) {
    WEBDAV("WebDAV / Koofr / Nextcloud / pCloud / NAS"),
    GITHUB("GitHub Repo (Privado o Público)"),
}

data class CloudProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val provider: CloudProvider,
    val url: String,
    val username: String = "",
    val secret: String = "",
    val branch: String = "main",
    val basePath: String = "",
)

data class CloudEntry(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long = 0L,
    val lastModified: String = "",
    val sha: String? = null,
    val downloadUrl: String? = null,
)

sealed class CloudResult<out T> {
    data class Ok<T>(val value: T) : CloudResult<T>()
    data class Err(val message: String) : CloudResult<Nothing>()
}

/**
 * Almacén local privado en SharedPreferences (MODE_PRIVATE).
 * Nunca se guardan tokens ni contraseñas en el repositorio público.
 */
object CloudProfileStore {
    private const val PREFS_NAME = "photon_cloud_profiles_v1"
    private const val KEY_JSON = "profiles_json"

    fun load(context: Context): List<CloudProfile> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_JSON, null)
            .orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val out = ArrayList<CloudProfile>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val name = obj.optString("name").trim()
                val url = obj.optString("url").trim()
                if (name.isEmpty() || url.isEmpty()) continue
                val prov = CloudProvider.entries.firstOrNull { it.name == obj.optString("provider") }
                    ?: CloudProvider.WEBDAV
                out.add(
                    CloudProfile(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        name = name,
                        provider = prov,
                        url = url,
                        username = obj.optString("username"),
                        secret = obj.optString("secret"),
                        branch = obj.optString("branch", "main").ifBlank { "main" },
                        basePath = obj.optString("basePath"),
                    )
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, profiles: List<CloudProfile>) {
        val arr = JSONArray()
        for (p in profiles) {
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("provider", p.provider.name)
                    put("url", p.url)
                    put("username", p.username)
                    put("secret", p.secret)
                    put("branch", p.branch.ifBlank { "main" })
                    put("basePath", p.basePath)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_JSON, arr.toString())
            .apply()
    }

    fun upsert(context: Context, profile: CloudProfile): List<CloudProfile> {
        val current = load(context).toMutableList()
        val idx = current.indexOfFirst { it.id == profile.id }
        if (idx >= 0) current[idx] = profile else current.add(profile)
        save(context, current)
        return current
    }

    fun delete(context: Context, profileId: String): List<CloudProfile> {
        val next = load(context).filterNot { it.id == profileId }
        save(context, next)
        return next
    }
}

/**
 * Convierte enlaces compartidos de Google Drive y Dropbox a URLs de descarga directa.
 */
object CloudUrlResolver {
    private val GDRIVE_FILE_RE = Regex("""https?://drive\.google\.com/file/d/([a-zA-Z0-9_-]+)""", RegexOption.IGNORE_CASE)
    private val GDRIVE_ID_RE = Regex("""[?&]id=([a-zA-Z0-9_-]+)""")

    fun resolveDirectDownloadUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        val uri = runCatching { URI.create(trimmed) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
        if (scheme != "http" && scheme != "https") return null
        val host = uri.host?.lowercase(Locale.ROOT) ?: return null

        if (host == "drive.google.com" || host == "docs.google.com") {
            val fileMatch = GDRIVE_FILE_RE.find(trimmed)
            if (fileMatch != null) {
                return "https://drive.google.com/uc?export=download&id=${fileMatch.groupValues[1]}"
            }
            val path = uri.path.orEmpty()
            if (path.startsWith("/open") || path.startsWith("/uc")) {
                val id = GDRIVE_ID_RE.find(trimmed)?.groupValues?.get(1)
                if (!id.isNullOrBlank()) {
                    return "https://drive.google.com/uc?export=download&id=$id"
                }
            }
        }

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
}

/**
 * Cliente universal sin OAuth para WebDAV (Koofr, Nextcloud, ownCloud, pCloud, NAS)
 * y GitHub Repos (privados o públicos con Personal Access Token local).
 */
object CloudStorageClient {
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val XML_MEDIA = "application/xml; charset=utf-8".toMediaType()
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    private const val B64_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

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
                URLEncoder.encode(seg, "UTF-8").replace("+", "%20")
            }

    private fun parseGitHubOwnerRepo(raw: String): Pair<String, String>? {
        val trimmed = raw.trim().removeSuffix("/").removeSuffix(".git")
        val cleaned = when {
            trimmed.startsWith("https://github.com/", ignoreCase = true) -> trimmed.substringAfter("github.com/", "")
            trimmed.startsWith("http://github.com/", ignoreCase = true) -> trimmed.substringAfter("github.com/", "")
            else -> trimmed.trimStart('/')
        }
        val parts = cleaned.split('/').filter { it.isNotBlank() }
        if (parts.size < 2) return null
        return parts[0] to parts[1]
    }

    private fun webDavUrl(profile: CloudProfile, relPath: String, trailingSlash: Boolean = false): String? {
        val base = profile.url.trim().trimEnd('/')
        val uri = runCatching { URI.create(base) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
        if (scheme != "http" && scheme != "https") return null
        val fullRel = joinRelativePath(profile.basePath, relPath)
        val encoded = encodePathSegments(fullRel)
        val url = if (encoded.isEmpty()) base else "$base/$encoded"
        return if (trailingSlash && !url.endsWith("/")) "$url/" else url
    }

    // ── Parsers puros (seguros contra XXE y testeables sin red) ────────

    fun parseWebDavPropfindXml(xmlText: String, requestUrlOrPath: String): List<CloudEntry> {
        if (xmlText.contains("<!DOCTYPE", ignoreCase = true) || xmlText.contains("<!ENTITY", ignoreCase = true)) {
            throw SecurityException("XML WebDAV rechazado por contener DOCTYPE/ENTITY.")
        }
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            runCatching { isXIncludeAware = false }
            runCatching { isExpandEntityReferences = false }
            runCatching { setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            runCatching { setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
        }
        val doc = factory.newDocumentBuilder().parse(ByteArrayInputStream(xmlText.toByteArray(Charsets.UTF_8)))
        val reqPathDecoded = normalizeSlashPath(extractDecodedPath(requestUrlOrPath))
        val out = ArrayList<CloudEntry>()

        val nsList = doc.getElementsByTagNameNS("*", "response")
        val list = if (nsList.length > 0) nsList else doc.getElementsByTagName("response")

        for (i in 0 until list.length) {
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
            out.add(
                CloudEntry(
                    name = sanitizeSegment(segName),
                    path = decodedHrefPath.trimStart('/'),
                    isDirectory = isDir,
                    sizeBytes = if (isDir) 0L else size,
                    lastModified = mod,
                )
            )
        }
        return out.sortedWith(compareByDescending<CloudEntry> { it.isDirectory }.thenBy { it.name.lowercase(Locale.ROOT) })
    }

    private fun extractDecodedPath(urlOrPath: String): String {
        val rawPath = runCatching { URI.create(urlOrPath.trim()).rawPath ?: urlOrPath }.getOrElse { urlOrPath }
        return runCatching { URLDecoder.decode(rawPath, "UTF-8") }.getOrElse { rawPath }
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

    fun parseGitHubContentsJson(jsonText: String): List<CloudEntry> {
        val trimmed = jsonText.trim()
        val arr = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            trimmed.startsWith("{") -> JSONArray().put(JSONObject(trimmed))
            else -> return emptyList()
        }
        val out = ArrayList<CloudEntry>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val name = obj.optString("name").trim()
            val path = obj.optString("path").trim()
            val type = obj.optString("type").trim()
            if (name.isEmpty() || path.isEmpty()) continue
            if (type != "dir" && type != "file") continue
            out.add(
                CloudEntry(
                    name = name,
                    path = normalizeRelativePath(path),
                    isDirectory = type == "dir",
                    sizeBytes = obj.optLong("size", 0L),
                    sha = obj.optString("sha").takeIf { it.isNotBlank() },
                    downloadUrl = obj.optString("download_url").takeIf { it.isNotBlank() },
                )
            )
        }
        return out.sortedWith(compareByDescending<CloudEntry> { it.isDirectory }.thenBy { it.name.lowercase(Locale.ROOT) })
    }

    // ── Operaciones de red (coroutines Dispatchers.IO) ─────────────────

    suspend fun downloadDirectUrl(rawUrl: String): CloudResult<Pair<String, ByteArray>> = withContext(Dispatchers.IO) {
        val resolved = CloudUrlResolver.resolveDirectDownloadUrl(rawUrl)
            ?: return@withContext CloudResult.Err("URL inválida. Usa un enlace http:// o https://.")
        try {
            val req = Request.Builder()
                .url(resolved)
                .header("User-Agent", "PhotonBMP-Android")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext CloudResult.Err("HTTP ${resp.code} al descargar el enlace.")
                }
                val bytes = resp.body?.bytes() ?: ByteArray(0)
                val ct = resp.header("Content-Type").orEmpty().lowercase(Locale.ROOT)
                val head = String(bytes.copyOfRange(0, minOf(bytes.size, 256)), Charsets.UTF_8)
                    .trimStart().lowercase(Locale.ROOT)
                if (ct.contains("text/html") || head.startsWith("<!doctype html") || head.startsWith("<html")) {
                    return@withContext CloudResult.Err(
                        "El enlace devolvió HTML en lugar del archivo. En Google Drive compártelo como 'Cualquier persona con el enlace'."
                    )
                }
                val fileName = extractFileName(resp.header("Content-Disposition"), resp.request.url.toString())
                CloudResult.Ok(fileName to bytes)
            }
        } catch (e: Throwable) {
            CloudResult.Err(e.localizedMessage ?: "Error al descargar el enlace.")
        }
    }

    private fun extractFileName(contentDisposition: String?, fallbackUrl: String): String {
        if (!contentDisposition.isNullOrBlank()) {
            val utf8Match = Regex("""filename\*=UTF-8''([^;\r\n]+)""", RegexOption.IGNORE_CASE).find(contentDisposition)
            if (utf8Match != null) {
                val dec = runCatching { URLDecoder.decode(utf8Match.groupValues[1], "UTF-8") }.getOrNull()
                if (!dec.isNullOrBlank()) return sanitizeSegment(dec)
            }
            val plainMatch = Regex("""filename="?([^";\r\n]+)"?""", RegexOption.IGNORE_CASE).find(contentDisposition)
            if (plainMatch != null) {
                val clean = sanitizeSegment(plainMatch.groupValues[1])
                if (clean.isNotBlank()) return clean
            }
        }
        val pathSeg = runCatching { URI.create(fallbackUrl).path }.getOrNull()
            ?.substringAfterLast('/')
            ?.let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrNull() }
            .orEmpty()
        val clean = sanitizeSegment(pathSeg)
        return if (clean.contains('.')) clean else "descarga_nube.bmp"
    }

    suspend fun testConnection(profile: CloudProfile): CloudResult<String> = withContext(Dispatchers.IO) {
        when (profile.provider) {
            CloudProvider.WEBDAV -> {
                val url = webDavUrl(profile, "", trailingSlash = true)
                    ?: return@withContext CloudResult.Err("URL WebDAV inválida.")
                try {
                    val b = Request.Builder()
                        .url(url)
                        .header("Depth", "0")
                        .method("PROPFIND", ByteArray(0).toRequestBody(XML_MEDIA))
                    if (profile.username.isNotBlank() || profile.secret.isNotBlank()) {
                        b.header("Authorization", Credentials.basic(profile.username, profile.secret))
                    }
                    httpClient.newCall(b.build()).execute().use { resp ->
                        if (resp.code in listOf(200, 207)) {
                            CloudResult.Ok("Conexión WebDAV correcta (HTTP ${resp.code}).")
                        } else {
                            CloudResult.Err("WebDAV HTTP ${resp.code}. Revisa URL, usuario y contraseña de app.")
                        }
                    }
                } catch (e: Throwable) {
                    CloudResult.Err(e.localizedMessage ?: "No se pudo conectar al servidor WebDAV.")
                }
            }
            CloudProvider.GITHUB -> {
                val (owner, repo) = parseGitHubOwnerRepo(profile.url)
                    ?: return@withContext CloudResult.Err("Usa formato usuario/repositorio.")
                try {
                    val b = Request.Builder()
                        .url("https://api.github.com/repos/$owner/$repo")
                        .header("Accept", "application/vnd.github+json")
                        .header("User-Agent", "PhotonBMP-Android")
                        .get()
                    if (profile.secret.isNotBlank()) {
                        b.header("Authorization", "Bearer ${profile.secret.trim()}")
                    }
                    httpClient.newCall(b.build()).execute().use { resp ->
                        if (resp.isSuccessful) {
                            CloudResult.Ok("Conectado a GitHub: $owner/$repo")
                        } else {
                            CloudResult.Err("GitHub HTTP ${resp.code}. Si es privado, agrega tu Personal Access Token (Contents).")
                        }
                    }
                } catch (e: Throwable) {
                    CloudResult.Err(e.localizedMessage ?: "No se pudo conectar a GitHub.")
                }
            }
        }
    }

    suspend fun listDirectory(profile: CloudProfile, subPath: String): CloudResult<List<CloudEntry>> =
        withContext(Dispatchers.IO) {
            when (profile.provider) {
                CloudProvider.WEBDAV -> listWebDav(profile, subPath)
                CloudProvider.GITHUB -> listGitHub(profile, subPath)
            }
        }

    private fun listWebDav(profile: CloudProfile, subPath: String): CloudResult<List<CloudEntry>> {
        val url = webDavUrl(profile, subPath, trailingSlash = true)
            ?: return CloudResult.Err("URL WebDAV inválida.")
        return try {
            val body = """<?xml version="1.0" encoding="utf-8"?><d:propfind xmlns:d="DAV:"><d:prop><d:resourcetype/><d:getcontentlength/><d:getlastmodified/><d:displayname/></d:prop></d:propfind>"""
            val b = Request.Builder()
                .url(url)
                .header("Depth", "1")
                .method("PROPFIND", body.toRequestBody(XML_MEDIA))
            if (profile.username.isNotBlank() || profile.secret.isNotBlank()) {
                b.header("Authorization", Credentials.basic(profile.username, profile.secret))
            }
            httpClient.newCall(b.build()).execute().use { resp ->
                if (resp.code !in listOf(200, 207)) {
                    return CloudResult.Err("WebDAV HTTP ${resp.code} al listar carpeta.")
                }
                val text = resp.body?.string().orEmpty()
                val entries = parseWebDavPropfindXml(text, url).map { e ->
                    e.copy(path = joinRelativePath(subPath, e.name))
                }
                CloudResult.Ok(entries)
            }
        } catch (e: Throwable) {
            CloudResult.Err(e.localizedMessage ?: "Error listando WebDAV.")
        }
    }

    private fun listGitHub(profile: CloudProfile, subPath: String): CloudResult<List<CloudEntry>> {
        val (owner, repo) = parseGitHubOwnerRepo(profile.url)
            ?: return CloudResult.Err("Repositorio GitHub inválido.")
        val rel = joinRelativePath(profile.basePath, subPath)
        val encPath = encodePathSegments(rel)
        val branchEnc = URLEncoder.encode(profile.branch.ifBlank { "main" }, "UTF-8")
        val url = if (encPath.isEmpty()) {
            "https://api.github.com/repos/$owner/$repo/contents?ref=$branchEnc"
        } else {
            "https://api.github.com/repos/$owner/$repo/contents/$encPath?ref=$branchEnc"
        }
        return try {
            val b = Request.Builder()
                .url(url)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "PhotonBMP-Android")
                .get()
            if (profile.secret.isNotBlank()) {
                b.header("Authorization", "Bearer ${profile.secret.trim()}")
            }
            httpClient.newCall(b.build()).execute().use { resp ->
                if (resp.code == 404) return CloudResult.Ok(emptyList())
                if (!resp.isSuccessful) {
                    return CloudResult.Err("GitHub HTTP ${resp.code} al listar $rel.")
                }
                val basePrefix = normalizeRelativePath(profile.basePath)
                val entries = parseGitHubContentsJson(resp.body?.string().orEmpty()).map { e ->
                    val relToBase = if (basePrefix.isNotEmpty() && e.path.startsWith("$basePrefix/")) {
                        e.path.removePrefix("$basePrefix/")
                    } else e.path
                    e.copy(path = relToBase)
                }
                CloudResult.Ok(entries)
            }
        } catch (e: Throwable) {
            CloudResult.Err(e.localizedMessage ?: "Error listando GitHub.")
        }
    }

    suspend fun downloadFile(profile: CloudProfile, entry: CloudEntry): CloudResult<ByteArray> =
        withContext(Dispatchers.IO) {
            when (profile.provider) {
                CloudProvider.WEBDAV -> {
                    val url = webDavUrl(profile, entry.path, trailingSlash = false)
                        ?: return@withContext CloudResult.Err("URL WebDAV inválida.")
                    try {
                        val b = Request.Builder().url(url).get()
                        if (profile.username.isNotBlank() || profile.secret.isNotBlank()) {
                            b.header("Authorization", Credentials.basic(profile.username, profile.secret))
                        }
                        httpClient.newCall(b.build()).execute().use { resp ->
                            if (!resp.isSuccessful) {
                                CloudResult.Err("HTTP ${resp.code} al descargar ${entry.name}")
                            } else {
                                CloudResult.Ok(resp.body?.bytes() ?: ByteArray(0))
                            }
                        }
                    } catch (e: Throwable) {
                        CloudResult.Err(e.localizedMessage ?: "Error descargando archivo.")
                    }
                }
                CloudProvider.GITHUB -> {
                    val (owner, repo) = parseGitHubOwnerRepo(profile.url)
                        ?: return@withContext CloudResult.Err("Repositorio GitHub inválido.")
                    val enc = encodePathSegments(joinRelativePath(profile.basePath, entry.path))
                    val branchEnc = URLEncoder.encode(profile.branch.ifBlank { "main" }, "UTF-8")
                    try {
                        val b = Request.Builder()
                            .url("https://api.github.com/repos/$owner/$repo/contents/$enc?ref=$branchEnc")
                            .header("Accept", "application/vnd.github.raw+json")
                            .header("User-Agent", "PhotonBMP-Android")
                            .get()
                        if (profile.secret.isNotBlank()) {
                            b.header("Authorization", "Bearer ${profile.secret.trim()}")
                        }
                        httpClient.newCall(b.build()).execute().use { resp ->
                            if (!resp.isSuccessful) {
                                CloudResult.Err("GitHub HTTP ${resp.code} al descargar ${entry.name}")
                            } else {
                                CloudResult.Ok(resp.body?.bytes() ?: ByteArray(0))
                            }
                        }
                    } catch (e: Throwable) {
                        CloudResult.Err(e.localizedMessage ?: "Error descargando desde GitHub.")
                    }
                }
            }
        }

    suspend fun uploadFile(
        profile: CloudProfile,
        subPath: String,
        fileName: String,
        bytes: ByteArray,
    ): CloudResult<String> = withContext(Dispatchers.IO) {
        val safeName = sanitizeSegment(fileName)
        val rel = joinRelativePath(subPath, safeName)
        when (profile.provider) {
            CloudProvider.WEBDAV -> {
                val url = webDavUrl(profile, rel, trailingSlash = false)
                    ?: return@withContext CloudResult.Err("URL WebDAV inválida.")
                try {
                    val media = guessMimeType(safeName).toMediaType()
                    val b = Request.Builder()
                        .url(url)
                        .put(bytes.toRequestBody(media))
                    if (profile.username.isNotBlank() || profile.secret.isNotBlank()) {
                        b.header("Authorization", Credentials.basic(profile.username, profile.secret))
                    }
                    httpClient.newCall(b.build()).execute().use { resp ->
                        if (resp.isSuccessful) CloudResult.Ok("Subido: $safeName")
                        else CloudResult.Err("WebDAV HTTP ${resp.code} al subir $safeName")
                    }
                } catch (e: Throwable) {
                    CloudResult.Err(e.localizedMessage ?: "Error subiendo a WebDAV.")
                }
            }
            CloudProvider.GITHUB -> {
                if (profile.secret.isBlank()) {
                    return@withContext CloudResult.Err("Agrega tu Personal Access Token en el perfil para subir a GitHub.")
                }
                val (owner, repo) = parseGitHubOwnerRepo(profile.url)
                    ?: return@withContext CloudResult.Err("Repositorio GitHub inválido.")
                val enc = encodePathSegments(joinRelativePath(profile.basePath, rel))
                val branch = profile.branch.ifBlank { "main" }
                val existingSha = fetchGitHubFileSha(owner, repo, enc, branch, profile.secret)
                val payload = JSONObject().apply {
                    put("message", "Photon BMP: $safeName")
                    put("content", encodeBase64(bytes))
                    put("branch", branch)
                    if (!existingSha.isNullOrBlank()) put("sha", existingSha)
                }.toString()
                try {
                    val req = Request.Builder()
                        .url("https://api.github.com/repos/$owner/$repo/contents/$enc")
                        .header("Accept", "application/vnd.github+json")
                        .header("User-Agent", "PhotonBMP-Android")
                        .header("Authorization", "Bearer ${profile.secret.trim()}")
                        .put(payload.toRequestBody(JSON_MEDIA))
                        .build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) CloudResult.Ok("Subido a GitHub: $safeName")
                        else CloudResult.Err("GitHub HTTP ${resp.code} al subir $safeName")
                    }
                } catch (e: Throwable) {
                    CloudResult.Err(e.localizedMessage ?: "Error subiendo a GitHub.")
                }
            }
        }
    }

    private fun fetchGitHubFileSha(owner: String, repo: String, encPath: String, branch: String, token: String): String? {
        val branchEnc = URLEncoder.encode(branch, "UTF-8")
        return runCatching {
            val req = Request.Builder()
                .url("https://api.github.com/repos/$owner/$repo/contents/$encPath?ref=$branchEnc")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "PhotonBMP-Android")
                .header("Authorization", "Bearer ${token.trim()}")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) JSONObject(resp.body?.string().orEmpty()).optString("sha").takeIf { it.isNotBlank() }
                else null
            }
        }.getOrNull()
    }

    suspend fun createFolder(profile: CloudProfile, subPath: String, folderName: String): CloudResult<String> =
        withContext(Dispatchers.IO) {
            val safeDir = sanitizeSegment(folderName)
            when (profile.provider) {
                CloudProvider.WEBDAV -> {
                    val url = webDavUrl(profile, joinRelativePath(subPath, safeDir), trailingSlash = true)
                        ?: return@withContext CloudResult.Err("URL WebDAV inválida.")
                    try {
                        val b = Request.Builder()
                            .url(url)
                            .method("MKCOL", ByteArray(0).toRequestBody(null))
                        if (profile.username.isNotBlank() || profile.secret.isNotBlank()) {
                            b.header("Authorization", Credentials.basic(profile.username, profile.secret))
                        }
                        httpClient.newCall(b.build()).execute().use { resp ->
                            if (resp.code in listOf(200, 201, 204, 405)) CloudResult.Ok("Carpeta lista: $safeDir")
                            else CloudResult.Err("WebDAV HTTP ${resp.code} al crear carpeta.")
                        }
                    } catch (e: Throwable) {
                        CloudResult.Err(e.localizedMessage ?: "Error creando carpeta WebDAV.")
                    }
                }
                CloudProvider.GITHUB -> uploadFile(profile, joinRelativePath(subPath, safeDir), ".gitkeep", ByteArray(0))
            }
        }

    suspend fun deleteEntry(profile: CloudProfile, entry: CloudEntry): CloudResult<String> =
        withContext(Dispatchers.IO) {
            when (profile.provider) {
                CloudProvider.WEBDAV -> {
                    val url = webDavUrl(profile, entry.path, trailingSlash = entry.isDirectory)
                        ?: return@withContext CloudResult.Err("URL WebDAV inválida.")
                    try {
                        val b = Request.Builder().url(url).delete()
                        if (profile.username.isNotBlank() || profile.secret.isNotBlank()) {
                            b.header("Authorization", Credentials.basic(profile.username, profile.secret))
                        }
                        httpClient.newCall(b.build()).execute().use { resp ->
                            if (resp.code in listOf(200, 202, 204)) CloudResult.Ok("Eliminado: ${entry.name}")
                            else CloudResult.Err("WebDAV HTTP ${resp.code} al eliminar ${entry.name}")
                        }
                    } catch (e: Throwable) {
                        CloudResult.Err(e.localizedMessage ?: "Error eliminando en WebDAV.")
                    }
                }
                CloudProvider.GITHUB -> {
                    if (entry.isDirectory) {
                        return@withContext CloudResult.Err("Las carpetas de GitHub se eliminan desde GitHub.com.")
                    }
                    if (profile.secret.isBlank()) {
                        return@withContext CloudResult.Err("Se requiere token para eliminar en GitHub.")
                    }
                    val (owner, repo) = parseGitHubOwnerRepo(profile.url)
                        ?: return@withContext CloudResult.Err("Repositorio GitHub inválido.")
                    val enc = encodePathSegments(joinRelativePath(profile.basePath, entry.path))
                    val branch = profile.branch.ifBlank { "main" }
                    val sha = entry.sha ?: fetchGitHubFileSha(owner, repo, enc, branch, profile.secret)
                        ?: return@withContext CloudResult.Err("No se encontró SHA de ${entry.name}.")
                    val payload = JSONObject().apply {
                        put("message", "Photon BMP: eliminar ${entry.name}")
                        put("sha", sha)
                        put("branch", branch)
                    }.toString()
                    try {
                        val req = Request.Builder()
                            .url("https://api.github.com/repos/$owner/$repo/contents/$enc")
                            .header("Accept", "application/vnd.github+json")
                            .header("User-Agent", "PhotonBMP-Android")
                            .header("Authorization", "Bearer ${profile.secret.trim()}")
                            .delete(payload.toRequestBody(JSON_MEDIA))
                            .build()
                        httpClient.newCall(req).execute().use { resp ->
                            if (resp.isSuccessful) CloudResult.Ok("Eliminado de GitHub: ${entry.name}")
                            else CloudResult.Err("GitHub HTTP ${resp.code} al eliminar ${entry.name}")
                        }
                    } catch (e: Throwable) {
                        CloudResult.Err(e.localizedMessage ?: "Error eliminando en GitHub.")
                    }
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

    internal fun encodeBase64(data: ByteArray): String {
        val sb = StringBuilder(((data.size + 2) / 3) * 4)
        var i = 0
        while (i < data.size) {
            val b0 = data[i].toInt() and 0xFF
            val has1 = i + 1 < data.size
            val has2 = i + 2 < data.size
            val b1 = if (has1) data[i + 1].toInt() and 0xFF else 0
            val b2 = if (has2) data[i + 2].toInt() and 0xFF else 0
            sb.append(B64_CHARS[b0 ushr 2])
            sb.append(B64_CHARS[((b0 and 0x03) shl 4) or (b1 ushr 4)])
            sb.append(if (has1) B64_CHARS[((b1 and 0x0F) shl 2) or (b2 ushr 6)] else '=')
            sb.append(if (has2) B64_CHARS[b2 and 0x3F] else '=')
            i += 3
        }
        return sb.toString()
    }
}
