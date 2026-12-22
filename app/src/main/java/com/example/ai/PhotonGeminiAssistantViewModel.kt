package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "PhotonGeminiVM"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AssistantChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val includedCanvas: Boolean = false,
)

data class GeneratedStitchSuggestion(
    val name: String,
    val description: String,
    val width: Int,
    val height: Int,
    val cells: ByteArray,
)

sealed interface PatternGenUiState {
    data object Idle : PatternGenUiState
    data object Loading : PatternGenUiState
    data class Success(val pattern: GeneratedStitchSuggestion) : PatternGenUiState
    data class Error(val message: String) : PatternGenUiState
}

sealed interface ChatStatus {
    data object Idle : ChatStatus
    data object Loading : ChatStatus
    data class Streaming(val partialText: String) : ChatStatus
    data class Error(val message: String) : ChatStatus
}

data class GeminiAssistantUiState(
    val messages: List<AssistantChatMessage> = emptyList(),
    val chatStatus: ChatStatus = ChatStatus.Idle,
    val includeCanvasByDefault: Boolean = true,
    val patternGenState: PatternGenUiState = PatternGenUiState.Idle,
)

/**
 * Firebase AI Logic ViewModel powering the in-app Gemini assistant for Photon BMP (Santoni TOP2/EVO).
 * - Uses gemini-4-hydrogen (ThinkingLevel.LOW) with automatic split-timeout failover to
 *   gemini-3.5-flash-lite (ThinkingLevel.MINIMAL).
 * - Supports multimodal canvas inspection, streaming multi-turn Spanish chat, and structured JSON
 *   stitch pattern generation ready to save directly into Pattern Containers.
 */
class PhotonGeminiAssistantViewModel : ViewModel() {

    private val chatSystemInstruction = content {
        text(
            """
            Eres el asistente experto integrado dentro de Photon BMP, un editor nativo de archivos BMP indexados de 8 bits para máquinas tejedoras circulares seamless Santoni TOP2 y EVO.
            Responde SIEMPRE en español claro, directo y práctico (sin rodeos largos).
            Dominas:
            1. Programación de prendas seamless Santoni TOP2 / EVO: distribución de agujas (X) y pasadas (Y), colores técnicos indexados (como Fondo idx 11, Rojo idx 3, Azul idx 12, Verde idx 6, Blanco idx 5, Negro idx 1, etc.), simetría de cara 360|360 y cilindro 720|720, densidad de calados, mallas, ribs y cortes anatómicos.
            2. Todas las herramientas reales de Photon BMP:
               - Botón flotante movible (se fija en borde izquierdo o superior como nav bar): Seleccionar, Sel. Área, Mover Vista, Curva Bézier, Línea V6, Trazo Libre, Rectángulo, Relleno Área y Gotero.
               - Selección de Área y «Área entera»: mover, rotar o hacer Espejo H/V crea una copia dejando el original intacto; dejar presionada el área 2 segundos activa Modo Corte para dejar transparente el espacio original. Tiene filtro «Solo #color» para hacer transparente todo excepto el corte y reflejarlo limpio al instante.
               - Protección de colores en la barra derecha fija (toque simple = color principal, doble toque o mantener = proteger color, proteger todos los activos o proteger todo menos uno).
               - Relleno por Área (respeta bordes y colores protegidos) y Relleno Color (reemplaza globalmente ese índice).
               - Contenedores de Patterns (4×4 hasta 64×64 y personalizados) con 2 colores dinámicos.
               - Importar encima (PNG/JPG/BMP) con transparencia por color y alineación píxel a píxel por Aguja/Pasada.
               - Rectángulo con extensión «A todo lo alto», «A todo lo ancho» y «Ambos».
            Cuando recibas una imagen del lienzo actual, observa los colores, cortes, simetría y estructura real que ves y da recomendaciones accionables paso a paso usando exactamente las funciones de Photon BMP.
            """.trimIndent()
        )
    }

    private val patternSystemInstruction = content {
        text(
            """
            Eres un diseñador experto de puntadas repetitivas (tileable knit stitch patterns) para máquinas circulares Santoni TOP2 y EVO.
            Devuelve SIEMPRE un JSON estricto con una cuadrícula binaria exacta del tamaño solicitado (ancho W × alto H).
            Cada fila en "rows" debe tener EXACTAMENTE W caracteres compuestos únicamente por '1' (puntada / Color 1) y '0' (fondo / Color 2), y debe haber EXACTAMENTE H filas.
            Diseña patrones limpios, equilibrados y visualmente claros que se repitan sin costuras (seamless tiling).
            Usa nombres y descripciones breves en español.
            """.trimIndent()
        )
    }

    private val stitchPatternSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Nombre corto de la puntada en español (2-4 palabras)"),
            "description" to Schema.string(description = "Breve explicación técnica de uso en prenda Santoni (1 frase)"),
            "rows" to Schema.array(
                items = Schema.string(description = "Fila binaria de longitud exacta W con '1' y '0'"),
                description = "Exactamente H filas formando la matriz repetible W×H",
            ),
        ),
    )

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = chatSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private fun createPatternModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = patternSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = stitchPatternSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val primaryChatModel by lazy { createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackChatModel by lazy { createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private val primaryPatternModel by lazy { createPatternModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackPatternModel by lazy { createPatternModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private val conversationHistory = mutableListOf<Content>()

    private val _uiState = MutableStateFlow(GeminiAssistantUiState())
    val uiState: StateFlow<GeminiAssistantUiState> = _uiState.asStateFlow()

    fun setIncludeCanvasByDefault(include: Boolean) {
        _uiState.update { it.copy(includeCanvasByDefault = include) }
    }

    fun clearConversation() {
        conversationHistory.clear()
        _uiState.update {
            it.copy(
                messages = emptyList(),
                chatStatus = ChatStatus.Idle,
            )
        }
    }

    fun sendChatMessage(
        userPrompt: String,
        workspaceContext: String,
        canvasSnapshot: Bitmap?,
    ) {
        val trimmed = userPrompt.trim()
        if (trimmed.isEmpty()) return
        if (_uiState.value.chatStatus is ChatStatus.Loading || _uiState.value.chatStatus is ChatStatus.Streaming) {
            return
        }

        val hasImage = canvasSnapshot != null
        val userMsg = AssistantChatMessage(
            isUser = true,
            text = trimmed,
            includedCanvas = hasImage,
        )
        _uiState.update {
            it.copy(
                messages = it.messages + userMsg,
                chatStatus = ChatStatus.Loading,
            )
        }

        val turnContent = content("user") {
            if (canvasSnapshot != null) {
                image(canvasSnapshot)
            }
            text("[Contexto actual de Photon BMP]\n$workspaceContext\n\n[Pregunta del usuario]\n$trimmed")
        }

        viewModelScope.launch {
            try {
                val replyText = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
                    _uiState.update { it.copy(chatStatus = ChatStatus.Loading) }
                    val chat = model.startChat(history = conversationHistory.toList())
                    val accumulated = StringBuilder()
                    chat.sendMessageStream(turnContent).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            _uiState.update {
                                it.copy(chatStatus = ChatStatus.Streaming(accumulated.toString()))
                            }
                        }
                    }
                    accumulated.toString().trim()
                }

                if (replyText.isNotBlank()) {
                    // Keep text-only summary in rolling history to keep subsequent turns fast and under payload limits
                    conversationHistory.add(content("user") { text(trimmed) })
                    conversationHistory.add(content("model") { text(replyText) })
                    if (conversationHistory.size > 16) {
                        conversationHistory.subList(0, 2).clear()
                    }
                    _uiState.update {
                        it.copy(
                            messages = it.messages + AssistantChatMessage(isUser = false, text = replyText),
                            chatStatus = ChatStatus.Idle,
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(chatStatus = ChatStatus.Error("Gemini devolvió una respuesta vacía. Intenta de nuevo."))
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out after fallback attempt", e)
                _uiState.update {
                    it.copy(chatStatus = ChatStatus.Error("La consulta tardó demasiado. Verifica tu conexión e intenta de nuevo."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat generation failed", e)
                _uiState.update {
                    it.copy(chatStatus = ChatStatus.Error(e.localizedMessage ?: "Error al conectar con Gemini."))
                }
            }
        }
    }

    fun generateStitchPattern(
        description: String,
        width: Int,
        height: Int,
    ) {
        val trimmed = description.trim()
        if (trimmed.isEmpty()) return
        if (_uiState.value.patternGenState is PatternGenUiState.Loading) return

        val safeW = width.coerceIn(4, 16)
        val safeH = height.coerceIn(4, 16)

        _uiState.update { it.copy(patternGenState = PatternGenUiState.Loading) }

        val prompt = """
            Diseña una puntada repetitiva (seamless) de exactamente $safeW columnas de ancho por $safeH filas de alto.
            Solicitud del diseñador: "$trimmed"
            Reglas estrictas:
            - "rows" debe contener exactamente $safeH cadenas.
            - Cada cadena debe tener exactamente $safeW caracteres usando solo '1' y '0'.
            - No dejes la cuadrícula completamente vacía ni completamente llena.
        """.trimIndent()

        viewModelScope.launch {
            try {
                val jsonString = runWithFallback(primaryPatternModel, fallbackPatternModel) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        buffer.append(chunk.text.orEmpty())
                    }
                    buffer.toString()
                }

                if (jsonString.isBlank()) {
                    _uiState.update {
                        it.copy(patternGenState = PatternGenUiState.Error("Gemini no devolvió datos de la puntada."))
                    }
                    return@launch
                }

                val parsed = parseStructuredStitchPattern(jsonString, safeW, safeH)
                _uiState.update {
                    it.copy(patternGenState = PatternGenUiState.Success(parsed))
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Pattern generation timed out after fallback", e)
                _uiState.update {
                    it.copy(patternGenState = PatternGenUiState.Error("Se agotó el tiempo generando la puntada. Intenta otra vez."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Structured pattern generation failed", e)
                _uiState.update {
                    it.copy(patternGenState = PatternGenUiState.Error(e.localizedMessage ?: "Error generando la puntada."))
                }
            }
        }
    }

    fun resetPatternGenerator() {
        _uiState.update { it.copy(patternGenState = PatternGenUiState.Idle) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    companion object {
        fun parseStructuredStitchPattern(
            rawJson: String,
            expectedW: Int,
            expectedH: Int,
        ): GeneratedStitchSuggestion {
            val json = JSONObject(rawJson)
            val name = json.optString("name", "Puntada IA").trim().ifEmpty { "Puntada IA" }
            val desc = json.optString("description", "Puntada generada para tejido Santoni.").trim()
            val rowsJson = json.getJSONArray("rows")
            val rows = (0 until rowsJson.length()).map { rowsJson.optString(it, "") }
            return buildCellsFromRows(name, desc, rows, expectedW, expectedH)
        }

        fun buildCellsFromRows(
            name: String,
            description: String,
            rows: List<String>,
            expectedW: Int,
            expectedH: Int,
        ): GeneratedStitchSuggestion {
            val cells = ByteArray(expectedW * expectedH)
            for (y in 0 until expectedH) {
                val rowStr = if (y < rows.size) {
                    rows[y].filter { it == '0' || it == '1' }
                } else {
                    ""
                }
                val rowOff = y * expectedW
                for (x in 0 until expectedW) {
                    val ch = if (rowStr.isNotEmpty()) rowStr[x % rowStr.length] else '0'
                    cells[rowOff + x] = if (ch == '1') 1 else 0
                }
            }
            return GeneratedStitchSuggestion(
                name = name.trim().ifEmpty { "Puntada IA" },
                description = description.trim(),
                width = expectedW,
                height = expectedH,
                cells = cells,
            )
        }
    }
}
