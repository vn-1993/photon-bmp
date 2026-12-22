package com.example.engine

import android.content.Context
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class PatternLibraryData(
    val containers: List<PatternContainer>,
    val patterns: List<StitchPattern>,
    val viewMode: PatternViewMode = PatternViewMode.GALLERY,
)

/**
 * Local on-device repository storing user-created Pattern Containers, custom Stitch Patterns
 * (including their assigned .dis colors), and preferred view mode in app-private storage.
 */
class PatternRepository(context: Context) {

    private val storageFile = File(context.filesDir, "photon_pattern_library_v1.json")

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
                loadedContainers.add(
                    PatternContainer(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        width = obj.getInt("width"),
                        height = obj.getInt("height"),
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
                val cells = Base64.decode(obj.getString("cells"), Base64.NO_WRAP)
                val maskStr = obj.optString("transparentMask", "")
                val mask = if (maskStr.isNotEmpty()) Base64.decode(maskStr, Base64.NO_WRAP) else null
                val c1Raw = obj.optInt("defaultColor1Idx", -1)
                val c2Raw = obj.optInt("defaultColor2Idx", -1)
                loadedPatterns.add(
                    StitchPattern(
                        id = obj.getString("id"),
                        containerId = obj.getString("containerId"),
                        name = obj.getString("name"),
                        width = obj.getInt("width"),
                        height = obj.getInt("height"),
                        cells = cells,
                        isMultiColor = obj.optBoolean("isMultiColor", false),
                        transparentMask = mask,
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

            val pArr = JSONArray()
            for (p in data.patterns) {
                pArr.put(
                    JSONObject().apply {
                        put("id", p.id)
                        put("containerId", p.containerId)
                        put("name", p.name)
                        put("width", p.width)
                        put("height", p.height)
                        put("cells", Base64.encodeToString(p.cells, Base64.NO_WRAP))
                        put("isMultiColor", p.isMultiColor)
                        if (p.transparentMask != null) {
                            put("transparentMask", Base64.encodeToString(p.transparentMask, Base64.NO_WRAP))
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
        } catch (_: Throwable) {
            // Best-effort atomic write
        }
    }
}
