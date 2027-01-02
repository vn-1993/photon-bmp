package com.example.engine

import android.content.Context
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

data class PatternLibraryData(
    val containers: List<PatternContainer>,
    val patterns: List<StitchPattern>,
    val viewMode: PatternViewMode = PatternViewMode.GALLERY,
)

/**
 * Local on-device repository storing user-created Pattern Containers, custom Stitch Patterns
 * (including their assigned .dis colors), and preferred view mode in app-private storage.
 * Patterns larger than [PatternLimits.BINARY_STORAGE_THRESHOLD] cells are stored as GZIP binary
 * files inside `patterns_bin/` so multi-megapixel patterns (e.g. 1440×6000) never bloat JSON.
 */
class PatternRepository(context: Context) {

    private val storageFile = File(context.filesDir, "photon_pattern_library_v1.json")
    private val binDir = File(context.filesDir, "patterns_bin")

    private fun sanitizeFileToken(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(96).ifBlank { "pat" }

    private fun readGzipSafe(fileName: String): ByteArray? {
        if (fileName.isBlank()) return null
        val rootCanon = runCatching { binDir.canonicalPath }.getOrNull() ?: return null
        val target = File(binDir, fileName)
        val targetCanon = runCatching { target.canonicalPath }.getOrNull() ?: return null
        if (!targetCanon.startsWith(rootCanon + File.separator) || !target.exists()) return null
        return runCatching {
            GZIPInputStream(FileInputStream(target)).use { it.readBytes() }
        }.getOrNull()
    }

    private fun writeGzipAtomic(fileName: String, bytes: ByteArray): Boolean {
        return runCatching {
            binDir.mkdirs()
            val target = File(binDir, fileName)
            val tmp = File(binDir, "$fileName.tmp")
            GZIPOutputStream(FileOutputStream(tmp)).use { it.write(bytes) }
            if (target.exists()) target.delete()
            tmp.renameTo(target)
        }.getOrDefault(false)
    }

    fun load(): PatternLibraryData {
        val defaults = DefaultPatterns.defaultContainers()
        if (!storageFile.exists()) {
            return PatternLibraryData(
                containers = defaults,
                patterns = DefaultPatterns.starterPatterns(),
                viewMode = PatternViewMode.GALLERY,
            )
        }
        return try {
            val root = JSONObject(storageFile.readText(Charsets.UTF_8))
            val viewModeStr = root.optString("viewMode", PatternViewMode.GALLERY.name)
            val viewMode = PatternViewMode.entries.firstOrNull { it.name == viewModeStr }
                ?: PatternViewMode.GALLERY

            val loadedContainers = ArrayList<PatternContainer>()
            val cArr = root.optJSONArray("containers") ?: JSONArray()
            for (i in 0 until cArr.length()) {
                val obj = cArr.getJSONObject(i)
                val cw = obj.getInt("width").coerceIn(1, PatternLimits.MAX_WIDTH)
                val ch = obj.getInt("height").coerceIn(1, PatternLimits.MAX_HEIGHT)
                loadedContainers.add(
                    PatternContainer(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        width = cw,
                        height = ch,
                        isBuiltIn = obj.optBoolean("isBuiltIn", false),
                    )
                )
            }
            // Ensure all built-in default containers exist
            val existingIds = loadedContainers.map { it.id }.toSet()
            val mergedContainers = defaults.filter { it.id !in existingIds } + loadedContainers

            val loadedPatterns = ArrayList<StitchPattern>()
            val pArr = root.optJSONArray("patterns") ?: JSONArray()
            for (i in 0 until pArr.length()) {
                val obj = pArr.getJSONObject(i)
                val pw = obj.getInt("width")
                val ph = obj.getInt("height")
                if (pw !in 1..PatternLimits.MAX_WIDTH || ph !in 1..PatternLimits.MAX_HEIGHT) continue
                val cellsFile = obj.optString("cellsFile", "")
                val cells = (if (cellsFile.isNotEmpty()) readGzipSafe(cellsFile) else null)
                    ?: obj.optString("cells", "").takeIf { it.isNotEmpty() }?.let { Base64.decode(it, Base64.NO_WRAP) }
                    ?: continue
                if (cells.size != pw * ph) continue
                val maskFile = obj.optString("maskFile", "")
                val mask = (if (maskFile.isNotEmpty()) readGzipSafe(maskFile) else null)
                    ?: obj.optString("transparentMask", "").takeIf { it.isNotEmpty() }?.let { Base64.decode(it, Base64.NO_WRAP) }
                val c1Raw = obj.optInt("defaultColor1Idx", -1)
                val c2Raw = obj.optInt("defaultColor2Idx", -1)
                loadedPatterns.add(
                    StitchPattern(
                        id = obj.getString("id"),
                        containerId = obj.getString("containerId"),
                        name = obj.getString("name"),
                        width = pw,
                        height = ph,
                        cells = cells,
                        isMultiColor = obj.optBoolean("isMultiColor", false),
                        transparentMask = mask?.takeIf { it.size == pw * ph },
                        defaultColor1Idx = if (c1Raw in 0..255) c1Raw else null,
                        defaultColor2Idx = if (c2Raw in 0..255) c2Raw else null,
                        savedTransparentBg = obj.optBoolean("savedTransparentBg", false),
                    )
                )
            }
            PatternLibraryData(
                containers = mergedContainers,
                patterns = loadedPatterns,
                viewMode = viewMode,
            )
        } catch (_: Throwable) {
            PatternLibraryData(
                containers = defaults,
                patterns = DefaultPatterns.starterPatterns(),
                viewMode = PatternViewMode.GALLERY,
            )
        }
    }

    fun save(data: PatternLibraryData) {
        try {
            val root = JSONObject()
            root.put("viewMode", data.viewMode.name)
            val cArr = JSONArray()
            for (c in data.containers) {
                cArr.put(
                    JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("width", c.width)
                        put("height", c.height)
                        put("isBuiltIn", c.isBuiltIn)
                    }
                )
            }
            root.put("containers", cArr)

            val usedBinFiles = HashSet<String>()
            val pArr = JSONArray()
            for (p in data.patterns) {
                val safeToken = sanitizeFileToken(p.id)
                val useBinary = p.cells.size > PatternLimits.BINARY_STORAGE_THRESHOLD
                pArr.put(
                    JSONObject().apply {
                        put("id", p.id)
                        put("containerId", p.containerId)
                        put("name", p.name)
                        put("width", p.width)
                        put("height", p.height)
                        if (useBinary) {
                            val cellsName = "$safeToken.cells.gz"
                            if (writeGzipAtomic(cellsName, p.cells)) {
                                put("cellsFile", cellsName)
                                usedBinFiles.add(cellsName)
                            } else {
                                put("cells", Base64.encodeToString(p.cells, Base64.NO_WRAP))
                            }
                        } else {
                            put("cells", Base64.encodeToString(p.cells, Base64.NO_WRAP))
                        }
                        put("isMultiColor", p.isMultiColor)
                        if (p.transparentMask != null) {
                            if (useBinary) {
                                val maskName = "$safeToken.mask.gz"
                                if (writeGzipAtomic(maskName, p.transparentMask)) {
                                    put("maskFile", maskName)
                                    usedBinFiles.add(maskName)
                                } else {
                                    put("transparentMask", Base64.encodeToString(p.transparentMask, Base64.NO_WRAP))
                                }
                            } else {
                                put("transparentMask", Base64.encodeToString(p.transparentMask, Base64.NO_WRAP))
                            }
                        }
                        if (p.defaultColor1Idx != null) {
                            put("defaultColor1Idx", p.defaultColor1Idx)
                        }
                        if (p.defaultColor2Idx != null) {
                            put("defaultColor2Idx", p.defaultColor2Idx)
                        }
                        put("savedTransparentBg", p.savedTransparentBg)
                    }
                )
            }
            root.put("patterns", pArr)

            val tmpFile = File(storageFile.parentFile, "${storageFile.name}.tmp")
            tmpFile.writeText(root.toString(), Charsets.UTF_8)
            tmpFile.renameTo(storageFile)

            // Limpiar archivos .gz huérfanos de patterns eliminados
            if (binDir.exists() && binDir.isDirectory) {
                binDir.listFiles()?.forEach { f ->
                    if (f.isFile && f.name.endsWith(".gz") && f.name !in usedBinFiles) {
                        f.delete()
                    }
                }
            }
        } catch (_: Throwable) {
            // Best-effort atomic write
        }
    }
}

