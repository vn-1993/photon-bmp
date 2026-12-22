package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.AssistantChatMessage
import com.example.ai.ChatStatus
import com.example.ai.GeneratedStitchSuggestion
import com.example.ai.PatternGenUiState
import com.example.ai.PhotonGeminiAssistantViewModel
import com.example.engine.PhotonPalette
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.CadPanelBrush
import com.example.ui.theme.PhotonAmber
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonCyanContainer
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.PhotonEmeraldContainer
import com.example.ui.theme.PhotonFuchsia
import com.example.ui.theme.PhotonMagenta
import com.example.ui.theme.PhotonMagentaContainer
import com.example.ui.theme.PhotonRose
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioBorderAccent
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioOnPrimary
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceMuted
import com.example.ui.theme.StudioOnSurfaceSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import kotlinx.coroutines.launch

private val QUICK_CHAT_PROMPTS = listOf(
    "Analizar mi BMP" to "Analiza mi diseño actual del lienzo: revisa simetría, colores activos y dime qué mejorar o qué pasos seguir para dejarlo listo para máquina Santoni.",
    "Espejo del corte" to "¿Cómo hago paso a paso para reflejar el corte izquierdo al lado derecho dejando transparente todo lo demás?",
    "Colores Santoni" to "Recomiéndame qué índices de color Santoni usar para fondo, corte, rib y malla según mi paleta actual.",
    "Proteger y rellenar" to "Explícame cómo proteger colores para rellenar solo una zona sin arruinar los bordes.",
)

private val PATTERN_PRESET_PROMPTS = listOf(
    "Rombo calado",
    "Espiga diagonal",
    "Malla deportiva",
    "Panal hexagonal",
    "Rib 2x2 acanalado",
)

private val PATTERN_SIZES = listOf(4, 6, 8, 12, 16)

/**
 * In-app Gemini Assistant Modal for Photon BMP:
 * Tab 0: Multimodal Streaming Chat (can see the active BMP canvas + workspace telemetry)
 * Tab 1: Structured JSON Stitch Pattern Generator (saves directly into Pattern Containers)
 */
@Composable
fun GeminiAssistantDialog(
    visible: Boolean,
    studioState: StudioUiState,
    studioViewModel: StudioViewModel,
    aiViewModel: PhotonGeminiAssistantViewModel,
    onDismiss: () -> Unit,
) {
    if (!visible) return

    val aiState by aiViewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Chat, 1 = Puntada IA

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val cardShape = RoundedCornerShape(16.dp)
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 580.dp)
                .fillMaxHeight(0.86f)
                .testTag("gemini_assistant_dialog"),
            shape = cardShape,
            color = Color.Transparent,
            shadowElevation = 20.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(cardShape)
                    .background(StudioSurfaceElevated)
                    .border(1.dp, StudioBorderAccent, cardShape),
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CadPanelBrush)
                        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(PhotonMagentaContainer)
                                .border(1.dp, PhotonFuchsia, RoundedCornerShape(9.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = PhotonFuchsia,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "Asistente IA · Santoni",
                                style = MaterialTheme.typography.titleMedium,
                                color = StudioOnSurface,
                            )
                            Text(
                                text = "${studioState.canvasWidth}×${studioState.canvasHeight} · ${studioState.paletteMode.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PhotonCyan,
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (activeTab == 0 && aiState.messages.isNotEmpty()) {
                            IconButton(
                                onClick = { aiViewModel.clearConversation() },
                                modifier = Modifier.testTag("btn_ai_clear_chat"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteSweep,
                                    contentDescription = "Limpiar chat",
                                    tint = StudioOnSurfaceMuted,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("btn_ai_close"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Cerrar asistente",
                                tint = StudioOnSurfaceMuted,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                // 2-Tab Selector: Chat vs Puntada IA
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioSurface)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AssistantTabPill(
                        label = "Chat + Visión BMP",
                        icon = Icons.Filled.AutoAwesome,
                        selected = activeTab == 0,
                        accent = PhotonFuchsia,
                        testTag = "tab_ai_chat",
                        modifier = Modifier.weight(1f),
                        onClick = { activeTab = 0 },
                    )
                    AssistantTabPill(
                        label = "Crear Puntada IA",
                        icon = Icons.Filled.GridView,
                        selected = activeTab == 1,
                        accent = PhotonEmerald,
                        testTag = "tab_ai_pattern",
                        modifier = Modifier.weight(1f),
                        onClick = { activeTab = 1 },
                    )
                }

                HorizontalDivider(color = StudioBorderSubtle)

                if (activeTab == 0) {
                    GeminiChatTab(
                        aiState = aiState,
                        onToggleIncludeCanvas = { aiViewModel.setIncludeCanvasByDefault(it) },
                        onSendPrompt = { promptText, attachCanvas ->
                            scope.launch {
                                val snapshot = if (attachCanvas) {
                                    studioViewModel.captureCanvasPreviewBitmap(maxDim = 896)
                                } else {
                                    null
                                }
                                val contextStr = studioViewModel.buildAiWorkspaceContext()
                                aiViewModel.sendChatMessage(
                                    userPrompt = promptText,
                                    workspaceContext = contextStr,
                                    canvasSnapshot = snapshot,
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    GeminiPatternGeneratorTab(
                        studioState = studioState,
                        studioViewModel = studioViewModel,
                        patternState = aiState.patternGenState,
                        onGenerate = { desc, size ->
                            aiViewModel.generateStitchPattern(desc, size, size)
                        },
                        onSaveAndUse = { generated ->
                            studioViewModel.saveAndActivateAiPattern(
                                name = generated.name,
                                width = generated.width,
                                height = generated.height,
                                cells = generated.cells,
                            )
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun AssistantTabPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(9.dp)
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.18f) else StudioBackground)
            .border(1.dp, if (selected) accent else StudioBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) accent else StudioOnSurfaceMuted,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) StudioOnSurface else StudioOnSurfaceMuted,
            maxLines = 1,
        )
    }
}

@Composable
private fun GeminiChatTab(
    aiState: com.example.ai.GeminiAssistantUiState,
    onToggleIncludeCanvas: (Boolean) -> Unit,
    onSendPrompt: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val isBusy = aiState.chatStatus is ChatStatus.Loading || aiState.chatStatus is ChatStatus.Streaming

    LaunchedEffect(aiState.messages.size, aiState.chatStatus) {
        val total = aiState.messages.size + if (aiState.chatStatus !is ChatStatus.Idle) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Quick action chips row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for ((idx, pair) in QUICK_CHAT_PROMPTS.withIndex()) {
                val (label, prompt) = pair
                val shape = RoundedCornerShape(8.dp)
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("btn_ai_quick_$idx")
                        .clip(shape)
                        .background(PhotonCyanContainer.copy(alpha = 0.7f))
                        .border(1.dp, PhotonCyan.copy(alpha = 0.65f), shape)
                        .clickable(enabled = !isBusy) {
                            onSendPrompt(prompt, idx == 0 || aiState.includeCanvasByDefault)
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = StudioOnSurface,
                        maxLines = 1,
                    )
                }
            }
        }

        // Chat message stream
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (aiState.messages.isEmpty() && aiState.chatStatus is ChatStatus.Idle) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 22.dp, horizontal = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = PhotonFuchsia,
                            modifier = Modifier.size(34.dp),
                        )
                        Text(
                            text = "Tu copiloto Santoni en tiempo real",
                            style = MaterialTheme.typography.titleMedium,
                            color = StudioOnSurface,
                        )
                        Text(
                            text = "Puedo ver tu BMP actual, ayudarte con cortes, simetría, protección de colores o crear puntadas nuevas en la pestaña «Crear Puntada IA».",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioOnSurfaceMuted,
                        )
                    }
                }
            }

            items(aiState.messages, key = { it.id }) { msg ->
                ChatMessageBubble(msg)
            }

            when (val status = aiState.chatStatus) {
                is ChatStatus.Loading -> {
                    item(key = "loading_row") {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(StudioSurface)
                                .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(
                                color = PhotonFuchsia,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Analizando con Gemini...",
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioOnSurfaceMuted,
                            )
                        }
                    }
                }
                is ChatStatus.Streaming -> {
                    item(key = "streaming_row") {
                        ChatMessageBubble(
                            AssistantChatMessage(
                                id = "streaming",
                                isUser = false,
                                text = status.partialText,
                            )
                        )
                    }
                }
                is ChatStatus.Error -> {
                    item(key = "error_row") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(PhotonRose.copy(alpha = 0.14f))
                                .border(1.dp, PhotonRose.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = null,
                                tint = PhotonRose,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = status.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioOnSurface,
                            )
                        }
                    }
                }
                ChatStatus.Idle -> Unit
            }
        }

        HorizontalDivider(color = StudioBorderSubtle)

        // Include Canvas Vision Toggle + Prompt Input Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioSurface)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val chipShape = RoundedCornerShape(7.dp)
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("btn_ai_toggle_vision")
                        .clip(chipShape)
                        .background(
                            if (aiState.includeCanvasByDefault) PhotonEmeraldContainer else StudioBackground
                        )
                        .border(
                            1.dp,
                            if (aiState.includeCanvasByDefault) PhotonEmerald else StudioBorder,
                            chipShape,
                        )
                        .clickable { onToggleIncludeCanvas(!aiState.includeCanvasByDefault) }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Image,
                        contentDescription = null,
                        tint = if (aiState.includeCanvasByDefault) PhotonEmerald else StudioOnSurfaceMuted,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = if (aiState.includeCanvasByDefault) "Enviar vista del lienzo: SÍ" else "Solo texto (sin imagen)",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (aiState.includeCanvasByDefault) StudioOnSurface else StudioOnSurfaceMuted,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = "Pregúntale a Gemini sobre tu BMP...",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioOnSurfaceSubtle,
                        )
                    },
                    singleLine = false,
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PhotonFuchsia,
                        unfocusedBorderColor = StudioBorder,
                        focusedTextColor = StudioOnSurface,
                        unfocusedTextColor = StudioOnSurface,
                        focusedContainerColor = StudioBackground,
                        unfocusedContainerColor = StudioBackground,
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_ai_chat"),
                )

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("btn_ai_send")
                        .clip(CircleShape)
                        .background(if (!isBusy && inputText.isNotBlank()) PhotonFuchsia else StudioBorder)
                        .clickable(enabled = !isBusy && inputText.isNotBlank()) {
                            val toSend = inputText
                            inputText = ""
                            onSendPrompt(toSend, aiState.includeCanvasByDefault)
                        }
                        .padding(12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Enviar mensaje",
                        tint = StudioOnPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(msg: AssistantChatMessage) {
    val align = if (msg.isUser) Alignment.End else Alignment.Start
    val bubbleShape = RoundedCornerShape(12.dp)
    val bg = if (msg.isUser) PhotonCyanContainer else StudioSurface
    val border = if (msg.isUser) PhotonCyan.copy(alpha = 0.65f) else StudioBorder

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = align,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .clip(bubbleShape)
                .background(bg)
                .border(1.dp, border, bubbleShape)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (msg.isUser && msg.includedCanvas) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Image,
                        contentDescription = null,
                        tint = PhotonEmerald,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = "Incluyó captura del BMP",
                        style = MaterialTheme.typography.labelSmall,
                        color = PhotonEmerald,
                    )
                }
            }
            Text(
                text = msg.text,
                style = MaterialTheme.typography.bodyMedium,
                color = StudioOnSurface,
            )
        }
    }
}

@Composable
private fun GeminiPatternGeneratorTab(
    studioState: StudioUiState,
    studioViewModel: StudioViewModel,
    patternState: PatternGenUiState,
    onGenerate: (String, Int) -> Unit,
    onSaveAndUse: (GeneratedStitchSuggestion) -> Unit,
    modifier: Modifier = Modifier,
) {
    var prompt by remember { mutableStateOf("Rombo calado simétrico para costado deportivo") }
    var selectedSize by remember { mutableIntStateOf(8) }
    val isLoading = patternState is PatternGenUiState.Loading

    val c1Color = PhotonPalette.rgbColorFromPalette(studioViewModel.palette, studioState.patternColor1Idx)
    val c2Color = PhotonPalette.rgbColorFromPalette(studioViewModel.palette, studioState.patternColor2Idx)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Describe la puntada que necesitas y Gemini creará una matriz exacta lista para tus Contenedores de Patterns.",
            style = MaterialTheme.typography.bodySmall,
            color = StudioOnSurfaceMuted,
        )

        // Grid Size Selector (4x4, 6x6, 8x8, 12x12, 16x16)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "TAMAÑO:",
                style = MaterialTheme.typography.labelSmall,
                color = PhotonCyan,
            )
            for (sz in PATTERN_SIZES) {
                val sel = selectedSize == sz
                val shape = RoundedCornerShape(8.dp)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("btn_ai_pat_size_$sz")
                        .clip(shape)
                        .background(if (sel) PhotonEmeraldContainer else StudioBackground)
                        .border(1.dp, if (sel) PhotonEmerald else StudioBorder, shape)
                        .clickable { selectedSize = sz }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${sz}×${sz}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (sel) StudioOnSurface else StudioOnSurfaceMuted,
                    )
                }
            }
        }

        // Preset idea chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (preset in PATTERN_PRESET_PROMPTS) {
                val shape = RoundedCornerShape(7.dp)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(shape)
                        .background(StudioBackground)
                        .border(1.dp, StudioBorder, shape)
                        .clickable { prompt = preset }
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = preset,
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioOnSurfaceMuted,
                    )
                }
            }
        }

        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            label = { Text("Descripción de la puntada") },
            maxLines = 3,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PhotonEmerald,
                unfocusedBorderColor = StudioBorder,
                focusedTextColor = StudioOnSurface,
                unfocusedTextColor = StudioOnSurface,
                focusedContainerColor = StudioBackground,
                unfocusedContainerColor = StudioBackground,
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_ai_pattern_prompt"),
        )

        Button(
            onClick = { onGenerate(prompt, selectedSize) },
            enabled = !isLoading && prompt.isNotBlank(),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PhotonFuchsia,
                contentColor = StudioOnPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("btn_ai_generate_pattern"),
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = StudioOnPrimary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Generando matriz ${selectedSize}×${selectedSize}...")
            } else {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Generar puntada ${selectedSize}×${selectedSize} con Gemini")
            }
        }

        when (patternState) {
            is PatternGenUiState.Error -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(PhotonRose.copy(alpha = 0.14f))
                        .border(1.dp, PhotonRose.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = PhotonRose, modifier = Modifier.size(18.dp))
                    Text(patternState.message, style = MaterialTheme.typography.bodySmall, color = StudioOnSurface)
                }
            }
            is PatternGenUiState.Success -> {
                val gen = patternState.pattern
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, PhotonEmerald.copy(alpha = 0.8f)),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            // Live 2x2 tiled pixel preview of the AI-generated stitch!
                            Canvas(
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, StudioBorderAccent, RoundedCornerShape(8.dp)),
                            ) {
                                val tileReps = 2
                                val cols = gen.width * tileReps
                                val rows = gen.height * tileReps
                                val cw = size.width / cols
                                val ch = size.height / rows
                                for (ry in 0 until rows) {
                                    val sy = ry % gen.height
                                    for (rx in 0 until cols) {
                                        val sx = rx % gen.width
                                        val bit = gen.cells[sy * gen.width + sx].toInt() != 0
                                        drawRect(
                                            color = if (bit) c1Color else c2Color,
                                            topLeft = Offset(rx * cw, ry * ch),
                                            size = Size(cw + 0.5f, ch + 0.5f),
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "${gen.name} (${gen.width}×${gen.height})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PhotonEmerald,
                                )
                                Text(
                                    text = gen.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StudioOnSurfaceMuted,
                                )
                                Text(
                                    text = "Vista repetida 2×2 con tus colores activos",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PhotonAmber,
                                )
                            }
                        }

                        Button(
                            onClick = { onSaveAndUse(gen) },
                            shape = RoundedCornerShape(9.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PhotonEmerald,
                                contentColor = StudioOnPrimary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_ai_save_pattern"),
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Guardar en Patterns y activar")
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}
