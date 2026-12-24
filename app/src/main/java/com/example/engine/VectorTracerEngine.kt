package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Presets de vectorización inspirados directamente en CorelDRAW PowerTRACE
 * («Vectorización por contorno»): Logotipo, Logotipo detallado, Clipart,
 * Dibujo lineal e Imagen de alta calidad.
 */
enum class TracePreset(
    val label: String,
    val subtitle: String,
    val maxColors: Int,
    val detail: Int,
    val smoothing: Int,
    val cornerSmoothness: Int,
    val removeBackground: Boolean,
    val enhance: Boolean,
) {
    LOGO(
        label = "Logotipo",
        subtitle = "Pocos colores, bordes muy limpios",
        maxColors = 4,
        detail = 60,
        smoothing = 58,
        cornerSmoothness = 18,
        removeBackground = true,
        enhance = true,
    ),
    DETAILED_LOGO(
        label = "Logo detallado",
        subtitle = "Conserva texto fino y detalles",
        maxColors = 8,
        detail = 82,
        smoothing = 38,
        cornerSmoothness = 14,
        removeBackground = true,
        enhance = true,
    ),
    CLIPART(
        label = "Clipart",
        subtitle = "Ilustraciones y dibujos a color",
        maxColors = 6,
        detail = 72,
        smoothing = 48,
        cornerSmoothness = 28,
        removeBackground = true,
        enhance = true,
    ),
    LINE_ART(
        label = "Dibujo lineal",
        subtitle = "Alto contraste (2 colores)",
        maxColors = 2,
        detail = 78,
        smoothing = 44,
        cornerSmoothness = 18,
        removeBackground = true,
        enhance = true,
    ),
    HIGH_QUALITY(
        label = "Alta calidad",
        subtitle = "Máxima fidelidad y colores",
        maxColors = 12,
        detail = 92,
        smoothing = 22,
        cornerSmoothness = 12,
        removeBackground = false,
        enhance = false,
    ),
}

enum class TracePreviewMode(val label: String) {
    RESULT("Resultado"),
    SPLIT("Antes / Después"),
    WIREFRAME("Líneas (Nodos)"),
    ORIGINAL("Original"),
}

data class TraceParams(
    val preset: TracePreset = TracePreset.LOGO,
    val maxColors: Int = preset.maxColors,
    val detail: Int = preset.detail,                     // 0..100 (más = conserva formas pequeñas y precisión)
    val smoothing: Int = preset.smoothing,               // 0..100 (más = elimina escalones y suaviza curvas Bézier)
    val cornerSmoothness: Int = preset.cornerSmoothness, // 0..100 (0 = esquinas vivas, 100 = esquinas redondeadas)
    val removeBackground: Boolean = preset.removeBackground,
    val enhance: Boolean = preset.enhance,
    val groupByColor: Boolean = true,
)

/**
 * Una capa vectorial trazada para un grupo/color Photon específico.
 */
data class TracedColorLayer(
    val slotId: Int,
    val photonColorIdx: Int,
    val subpaths: List<VectorSubpath>,
    val nodeCount: Int,
    val areaPixels: Int,
)

data class VectorTraceResult(
    val sourceWidth: Int,
    val sourceHeight: Int,
    val layers: List<TracedColorLayer>,
    val totalCurves: Int,
    val totalNodes: Int,
    val elapsedMs: Long,
)

/**
 * Motor de vectorización estilo CorelDRAW PowerTRACE en Kotlin puro:
 * 1. Cuantización/reducción de colores a paleta Photon (TOP2 / EVO) con detección automática de fondo.
 * 2. Eliminación de motas / detalle mínimo gobernado por [TraceParams.detail].
 * 3. Trazado topológico exacto de aristas de píxel (boundary crack-code) que conserva huecos
 *    internos y regiones anidadas sin grietas entre colores adyacentes (regla Even-Odd).
 * 4. Simplificación Ramer-Douglas-Peucker cerrada para eliminar el efecto escalera («dientes de sierra»).
 * 5. Detección de esquinas vivas según [TraceParams.cornerSmoothness] + suavizado iterativo
 *    que mantiene las esquinas fijas.
 * 6. Ajuste de curvas Bézier cúbicas C1 continuas (Catmull-Rom / Hobby con control de tensión)
 *    + exportación SVG real compatible con CorelDRAW / Inkscape / Illustrator.
 */
object VectorTracerEngine {

    /** Resolución máxima interna de trazado para respuesta rápida con curvas nítidas en logos/patterns. */
    private const val MAX_TRACE_DIM = 960

    private const val DIR_E = 0
    private const val DIR_S = 1
    private const val DIR_W = 2
    private const val DIR_N = 3

    /**
     * Detecta qué slot (0..slots.lastIndex) corresponde al fondo observando el perímetro
     * de la imagen (igual que «Eliminar color de fondo automáticamente» en CorelDRAW).
     */
    fun detectBackgroundSlotId(
        slotMap: ByteArray,
        width: Int,
        height: Int,
        slotCount: Int,
    ): Int? {
        if (width <= 0 || height <= 0 || slotCount <= 1 || slotMap.size != width * height) return null
        val borderCounts = IntArray(slotCount)
        var totalBorder = 0
        for (x in 0 until width) {
            val top = slotMap[x].toInt() and 0xFF
            if (top < slotCount) {
                borderCounts[top]++
                totalBorder++
            }
            if (height > 1) {
                val bot = slotMap[(height - 1) * width + x].toInt() and 0xFF
                if (bot < slotCount) {
                    borderCounts[bot]++
                    totalBorder++
                }
            }
        }
        for (y in 1 until height - 1) {
            val left = slotMap[y * width].toInt() and 0xFF
            if (left < slotCount) {
                borderCounts[left]++
                totalBorder++
            }
            if (width > 1) {
                val right = slotMap[y * width + (width - 1)].toInt() and 0xFF
                if (right < slotCount) {
                    borderCounts[right]++
                    totalBorder++
                }
            }
        }
        if (totalBorder == 0) return null
        var bestSlot = -1
        var bestCount = 0
        for (s in 0 until slotCount) {
            if (borderCounts[s] > bestCount) {
                bestCount = borderCounts[s]
                bestSlot = s
            }
        }
        return if (bestSlot >= 0 && bestCount.toFloat() / totalBorder >= 0.30f) bestSlot else null
    }

    /**
     * Prepara un [PreparedOverlayImport] desde un buffer indexado Photon existente
     * (por ejemplo el lienzo base actual o un [ImageOverlayObj]) para abrirlo en PowerTRACE.
     */
    fun prepareFromIndexedBuffer(
        indices: ByteArray,
        width: Int,
        height: Int,
        palette: ByteArray,
        sourceName: String,
        transparentMask: ByteArray? = null,
    ): PreparedOverlayImport {
        val len = width * height
        val counts = IntArray(256)
        var transparentCount = 0
        for (i in 0 until len) {
            if (transparentMask != null && i < transparentMask.size && transparentMask[i].toInt() != 0) {
                transparentCount++
            } else {
                counts[indices[i].toInt() and 0xFF]++
            }
        }
        val usedIndices = (0 until 256)
            .filter { counts[it] > 0 }
            .sortedByDescending { counts[it] }
            .take(16)

        val idxToSlot = IntArray(256) { 0 }
        val total = max(1, len).toFloat()
        val slots = ArrayList<OverlayColorSlot>(usedIndices.size + 1)
        usedIndices.forEachIndexed { slotId, ci ->
            idxToSlot[ci] = slotId
            val o = ci * 3
            val r = if (o + 2 < palette.size) palette[o].toInt() and 0xFF else PhotonPalette.colorForIndex(ci).r
            val g = if (o + 2 < palette.size) palette[o + 1].toInt() and 0xFF else PhotonPalette.colorForIndex(ci).g
            val b = if (o + 2 < palette.size) palette[o + 2].toInt() and 0xFF else PhotonPalette.colorForIndex(ci).b
            slots.add(
                OverlayColorSlot(
                    slotId = slotId,
                    sourceArgb = (0xFF shl 24) or (r shl 16) or (g shl 8) or b,
                    mappedPhotonIdx = ci,
                    transparent = false,
                    pixelPercent = (counts[ci] / total) * 100f,
                )
            )
        }
        val transSlotId = if (transparentCount > 0) {
            val id = slots.size
            slots.add(
                OverlayColorSlot(
                    slotId = id,
                    sourceArgb = 0x00000000,
                    mappedPhotonIdx = 5,
                    transparent = true,
                    pixelPercent = (transparentCount / total) * 100f,
                )
            )
            id
        } else {
            -1
        }
        val slotMap = ByteArray(len) { i ->
            if (transSlotId >= 0 && transparentMask != null && transparentMask[i].toInt() != 0) {
                transSlotId.toByte()
            } else {
                idxToSlot[indices[i].toInt() and 0xFF].toByte()
            }
        }
        return PreparedOverlayImport(
            sourceName = sourceName,
            isNative8BitBmp = true,
            rawPixelsArgb = null,
            rawWidth = width,
            rawHeight = height,
            enhanceEnabled = false,
            maxColors = max(2, slots.size),
            slotMap = slotMap,
            slots = slots,
            targetWidth = width,
            targetHeight = height,
        )
    }

    /**
     * Ejecuta la vectorización estilo CorelDRAW sobre el [draft] cuantizado usando [params].
     * Devuelve capas vectoriales con curvas Bézier cúbicas en coordenadas [0..draft.targetWidth] × [0..draft.targetHeight]
     * (o en [0..draft.rawWidth] × [0..draft.rawHeight] si [useTargetSize] es false).
     */
    fun trace(
        draft: PreparedOverlayImport,
        params: TraceParams,
        useTargetSize: Boolean = false,
    ): VectorTraceResult {
        val t0 = System.nanoTime()
        val srcW = draft.rawWidth
        val srcH = draft.rawHeight
        val outW = if (useTargetSize) max(1, draft.targetWidth) else max(1, srcW)
        val outH = if (useTargetSize) max(1, draft.targetHeight) else max(1, srcH)

        if (srcW <= 0 || srcH <= 0 || draft.slots.isEmpty()) {
            return VectorTraceResult(outW, outH, emptyList(), 0, 0, 0L)
        }

        // 1. Redimensionar a rejilla de trabajo óptima (<= MAX_TRACE_DIM) si es muy grande
        val scaleDown = min(1f, MAX_TRACE_DIM.toFloat() / max(srcW, srcH).toFloat())
        val tw = max(1, (srcW * scaleDown).roundToInt())
        val th = max(1, (srcH * scaleDown).roundToInt())
        val workSlotMap = if (tw != srcW || th != srcH) {
            ImageImportProcessor.resampleIndicesNearest(draft.slotMap, srcW, srcH, tw, th)
        } else {
            draft.slotMap.copyOf()
        }

        val slotCount = draft.slots.size
        // 2. Eliminar motas pequeñas según parámetro «Detalle» (0..100)
        val minAreaPx = minComponentAreaForDetail(params.detail, tw, th)
        val cleanedMap = if (minAreaPx > 1) {
            absorbSmallComponents(workSlotMap, tw, th, slotCount, minAreaPx)
        } else {
            workSlotMap
        }

        // 3. Agrupar píxeles por color Photon efectivo (los transparentes se omiten -> -1)
        val slotEffectiveColor = IntArray(slotCount) { s ->
            val slot = draft.slots[s]
            if (slot.transparent) -1 else slot.mappedPhotonIdx
        }
        val colorLabels = IntArray(tw * th) { i ->
            val s = (cleanedMap[i].toInt() and 0xFF).coerceIn(0, slotCount - 1)
            slotEffectiveColor[s]
        }

        // Contar área por color Photon y mantener orden de mayor a menor área (capas de fondo primero)
        val areaByColor = LinkedHashMap<Int, Int>()
        val firstSlotForColor = HashMap<Int, Int>()
        for (slot in draft.slots) {
            if (!slot.transparent && !firstSlotForColor.containsKey(slot.mappedPhotonIdx)) {
                firstSlotForColor[slot.mappedPhotonIdx] = slot.slotId
            }
        }
        for (c in colorLabels) {
            if (c >= 0) {
                areaByColor[c] = (areaByColor[c] ?: 0) + 1
            }
        }
        val sortedColors = areaByColor.entries.sortedByDescending { it.value }

        val scaleX = outW.toFloat() / tw.toFloat()
        val scaleY = outH.toFloat() / th.toFloat()

        // Parámetros geométricos derivados de los sliders de CorelDRAW
        val detailFrac = params.detail.coerceIn(0, 100) / 100f
        val smoothFrac = params.smoothing.coerceIn(0, 100) / 100f
        val cornerFrac = params.cornerSmoothness.coerceIn(0, 100) / 100f

        // Tolerancia RDP (en píxeles de rejilla tw x th): elimina escalones de píxel
        val rdpEpsilon = 0.35f + (1f - detailFrac) * 2.15f + smoothFrac * 1.15f
        // Umbral de ángulo de giro (en grados) para detectar esquina viva
        val cornerThresholdDeg = 28f + cornerFrac * 102f
        // Pasadas de suavizado iterativo (preservando esquinas)
        val smoothPasses = (smoothFrac * 5.0f).roundToInt().coerceIn(0, 5)
        // Tensión de los manejadores Bézier cúbicos
        val bezierTension = 0.16f + smoothFrac * 0.20f

        val layers = ArrayList<TracedColorLayer>(sortedColors.size)
        var totalCurves = 0
        var totalNodes = 0

        for ((colorIdx, areaPx) in sortedColors) {
            val rawLoops = extractBoundaryLoops(colorLabels, tw, th, colorIdx)
            if (rawLoops.isEmpty()) continue

            val subpaths = ArrayList<VectorSubpath>(rawLoops.size)
            var layerNodes = 0

            for (loop in rawLoops) {
                if (loop.size < 3) continue
                // Descartar micro-contornos ruido cuando detalle < 95
                if (loop.size < 4 && abs(signedArea(loop)) < max(1f, minAreaPx * 0.5f)) continue

                val simplified = simplifyClosedPolygonRDP(loop, rdpEpsilon)
                if (simplified.size < 3) continue

                val corners = detectCorners(simplified, cornerThresholdDeg)
                val smoothed = if (smoothPasses > 0) {
                    smoothClosedPolygonPreservingCorners(simplified, corners, smoothPasses)
                } else {
                    simplified
                }
                val subpath = fitCubicBezierSubpath(
                    pts = smoothed,
                    isCorner = corners,
                    tension = bezierTension,
                    useCurves = params.smoothing > 2,
                    scaleX = scaleX,
                    scaleY = scaleY,
                )
                if (subpath.segments.isNotEmpty()) {
                    subpaths.add(subpath)
                    layerNodes += subpath.segments.size
                    totalCurves += subpath.segments.size
                }
            }

            if (subpaths.isNotEmpty()) {
                totalNodes += layerNodes
                layers.add(
                    TracedColorLayer(
                        slotId = firstSlotForColor[colorIdx] ?: 0,
                        photonColorIdx = colorIdx,
                        subpaths = subpaths,
                        nodeCount = layerNodes,
                        areaPixels = areaPx,
                    )
                )
            }
        }

        val elapsedMs = ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)
        return VectorTraceResult(
            sourceWidth = outW,
            sourceHeight = outH,
            layers = layers,
            totalCurves = totalCurves,
            totalNodes = totalNodes,
            elapsedMs = elapsedMs,
        )
    }

    /**
     * Convierte un [VectorTraceResult] en objetos [VectorPathObj] listos para el lienzo.
     * Coloca las capas en ([originX], [originY]) con tamaño ([boxW] × [boxH]).
     */
    fun toVectorPathObjects(
        result: VectorTraceResult,
        startId: Int,
        originX: Float,
        originY: Float,
        boxW: Float,
        boxH: Float,
        baseName: String = "Vector",
    ): List<VectorPathObj> {
        var nextId = startId
        val out = ArrayList<VectorPathObj>(result.layers.size)
        for (layer in result.layers) {
            val c = PhotonPalette.colorForIndex(layer.photonColorIdx)
            out.add(
                VectorPathObj(
                    id = nextId++,
                    name = "$baseName · ${c.name}",
                    colorIdx = layer.photonColorIdx,
                    strokeWidth = 2,
                    filled = true,
                    subpaths = layer.subpaths,
                    x = originX,
                    y = originY,
                    w = max(1f, boxW),
                    h = max(1f, boxH),
                    rot = 0f,
                    origW = max(1f, result.sourceWidth.toFloat()),
                    origH = max(1f, result.sourceHeight.toFloat()),
                )
            )
        }
        return out
    }

    /**
     * Rasteriza el resultado vectorizado a un buffer de índices Photon 8-bit exacto
     * (ZERO anti-aliasing!) al tamaño deseado [targetW] × [targetH].
     */
    fun rasterizeTraceToIndexBuffer(
        result: VectorTraceResult,
        targetW: Int,
        targetH: Int,
        backgroundIdx: Int = 5, // Blanco por defecto si se quitó el fondo
    ): ByteArray {
        val base = ByteArray(targetW * targetH) { backgroundIdx.toByte() }
        val objs = toVectorPathObjects(
            result = result,
            startId = 1,
            originX = 0f,
            originY = 0f,
            boxW = targetW.toFloat(),
            boxH = targetH.toFloat(),
        )
        return HardRasterizer.rasterizeAllToIndexBuffer(
            baseIdx = base,
            width = targetW,
            height = targetH,
            objects = objs,
        )
    }

    /**
     * Renderiza la vista previa de alta calidad del resultado vectorizado en los 4 modos
     * clásicos de CorelDRAW PowerTRACE: Resultado, Antes/Después dividido, Líneas (Wireframe) y Original.
     */
    fun renderPreviewBitmap(
        result: VectorTraceResult,
        originalBitmap: Bitmap,
        palette: ByteArray,
        mode: TracePreviewMode,
        maxPreviewDim: Int = 960,
    ): Bitmap {
        val srcW = max(1, result.sourceWidth)
        val srcH = max(1, result.sourceHeight)
        val scale = min(1f, maxPreviewDim.toFloat() / max(srcW, srcH).toFloat())
        val pw = max(2, (srcW * scale).roundToInt())
        val ph = max(2, (srcH * scale).roundToInt())

        if (mode == TracePreviewMode.ORIGINAL) {
            return if (originalBitmap.width == pw && originalBitmap.height == ph) {
                originalBitmap.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                Bitmap.createScaledBitmap(originalBitmap, pw, ph, false)
            }
        }

        val out = Bitmap.createBitmap(pw, ph, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val sx = pw.toFloat() / srcW.toFloat()
        val sy = ph.toFloat() / srcH.toFloat()

        when (mode) {
            TracePreviewMode.RESULT -> {
                drawTracedLayersOnCanvas(canvas, result, palette, sx, sy, wireframe = false)
            }

            TracePreviewMode.WIREFRAME -> {
                canvas.drawColor(Color.rgb(20, 24, 34))
                drawTracedLayersOnCanvas(canvas, result, palette, sx, sy, wireframe = true)
            }

            TracePreviewMode.SPLIT -> {
                val midX = pw / 2f
                // Mitad izquierda: Original rasterizado (sin suavizado para mostrar los píxeles reales)
                canvas.save()
                canvas.clipRect(0f, 0f, midX, ph.toFloat())
                val srcRect = android.graphics.Rect(0, 0, originalBitmap.width, originalBitmap.height)
                val dstRect = android.graphics.Rect(0, 0, pw, ph)
                val bmpPaint = Paint().apply {
                    isFilterBitmap = false
                    isAntiAlias = false
                }
                canvas.drawBitmap(originalBitmap, srcRect, dstRect, bmpPaint)
                canvas.restore()

                // Mitad derecha: Resultado vectorizado suave
                canvas.save()
                canvas.clipRect(midX, 0f, pw.toFloat(), ph.toFloat())
                drawTracedLayersOnCanvas(canvas, result, palette, sx, sy, wireframe = false)
                canvas.restore()

                // Línea divisoria cian estilo PowerTRACE
                val divPaint = Paint().apply {
                    color = Color.rgb(0, 212, 255)
                    strokeWidth = max(2f, pw * 0.004f)
                    isAntiAlias = true
                }
                canvas.drawLine(midX, 0f, midX, ph.toFloat(), divPaint)
            }

            TracePreviewMode.ORIGINAL -> Unit
        }
        return out
    }

    private fun drawTracedLayersOnCanvas(
        canvas: Canvas,
        result: VectorTraceResult,
        palette: ByteArray,
        sx: Float,
        sy: Float,
        wireframe: Boolean,
    ) {
        val paint = Paint().apply {
            isAntiAlias = true
            style = if (wireframe) Paint.Style.STROKE else Paint.Style.FILL
            strokeWidth = if (wireframe) max(1.4f, min(sx, sy) * 1.2f) else 0f
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
        val nodePaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.FILL
            color = Color.rgb(0, 229, 255)
        }
        val nodeRadius = max(1.8f, min(canvas.width, canvas.height) * 0.0035f)

        for (layer in result.layers) {
            val ci = layer.photonColorIdx and 0xFF
            val pOff = ci * 3
            val r = if (pOff + 2 < palette.size) palette[pOff].toInt() and 0xFF else PhotonPalette.colorForIndex(ci).r
            val g = if (pOff + 2 < palette.size) palette[pOff + 1].toInt() and 0xFF else PhotonPalette.colorForIndex(ci).g
            val b = if (pOff + 2 < palette.size) palette[pOff + 2].toInt() and 0xFF else PhotonPalette.colorForIndex(ci).b
            paint.color = if (wireframe && r < 40 && g < 40 && b < 40) {
                // Hacer visibles contornos negros sobre fondo oscuro de wireframe
                Color.rgb(220, 230, 245)
            } else {
                Color.rgb(r, g, b)
            }

            val path = Path().apply {
                fillType = Path.FillType.EVEN_ODD
                for (sp in layer.subpaths) {
                    if (sp.segments.isEmpty()) continue
                    moveTo(sp.startX * sx, sp.startY * sy)
                    for (seg in sp.segments) {
                        if (seg.isCubic) {
                            cubicTo(
                                seg.c1x * sx, seg.c1y * sy,
                                seg.c2x * sx, seg.c2y * sy,
                                seg.x * sx, seg.y * sy,
                            )
                        } else {
                            lineTo(seg.x * sx, seg.y * sy)
                        }
                    }
                    if (sp.closed) close()
                }
            }
            canvas.drawPath(path, paint)

            if (wireframe && result.totalNodes <= 3500) {
                for (sp in layer.subpaths) {
                    for (seg in sp.segments) {
                        canvas.drawCircle(seg.x * sx, seg.y * sy, nodeRadius, nodePaint)
                    }
                }
            }
        }
    }

    /**
     * Genera un archivo SVG 1.1 limpio con curvas Bézier cúbicas y `fill-rule="evenodd"`,
     * listo para abrir directamente en CorelDRAW, Inkscape o Adobe Illustrator.
     */
    fun exportToSvg(
        result: VectorTraceResult,
        palette: ByteArray,
    ): String {
        val sb = StringBuilder(result.totalCurves * 48 + 256)
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        sb.append(
            String.format(
                Locale.US,
                "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"%d\" height=\"%d\" viewBox=\"0 0 %d %d\">\n",
                result.sourceWidth,
                result.sourceHeight,
                result.sourceWidth,
                result.sourceHeight,
            )
        )
        for (layer in result.layers) {
            val ci = layer.photonColorIdx and 0xFF
            val pOff = ci * 3
            val r = if (pOff + 2 < palette.size) palette[pOff].toInt() and 0xFF else PhotonPalette.colorForIndex(ci).r
            val g = if (pOff + 2 < palette.size) palette[pOff + 1].toInt() and 0xFF else PhotonPalette.colorForIndex(ci).g
            val b = if (pOff + 2 < palette.size) palette[pOff + 2].toInt() and 0xFF else PhotonPalette.colorForIndex(ci).b
            val hex = String.format(Locale.US, "#%02X%02X%02X", r, g, b)
            sb.append("  <g id=\"photon_idx_").append(ci).append("\">\n")
            sb.append("    <path fill=\"").append(hex).append("\" fill-rule=\"evenodd\" d=\"")
            for (sp in layer.subpaths) {
                if (sp.segments.isEmpty()) continue
                sb.append("M").append(fmt(sp.startX)).append(' ').append(fmt(sp.startY))
                for (seg in sp.segments) {
                    if (seg.isCubic) {
                        sb.append(" C")
                            .append(fmt(seg.c1x)).append(' ').append(fmt(seg.c1y)).append(' ')
                            .append(fmt(seg.c2x)).append(' ').append(fmt(seg.c2y)).append(' ')
                            .append(fmt(seg.x)).append(' ').append(fmt(seg.y))
                    } else {
                        sb.append(" L").append(fmt(seg.x)).append(' ').append(fmt(seg.y))
                    }
                }
                if (sp.closed) sb.append(" Z ")
            }
            sb.append("\"/>\n  </g>\n")
        }
        sb.append("</svg>\n")
        return sb.toString()
    }

    private fun fmt(v: Float): String {
        val rounded = (v * 100f).roundToInt() / 100f
        return if (rounded == rounded.toInt().toFloat()) {
            rounded.toInt().toString()
        } else {
            String.format(Locale.US, "%.2f", rounded)
        }
    }

    // =========================================================================
    // ALGORITMO INTERNO DE TRAZADO TOPOLÓGICO + SIMPLIFICACIÓN + BÉZIER CÚBICAS
    // =========================================================================

    private fun minComponentAreaForDetail(detail: Int, w: Int, h: Int): Int {
        val d = detail.coerceIn(0, 100)
        if (d >= 98) return 1
        val norm = 1f - (d / 100f)
        val scaleFactor = max(1f, (w * h) / (256f * 256f))
        return max(1, (norm * norm * 64f * min(4f, scaleFactor)).roundToInt())
    }

    /**
     * Absorbe componentes conexos (4-conn) más pequeños que [minArea] en el slot dominante
     * de su frontera exterior (elimina ruido y detalles microscópicos según «Detalle»).
     */
    private fun absorbSmallComponents(
        src: ByteArray,
        w: Int,
        h: Int,
        slotCount: Int,
        minArea: Int,
    ): ByteArray {
        val n = w * h
        val out = src.copyOf()
        val labels = IntArray(n)
        val stack = IntArray(n)
        val comp = ArrayList<Int>(minArea + 2)
        val hist = IntArray(max(1, slotCount))
        var nextLabel = 0

        for (i in 0 until n) {
            if (labels[i] != 0) continue
            nextLabel++
            val lbl = nextLabel
            val v = src[i].toInt() and 0xFF
            comp.clear()
            var store = true
            var sp = 0
            stack[sp++] = i
            labels[i] = lbl
            while (sp > 0) {
                val p = stack[--sp]
                if (store) {
                    if (comp.size < minArea) {
                        comp.add(p)
                    } else {
                        store = false
                    }
                }
                val px = p % w
                val py = p / w
                if (px > 0) {
                    val q = p - 1
                    if (labels[q] == 0 && (src[q].toInt() and 0xFF) == v) {
                        labels[q] = lbl
                        stack[sp++] = q
                    }
                }
                if (px < w - 1) {
                    val q = p + 1
                    if (labels[q] == 0 && (src[q].toInt() and 0xFF) == v) {
                        labels[q] = lbl
                        stack[sp++] = q
                    }
                }
                if (py > 0) {
                    val q = p - w
                    if (labels[q] == 0 && (src[q].toInt() and 0xFF) == v) {
                        labels[q] = lbl
                        stack[sp++] = q
                    }
                }
                if (py < h - 1) {
                    val q = p + w
                    if (labels[q] == 0 && (src[q].toInt() and 0xFF) == v) {
                        labels[q] = lbl
                        stack[sp++] = q
                    }
                }
            }
            if (!store || comp.size >= minArea) continue

            hist.fill(0)
            for (p in comp) {
                val px = p % w
                val py = p / w
                if (px > 0 && labels[p - 1] != lbl) {
                    val nv = src[p - 1].toInt() and 0xFF
                    if (nv < hist.size) hist[nv]++
                }
                if (px < w - 1 && labels[p + 1] != lbl) {
                    val nv = src[p + 1].toInt() and 0xFF
                    if (nv < hist.size) hist[nv]++
                }
                if (py > 0 && labels[p - w] != lbl) {
                    val nv = src[p - w].toInt() and 0xFF
                    if (nv < hist.size) hist[nv]++
                }
                if (py < h - 1 && labels[p + w] != lbl) {
                    val nv = src[p + w].toInt() and 0xFF
                    if (nv < hist.size) hist[nv]++
                }
            }
            var best = -1
            var bestCnt = 0
            for (s in hist.indices) {
                if (hist[s] > bestCnt) {
                    bestCnt = hist[s]
                    best = s
                }
            }
            if (best >= 0 && best != v) {
                for (p in comp) out[p] = best.toByte()
            }
        }
        return out
    }

    /**
     * Extrae todos los bucles cerrados exactos (contornos exteriores + huecos internos)
     * de los píxeles cuyo color sea [targetColor], usando trazado de aristas dirigidas
     * en la rejilla de esquinas `(w+1) × (h+1)` en O(W×H).
     */
    internal fun extractBoundaryLoops(
        labels: IntArray,
        w: Int,
        h: Int,
        targetColor: Int,
    ): List<List<Vec2>> {
        val vw = w + 1
        val vh = h + 1
        // Bitmask de aristas salientes por vértice (bits 0..3: E, S, W, N)
        val outMask = ByteArray(vw * vh)
        var edgeCount = 0

        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                if (labels[row + x] != targetColor) continue
                // Arista superior: (x, y) -> (x+1, y) [E]
                if (y == 0 || labels[row - w + x] != targetColor) {
                    val vi = y * vw + x
                    outMask[vi] = (outMask[vi].toInt() or (1 shl DIR_E)).toByte()
                    edgeCount++
                }
                // Arista derecha: (x+1, y) -> (x+1, y+1) [S]
                if (x == w - 1 || labels[row + x + 1] != targetColor) {
                    val vi = y * vw + (x + 1)
                    outMask[vi] = (outMask[vi].toInt() or (1 shl DIR_S)).toByte()
                    edgeCount++
                }
                // Arista inferior: (x+1, y+1) -> (x, y+1) [W]
                if (y == h - 1 || labels[row + w + x] != targetColor) {
                    val vi = (y + 1) * vw + (x + 1)
                    outMask[vi] = (outMask[vi].toInt() or (1 shl DIR_W)).toByte()
                    edgeCount++
                }
                // Arista izquierda: (x, y+1) -> (x, y) [N]
                if (x == 0 || labels[row + x - 1] != targetColor) {
                    val vi = (y + 1) * vw + x
                    outMask[vi] = (outMask[vi].toInt() or (1 shl DIR_N)).toByte()
                    edgeCount++
                }
            }
        }
        if (edgeCount == 0) return emptyList()

        val dx = intArrayOf(1, 0, -1, 0)
        val dy = intArrayOf(0, 1, 0, -1)
        val loops = ArrayList<List<Vec2>>()

        for (startVi in outMask.indices) {
            while (outMask[startVi].toInt() != 0) {
                val mask0 = outMask[startVi].toInt()
                var dir = 0
                while (dir < 4 && (mask0 and (1 shl dir)) == 0) dir++
                if (dir >= 4) break

                val startX = startVi % vw
                val startY = startVi / vw
                var cx = startX
                var cy = startY
                var curDir = dir

                val rawPts = ArrayList<Vec2>(32)
                var prevDir = -1
                var safety = edgeCount + 4

                while (safety-- > 0) {
                    val vi = cy * vw + cx
                    val bit = 1 shl curDir
                    if ((outMask[vi].toInt() and bit) == 0) break
                    // Consumir la arista
                    outMask[vi] = (outMask[vi].toInt() and bit.inv()).toByte()

                    // Solo agregar vértice si cambia la dirección (colapsa tramos colineales al instante)
                    if (curDir != prevDir) {
                        rawPts.add(Vec2(cx.toFloat(), cy.toFloat()))
                        prevDir = curDir
                    }

                    cx += dx[curDir]
                    cy += dy[curDir]
                    if (cx == startX && cy == startY) break

                    val nextVi = cy * vw + cx
                    val avail = outMask[nextVi].toInt()
                    if (avail == 0) break

                    // Regla consistente en puntos silla: giro a la derecha -> recto -> izquierda -> atrás
                    val right = (curDir + 1) and 3
                    val straight = curDir
                    val left = (curDir + 3) and 3
                    val back = (curDir + 2) and 3
                    curDir = when {
                        (avail and (1 shl right)) != 0 -> right
                        (avail and (1 shl straight)) != 0 -> straight
                        (avail and (1 shl left)) != 0 -> left
                        else -> back
                    }
                }

                // Quitar vértice inicial si es colineal con el último y el segundo
                if (rawPts.size >= 3) {
                    val first = rawPts[0]
                    val second = rawPts[1]
                    val last = rawPts[rawPts.lastIndex]
                    if (isCollinear(last, first, second)) {
                        rawPts.removeAt(0)
                    }
                }
                if (rawPts.size >= 3) {
                    loops.add(rawPts)
                }
            }
        }
        return loops
    }

    private fun isCollinear(a: Vec2, b: Vec2, c: Vec2): Boolean {
        val cross = (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)
        return abs(cross) < 1e-4f
    }

    private fun signedArea(pts: List<Vec2>): Float {
        var area = 0f
        val n = pts.size
        for (i in 0 until n) {
            val a = pts[i]
            val b = pts[(i + 1) % n]
            area += a.x * b.y - b.x * a.y
        }
        return area * 0.5f
    }

    /**
     * Simplificación Ramer-Douglas-Peucker para polígonos cerrados: divide por el par de puntos
     * más alejados para evitar sesgos en el vértice inicial y elimina escalones de píxeles.
     */
    internal fun simplifyClosedPolygonRDP(pts: List<Vec2>, epsilon: Float): List<Vec2> {
        val n = pts.size
        if (n <= 4 || epsilon <= 0.05f) return pts

        // Encontrar el punto más lejano al punto 0 y luego el más lejano a ese
        var idxA = 0
        var maxD = -1f
        val p0 = pts[0]
        for (i in 1 until n) {
            val dx = pts[i].x - p0.x
            val dy = pts[i].y - p0.y
            val d = dx * dx + dy * dy
            if (d > maxD) {
                maxD = d
                idxA = i
            }
        }
        var idxB = 0
        maxD = -1f
        val pA = pts[idxA]
        for (i in 0 until n) {
            val dx = pts[i].x - pA.x
            val dy = pts[i].y - pA.y
            val d = dx * dx + dy * dy
            if (d > maxD) {
                maxD = d
                idxB = i
            }
        }
        if (idxA == idxB) return pts

        // Construir dos cadenas abiertas: idxA -> idxB y idxB -> idxA
        val chain1 = ArrayList<Vec2>()
        var cur = idxA
        while (true) {
            chain1.add(pts[cur])
            if (cur == idxB) break
            cur = (cur + 1) % n
        }
        val chain2 = ArrayList<Vec2>()
        cur = idxB
        while (true) {
            chain2.add(pts[cur])
            if (cur == idxA) break
            cur = (cur + 1) % n
        }

        val simp1 = rdpOpen(chain1, epsilon)
        val simp2 = rdpOpen(chain2, epsilon)

        val merged = ArrayList<Vec2>(simp1.size + simp2.size)
        for (i in 0 until simp1.size - 1) merged.add(simp1[i])
        for (i in 0 until simp2.size - 1) merged.add(simp2[i])
        return if (merged.size >= 3) merged else pts
    }

    private fun rdpOpen(chain: List<Vec2>, epsilon: Float): List<Vec2> {
        val n = chain.size
        if (n <= 2) return chain
        val keep = BooleanArray(n)
        keep[0] = true
        keep[n - 1] = true

        // Iterativo con pila para evitar StackOverflow en contornos muy largos
        val stackStart = IntArray(n + 4)
        val stackEnd = IntArray(n + 4)
        var sp = 0
        stackStart[sp] = 0
        stackEnd[sp] = n - 1
        sp++

        val epsSq = epsilon * epsilon
        while (sp > 0) {
            sp--
            val s = stackStart[sp]
            val e = stackEnd[sp]
            if (e - s <= 1) continue
            val a = chain[s]
            val b = chain[e]
            val abx = b.x - a.x
            val aby = b.y - a.y
            val abLenSq = abx * abx + aby * aby

            var bestIdx = -1
            var bestDistSq = -1f
            for (i in s + 1 until e) {
                val p = chain[i]
                val dSq = if (abLenSq < 1e-6f) {
                    val dx = p.x - a.x
                    val dy = p.y - a.y
                    dx * dx + dy * dy
                } else {
                    val cross = (p.x - a.x) * aby - (p.y - a.y) * abx
                    (cross * cross) / abLenSq
                }
                if (dSq > bestDistSq) {
                    bestDistSq = dSq
                    bestIdx = i
                }
            }
            if (bestIdx > s && bestDistSq > epsSq) {
                keep[bestIdx] = true
                stackStart[sp] = s
                stackEnd[sp] = bestIdx
                sp++
                stackStart[sp] = bestIdx
                stackEnd[sp] = e
                sp++
            }
        }

        val out = ArrayList<Vec2>()
        for (i in 0 until n) {
            if (keep[i]) out.add(chain[i])
        }
        return out
    }

    /**
     * Detecta vértices de esquina viva (cusp) midiendo el ángulo de giro en cada vértice.
     */
    private fun detectCorners(pts: List<Vec2>, thresholdDeg: Float): BooleanArray {
        val n = pts.size
        val corners = BooleanArray(n)
        if (n < 3) return corners
        val thresholdRad = (thresholdDeg * PI / 180.0).toFloat()
        for (i in 0 until n) {
            val prev = pts[(i - 1 + n) % n]
            val curr = pts[i]
            val next = pts[(i + 1) % n]
            val v1x = curr.x - prev.x
            val v1y = curr.y - prev.y
            val v2x = next.x - curr.x
            val v2y = next.y - curr.y
            val l1 = hypot(v1x.toDouble(), v1y.toDouble()).toFloat()
            val l2 = hypot(v2x.toDouble(), v2y.toDouble()).toFloat()
            if (l1 < 1e-4f || l2 < 1e-4f) {
                corners[i] = true
                continue
            }
            val dot = ((v1x * v2x + v1y * v2y) / (l1 * l2)).coerceIn(-1f, 1f)
            val turnAngle = acos(dot.toDouble()).toFloat() // 0 = recto, PI = 180° vuelta atrás
            corners[i] = turnAngle >= thresholdRad
        }
        return corners
    }

    /**
     * Suavizado iterativo tipo Taubin (suaviza + contra-infla ligeramente para NO encoger formas)
     * manteniendo fijos todos los vértices marcados como esquina viva.
     */
    private fun smoothClosedPolygonPreservingCorners(
        pts: List<Vec2>,
        isCorner: BooleanArray,
        passes: Int,
    ): List<Vec2> {
        val n = pts.size
        if (n < 4 || passes <= 0) return pts
        var cur = pts
        val lambda = 0.36f
        val mu = -0.32f

        repeat(passes) {
            // Paso 1: suavizado hacia el punto medio de vecinos
            val step1 = ArrayList<Vec2>(n)
            for (i in 0 until n) {
                if (isCorner[i]) {
                    step1.add(cur[i])
                } else {
                    val prev = cur[(i - 1 + n) % n]
                    val curr = cur[i]
                    val next = cur[(i + 1) % n]
                    val avgX = 0.5f * (prev.x + next.x)
                    val avgY = 0.5f * (prev.y + next.y)
                    step1.add(
                        Vec2(
                            x = curr.x + lambda * (avgX - curr.x),
                            y = curr.y + lambda * (avgY - curr.y),
                        )
                    )
                }
            }
            // Paso 2: contra-inflado suave para preservar volumen/área original
            val step2 = ArrayList<Vec2>(n)
            for (i in 0 until n) {
                if (isCorner[i]) {
                    step2.add(step1[i])
                } else {
                    val prev = step1[(i - 1 + n) % n]
                    val curr = step1[i]
                    val next = step1[(i + 1) % n]
                    val avgX = 0.5f * (prev.x + next.x)
                    val avgY = 0.5f * (prev.y + next.y)
                    step2.add(
                        Vec2(
                            x = curr.x + mu * (avgX - curr.x),
                            y = curr.y + mu * (avgY - curr.y),
                        )
                    )
                }
            }
            cur = step2
        }
        return cur
    }

    /**
     * Ajusta curvas Bézier cúbicas C1 continuas por tramos, respetando esquinas vivas
     * (donde los segmentos rectos o tangentes de entrada/salida permanecen afilados).
     */
    private fun fitCubicBezierSubpath(
        pts: List<Vec2>,
        isCorner: BooleanArray,
        tension: Float,
        useCurves: Boolean,
        scaleX: Float,
        scaleY: Float,
    ): VectorSubpath {
        val n = pts.size
        val start = pts[0]
        val segments = ArrayList<PathSegment>(n)

        if (!useCurves || n < 3) {
            for (i in 1..n) {
                val p = pts[i % n]
                segments.add(PathSegment(x = p.x * scaleX, y = p.y * scaleY, isCubic = false))
            }
            return VectorSubpath(start.x * scaleX, start.y * scaleY, segments, closed = true)
        }

        // Precalcular tangentes unitarias en vértices suaves
        val tanX = FloatArray(n)
        val tanY = FloatArray(n)
        for (i in 0 until n) {
            if (isCorner[i]) continue
            val prev = pts[(i - 1 + n) % n]
            val next = pts[(i + 1) % n]
            val dx = next.x - prev.x
            val dy = next.y - prev.y
            val len = hypot(dx.toDouble(), dy.toDouble()).toFloat()
            if (len > 1e-4f) {
                tanX[i] = dx / len
                tanY[i] = dy / len
            }
        }

        for (i in 0 until n) {
            val j = (i + 1) % n
            val p0 = pts[i]
            val p3 = pts[j]
            val segDx = p3.x - p0.x
            val segDy = p3.y - p0.y
            val segLen = hypot(segDx.toDouble(), segDy.toDouble()).toFloat()

            // Si ambos extremos son esquinas o el tramo es diminuto -> segmento recto exacto
            if ((isCorner[i] && isCorner[j]) || segLen < 0.75f) {
                segments.add(
                    PathSegment(
                        x = p3.x * scaleX,
                        y = p3.y * scaleY,
                        isCubic = false,
                    )
                )
            } else {
                val handleLen = (segLen * tension).coerceAtMost(segLen * 0.42f)
                val c1x: Float
                val c1y: Float
                if (isCorner[i]) {
                    c1x = p0.x + segDx * 0.30f
                    c1y = p0.y + segDy * 0.30f
                } else {
                    c1x = p0.x + tanX[i] * handleLen
                    c1y = p0.y + tanY[i] * handleLen
                }

                val c2x: Float
                val c2y: Float
                if (isCorner[j]) {
                    c2x = p3.x - segDx * 0.30f
                    c2y = p3.y - segDy * 0.30f
                } else {
                    c2x = p3.x - tanX[j] * handleLen
                    c2y = p3.y - tanY[j] * handleLen
                }

                segments.add(
                    PathSegment(
                        x = p3.x * scaleX,
                        y = p3.y * scaleY,
                        c1x = c1x * scaleX,
                        c1y = c1y * scaleY,
                        c2x = c2x * scaleX,
                        c2y = c2y * scaleY,
                        isCubic = true,
                    )
                )
            }
        }

        return VectorSubpath(
            startX = start.x * scaleX,
            startY = start.y * scaleY,
            segments = segments,
            closed = true,
        )
    }
}
