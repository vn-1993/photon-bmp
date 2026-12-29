package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.i18n.tr
import com.example.library.CloudEntry
import com.example.library.CloudProfile
import com.example.library.CloudProfileStore
import com.example.library.CloudProvider
import com.example.library.CloudResult
import com.example.library.CloudStorageClient
import com.example.library.GitHubLibraryManager
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.PhotonAmber
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderAccent
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioOnPrimary
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceMuted
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceVariant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Hub de Nube y Almacenamientos para Android (sin OAuth complejo):
 * - Tab 1 ("Drive / Apps"): selector SAF (Google Drive, OneDrive, Dropbox), compartir BMP y descarga por enlace Drive/URL.
 * - Tab 2 ("WebDAV / GitHub"): explorador directo de repos GitHub privados/públicos, Koofr, Nextcloud, pCloud o NAS + sync de Patterns.
 */
@Composable
fun CloudStorageDialog(
    visible: Boolean,
    state: StudioUiState,
    viewModel: StudioViewModel,
    onDismiss: () -> Unit,
    onOpenFromSaf: () -> Unit,
    onSaveBmpToSaf: () -> Unit,
    onSaveRle8ToSaf: () -> Unit,
    onShareBmp: () -> Unit,
) {
    if (!visible) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf("Tokens y contraseñas se guardan solo en este dispositivo.") }

    // Tab 1: Enlace directo
    var directUrl by remember { mutableStateOf("") }

    // Tab 2: Perfiles remotos
    var profiles by remember(visible) { mutableStateOf(CloudProfileStore.load(context)) }
    var activeProfileId by remember(visible) { mutableStateOf(profiles.firstOrNull()?.id) }
    val activeProfile = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.firstOrNull()
    var currentSubPath by remember { mutableStateOf("") }
    var entries by remember { mutableStateOf<List<CloudEntry>>(emptyList()) }
    var showProfileEditor by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("PhotonBMP") }

    fun refreshRemote(profile: CloudProfile?, sub: String = currentSubPath) {
        if (profile == null) {
            entries = emptyList()
            return
        }
        scope.launch {
            busy = true
            statusMsg = "Cargando /$sub en ${profile.name}…"
            when (val res = CloudStorageClient.listDirectory(profile, sub)) {
                is CloudResult.Ok -> {
                    entries = res.value
                    statusMsg = "${res.value.size} elemento(s) en ${profile.name}: /$sub"
                }
                is CloudResult.Err -> {
                    entries = emptyList()
                    statusMsg = res.message
                }
            }
            busy = false
        }
    }

    LaunchedEffect(selectedTab, activeProfile?.id) {
        if (selectedTab == 1 && activeProfile != null) {
            currentSubPath = ""
            refreshRemote(activeProfile, "")
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f),
            shape = RoundedCornerShape(18.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorderAccent),
            shadowElevation = 24.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Encabezado
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioSurfaceElevated)
                        .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.Cloud, contentDescription = null, tint = PhotonCyan, modifier = Modifier.size(28.dp))
                        Column {
                            Text(
                                text = tr("Nube y Almacenamientos"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = StudioOnSurface,
                            )
                            Text(
                                text = "Drive, OneDrive, Dropbox, WebDAV y GitHub",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioOnSurfaceMuted,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = tr("Cerrar"), tint = StudioOnSurfaceMuted)
                    }
                }

                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = StudioSurfaceElevated,
                    contentColor = PhotonCyan,
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Drive / Apps", fontWeight = FontWeight.Bold) },
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("WebDAV / GitHub", fontWeight = FontWeight.Bold) },
                    )
                }

                if (busy) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = PhotonCyan)
                }

                if (selectedTab == 0) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CloudActionCard(
                            title = "Abrir desde Google Drive / OneDrive / Dropbox",
                            subtitle = "Usa las apps de nube instaladas en tu teléfono sin iniciar sesión aparte.",
                            icon = Icons.Filled.FolderOpen,
                            accent = PhotonCyan,
                            onClick = { onDismiss(); onOpenFromSaf() },
                        )
                        CloudActionCard(
                            title = "Guardar BMP 8-bit en Google Drive / Nube",
                            subtitle = "Elige tu carpeta en Drive, OneDrive, Dropbox o memoria local.",
                            icon = Icons.Filled.Save,
                            accent = PhotonEmerald,
                            onClick = { onDismiss(); onSaveBmpToSaf() },
                        )
                        CloudActionCard(
                            title = "Guardar BMP RLE8 en Google Drive / Nube",
                            subtitle = "Compresión sin pérdida ideal para subir y compartir rápido.",
                            icon = Icons.Filled.CloudUpload,
                            accent = PhotonEmerald,
                            onClick = { onDismiss(); onSaveRle8ToSaf() },
                        )
                        CloudActionCard(
                            title = "Compartir / Enviar BMP a Drive, OneDrive, WhatsApp…",
                            subtitle = "Envía el diseño actual a cualquier app instalada.",
                            icon = Icons.Filled.Share,
                            accent = PhotonAmber,
                            onClick = { onDismiss(); onShareBmp() },
                        )

                        HorizontalDivider(color = StudioBorderSubtle, modifier = Modifier.padding(vertical = 4.dp))

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StudioSurfaceElevated,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Filled.Link, contentDescription = null, tint = PhotonCyan, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Abrir enlace de Google Drive / URL",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = StudioOnSurface,
                                    )
                                }
                                Text(
                                    text = "Pega un enlace compartido ('Cualquier persona con el enlace') de Drive, Dropbox o URL directa.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioOnSurfaceMuted,
                                )
                                OutlinedTextField(
                                    value = directUrl,
                                    onValueChange = { directUrl = it },
                                    singleLine = true,
                                    placeholder = { Text("https://drive.google.com/file/d/...") },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Button(
                                    onClick = {
                                        if (directUrl.isBlank()) {
                                            statusMsg = "Pega primero un enlace."
                                            return@Button
                                        }
                                        scope.launch {
                                            busy = true
                                            statusMsg = "Descargando desde enlace…"
                                            when (val res = CloudStorageClient.downloadDirectUrl(directUrl)) {
                                                is CloudResult.Ok -> {
                                                    val (name, bytes) = res.value
                                                    viewModel.loadImageFromBytes(name, bytes, context.applicationContext, "Enlace nube")
                                                    onDismiss()
                                                }
                                                is CloudResult.Err -> statusMsg = res.message
                                            }
                                            busy = false
                                        }
                                    },
                                    enabled = !busy,
                                    colors = ButtonDefaults.buttonColors(containerColor = PhotonCyan, contentColor = StudioOnPrimary),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(8.dp))
                                    Text("Descargar y abrir en lienzo")
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Fila de perfiles + Nueva conexión
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            profiles.forEach { prof ->
                                val selected = activeProfile?.id == prof.id
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) PhotonCyan.copy(alpha = 0.22f) else StudioSurfaceVariant,
                                    border = BorderStroke(1.dp, if (selected) PhotonCyan else StudioBorder),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            activeProfileId = prof.id
                                            currentSubPath = ""
                                            refreshRemote(prof, "")
                                        },
                                ) {
                                    Text(
                                        text = "[${if (prof.provider == CloudProvider.GITHUB) "GH" else "DAV"}] ${prof.name}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) PhotonCyan else StudioOnSurface,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = PhotonEmerald.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, PhotonEmerald),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { showProfileEditor = true },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, tint = PhotonEmerald, modifier = Modifier.size(14.dp))
                                    Text("Nueva", style = MaterialTheme.typography.labelMedium, color = PhotonEmerald, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (activeProfile == null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StudioSurfaceElevated,
                                border = BorderStroke(1.dp, StudioBorder),
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text("Sin conexiones remotas todavía", color = StudioOnSurface, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Pulsa '+ Nueva' para conectar un repositorio privado de GitHub, Koofr, Nextcloud, pCloud o tu NAS (WebDAV). Tus tokens se guardan solo en este celular.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StudioOnSurfaceMuted,
                                    )
                                }
                            }
                        } else {
                            // Acciones rápidas del perfil
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            busy = true
                                            when (val res = CloudStorageClient.testConnection(activeProfile)) {
                                                is CloudResult.Ok -> statusMsg = res.value
                                                is CloudResult.Err -> statusMsg = res.message
                                            }
                                            busy = false
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                ) { Text("Probar", maxLines = 1) }
                                OutlinedButton(
                                    onClick = {
                                        profiles = CloudProfileStore.delete(context, activeProfile.id)
                                        activeProfileId = profiles.firstOrNull()?.id
                                        entries = emptyList()
                                        statusMsg = "Conexión eliminada de este dispositivo."
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Eliminar", maxLines = 1)
                                }
                            }

                            // Barra de navegación de carpeta
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(StudioSurfaceElevated, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = {
                                        val parent = if (currentSubPath.contains('/')) currentSubPath.substringBeforeLast('/') else ""
                                        currentSubPath = parent
                                        refreshRemote(activeProfile, parent)
                                    },
                                    modifier = Modifier.size(34.dp),
                                ) { Icon(Icons.Filled.ArrowUpward, contentDescription = "Subir", tint = PhotonCyan) }
                                Text(
                                    text = "/$currentSubPath",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PhotonCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { showNewFolderDialog = true },
                                    modifier = Modifier.size(34.dp),
                                ) { Icon(Icons.Filled.CreateNewFolder, contentDescription = "Carpeta", tint = StudioOnSurface) }
                                IconButton(
                                    onClick = { refreshRemote(activeProfile, currentSubPath) },
                                    modifier = Modifier.size(34.dp),
                                ) { Icon(Icons.Filled.Refresh, contentDescription = "Refrescar", tint = PhotonCyan) }
                            }

                            // Lista de archivos y carpetas
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .background(StudioSurfaceElevated, RoundedCornerShape(10.dp)),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                if (entries.isEmpty() && !busy) {
                                    item {
                                        Text(
                                            text = "Carpeta vacía.",
                                            color = StudioOnSurfaceMuted,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(16.dp),
                                        )
                                    }
                                }
                                items(entries, key = { it.path + ":" + it.isDirectory }) { entry ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (entry.isDirectory) {
                                                    currentSubPath = entry.path
                                                    refreshRemote(activeProfile, entry.path)
                                                } else {
                                                    scope.launch {
                                                        busy = true
                                                        statusMsg = "Descargando ${entry.name}…"
                                                        when (val res = CloudStorageClient.downloadFile(activeProfile, entry)) {
                                                            is CloudResult.Ok -> {
                                                                if (entry.name.endsWith(".json", ignoreCase = true)) {
                                                                    val count = viewModel.importPatternLibraryJson(context, String(res.value, Charsets.UTF_8))
                                                                    statusMsg = "Importados $count pattern(s) desde ${entry.name}."
                                                                    viewModel.showToast("Patterns sincronizados: $count")
                                                                } else {
                                                                    viewModel.loadImageFromBytes(entry.name, res.value, context.applicationContext, activeProfile.name)
                                                                    onDismiss()
                                                                }
                                                            }
                                                            is CloudResult.Err -> statusMsg = res.message
                                                        }
                                                        busy = false
                                                    }
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (entry.isDirectory) Icons.Filled.Folder else Icons.Filled.InsertDriveFile,
                                            contentDescription = null,
                                            tint = if (entry.isDirectory) PhotonAmber else PhotonCyan,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = entry.name,
                                            color = StudioOnSurface,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (!entry.isDirectory) {
                                            Text(
                                                text = GitHubLibraryManager.formatSize(entry.sizeBytes),
                                                color = StudioOnSurfaceMuted,
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = StudioBorderSubtle)
                                }
                            }

                            // Botones inferiores de subida y sync de Patterns
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Button(
                                    onClick = {
                                        scope.launch {
                                            busy = true
                                            val name = "${state.fileName.ifBlank { "diseno" }}.bmp"
                                            val bytes = withContext(Dispatchers.IO) { viewModel.saveCurrentCanvasBmpBytes(false) }
                                            if (bytes == null) {
                                                statusMsg = "No se pudo generar el BMP."
                                            } else {
                                                when (val res = CloudStorageClient.uploadFile(activeProfile, currentSubPath, name, bytes)) {
                                                    is CloudResult.Ok -> { statusMsg = res.value; refreshRemote(activeProfile, currentSubPath) }
                                                    is CloudResult.Err -> statusMsg = res.message
                                                }
                                            }
                                            busy = false
                                        }
                                    },
                                    enabled = !busy,
                                    colors = ButtonDefaults.buttonColors(containerColor = PhotonEmerald, contentColor = StudioOnPrimary),
                                    modifier = Modifier.weight(1f),
                                ) { Text("Subir BMP", maxLines = 1) }
                                Button(
                                    onClick = {
                                        scope.launch {
                                            busy = true
                                            val name = "${state.fileName.ifBlank { "diseno" }}_rle8.bmp"
                                            val bytes = withContext(Dispatchers.IO) { viewModel.saveCurrentCanvasBmpBytes(true) }
                                            if (bytes == null) {
                                                statusMsg = "No se pudo generar el RLE8."
                                            } else {
                                                when (val res = CloudStorageClient.uploadFile(activeProfile, currentSubPath, name, bytes)) {
                                                    is CloudResult.Ok -> { statusMsg = res.value; refreshRemote(activeProfile, currentSubPath) }
                                                    is CloudResult.Err -> statusMsg = res.message
                                                }
                                            }
                                            busy = false
                                        }
                                    },
                                    enabled = !busy,
                                    colors = ButtonDefaults.buttonColors(containerColor = PhotonCyan, contentColor = StudioOnPrimary),
                                    modifier = Modifier.weight(1f),
                                ) { Text("Subir RLE8", maxLines = 1) }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            busy = true
                                            val bytes = viewModel.exportPatternLibraryJson().toByteArray(Charsets.UTF_8)
                                            when (val res = CloudStorageClient.uploadFile(activeProfile, currentSubPath, "photon_patterns.json", bytes)) {
                                                is CloudResult.Ok -> { statusMsg = "Patterns subidos."; refreshRemote(activeProfile, currentSubPath) }
                                                is CloudResult.Err -> statusMsg = res.message
                                            }
                                            busy = false
                                        }
                                    },
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f),
                                ) { Text("↑ Patterns", maxLines = 1) }
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            busy = true
                                            val target = entries.firstOrNull { !it.isDirectory && it.name.equals("photon_patterns.json", ignoreCase = true) }
                                                ?: CloudEntry(
                                                    name = "photon_patterns.json",
                                                    path = CloudStorageClient.joinRelativePath(currentSubPath, "photon_patterns.json"),
                                                    isDirectory = false,
                                                )
                                            when (val res = CloudStorageClient.downloadFile(activeProfile, target)) {
                                                is CloudResult.Ok -> {
                                                    val count = viewModel.importPatternLibraryJson(context, String(res.value, Charsets.UTF_8))
                                                    statusMsg = "Patterns sincronizados: $count"
                                                    viewModel.showToast("Patterns sincronizados: $count")
                                                }
                                                is CloudResult.Err -> statusMsg = res.message
                                            }
                                            busy = false
                                        }
                                    },
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f),
                                ) { Text("↓ Patterns", maxLines = 1) }
                            }
                        }
                    }
                }

                HorizontalDivider(color = StudioBorderSubtle)
                Text(
                    text = statusMsg,
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioOnSurfaceMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioSurfaceElevated)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }

    if (showProfileEditor) {
        CloudProfileEditorDialog(
            onDismiss = { showProfileEditor = false },
            onSave = { prof ->
                profiles = CloudProfileStore.upsert(context, prof)
                activeProfileId = prof.id
                showProfileEditor = false
                currentSubPath = ""
                refreshRemote(prof, "")
            },
        )
    }

    if (showNewFolderDialog && activeProfile != null) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            containerColor = StudioSurfaceElevated,
            title = { Text("Nueva carpeta", color = StudioOnSurface) },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    singleLine = true,
                    label = { Text("Nombre") },
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val nm = newFolderName.trim()
                        showNewFolderDialog = false
                        if (nm.isNotEmpty()) {
                            scope.launch {
                                busy = true
                                when (val res = CloudStorageClient.createFolder(activeProfile, currentSubPath, nm)) {
                                    is CloudResult.Ok -> { statusMsg = res.value; refreshRemote(activeProfile, currentSubPath) }
                                    is CloudResult.Err -> statusMsg = res.message
                                }
                                busy = false
                            }
                        }
                    },
                ) { Text("Crear") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancelar") }
            },
        )
    }
}

@Composable
private fun CloudActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = StudioSurfaceElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = StudioOnSurface, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(subtitle, color = StudioOnSurfaceMuted, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun CloudProfileEditorDialog(
    onDismiss: () -> Unit,
    onSave: (CloudProfile) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var provider by remember { mutableStateOf(CloudProvider.GITHUB) }
    var url by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var branch by remember { mutableStateOf("main") }
    var basePath by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurfaceElevated,
        title = { Text("Nueva conexión en la nube", color = StudioOnSurface) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Preset rápido:", style = MaterialTheme.typography.labelSmall, color = StudioOnSurfaceMuted)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedButton(onClick = {
                        provider = CloudProvider.GITHUB
                        if (name.isBlank()) name = "Mi Repo Privado"
                        if (url.isBlank()) url = "usuario/mis-disenos"
                        branch = "main"
                    }) { Text("GitHub") }
                    OutlinedButton(onClick = {
                        provider = CloudProvider.WEBDAV
                        name = "Koofr"
                        url = "https://app.koofr.net/dav/Koofr"
                    }) { Text("Koofr") }
                    OutlinedButton(onClick = {
                        provider = CloudProvider.WEBDAV
                        name = "Nextcloud"
                        url = "https://TU-SERVIDOR/remote.php/dav/files/USUARIO"
                    }) { Text("Nextcloud") }
                    OutlinedButton(onClick = {
                        provider = CloudProvider.WEBDAV
                        name = "pCloud"
                        url = "https://webdav.pcloud.com"
                    }) { Text("pCloud") }
                    OutlinedButton(onClick = {
                        provider = CloudProvider.WEBDAV
                        name = "Mi NAS"
                        url = "http://192.168.1.100:5005"
                    }) { Text("NAS") }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(if (provider == CloudProvider.GITHUB) "usuario/repositorio" else "URL WebDAV") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (provider == CloudProvider.WEBDAV) {
                    OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Usuario") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(
                    value = secret,
                    onValueChange = { secret = it },
                    label = { Text(if (provider == CloudProvider.GITHUB) "Personal Access Token" else "Contraseña / App password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (provider == CloudProvider.GITHUB) {
                    OutlinedTextField(value = branch, onValueChange = { branch = it }, label = { Text("Rama") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = basePath, onValueChange = { basePath = it }, label = { Text("Subcarpeta base (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(
                    text = "Se guarda únicamente en este teléfono. Nunca se sube al repositorio público.",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioOnSurfaceMuted,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank() || url.isBlank()) return@Button
                    onSave(
                        CloudProfile(
                            id = UUID.randomUUID().toString(),
                            name = name.trim(),
                            provider = provider,
                            url = url.trim(),
                            username = username.trim(),
                            secret = secret,
                            branch = branch.trim().ifBlank { "main" },
                            basePath = CloudStorageClient.normalizeRelativePath(basePath),
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = PhotonEmerald, contentColor = StudioOnPrimary),
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}
