package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.PhotonRose
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioOnPrimary
import com.example.ui.theme.StudioSurfaceElevated

/**
 * Confirmación del relleno en dos toques.
 *
 * Tras el primer toque con la herramienta de relleno, el punto queda marcado con la lupa
 * visible y este botón flotante ✓ aparece a un lado y un poco arriba del punto, pensado
 * para darse el segundo toque con otro dedo sin soltar el primero. Debajo va un mini
 * botón ✕ para descartar el relleno. También se puede confirmar con la tecla Space.
 */
@Composable
fun BoxScope.FillConfirmOverlay(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    val pending = state.pendingFill ?: return
    val density = LocalDensity.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // scrX/scrY vienen en píxeles de pantalla: se convierten a dp para posicionar.
        val rawX = with(density) { pending.scrX.toDp() } + 64.dp
        val rawY = with(density) { pending.scrY.toDp() } - 72.dp
        val clampedX = rawX.coerceIn(8.dp, (maxWidth - 64.dp).coerceAtLeast(8.dp))
        val clampedY = rawY.coerceIn(8.dp, (maxHeight - 64.dp).coerceAtLeast(8.dp))

        Column(
            modifier = Modifier.offset(x = clampedX, y = clampedY),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                modifier = Modifier
                    .size(56.dp)
                    .testTag("btn_confirm_fill")
                    .clip(CircleShape)
                    .clickable { viewModel.confirmPendingFill() },
                shape = CircleShape,
                color = PhotonEmerald,
                border = BorderStroke(1.5.dp, StudioBorder),
                shadowElevation = 10.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "✓",
                        style = MaterialTheme.typography.titleLarge,
                        color = StudioOnPrimary,
                    )
                }
            }
            Surface(
                modifier = Modifier
                    .size(36.dp)
                    .testTag("btn_cancel_fill")
                    .clip(CircleShape)
                    .clickable { viewModel.cancelPendingFill() },
                shape = CircleShape,
                color = StudioSurfaceElevated,
                border = BorderStroke(1.dp, StudioBorder),
                shadowElevation = 6.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "✕",
                        style = MaterialTheme.typography.labelLarge,
                        color = PhotonRose,
                    )
                }
            }
        }
    }
}
