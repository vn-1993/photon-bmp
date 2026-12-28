package dev.frijol.photonbmp.desktop

import java.awt.image.BufferedImage
import java.io.File
import java.util.Base64
import java.util.Properties
import kotlin.math.abs

/**
 * Contenedor (carpeta) que agrupa patterns de una medida específica ancho × alto.
 */
data class DesktopPatternContainer(
    val id: String,
    val name: String,
    val width: Int,
    val height: Int,
    val isBuiltIn: Boolean = false,
)

/**
 * Pattern reutilizable de tejido (2 colores dinámicos o multicolor indexado 8-bit).
 * Equivalente exacto a `StitchPattern` de Android.
 */
data class DesktopStitchPattern(
    val id: String,
    val containerId: String,
    val name: String,
    val width: Int,
    val height: Int,
    val cells: ByteArray,
    val isMultiColor: Boolean = false,
    val transparentMask: ByteArray? = null,
    val defaultColor1Idx: Int? = null,
    val defaultColor2Idx: Int? = null,
    val savedTransparentBg: Boolean = false,
) {
    fun sampleColorIndex(
        x: Int,
        y: Int,
        color1Idx: Int,
        color2Idx: Int,
        transparentBg: Boolean,
    ): Int? {
        if (width <= 0 || height <= 0 || cells.isEmpty()) return color1Idx
        val px = ((x % width) + width) % width
        val py = ((y % height) + height) % height
        val pos = py * width + px
        if (pos !in cells.indices) return color1Idx

        return if (isMultiColor) {
            if (transparentMask != null && pos in transparentMask.indices && transparentMask[pos].toInt() != 0) {
                null
            } else {
                cells[pos].toInt() and 0xFF
            }
        } else {
            val bit = cells[pos].toInt() != 0
            if (bit) color1Idx else if (transparentBg) null else color2Idx
        }
    }

    fun toTileBufferedImage(
        palette: ByteArray,
        color1Idx: Int,
        color2Idx: Int,
        transparentBg: Boolean = false,
    ): BufferedImage {
        val w = width.coerceAtLeast(1)
        val h = height.coerceAtLeast(1)
        val pixels = IntArray(w * h)
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                val ci = sampleColorIndex(x, y, color1Idx, color2Idx, transparentBg)
                pixels[row + x] = if (ci == null) {
                    0x00000000
                } else {
                    val o = (ci and 0xFF) * 3
                    val r = if (o + 2 < palette.size) palette[o].toInt() and 0xFF else 0
                    val g = if (o + 2 < palette.size) palette[o + 1].toInt() and 0xFF else 0
                    val b = if (o + 2 < palette.size) palette[o + 2].toInt() and 0xFF else 0
                    (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
        }
        return BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB).apply {
            setRGB(0, 0, w, h, pixels, 0, w)
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DesktopStitchPattern) return false
        return id == other.id &&
            containerId == other.containerId &&
            name == other.name &&
            width == other.width &&
            height == other.height &&
            isMultiColor == other.isMultiColor &&
            defaultColor1Idx == other.defaultColor1Idx &&
            defaultColor2Idx == other.defaultColor2Idx &&
            savedTransparentBg == other.savedTransparentBg &&
            cells.contentEquals(other.cells) &&
            (transparentMask?.contentEquals(other.transparentMask ?: ByteArray(0))
                ?: (other.transparentMask == null))
    }

    override fun hashCode(): Int {
        var r = id.hashCode()
        r = 31 * r + containerId.hashCode()
        r = 31 * r + name.hashCode()
        r = 31 * r + width
        r = 31 * r + height
        r = 31 * r + cells.contentHashCode()
        r = 31 * r + isMultiColor.hashCode()
        r = 31 * r + (transparentMask?.contentHashCode() ?: 0)
        r = 31 * r + (defaultColor1Idx ?: -1)
        r = 31 * r + (defaultColor2Idx ?: -1)
        r = 31 * r + savedTransparentBg.hashCode()
        return r
    }
}

data class DesktopPatternFillSpec(
    val pattern: DesktopStitchPattern,
    val color1Idx: Int,
    val color2Idx: Int,
    val transparentBg: Boolean = false,
)

object DesktopDefaultPatterns {
    val DEFAULT_SIZES = listOf(4, 6, 8, 12, 16, 18, 24, 32, 48, 64)

    fun defaultContainers(): List<DesktopPatternContainer> = DEFAULT_SIZES.map { sz ->
        DesktopPatternContainer(
            id = "c_${sz}x${sz}",
            name = "${sz}×${sz}",
            width = sz,
            height = sz,
            isBuiltIn = true,
        )
    }

    fun starterPatterns(): List<DesktopStitchPattern> = listOf(
        DesktopStitchPattern(
            id = "starter_pique_4x4",
            containerId = "c_4x4",
            name = "Piqué 2×2",
            width = 4,
            height = 4,
            cells = ByteArray(16) { i ->
                val x = i % 4; val y = i / 4
                if (((x / 2) + (y / 2)) % 2 == 0) 1 else 0
            },
            defaultColor1Idx = 1,
            defaultColor2Idx = 4,
        ),
        DesktopStitchPattern(
            id = "starter_sarga_4x4",
            containerId = "c_4x4",
            name = "Sarga 4×4",
            width = 4,
            height = 4,
            cells = ByteArray(16) { i ->
                val x = i % 4; val y = i / 4
                if ((x + y) % 4 < 2) 1 else 0
            },
            defaultColor1Idx = 1,
            defaultColor2Idx = 4,
        ),
        DesktopStitchPattern(
            id = "starter_canale_6x6",
            containerId = "c_6x6",
            name = "Canalé 3×3",
            width = 6,
            height = 6,
            cells = ByteArray(36) { i -> if ((i % 6) < 3) 1 else 0 },
            defaultColor1Idx = 1,
            defaultColor2Idx = 4,
        ),
        DesktopStitchPattern(
            id = "starter_rombo_8x8",
            containerId = "c_8x8",
            name = "Rombo 8×8",
            width = 8,
            height = 8,
            cells = ByteArray(64) { i ->
                val x = i % 8; val y = i / 8
                val dist = abs(x - 3.5f) + abs(y - 3.5f)
                if (dist <= 3.1f) 1 else 0
            },
            defaultColor1Idx = 1,
            defaultColor2Idx = 4,
        ),
        DesktopStitchPattern(
            id = "starter_espiga_12x12",
            containerId = "c_12x12",
            name = "Espiga 12×12",
            width = 12,
            height = 12,
            cells = ByteArray(144) { i ->
                val x = i % 12; val y = i / 12
                val v = if (x < 6) (x + y) % 4 else ((11 - x) + y) % 4
                if (v < 2) 1 else 0
            },
            defaultColor1Idx = 1,
            defaultColor2Idx = 4,
        ),
        DesktopStitchPattern(
            id = "starter_rayas_18x18",
            containerId = "c_18x18",
            name = "Rayas Vert. 9/9",
            width = 18,
            height = 18,
            cells = ByteArray(18 * 18) { i -> if ((i % 18) < 9) 1 else 0 },
            defaultColor1Idx = 1,
            defaultColor2Idx = 4,
        ),
    )
}

/**
 * Almacén persistente de contenedores y patterns personalizados en `~/.photon-bmp/patterns.properties`.
 * Soporta ruta configurable para tests unitarios.
 */
object DesktopPatternStore {
    private val defaultFile = File(File(System.getProperty("user.home")), ".photon-bmp/patterns.properties")

    fun load(storeFile: File = defaultFile): Pair<List<DesktopPatternContainer>, List<DesktopStitchPattern>> {
        val containers = DesktopDefaultPatterns.defaultContainers().toMutableList()
        val patterns = DesktopDefaultPatterns.starterPatterns().toMutableList()
        if (!storeFile.exists()) return containers to patterns

        val props = Properties()
        runCatching { storeFile.inputStream().use { props.load(it) } }.onFailure {
            return containers to patterns
        }

        val cCount = props.getProperty("container.count", "0").toIntOrNull() ?: 0
        for (i in 0 until cCount) {
            val id = props.getProperty("container.$i.id") ?: continue
            val name = props.getProperty("container.$i.name") ?: continue
            val w = props.getProperty("container.$i.w")?.toIntOrNull() ?: continue
            val h = props.getProperty("container.$i.h")?.toIntOrNull() ?: continue
            val builtIn = props.getProperty("container.$i.builtIn", "false").toBoolean()
            if (containers.none { it.id == id }) {
                containers.add(DesktopPatternContainer(id, name, w, h, builtIn))
            }
        }

        val pCount = props.getProperty("pattern.count", "0").toIntOrNull() ?: 0
        val enc = Base64.getDecoder()
        for (i in 0 until pCount) {
            val id = props.getProperty("pattern.$i.id") ?: continue
            val cid = props.getProperty("pattern.$i.cid") ?: continue
            val name = props.getProperty("pattern.$i.name") ?: continue
            val w = props.getProperty("pattern.$i.w")?.toIntOrNull() ?: continue
            val h = props.getProperty("pattern.$i.h")?.toIntOrNull() ?: continue
            val cellsB64 = props.getProperty("pattern.$i.cells") ?: continue
            val cells = runCatching { enc.decode(cellsB64) }.getOrNull() ?: continue
            if (cells.size != w * h) continue
            val multi = props.getProperty("pattern.$i.multi", "false").toBoolean()
            val maskB64 = props.getProperty("pattern.$i.mask")
            val mask = maskB64?.takeIf { it.isNotEmpty() }?.let { runCatching { enc.decode(it) }.getOrNull() }
            val c1 = props.getProperty("pattern.$i.c1")?.toIntOrNull()
            val c2 = props.getProperty("pattern.$i.c2")?.toIntOrNull()
            val transBg = props.getProperty("pattern.$i.transBg", "false").toBoolean()
            val pat = DesktopStitchPattern(id, cid, name, w, h, cells, multi, mask, c1, c2, transBg)
            val existingIdx = patterns.indexOfFirst { it.id == id }
            if (existingIdx >= 0) patterns[existingIdx] = pat else patterns.add(pat)
        }
        return containers to patterns
    }

    fun save(
        containers: List<DesktopPatternContainer>,
        patterns: List<DesktopStitchPattern>,
        storeFile: File = defaultFile,
    ) {
        runCatching {
            storeFile.parentFile?.mkdirs()
            val props = Properties()
            val customContainers = containers.filter { !it.isBuiltIn }
            props.setProperty("container.count", customContainers.size.toString())
            customContainers.forEachIndexed { i, c ->
                props.setProperty("container.$i.id", c.id)
                props.setProperty("container.$i.name", c.name)
                props.setProperty("container.$i.w", c.width.toString())
                props.setProperty("container.$i.h", c.height.toString())
                props.setProperty("container.$i.builtIn", "false")
            }

            val b64 = Base64.getEncoder()
            val customPatterns = patterns.filter { !it.id.startsWith("starter_") }
            props.setProperty("pattern.count", customPatterns.size.toString())
            customPatterns.forEachIndexed { i, p ->
                props.setProperty("pattern.$i.id", p.id)
                props.setProperty("pattern.$i.cid", p.containerId)
                props.setProperty("pattern.$i.name", p.name)
                props.setProperty("pattern.$i.w", p.width.toString())
                props.setProperty("pattern.$i.h", p.height.toString())
                props.setProperty("pattern.$i.cells", b64.encodeToString(p.cells))
                props.setProperty("pattern.$i.multi", p.isMultiColor.toString())
                props.setProperty("pattern.$i.mask", p.transparentMask?.let { b64.encodeToString(it) }.orEmpty())
                if (p.defaultColor1Idx != null) props.setProperty("pattern.$i.c1", p.defaultColor1Idx.toString())
                if (p.defaultColor2Idx != null) props.setProperty("pattern.$i.c2", p.defaultColor2Idx.toString())
                props.setProperty("pattern.$i.transBg", p.savedTransparentBg.toString())
            }
            storeFile.outputStream().use { props.store(it, "Photon BMP Desktop Patterns") }
        }
    }
}
