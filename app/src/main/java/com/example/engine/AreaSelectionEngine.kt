package com.example.engine

import kotlin.math.max
import kotlin.math.min

/**
 * Active rectangular or full-canvas pixel area selection.
 * - Default ([cutOriginal] == false): Moving, rotating, or mirroring creates a floating COPY
 *   leaving the original BMP untouched.
 * - 2-Second Hold ([cutOriginal] == true): Moving, rotating, or mirroring cuts the original
 *   region leaving a transparent space behind.
 * - [keepOnlyColorIdx]: When non-null, ONLY pixels matching that Photon color index remain opaque
 *   in the extracted selection and all other colors become transparent (ideal for instant
 *   single-color symmetry mirroring!).
 */
data class AreaSelectionRect(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
    val cutOriginal: Boolean = false,
    val keepOnlyColorIdx: Int? = null,
    val detectedColors: List<Int> = emptyList(),
    val confirmed: Boolean = false,
) {
    val right: Int get() = x + width
    val bottom: Int get() = y + height

    fun contains(px: Float, py: Float): Boolean =
        px >= x && px <= right && py >= y && py <= bottom
}

data class ExtractedAreaPixels(
    val width: Int,
    val height: Int,
    val slotMap: ByteArray,
    val slots: List<OverlayColorSlot>,
    val colorIndices: ByteArray,
    val transparentMask: ByteArray,
    val opaquePixelCount: Int,
)

object AreaSelectionEngine {

    /**
     * Clamps a dragged rectangle into valid canvas bounds [0..canvasW) x [0..canvasH).
     */
    fun clampRect(
        x0: Int,
        y0: Int,
        x1: Int,
        y1: Int,
        canvasW: Int,
        canvasH: Int,
    ): AreaSelectionRect? {
        val left = min(x0, x1).coerceIn(0, canvasW - 1)
        val top = min(y0, y1).coerceIn(0, canvasH - 1)
        val right = max(x0, x1).coerceIn(left + 1, canvasW)
        val bottom = max(y0, y1).coerceIn(top + 1, canvasH)
        val w = right - left
        val h = bottom - top
        if (w < 2 || h < 2) return null
        return AreaSelectionRect(x = left, y = top, width = w, height = h)
    }

    /**
     * Detects the most frequent distinct Photon color indices present in the selected region.
     * Uses adaptive sampling for huge canvases so detection completes in < 5 ms.
     */
    fun detectColorsInArea(
        compositeBuf: ByteArray,
        canvasW: Int,
        canvasH: Int,
        rect: AreaSelectionRect,
        transparentMask: BooleanArray? = null,
        maxCount: Int = 12,
    ): List<Int> {
        val x0 = rect.x.coerceIn(0, canvasW - 1)
        val y0 = rect.y.coerceIn(0, canvasH - 1)
        val x1 = rect.right.coerceIn(x0 + 1, canvasW)
        val y1 = rect.bottom.coerceIn(y0 + 1, canvasH)
        val total = (x1 - x0).toLong() * (y1 - y0).toLong()
        val step = when {
            total > 1_500_000L -> 4
            total > 400_000L -> 2
            else -> 1
        }
        val counts = IntArray(256)
        var y = y0
        while (y < y1) {
            val row = y * canvasW
            var x = x0
            while (x < x1) {
                val pos = row + x
                if (pos in compositeBuf.indices && (transparentMask == null || !transparentMask[pos])) {
                    counts[compositeBuf[pos].toInt() and 0xFF]++
                }
                x += step
            }
            y += step
        }
        return (0 until 256)
            .filter { counts[it] > 0 }
            .sortedByDescending { counts[it] }
            .take(maxCount)
    }

    /**
     * Extracts exact pixel indices, slot map, and ByteArray transparency mask (0=opaque, 1=transparent)
     * for [rect] from [compositeBuf].
     * When [rect.keepOnlyColorIdx] is set, every pixel not matching that color index is marked transparent.
     */
    fun extractAreaCopy(
        compositeBuf: ByteArray,
        canvasW: Int,
        canvasH: Int,
        rect: AreaSelectionRect,
        palette: ByteArray = PhotonPalette.buildMasterPalette(null),
        baseTransparentMask: BooleanArray? = null,
    ): ExtractedAreaPixels {
        val x0 = rect.x.coerceIn(0, canvasW - 1)
        val y0 = rect.y.coerceIn(0, canvasH - 1)
        val x1 = rect.right.coerceIn(x0 + 1, canvasW)
        val y1 = rect.bottom.coerceIn(y0 + 1, canvasH)
        val w = x1 - x0
        val h = y1 - y0

        val outColors = ByteArray(w * h)
        val outTrans = ByteArray(w * h)
        val outSlotMap = ByteArray(w * h)
        val colorToSlot = IntArray(256) { -1 }
        val slots = ArrayList<OverlayColorSlot>(16)
        val keepOnly = rect.keepOnlyColorIdx
        var opaqueCount = 0

        fun getOrCreateSlot(ci: Int, isTransSlot: Boolean): Int {
            val existing = colorToSlot[ci]
            if (existing >= 0) return existing
            val id = slots.size.coerceAtMost(255)
            colorToSlot[ci] = id
            val pOff = (ci and 0xFF) * 3
            val r = if (pOff + 2 < palette.size) palette[pOff].toInt() and 0xFF else 192
            val g = if (pOff + 2 < palette.size) palette[pOff + 1].toInt() and 0xFF else 192
            val b = if (pOff + 2 < palette.size) palette[pOff + 2].toInt() and 0xFF else 192
            val argb = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            slots.add(
                OverlayColorSlot(
                    slotId = id,
                    sourceArgb = argb,
                    mappedPhotonIdx = ci,
                    transparent = isTransSlot,
                )
            )
            return id
        }

        for (dy in 0 until h) {
            val srcRow = (y0 + dy) * canvasW
            val dstRow = dy * w
            for (dx in 0 until w) {
                val srcPos = srcRow + (x0 + dx)
                val dstPos = dstRow + dx
                val ci = if (srcPos in compositeBuf.indices) compositeBuf[srcPos].toInt() and 0xFF else 11
                outColors[dstPos] = ci.toByte()
                val alreadyTrans = baseTransparentMask != null && srcPos in baseTransparentMask.indices && baseTransparentMask[srcPos]
                val filteredOut = keepOnly != null && ci != keepOnly
                val isTrans = alreadyTrans || filteredOut
                outTrans[dstPos] = if (isTrans) 1 else 0
                outSlotMap[dstPos] = getOrCreateSlot(ci, filteredOut).toByte()
                if (!isTrans) opaqueCount++
            }
        }

        return ExtractedAreaPixels(
            width = w,
            height = h,
            slotMap = outSlotMap,
            slots = slots,
            colorIndices = outColors,
            transparentMask = outTrans,
            opaquePixelCount = opaqueCount,
        )
    }

    /**
     * Cuts the pixels inside [rect] to transparent in [baseTransparent] (and resets [baseIdx] to
     * [fallbackBgIdx] for lossless 8-bit BMP export). Respects [protectedColors] and [rect.keepOnlyColorIdx].
     */
    fun cutAreaToTransparent(
        baseIdx: ByteArray,
        baseTransparent: BooleanArray,
        canvasW: Int,
        canvasH: Int,
        rect: AreaSelectionRect,
        protectedColors: Set<Int> = emptySet(),
        fallbackBgIdx: Byte = 11,
    ): Int {
        val x0 = rect.x.coerceIn(0, canvasW - 1)
        val y0 = rect.y.coerceIn(0, canvasH - 1)
        val x1 = rect.right.coerceIn(x0 + 1, canvasW)
        val y1 = rect.bottom.coerceIn(y0 + 1, canvasH)
        val keepOnly = rect.keepOnlyColorIdx
        var cutCount = 0

        for (y in y0 until y1) {
            val row = y * canvasW
            for (x in x0 until x1) {
                val pos = row + x
                if (pos !in baseIdx.indices) continue
                val curIdx = baseIdx[pos].toInt() and 0xFF
                if (curIdx in protectedColors) continue
                if (keepOnly != null && curIdx != keepOnly) continue
                baseTransparent[pos] = true
                baseIdx[pos] = fallbackBgIdx
                cutCount++
            }
        }
        return cutCount
    }

    /**
     * Fills the pixels inside [rect] on [baseIdx] with [bgColorIdx] (clearing [baseTransparent]
     * inside the rect). If [bgColorIdx] is null, delegates to [cutAreaToTransparent].
     * Respects [protectedColors] and [rect.keepOnlyColorIdx].
     */
    fun fillAreaWithColor(
        baseIdx: ByteArray,
        baseTransparent: BooleanArray?,
        canvasW: Int,
        canvasH: Int,
        rect: AreaSelectionRect,
        bgColorIdx: Int?,
        protectedColors: Set<Int> = emptySet(),
    ): Int {
        if (bgColorIdx == null) {
            return if (baseTransparent != null) {
                cutAreaToTransparent(baseIdx, baseTransparent, canvasW, canvasH, rect, protectedColors)
            } else {
                0
            }
        }
        val x0 = rect.x.coerceIn(0, (canvasW - 1).coerceAtLeast(0))
        val y0 = rect.y.coerceIn(0, (canvasH - 1).coerceAtLeast(0))
        val x1 = rect.right.coerceIn(x0 + 1, canvasW.coerceAtLeast(x0 + 1))
        val y1 = rect.bottom.coerceIn(y0 + 1, canvasH.coerceAtLeast(y0 + 1))
        val keepOnly = rect.keepOnlyColorIdx
        val targetByte = (bgColorIdx and 0xFF).toByte()
        var changed = 0

        for (y in y0 until y1) {
            val row = y * canvasW
            for (x in x0 until x1) {
                val pos = row + x
                if (pos !in baseIdx.indices) continue
                val curIdx = baseIdx[pos].toInt() and 0xFF
                if (curIdx in protectedColors) continue
                if (keepOnly != null && curIdx != keepOnly) continue
                baseIdx[pos] = targetByte
                if (baseTransparent != null && pos in baseTransparent.indices) {
                    baseTransparent[pos] = false
                }
                changed++
            }
        }
        return changed
    }

    /**
     * Converts extracted area pixels directly into a [StitchPattern] with NO 128×128 limit
     * and NO forced 1:1 aspect ratio (supports huge patterns like 1440×6000).
     * Omits [StitchPattern.transparentMask] when all pixels are opaque to save 50% RAM.
     */
    fun extractedToStitchPattern(
        extracted: ExtractedAreaPixels,
        patternId: String,
        containerId: String,
        name: String,
        targetW: Int = extracted.width,
        targetH: Int = extracted.height,
    ): StitchPattern {
        val outW = targetW.coerceIn(1, PatternLimits.MAX_WIDTH)
        val outH = targetH.coerceIn(1, PatternLimits.MAX_HEIGHT)
        val srcW = extracted.width.coerceAtLeast(1)
        val srcH = extracted.height.coerceAtLeast(1)

        var anyTrans = false
        for (i in 0 until minOf(extracted.transparentMask.size, srcW * srcH)) {
            if (extracted.transparentMask[i].toInt() != 0) {
                anyTrans = true
                break
            }
        }

        val cells: ByteArray
        val mask: ByteArray?
        if (outW == srcW && outH == srcH) {
            cells = extracted.colorIndices.copyOf(outW * outH)
            mask = if (anyTrans) extracted.transparentMask.copyOf(outW * outH) else null
        } else {
            cells = ByteArray(outW * outH)
            mask = if (anyTrans) ByteArray(outW * outH) else null
            var actualTrans = false
            for (y in 0 until outH) {
                val sy = ((y.toLong() * srcH) / outH).toInt().coerceIn(0, srcH - 1)
                val srcRow = sy * srcW
                val dstRow = y * outW
                for (x in 0 until outW) {
                    val sx = ((x.toLong() * srcW) / outW).toInt().coerceIn(0, srcW - 1)
                    val sp = srcRow + sx
                    val dp = dstRow + x
                    cells[dp] = extracted.colorIndices[sp]
                    if (mask != null && extracted.transparentMask[sp].toInt() != 0) {
                        mask[dp] = 1
                        actualTrans = true
                    }
                }
            }
            if (mask != null && !actualTrans) {
                return StitchPattern(
                    id = patternId,
                    containerId = containerId,
                    name = name,
                    width = outW,
                    height = outH,
                    cells = cells,
                    isMultiColor = true,
                    transparentMask = null,
                )
            }
        }

        return StitchPattern(
            id = patternId,
            containerId = containerId,
            name = name,
            width = outW,
            height = outH,
            cells = cells,
            isMultiColor = true,
            transparentMask = mask,
        )
    }

    /**
     * Applies a selective double quarter color mirror directly for Santoni cylinder designs:
     * for width `canvasW` (e.g. 1440: `q1 = 360`, `mid = 720`, `q3 = 1080`), copies ONLY opaque
     * pixels matching [targetColorIdx] from:
     * - Left quarter `[q1, mid)` (1-indexed `361..720`) → `[0, q1)` (`360..1`, `dstX = mid - 1 - x`)
     * - Right quarter `[mid, q3)` (1-indexed `721..1080`) → `[q3, canvasW)` (`1440..1081`, `dstX = canvasW + mid - 1 - x`)
     * leaving all other colors in the outer quarters intact and respecting [protectedColors].
     */
    fun applyDoubleQuarterColorMirror(
        sourceComposite: ByteArray,
        baseIdx: ByteArray,
        canvasW: Int,
        canvasH: Int,
        targetColorIdx: Int,
        sides: DoubleMirrorSides = DoubleMirrorSides.BOTH,
        yStart: Int = 0,
        yEndExclusive: Int = canvasH,
        protectedColors: Set<Int> = emptySet(),
        sourceTransparentMask: BooleanArray? = null,
        baseTransparent: BooleanArray? = null,
        asFloatingLayer: Boolean = false,
        palette: ByteArray = PhotonPalette.buildMasterPalette(null),
    ): DoubleQuarterMirrorResult {
        val totalSize = canvasW * canvasH
        if (canvasW < 4 || canvasH <= 0 || sourceComposite.size != totalSize || baseIdx.size != totalSize) {
            return DoubleQuarterMirrorResult(
                indices = baseIdx.copyOf(),
                transparentMask = baseTransparent?.copyOf(),
                leftMirroredCount = 0,
                rightMirroredCount = 0,
                skippedProtectedCount = 0,
            )
        }
        val mid = canvasW / 2
        val q1 = mid / 2
        val q3 = mid + (canvasW - mid) / 2
        val y0 = yStart.coerceIn(0, canvasH - 1)
        val y1 = yEndExclusive.coerceIn(y0 + 1, canvasH)
        val target = targetColorIdx and 0xFF
        val targetByte = target.toByte()
        val doLeft = sides == DoubleMirrorSides.BOTH || sides == DoubleMirrorSides.LEFT_ONLY
        val doRight = sides == DoubleMirrorSides.BOTH || sides == DoubleMirrorSides.RIGHT_ONLY
        val srcTransValid = sourceTransparentMask != null && sourceTransparentMask.size == totalSize
        val baseTransValid = baseTransparent != null && baseTransparent.size == totalSize

        fun matchesSource(pos: Int): Boolean {
            if ((sourceComposite[pos].toInt() and 0xFF) != target) return false
            if (srcTransValid && sourceTransparentMask[pos]) return false
            return true
        }

        if (asFloatingLayer) {
            var leftCount = 0
            var rightCount = 0
            var skippedProtected = 0
            var minX = canvasW
            var minY = canvasH
            var maxX = -1
            var maxY = -1

            for (y in y0 until y1) {
                val row = y * canvasW
                if (doLeft) {
                    for (x in q1 until mid) {
                        val dstX = mid - 1 - x
                        if (dstX !in 0 until q1) continue
                        if (!matchesSource(row + x)) continue
                        if ((baseIdx[row + dstX].toInt() and 0xFF) in protectedColors) {
                            skippedProtected++
                            continue
                        }
                        leftCount++
                        if (dstX < minX) minX = dstX
                        if (dstX > maxX) maxX = dstX
                        if (y < minY) minY = y
                        if (y > maxY) maxY = y
                    }
                }
                if (doRight) {
                    for (x in mid until q3) {
                        val dstX = canvasW + mid - 1 - x
                        if (dstX !in q3 until canvasW) continue
                        if (!matchesSource(row + x)) continue
                        if ((baseIdx[row + dstX].toInt() and 0xFF) in protectedColors) {
                            skippedProtected++
                            continue
                        }
                        rightCount++
                        if (dstX < minX) minX = dstX
                        if (dstX > maxX) maxX = dstX
                        if (y < minY) minY = y
                        if (y > maxY) maxY = y
                    }
                }
            }

            if (leftCount + rightCount == 0 || maxX < minX || maxY < minY) {
                return DoubleQuarterMirrorResult(
                    indices = baseIdx.copyOf(),
                    transparentMask = if (baseTransValid) baseTransparent.copyOf() else null,
                    leftMirroredCount = 0,
                    rightMirroredCount = 0,
                    skippedProtectedCount = skippedProtected,
                )
            }

            val ow = maxX - minX + 1
            val oh = maxY - minY + 1
            val oTotal = ow * oh
            val outColors = ByteArray(oTotal) { targetByte }
            val outMask = ByteArray(oTotal) { 1 }
            val outSlotMap = ByteArray(oTotal)
            val pOff = target * 3
            val r = if (pOff + 2 < palette.size) palette[pOff].toInt() and 0xFF else 192
            val g = if (pOff + 2 < palette.size) palette[pOff + 1].toInt() and 0xFF else 192
            val b = if (pOff + 2 < palette.size) palette[pOff + 2].toInt() and 0xFF else 192
            val argb = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            val slot = OverlayColorSlot(
                slotId = 0,
                sourceArgb = argb,
                mappedPhotonIdx = target,
                transparent = false,
            )

            for (y in minY..maxY) {
                val srcRow = y * canvasW
                val dstRow = (y - minY) * ow
                if (doLeft) {
                    for (x in q1 until mid) {
                        val dstX = mid - 1 - x
                        if (dstX !in 0 until q1) continue
                        if (!matchesSource(srcRow + x)) continue
                        if ((baseIdx[srcRow + dstX].toInt() and 0xFF) in protectedColors) continue
                        outMask[dstRow + (dstX - minX)] = 0
                    }
                }
                if (doRight) {
                    for (x in mid until q3) {
                        val dstX = canvasW + mid - 1 - x
                        if (dstX !in q3 until canvasW) continue
                        if (!matchesSource(srcRow + x)) continue
                        if ((baseIdx[srcRow + dstX].toInt() and 0xFF) in protectedColors) continue
                        outMask[dstRow + (dstX - minX)] = 0
                    }
                }
            }

            return DoubleQuarterMirrorResult(
                indices = baseIdx.copyOf(),
                transparentMask = if (baseTransValid) baseTransparent.copyOf() else null,
                leftMirroredCount = leftCount,
                rightMirroredCount = rightCount,
                skippedProtectedCount = skippedProtected,
                overlayPixels = ExtractedAreaPixels(
                    width = ow,
                    height = oh,
                    slotMap = outSlotMap,
                    slots = listOf(slot),
                    colorIndices = outColors,
                    transparentMask = outMask,
                    opaquePixelCount = leftCount + rightCount,
                ),
                overlayX = minX,
                overlayY = minY,
            )
        }

        val outIdx = baseIdx.copyOf()
        val outTrans = if (baseTransValid) baseTransparent.copyOf() else null
        var leftCount = 0
        var rightCount = 0
        var skippedProtected = 0

        for (y in y0 until y1) {
            val row = y * canvasW
            if (doLeft) {
                for (x in q1 until mid) {
                    val dstX = mid - 1 - x
                    if (dstX !in 0 until q1) continue
                    if (!matchesSource(row + x)) continue
                    val dstPos = row + dstX
                    if ((baseIdx[dstPos].toInt() and 0xFF) in protectedColors) {
                        skippedProtected++
                        continue
                    }
                    outIdx[dstPos] = targetByte
                    if (outTrans != null) outTrans[dstPos] = false
                    leftCount++
                }
            }
            if (doRight) {
                for (x in mid until q3) {
                    val dstX = canvasW + mid - 1 - x
                    if (dstX !in q3 until canvasW) continue
                    if (!matchesSource(row + x)) continue
                    val dstPos = row + dstX
                    if ((baseIdx[dstPos].toInt() and 0xFF) in protectedColors) {
                        skippedProtected++
                        continue
                    }
                    outIdx[dstPos] = targetByte
                    if (outTrans != null) outTrans[dstPos] = false
                    rightCount++
                }
            }
        }

        return DoubleQuarterMirrorResult(
            indices = outIdx,
            transparentMask = outTrans,
            leftMirroredCount = leftCount,
            rightMirroredCount = rightCount,
            skippedProtectedCount = skippedProtected,
        )
    }
}

enum class DoubleMirrorSides {
    BOTH,
    LEFT_ONLY,
    RIGHT_ONLY,
}

data class DoubleQuarterMirrorResult(
    val indices: ByteArray,
    val transparentMask: BooleanArray?,
    val leftMirroredCount: Int,
    val rightMirroredCount: Int,
    val skippedProtectedCount: Int,
    val overlayPixels: ExtractedAreaPixels? = null,
    val overlayX: Int = 0,
    val overlayY: Int = 0,
) {
    val totalMirroredCount: Int get() = leftMirroredCount + rightMirroredCount
}
