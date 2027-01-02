package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.BoxVectorObject
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.StudioSurfaceElevated
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Flechas flotantes de micro-ajuste **±1 aguja / ±1 pasada** colocadas justo al lado de cada una
 * de las 4 bolitas de redimensionado (cuando hay una figura tipo caja, círculo/elipse o área seleccionada).
 *
 * - Lados Izquierdo y Derecho: flechas `◀` y `▶` (±1 aguja exacta).
 * - Lados Superior e Inferior: flechas `▲` y `▼` (±1 pasada exacta).
 */
@Composable
fun BoxScope.PrecisionHandleNudgeOverlay(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    if (state.aligningOverlay != null || state.pickingAreaBgColor || state.pickingDoubleMirrorColor) return
    val density = LocalDensity.current

    val area = state.areaSelection?.takeIf { !it.confirmed }
    val box = (state.selectedObject as? BoxVectorObject)?.takeIf { !it.locked && !it.hidden && abs(it.rot) < 0.01f }

    if (area == null && box == null) return

    // Obtener rectángulo en coordenadas de pantalla
    val leftImg: Float
    val topImg: Float
    val rightImg: Float
    val bottomImg: Float
    if (area != null) {
        leftImg = area.x.toFloat()
        topImg = area.y.toFloat()
        rightImg = area.right.toFloat()
        bottomImg = area.bottom.toFloat()
    } else if (box != null) {
        leftImg = box.x
        topImg = box.y
        rightImg = box.x + box.w
        bottomImg = box.y + box.h
    } else {
        return
    }

    val scrLeft = leftImg * state.zoom + state.panX
    val scrRight = rightImg * state.zoom + state.panX
    val scrTop = topImg * state.zoom + state.panY
    val scrBottom = bottomImg * state.zoom + state.panY
    val scrMidX = (scrLeft + scrRight) / 2f
    val scrMidY = (scrTop + scrBottom) / 2f

    // Solo mostrar cuando la selección tiene tamaño razonable en pantalla para no amontonar
    if ((scrRight - scrLeft) < with(density) { 46.dp.toPx() } && (scrBottom - scrTop) < with(density) { 46.dp.toPx() }) {
        return
    }

    val gapPx = with(density) { 26.dp.toPx() }
    val pillW = with(density) { 44.dp.toPx() }
    val pillH = with(density) { 24.dp.toPx() }
    val maxX = (state.viewportWidth - pillW - 8f).coerceAtLeast(8f)
    val maxY = (state.viewportHeight - pillH - 8f).coerceAtLeast(8f)

    val accent = if (area != null) PhotonEmerald else PhotonCyan

    fun onNudgeEdge(edge: String, delta: Int) {
        if (area != null) {
            val l = area.x
            val t = area.y
            val r = area.right
            val b = area.bottom
            when (edge) {
                "w" -> viewModel.setExactAreaSelectionBounds(l + delta, t, r, b)
                "e" -> viewModel.setExactAreaSelectionBounds(l, t, r + delta, b)
                "n" -> viewModel.setExactAreaSelectionBounds(l, t + delta, r, b)
                "s" -> viewModel.setExactAreaSelectionBounds(l, t, r, b + delta)
            }
        } else {
            viewModel.nudgeSelectedBoxEdge(edge, delta)
        }
    }

    // Izquierda (◀ ▶)
    NudgePairPill(
        first = "◀",
        second = "▶",
        horizontal = true,
        accent = accent,
        tagPrefix = "nudge_w",
        onFirst = { onNudgeEdge("w", -1) },
        onSecond = { onNudgeEdge("w", +1) },
        modifier = Modifier.offset {
            IntOffset(
                x = (scrLeft - pillW - gapPx * 0.6f).coerceIn(6f, maxX).roundToInt(),
                y = (scrMidY - pillH / 2f).coerceIn(90f, maxY).roundToInt(),
            )
        },
    )

    // Derecha (◀ ▶)
    NudgePairPill(
        first = "◀",
        second = "▶",
        horizontal = true,
        accent = accent,
        tagPrefix = "nudge_e",
        onFirst = { onNudgeEdge("e", -1) },
        onSecond = { onNudgeEdge("e", +1) },
        modifier = Modifier.offset {
            IntOffset(
                x = (scrRight + gapPx * 0.6f).coerceIn(6f, maxX).roundToInt(),
                y = (scrMidY - pillH / 2f).coerceIn(90f, maxY).roundToInt(),
            )
        },
    )

    // Arriba (▲ ▼)
    val vPillW = with(density) { 24.dp.toPx() }
    val vPillH = with(density) { 44.dp.toPx() }
    NudgePairPill(
        first = "▲",
        second = "▼",
        horizontal = false,
        accent = accent,
        tagPrefix = "nudge_n",
        onFirst = { onNudgeEdge("n", -1) },
        onSecond = { onNudgeEdge("n", +1) },
        modifier = Modifier.offset {
            IntOffset(
                x = (scrMidX - vPillW / 2f).coerceIn(6f, (state.viewportWidth - vPillW - 6f).coerceAtLeast(6f)).roundToInt(),
                y = (scrTop - vPillH - gapPx * 0.7f).coerceIn(90f, (state.viewportHeight - vPillH - 6f).coerceAtLeast(90f)).roundToInt(),
            )
        },
    )

    // Abajo (▲ ▼)
    NudgePairPill(
        first = "▲",
        second = "▼",
        horizontal = false,
        accent = accent,
        tagPrefix = "nudge_s",
        onFirst = { onNudgeEdge("s", -1) },
        onSecond = { onNudgeEdge("s", +1) },
        modifier = Modifier.offset {
            IntOffset(
                x = (scrMidX - vPillW / 2f).coerceIn(6f, (state.viewportWidth - vPillW - 6f).coerceAtLeast(6f)).roundToInt(),
                y = (scrBottom + gapPx * 0.6f).coerceIn(90f, (state.viewportHeight - vPillH - 6f).coerceAtLeast(90f)).roundToInt(),
            )
        },
    )
}

@Composable
private fun NudgePairPill(
    first: String,
    second: String,
    horizontal: Boolean,
    accent: Color,
    tagPrefix: String,
    onFirst: () -> Unit,
    onSecond: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = StudioSurfaceElevated.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.85f)),
        shadowElevation = 6.dp,
    ) {
        if (horizontal) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp),
                modifier = Modifier.padding(horizontal = 2.dp, vertical = 1.dp),
            ) {
                NudgeArrowBtn(first, accent, "${tagPrefix}_minus", onFirst)
                NudgeArrowBtn(second, accent, "${tagPrefix}_plus", onSecond)
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp),
                modifier = Modifier.padding(horizontal = 1.dp, vertical = 2.dp),
            ) {
                NudgeArrowBtn(first, accent, "${tagPrefix}_minus", onFirst)
                NudgeArrowBtn(second, accent, "${tagPrefix}_plus", onSecond)
            }
        }
    }
}

@Composable
private fun NudgeArrowBtn(
    symbol: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .testTag(testTag)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
        )
    }
}
