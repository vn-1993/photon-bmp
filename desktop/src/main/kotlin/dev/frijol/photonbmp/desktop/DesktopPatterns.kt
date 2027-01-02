package dev.frijol.photonbmp.desktop

import java.awt.image.BufferedImage
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Base64
import java.util.Properties
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Límites seguros y umbrales para patterns en Windows Desktop (preparado para patrones gigantes como 1440×6000).
 */
object DesktopPatternLimits {
    const val MAX_WIDTH = 8192
    const val MAX_HEIGHT = 16384
    const val MAX_GRID_EDITOR_DIM = 128
    const val BINARY_STORAGE_THRESHOLD = 65_536
}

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
    fun fastContentHash(): Int {
        val sz = cells.size
        var h = width * 31 + height
        h = 31 * h + sz
        h = 31 * h + if (isMultiColor) 1 else 0
        h = 31 * h + (transparentMask?.size ?: 0)
        if (sz <= 4096) {
            h = 31 * h + cells.contentHashCode()
        } else {
            val step = max(1, sz / 512)
            var i = 0
            while (i < sz) {
                h = 31 * h + cells[i].toInt()
                i += step
            }
            h = 31 * h + cells[sz - 1].toInt()
            transparentMask?.let { m ->
                val ms = m.size
                if (ms > 0) {
                    val mStep = max(1, ms / 128)
                    var j = 0
                    while (j < ms) {
                        h = 31 * h + m[j].toInt()
                        j += mStep
                    }
                    h = 31 * h + m[ms - 1].toInt()
                }
            }
        }
        return h
    }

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
    ): BufferedImage = toPreviewBufferedImage(
        palette = palette,
        color1Idx = color1Idx,
        color2Idx = color2Idx,
        transparentBg = transparentBg,
        maxDim = max(width, height).coerceAtLeast(1),
    )

    fun toPreviewBufferedImage(
        palette: ByteArray,
        color1Idx: Int,
        color2Idx: Int,
        transparentBg: Boolean = false,
        maxDim: Int = 256,
    ): BufferedImage {
        val safeW = width.coerceAtLeast(1)
        val safeH = height.coerceAtLeast(1)
        val limit = maxDim.coerceAtLeast(1)
        val outW: Int
        val outH: Int
        if (safeW <= limit && safeH <= limit) {
            outW = safeW
            outH = safeH
        } else if (safeW >= safeH) {
            outW = limit
            outH = ((safeH.toDouble() * limit) / safeW).roundToInt().coerceIn(1, limit)
        } else {
            outH = limit
            outW = ((safeW.toDouble() * limit) / safeH).roundToInt().coerceIn(1, limit)
        }
        val pixels = IntArray(outW * outH)
        for (y in 0 until outH) {
            val sy = ((y.toLong() * safeH) / outH).toInt().coerceIn(0, safeH - 1)
            val row = y * outW
            for (x in 0 until outW) {
                val sx = ((x.toLong() * safeW) / outW).toInt().coerceIn(0, safeW - 1)
                val ci = sampleColorIndex(sx, sy, color1Idx, color2Idx, transparentBg)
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
        return BufferedImage(outW, outH, BufferedImage.TYPE_INT_ARGB).apply {
            setRGB(0, 0, outW, outH, pixels, 0, outW)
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
        r = 31 * r + fastContentHash()
        r = 31 * r + isMultiColor.hashCode()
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

    private fun binDirFor(storeFile: File): File = File(storeFile.parentFile ?: File("."), "patterns_bin")

    private fun sanitizeFileToken(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(96).ifBlank { "pat" }

    private fun readGzipSafe(binDir: File, fileName: String): ByteArray? {
        if (fileName.isBlank()) return null
        val rootCanon = runCatching { binDir.canonicalPath }.getOrNull() ?: return null
        val target = File(binDir, fileName)
        val targetCanon = runCatching { target.canonicalPath }.getOrNull() ?: return null
        if (!targetCanon.startsWith(rootCanon + File.separator) || !target.exists()) return null
        return runCatching {
            GZIPInputStream(FileInputStream(target)).use { it.readBytes() }
        }.getOrNull()
    }

    private fun writeGzipAtomic(binDir: File, fileName: String, bytes: ByteArray): Boolean {
        return runCatching {
            binDir.mkdirs()
            val target = File(binDir, fileName)
            val tmp = File(binDir, "$fileName.tmp")
            GZIPOutputStream(FileOutputStream(tmp)).use { it.write(bytes) }
            if (target.exists()) target.delete()
            tmp.renameTo(target)
        }.getOrDefault(false)
    }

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
            val w = (props.getProperty("container.$i.w")?.toIntOrNull() ?: continue).coerceIn(1, DesktopPatternLimits.MAX_WIDTH)
            val h = (props.getProperty("container.$i.h")?.toIntOrNull() ?: continue).coerceIn(1, DesktopPatternLimits.MAX_HEIGHT)
            val builtIn = props.getProperty("container.$i.builtIn", "false").toBoolean()
            if (containers.none { it.id == id }) {
                containers.add(DesktopPatternContainer(id, name, w, h, builtIn))
            }
        }

        val binDir = binDirFor(storeFile)
        val pCount = props.getProperty("pattern.count", "0").toIntOrNull() ?: 0
        val enc = Base64.getDecoder()
        for (i in 0 until pCount) {
            val id = props.getProperty("pattern.$i.id") ?: continue
            val cid = props.getProperty("pattern.$i.cid") ?: continue
            val name = props.getProperty("pattern.$i.name") ?: continue
            val w = props.getProperty("pattern.$i.w")?.toIntOrNull() ?: continue
            val h = props.getProperty("pattern.$i.h")?.toIntOrNull() ?: continue
            if (w !in 1..DesktopPatternLimits.MAX_WIDTH || h !in 1..DesktopPatternLimits.MAX_HEIGHT) continue
            val cellsFile = props.getProperty("pattern.$i.cellsFile").orEmpty()
            val cells = (if (cellsFile.isNotEmpty()) readGzipSafe(binDir, cellsFile) else null)
                ?: props.getProperty("pattern.$i.cells")?.takeIf { it.isNotEmpty() }?.let { runCatching { enc.decode(it) }.getOrNull() }
                ?: continue
            if (cells.size != w * h) continue
            val multi = props.getProperty("pattern.$i.multi", "false").toBoolean()
            val maskFile = props.getProperty("pattern.$i.maskFile").orEmpty()
            val mask = (if (maskFile.isNotEmpty()) readGzipSafe(binDir, maskFile) else null)
                ?: props.getProperty("pattern.$i.mask")?.takeIf { it.isNotEmpty() }?.let { runCatching { enc.decode(it) }.getOrNull() }
            val c1 = props.getProperty("pattern.$i.c1")?.toIntOrNull()
            val c2 = props.getProperty("pattern.$i.c2")?.toIntOrNull()
            val transBg = props.getProperty("pattern.$i.transBg", "false").toBoolean()
            val pat = DesktopStitchPattern(id, cid, name, w, h, cells, multi, mask?.takeIf { it.size == w * h }, c1, c2, transBg)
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
            val binDir = binDirFor(storeFile)
            val usedBinFiles = HashSet<String>()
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
                val safeToken = sanitizeFileToken(p.id)
                val useBinary = p.cells.size > DesktopPatternLimits.BINARY_STORAGE_THRESHOLD
                props.setProperty("pattern.$i.id", p.id)
                props.setProperty("pattern.$i.cid", p.containerId)
                props.setProperty("pattern.$i.name", p.name)
                props.setProperty("pattern.$i.w", p.width.toString())
                props.setProperty("pattern.$i.h", p.height.toString())
                if (useBinary) {
                    val cellsName = "$safeToken.cells.gz"
                    if (writeGzipAtomic(binDir, cellsName, p.cells)) {
                        props.setProperty("pattern.$i.cellsFile", cellsName)
                        usedBinFiles.add(cellsName)
                    } else {
                        props.setProperty("pattern.$i.cells", b64.encodeToString(p.cells))
                    }
                } else {
                    props.setProperty("pattern.$i.cells", b64.encodeToString(p.cells))
                }
                props.setProperty("pattern.$i.multi", p.isMultiColor.toString())
                val mask = p.transparentMask
                if (mask != null) {
                    if (useBinary) {
                        val maskName = "$safeToken.mask.gz"
                        if (writeGzipAtomic(binDir, maskName, mask)) {
                            props.setProperty("pattern.$i.maskFile", maskName)
                            usedBinFiles.add(maskName)
                        } else {
                            props.setProperty("pattern.$i.mask", b64.encodeToString(mask))
                        }
                    } else {
                        props.setProperty("pattern.$i.mask", b64.encodeToString(mask))
                    }
                } else {
                    props.setProperty("pattern.$i.mask", "")
                }
                if (p.defaultColor1Idx != null) props.setProperty("pattern.$i.c1", p.defaultColor1Idx.toString())
                if (p.defaultColor2Idx != null) props.setProperty("pattern.$i.c2", p.defaultColor2Idx.toString())
                props.setProperty("pattern.$i.transBg", p.savedTransparentBg.toString())
            }
            storeFile.outputStream().use { props.store(it, "Photon BMP Desktop Patterns") }

            if (binDir.exists() && binDir.isDirectory) {
                binDir.listFiles()?.forEach { f ->
                    if (f.isFile && f.name.endsWith(".gz") && f.name !in usedBinFiles) {
                        f.delete()
                    }
                }
            }
        }
    }
}

