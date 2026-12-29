package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.ConversionProfile
import com.example.engine.PhotonPalette
import com.example.engine.SdiDisFolders
import com.example.engine.StitchPattern
import com.example.i18n.tr
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonCyanContainer
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.PhotonRose
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderAccent
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioOnPrimary
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceMuted
import com.example.ui.theme.StudioOnSurfaceSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Conversión SDI → DIS.
 *
 * El machote (SDI) es un dibujo con colores sólidos; aquí cada color sólido del lienzo
 * se asocia a un patrón de puntada y al convertir, el diseño de trabajo (DIS) queda con
 * las puntadas aplicadas: siempre puntada Negro idx 1 sobre fondo Amarillo limón idx 4.
 * La asociación color → patrón puede guardarse como receta reutilizable, y con una
 * carpeta base elegida el machote se guarda en la subcarpeta SDI y el resultado en DIS.
 */
@Composable
fun ConversionDialog(
    visible: Boolean,
    state: StudioUiState,
    viewModel: StudioViewModel,
    onDismiss: () -> Unit,
    onPickFolderClick: () -> Unit,
    folderChosen: Boolean,
) {
    if (!visible) return

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var canvasColors by remember { mutableStateOf<List<Int>>(emptyList()) }
    var selectionByColor by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }
    var profiles by remember { mutableStateOf<List<ConversionProfile>>(emptyList()) }
    var recipeName by remember { mutableStateOf("") }
    var openDropdownFor by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(visible) {
        if (visible) {
            canvasColors = viewModel.distinctCanvasColorIdxs()
            selectionByColor = emptyMap()
            profiles = viewModel.conversionProfiles()
            recipeName = ""
            openDropdownFor = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f),
            shape = RoundedCornerShape(12.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorderAccent),
            shadowElevation = 20.dp,
        ) {
            Column(
                modifier = Modifier
                    .padding(14.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                // Encabezado
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = tr("Convertir SDI → DIS"),
                        style = MaterialTheme.typography.titleMedium,
                        color = PhotonCyan,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar")
                    }
                }
                Text(
                    text = "Machote de colores sólidos → diseño con puntadas. " +
                        "Puntada: Negro (idx 1) · Fondo: Amarillo limón (idx 4), nunca transparente.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioOnSurfaceMuted,
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = StudioBorderSubtle)
                Spacer(modifier = Modifier.height(10.dp))

                // ---- Colores del machote y su patrón ----
                Text(
                    text = tr("COLORES DEL MACHOTE"),
                    style = MaterialTheme.typography.labelMedium,
                    color = StudioOnSurface,
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (canvasColors.isEmpty()) {
                    Text(
                        text = tr("No se detectaron colores en el lienzo."),
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioOnSurfaceSubtle,
                    )
                }
                for (colorIdx in canvasColors) {
                    val photonColor = PhotonPalette.colorForIndex(colorIdx)
                    val selectedPatternId = selectionByColor[colorIdx]
                    val selectedPattern = state.patterns.firstOrNull { it.id == selectedPatternId }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(photonColor.composeColor)
                                .border(1.dp, StudioOnSurface.copy(alpha = 0.65f), RoundedCornerShape(3.dp)),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.width(118.dp)) {
                            Text(
                                text = "Color $colorIdx",
                                style = MaterialTheme.typography.labelMedium,
                                color = StudioOnSurface,
                                maxLines = 1,
                            )
                            Text(
                                text = photonColor.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioOnSurfaceSubtle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { openDropdownFor = colorIdx },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("btn_convert_color_$colorIdx"),
                            ) {
                                Text(
                                    text = selectedPattern?.let { "${it.name} (${it.width}×${it.height})" }
                                        ?: tr("Sin puntada"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selectedPattern != null) PhotonCyan else StudioOnSurfaceMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            DropdownMenu(
                                expanded = openDropdownFor == colorIdx,
                                onDismissRequest = { openDropdownFor = null },
                            ) {
                                DropdownMenuItem(
                                    text = { Text(tr("Sin puntada (dejar sólido)")) },
                                    onClick = {
                                        selectionByColor = selectionByColor - colorIdx
                                        openDropdownFor = null
                                    },
                                )
                                for (pattern in state.patterns) {
                                    DropdownMenuItem(
                                        text = { Text("${pattern.name} (${pattern.width}×${pattern.height})") },
                                        onClick = {
                                            selectionByColor = selectionByColor + (colorIdx to pattern.id)
                                            openDropdownFor = null
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = StudioBorderSubtle)
                Spacer(modifier = Modifier.height(10.dp))

                // ---- Carpeta base SDI / DIS ----
                Text(
                    text = tr("CARPETA BASE (SDI / DIS)"),
                    style = MaterialTheme.typography.labelMedium,
                    color = StudioOnSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (folderChosen) {
                        "Carpeta elegida: se usarán sus subcarpetas SDI y DIS."
                    } else {
                        "Sin carpeta elegida: la conversión se aplica solo en el lienzo."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioOnSurfaceMuted,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(onClick = onPickFolderClick) {
                        Text(tr("Elegir carpeta"))
                    }
                    OutlinedButton(
                        onClick = {
                            if (!folderChosen) {
                                viewModel.showToast("Primero elige la carpeta base")
                            } else {
                                val bytes = viewModel.saveCurrentCanvasBmpBytes()
                                if (bytes == null) {
                                    viewModel.showToast("No se pudo generar el BMP del machote")
                                } else {
                                    val fileName = "${state.fileName}.bmp"
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) {
                                            SdiDisFolders.writeBmpToSubfolder(context, "SDI", fileName, bytes)
                                        }
                                        viewModel.showToast(
                                            if (ok) "Machote guardado en SDI: $fileName"
                                            else "No se pudo guardar el machote en SDI"
                                        )
                                    }
                                }
                            }
                        },
                    ) {
                        Text(tr("Guardar machote en SDI"))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = StudioBorderSubtle)
                Spacer(modifier = Modifier.height(10.dp))

                // ---- Recetas guardadas ----
                Text(
                    text = tr("RECETAS (color sólido → puntada)"),
                    style = MaterialTheme.typography.labelMedium,
                    color = StudioOnSurface,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = recipeName,
                        onValueChange = { recipeName = it },
                        label = { Text(tr("Nombre de la receta")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            if (recipeName.isBlank()) {
                                viewModel.showToast("Escribe un nombre para la receta")
                            } else if (selectionByColor.isEmpty()) {
                                viewModel.showToast("Asigna al menos un patrón antes de guardar la receta")
                            } else {
                                viewModel.saveConversionProfile(recipeName, selectionByColor)
                                profiles = viewModel.conversionProfiles()
                                viewModel.showToast("Receta guardada: ${recipeName.trim()}")
                                recipeName = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PhotonCyan,
                            contentColor = StudioOnPrimary,
                        ),
                    ) {
                        Text(tr("Guardar receta"))
                    }
                }
                if (profiles.isEmpty()) {
                    Text(
                        text = tr("Aún no hay recetas guardadas."),
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioOnSurfaceSubtle,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                for (profile in profiles) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(StudioSurfaceElevated)
                            .border(1.dp, StudioBorderSubtle, RoundedCornerShape(6.dp))
                            .clickable {
                                val present = canvasColors.toSet()
                                selectionByColor = profile.patternByColorIdx.filterKeys { it in present }
                                viewModel.showToast("Receta aplicada: ${profile.name}")
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = StudioOnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${profile.patternByColorIdx.size} colores · toca para aplicar",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioOnSurfaceSubtle,
                            )
                        }
                        IconButton(
                            onClick = {
                                viewModel.deleteConversionProfile(profile.name)
                                profiles = viewModel.conversionProfiles()
                                viewModel.showToast("Receta borrada: ${profile.name}")
                            },
                        ) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Borrar receta ${profile.name}",
                                tint = PhotonRose,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ---- Convertir ----
                Button(
                    onClick = {
                        val mapping = LinkedHashMap<Int, StitchPattern>()
                        for ((colorIdx, patternId) in selectionByColor) {
                            val pattern = state.patterns.firstOrNull { it.id == patternId } ?: continue
                            mapping[colorIdx] = pattern
                        }
                        if (mapping.isEmpty()) {
                            viewModel.showToast("Elige al menos un patrón para convertir")
                            return@Button
                        }
                        viewModel.convertCurrentCanvasToDis(mapping) { newName ->
                            if (folderChosen) {
                                val bytes = viewModel.saveCurrentCanvasBmpBytes()
                                if (bytes != null) {
                                    val fileName = "$newName.bmp"
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) {
                                            SdiDisFolders.writeBmpToSubfolder(context, "DIS", fileName, bytes)
                                        }
                                        if (ok) {
                                            viewModel.showToast("DIS guardado en la carpeta DIS: $fileName", 3600)
                                        }
                                    }
                                }
                            }
                        }
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_do_convert_dis"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PhotonCyan,
                        contentColor = StudioOnPrimary,
                    ),
                ) {
                    Text(tr("Convertir a DIS"))
                }
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(tr("Cancelar"))
                }
                // Referencia visual de la paleta fija de conversión
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(PhotonCyanContainer)
                        .border(1.dp, StudioBorder, RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "SDI = machote sólido · DIS = diseño de trabajo con puntadas",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioOnSurface,
                    )
                }
            }
        }
    }
}

/**
 * Centro de guardado del botón 💾 (barra superior del teléfono).
 *
 * Antes de guardar pregunta qué hacer:
 * - Convertir a DIS…: abre el diálogo de conversión SDI → DIS.
 * - Guardar diseño actual en SDI: guarda el machote en la subcarpeta SDI
 *   (si aún no hay carpeta base, StudioScreen lanza el selector de carpeta
 *   y guarda automáticamente al elegirla).
 * - Guardar BMP en…: el guardado clásico con selector de archivo.
 */
@Composable
fun SaveHubDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onConvertClick: () -> Unit,
    onSaveSdiClick: () -> Unit,
    onSaveBmpClick: () -> Unit,
    onSaveBmpRle8Click: () -> Unit = {},
    onCloudSaveClick: (() -> Unit)? = null,
) {
    if (!visible) return
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        title = {
            Text(
                text = tr("Guardar 💾"),
                style = MaterialTheme.typography.titleLarge,
                color = StudioOnSurface,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onConvertClick,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PhotonCyan,
                        contentColor = StudioOnPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_hub_convert_dis"),
                ) {
                    Text(tr("Convertir a DIS…"))
                }
                Button(
                    onClick = onSaveSdiClick,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PhotonCyanContainer,
                        contentColor = StudioOnSurface,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_hub_save_sdi"),
                ) {
                    Text(tr("Guardar diseño actual en SDI"))
                }
                Button(
                    onClick = onSaveBmpClick,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioSurface,
                        contentColor = StudioOnSurface,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_hub_save_bmp"),
                ) {
                    Text(tr("Guardar BMP estándar (8-bit)"))
                }
                Button(
                    onClick = onSaveBmpRle8Click,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PhotonEmerald,
                        contentColor = StudioOnPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_hub_save_bmp_rle8"),
                ) {
                    Text(tr("Guardar BMP comprimido (RLE8 sin pérdida)"))
                }
                if (onCloudSaveClick != null) {
                    Button(
                        onClick = onCloudSaveClick,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PhotonCyanContainer,
                            contentColor = PhotonCyan,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_hub_save_cloud"),
                    ) {
                        Text(tr("Guardar / Subir a la Nube…"))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancelar"), color = StudioOnSurfaceMuted)
            }
        },
    )
}
