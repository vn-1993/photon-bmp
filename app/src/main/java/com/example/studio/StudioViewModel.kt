package com.example.studio

import android.Manifest
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.engine.AreaSelectionEngine
import com.example.engine.AreaSelectionRect
import com.example.engine.BmpCodec
import com.example.engine.BoxVectorObject
import com.example.engine.CanvasCropEngine
import com.example.engine.ClashCloseOptions
import com.example.engine.CleanupResult
import com.example.engine.CleanupViewMode
import com.example.engine.ConversionProfile
import com.example.engine.ConversionRepository
import com.example.engine.ContourEngine
import com.example.engine.CropBounds
import com.example.engine.CurveObj
import com.example.engine.DefaultPatterns
import com.example.engine.DejagOptions
import com.example.engine.DoubleMirrorSides
import com.example.engine.DrawTool
import com.example.engine.EdgeCleanupEngine
import com.example.engine.EdgeCleanupMode
import com.example.engine.EndpointJoint
import com.example.engine.EllipseObj
import com.example.engine.FreehandObj
import com.example.engine.HardRasterizer
import com.example.engine.ImageImportProcessor
import com.example.engine.ImageOverlayObj
import com.example.engine.IndexCleanup
import com.example.engine.KnitRemoveAxis
import com.example.engine.KnitRemoveMode
import com.example.engine.SdiDisFolders
import com.example.engine.LineObj
import com.example.engine.MirrorMode
import com.example.engine.PaletteMode
import com.example.engine.PatternContainer
import com.example.engine.PatternLibraryData
import com.example.engine.PatternLimits
import com.example.engine.PatternRepository
import com.example.engine.PatternViewMode
import com.example.engine.PhotonPalette
import com.example.engine.PreparedOverlayImport
import com.example.engine.RectObj
import com.example.engine.StitchPattern
import com.example.engine.StraightenHVOptions
import com.example.engine.TraceParams
import com.example.engine.TracePreset
import com.example.engine.TracePreviewMode
import com.example.engine.TriangleObj
import com.example.engine.Vec2
import com.example.engine.VectorGeometry
import com.example.engine.VectorObject
import com.example.engine.VectorPathObj
import com.example.engine.VectorTracerEngine
import com.example.i18n.AppLanguage
import com.example.i18n.AppTranslations
import com.example.i18n.LanguagePreferences
import com.example.library.GitHubLibraryManager
import com.example.library.GitHubTemplateItem
import com.example.library.LibraryCategory
import com.example.library.RecentWorksManager
import com.example.ui.theme.AppearancePreferences
import com.example.ui.theme.StudioAppearanceConfig
import com.example.update.GitHubUpdateManager
import com.example.update.UpdateCheckResult
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.roundToInt

private data class HistoryEntry(
    val label: String,
    val objects: List<VectorObject>,
    val selectedId: Int?,
    val baseIdxSnapshot: ByteArray?,
    val baseTransparentSnapshot: BooleanArray? = null,
    val selectedIds: Set<Int> = emptySet(),
    val endpointJoints: List<EndpointJoint> = emptyList(),
)

class StudioViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(
        StudioUiState(
            containers = DefaultPatterns.defaultContainers(),
            patterns = DefaultPatterns.starterPatterns(),
        )
    )
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    var palette: ByteArray = PhotonPalette.buildMasterPalette(null)
        private set
    private var baseIdx: ByteArray = ByteArray(0)
    private var baseTransparent: BooleanArray? = null
    private var backingBitmap: Bitmap? = null
    private var backingProtectedBitmap: Bitmap? = null
    private var patternRepository: PatternRepository? = null
    private var conversionRepository: ConversionRepository? = null
    private var conversionProfilesCache: List<ConversionProfile> = emptyList()
    private var repoLoaded: Boolean = false

    private var nextId: Int = 1
    private var nextGroupId: Int = 1
    private var nextJointId: Int = 1
    // Contorno (v6): buffer compuesto sobre el que trabaja el modal + generación anti-obsoleta
    private var contourBase: ByteArray? = null
    private var contourBaseTransparent: BooleanArray? = null
    private var contourGeneration: Int = 0
    // Limpieza nativa 1:1 (Limpiar Dentado + Auto-Cierre Choques 8S)
    private var cleanupBase: ByteArray? = null
    private var cleanupBaseTransparent: BooleanArray? = null
    private var cleanupLastResult: CleanupResult? = null
    private var cleanupGeneration: Int = 0
    // Vectorización estilo CorelDRAW PowerTRACE
    private var vectorizeOriginalBitmap: Bitmap? = null
    private var vectorizeGeneration: Int = 0
    // Actualizaciones vía GitHub Releases
    private var hasCheckedStartupUpdate: Boolean = false
    private var updateDownloadJob: Job? = null
    // Biblioteca de plantillas GitHub (SDI / DIS / PAT)
    private var hasLoadedLibraryOnce: Boolean = false
    private val history = ArrayList<HistoryEntry>(40)
    private var historyPos: Int = -1
    private var hasAutoFitted: Boolean = false
    private var toastJob: Job? = null
    private var draftStartJoinCandidate: CurveJoinState? = null
    private var queuedSecondJoinCandidate: CurveJoinState? = null

    init {
        createBlankCanvas(
            width = 1440,
            height = 4360,
            fillIdx = 11,
            name = "lienzo_santoni",
            withStarterBands = true,
            announce = "Listo · Herramientas abajo y paleta fija a la derecha",
        )
    }

    fun ensurePatternRepositoryLoaded(context: Context) {
        if (repoLoaded) return
        repoLoaded = true
        val savedLang = LanguagePreferences.load(context.applicationContext)
        val effLang = AppLanguage.resolveEffective(savedLang)
        val savedAppearance = AppearancePreferences.load(context.applicationContext)
        _uiState.update {
            it.copy(
                selectedLanguage = savedLang,
                effectiveLanguage = effLang,
                appearance = savedAppearance,
            )
        }
        val repo = PatternRepository(context.applicationContext)
        patternRepository = repo
        val convRepo = ConversionRepository(context.applicationContext)
        conversionRepository = convRepo
        viewModelScope.launch {
            val data = withContext(Dispatchers.IO) { repo.load() }
            conversionProfilesCache = withContext(Dispatchers.IO) { convRepo.load() }
            _uiState.update {
                it.copy(
                    containers = data.containers,
                    patterns = data.patterns,
                    patternViewMode = data.viewMode,
                )
            }
        }
    }

    private fun persistPatternLibrary() {
        val repo = patternRepository ?: return
        val st = _uiState.value
        val snapshot = PatternLibraryData(
            containers = st.containers,
            patterns = st.patterns,
            viewMode = st.patternViewMode,
        )
        viewModelScope.launch(Dispatchers.IO) {
            repo.save(snapshot)
        }
    }

    fun getPixelIndexAt(ix: Float, iy: Float): Int? {
        val st = _uiState.value
        val x = ix.roundToInt()
        val y = iy.roundToInt()
        if (x !in 0 until st.canvasWidth || y !in 0 until st.canvasHeight) return null
        val pos = y * st.canvasWidth + x
        if (pos !in baseIdx.indices) return null
        return baseIdx[pos].toInt() and 0xFF
    }

    fun onViewportSized(width: Float, height: Float) {
        if (width <= 0f || height <= 0f) return
        val prev = _uiState.value
        val changed = abs(prev.viewportWidth - width) > 1f || abs(prev.viewportHeight - height) > 1f
        if (!changed) return
        _uiState.update { it.copy(viewportWidth = width, viewportHeight = height) }
        if (!hasAutoFitted && prev.baseBitmap != null) {
            hasAutoFitted = true
            fitToScreen()
        }
    }

    // =========================================================================
    // BASE BMP CREATION / OPEN / EXPORT
    // =========================================================================
    fun createBlankCanvas(
        width: Int,
        height: Int,
        fillIdx: Int = 11,
        name: String = "nuevo_${width}x${height}",
        withStarterBands: Boolean = false,
        announce: String? = "Lienzo limpio ${width}×${height} creado",
    ) {
        val safeW = width.coerceIn(64, 4096)
        val safeH = height.coerceIn(64, 8000)
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, showNewDialog = false) }
            val result = withContext(Dispatchers.Default) {
                val pal = PhotonPalette.buildMasterPalette(null)
                val buf = ByteArray(safeW * safeH) { fillIdx.toByte() }
                if (withStarterBands) {
                    val cuffH = (safeH * 0.042f).roundToInt()
                    for (y in (safeH - cuffH) until safeH) {
                        val row = y * safeW
                        for (x in 0 until safeW) buf[row + x] = 12
                    }
                    val topH = (safeH * 0.025f).roundToInt()
                    for (y in 0 until topH) {
                        val row = y * safeW
                        for (x in 0 until safeW) buf[row + x] = 6
                    }
                }
                val bmp = BmpCodec.indicesToBitmap(buf, safeW, safeH, pal)
                Triple(pal, buf, bmp)
            }
            palette = result.first
            baseIdx = result.second
            baseTransparent = null
            val oldBmp = backingBitmap
            val oldMask = backingProtectedBitmap
            backingBitmap = result.third
            backingProtectedBitmap = null
            nextId = 1
            nextGroupId = 1
            nextJointId = 1
            history.clear()
            historyPos = -1

            _uiState.update {
                it.copy(
                    fileName = name,
                    canvasWidth = safeW,
                    canvasHeight = safeH,
                    baseBitmap = result.third.asImageBitmap(),
                    protectedMaskBitmap = null,
                    protectedColors = emptySet(),
                    objects = emptyList(),
                    draftObject = null,
                    selectedId = null,
                    selectedIds = emptySet(),
                    endpointJoints = emptyList(),
                    pendingConfirmObjectId = null,
                    pendingCurveJoin = null,
                    pinnedCurveHandleIds = emptySet(),
                    disconnectJointCandidates = null,
                    areaSelection = null,
                    draftAreaRect = null,
                    areaTargetMode = AreaTargetMode.BASE_CANVAS,
                    areaDetectedLayerIds = emptyList(),
                    hasTransparentCutouts = false,
                    isBusy = false,
                )
            }
            oldBmp?.recycle()
            oldMask?.recycle()
            pushHistory("Inicio", includeBase = true)
            if (_uiState.value.viewportWidth > 0f && _uiState.value.viewportHeight > 0f) {
                hasAutoFitted = true
                fitToScreen()
            } else {
                hasAutoFitted = false
            }
            if (announce != null) showToast(announce, 3200)
        }
    }

    fun loadImageFromUri(contentResolver: ContentResolver, uri: Uri, appContext: Context? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, topDrawerOpen = false) }
            val loaded = withContext(Dispatchers.IO) {
                try {
                    val displayName = resolveDisplayName(contentResolver, uri)
                        ?.substringBeforeLast('.')
                        ?.takeIf { it.isNotBlank() }
                        ?: "patron_santoni"
                    val rawBytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: return@withContext null
                    val decoded = BmpCodec.decodeImageBytes(rawBytes) ?: return@withContext null
                    val bmp = BmpCodec.indicesToBitmap(
                        decoded.indices,
                        decoded.width,
                        decoded.height,
                        decoded.palette,
                    )
                    Triple(displayName, decoded, bmp)
                } catch (_: Throwable) {
                    null
                }
            }

            if (loaded == null) {
                _uiState.update { it.copy(isBusy = false) }
                showToast("No se pudo leer el archivo BMP o imagen")
                return@launch
            }

            val (baseName, decoded, bmp) = loaded
            palette = decoded.palette
            baseIdx = decoded.indices
            baseTransparent = null
            val oldBmp = backingBitmap
            val oldMask = backingProtectedBitmap
            backingBitmap = bmp
            backingProtectedBitmap = null
            nextId = 1
            nextGroupId = 1
            nextJointId = 1
            history.clear()
            historyPos = -1

            _uiState.update {
                it.copy(
                    fileName = baseName,
                    canvasWidth = decoded.width,
                    canvasHeight = decoded.height,
                    baseBitmap = bmp.asImageBitmap(),
                    protectedMaskBitmap = null,
                    protectedColors = emptySet(),
                    objects = emptyList(),
                    draftObject = null,
                    selectedId = null,
                    selectedIds = emptySet(),
                    endpointJoints = emptyList(),
                    pendingConfirmObjectId = null,
                    pendingCurveJoin = null,
                    pinnedCurveHandleIds = emptySet(),
                    disconnectJointCandidates = null,
                    areaSelection = null,
                    draftAreaRect = null,
                    areaTargetMode = AreaTargetMode.BASE_CANVAS,
                    areaDetectedLayerIds = emptyList(),
                    hasTransparentCutouts = false,
                    showHomeScreen = false,
                    hasEnteredStudio = true,
                    isBusy = false,
                )
            }
            oldBmp?.recycle()
            oldMask?.recycle()
            if (appContext != null) {
                val ctxCopy = appContext.applicationContext
                viewModelScope.launch(Dispatchers.IO) {
                    RecentWorksManager.record(
                        context = ctxCopy,
                        name = baseName,
                        width = decoded.width,
                        height = decoded.height,
                        bitmap = bmp,
                        uriString = uri.toString(),
                    )
                }
            }
            pushHistory("Abrir BMP", includeBase = true)
            fitToScreen()
            val modeTag = if (decoded.isNative8Bit) "8-bit exacto" else "cuantizado TOP2/EVO"
            showToast("Cargado ${decoded.width}×${decoded.height} · $modeTag", 3400)
        }
    }

    fun exportPhotonBmpToUri(
        contentResolver: ContentResolver,
        uri: Uri,
        compressedRle8: Boolean = false,
    ) {
        val st = _uiState.value
        val w = st.canvasWidth
        val h = st.canvasHeight
        val objectsCopy = st.objects
        val protectedCopy = st.protectedColors
        val baseCopy = baseIdx.copyOf()
        val palCopy = palette.copyOf()

        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, topDrawerOpen = false) }
            showToast(
                if (compressedRle8) "Comprimiendo BMP 8-bit sin pérdida (RLE8)…"
                else "Generando BMP 8-bit indexado para Photon…",
                1800,
            )

            val result = withContext(Dispatchers.IO) {
                try {
                    val merged = HardRasterizer.rasterizeAllToIndexBuffer(
                        baseIdx = baseCopy,
                        width = w,
                        height = h,
                        objects = objectsCopy,
                        protectedColors = protectedCopy,
                    )
                    val used = BooleanArray(256)
                    var uniqueCount = 0
                    var usesEvo = false
                    for (b in merged) {
                        val ci = b.toInt() and 0xFF
                        if (!used[ci]) {
                            used[ci] = true
                            uniqueCount++
                            if (PhotonPalette.colorForIndexOrNull(ci)?.isEvo == true) {
                                usesEvo = true
                            }
                        }
                    }
                    var writtenBytes = ((w + 3) and 3.inv()) * h + 1078
                    contentResolver.openOutputStream(uri)?.use { out ->
                        if (compressedRle8) {
                            writtenBytes = BmpCodec.writeBmp8BitRle8(merged, w, h, palCopy, out)
                        } else {
                            BmpCodec.writeBmp8Bit(merged, w, h, palCopy, out)
                        }
                    } ?: return@withContext null
                    Triple(uniqueCount, usesEvo, writtenBytes)
                } catch (_: Throwable) {
                    null
                }
            }

            _uiState.update { it.copy(isBusy = false) }
            if (result == null) {
                showToast("Error al guardar el archivo BMP")
            } else {
                val (colorCount, usesEvo, bytes) = result
                val compat = if (usesEvo || colorCount > 21) "Requiere EVO" else "Compatible TOP2"
                val sizeStr = GitHubLibraryManager.formatSize(bytes.toLong())
                val modeTag = if (compressedRle8) "RLE8 $sizeStr" else sizeStr
                showToast("Guardado ${w}×${h} · $colorCount col · $modeTag · $compat", 4400)
            }
        }
    }

    fun suggestedExportFileName(compressedRle8: Boolean = false): String =
        if (compressedRle8) "${_uiState.value.fileName}_rle8.bmp"
        else "${_uiState.value.fileName}_photon_editado.bmp"

    /**
     * Exporta una puntada (StitchPattern) como archivo `.bmp` 8-bit indexado exacto para descargar o compartir.
     */
    fun exportPatternBmpToUri(
        contentResolver: ContentResolver,
        uri: Uri,
        pattern: StitchPattern,
        color1Idx: Int,
        color2Idx: Int,
    ) {
        val palSnap = palette.copyOf()
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val ok = withContext(Dispatchers.IO) {
                try {
                    val pw = pattern.width.coerceAtLeast(1)
                    val ph = pattern.height.coerceAtLeast(1)
                    val idxBuf = ByteArray(pw * ph)
                    for (y in 0 until ph) {
                        val rowOff = y * pw
                        for (x in 0 until pw) {
                            val ci = pattern.sampleColorIndex(x, y, color1Idx, color2Idx, transparentBg = false) ?: color2Idx
                            idxBuf[rowOff + x] = (ci and 0xFF).toByte()
                        }
                    }
                    contentResolver.openOutputStream(uri)?.use { out ->
                        BmpCodec.writeBmp8Bit(idxBuf, pw, ph, palSnap, out)
                    } ?: return@withContext false
                    true
                } catch (_: Throwable) {
                    false
                }
            }
            _uiState.update { it.copy(isBusy = false) }
            showToast(
                if (ok) "Puntada descargada: ${pattern.name}.bmp (${pattern.width}×${pattern.height})"
                else "No se pudo descargar la puntada",
                3200,
            )
        }
    }

    // =========================================================================
    // RECORTE DE LIENZO (CROP), SELECCIÓN EXACTA, APARIENCIA Y MENÚ DEL ESTUDIO
    // =========================================================================

    fun setShowStudioMenu(show: Boolean) {
        _uiState.update { it.copy(showStudioMenu = show) }
        if (show) {
            val st = _uiState.value
            val w = st.canvasWidth
            val h = st.canvasHeight
            if (w > 0 && h > 0 && baseIdx.size == w * h) {
                val comp = buildCompositeIndexBuffer(st)
                viewModelScope.launch {
                    val stats = withContext(Dispatchers.Default) {
                        CanvasCropEngine.analyzeCourseColors(comp, w, h)
                    }
                    _uiState.update { it.copy(courseColorStats = stats) }
                }
            }
        }
    }

    fun setShowAppearanceDialog(show: Boolean) {
        _uiState.update { it.copy(showAppearanceDialog = show) }
    }

    fun updateAppearance(
        context: Context,
        transform: (StudioAppearanceConfig) -> StudioAppearanceConfig,
    ) {
        val next = transform(_uiState.value.appearance)
        if (next == _uiState.value.appearance) return
        AppearancePreferences.save(context.applicationContext, next)
        _uiState.update { it.copy(appearance = next) }
    }

    fun openCropDialog(initialBounds: CropBounds? = null) {
        val st = _uiState.value
        val w = st.canvasWidth
        val h = st.canvasHeight
        if (w <= 1 || h <= 1 || baseIdx.isEmpty()) {
            showToast("No hay BMP cargado para recortar")
            return
        }
        val bounds = (initialBounds ?: CropBounds(0, 0, w, h)).coerced(w, h)
        _uiState.update { it.copy(cropBounds = bounds) }
    }

    fun dismissCropDialog() {
        _uiState.update { it.copy(cropBounds = null) }
    }

    fun updateCropBounds(bounds: CropBounds) {
        val st = _uiState.value
        _uiState.update { it.copy(cropBounds = bounds.coerced(st.canvasWidth, st.canvasHeight)) }
    }

    fun autoTrimCropBounds() {
        val st = _uiState.value
        val w = st.canvasWidth
        val h = st.canvasHeight
        if (w <= 1 || h <= 1 || baseIdx.isEmpty()) return
        val comp = buildCompositeIndexBuffer(st)
        viewModelScope.launch {
            val trimmed = withContext(Dispatchers.Default) {
                CanvasCropEngine.detectAutoTrimBounds(comp, w, h, paddingPx = 0)
            }
            _uiState.update { it.copy(cropBounds = trimmed) }
            showToast("Márgenes detectados: ${trimmed.width}×${trimmed.height} px", 2200)
        }
    }

    fun applyCropCanvas() {
        val st = _uiState.value
        val bounds = st.cropBounds ?: return
        val w = st.canvasWidth
        val h = st.canvasHeight
        val safe = bounds.coerced(w, h)
        val comp = buildCompositeIndexBuffer(st)
        val transSnap = baseTransparent?.copyOf()
        val palSnap = palette.copyOf()
        val protColors = st.protectedColors

        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, cropBounds = null) }
            val res = withContext(Dispatchers.Default) {
                val (croppedIdx, croppedTrans) = CanvasCropEngine.cropIndexBuffer(comp, w, h, safe, transSnap)
                val bmp = BmpCodec.indicesToBitmap(croppedIdx, safe.width, safe.height, palSnap, croppedTrans)
                Triple(croppedIdx, croppedTrans, bmp)
            }
            baseIdx = res.first
            baseTransparent = res.second
            val oldBmp = backingBitmap
            backingBitmap = res.third
            _uiState.update { s ->
                s.copy(
                    canvasWidth = safe.width,
                    canvasHeight = safe.height,
                    baseBitmap = res.third.asImageBitmap(),
                    objects = emptyList(),
                    selectedId = null,
                    pendingConfirmObjectId = null,
                    draftObject = null,
                    areaSelection = null,
                    draftAreaRect = null,
                    hasTransparentCutouts = res.second != null,
                    isBusy = false,
                )
            }
            oldBmp?.recycle()
            if (protColors.isNotEmpty()) rebuildProtectedMaskAsync(protColors)
            pushHistory("Recortar lienzo (${safe.width}×${safe.height})", includeBase = true)
            fitToScreen()
            showToast("Lienzo recortado a ${safe.width}×${safe.height} px", 3200)
        }
    }

    /** Devuelve el buffer compuesto actual (lienzo base + capas visibles) para el estudio Perfección. */
    fun buildCompositeIndexBufferForExport(): ByteArray {
        val st = _uiState.value
        return buildCompositeIndexBuffer(st).copyOf()
    }

    /** Aplica el resultado del estudio Perfección directamente sobre el lienzo base 8-bit exacto. */
    fun applyPerfectionResult(newIndices: ByteArray, newW: Int, newH: Int, changedPixels: Int) {
        if (newW <= 0 || newH <= 0 || newIndices.size != newW * newH) return
        val palSnap = palette.copyOf()
        val protColors = _uiState.value.protectedColors
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val bmp = withContext(Dispatchers.Default) {
                BmpCodec.indicesToBitmap(newIndices, newW, newH, palSnap, null)
            }
            baseIdx = newIndices.copyOf()
            baseTransparent = null
            val oldBmp = backingBitmap
            backingBitmap = bmp
            _uiState.update { s ->
                s.copy(
                    canvasWidth = newW,
                    canvasHeight = newH,
                    baseBitmap = bmp.asImageBitmap(),
                    objects = emptyList(),
                    selectedId = null,
                    pendingConfirmObjectId = null,
                    draftObject = null,
                    areaSelection = null,
                    draftAreaRect = null,
                    hasTransparentCutouts = false,
                    isBusy = false,
                )
            }
            oldBmp?.recycle()
            if (protColors.isNotEmpty()) rebuildProtectedMaskAsync(protColors)
            pushHistory("Perfección ($changedPixels px)", includeBase = true)
            fitToScreen()
            showToast("Perfección aplicada: $changedPixels px", 3200)
        }
    }

    /** Ajusta exactamente al píxel los 4 bordes de la selección de área activa (sin saltos al soltar el dedo). */
    fun setExactAreaSelectionBounds(left: Int, top: Int, right: Int, bottom: Int) {
        val st = _uiState.value
        val cur = st.areaSelection ?: return
        val l = left.coerceIn(0, (st.canvasWidth - 1).coerceAtLeast(0))
        val t = top.coerceIn(0, (st.canvasHeight - 1).coerceAtLeast(0))
        val r = right.coerceIn(l + 1, st.canvasWidth.coerceAtLeast(1))
        val b = bottom.coerceIn(t + 1, st.canvasHeight.coerceAtLeast(1))
        val newW = r - l
        val newH = b - t
        val comp = buildCompositeIndexBuffer(st)
        val counts = IntArray(256)
        for (yy in t until b) {
            val ro = yy * st.canvasWidth
            for (xx in l until r) counts[comp[ro + xx].toInt() and 0xFF]++
        }
        val detected = (0 until 256).filter { counts[it] > 0 }.sortedByDescending { counts[it] }.take(12)
        val updatedRect = cur.copy(
            x = l,
            y = t,
            width = newW,
            height = newH,
            detectedColors = detected,
            confirmed = false,
        )
        _uiState.update {
            it.copy(
                areaSelection = updatedRect,
                areaDetectedLayerIds = detectLayersForArea(st, updatedRect),
            )
        }
    }

    fun setExactAreaSelectionBoundsLive(left: Int, top: Int, right: Int, bottom: Int) {
        val st = _uiState.value
        val cur = st.areaSelection ?: return
        val l = left.coerceIn(0, (st.canvasWidth - 2).coerceAtLeast(0))
        val t = top.coerceIn(0, (st.canvasHeight - 2).coerceAtLeast(0))
        val r = right.coerceIn(l + 2, st.canvasWidth.coerceAtLeast(l + 2))
        val b = bottom.coerceIn(t + 2, st.canvasHeight.coerceAtLeast(t + 2))
        val newW = r - l
        val newH = b - t
        _uiState.update {
            it.copy(
                areaSelection = cur.copy(x = l, y = t, width = newW, height = newH, confirmed = false),
                measureText = "Área ${newW}×${newH}px",
            )
        }
    }

    fun moveAreaSelectionFrame(origRect: AreaSelectionRect, dx: Int, dy: Int) {
        val st = _uiState.value
        val maxX = (st.canvasWidth - origRect.width).coerceAtLeast(0)
        val maxY = (st.canvasHeight - origRect.height).coerceAtLeast(0)
        val nx = (origRect.x + dx).coerceIn(0, maxX)
        val ny = (origRect.y + dy).coerceIn(0, maxY)
        _uiState.update {
            it.copy(
                areaSelection = origRect.copy(x = nx, y = ny, confirmed = false),
                measureText = "Mover marco ($nx, $ny)",
            )
        }
    }

    fun finishMoveOrResizeAreaFrame() {
        val st = _uiState.value
        val cur = st.areaSelection ?: return
        val comp = buildCompositeIndexBuffer(st)
        val detected = AreaSelectionEngine.detectColorsInArea(
            compositeBuf = comp,
            canvasW = st.canvasWidth,
            canvasH = st.canvasHeight,
            rect = cur,
            transparentMask = baseTransparent,
        )
        val updated = cur.copy(detectedColors = detected, confirmed = false)
        val hitLayerIds = detectLayersForArea(st, updated)
        _uiState.update {
            it.copy(
                areaSelection = updated,
                areaDetectedLayerIds = hitLayerIds,
                measureText = null,
            )
        }
    }

    // =========================================================================
    // QUITAR PASADAS (Y) Y AGUJAS (X)
    // =========================================================================

    fun openRemoveCoursesNeedlesDialog(initialArea: AreaSelectionRect? = null) {
        val st = _uiState.value
        val w = st.canvasWidth
        val h = st.canvasHeight
        val ui = if (initialArea != null) {
            val pickCourses = initialArea.width >= w * 0.85f || initialArea.width >= initialArea.height
            if (pickCourses) {
                val maxRem = (h - 2).coerceAtLeast(0)
                RemoveKnitUiState(
                    axis = KnitRemoveAxis.COURSES_Y,
                    mode = KnitRemoveMode.CONTIGUOUS_RANGE,
                    start = initialArea.y.coerceIn(0, (h - 1).coerceAtLeast(0)),
                    endExclusive = initialArea.bottom.coerceIn(1, h),
                    count = initialArea.height.coerceIn(1, maxRem.coerceAtLeast(1)),
                )
            } else {
                val maxRem = (w - 2).coerceAtLeast(0)
                RemoveKnitUiState(
                    axis = KnitRemoveAxis.NEEDLES_X,
                    mode = KnitRemoveMode.CONTIGUOUS_RANGE,
                    start = initialArea.x.coerceIn(0, (w - 1).coerceAtLeast(0)),
                    endExclusive = initialArea.right.coerceIn(1, w),
                    count = initialArea.width.coerceIn(1, maxRem.coerceAtLeast(1)),
                )
            }
        } else {
            RemoveKnitUiState(
                axis = KnitRemoveAxis.COURSES_Y,
                mode = KnitRemoveMode.CONTIGUOUS_RANGE,
                start = (h / 2).coerceIn(0, (h - 1).coerceAtLeast(0)),
                endExclusive = h,
                count = minOf(20, (h - 2).coerceAtLeast(1)),
            )
        }
        _uiState.update { it.copy(removeKnitUi = ui, pickingAreaBgColor = false, pickingDoubleMirrorColor = false, doubleMirrorYRange = null) }
    }

    fun updateRemoveKnitUi(transform: (RemoveKnitUiState) -> RemoveKnitUiState) {
        _uiState.update { st ->
            val cur = st.removeKnitUi ?: return@update st
            st.copy(removeKnitUi = transform(cur))
        }
    }

    fun dismissRemoveCoursesNeedlesDialog() {
        _uiState.update { it.copy(removeKnitUi = null) }
    }

    suspend fun buildRemoveKnitPreviewBitmap(
        ui: RemoveKnitUiState,
        maxDim: Int = 360,
    ): Bitmap? {
        val st = _uiState.value
        val w = st.canvasWidth
        val h = st.canvasHeight
        if (w <= 0 || h <= 0) return null
        val comp = buildCompositeIndexBuffer(st).copyOf()
        val transSnap = baseTransparent?.copyOf()
        val palSnap = palette.copyOf()
        return withContext(Dispatchers.Default) {
            val res = CanvasCropEngine.removeCoursesOrNeedles(
                src = comp,
                srcW = w,
                srcH = h,
                axis = ui.axis,
                start = ui.start,
                endExclusive = ui.endExclusive,
                count = ui.count,
                mode = ui.mode,
                srcTransparent = transSnap,
            )
            val nw = res.newWidth.coerceAtLeast(1)
            val nh = res.newHeight.coerceAtLeast(1)
            val outW: Int
            val outH: Int
            if (nw <= maxDim && nh <= maxDim) {
                outW = nw; outH = nh
            } else if (nw >= nh) {
                outW = maxDim; outH = ((nh.toDouble() * maxDim) / nw).roundToInt().coerceIn(1, maxDim)
            } else {
                outH = maxDim; outW = ((nw.toDouble() * maxDim) / nh).roundToInt().coerceIn(1, maxDim)
            }
            val pixels = IntArray(outW * outH)
            for (y in 0 until outH) {
                val sy = ((y.toLong() * nh) / outH).toInt().coerceIn(0, nh - 1)
                val dstRow = y * outW
                val srcRow = sy * nw
                for (x in 0 until outW) {
                    val sx = ((x.toLong() * nw) / outW).toInt().coerceIn(0, nw - 1)
                    val sp = srcRow + sx
                    val isTrans = res.transparentMask != null && res.transparentMask[sp]
                    pixels[dstRow + x] = if (isTrans) {
                        0x00000000
                    } else {
                        val ci = res.indices[sp].toInt() and 0xFF
                        val po = ci * 3
                        val r = if (po + 2 < palSnap.size) palSnap[po].toInt() and 0xFF else 0
                        val g = if (po + 2 < palSnap.size) palSnap[po + 1].toInt() and 0xFF else 0
                        val b = if (po + 2 < palSnap.size) palSnap[po + 2].toInt() and 0xFF else 0
                        (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                    }
                }
            }
            Bitmap.createBitmap(pixels, outW, outH, Bitmap.Config.ARGB_8888)
        }
    }

    fun applyRemoveCoursesOrNeedles() {
        val st = _uiState.value
        val ui = st.removeKnitUi ?: return
        val w = st.canvasWidth
        val h = st.canvasHeight
        val comp = buildCompositeIndexBuffer(st)
        val transSnap = baseTransparent?.copyOf()
        val palSnap = palette.copyOf()
        val protColors = st.protectedColors

        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, removeKnitUi = null) }
            val result = withContext(Dispatchers.Default) {
                val r = CanvasCropEngine.removeCoursesOrNeedles(
                    src = comp,
                    srcW = w,
                    srcH = h,
                    axis = ui.axis,
                    start = ui.start,
                    endExclusive = ui.endExclusive,
                    count = ui.count,
                    mode = ui.mode,
                    srcTransparent = transSnap,
                )
                val bmp = BmpCodec.indicesToBitmap(r.indices, r.newWidth, r.newHeight, palSnap, r.transparentMask)
                r to bmp
            }
            val (res, bmp) = result
            if (res.removedCount <= 0) {
                bmp.recycle()
                _uiState.update { it.copy(isBusy = false) }
                showToast("No había pasadas o agujas para quitar")
                return@launch
            }
            baseIdx = res.indices
            baseTransparent = res.transparentMask
            val oldBmp = backingBitmap
            backingBitmap = bmp
            _uiState.update { s ->
                s.copy(
                    canvasWidth = res.newWidth,
                    canvasHeight = res.newHeight,
                    baseBitmap = bmp.asImageBitmap(),
                    objects = emptyList(),
                    selectedId = null,
                    selectedIds = emptySet(),
                    pendingConfirmObjectId = null,
                    draftObject = null,
                    areaSelection = null,
                    draftAreaRect = null,
                    pickingAreaBgColor = false,
                    pickingDoubleMirrorColor = false,
                    doubleMirrorYRange = null,
                    hasTransparentCutouts = res.transparentMask != null,
                    isBusy = false,
                )
            }
            oldBmp?.recycle()
            if (protColors.isNotEmpty()) rebuildProtectedMaskAsync(protColors)
            val axisLbl = if (ui.axis == KnitRemoveAxis.COURSES_Y) "pasadas" else "agujas"
            pushHistory("Quitar ${res.removedCount} $axisLbl (${res.newWidth}×${res.newHeight})", includeBase = true)
            fitToScreen()
            showToast("Lienzo: ${w}×${h} → ${res.newWidth}×${res.newHeight} (-${res.removedCount} $axisLbl)", 3600)
        }
    }

    // =========================================================================
    // CONVERSIÓN SDI → DIS (machote sólido → diseño de trabajo con puntadas)
    // =========================================================================

    fun conversionProfiles(): List<ConversionProfile> = conversionProfilesCache

    fun saveConversionProfile(name: String, map: Map<Int, String>) {
        val cleanName = name.trim()
        if (cleanName.isEmpty() || map.isEmpty()) return
        val next = conversionProfilesCache.filterNot {
            it.name.equals(cleanName, ignoreCase = true)
        } + ConversionProfile(name = cleanName, patternByColorIdx = LinkedHashMap(map))
        conversionProfilesCache = next
        val repo = conversionRepository ?: return
        viewModelScope.launch(Dispatchers.IO) { repo.save(next) }
    }

    fun deleteConversionProfile(name: String) {
        val next = conversionProfilesCache.filterNot { it.name == name }
        if (next.size == conversionProfilesCache.size) return
        conversionProfilesCache = next
        val repo = conversionRepository ?: return
        viewModelScope.launch(Dispatchers.IO) { repo.save(next) }
    }

    /** Índices de color distintos presentes en el lienzo ya aplanado (base + objetos), ordenados. */
    fun distinctCanvasColorIdxs(): List<Int> {
        val st = _uiState.value
        val buf = buildCompositeIndexBuffer(st)
        val seen = BooleanArray(256)
        for (b in buf) {
            seen[b.toInt() and 0xFF] = true
        }
        return (0..255).filter { seen[it] }
    }

    /** Codifica sincrónicamente el BMP 8-bit (estándar o RLE8) del lienzo actual (base + objetos) a bytes. */
    fun saveCurrentCanvasBmpBytes(compressedRle8: Boolean = false): ByteArray? {
        val st = _uiState.value
        return try {
            val merged = HardRasterizer.rasterizeAllToIndexBuffer(
                baseIdx = baseIdx,
                width = st.canvasWidth,
                height = st.canvasHeight,
                objects = st.objects,
                protectedColors = st.protectedColors,
            )
            val baos = ByteArrayOutputStream()
            if (compressedRle8) {
                BmpCodec.writeBmp8BitRle8(merged, st.canvasWidth, st.canvasHeight, palette, baos)
            } else {
                BmpCodec.writeBmp8Bit(merged, st.canvasWidth, st.canvasHeight, palette, baos)
            }
            baos.toByteArray()
        } catch (_: Throwable) {
            null
        }
    }

    /** Carga una imagen/BMP descargada desde la nube (Google Drive URL, WebDAV o GitHub) directamente en el lienzo. */
    fun loadImageFromBytes(
        displayName: String,
        rawBytes: ByteArray,
        appContext: Context? = null,
        sourceLabel: String = "Nube",
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, topDrawerOpen = false) }
            val safeName = displayName.substringBeforeLast('.').takeIf { it.isNotBlank() } ?: "diseno_nube"
            val loaded = withContext(Dispatchers.IO) {
                try {
                    val decoded = BmpCodec.decodeImageBytes(rawBytes) ?: return@withContext null
                    val bmp = BmpCodec.indicesToBitmap(
                        decoded.indices,
                        decoded.width,
                        decoded.height,
                        decoded.palette,
                    )
                    decoded to bmp
                } catch (_: Throwable) {
                    null
                }
            }
            if (loaded == null) {
                _uiState.update { it.copy(isBusy = false) }
                showToast("No se pudo abrir el archivo descargado")
                return@launch
            }
            val (decoded, bmp) = loaded
            palette = decoded.palette
            baseIdx = decoded.indices
            baseTransparent = null
            val oldBmp = backingBitmap
            val oldMask = backingProtectedBitmap
            backingBitmap = bmp
            backingProtectedBitmap = null
            nextId = 1
            nextGroupId = 1
            nextJointId = 1
            history.clear()
            historyPos = -1

            _uiState.update {
                it.copy(
                    fileName = safeName,
                    canvasWidth = decoded.width,
                    canvasHeight = decoded.height,
                    baseBitmap = bmp.asImageBitmap(),
                    protectedMaskBitmap = null,
                    protectedColors = emptySet(),
                    objects = emptyList(),
                    draftObject = null,
                    selectedId = null,
                    selectedIds = emptySet(),
                    endpointJoints = emptyList(),
                    pendingConfirmObjectId = null,
                    pendingCurveJoin = null,
                    pinnedCurveHandleIds = emptySet(),
                    disconnectJointCandidates = null,
                    areaSelection = null,
                    draftAreaRect = null,
                    areaTargetMode = AreaTargetMode.BASE_CANVAS,
                    areaDetectedLayerIds = emptyList(),
                    hasTransparentCutouts = false,
                    showHomeScreen = false,
                    hasEnteredStudio = true,
                    isBusy = false,
                )
            }
            oldBmp?.recycle()
            oldMask?.recycle()
            if (appContext != null) {
                val ctxCopy = appContext.applicationContext
                viewModelScope.launch(Dispatchers.IO) {
                    RecentWorksManager.record(
                        context = ctxCopy,
                        name = safeName,
                        width = decoded.width,
                        height = decoded.height,
                        bitmap = bmp,
                    )
                }
            }
            pushHistory("Abrir desde $sourceLabel", includeBase = true)
            fitToScreen()
            val modeTag = if (decoded.isNative8Bit) "8-bit exacto" else "cuantizado TOP2/EVO"
            showToast("$sourceLabel: ${decoded.width}×${decoded.height} · $modeTag", 3400)
        }
    }

    /** Exporta la biblioteca de Patterns al JSON compartido (100% compatible con Windows Desktop). */
    fun exportPatternLibraryJson(): String {
        val st = _uiState.value
        val root = org.json.JSONObject()
        root.put("viewMode", st.patternViewMode.name)
        val cArr = org.json.JSONArray()
        for (c in st.containers) {
            cArr.put(
                org.json.JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("width", c.width)
                    put("height", c.height)
                    put("isBuiltIn", c.isBuiltIn)
                }
            )
        }
        root.put("containers", cArr)
        val pArr = org.json.JSONArray()
        for (p in st.patterns) {
            pArr.put(
                org.json.JSONObject().apply {
                    put("id", p.id)
                    put("containerId", p.containerId)
                    put("name", p.name)
                    put("width", p.width)
                    put("height", p.height)
                    put("cells", android.util.Base64.encodeToString(p.cells, android.util.Base64.NO_WRAP))
                    put("isMultiColor", p.isMultiColor)
                    if (p.transparentMask != null) {
                        put("transparentMask", android.util.Base64.encodeToString(p.transparentMask, android.util.Base64.NO_WRAP))
                    }
                    if (p.defaultColor1Idx != null) put("defaultColor1Idx", p.defaultColor1Idx)
                    if (p.defaultColor2Idx != null) put("defaultColor2Idx", p.defaultColor2Idx)
                    put("savedTransparentBg", p.savedTransparentBg)
                }
            )
        }
        root.put("patterns", pArr)
        return root.toString()
    }

    /** Importa y fusiona Patterns desde JSON compartido (Windows ↔ Android). Devuelve la cantidad importada. */
    fun importPatternLibraryJson(context: Context, jsonText: String): Int {
        ensurePatternRepositoryLoaded(context)
        return runCatching {
            val root = org.json.JSONObject(jsonText)
            val st = _uiState.value
            val mergedContainers = st.containers.toMutableList()
            val cArr = root.optJSONArray("containers") ?: org.json.JSONArray()
            for (i in 0 until cArr.length()) {
                val obj = cArr.getJSONObject(i)
                val id = obj.optString("id").trim()
                val name = obj.optString("name").trim()
                val w = obj.optInt("width", 0)
                val h = obj.optInt("height", 0)
                if (id.isEmpty() || name.isEmpty() || w <= 0 || h <= 0) continue
                if (mergedContainers.none { it.id == id }) {
                    mergedContainers.add(
                        com.example.engine.PatternContainer(
                            id = id,
                            name = name,
                            width = w,
                            height = h,
                            isBuiltIn = obj.optBoolean("isBuiltIn", false),
                        )
                    )
                }
            }
            val mergedPatterns = st.patterns.toMutableList()
            val pArr = root.optJSONArray("patterns") ?: org.json.JSONArray()
            var count = 0
            for (i in 0 until pArr.length()) {
                val obj = pArr.getJSONObject(i)
                val id = obj.optString("id").trim()
                val cid = obj.optString("containerId").trim()
                val name = obj.optString("name").trim()
                val w = obj.optInt("width", 0)
                val h = obj.optInt("height", 0)
                val cellsStr = obj.optString("cells")
                if (id.isEmpty() || cid.isEmpty() || w <= 0 || h <= 0 || cellsStr.isEmpty()) continue
                if (id.startsWith("starter_")) continue
                val cells = android.util.Base64.decode(cellsStr, android.util.Base64.NO_WRAP)
                if (cells.size != w * h) continue
                val maskStr = obj.optString("transparentMask", "")
                val mask = if (maskStr.isNotEmpty()) android.util.Base64.decode(maskStr, android.util.Base64.NO_WRAP) else null
                val c1Raw = obj.optInt("defaultColor1Idx", -1)
                val c2Raw = obj.optInt("defaultColor2Idx", -1)
                val pat = com.example.engine.StitchPattern(
                    id = id,
                    containerId = cid,
                    name = name.ifEmpty { id },
                    width = w,
                    height = h,
                    cells = cells,
                    isMultiColor = obj.optBoolean("isMultiColor", false),
                    transparentMask = mask,
                    defaultColor1Idx = if (c1Raw in 0..255) c1Raw else null,
                    defaultColor2Idx = if (c2Raw in 0..255) c2Raw else null,
                    savedTransparentBg = obj.optBoolean("savedTransparentBg", false),
                )
                val idx = mergedPatterns.indexOfFirst { it.id == id }
                if (idx >= 0) mergedPatterns[idx] = pat else mergedPatterns.add(pat)
                count++
            }
            _uiState.update { it.copy(containers = mergedContainers, patterns = mergedPatterns) }
            persistPatternLibrary()
            count
        }.getOrDefault(0)
    }

    /**
     * Convierte el machote actual (SDI, colores sólidos) a diseño de trabajo (DIS):
     * cada color sólido con patrón asignado se rellena con ese patrón usando siempre
     * puntada Negro idx 1 sobre fondo Amarillo limón idx 4 (nunca transparente).
     * El resultado queda como nueva base y el nombre del archivo gana el sufijo "_dis".
     * [onConverted] se invoca al terminar con el nombre de archivo ya actualizado.
     */
    fun convertCurrentCanvasToDis(
        mapping: Map<Int, StitchPattern>,
        onConverted: ((String) -> Unit)? = null,
    ) {
        if (mapping.isEmpty()) {
            showToast("Elige al menos un patrón para convertir")
            return
        }
        val st = _uiState.value
        val w = st.canvasWidth
        val h = st.canvasHeight
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val converted = withContext(Dispatchers.Default) {
                val composite = buildCompositeIndexBuffer(st)
                val out = ByteArray(composite.size)
                for (y in 0 until h) {
                    val row = y * w
                    for (x in 0 until w) {
                        val pos = row + x
                        val c = composite[pos].toInt() and 0xFF
                        val pattern = mapping[c]
                        out[pos] = if (pattern != null) {
                            (pattern.sampleColorIndex(x, y, 1, 4, false) ?: c).toByte()
                        } else {
                            c.toByte()
                        }
                    }
                }
                out
            }
            val oldBmp = backingBitmap
            baseIdx = converted
            baseTransparent = null
            val bmp = BmpCodec.indicesToBitmap(converted, w, h, palette)
            backingBitmap = bmp
            val newName = if (st.fileName.endsWith("_dis")) st.fileName else "${st.fileName}_dis"
            _uiState.update {
                it.copy(
                    baseBitmap = bmp.asImageBitmap(),
                    objects = emptyList(),
                    selectedId = null,
                    pendingConfirmObjectId = null,
                    pendingCurveJoin = null,
                    pinnedCurveHandleIds = emptySet(),
                    draftObject = null,
                    areaSelection = null,
                    draftAreaRect = null,
                    hasTransparentCutouts = false,
                    fileName = newName,
                    isBusy = false,
                )
            }
            oldBmp?.recycle()
            if (st.protectedColors.isNotEmpty()) rebuildProtectedMaskAsync(st.protectedColors)
            pushHistory("Convertir SDI a DIS", includeBase = true)
            showToast("Convertido a DIS: ${mapping.size} colores con puntada", 3600)
            onConverted?.invoke(newName)
        }
    }

    // =========================================================================
    // COLOR PROTECTION & 2-SECOND HOLD MENU
    // =========================================================================
    fun openColorOptions(idx: Int) {
        _uiState.update { it.copy(colorOptionsTargetIdx = idx) }
    }

    fun dismissColorOptions() {
        _uiState.update { it.copy(colorOptionsTargetIdx = null) }
    }

    fun toggleProtectColor(idx: Int) {
        val cur = _uiState.value.protectedColors
        val next = if (idx in cur) cur - idx else cur + idx
        applyProtectedColors(next)
        val c = PhotonPalette.colorForIndex(idx)
        showToast(
            if (idx in next) "Color protegido: ${c.name} (idx $idx) — el contorno, el relleno y las limpiezas lo saltan"
            else "Protección quitada: ${c.name} (idx $idx) — ya se puede modificar"
        )
    }

    fun protectAllActiveColors() {
        val idxSnap = baseIdx.copyOf()
        viewModelScope.launch {
            val activeSet = withContext(Dispatchers.Default) {
                val present = BooleanArray(256)
                for (b in idxSnap) {
                    present[b.toInt() and 0xFF] = true
                }
                val result = LinkedHashSet<Int>()
                for (i in 0 until 256) {
                    if (present[i]) result.add(i)
                }
                result
            }
            if (activeSet.isEmpty()) {
                showToast("No hay colores activos en el BMP")
                return@launch
            }
            applyProtectedColors(activeSet)
            showToast("Protegidos los ${activeSet.size} colores activos del BMP: el contorno, el relleno y las limpiezas los saltan")
        }
    }

    fun unprotectSingleColor(idx: Int) {
        val cur = _uiState.value.protectedColors
        if (idx !in cur) return
        val next = cur - idx
        applyProtectedColors(next)
        val c = PhotonPalette.colorForIndex(idx)
        showToast("Protección quitada: ${c.name} (idx $idx) — ya se puede modificar")
    }

    fun protectAllExcept(idx: Int) {
        val idxSnap = baseIdx.copyOf()
        viewModelScope.launch {
            val activeSet = withContext(Dispatchers.Default) {
                val present = BooleanArray(256)
                for (b in idxSnap) {
                    present[b.toInt() and 0xFF] = true
                }
                val result = LinkedHashSet<Int>()
                for (i in 0 until 256) {
                    if (present[i] && i != idx) result.add(i)
                }
                result
            }
            applyProtectedColors(activeSet)
            val c = PhotonPalette.colorForIndex(idx)
            showToast("Todo protegido excepto ${c.name} (idx $idx): solo ese color se puede modificar")
        }
    }

    fun clearProtectedColors() {
        if (_uiState.value.protectedColors.isEmpty()) return
        applyProtectedColors(emptySet())
        showToast("Protección quitada a todos los colores: ya se puede modificar todo")
    }

    // =========================================================================
    // CONTORNO (v6; corregido en v7) — herramienta del botón flotante y modal
    // desde el menú del color. El borde del color OBJETIVO se pinta con OTRO
    // color (el color del contorno), nunca con el mismo.
    // =========================================================================

    /** Color de contorno por defecto: el color activo si sirve; si no, uno fijo distinto. */
    private fun defaultContourIdx(targetIdx: Int, activeIdx: Int): Int {
        if (activeIdx != targetIdx) return activeIdx
        for (cand in intArrayOf(3, 1, 9, 5, 12)) if (cand != targetIdx) return cand
        return if (targetIdx != 1) 1 else 3
    }

    /**
     * Herramienta «Contorno» del botón flotante: un toque en el lienzo elige el
     * color bajo el dedo (objetos primero, luego el BMP base, igual que el
     * gotero) como color OBJETIVO y abre el modal de contorno.
     */
    fun pickContourTargetAt(ix: Float, iy: Float) {
        val st = _uiState.value
        val x = ix.roundToInt()
        val y = iy.roundToInt()
        if (x !in 0 until st.canvasWidth || y !in 0 until st.canvasHeight) return
        val tol = 4f / max(0.05f, st.zoom)
        var foundIdx: Int? = null
        for (i in st.objects.lastIndex downTo 0) {
            val o = st.objects[i]
            if (!o.hidden && VectorGeometry.hitTestObject(o, x.toFloat(), y.toFloat(), tol, ignoreLocked = true)) {
                foundIdx = o.colorIdx
                break
            }
        }
        if (foundIdx == null) {
            foundIdx = getPixelIndexAt(x.toFloat(), y.toFloat())
        }
        if (foundIdx != null) {
            openContourDialog(foundIdx)
        } else {
            showToast("No se encontró ningún color ahí")
        }
    }

    /**
     * Abre el modal de contorno para [idx] (color objetivo): calcula los colores
     * vecinos que el contorno tocaría y genera el primer preview. La protección
     * dentro del modal arranca desde la protección global actual. El color del
     * contorno arranca en el color activo (si es distinto del objetivo).
     */
    fun openContourDialog(idx: Int) {
        val st = _uiState.value
        if (baseIdx.isEmpty()) {
            showToast("No hay BMP cargado")
            return
        }
        val w = st.canvasWidth
        val h = st.canvasHeight
        val composite = buildCompositeIndexBuffer(st)
        contourBase = composite
        contourBaseTransparent = baseTransparent?.copyOf()
        val gen = ++contourGeneration
        _uiState.update {
            it.copy(
                colorOptionsTargetIdx = null,
                contourUi = ContourUiState(
                    targetIdx = idx,
                    contourIdx = defaultContourIdx(idx, st.colorIdx),
                    protectedInModal = st.protectedColors,
                    thickness = 1,
                    working = true,
                ),
            )
        }
        viewModelScope.launch {
            val affected = withContext(Dispatchers.Default) {
                ContourEngine.affectedColors(composite, w, h, idx, defaultContourIdx(idx, st.colorIdx))
            }
            if (gen != contourGeneration) return@launch
            _uiState.update { s ->
                val cu = s.contourUi ?: return@update s
                if (cu.targetIdx != idx) return@update s
                s.copy(
                    contourUi = cu.copy(
                        affectedColors = affected.map { it.first },
                    )
                )
            }
            recomputeContourPreview()
        }
    }

    fun dismissContourDialog() {
        contourGeneration++
        contourBase = null
        contourBaseTransparent = null
        _uiState.update { it.copy(contourUi = null) }
    }

    /** Protege/desprotege un color afectado dentro del modal (y en la protección global). */
    fun toggleContourProtection(idx: Int) {
        val st = _uiState.value
        val cu = st.contourUi ?: return
        if (idx == cu.targetIdx || idx == cu.contourIdx) return
        val nextModal = if (idx in cu.protectedInModal) {
            cu.protectedInModal - idx
        } else {
            cu.protectedInModal + idx
        }
        _uiState.update { it.copy(contourUi = cu.copy(protectedInModal = nextModal)) }
        // Sincroniza con el sistema de protección existente (sin cerrar menús)
        val nextGlobal = if (idx in nextModal) {
            st.protectedColors + idx
        } else {
            st.protectedColors - idx
        }
        if (nextGlobal != st.protectedColors) {
            _uiState.update { it.copy(protectedColors = nextGlobal) }
            rebuildProtectedMaskAsync(nextGlobal)
        }
        val c = PhotonPalette.colorForIndex(idx)
        showToast(
            if (idx in nextModal) "Protegido del contorno: ${c.name} (idx $idx)"
            else "Sin protección: ${c.name} (idx $idx) SÍ se tocará"
        )
        recomputeContourPreview()
    }

    fun setContourThickness(thickness: Int) {
        val cu = _uiState.value.contourUi ?: return
        val t = thickness.coerceIn(1, 3)
        if (t == cu.thickness) return
        _uiState.update { it.copy(contourUi = cu.copy(thickness = t)) }
        recomputeContourPreview()
    }

    /**
     * v7: elige el COLOR DEL CONTORNO (con el que se pinta el borde). Debe ser
     * DISTINTO del color objetivo; si eligen el mismo, se avisa y no se cambia.
     */
    fun setContourColor(idx: Int) {
        val cu = _uiState.value.contourUi ?: return
        if (idx == cu.targetIdx) {
            showToast("El contorno se pinta con OTRO color: elige uno distinto al color objetivo")
            return
        }
        if (idx == cu.contourIdx) return
        _uiState.update { it.copy(contourUi = cu.copy(contourIdx = idx)) }
        val c = PhotonPalette.colorForIndex(idx)
        showToast("Color del contorno: ${c.name} (idx $idx)")
        recomputeContourPreview()
    }

    private fun recomputeContourPreview() {
        val st = _uiState.value
        val cu = st.contourUi ?: return
        val base = contourBase ?: return
        val w = st.canvasWidth
        val h = st.canvasHeight
        val palSnap = palette.copyOf()
        val transSnap = contourBaseTransparent
        val gen = ++contourGeneration
        _uiState.update { s ->
            val c = s.contourUi ?: return@update s
            s.copy(contourUi = c.copy(working = true))
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                val sim = ContourEngine.simulateContour(
                    src = base,
                    width = w,
                    height = h,
                    targetIdx = cu.targetIdx,
                    contourIdx = cu.contourIdx,
                    protectedColors = cu.protectedInModal,
                    thickness = cu.thickness,
                )
                val bmp = BmpCodec.indicesToBitmap(sim.indices, w, h, palSnap, transSnap)
                sim to bmp
            }
            if (gen != contourGeneration) {
                result.second.recycle()
                return@launch
            }
            _uiState.update { s ->
                val c = s.contourUi ?: return@update s
                if (c.targetIdx != cu.targetIdx) return@update s
                s.copy(
                    contourUi = c.copy(
                        previewBitmap = result.second.asImageBitmap(),
                        changedByColor = result.first.changedByColor,
                        totalChanged = result.first.totalChanged,
                        working = false,
                    )
                )
            }
        }
    }

    /** Aplica el contorno al lienzo (hornea el resultado como nueva base) y cierra el modal. */
    fun applyContour() {
        val st = _uiState.value
        val cu = st.contourUi ?: return
        val base = contourBase ?: return
        if (cu.working) return
        val w = st.canvasWidth
        val h = st.canvasHeight
        val palSnap = palette.copyOf()
        val protColors = st.protectedColors
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = withContext(Dispatchers.Default) {
                val sim = ContourEngine.simulateContour(
                    src = base,
                    width = w,
                    height = h,
                    targetIdx = cu.targetIdx,
                    contourIdx = cu.contourIdx,
                    protectedColors = cu.protectedInModal,
                    thickness = cu.thickness,
                )
                // Los píxeles nuevos del contorno dejan de ser «transparentes» si lo eran
                val nextTrans = contourBaseTransparent?.let { trans ->
                    val copy = trans.copyOf()
                    var any = false
                    for (i in sim.indices.indices) {
                        if (copy[i] && sim.indices[i] != base[i]) copy[i] = false
                        if (copy[i]) any = true
                    }
                    if (any) copy else null
                }
                val bmp = BmpCodec.indicesToBitmap(sim.indices, w, h, palSnap, nextTrans)
                Triple(sim, nextTrans, bmp)
            }
            baseIdx = result.first.indices
            baseTransparent = result.second
            val oldBmp = backingBitmap
            backingBitmap = result.third
            contourGeneration++
            contourBase = null
            contourBaseTransparent = null
            _uiState.update { s ->
                s.copy(
                    baseBitmap = result.third.asImageBitmap(),
                    objects = emptyList(),
                    selectedId = null,
                    pendingConfirmObjectId = null,
                    draftObject = null,
                    areaSelection = null,
                    draftAreaRect = null,
                    hasTransparentCutouts = result.second != null,
                    contourUi = null,
                    isBusy = false,
                )
            }
            oldBmp?.recycle()
            if (protColors.isNotEmpty()) rebuildProtectedMaskAsync(protColors)
            pushHistory("Contorno idx ${cu.targetIdx} con idx ${cu.contourIdx}", includeBase = true)
            showToast(
                "Contorno aplicado: ${result.first.totalChanged} píxeles de ${PhotonPalette.colorForIndex(cu.contourIdx).name} (idx ${cu.contourIdx}) alrededor de ${PhotonPalette.colorForIndex(cu.targetIdx).name} (idx ${cu.targetIdx})",
                3600,
            )
        }
    }

    // =========================================================================
    // LIMPIEZA NATIVA 1:1 (LIMPIAR DENTADO + AUTO-CIERRE CHOQUES 8 SISTEMAS)
    // =========================================================================

    fun openEdgeCleanupDialog(initialMode: EdgeCleanupMode = EdgeCleanupMode.DEJAG) {
        val st = _uiState.value
        if (baseIdx.isEmpty() || st.canvasWidth <= 0 || st.canvasHeight <= 0) {
            showToast("No hay BMP cargado")
            return
        }
        val w = st.canvasWidth
        val h = st.canvasHeight
        val composite = buildCompositeIndexBuffer(st)
        val transSnap = baseTransparent?.copyOf()
        cleanupBase = composite
        cleanupBaseTransparent = transSnap
        cleanupLastResult = null
        val gen = ++cleanupGeneration
        val prot = st.protectedColors

        _uiState.update {
            it.copy(
                colorOptionsTargetIdx = null,
                edgeCleanupUi = EdgeCleanupUiState(
                    mode = initialMode,
                    dejagOptions = DejagOptions(protectedColors = prot),
                    straightenOptions = StraightenHVOptions(protectedColors = prot),
                    clashOptions = ClashCloseOptions(protectedColors = prot),
                    viewMode = CleanupViewMode.AFTER,
                    zoomToFocus = false,
                    working = true,
                ),
            )
        }

        viewModelScope.launch {
            val detected = withContext(Dispatchers.Default) {
                EdgeCleanupEngine.detectCanvasColors(composite, transSnap, limit = 20)
            }
            if (gen != cleanupGeneration) return@launch
            val colorIds = detected.map { it.first }
            val presentSet = colorIds.toSet()

            // Defaults inteligentes para Choque 8S: si existen #9, #50 y #1 los selecciona de inmediato
            // (configuración exacta de Santoni 8S). Si no, sugiere colores presentes en el lienzo.
            val defaultClashReplace = if (1 in presentSet) 1 else (colorIds.firstOrNull() ?: 1)
            val defaultClashTarget = when {
                9 in presentSet -> 9
                else -> colorIds.firstOrNull { it != defaultClashReplace } ?: 9
            }
            val defaultClashBorder = when {
                50 in presentSet -> 50
                else -> colorIds.firstOrNull { it != defaultClashReplace && it != defaultClashTarget } ?: 50
            }

            _uiState.update { s ->
                val cur = s.edgeCleanupUi ?: return@update s
                s.copy(
                    edgeCleanupUi = cur.copy(
                        canvasColors = colorIds,
                        dejagOptions = cur.dejagOptions.copy(protectedColors = prot),
                        straightenOptions = cur.straightenOptions.copy(protectedColors = prot),
                        clashOptions = cur.clashOptions.copy(
                            targetIdx = defaultClashTarget,
                            borderIdx = defaultClashBorder,
                            replaceIdx = defaultClashReplace,
                            protectedColors = prot,
                        ),
                    )
                )
            }
            recomputeEdgeCleanupPreview()
        }
    }

    fun dismissEdgeCleanupDialog() {
        cleanupGeneration++
        cleanupBase = null
        cleanupBaseTransparent = null
        cleanupLastResult = null
        _uiState.update { it.copy(edgeCleanupUi = null) }
    }

    fun setEdgeCleanupMode(mode: EdgeCleanupMode) {
        val cur = _uiState.value.edgeCleanupUi ?: return
        if (cur.mode == mode) return
        _uiState.update {
            it.copy(
                edgeCleanupUi = cur.copy(
                    mode = mode,
                    focusIndex = 0,
                    working = true,
                )
            )
        }
        recomputeEdgeCleanupPreview()
    }

    fun updateDejagOptions(transform: (DejagOptions) -> DejagOptions) {
        val cur = _uiState.value.edgeCleanupUi ?: return
        val nextOpts = transform(cur.dejagOptions).copy(protectedColors = _uiState.value.protectedColors)
        if (nextOpts == cur.dejagOptions) return
        _uiState.update {
            it.copy(edgeCleanupUi = cur.copy(dejagOptions = nextOpts, focusIndex = 0, working = true))
        }
        recomputeEdgeCleanupPreview()
    }

    fun updateStraightenOptions(transform: (StraightenHVOptions) -> StraightenHVOptions) {
        val cur = _uiState.value.edgeCleanupUi ?: return
        val nextOpts = transform(cur.straightenOptions).copy(protectedColors = _uiState.value.protectedColors)
        if (nextOpts == cur.straightenOptions) return
        _uiState.update {
            it.copy(edgeCleanupUi = cur.copy(straightenOptions = nextOpts, focusIndex = 0, working = true))
        }
        recomputeEdgeCleanupPreview()
    }

    fun updateClashOptions(transform: (ClashCloseOptions) -> ClashCloseOptions) {
        val cur = _uiState.value.edgeCleanupUi ?: return
        val nextOpts = transform(cur.clashOptions).copy(protectedColors = _uiState.value.protectedColors)
        if (nextOpts == cur.clashOptions) return
        _uiState.update {
            it.copy(edgeCleanupUi = cur.copy(clashOptions = nextOpts, focusIndex = 0, working = true))
        }
        recomputeEdgeCleanupPreview()
    }

    fun setEdgeCleanupViewMode(viewMode: CleanupViewMode) {
        val cur = _uiState.value.edgeCleanupUi ?: return
        if (cur.viewMode == viewMode) return
        _uiState.update { it.copy(edgeCleanupUi = cur.copy(viewMode = viewMode)) }
        rerenderEdgeCleanupPreviewOnly()
    }

    fun toggleEdgeCleanupZoomToFocus() {
        val cur = _uiState.value.edgeCleanupUi ?: return
        _uiState.update { it.copy(edgeCleanupUi = cur.copy(zoomToFocus = !cur.zoomToFocus)) }
        rerenderEdgeCleanupPreviewOnly()
    }

    fun nextEdgeCleanupFocus() {
        val cur = _uiState.value.edgeCleanupUi ?: return
        if (cur.focusPoints.size <= 1) return
        val nextIdx = (cur.focusIndex + 1) % cur.focusPoints.size
        _uiState.update { it.copy(edgeCleanupUi = cur.copy(focusIndex = nextIdx, zoomToFocus = false)) }
        rerenderEdgeCleanupPreviewOnly()
    }

    private fun rerenderEdgeCleanupPreviewOnly() {
        val st = _uiState.value
        val ui = st.edgeCleanupUi ?: return
        val base = cleanupBase ?: return
        val lastRes = cleanupLastResult ?: run {
            recomputeEdgeCleanupPreview()
            return
        }
        val w = st.canvasWidth
        val h = st.canvasHeight
        val palSnap = palette.copyOf()
        val transSnap = cleanupBaseTransparent
        val gen = ++cleanupGeneration
        val focusPt = ui.focusPoints.getOrNull(ui.focusIndex) ?: ui.focusPoints.firstOrNull()

        viewModelScope.launch {
            val bmp = withContext(Dispatchers.Default) {
                EdgeCleanupEngine.renderCleanupPreview(
                    beforeIdx = base,
                    afterIdx = lastRes.indices,
                    diffMask = lastRes.diffMask,
                    width = w,
                    height = h,
                    palette = palSnap,
                    transparentMask = transSnap,
                    viewMode = ui.viewMode,
                    zoomToFocus = ui.zoomToFocus,
                    focusPoint = focusPt,
                )
            }
            if (gen != cleanupGeneration) {
                bmp.recycle()
                return@launch
            }
            _uiState.update { s ->
                val cur = s.edgeCleanupUi ?: return@update s
                s.copy(edgeCleanupUi = cur.copy(previewBitmap = bmp.asImageBitmap(), working = false))
            }
        }
    }

    private fun recomputeEdgeCleanupPreview() {
        val st = _uiState.value
        val ui = st.edgeCleanupUi ?: return
        val base = cleanupBase ?: return
        val w = st.canvasWidth
        val h = st.canvasHeight
        val palSnap = palette.copyOf()
        val transSnap = cleanupBaseTransparent
        val gen = ++cleanupGeneration
        val modeSnap = ui.mode
        val dejagSnap = ui.dejagOptions
        val straightSnap = ui.straightenOptions
        val clashSnap = ui.clashOptions
        val viewModeSnap = ui.viewMode
        val zoomSnap = ui.zoomToFocus

        _uiState.update { s ->
            val cur = s.edgeCleanupUi ?: return@update s
            s.copy(edgeCleanupUi = cur.copy(working = true))
        }

        viewModelScope.launch {
            val pair = withContext(Dispatchers.Default) {
                val res = when (modeSnap) {
                    EdgeCleanupMode.DEJAG -> EdgeCleanupEngine.cleanJaggedEdges(
                        src = base,
                        width = w,
                        height = h,
                        options = dejagSnap,
                        transparentMask = transSnap,
                    )
                    EdgeCleanupMode.STRAIGHTEN_HV -> EdgeCleanupEngine.straightenStraightEdges(
                        src = base,
                        width = w,
                        height = h,
                        options = straightSnap,
                        transparentMask = transSnap,
                    )
                    EdgeCleanupMode.CLASH -> EdgeCleanupEngine.closeColorClashes(
                        src = base,
                        width = w,
                        height = h,
                        options = clashSnap,
                        transparentMask = transSnap,
                    )
                }
                val focusPt = res.focusPoints.firstOrNull()
                val bmp = EdgeCleanupEngine.renderCleanupPreview(
                    beforeIdx = base,
                    afterIdx = res.indices,
                    diffMask = res.diffMask,
                    width = w,
                    height = h,
                    palette = palSnap,
                    transparentMask = transSnap,
                    viewMode = viewModeSnap,
                    zoomToFocus = zoomSnap,
                    focusPoint = focusPt,
                )
                res to bmp
            }
            if (gen != cleanupGeneration) {
                pair.second.recycle()
                return@launch
            }
            cleanupLastResult = pair.first
            _uiState.update { s ->
                val cur = s.edgeCleanupUi ?: return@update s
                s.copy(
                    edgeCleanupUi = cur.copy(
                        previewBitmap = pair.second.asImageBitmap(),
                        changedPixels = pair.first.changedPixels,
                        regionsAffected = pair.first.regionsAffected,
                        focusPoints = pair.first.focusPoints,
                        focusIndex = 0,
                        working = false,
                    )
                )
            }
        }
    }

    /** Aplica la limpieza (Dentado o Choques 8S) al lienzo base BMP con soporte completo de Deshacer. */
    fun applyEdgeCleanup() {
        val st = _uiState.value
        val ui = st.edgeCleanupUi ?: return
        val base = cleanupBase ?: return
        if (ui.working) return
        val cached = cleanupLastResult
        val w = st.canvasWidth
        val h = st.canvasHeight
        val palSnap = palette.copyOf()
        val transSnap = cleanupBaseTransparent
        val protColors = st.protectedColors
        val modeSnap = ui.mode

        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = withContext(Dispatchers.Default) {
                val res = cached ?: when (modeSnap) {
                    EdgeCleanupMode.DEJAG -> EdgeCleanupEngine.cleanJaggedEdges(
                        src = base,
                        width = w,
                        height = h,
                        options = ui.dejagOptions,
                        transparentMask = transSnap,
                    )
                    EdgeCleanupMode.STRAIGHTEN_HV -> EdgeCleanupEngine.straightenStraightEdges(
                        src = base,
                        width = w,
                        height = h,
                        options = ui.straightenOptions,
                        transparentMask = transSnap,
                    )
                    EdgeCleanupMode.CLASH -> EdgeCleanupEngine.closeColorClashes(
                        src = base,
                        width = w,
                        height = h,
                        options = ui.clashOptions,
                        transparentMask = transSnap,
                    )
                }
                val bmp = BmpCodec.indicesToBitmap(res.indices, w, h, palSnap, transSnap)
                res to bmp
            }
            baseIdx = result.first.indices
            baseTransparent = transSnap
            val oldBmp = backingBitmap
            backingBitmap = result.second
            cleanupGeneration++
            cleanupBase = null
            cleanupBaseTransparent = null
            cleanupLastResult = null
            _uiState.update { s ->
                s.copy(
                    baseBitmap = result.second.asImageBitmap(),
                    objects = emptyList(),
                    selectedId = null,
                    pendingConfirmObjectId = null,
                    draftObject = null,
                    areaSelection = null,
                    draftAreaRect = null,
                    hasTransparentCutouts = transSnap != null,
                    edgeCleanupUi = null,
                    isBusy = false,
                )
            }
            oldBmp?.recycle()
            if (protColors.isNotEmpty()) rebuildProtectedMaskAsync(protColors)
            val historyLabel = when (modeSnap) {
                EdgeCleanupMode.DEJAG -> "Limpiar dentado"
                EdgeCleanupMode.STRAIGHTEN_HV -> "Enderezar rectas H/V"
                EdgeCleanupMode.CLASH -> "Cierre choques 8S"
            }
            pushHistory(historyLabel, includeBase = true)
            val toastMsg = when (modeSnap) {
                EdgeCleanupMode.DEJAG -> "Dentado limpiado: ${result.first.changedPixels} px corregidos"
                EdgeCleanupMode.STRAIGHTEN_HV -> "Rectas H/V enderezadas: ${result.first.changedPixels} px (${result.first.regionsAffected} bordes)"
                EdgeCleanupMode.CLASH -> "Choques cerrados: ${result.first.regionsAffected} bloques (${result.first.changedPixels} px)"
            }
            showToast(toastMsg, 3600)
        }
    }

    fun toggleLockObjectsByColor(idx: Int) {
        val matching = _uiState.value.objects.filter { it.colorIdx == idx }
        if (matching.isEmpty()) {
            showToast("No hay objetos dibujados con idx $idx")
            return
        }
        val shouldLock = matching.any { !it.locked }
        _uiState.update { st ->
            val updated = st.objects.map { o ->
                if (o.colorIdx == idx) o.withLocked(shouldLock) else o
            }
            val nextSel = if (shouldLock && st.selectedObject?.colorIdx == idx) null else st.selectedId
            st.copy(objects = updated, selectedId = nextSel)
        }
        pushHistory(if (shouldLock) "Bloquear color $idx" else "Desbloquear color $idx")
        showToast(
            if (shouldLock) "${matching.size} objeto(s) bloqueados (idx $idx)"
            else "${matching.size} objeto(s) desbloqueados (idx $idx)"
        )
    }

    private fun applyProtectedColors(next: Set<Int>) {
        _uiState.update { it.copy(protectedColors = next, colorOptionsTargetIdx = null) }
        rebuildProtectedMaskAsync(next)
    }

    private fun rebuildProtectedMaskAsync(protectedSet: Set<Int>) {
        if (protectedSet.isEmpty()) {
            val old = backingProtectedBitmap
            backingProtectedBitmap = null
            _uiState.update { it.copy(protectedMaskBitmap = null) }
            old?.recycle()
            return
        }
        val st = _uiState.value
        val w = st.canvasWidth
        val h = st.canvasHeight
        val idxSnap = baseIdx.copyOf()
        val palSnap = palette.copyOf()
        viewModelScope.launch {
            val maskBmp = withContext(Dispatchers.Default) {
                val prot = BooleanArray(256)
                for (c in protectedSet) if (c in 0..255) prot[c] = true
                val lut = IntArray(256) { i ->
                    if (!prot[i]) 0x00000000
                    else {
                        val r = palSnap[i * 3].toInt() and 0xFF
                        val g = palSnap[i * 3 + 1].toInt() and 0xFF
                        val b = palSnap[i * 3 + 2].toInt() and 0xFF
                        (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                    }
                }
                val pixels = IntArray(w * h)
                for (i in idxSnap.indices) {
                    pixels[i] = lut[idxSnap[i].toInt() and 0xFF]
                }
                Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
            }
            // Discard stale result if protection was cleared while computing
            if (_uiState.value.protectedColors != protectedSet) {
                maskBmp.recycle()
                return@launch
            }
            val old = backingProtectedBitmap
            backingProtectedBitmap = maskBmp
            _uiState.update { it.copy(protectedMaskBitmap = maskBmp.asImageBitmap()) }
            old?.recycle()
        }
    }

    // =========================================================================
    // PATTERN CONTAINERS & 2-COLOR PATTERN MODE
    // =========================================================================
    fun setShowPatternLibrary(show: Boolean) = _uiState.update { it.copy(showPatternLibrary = show) }

    fun openPatternEditor(container: PatternContainer, existing: StitchPattern? = null) {
        _uiState.update {
            it.copy(
                editingPatternTarget = container to existing,
                showPatternLibrary = false,
            )
        }
    }

    fun closePatternEditor() {
        _uiState.update { it.copy(editingPatternTarget = null, showPatternLibrary = true) }
    }

    fun createPatternContainer(width: Int, height: Int, customName: String? = null): PatternContainer {
        val w = width.coerceIn(1, PatternLimits.MAX_WIDTH)
        val h = height.coerceIn(1, PatternLimits.MAX_HEIGHT)
        val existing = _uiState.value.containers.firstOrNull { it.width == w && it.height == h && customName.isNullOrBlank() }
        if (existing != null) {
            showToast("El contenedor ${w}×${h} ya existe")
            return existing
        }
        val cleanName = customName?.trim()?.takeIf { it.isNotEmpty() } ?: "${w}×${h}"
        val container = PatternContainer(
            id = "c_${w}x${h}_${UUID.randomUUID().toString().take(5)}",
            name = cleanName,
            width = w,
            height = h,
            isBuiltIn = false,
        )
        _uiState.update { it.copy(containers = it.containers + container) }
        persistPatternLibrary()
        showToast("Contenedor $cleanName creado")
        return container
    }

    fun saveCustomPattern(pattern: StitchPattern) {
        _uiState.update { st ->
            val exists = st.patterns.any { it.id == pattern.id }
            val nextList = if (exists) {
                st.patterns.map { if (it.id == pattern.id) pattern else it }
            } else {
                st.patterns + pattern
            }
            val nextActive = if (st.activePattern?.id == pattern.id) pattern else st.activePattern
            st.copy(
                patterns = nextList,
                activePattern = nextActive,
                editingPatternTarget = null,
                showPatternLibrary = true,
            )
        }
        persistPatternLibrary()
        showToast("Puntada \"${pattern.name}\" guardada")
    }

    fun deletePattern(patternId: String) {
        _uiState.update { st ->
            st.copy(
                patterns = st.patterns.filterNot { it.id == patternId },
                activePattern = if (st.activePattern?.id == patternId) null else st.activePattern,
            )
        }
        persistPatternLibrary()
        showToast("Puntada eliminada")
    }

    fun setPatternViewMode(mode: PatternViewMode) {
        _uiState.update { it.copy(patternViewMode = mode) }
        persistPatternLibrary()
    }

    fun selectPatternForUse(
        pattern: StitchPattern,
        color1Idx: Int? = null,
        color2Idx: Int? = null,
        transparentBg: Boolean? = null,
    ) {
        var updatedSelected = false
        var finalC1 = pattern.defaultColor1Idx ?: _uiState.value.colorIdx
        _uiState.update { st ->
            val c1 = color1Idx ?: pattern.defaultColor1Idx ?: st.colorIdx
            val c2 = color2Idx ?: pattern.defaultColor2Idx ?: st.patternColor2Idx
            val trans = transparentBg ?: if (pattern.defaultColor1Idx != null) pattern.savedTransparentBg else st.patternTransparentBg
            finalC1 = c1

            // Persist the associated .dis color pair directly onto the stitch pattern
            val updatedPat = if (!pattern.isMultiColor) {
                pattern.copy(
                    defaultColor1Idx = c1,
                    defaultColor2Idx = c2,
                    savedTransparentBg = trans,
                )
            } else {
                pattern
            }
            val nextPatterns = st.patterns.map { if (it.id == updatedPat.id) updatedPat else it }
            val spec = com.example.engine.PatternFillSpec(updatedPat, c1, c2, trans)
            val selId = st.selectedId
            val nextObjs = if (selId != null) {
                st.objects.map { o ->
                    if (o.id == selId && !o.locked && o !is ImageOverlayObj) {
                        updatedSelected = true
                        o.withPatternFill(spec)
                    } else {
                        o
                    }
                }
            } else {
                st.objects
            }
            st.copy(
                patterns = nextPatterns,
                activePattern = updatedPat,
                colorIdx = if (updatedPat.isMultiColor) st.colorIdx else c1,
                patternColor1Idx = c1,
                patternColor2Idx = c2,
                patternTransparentBg = trans,
                objects = nextObjs,
                showPatternLibrary = false,
            )
        }
        persistPatternLibrary()
        if (updatedSelected) pushHistory("Aplicar pattern")
        val colName = PhotonPalette.colorForIndex(finalC1).name
        showToast(
            if (pattern.isMultiColor) {
                "Pattern activo: ${pattern.name} (${pattern.width}×${pattern.height})"
            } else {
                "Puntada ${pattern.name} · Color .dis #$finalC1 ($colName) guardado"
            },
            3000,
        )
    }

    fun clearActivePattern() {
        _uiState.update { it.copy(activePattern = null) }
        showToast("Modo color sólido activo")
    }

    fun setActivePatternColorSlot(slot: Int) {
        _uiState.update { it.copy(activePatternColorSlot = slot.coerceIn(1, 2)) }
    }

    fun swapPatternColors() {
        var didPersistPat = false
        _uiState.update { st ->
            val nextC1 = st.patternColor2Idx
            val nextC2 = st.patternColor1Idx
            val pat = st.activePattern
            val updatedPat = if (pat != null && !pat.isMultiColor) {
                didPersistPat = true
                pat.copy(defaultColor1Idx = nextC1, defaultColor2Idx = nextC2)
            } else {
                pat
            }
            val nextPatterns = if (updatedPat != null) {
                st.patterns.map { if (it.id == updatedPat.id) updatedPat else it }
            } else {
                st.patterns
            }
            val nextObjs = if (updatedPat != null && st.selectedId != null) {
                val spec = com.example.engine.PatternFillSpec(updatedPat, nextC1, nextC2, st.patternTransparentBg)
                st.objects.map { o -> if (o.id == st.selectedId && !o.locked && o !is ImageOverlayObj) o.withPatternFill(spec) else o }
            } else {
                st.objects
            }
            st.copy(
                patterns = nextPatterns,
                activePattern = updatedPat,
                colorIdx = if (updatedPat != null && !updatedPat.isMultiColor) nextC1 else st.colorIdx,
                patternColor1Idx = nextC1,
                patternColor2Idx = nextC2,
                objects = nextObjs,
            )
        }
        if (didPersistPat) persistPatternLibrary()
    }

    fun togglePatternTransparentBg() {
        var didPersistPat = false
        _uiState.update { st ->
            val nextTrans = !st.patternTransparentBg
            val pat = st.activePattern
            val updatedPat = if (pat != null && !pat.isMultiColor) {
                didPersistPat = true
                pat.copy(savedTransparentBg = nextTrans)
            } else {
                pat
            }
            val nextPatterns = if (updatedPat != null) {
                st.patterns.map { if (it.id == updatedPat.id) updatedPat else it }
            } else {
                st.patterns
            }
            val nextObjs = if (updatedPat != null && st.selectedId != null) {
                val spec = com.example.engine.PatternFillSpec(updatedPat, st.patternColor1Idx, st.patternColor2Idx, nextTrans)
                st.objects.map { o -> if (o.id == st.selectedId && !o.locked && o !is ImageOverlayObj) o.withPatternFill(spec) else o }
            } else {
                st.objects
            }
            st.copy(
                patterns = nextPatterns,
                activePattern = updatedPat,
                patternTransparentBg = nextTrans,
                objects = nextObjs,
            )
        }
        if (didPersistPat) persistPatternLibrary()
    }

    // =========================================================================
    // IMPORT OVERLAY IMAGE WORKFLOW + 2-SECOND HOLD SAVE TO PATTERNS
    // =========================================================================
    fun startImportOverlayFromUri(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, topDrawerOpen = false) }
            val result = withContext(Dispatchers.IO) {
                try {
                    val name = resolveDisplayName(contentResolver, uri)
                        ?.substringBeforeLast('.')
                        ?.takeIf { it.isNotBlank() }
                        ?: "imagen_overlay"
                    val raw = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: return@withContext null
                    val prepared = ImageImportProcessor.prepareFromBytes(raw, name, maxColors = 5, enhance = true)
                        ?: return@withContext null
                    val preview = prepared.buildPreviewBitmap(palette).asImageBitmap()
                    ImportOverlayUiState(draft = prepared, previewBitmap = preview)
                } catch (_: Throwable) {
                    null
                }
            }
            _uiState.update { it.copy(isBusy = false, importOverlayUi = result) }
            if (result == null) {
                showToast("No se pudo importar la imagen")
            }
        }
    }

    fun openEditExistingOverlay(overlayId: Int) {
        val overlay = _uiState.value.objects.firstOrNull { it.id == overlayId } as? ImageOverlayObj ?: return
        val draft = PreparedOverlayImport(
            sourceName = overlay.name,
            isNative8BitBmp = true,
            rawPixelsArgb = null,
            rawWidth = overlay.srcWidth,
            rawHeight = overlay.srcHeight,
            enhanceEnabled = false,
            maxColors = overlay.slots.size,
            slotMap = overlay.slotMap,
            slots = overlay.slots,
            targetWidth = abs(overlay.w).roundToInt().coerceAtLeast(2),
            targetHeight = abs(overlay.h).roundToInt().coerceAtLeast(2),
        )
        val preview = draft.buildPreviewBitmap(palette).asImageBitmap()
        _uiState.update {
            it.copy(
                importOverlayUi = ImportOverlayUiState(
                    draft = draft,
                    previewBitmap = preview,
                    editingExistingOverlayId = overlay.id,
                )
            )
        }
    }

    fun dismissImportOverlayDialog() {
        _uiState.update { it.copy(importOverlayUi = null) }
    }

    fun reprocessImportOverlay(maxColors: Int, enhance: Boolean) {
        val currentUi = _uiState.value.importOverlayUi ?: return
        if (currentUi.draft.isNative8BitBmp) return
        viewModelScope.launch {
            val updated = withContext(Dispatchers.Default) {
                val nextDraft = ImageImportProcessor.reprocessNonBmp(currentUi.draft, maxColors, enhance)
                val preview = nextDraft.buildPreviewBitmap(palette).asImageBitmap()
                currentUi.copy(draft = nextDraft, previewBitmap = preview)
            }
            _uiState.update { it.copy(importOverlayUi = updated) }
        }
    }

    fun updateImportSlotColor(slotId: Int, newPhotonIdx: Int) {
        val currentUi = _uiState.value.importOverlayUi ?: return
        val nextSlots = currentUi.draft.slots.map { s ->
            if (s.slotId == slotId) s.copy(mappedPhotonIdx = newPhotonIdx, transparent = false) else s
        }
        val nextDraft = currentUi.draft.copy(slots = nextSlots)
        val preview = nextDraft.buildPreviewBitmap(palette).asImageBitmap()
        _uiState.update { it.copy(importOverlayUi = currentUi.copy(draft = nextDraft, previewBitmap = preview)) }
    }

    fun toggleImportSlotTransparency(slotId: Int) {
        val currentUi = _uiState.value.importOverlayUi ?: return
        val nextSlots = currentUi.draft.slots.map { s ->
            if (s.slotId == slotId) s.copy(transparent = !s.transparent) else s
        }
        val nextDraft = currentUi.draft.copy(slots = nextSlots)
        val preview = nextDraft.buildPreviewBitmap(palette).asImageBitmap()
        _uiState.update { it.copy(importOverlayUi = currentUi.copy(draft = nextDraft, previewBitmap = preview)) }
    }

    fun updateImportTargetDimensions(w: Int, h: Int) {
        val currentUi = _uiState.value.importOverlayUi ?: return
        val nextDraft = currentUi.draft.copy(
            targetWidth = w.coerceIn(2, 4096),
            targetHeight = h.coerceIn(2, 8000),
        )
        _uiState.update { it.copy(importOverlayUi = currentUi.copy(draft = nextDraft)) }
    }

    fun commitImportOverlay() {
        val ui = _uiState.value.importOverlayUi ?: return
        val draft = ui.draft
        val st = _uiState.value
        val (idxBuf, maskBuf) = draft.buildIndexedAndMask()
        val primaryColor = draft.slots.firstOrNull { !it.transparent }?.mappedPhotonIdx ?: st.colorIdx

        val existingId = ui.editingExistingOverlayId
        if (existingId != null) {
            _uiState.update { s ->
                val updated = s.objects.map { o ->
                    if (o.id == existingId && o is ImageOverlayObj) {
                        val cx = o.x + o.w / 2f
                        val cy = o.y + o.h / 2f
                        val nw = draft.targetWidth.toFloat()
                        val nh = draft.targetHeight.toFloat()
                        o.copy(
                            colorIdx = primaryColor,
                            slots = draft.slots,
                            colorIndices = idxBuf,
                            transparentMask = maskBuf,
                            version = o.version + 1,
                            x = round(cx - nw / 2f),
                            y = round(cy - nh / 2f),
                            w = nw,
                            h = nh,
                        )
                    } else {
                        o
                    }
                }
                s.copy(objects = updated, importOverlayUi = null)
            }
            pushHistory("Editar imagen")
            showToast("Colores y dimensiones actualizados")
            return
        }

        // Place at (0,0) = Aguja 1 when overlay matches/approaches canvas width, else viewport center
        val tw = draft.targetWidth.toFloat()
        val th = draft.targetHeight.toFloat()
        val initX: Float
        val initY: Float
        if (draft.targetWidth >= (st.canvasWidth * 0.85f).roundToInt()) {
            initX = 0f
            initY = 0f
        } else {
            val centerImgX = if (st.viewportWidth > 0f) {
                ((st.viewportWidth / 2f) - st.panX) / max(0.05f, st.zoom)
            } else {
                st.canvasWidth / 2f
            }
            val centerImgY = if (st.viewportHeight > 0f) {
                ((st.viewportHeight / 2f) - st.panY) / max(0.05f, st.zoom)
            } else {
                st.canvasHeight / 2f
            }
            initX = round(centerImgX - tw / 2f)
            initY = round(centerImgY - th / 2f)
        }
        val overlay = ImageOverlayObj(
            id = nextId++,
            name = draft.sourceName,
            colorIdx = primaryColor,
            srcWidth = draft.rawWidth,
            srcHeight = draft.rawHeight,
            slotMap = draft.slotMap,
            slots = draft.slots,
            colorIndices = idxBuf,
            transparentMask = maskBuf,
            previewAlpha = 0.72f,
            x = initX,
            y = initY,
            w = tw,
            h = th,
        )

        _uiState.update {
            it.copy(
                objects = it.objects + overlay,
                selectedId = overlay.id,
                aligningOverlayId = overlay.id,
                alignStepPx = 1,
                tool = DrawTool.SELECT,
                importOverlayUi = null,
            )
        }
        pushHistory("Importar imagen")
        showToast("Modo alineación activo · Ajusta X/Y píxel por píxel y confirma", 3800)
    }

    // =========================================================================
    // GALERÍA (v5): carpeta base SAF + MediaStore, recientes primero
    // =========================================================================
    fun setShowGallery(show: Boolean) = _uiState.update { it.copy(showGallery = show) }

    fun refreshGallery(context: Context) {
        val appContext = context.applicationContext
        _uiState.update { it.copy(galleryLoading = true) }
        viewModelScope.launch {
            val items = withContext(Dispatchers.IO) {
                val all = ArrayList<GalleryItem>()
                all += listSafGalleryItems(appContext)
                all += listMediaStoreGalleryItems(appContext)
                all.distinctBy { it.uriString }
                    .sortedByDescending { it.lastModified }
            }
            _uiState.update { it.copy(galleryItems = items, galleryLoading = false) }
        }
    }

    private fun isGalleryImageFile(name: String, mime: String?): Boolean {
        if (mime != null && mime.startsWith("image/")) return true
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in setOf("bmp", "png", "jpg", "jpeg", "webp", "gif")
    }

    private fun listSafGalleryItems(context: Context): List<GalleryItem> {
        val treeUri = SdiDisFolders.getTreeUri(context) ?: return emptyList()
        val cr = context.contentResolver
        val out = ArrayList<GalleryItem>()
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            DocumentsContract.Document.COLUMN_SIZE,
        )
        val queue = ArrayDeque<Pair<String, Int>>()
        try {
            queue.add(DocumentsContract.getTreeDocumentId(treeUri) to 0)
        } catch (_: Throwable) {
            return emptyList()
        }
        while (queue.isNotEmpty()) {
            val (docId, depth) = queue.removeFirst()
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            try {
                cr.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    while (cursor.moveToNext()) {
                        val childId = cursor.getString(0) ?: continue
                        val name = cursor.getString(1) ?: continue
                        val mime = cursor.getString(2)
                        val modified = if (cursor.isNull(3)) 0L else cursor.getLong(3)
                        val size = if (cursor.isNull(4)) 0L else cursor.getLong(4)
                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            if (depth < 3) queue.add(childId to depth + 1)
                        } else if (isGalleryImageFile(name, mime)) {
                            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                            out.add(
                                GalleryItem(
                                    uriString = docUri.toString(),
                                    name = name,
                                    lastModified = modified,
                                    sizeBytes = size,
                                    fromMediaStore = false,
                                )
                            )
                        }
                    }
                }
            } catch (_: Throwable) {
                // Carpeta sin acceso o proveedor caído: se ignora esa rama
            }
        }
        return out
    }

    private fun hasMediaImagesPermission(context: Context): Boolean {
        return when {
            Build.VERSION.SDK_INT >= 34 -> {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) ==
                    PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) ==
                    PackageManager.PERMISSION_GRANTED
            }
            Build.VERSION.SDK_INT >= 33 -> {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) ==
                    PackageManager.PERMISSION_GRANTED
            }
            else -> {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) ==
                    PackageManager.PERMISSION_GRANTED
            }
        }
    }

    private fun listMediaStoreGalleryItems(context: Context): List<GalleryItem> {
        if (!hasMediaImagesPermission(context)) return emptyList()
        val cr = context.contentResolver
        val out = ArrayList<GalleryItem>()

        // 1. Imágenes estándar de la galería (MediaStore.Images)
        val imgCollection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val imgProjection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_MODIFIED,
            MediaStore.Images.Media.SIZE,
        )
        try {
            cr.query(
                imgCollection,
                imgProjection,
                null,
                null,
                "${MediaStore.Images.Media.DATE_MODIFIED} DESC",
            )?.use { cursor ->
                while (cursor.moveToNext() && out.size < 500) {
                    val id = cursor.getLong(0)
                    val name = cursor.getString(1) ?: continue
                    if (!isGalleryImageFile(name, null)) continue
                    val modifiedSec = if (cursor.isNull(2)) 0L else cursor.getLong(2)
                    val size = if (cursor.isNull(3)) 0L else cursor.getLong(3)
                    val uri = ContentUris.withAppendedId(imgCollection, id)
                    out.add(
                        GalleryItem(
                            uriString = uri.toString(),
                            name = name,
                            lastModified = modifiedSec * 1000L,
                            sizeBytes = size,
                            fromMediaStore = true,
                        )
                    )
                }
            }
        } catch (_: Throwable) {
            // Sin permiso o MediaStore no disponible
        }

        // 2. Archivos .bmp en Downloads / Documents / cualquier carpeta pública (MediaStore.Files)
        try {
            val filesCollection = MediaStore.Files.getContentUri("external")
            val filesProjection = arrayOf(
                MediaStore.Files.FileColumns._ID,
                MediaStore.Files.FileColumns.DISPLAY_NAME,
                MediaStore.Files.FileColumns.DATE_MODIFIED,
                MediaStore.Files.FileColumns.SIZE,
            )
            var bmpAdded = 0
            cr.query(
                filesCollection,
                filesProjection,
                "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ? OR ${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ?",
                arrayOf("%.bmp", "%.BMP"),
                "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC",
            )?.use { cursor ->
                while (cursor.moveToNext() && bmpAdded < 300) {
                    val id = cursor.getLong(0)
                    val name = cursor.getString(1) ?: continue
                    if (!name.endsWith(".bmp", ignoreCase = true)) continue
                    val modifiedSec = if (cursor.isNull(2)) 0L else cursor.getLong(2)
                    val size = if (cursor.isNull(3)) 0L else cursor.getLong(3)
                    val uri = ContentUris.withAppendedId(filesCollection, id)
                    out.add(
                        GalleryItem(
                            uriString = uri.toString(),
                            name = name,
                            lastModified = modifiedSec * 1000L,
                            sizeBytes = size,
                            fromMediaStore = true,
                        )
                    )
                    bmpAdded++
                }
            }
        } catch (_: Throwable) {
            // Ignore if MediaStore.Files is unavailable
        }

        return out.distinctBy { "${it.name.lowercase()}_${it.sizeBytes}_${it.lastModified / 1000L}" }
    }

    // =========================================================================
    // CONVERSIÓN A BMP (v5): galería → cuantizar con zoom, grupos, brillo/sombras
    // =========================================================================
    private fun conversionPreview(conv: ConversionUiState): ImageBitmap {
        val pal = PhotonPalette.buildMasterPalette(null)
        val cleaned = conv.cleanedIndices
        return if (cleaned != null) {
            ImageImportProcessor.buildOverlayBitmap(
                conv.draft.rawWidth,
                conv.draft.rawHeight,
                cleaned,
                ByteArray(cleaned.size),
                pal,
            ).asImageBitmap()
        } else {
            conv.draft.buildPreviewBitmap(pal).asImageBitmap()
        }
    }

    fun startConversionFromUri(contentResolver: ContentResolver, uri: Uri) {
        val paletteMode = _uiState.value.paletteMode
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, showGallery = false, topDrawerOpen = false) }
            val result = withContext(Dispatchers.IO) {
                try {
                    val name = resolveDisplayName(contentResolver, uri)
                        ?.substringBeforeLast('.')
                        ?.takeIf { it.isNotBlank() }
                        ?: "imagen"
                    val raw = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: return@withContext null
                    val prepared = ImageImportProcessor.prepareBaseConversion(
                        bytes = raw,
                        sourceName = name,
                        maxColors = 5,
                        enhance = true,
                        brightness = 0,
                        shadows = 0,
                        paletteMode = paletteMode,
                    ) ?: return@withContext null
                    val conv = ConversionUiState(
                        draft = prepared,
                        previewBitmap = prepared.buildPreviewBitmap(
                            PhotonPalette.buildMasterPalette(null)
                        ).asImageBitmap(),
                        sourceUriString = uri.toString(),
                    )
                    conv
                } catch (_: Throwable) {
                    null
                }
            }
            _uiState.update { it.copy(isBusy = false, conversionUi = result) }
            if (result == null) {
                showToast("No se pudo leer la imagen para convertir")
            }
        }
    }

    fun dismissConversion() {
        _uiState.update { it.copy(conversionUi = null) }
    }

    /** BMP nativo 8-bit: abrir el archivo original directo como lienzo (índices exactos). */
    fun openDirectFromConversion(contentResolver: ContentResolver) {
        val conv = _uiState.value.conversionUi ?: return
        val uriString = conv.sourceUriString ?: return
        _uiState.update { it.copy(conversionUi = null) }
        loadImageFromUri(contentResolver, Uri.parse(uriString))
    }

    fun reprocessConversion(maxColors: Int, enhance: Boolean) {
        val conv = _uiState.value.conversionUi ?: return
        if (conv.draft.isNative8BitBmp || conv.working) return
        val paletteMode = _uiState.value.paletteMode
        viewModelScope.launch {
            _uiState.update { s ->
                s.copy(conversionUi = s.conversionUi?.copy(working = true))
            }
            val next = withContext(Dispatchers.Default) {
                val nextDraft = ImageImportProcessor.reprocessBaseConversion(
                    current = conv.draft,
                    maxColors = maxColors,
                    enhance = enhance,
                    brightness = conv.brightness,
                    shadows = conv.shadows,
                    paletteMode = paletteMode,
                )
                conv.copy(
                    draft = nextDraft,
                    cleanedIndices = null,
                    selectedSlotIds = emptySet(),
                    lastCleanupChanged = 0,
                    lastCleanupLabel = null,
                    working = false,
                )
            }
            _uiState.update {
                it.copy(conversionUi = next.copy(previewBitmap = conversionPreview(next)))
            }
        }
    }

    /** Sliders de brillo (luces) y sombras: se aplican al soltar el slider. */
    fun setConversionTone(brightness: Int, shadows: Int) {
        val conv = _uiState.value.conversionUi ?: return
        if (conv.draft.isNative8BitBmp || conv.working) return
        if (conv.brightness == brightness && conv.shadows == shadows) return
        val paletteMode = _uiState.value.paletteMode
        viewModelScope.launch {
            _uiState.update { s ->
                s.copy(
                    conversionUi = s.conversionUi?.copy(
                        brightness = brightness,
                        shadows = shadows,
                        working = true,
                    )
                )
            }
            val next = withContext(Dispatchers.Default) {
                val nextDraft = ImageImportProcessor.reprocessBaseConversion(
                    current = conv.draft,
                    maxColors = conv.draft.maxColors,
                    enhance = conv.draft.enhanceEnabled,
                    brightness = brightness,
                    shadows = shadows,
                    paletteMode = paletteMode,
                )
                conv.copy(
                    draft = nextDraft,
                    brightness = brightness,
                    shadows = shadows,
                    cleanedIndices = null,
                    selectedSlotIds = emptySet(),
                    lastCleanupChanged = 0,
                    lastCleanupLabel = null,
                    working = false,
                )
            }
            _uiState.update {
                it.copy(conversionUi = next.copy(previewBitmap = conversionPreview(next)))
            }
        }
    }

    fun updateConversionSlotColor(slotId: Int, newPhotonIdx: Int) {
        val conv = _uiState.value.conversionUi ?: return
        val nextSlots = conv.draft.slots.map { s ->
            if (s.slotId == slotId) s.copy(mappedPhotonIdx = newPhotonIdx, transparent = false) else s
        }
        val next = conv.copy(
            draft = conv.draft.copy(slots = nextSlots),
            cleanedIndices = null,
            lastCleanupChanged = 0,
            lastCleanupLabel = null,
        )
        _uiState.update { it.copy(conversionUi = next.copy(previewBitmap = conversionPreview(next))) }
    }

    fun toggleConversionSlotSelection(slotId: Int) {
        val conv = _uiState.value.conversionUi ?: return
        val nextSel = if (slotId in conv.selectedSlotIds) {
            conv.selectedSlotIds - slotId
        } else {
            conv.selectedSlotIds + slotId
        }
        _uiState.update { it.copy(conversionUi = conv.copy(selectedSlotIds = nextSel)) }
    }

    fun mergeSelectedConversionSlots() {
        val conv = _uiState.value.conversionUi ?: return
        if (conv.selectedSlotIds.size < 2) return
        val next = conv.copy(
            draft = ImageImportProcessor.mergeSlots(conv.draft, conv.selectedSlotIds),
            selectedSlotIds = emptySet(),
            cleanedIndices = null,
            lastCleanupChanged = 0,
            lastCleanupLabel = null,
        )
        _uiState.update { it.copy(conversionUi = next.copy(previewBitmap = conversionPreview(next))) }
        showToast("Grupos unidos en un solo color")
    }

    fun updateConversionTargetDimensions(w: Int, h: Int) {
        val conv = _uiState.value.conversionUi ?: return
        val nextDraft = conv.draft.copy(
            targetWidth = w.coerceIn(2, 4096),
            targetHeight = h.coerceIn(2, 9000),
        )
        _uiState.update { it.copy(conversionUi = conv.copy(draft = nextDraft)) }
    }

    fun applyConversionSpeckleClean() {
        val conv = _uiState.value.conversionUi ?: return
        if (conv.working) return
        viewModelScope.launch {
            _uiState.update { s -> s.copy(conversionUi = s.conversionUi?.copy(working = true)) }
            val (cleaned, changed) = withContext(Dispatchers.Default) {
                val idx = conv.cleanedIndices ?: conv.draft.buildIndexedAndMask().first
                IndexCleanup.removeSpeckles(idx, conv.draft.rawWidth, conv.draft.rawHeight)
            }
            val next = conv.copy(
                cleanedIndices = cleaned,
                lastCleanupChanged = changed,
                lastCleanupLabel = "Limpiar motas",
                working = false,
            )
            _uiState.update {
                it.copy(conversionUi = next.copy(previewBitmap = conversionPreview(next)))
            }
            showToast("Motas absorbidas: $changed px", 3000)
        }
    }

    fun applyConversionEdgeSmooth() {
        val conv = _uiState.value.conversionUi ?: return
        if (conv.working) return
        viewModelScope.launch {
            _uiState.update { s -> s.copy(conversionUi = s.conversionUi?.copy(working = true)) }
            val (smoothed, changed) = withContext(Dispatchers.Default) {
                val idx = conv.cleanedIndices ?: conv.draft.buildIndexedAndMask().first
                IndexCleanup.smoothEdges(idx, conv.draft.rawWidth, conv.draft.rawHeight)
            }
            val next = conv.copy(
                cleanedIndices = smoothed,
                lastCleanupChanged = changed,
                lastCleanupLabel = "Suavizar bordes",
                working = false,
            )
            _uiState.update {
                it.copy(conversionUi = next.copy(previewBitmap = conversionPreview(next)))
            }
            showToast("Bordes suavizados: $changed px", 3000)
        }
    }

    /** Confirmar: el resultado de la conversión queda como lienzo base del estudio. */
    fun commitConversionToBase() {
        val conv = _uiState.value.conversionUi ?: return
        val draft = conv.draft
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, conversionUi = null) }
            val result = withContext(Dispatchers.Default) {
                var idx = conv.cleanedIndices ?: draft.buildIndexedAndMask().first
                if (draft.targetWidth != draft.rawWidth || draft.targetHeight != draft.rawHeight) {
                    idx = ImageImportProcessor.resampleIndicesNearest(
                        idx,
                        draft.rawWidth,
                        draft.rawHeight,
                        draft.targetWidth,
                        draft.targetHeight,
                    )
                }
                val pal = PhotonPalette.buildMasterPalette(null)
                val bmp = BmpCodec.indicesToBitmap(idx, draft.targetWidth, draft.targetHeight, pal)
                Triple(pal, idx, bmp)
            }
            palette = result.first
            baseIdx = result.second
            baseTransparent = null
            val oldBmp = backingBitmap
            val oldMask = backingProtectedBitmap
            backingBitmap = result.third
            backingProtectedBitmap = null
            nextId = 1
            nextGroupId = 1
            nextJointId = 1
            history.clear()
            historyPos = -1
            _uiState.update {
                it.copy(
                    fileName = draft.sourceName,
                    canvasWidth = draft.targetWidth,
                    canvasHeight = draft.targetHeight,
                    baseBitmap = result.third.asImageBitmap(),
                    protectedMaskBitmap = null,
                    protectedColors = emptySet(),
                    objects = emptyList(),
                    draftObject = null,
                    selectedId = null,
                    selectedIds = emptySet(),
                    endpointJoints = emptyList(),
                    pendingConfirmObjectId = null,
                    pendingCurveJoin = null,
                    pinnedCurveHandleIds = emptySet(),
                    disconnectJointCandidates = null,
                    areaSelection = null,
                    draftAreaRect = null,
                    areaTargetMode = AreaTargetMode.BASE_CANVAS,
                    areaDetectedLayerIds = emptyList(),
                    hasTransparentCutouts = false,
                    showHomeScreen = false,
                    hasEnteredStudio = true,
                    isBusy = false,
                )
            }
            oldBmp?.recycle()
            oldMask?.recycle()
            pushHistory("Convertir a BMP", includeBase = true)
            fitToScreen()
            showToast("Lienzo convertido ${draft.targetWidth}×${draft.targetHeight} · listo para guardar como BMP", 3600)
        }
    }

    // =========================================================================
    // VECTORIZACIÓN ESTILO CORELDRAW POWERTRACE (CURVAS BÉZIER CÚBICAS + SVG)
    // =========================================================================

    fun setShowVectorizeSourcePicker(show: Boolean) {
        _uiState.update { it.copy(showVectorizeSourcePicker = show) }
    }

    fun dismissVectorizeDialog() {
        vectorizeGeneration++
        vectorizeOriginalBitmap?.recycle()
        vectorizeOriginalBitmap = null
        _uiState.update { it.copy(vectorizeUi = null) }
    }

    fun suggestedVectorizeSvgFileName(): String {
        val name = _uiState.value.vectorizeUi?.draft?.sourceName ?: _uiState.value.fileName
        return "${name}_vectorizado.svg"
    }

    private fun applyBackgroundRemovalToDraft(
        draft: PreparedOverlayImport,
        bgSlotId: Int?,
        removeBg: Boolean,
    ): PreparedOverlayImport {
        if (bgSlotId == null) return draft
        val updatedSlots = draft.slots.map { s ->
            if (s.slotId == bgSlotId) s.copy(transparent = removeBg) else s
        }
        return draft.copy(slots = updatedSlots)
    }

    private fun buildOriginalBitmapForDraft(draft: PreparedOverlayImport, pal: ByteArray): Bitmap {
        val maxDim = 1024
        val raw = draft.rawPixelsArgb
        val full = if (raw != null && raw.size == draft.rawWidth * draft.rawHeight) {
            Bitmap.createBitmap(raw, draft.rawWidth, draft.rawHeight, Bitmap.Config.ARGB_8888)
        } else {
            draft.buildPreviewBitmap(pal)
        }
        val longest = max(full.width, full.height)
        if (longest <= maxDim) return full
        val scale = maxDim.toFloat() / longest.toFloat()
        val scaled = Bitmap.createScaledBitmap(
            full,
            max(2, (full.width * scale).roundToInt()),
            max(2, (full.height * scale).roundToInt()),
            false,
        )
        full.recycle()
        return scaled
    }

    /**
     * Abre el estudio de Vectorización estilo CorelDRAW desde un archivo externo (PNG/JPG/BMP).
     */
    fun startVectorizeFromUri(contentResolver: ContentResolver, uri: Uri) {
        val paletteMode = _uiState.value.paletteMode
        val canvasW = _uiState.value.canvasWidth
        val canvasH = _uiState.value.canvasHeight
        val initialParams = TraceParams(preset = TracePreset.LOGO)
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    showVectorizeSourcePicker = false,
                    showGallery = false,
                    topDrawerOpen = false,
                )
            }
            val preparedTuple = withContext(Dispatchers.IO) {
                try {
                    val name = resolveDisplayName(contentResolver, uri)
                        ?.substringBeforeLast('.')
                        ?.takeIf { it.isNotBlank() }
                        ?: "vector"
                    val rawBytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: return@withContext null
                    val prepared0 = ImageImportProcessor.prepareFromBytes(
                        bytes = rawBytes,
                        sourceName = name,
                        maxColors = initialParams.maxColors,
                        enhance = initialParams.enhance,
                    ) ?: return@withContext null
                    // Si la paleta activa es TOP2 y no es BMP nativo, asegurar colores TOP2
                    val prepared = if (!prepared0.isNative8BitBmp && paletteMode == PaletteMode.TOP2) {
                        val remappedSlots = prepared0.slots.map { s ->
                            if (s.transparent) s else {
                                val r = (s.sourceArgb shr 16) and 0xFF
                                val g = (s.sourceArgb shr 8) and 0xFF
                                val b = s.sourceArgb and 0xFF
                                s.copy(mappedPhotonIdx = PhotonPalette.nearestPaletteIdx(r, g, b, allowEvo = false))
                            }
                        }
                        prepared0.copy(slots = remappedSlots)
                    } else {
                        prepared0
                    }
                    val bgSlot = VectorTracerEngine.detectBackgroundSlotId(
                        prepared.slotMap,
                        prepared.rawWidth,
                        prepared.rawHeight,
                        prepared.slots.size,
                    )
                    val draftWithBg = applyBackgroundRemovalToDraft(prepared, bgSlot, initialParams.removeBackground)
                    val pal = PhotonPalette.buildMasterPalette(null)
                    val origBmp = buildOriginalBitmapForDraft(prepared, pal)
                    // Posición centrada razonable dentro del lienzo
                    val fitScale = min(
                        (canvasW * 0.7f) / max(1, draftWithBg.rawWidth),
                        (canvasH * 0.7f) / max(1, draftWithBg.rawHeight),
                    ).coerceAtMost(1f)
                    val placedW = max(16, (draftWithBg.rawWidth * fitScale).roundToInt())
                    val placedH = max(16, (draftWithBg.rawHeight * fitScale).roundToInt())
                    val finalDraft = draftWithBg.copy(targetWidth = placedW, targetHeight = placedH)
                    Triple(finalDraft, bgSlot, origBmp)
                } catch (_: Throwable) {
                    null
                }
            }
            if (preparedTuple == null) {
                _uiState.update { it.copy(isBusy = false) }
                showToast("No se pudo abrir la imagen para vectorizar")
                return@launch
            }
            val (draft, bgSlot, origBmp) = preparedTuple
            vectorizeOriginalBitmap?.recycle()
            vectorizeOriginalBitmap = origBmp
            val originX = ((canvasW - draft.targetWidth) / 2f).coerceAtLeast(0f)
            val originY = ((canvasH - draft.targetHeight) / 2f).coerceAtLeast(0f)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    vectorizeUi = VectorizeUiState(
                        sourceKind = VectorizeSourceKind.EXTERNAL_IMAGE,
                        draft = draft,
                        params = initialParams,
                        previewMode = TracePreviewMode.SPLIT,
                        detectedBackgroundSlotId = bgSlot,
                        targetOriginX = originX,
                        targetOriginY = originY,
                        working = true,
                    ),
                )
            }
            recomputeVectorizeTraceAsync()
        }
    }

    /**
     * Abre el estudio de Vectorización estilo CorelDRAW sobre el lienzo actual (base + capas visibles).
     */
    fun startVectorizeCurrentCanvas() {
        val st = _uiState.value
        val w = st.canvasWidth
        val h = st.canvasHeight
        if (w <= 0 || h <= 0 || baseIdx.isEmpty()) {
            showToast("No hay lienzo activo para vectorizar")
            return
        }
        val initialParams = TraceParams(
            preset = TracePreset.DETAILED_LOGO,
            removeBackground = false,
        )
        val palSnap = palette.copyOf()
        val compSnap = buildCompositeIndexBuffer(st).copyOf()
        val transSnap = baseTransparent?.let { mask ->
            ByteArray(mask.size) { i -> if (mask[i]) 1 else 0 }
        }
        val nameSnap = st.fileName

        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, showVectorizeSourcePicker = false) }
            val (draft, bgSlot, origBmp) = withContext(Dispatchers.Default) {
                val prepared = VectorTracerEngine.prepareFromIndexedBuffer(
                    indices = compSnap,
                    width = w,
                    height = h,
                    palette = palSnap,
                    sourceName = nameSnap,
                    transparentMask = transSnap,
                )
                val bg = VectorTracerEngine.detectBackgroundSlotId(
                    prepared.slotMap,
                    prepared.rawWidth,
                    prepared.rawHeight,
                    prepared.slots.size,
                )
                val bmp = buildOriginalBitmapForDraft(prepared, palSnap)
                Triple(prepared, bg, bmp)
            }
            vectorizeOriginalBitmap?.recycle()
            vectorizeOriginalBitmap = origBmp
            _uiState.update {
                it.copy(
                    isBusy = false,
                    vectorizeUi = VectorizeUiState(
                        sourceKind = VectorizeSourceKind.CURRENT_CANVAS,
                        draft = draft,
                        params = initialParams.copy(maxColors = draft.slots.size.coerceIn(2, 12)),
                        previewMode = TracePreviewMode.SPLIT,
                        detectedBackgroundSlotId = bgSlot,
                        targetOriginX = 0f,
                        targetOriginY = 0f,
                        working = true,
                    ),
                )
            }
            recomputeVectorizeTraceAsync()
        }
    }

    /**
     * Vectoriza un [ImageOverlayObj] seleccionado directamente en su posición y tamaño actuales.
     */
    fun startVectorizeOverlay(overlayId: Int) {
        val st = _uiState.value
        val overlay = st.objects.firstOrNull { it.id == overlayId } as? ImageOverlayObj ?: return
        val palSnap = palette.copyOf()
        val initialParams = TraceParams(
            preset = TracePreset.LOGO,
            maxColors = overlay.slots.size.coerceIn(2, 12),
            removeBackground = false,
        )
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, showVectorizeSourcePicker = false) }
            val (draft, bgSlot, origBmp) = withContext(Dispatchers.Default) {
                val prepared = PreparedOverlayImport(
                    sourceName = overlay.name,
                    isNative8BitBmp = true,
                    rawPixelsArgb = null,
                    rawWidth = overlay.srcWidth,
                    rawHeight = overlay.srcHeight,
                    enhanceEnabled = false,
                    maxColors = overlay.slots.size.coerceIn(2, 12),
                    slotMap = overlay.slotMap.copyOf(),
                    slots = overlay.slots,
                    targetWidth = max(2, overlay.w.roundToInt()),
                    targetHeight = max(2, overlay.h.roundToInt()),
                )
                val bg = VectorTracerEngine.detectBackgroundSlotId(
                    prepared.slotMap,
                    prepared.rawWidth,
                    prepared.rawHeight,
                    prepared.slots.size,
                )
                val bmp = ImageImportProcessor.buildOverlayBitmap(
                    width = overlay.srcWidth,
                    height = overlay.srcHeight,
                    colorIndices = overlay.colorIndices,
                    transparentMask = overlay.transparentMask,
                    palette = palSnap,
                )
                Triple(prepared, bg, bmp)
            }
            vectorizeOriginalBitmap?.recycle()
            vectorizeOriginalBitmap = origBmp
            _uiState.update {
                it.copy(
                    isBusy = false,
                    vectorizeUi = VectorizeUiState(
                        sourceKind = VectorizeSourceKind.EXISTING_OVERLAY,
                        draft = draft,
                        params = initialParams,
                        previewMode = TracePreviewMode.SPLIT,
                        detectedBackgroundSlotId = bgSlot,
                        sourceOverlayId = overlay.id,
                        targetOriginX = overlay.x,
                        targetOriginY = overlay.y,
                        working = true,
                    ),
                )
            }
            recomputeVectorizeTraceAsync()
        }
    }

    /**
     * Pasa la imagen abierta en el diálogo «Convertir a BMP» directamente al trazador PowerTRACE.
     */
    fun startVectorizeFromConversion() {
        val conv = _uiState.value.conversionUi ?: return
        val draft0 = conv.draft
        val pal = PhotonPalette.buildMasterPalette(null)
        val initialParams = TraceParams(
            preset = TracePreset.DETAILED_LOGO,
            maxColors = draft0.maxColors.coerceIn(2, 12),
            removeBackground = false,
            enhance = draft0.enhanceEnabled,
        )
        viewModelScope.launch {
            _uiState.update { it.copy(conversionUi = null, isBusy = true) }
            val (draft, bgSlot, origBmp) = withContext(Dispatchers.Default) {
                val effectiveDraft = if (conv.cleanedIndices != null) {
                    VectorTracerEngine.prepareFromIndexedBuffer(
                        indices = conv.cleanedIndices,
                        width = draft0.rawWidth,
                        height = draft0.rawHeight,
                        palette = pal,
                        sourceName = draft0.sourceName,
                    ).copy(
                        targetWidth = draft0.targetWidth,
                        targetHeight = draft0.targetHeight,
                    )
                } else {
                    draft0
                }
                val bg = VectorTracerEngine.detectBackgroundSlotId(
                    effectiveDraft.slotMap,
                    effectiveDraft.rawWidth,
                    effectiveDraft.rawHeight,
                    effectiveDraft.slots.size,
                )
                val bmp = buildOriginalBitmapForDraft(draft0, pal)
                Triple(effectiveDraft, bg, bmp)
            }
            vectorizeOriginalBitmap?.recycle()
            vectorizeOriginalBitmap = origBmp
            _uiState.update {
                it.copy(
                    isBusy = false,
                    vectorizeUi = VectorizeUiState(
                        sourceKind = VectorizeSourceKind.CURRENT_CANVAS,
                        draft = draft,
                        params = initialParams,
                        previewMode = TracePreviewMode.SPLIT,
                        detectedBackgroundSlotId = bgSlot,
                        targetOriginX = 0f,
                        targetOriginY = 0f,
                        working = true,
                    ),
                )
            }
            recomputeVectorizeTraceAsync()
        }
    }

    fun applyVectorizePreset(preset: TracePreset) {
        val ui = _uiState.value.vectorizeUi ?: return
        val nextParams = ui.params.copy(
            preset = preset,
            maxColors = preset.maxColors,
            detail = preset.detail,
            smoothing = preset.smoothing,
            cornerSmoothness = preset.cornerSmoothness,
            removeBackground = preset.removeBackground,
            enhance = preset.enhance,
        )
        val canRequantize = !ui.draft.isNative8BitBmp && ui.draft.rawPixelsArgb != null
        if (canRequantize && (ui.draft.maxColors != preset.maxColors || ui.draft.enhanceEnabled != preset.enhance)) {
            reprocessVectorizeWithParams(nextParams)
        } else {
            val updatedDraft = applyBackgroundRemovalToDraft(
                ui.draft,
                ui.detectedBackgroundSlotId,
                nextParams.removeBackground,
            )
            _uiState.update {
                it.copy(vectorizeUi = ui.copy(draft = updatedDraft, params = nextParams, working = true))
            }
            recomputeVectorizeTraceAsync()
        }
    }

    fun updateVectorizeSliders(detail: Int, smoothing: Int, cornerSmoothness: Int) {
        val ui = _uiState.value.vectorizeUi ?: return
        val nextParams = ui.params.copy(
            detail = detail.coerceIn(0, 100),
            smoothing = smoothing.coerceIn(0, 100),
            cornerSmoothness = cornerSmoothness.coerceIn(0, 100),
        )
        if (nextParams == ui.params) return
        _uiState.update {
            it.copy(vectorizeUi = ui.copy(params = nextParams, working = true))
        }
        recomputeVectorizeTraceAsync()
    }

    fun toggleVectorizeRemoveBackground(remove: Boolean) {
        val ui = _uiState.value.vectorizeUi ?: return
        val bgSlot = ui.detectedBackgroundSlotId
        val nextDraft = if (bgSlot != null) {
            applyBackgroundRemovalToDraft(ui.draft, bgSlot, remove)
        } else {
            ui.draft
        }
        _uiState.update {
            it.copy(
                vectorizeUi = ui.copy(
                    draft = nextDraft,
                    params = ui.params.copy(removeBackground = remove),
                    working = true,
                )
            )
        }
        recomputeVectorizeTraceAsync()
    }

    fun reprocessVectorizeColors(maxColors: Int, enhance: Boolean) {
        val ui = _uiState.value.vectorizeUi ?: return
        if (ui.draft.isNative8BitBmp || ui.draft.rawPixelsArgb == null) return
        val nextParams = ui.params.copy(maxColors = maxColors.coerceIn(2, 12), enhance = enhance)
        reprocessVectorizeWithParams(nextParams)
    }

    private fun reprocessVectorizeWithParams(nextParams: TraceParams) {
        val ui = _uiState.value.vectorizeUi ?: return
        val paletteMode = _uiState.value.paletteMode
        val gen = ++vectorizeGeneration
        _uiState.update { it.copy(vectorizeUi = ui.copy(params = nextParams, working = true)) }
        viewModelScope.launch {
            val reprocessed = withContext(Dispatchers.Default) {
                val base = ImageImportProcessor.reprocessNonBmp(
                    current = ui.draft,
                    maxColors = nextParams.maxColors,
                    enhance = nextParams.enhance,
                )
                val paletteFixed = if (paletteMode == PaletteMode.TOP2) {
                    base.copy(
                        slots = base.slots.map { s ->
                            if (s.transparent) s else {
                                val r = (s.sourceArgb shr 16) and 0xFF
                                val g = (s.sourceArgb shr 8) and 0xFF
                                val b = s.sourceArgb and 0xFF
                                s.copy(mappedPhotonIdx = PhotonPalette.nearestPaletteIdx(r, g, b, allowEvo = false))
                            }
                        }
                    )
                } else {
                    base
                }
                val bgSlot = VectorTracerEngine.detectBackgroundSlotId(
                    paletteFixed.slotMap,
                    paletteFixed.rawWidth,
                    paletteFixed.rawHeight,
                    paletteFixed.slots.size,
                )
                val withBg = applyBackgroundRemovalToDraft(paletteFixed, bgSlot, nextParams.removeBackground)
                val pal = PhotonPalette.buildMasterPalette(null)
                val traceRes = VectorTracerEngine.trace(withBg, nextParams, useTargetSize = false)
                val orig = vectorizeOriginalBitmap ?: buildOriginalBitmapForDraft(withBg, pal)
                val preview = VectorTracerEngine.renderPreviewBitmap(traceRes, orig, pal, ui.previewMode)
                Triple(withBg to bgSlot, traceRes, preview)
            }
            if (gen != vectorizeGeneration) {
                reprocessed.third.recycle()
                return@launch
            }
            _uiState.update { s ->
                val cur = s.vectorizeUi ?: return@update s
                s.copy(
                    vectorizeUi = cur.copy(
                        draft = reprocessed.first.first,
                        detectedBackgroundSlotId = reprocessed.first.second,
                        selectedSlotIds = emptySet(),
                        traceResult = reprocessed.second,
                        previewBitmap = reprocessed.third.asImageBitmap(),
                        working = false,
                    )
                )
            }
        }
    }

    fun setVectorizePreviewMode(mode: TracePreviewMode) {
        val ui = _uiState.value.vectorizeUi ?: return
        if (ui.previewMode == mode) return
        val traceRes = ui.traceResult
        if (traceRes == null) {
            _uiState.update { it.copy(vectorizeUi = ui.copy(previewMode = mode)) }
            return
        }
        val gen = ++vectorizeGeneration
        _uiState.update { it.copy(vectorizeUi = ui.copy(previewMode = mode, working = true)) }
        viewModelScope.launch {
            val pal = PhotonPalette.buildMasterPalette(null)
            val preview = withContext(Dispatchers.Default) {
                val orig = vectorizeOriginalBitmap ?: buildOriginalBitmapForDraft(ui.draft, pal)
                VectorTracerEngine.renderPreviewBitmap(traceRes, orig, pal, mode)
            }
            if (gen != vectorizeGeneration) {
                preview.recycle()
                return@launch
            }
            _uiState.update { s ->
                val cur = s.vectorizeUi ?: return@update s
                s.copy(
                    vectorizeUi = cur.copy(
                        previewMode = mode,
                        previewBitmap = preview.asImageBitmap(),
                        working = false,
                    )
                )
            }
        }
    }

    fun toggleVectorizeSlotSelection(slotId: Int) {
        val ui = _uiState.value.vectorizeUi ?: return
        val next = if (slotId in ui.selectedSlotIds) ui.selectedSlotIds - slotId else ui.selectedSlotIds + slotId
        _uiState.update { it.copy(vectorizeUi = ui.copy(selectedSlotIds = next)) }
    }

    fun mergeSelectedVectorizeSlots() {
        val ui = _uiState.value.vectorizeUi ?: return
        if (ui.selectedSlotIds.size < 2) return
        val mergedDraft = ImageImportProcessor.mergeSlots(ui.draft, ui.selectedSlotIds)
        val bgSlot = VectorTracerEngine.detectBackgroundSlotId(
            mergedDraft.slotMap,
            mergedDraft.rawWidth,
            mergedDraft.rawHeight,
            mergedDraft.slots.size,
        )
        _uiState.update {
            it.copy(
                vectorizeUi = ui.copy(
                    draft = mergedDraft,
                    detectedBackgroundSlotId = bgSlot,
                    selectedSlotIds = emptySet(),
                    working = true,
                )
            )
        }
        recomputeVectorizeTraceAsync()
        showToast("Colores fusionados en uno solo")
    }

    fun updateVectorizeSlotColor(slotId: Int, photonIdx: Int) {
        val ui = _uiState.value.vectorizeUi ?: return
        val nextSlots = ui.draft.slots.map { s ->
            if (s.slotId == slotId) s.copy(mappedPhotonIdx = photonIdx, transparent = false) else s
        }
        _uiState.update {
            it.copy(
                vectorizeUi = ui.copy(
                    draft = ui.draft.copy(slots = nextSlots),
                    working = true,
                )
            )
        }
        recomputeVectorizeTraceAsync()
    }

    fun toggleVectorizeSlotTransparent(slotId: Int) {
        val ui = _uiState.value.vectorizeUi ?: return
        val nextSlots = ui.draft.slots.map { s ->
            if (s.slotId == slotId) s.copy(transparent = !s.transparent) else s
        }
        _uiState.update {
            it.copy(
                vectorizeUi = ui.copy(
                    draft = ui.draft.copy(slots = nextSlots),
                    working = true,
                )
            )
        }
        recomputeVectorizeTraceAsync()
    }

    fun updateVectorizeTargetDimensions(w: Int, h: Int) {
        val ui = _uiState.value.vectorizeUi ?: return
        val nextDraft = ui.draft.copy(
            targetWidth = w.coerceIn(4, 4096),
            targetHeight = h.coerceIn(4, 9000),
        )
        _uiState.update { it.copy(vectorizeUi = ui.copy(draft = nextDraft)) }
    }

    private fun recomputeVectorizeTraceAsync() {
        val ui = _uiState.value.vectorizeUi ?: return
        val gen = ++vectorizeGeneration
        val draftSnap = ui.draft
        val paramsSnap = ui.params
        val modeSnap = ui.previewMode
        val palSnap = PhotonPalette.buildMasterPalette(null)

        viewModelScope.launch {
            val pair = withContext(Dispatchers.Default) {
                try {
                    val res = VectorTracerEngine.trace(draftSnap, paramsSnap, useTargetSize = false)
                    val orig = vectorizeOriginalBitmap ?: buildOriginalBitmapForDraft(draftSnap, palSnap)
                    val bmp = VectorTracerEngine.renderPreviewBitmap(res, orig, palSnap, modeSnap)
                    res to bmp
                } catch (_: Throwable) {
                    null
                }
            }
            if (pair == null) {
                if (gen == vectorizeGeneration) {
                    _uiState.update { s ->
                        val cur = s.vectorizeUi ?: return@update s
                        s.copy(vectorizeUi = cur.copy(working = false))
                    }
                    showToast("No se pudo trazar la imagen; prueba con menos colores o una imagen más pequeña")
                }
                return@launch
            }
            val (traceRes, preview) = pair
            if (gen != vectorizeGeneration) {
                preview.recycle()
                return@launch
            }
            _uiState.update { s ->
                val cur = s.vectorizeUi ?: return@update s
                s.copy(
                    vectorizeUi = cur.copy(
                        traceResult = traceRes,
                        previewBitmap = preview.asImageBitmap(),
                        working = false,
                    )
                )
            }
        }
    }

    /**
     * Inserta las capas vectorizadas como objetos [VectorPathObj] editables y escalables en el lienzo.
     * Si se abrió desde un [ImageOverlayObj], reemplaza el overlay en su misma posición y tamaño.
     */
    fun commitVectorizeAsObjects() {
        val ui = _uiState.value.vectorizeUi ?: return
        val traceRes = ui.traceResult
        if (traceRes == null || traceRes.layers.isEmpty()) {
            showToast("No se detectaron contornos vectoriales para insertar")
            return
        }
        val boxW = max(4f, ui.draft.targetWidth.toFloat())
        val boxH = max(4f, ui.draft.targetHeight.toFloat())
        val created = VectorTracerEngine.toVectorPathObjects(
            result = traceRes,
            startId = nextId,
            originX = ui.targetOriginX,
            originY = ui.targetOriginY,
            boxW = boxW,
            boxH = boxH,
            baseName = ui.draft.sourceName.take(18),
        )
        nextId += created.size

        val replaceId = ui.sourceOverlayId
        vectorizeGeneration++
        vectorizeOriginalBitmap?.recycle()
        vectorizeOriginalBitmap = null

        _uiState.update { st ->
            val keptObjects = if (replaceId != null) {
                st.objects.filterNot { it.id == replaceId }
            } else {
                st.objects
            }
            st.copy(
                vectorizeUi = null,
                objects = keptObjects + created,
                selectedId = created.lastOrNull()?.id,
                tool = DrawTool.SELECT,
            )
        }
        pushHistory("Vectorizar (${created.size} capas)")
        showToast(
            "Vectorizado: ${created.size} capas · ${traceRes.totalCurves} curvas Bézier listas en el lienzo",
            3400,
        )
    }

    /**
     * Rasteriza las curvas Bézier vectorizadas directamente al lienzo base 8-bit Photon
     * al tamaño destino (agujas × pasadas) con ZERO anti-aliasing.
     */
    fun commitVectorizeToBase() {
        val ui = _uiState.value.vectorizeUi ?: return
        val traceRes = ui.traceResult
        if (traceRes == null || traceRes.layers.isEmpty()) {
            showToast("No se detectaron contornos para aplicar al BMP")
            return
        }
        val targetW = ui.draft.targetWidth.coerceIn(16, 4096)
        val targetH = ui.draft.targetHeight.coerceIn(16, 9000)
        val bgIdx = ui.detectedBackgroundSlotId
            ?.let { id -> ui.draft.slots.firstOrNull { it.slotId == id }?.mappedPhotonIdx }
            ?: 5
        val sourceName = ui.draft.sourceName

        vectorizeGeneration++
        vectorizeOriginalBitmap?.recycle()
        vectorizeOriginalBitmap = null

        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, vectorizeUi = null) }
            val result = withContext(Dispatchers.Default) {
                val pal = PhotonPalette.buildMasterPalette(null)
                val idxBuf = VectorTracerEngine.rasterizeTraceToIndexBuffer(
                    result = traceRes,
                    targetW = targetW,
                    targetH = targetH,
                    backgroundIdx = bgIdx,
                )
                val bmp = BmpCodec.indicesToBitmap(idxBuf, targetW, targetH, pal)
                Triple(pal, idxBuf, bmp)
            }
            palette = result.first
            baseIdx = result.second
            baseTransparent = null
            val oldBmp = backingBitmap
            val oldMask = backingProtectedBitmap
            backingBitmap = result.third
            backingProtectedBitmap = null
            nextId = 1
            nextGroupId = 1
            nextJointId = 1
            history.clear()
            historyPos = -1

            _uiState.update {
                it.copy(
                    fileName = "${sourceName}_vec",
                    canvasWidth = targetW,
                    canvasHeight = targetH,
                    baseBitmap = result.third.asImageBitmap(),
                    protectedMaskBitmap = null,
                    protectedColors = emptySet(),
                    objects = emptyList(),
                    draftObject = null,
                    selectedId = null,
                    selectedIds = emptySet(),
                    endpointJoints = emptyList(),
                    pendingConfirmObjectId = null,
                    pendingCurveJoin = null,
                    pinnedCurveHandleIds = emptySet(),
                    disconnectJointCandidates = null,
                    areaSelection = null,
                    draftAreaRect = null,
                    areaTargetMode = AreaTargetMode.BASE_CANVAS,
                    areaDetectedLayerIds = emptyList(),
                    hasTransparentCutouts = false,
                    isBusy = false,
                )
            }
            oldBmp?.recycle()
            oldMask?.recycle()
            pushHistory("Vectorizar a BMP", includeBase = true)
            fitToScreen()
            showToast("BMP vectorizado limpio ${targetW}×${targetH} · ${traceRes.totalCurves} curvas", 3600)
        }
    }

    /**
     * Exporta el resultado vectorizado a un archivo `.svg` estándar compatible con CorelDRAW.
     */
    fun exportVectorizeSvgToUri(contentResolver: ContentResolver, uri: Uri) {
        val ui = _uiState.value.vectorizeUi ?: return
        val traceRes = ui.traceResult
        if (traceRes == null || traceRes.layers.isEmpty()) {
            showToast("No hay curvas vectoriales para exportar a SVG")
            return
        }
        val palSnap = PhotonPalette.buildMasterPalette(null)
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val ok = withContext(Dispatchers.IO) {
                try {
                    val svgText = VectorTracerEngine.exportToSvg(traceRes, palSnap)
                    contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(svgText.toByteArray(Charsets.UTF_8))
                        out.flush()
                    }
                    true
                } catch (_: Throwable) {
                    false
                }
            }
            _uiState.update { it.copy(isBusy = false) }
            showToast(
                if (ok) "SVG exportado (${traceRes.layers.size} capas · ${traceRes.totalCurves} curvas) listo para CorelDRAW"
                else "Error al guardar el archivo SVG",
                3600,
            )
        }
    }

    // =========================================================================
    // ACTUALIZACIONES OTA VÍA GITHUB RELEASES (vn-1993/photon-bmp)
    // =========================================================================

    fun checkUpdatesOnStartupIfNeeded() {
        if (hasCheckedStartupUpdate) return
        hasCheckedStartupUpdate = true
        checkForGitHubUpdates(manual = false)
    }

    // =========================================================================
    // PANTALLA INICIAL PICSART + BIBLIOTECA GITHUB (SDI / DIS / PAT)
    // =========================================================================

    fun setShowHomeScreen(show: Boolean) {
        _uiState.update {
            it.copy(
                showHomeScreen = show,
                hasEnteredStudio = if (!show) true else it.hasEnteredStudio,
            )
        }
    }

    fun setLibraryCategory(category: LibraryCategory?) {
        _uiState.update { it.copy(libraryCategory = category) }
    }

    fun loadGitHubLibraryIfNeeded(context: Context) {
        if (hasLoadedLibraryOnce) return
        hasLoadedLibraryOnce = true
        fetchGitHubLibrary(context, forceRefresh = false)
    }

    fun refreshGitHubLibrary(context: Context) {
        fetchGitHubLibrary(context, forceRefresh = true)
    }

    private fun fetchGitHubLibrary(context: Context, forceRefresh: Boolean) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            _uiState.update { it.copy(libraryLoading = true, libraryError = null) }
            val result = withContext(Dispatchers.IO) {
                GitHubLibraryManager.fetchAllCategories(appContext, forceRefresh = forceRefresh)
            }
            _uiState.update {
                it.copy(
                    libraryItems = result.items,
                    libraryLoading = false,
                    libraryError = result.errorMessage,
                )
            }
        }
    }

    /**
     * Descarga (con caché local por SHA) y abre el archivo `.bmp` asociado a una tarjeta
     * de las carpetas `SDI`, `DIS` o `PAT` de GitHub como lienzo principal 8-bit exacto.
     */
    fun openGitHubTemplateAsBase(context: Context, item: GitHubTemplateItem) {
        if (_uiState.value.libraryOpeningItemId != null) return
        val appContext = context.applicationContext
        viewModelScope.launch {
            _uiState.update { it.copy(libraryOpeningItemId = item.id) }
            val loaded = withContext(Dispatchers.IO) {
                try {
                    val rawBytes = GitHubLibraryManager.downloadBmpBytes(appContext, item)
                        ?: return@withContext null
                    val decoded = BmpCodec.decodeImageBytes(rawBytes) ?: return@withContext null
                    val bmp = BmpCodec.indicesToBitmap(
                        decoded.indices,
                        decoded.width,
                        decoded.height,
                        decoded.palette,
                    )
                    decoded to bmp
                } catch (_: Throwable) {
                    null
                }
            }

            if (loaded == null) {
                _uiState.update { it.copy(libraryOpeningItemId = null) }
                showToast("No se pudo descargar o abrir ${item.bmpFileName}")
                return@launch
            }

            val (decoded, bmp) = loaded
            palette = decoded.palette
            baseIdx = decoded.indices
            baseTransparent = null
            val oldBmp = backingBitmap
            val oldMask = backingProtectedBitmap
            backingBitmap = bmp
            backingProtectedBitmap = null
            nextId = 1
            nextGroupId = 1
            nextJointId = 1
            history.clear()
            historyPos = -1

            _uiState.update {
                it.copy(
                    fileName = item.baseName,
                    canvasWidth = decoded.width,
                    canvasHeight = decoded.height,
                    baseBitmap = bmp.asImageBitmap(),
                    protectedMaskBitmap = null,
                    protectedColors = emptySet(),
                    objects = emptyList(),
                    draftObject = null,
                    selectedId = null,
                    selectedIds = emptySet(),
                    endpointJoints = emptyList(),
                    pendingConfirmObjectId = null,
                    pendingCurveJoin = null,
                    pinnedCurveHandleIds = emptySet(),
                    disconnectJointCandidates = null,
                    areaSelection = null,
                    draftAreaRect = null,
                    areaTargetMode = AreaTargetMode.BASE_CANVAS,
                    areaDetectedLayerIds = emptyList(),
                    hasTransparentCutouts = false,
                    showHomeScreen = false,
                    hasEnteredStudio = true,
                    libraryOpeningItemId = null,
                    isBusy = false,
                )
            }
            oldBmp?.recycle()
            oldMask?.recycle()
            viewModelScope.launch(Dispatchers.IO) {
                RecentWorksManager.record(
                    context = appContext,
                    name = item.displayTitle,
                    width = decoded.width,
                    height = decoded.height,
                    bitmap = bmp,
                    templateId = item.id,
                )
            }
            pushHistory("Plantilla ${item.category.label}: ${item.baseName}", includeBase = true)
            fitToScreen()
            showToast("${item.category.label}: ${item.displayTitle} (${decoded.width}×${decoded.height})", 3200)
        }
    }

    /**
     * Descarga el `.bmp` de GitHub y lo abre en el diálogo «Importar Encima» como capa flotante.
     */
    fun importGitHubTemplateAsOverlay(context: Context, item: GitHubTemplateItem) {
        if (_uiState.value.libraryOpeningItemId != null) return
        val appContext = context.applicationContext
        val palSnap = palette.copyOf()
        viewModelScope.launch {
            _uiState.update { it.copy(libraryOpeningItemId = item.id) }
            val prepared = withContext(Dispatchers.IO) {
                try {
                    val rawBytes = GitHubLibraryManager.downloadBmpBytes(appContext, item)
                        ?: return@withContext null
                    val draft = ImageImportProcessor.prepareFromBytes(
                        bytes = rawBytes,
                        sourceName = item.baseName,
                        maxColors = 8,
                        enhance = false,
                    ) ?: return@withContext null
                    val preview = draft.buildPreviewBitmap(palSnap)
                    draft to preview
                } catch (_: Throwable) {
                    null
                }
            }
            if (prepared == null) {
                _uiState.update { it.copy(libraryOpeningItemId = null) }
                showToast("No se pudo importar ${item.bmpFileName}")
                return@launch
            }
            _uiState.update {
                it.copy(
                    libraryOpeningItemId = null,
                    showHomeScreen = false,
                    hasEnteredStudio = true,
                    importOverlayUi = ImportOverlayUiState(
                        draft = prepared.first,
                        previewBitmap = prepared.second.asImageBitmap(),
                    ),
                )
            }
        }
    }

    fun checkForGitHubUpdates(manual: Boolean = true) {
        if (_uiState.value.checkingUpdates) return
        viewModelScope.launch {
            _uiState.update { it.copy(checkingUpdates = true) }
            if (manual) {
                showToast("Buscando actualizaciones en GitHub…", 2000)
            }
            val result = withContext(Dispatchers.IO) {
                GitHubUpdateManager.checkForUpdate(
                    currentVersionName = BuildConfig.VERSION_NAME,
                    currentVersionCode = BuildConfig.VERSION_CODE,
                )
            }
            _uiState.update { it.copy(checkingUpdates = false) }
            when (result) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _uiState.update {
                        it.copy(
                            updateUi = UpdateUiState(
                                release = result.release,
                                totalBytes = result.release.apkSizeBytes,
                            )
                        )
                    }
                }
                is UpdateCheckResult.UpToDate -> {
                    if (manual) {
                        val msg = if (result.latestTag == null) {
                            "Tienes v${result.currentVersion} · Aún no hay releases publicados en GitHub"
                        } else {
                            "Photon BMP está al día (v${result.currentVersion})"
                        }
                        showToast(msg, 3200)
                    }
                }
                is UpdateCheckResult.Error -> {
                    if (manual) {
                        showToast(result.message, 3400)
                    }
                }
            }
        }
    }

    fun dismissUpdateDialog() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        _uiState.update { it.copy(updateUi = null) }
    }

    fun downloadAndInstallUpdate(context: Context) {
        val upd = _uiState.value.updateUi ?: return
        if (upd.downloading) return
        val apkUrl = upd.release.apkDownloadUrl
        if (apkUrl == null) {
            GitHubUpdateManager.openReleasesInBrowser(context, upd.release.htmlUrl)
            return
        }
        val appContext = context.applicationContext
        updateDownloadJob?.cancel()
        updateDownloadJob = viewModelScope.launch {
            _uiState.update { s ->
                s.copy(
                    updateUi = s.updateUi?.copy(
                        downloading = true,
                        downloadedBytes = 0L,
                        totalBytes = upd.release.apkSizeBytes,
                        errorMessage = null,
                        needsInstallPermission = false,
                    )
                )
            }
            try {
                val apkFile = withContext(Dispatchers.IO) {
                    GitHubUpdateManager.downloadApk(
                        context = appContext,
                        downloadUrl = apkUrl,
                        expectedBytes = upd.release.apkSizeBytes,
                    ) { downloaded, total ->
                        _uiState.update { s ->
                            s.copy(
                                updateUi = s.updateUi?.copy(
                                    downloadedBytes = downloaded,
                                    totalBytes = total,
                                )
                            )
                        }
                    }
                }
                val canInstall = GitHubUpdateManager.canRequestPackageInstalls(appContext)
                _uiState.update { s ->
                    s.copy(
                        updateUi = s.updateUi?.copy(
                            downloading = false,
                            downloadedApkPath = apkFile.absolutePath,
                            needsInstallPermission = !canInstall,
                            errorMessage = null,
                        )
                    )
                }
                if (canInstall) {
                    GitHubUpdateManager.launchApkInstaller(appContext, apkFile)
                } else {
                    showToast("Activa «Permitir desde esta fuente» para completar la instalación", 3800)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                _uiState.update { s ->
                    s.copy(
                        updateUi = s.updateUi?.copy(
                            downloading = false,
                            errorMessage = e.localizedMessage ?: "No se pudo descargar la actualización",
                        )
                    )
                }
            }
        }
    }

    fun installDownloadedUpdate(context: Context) {
        val upd = _uiState.value.updateUi ?: return
        val path = upd.downloadedApkPath ?: return
        val apkFile = File(path)
        if (!apkFile.exists()) {
            downloadAndInstallUpdate(context)
            return
        }
        val appContext = context.applicationContext
        if (!GitHubUpdateManager.canRequestPackageInstalls(appContext)) {
            _uiState.update { s ->
                s.copy(updateUi = s.updateUi?.copy(needsInstallPermission = true))
            }
            GitHubUpdateManager.openInstallPermissionSettings(appContext)
            return
        }
        _uiState.update { s ->
            s.copy(updateUi = s.updateUi?.copy(needsInstallPermission = false))
        }
        GitHubUpdateManager.launchApkInstaller(appContext, apkFile)
    }

    fun startAlignOverlay(overlayId: Int) {
        val overlay = _uiState.value.objects.firstOrNull { it.id == overlayId } as? ImageOverlayObj ?: return
        if (overlay.locked) {
            showToast("Imagen bloqueada — desbloquéala primero")
            return
        }
        val nextAlpha = if (overlay.previewAlpha >= 0.98f) 0.72f else overlay.previewAlpha
        _uiState.update { st ->
            st.copy(
                objects = st.objects.map { o ->
                    if (o.id == overlayId && o is ImageOverlayObj) o.copy(previewAlpha = nextAlpha) else o
                },
                selectedId = overlayId,
                aligningOverlayId = overlayId,
                tool = DrawTool.SELECT,
            )
        }
    }

    fun setAlignStepPx(step: Int) {
        _uiState.update { it.copy(alignStepPx = step.coerceIn(1, 200)) }
    }

    fun nudgeAligningOverlay(dx: Int, dy: Int) {
        val targetId = _uiState.value.aligningOverlayId ?: return
        _uiState.update { st ->
            val updated = st.objects.map { o ->
                if (o.id == targetId && o is ImageOverlayObj) {
                    o.copy(x = round(o.x + dx), y = round(o.y + dy))
                } else {
                    o
                }
            }
            st.copy(objects = updated)
        }
    }

    fun setAligningOverlayPosition(x: Int, y: Int) {
        val targetId = _uiState.value.aligningOverlayId ?: return
        _uiState.update { st ->
            val updated = st.objects.map { o ->
                if (o.id == targetId && o is ImageOverlayObj) {
                    o.copy(x = x.toFloat(), y = y.toFloat())
                } else {
                    o
                }
            }
            st.copy(objects = updated)
        }
    }

    fun setAligningOverlayOpacity(alpha: Float) {
        val targetId = _uiState.value.aligningOverlayId ?: return
        val clamped = alpha.coerceIn(0.10f, 1.0f)
        _uiState.update { st ->
            val updated = st.objects.map { o ->
                if (o.id == targetId && o is ImageOverlayObj) o.copy(previewAlpha = clamped) else o
            }
            st.copy(objects = updated)
        }
    }

    fun finishAlignOverlay(bakeToBase: Boolean) {
        val st = _uiState.value
        val targetId = st.aligningOverlayId ?: return
        val overlay = st.objects.firstOrNull { it.id == targetId } as? ImageOverlayObj
        if (overlay == null) {
            _uiState.update { it.copy(aligningOverlayId = null) }
            return
        }

        if (!bakeToBase) {
            _uiState.update { s ->
                s.copy(
                    objects = s.objects.map { o ->
                        if (o.id == targetId && o is ImageOverlayObj) o.copy(previewAlpha = 1f) else o
                    },
                    aligningOverlayId = null,
                    selectedId = targetId,
                )
            }
            pushHistory("Alinear capa")
            val rx = overlay.x.roundToInt()
            val ry = overlay.y.roundToInt()
            showToast("Capa alineada en X:$rx Y:$ry (Aguja ${rx + 1}, Pasada ${ry + 1})")
            return
        }

        // Bake aligned overlay directly onto the base BMP at its exact (x, y) position, respecting protectedColors!
        val w = st.canvasWidth
        val h = st.canvasHeight
        val baseSnap = baseIdx.copyOf()
        val transSnap = baseTransparent?.copyOf()
        val palSnap = palette.copyOf()
        val protColors = st.protectedColors
        val cleanOverlay = overlay.copy(previewAlpha = 1f)

        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = withContext(Dispatchers.Default) {
                val merged = HardRasterizer.rasterizeAllToIndexBuffer(
                    baseIdx = baseSnap,
                    width = w,
                    height = h,
                    objects = listOf(cleanOverlay),
                    protectedColors = protColors,
                )
                val nextTrans = if (transSnap != null) {
                    var anyRemaining = false
                    for (i in merged.indices) {
                        if (transSnap[i] && merged[i] != baseSnap[i]) {
                            transSnap[i] = false
                        }
                        if (transSnap[i]) anyRemaining = true
                    }
                    if (anyRemaining) transSnap else null
                } else {
                    null
                }
                val bmp = BmpCodec.indicesToBitmap(merged, w, h, palSnap, nextTrans)
                Triple(merged, nextTrans, bmp)
            }
            baseIdx = result.first
            baseTransparent = result.second
            val oldBmp = backingBitmap
            backingBitmap = result.third
            _uiState.update { s ->
                s.copy(
                    baseBitmap = result.third.asImageBitmap(),
                    objects = s.objects.filterNot { it.id == targetId },
                    selectedId = if (s.selectedId == targetId) null else s.selectedId,
                    aligningOverlayId = null,
                    hasTransparentCutouts = result.second != null,
                    isBusy = false,
                )
            }
            oldBmp?.recycle()
            if (protColors.isNotEmpty()) {
                rebuildProtectedMaskAsync(protColors)
            }
            pushHistory("Aplicar importación alineada", includeBase = true)
            val rx = cleanOverlay.x.roundToInt()
            val ry = cleanOverlay.y.roundToInt()
            showToast("Aplicado al BMP en X:$rx Y:$ry (Aguja ${rx + 1}, Pasada ${ry + 1})", 3600)
        }
    }

    /**
     * Permanently bakes any floating ImageOverlayObj (e.g. mirrored cut or copied area) into the base BMP.
     * Delega en [bakeObjectToBase], que acepta cualquier tipo de objeto.
     */
    fun bakeOverlayToBase(overlayId: Int) = bakeObjectToBase(overlayId)

    /**
     * Permanently bakes ANY vector object (línea, curva, forma u overlay de imagen) into the base BMP,
     * respecting protectedColors, and removes it from the object list.
     */
    fun bakeObjectToBase(objectId: Int) {
        val st = _uiState.value
        val obj = st.objects.firstOrNull { it.id == objectId } ?: return
        val w = st.canvasWidth
        val h = st.canvasHeight
        val baseSnap = baseIdx.copyOf()
        val transSnap = baseTransparent?.copyOf()
        val palSnap = palette.copyOf()
        val protColors = st.protectedColors
        val cleanObj = if (obj is ImageOverlayObj) obj.copy(previewAlpha = 1f) else obj

        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = withContext(Dispatchers.Default) {
                val merged = HardRasterizer.rasterizeAllToIndexBuffer(
                    baseIdx = baseSnap,
                    width = w,
                    height = h,
                    objects = listOf(cleanObj),
                    protectedColors = protColors,
                )
                val nextTrans = if (transSnap != null) {
                    var anyRemaining = false
                    for (i in merged.indices) {
                        if (transSnap[i] && merged[i] != baseSnap[i]) {
                            transSnap[i] = false
                        }
                        if (transSnap[i]) anyRemaining = true
                    }
                    if (anyRemaining) transSnap else null
                } else {
                    null
                }
                val bmp = BmpCodec.indicesToBitmap(merged, w, h, palSnap, nextTrans)
                Triple(merged, nextTrans, bmp)
            }
            baseIdx = result.first
            baseTransparent = result.second
            val oldBmp = backingBitmap
            backingBitmap = result.third
            _uiState.update { s ->
                s.copy(
                    baseBitmap = result.third.asImageBitmap(),
                    objects = s.objects.filterNot { it.id == objectId },
                    selectedId = if (s.selectedId == objectId) null else s.selectedId,
                    aligningOverlayId = if (s.aligningOverlayId == objectId) null else s.aligningOverlayId,
                    hasTransparentCutouts = result.second != null,
                    isBusy = false,
                )
            }
            oldBmp?.recycle()
            if (protColors.isNotEmpty()) {
                rebuildProtectedMaskAsync(protColors)
            }
            pushHistory("Aplicar capa al BMP", includeBase = true)
            showToast("Capa aplicada al BMP base")
        }
    }

    /**
     * Bakes ALL visible objects into the base BMP in a single rasterization pass and empties
     * the object list. Hidden objects are not rasterized (and are discarded with the list).
     */
    fun bakeAllObjectsToBase() {
        val st = _uiState.value
        val visibleObjs = st.objects.filter { !it.hidden }
        if (visibleObjs.isEmpty()) {
            showToast("No hay capas para aplicar")
            return
        }
        val w = st.canvasWidth
        val h = st.canvasHeight
        val baseSnap = baseIdx.copyOf()
        val transSnap = baseTransparent?.copyOf()
        val palSnap = palette.copyOf()
        val protColors = st.protectedColors
        val cleanObjs = visibleObjs.map { o -> if (o is ImageOverlayObj) o.copy(previewAlpha = 1f) else o }

        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = withContext(Dispatchers.Default) {
                val merged = HardRasterizer.rasterizeAllToIndexBuffer(
                    baseIdx = baseSnap,
                    width = w,
                    height = h,
                    objects = cleanObjs,
                    protectedColors = protColors,
                )
                val nextTrans = if (transSnap != null) {
                    var anyRemaining = false
                    for (i in merged.indices) {
                        if (transSnap[i] && merged[i] != baseSnap[i]) {
                            transSnap[i] = false
                        }
                        if (transSnap[i]) anyRemaining = true
                    }
                    if (anyRemaining) transSnap else null
                } else {
                    null
                }
                val bmp = BmpCodec.indicesToBitmap(merged, w, h, palSnap, nextTrans)
                Triple(merged, nextTrans, bmp)
            }
            baseIdx = result.first
            baseTransparent = result.second
            val oldBmp = backingBitmap
            backingBitmap = result.third
            _uiState.update { s ->
                s.copy(
                    baseBitmap = result.third.asImageBitmap(),
                    objects = emptyList(),
                    selectedId = null,
                    aligningOverlayId = null,
                    hasTransparentCutouts = result.second != null,
                    isBusy = false,
                )
            }
            oldBmp?.recycle()
            if (protColors.isNotEmpty()) {
                rebuildProtectedMaskAsync(protColors)
            }
            pushHistory("Aplicar todo al BMP", includeBase = true)
            showToast("Todas las capas aplicadas al BMP")
        }
    }

    // =========================================================================
    // AREA SELECTION (COPY ON MOVE/MIRROR/ROTATE · 2-SECOND HOLD CUT TO TRANSPARENT)
    // =========================================================================
    enum class AreaTransformAction { FLIP_H, FLIP_V, ROTATE_90 }

    fun updateDraftAreaSelection(x0: Float, y0: Float, x1: Float, y1: Float) {
        val st = _uiState.value
        val rect = AreaSelectionEngine.clampRect(
            x0 = x0.roundToInt(),
            y0 = y0.roundToInt(),
            x1 = x1.roundToInt(),
            y1 = y1.roundToInt(),
            canvasW = st.canvasWidth,
            canvasH = st.canvasHeight,
        )
        _uiState.update {
            it.copy(
                draftAreaRect = rect,
                pointerX = x1.roundToInt(),
                pointerY = y1.roundToInt(),
                measureText = if (rect != null) "Área ${rect.width}×${rect.height}px" else null,
            )
        }
    }

    private fun detectLayersForArea(st: StudioUiState, rect: AreaSelectionRect): List<Int> {
        val hits = VectorGeometry.findObjectsIntersectingRect(
            objects = st.objects,
            left = rect.x.toFloat(),
            top = rect.y.toFloat(),
            right = rect.right.toFloat(),
            bottom = rect.bottom.toFloat(),
        )
        if (hits.isEmpty()) return emptyList()
        val hitGroups = hits.mapNotNull { it.groupId }.toSet()
        val hitIds = hits.map { it.id }.toSet()
        return st.objects
            .filter { !it.hidden && !it.locked && (it.id in hitIds || (it.groupId != null && it.groupId in hitGroups)) }
            .map { it.id }
    }

    fun chooseAreaTargetBaseCanvas() {
        _uiState.update {
            it.copy(
                areaTargetMode = AreaTargetMode.BASE_CANVAS,
                selectedId = null,
                selectedIds = emptySet(),
            )
        }
    }

    fun chooseAreaTargetFloatingLayers() {
        val st = _uiState.value
        val ids = st.areaDetectedLayerIds.filter { id ->
            st.objects.any { it.id == id && !it.hidden && !it.locked }
        }
        if (ids.isEmpty()) {
            _uiState.update {
                it.copy(
                    areaTargetMode = AreaTargetMode.BASE_CANVAS,
                    areaDetectedLayerIds = emptyList(),
                    selectedId = null,
                    selectedIds = emptySet(),
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                areaTargetMode = AreaTargetMode.FLOATING_LAYERS,
                selectedIds = ids.toSet(),
                selectedId = ids.last(),
            )
        }
    }

    fun commitDraftAreaSelection() {
        val st = _uiState.value
        val draft = st.draftAreaRect
        if (draft == null) {
            _uiState.update { it.copy(draftAreaRect = null, measureText = null) }
            return
        }
        val composite = buildCompositeIndexBuffer(st)
        val detected = AreaSelectionEngine.detectColorsInArea(
            compositeBuf = composite,
            canvasW = st.canvasWidth,
            canvasH = st.canvasHeight,
            rect = draft,
            transparentMask = baseTransparent,
        )
        val committed = draft.copy(detectedColors = detected)
        val hitLayerIds = detectLayersForArea(st, committed)
        val nextMode = if (hitLayerIds.isNotEmpty()) AreaTargetMode.ASK_USER else AreaTargetMode.BASE_CANVAS
        _uiState.update {
            it.copy(
                areaSelection = committed,
                draftAreaRect = null,
                areaTargetMode = nextMode,
                areaDetectedLayerIds = hitLayerIds,
                selectedId = null,
                selectedIds = emptySet(),
                measureText = null,
            )
        }
        if (hitLayerIds.isNotEmpty()) {
            showToast("Se detectaron ${hitLayerIds.size} capas en el área · Elige dónde trabajar", 3400)
        } else {
            showToast("Área ${committed.width}×${committed.height}px · Arrastra para COPIAR · Mantén 2s para CORTAR", 3200)
        }
    }

    fun selectEntireCanvasArea() {
        val st = _uiState.value
        val fullRect = AreaSelectionRect(
            x = 0,
            y = 0,
            width = st.canvasWidth,
            height = st.canvasHeight,
            cutOriginal = false,
            keepOnlyColorIdx = st.areaSelection?.keepOnlyColorIdx,
        )
        val composite = buildCompositeIndexBuffer(st)
        val detected = AreaSelectionEngine.detectColorsInArea(
            compositeBuf = composite,
            canvasW = st.canvasWidth,
            canvasH = st.canvasHeight,
            rect = fullRect,
            transparentMask = baseTransparent,
        )
        val committed = fullRect.copy(detectedColors = detected)
        val hitLayerIds = detectLayersForArea(st, committed)
        val nextMode = if (hitLayerIds.isNotEmpty()) AreaTargetMode.ASK_USER else AreaTargetMode.BASE_CANVAS
        _uiState.update {
            it.copy(
                tool = DrawTool.AREA_SELECT,
                areaSelection = committed,
                draftAreaRect = null,
                areaTargetMode = nextMode,
                areaDetectedLayerIds = hitLayerIds,
                selectedId = null,
                selectedIds = emptySet(),
            )
        }
        if (hitLayerIds.isNotEmpty()) {
            showToast("Se detectaron ${hitLayerIds.size} capas en el área · Elige dónde trabajar", 3400)
        } else {
            showToast("Área entera seleccionada (${st.canvasWidth}×${st.canvasHeight}) · Ajusta o pulsa ✓ Confirmar", 3200)
        }
    }

    fun extendAreaSelectionFullWidth() {
        val st = _uiState.value
        val cur = st.areaSelection
        val rect = if (cur != null) {
            cur.copy(x = 0, width = st.canvasWidth, confirmed = false)
        } else {
            val h = (st.canvasHeight / 2).coerceAtLeast(2)
            val y = ((st.canvasHeight - h) / 2).coerceAtLeast(0)
            AreaSelectionRect(x = 0, y = y, width = st.canvasWidth, height = h, confirmed = false)
        }
        val composite = buildCompositeIndexBuffer(st)
        val detected = AreaSelectionEngine.detectColorsInArea(
            compositeBuf = composite,
            canvasW = st.canvasWidth,
            canvasH = st.canvasHeight,
            rect = rect,
            transparentMask = baseTransparent,
        )
        val committed = rect.copy(detectedColors = detected)
        val hitLayerIds = detectLayersForArea(st, committed)
        _uiState.update {
            it.copy(
                tool = DrawTool.AREA_SELECT,
                areaSelection = committed,
                draftAreaRect = null,
                pickingAreaBgColor = false,
                areaTargetMode = if (hitLayerIds.isNotEmpty()) AreaTargetMode.ASK_USER else AreaTargetMode.BASE_CANVAS,
                areaDetectedLayerIds = hitLayerIds,
                selectedId = null,
                selectedIds = emptySet(),
            )
        }
        showToast("Selección a todo lo ancho (${committed.width}×${committed.height}) · Pulsa ✓ Confirmar", 2800)
    }

    fun extendAreaSelectionFullHeight() {
        val st = _uiState.value
        val cur = st.areaSelection
        val rect = if (cur != null) {
            cur.copy(y = 0, height = st.canvasHeight, confirmed = false)
        } else {
            val w = (st.canvasWidth / 2).coerceAtLeast(2)
            val x = ((st.canvasWidth - w) / 2).coerceAtLeast(0)
            AreaSelectionRect(x = x, y = 0, width = w, height = st.canvasHeight, confirmed = false)
        }
        val composite = buildCompositeIndexBuffer(st)
        val detected = AreaSelectionEngine.detectColorsInArea(
            compositeBuf = composite,
            canvasW = st.canvasWidth,
            canvasH = st.canvasHeight,
            rect = rect,
            transparentMask = baseTransparent,
        )
        val committed = rect.copy(detectedColors = detected)
        val hitLayerIds = detectLayersForArea(st, committed)
        _uiState.update {
            it.copy(
                tool = DrawTool.AREA_SELECT,
                areaSelection = committed,
                draftAreaRect = null,
                pickingAreaBgColor = false,
                areaTargetMode = if (hitLayerIds.isNotEmpty()) AreaTargetMode.ASK_USER else AreaTargetMode.BASE_CANVAS,
                areaDetectedLayerIds = hitLayerIds,
                selectedId = null,
                selectedIds = emptySet(),
            )
        }
        showToast("Selección a todo lo largo (${committed.width}×${committed.height}) · Pulsa ✓ Confirmar", 2800)
    }

    fun reopenAreaSelectionFrame() {
        val cur = _uiState.value.areaSelection ?: return
        _uiState.update {
            it.copy(
                areaSelection = cur.copy(confirmed = false),
                pickingAreaBgColor = false,
            )
        }
    }

    fun startAreaStretchShrinkBgPick() {
        val cur = _uiState.value.areaSelection ?: return
        if (!cur.confirmed) return
        _uiState.update { it.copy(pickingAreaBgColor = true, pickingDoubleMirrorColor = false, doubleMirrorYRange = null) }
        showToast("Toca un color en la barra o sobre el dibujo para el fondo", 3600)
    }

    fun cancelAreaBgColorPick() {
        _uiState.update { it.copy(pickingAreaBgColor = false) }
    }

    fun startDoubleMirrorColorPick(yRange: Pair<Int, Int>? = null) {
        val st = _uiState.value
        val w = st.canvasWidth
        if (w < 4 || st.canvasHeight <= 0) {
            showToast("El lienzo debe medir al menos 4 px de ancho para doble espejo")
            return
        }
        val mid = w / 2
        val q1 = mid / 2
        val q3 = mid + (w - mid) / 2
        val clampedRange = yRange?.let { (s, e) ->
            val y0 = s.coerceIn(0, st.canvasHeight - 1)
            val y1 = e.coerceIn(y0 + 1, st.canvasHeight)
            y0 to y1
        }
        _uiState.update {
            it.copy(
                pickingDoubleMirrorColor = true,
                pickingAreaBgColor = false,
                doubleMirrorYRange = clampedRange,
                showStudioMenu = false,
                pendingFill = null,
            )
        }
        val bandSuffix = if (clampedRange != null) " (Y:${clampedRange.first + 1}–${clampedRange.second})" else ""
        showToast("Doble espejo (${q1 + 1}–$mid ◀ | ▶ ${mid + 1}–$q3)$bandSuffix: toca el color en la barra o en el dibujo", 4000)
    }

    fun cancelDoubleMirrorColorPick() {
        _uiState.update { it.copy(pickingDoubleMirrorColor = false, doubleMirrorYRange = null) }
    }

    fun setDoubleMirrorSides(sides: DoubleMirrorSides) {
        _uiState.update { it.copy(doubleMirrorSides = sides) }
    }

    fun setDoubleMirrorAsLayer(asLayer: Boolean) {
        _uiState.update { it.copy(doubleMirrorAsLayer = asLayer) }
    }

    fun applyDoubleQuarterColorMirror(targetColorIdx: Int) {
        val st = _uiState.value
        val w = st.canvasWidth
        val h = st.canvasHeight
        if (w < 4 || h <= 0) {
            showToast("El lienzo debe medir al menos 4 px de ancho")
            return
        }
        val mid = w / 2
        val q1 = mid / 2
        val q3 = mid + (w - mid) / 2
        val target = targetColorIdx and 0xFF
        val color = PhotonPalette.colorForIndex(target)
        val composite = buildCompositeIndexBuffer(st)
        val yRange = st.doubleMirrorYRange
        val y0 = yRange?.first ?: 0
        val y1 = yRange?.second ?: h
        val res = AreaSelectionEngine.applyDoubleQuarterColorMirror(
            sourceComposite = composite,
            baseIdx = baseIdx,
            canvasW = w,
            canvasH = h,
            targetColorIdx = target,
            sides = st.doubleMirrorSides,
            yStart = y0,
            yEndExclusive = y1,
            protectedColors = st.protectedColors,
            sourceTransparentMask = if (st.objects.isEmpty()) baseTransparent else null,
            baseTransparent = baseTransparent,
            asFloatingLayer = st.doubleMirrorAsLayer,
            palette = palette,
        )

        if (res.totalMirroredCount == 0) {
            if (res.skippedProtectedCount > 0) {
                showToast("Destino protegido: ${res.skippedProtectedCount} px bloqueados para #${color.idx} ${color.name}. Elige otro color o desprotege.", 3600)
            } else {
                showToast("No hay píxeles de #${color.idx} ${color.name} en ${q1 + 1}–$q3. Toca otro color.", 3200)
            }
            return
        }

        val protNote = if (res.skippedProtectedCount > 0) " (${res.skippedProtectedCount} protegidos omitidos)" else ""
        val extracted = res.overlayPixels
        if (st.doubleMirrorAsLayer && extracted != null) {
            val overlay = ImageOverlayObj(
                id = nextId++,
                name = "Doble espejo #${color.idx}",
                colorIdx = color.idx,
                strokeWidth = 1,
                srcWidth = extracted.width,
                srcHeight = extracted.height,
                slotMap = extracted.slotMap,
                slots = extracted.slots,
                colorIndices = extracted.colorIndices,
                transparentMask = extracted.transparentMask,
                x = res.overlayX.toFloat(),
                y = res.overlayY.toFloat(),
                w = extracted.width.toFloat(),
                h = extracted.height.toFloat(),
            )
            _uiState.update { s ->
                s.copy(
                    objects = s.objects + overlay,
                    selectedId = overlay.id,
                    selectedIds = setOf(overlay.id),
                    pendingConfirmObjectId = overlay.id,
                    tool = DrawTool.SELECT,
                    pickingDoubleMirrorColor = false,
                    doubleMirrorYRange = null,
                    areaSelection = if (yRange != null) null else s.areaSelection,
                    draftAreaRect = if (yRange != null) null else s.draftAreaRect,
                    measureText = null,
                )
            }
            pushHistory("Doble espejo capa #${color.idx}", includeBase = false)
            showToast("Capa #${color.idx} (${color.name}): ${res.leftMirroredCount} px ◀ | ${res.rightMirroredCount} px ▶$protNote · Pulsa ✓ Aplicar", 4000)
        } else {
            baseIdx = res.indices
            baseTransparent = res.transparentMask
            val bmp = BmpCodec.indicesToBitmap(baseIdx, w, h, palette, baseTransparent)
            val oldBmp = backingBitmap
            backingBitmap = bmp
            oldBmp?.recycle()
            if (st.protectedColors.isNotEmpty()) {
                rebuildProtectedMaskAsync(st.protectedColors)
            }
            _uiState.update { s ->
                s.copy(
                    baseBitmap = bmp.asImageBitmap(),
                    hasTransparentCutouts = baseTransparent != null,
                    pickingDoubleMirrorColor = false,
                    doubleMirrorYRange = null,
                    areaSelection = if (yRange != null) null else s.areaSelection,
                    draftAreaRect = if (yRange != null) null else s.draftAreaRect,
                    measureText = null,
                )
            }
            pushHistory("Doble espejo #${color.idx}", includeBase = true)
            showToast("✓ Doble espejo #${color.idx} (${color.name}): ${res.leftMirroredCount} px ◀ | ${res.rightMirroredCount} px ▶$protNote", 3800)
        }
    }

    fun dominantBgCandidateForArea(): Int {
        val st = _uiState.value
        val rect = st.areaSelection
        if (rect != null && rect.detectedColors.isNotEmpty()) {
            return rect.detectedColors.first()
        }
        return if (baseIdx.isNotEmpty()) baseIdx[0].toInt() and 0xFF else 11
    }

    fun sampleCompositeColorAt(imgX: Float, imgY: Float): Int? {
        val st = _uiState.value
        val x = imgX.roundToInt()
        val y = imgY.roundToInt()
        if (x !in 0 until st.canvasWidth || y !in 0 until st.canvasHeight) return null
        val tol = 4f / max(0.05f, st.zoom)
        for (i in st.objects.lastIndex downTo 0) {
            val o = st.objects[i]
            if (o.hidden) continue
            if (o is ImageOverlayObj) {
                if (VectorGeometry.hitTestObject(o, x.toFloat(), y.toFloat(), 0.7f, ignoreLocked = true)) {
                    val lx = (((x - o.x) / max(1f, o.w)) * o.srcWidth).toInt().coerceIn(0, o.srcWidth - 1)
                    val ly = (((y - o.y) / max(1f, o.h)) * o.srcHeight).toInt().coerceIn(0, o.srcHeight - 1)
                    val pos = ly * o.srcWidth + lx
                    if (pos in o.colorIndices.indices && (pos !in o.transparentMask.indices || o.transparentMask[pos].toInt() == 0)) {
                        return o.colorIndices[pos].toInt() and 0xFF
                    }
                }
            } else if (VectorGeometry.hitTestObject(o, x.toFloat(), y.toFloat(), tol, ignoreLocked = true)) {
                val p = o.patternFill
                return p?.pattern?.sampleColorIndex(x, y, p.color1Idx, p.color2Idx, p.transparentBg) ?: o.colorIdx
            }
        }
        return getPixelIndexAt(x.toFloat(), y.toFloat())
    }

    fun applyAreaStretchShrinkWithBgColor(bgColorIdx: Int?) {
        val st = _uiState.value
        val rect = st.areaSelection ?: return
        val w = st.canvasWidth
        val h = st.canvasHeight
        val composite = buildCompositeIndexBuffer(st)
        val extracted = AreaSelectionEngine.extractAreaCopy(
            compositeBuf = composite,
            canvasW = w,
            canvasH = h,
            rect = rect,
            palette = palette,
            baseTransparentMask = baseTransparent,
        )
        if (extracted.opaquePixelCount == 0) {
            _uiState.update { it.copy(pickingAreaBgColor = false) }
            showToast("El área no tiene píxeles visibles")
            return
        }
        val mask = baseTransparent ?: if (bgColorIdx == null) BooleanArray(w * h) else null
        AreaSelectionEngine.fillAreaWithColor(
            baseIdx = baseIdx,
            baseTransparent = mask,
            canvasW = w,
            canvasH = h,
            rect = rect,
            bgColorIdx = bgColorIdx,
            protectedColors = st.protectedColors,
        )
        if (mask != null) baseTransparent = mask
        val bmp = BmpCodec.indicesToBitmap(baseIdx, w, h, palette, baseTransparent)
        val oldBmp = backingBitmap
        backingBitmap = bmp
        oldBmp?.recycle()
        if (st.protectedColors.isNotEmpty()) {
            rebuildProtectedMaskAsync(st.protectedColors)
        }
        val overlay = ImageOverlayObj(
            id = nextId++,
            name = "Área (capa)",
            colorIdx = rect.keepOnlyColorIdx ?: st.colorIdx,
            strokeWidth = 1,
            srcWidth = extracted.width,
            srcHeight = extracted.height,
            slotMap = extracted.slotMap,
            slots = extracted.slots,
            colorIndices = extracted.colorIndices,
            transparentMask = extracted.transparentMask,
            x = rect.x.toFloat(),
            y = rect.y.toFloat(),
            w = extracted.width.toFloat(),
            h = extracted.height.toFloat(),
        )
        _uiState.update { s ->
            s.copy(
                baseBitmap = bmp.asImageBitmap(),
                hasTransparentCutouts = baseTransparent != null,
                objects = s.objects + overlay,
                selectedId = overlay.id,
                selectedIds = setOf(overlay.id),
                pendingConfirmObjectId = overlay.id,
                tool = DrawTool.SELECT,
                areaSelection = null,
                draftAreaRect = null,
                pickingAreaBgColor = false,
                measureText = null,
            )
        }
        pushHistory("Estirar/achicar área", includeBase = true)
        val bgMsg = if (bgColorIdx == null) "transparente" else "#$bgColorIdx ${PhotonPalette.colorForIndex(bgColorIdx).name}"
        showToast("Capa lista (fondo $bgMsg) · Estira/achica y pulsa ✓ Aplicar", 3600)
    }

    fun materializeConfirmedAreaAsLayer(cutOriginal: Boolean) {
        val st = _uiState.value
        val rect = st.areaSelection ?: return
        _uiState.update { it.copy(areaSelection = rect.copy(cutOriginal = cutOriginal)) }
        val res = materializeAreaInternal(action = null, pushHistoryNow = true)
        if (res != null) {
            val (overlay, _) = res
            _uiState.update { s ->
                s.copy(
                    pendingConfirmObjectId = overlay.id,
                    selectedId = overlay.id,
                    selectedIds = setOf(overlay.id),
                    pickingAreaBgColor = false,
                )
            }
        } else {
            showToast("El área no tiene píxeles visibles")
        }
    }

    fun requestCaptureAreaToPattern() {
        val cur = _uiState.value.areaSelection ?: return
        if (!cur.confirmed) return
        _uiState.update { it.copy(showCaptureAreaPatternDialog = true, pickingAreaBgColor = false) }
    }

    fun dismissCaptureAreaToPattern() {
        _uiState.update { it.copy(showCaptureAreaPatternDialog = false) }
    }

    fun confirmCaptureAreaToPattern(name: String, targetW: Int, targetH: Int) {
        val st = _uiState.value
        val rect = st.areaSelection ?: return
        val outW = targetW.coerceIn(1, PatternLimits.MAX_WIDTH)
        val outH = targetH.coerceIn(1, PatternLimits.MAX_HEIGHT)
        val w = st.canvasWidth
        val h = st.canvasHeight
        val composite = buildCompositeIndexBuffer(st).copyOf()
        val transSnap = baseTransparent?.copyOf()
        val palSnap = palette.copyOf()
        val existingContainer = st.containers.firstOrNull { it.width == outW && it.height == outH }
        val container = existingContainer ?: PatternContainer(
            id = "c_${outW}x${outH}_${UUID.randomUUID().toString().take(5)}",
            name = "${outW}×${outH}",
            width = outW,
            height = outH,
            isBuiltIn = false,
        )
        val createdNewContainer = existingContainer == null
        val cleanName = name.trim().ifEmpty { "Área ${outW}×${outH}" }

        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, showCaptureAreaPatternDialog = false) }
            val pattern = withContext(Dispatchers.Default) {
                val extracted = AreaSelectionEngine.extractAreaCopy(
                    compositeBuf = composite,
                    canvasW = w,
                    canvasH = h,
                    rect = rect,
                    palette = palSnap,
                    baseTransparentMask = transSnap,
                )
                AreaSelectionEngine.extractedToStitchPattern(
                    extracted = extracted,
                    patternId = "pat_${UUID.randomUUID().toString().take(8)}",
                    containerId = container.id,
                    name = cleanName,
                    targetW = outW,
                    targetH = outH,
                )
            }
            _uiState.update { s ->
                s.copy(
                    containers = if (createdNewContainer) s.containers + container else s.containers,
                    patterns = s.patterns + pattern,
                    isBusy = false,
                )
            }
            persistPatternLibrary()
            val storedNote = if (outW.toLong() * outH.toLong() > PatternLimits.BINARY_STORAGE_THRESHOLD) " · GZIP" else ""
            showToast("Pattern \"$cleanName\" (${outW}×${outH}$storedNote) guardado", 3600)
        }
    }

    fun activateAreaCutMode() {
        val cur = _uiState.value.areaSelection ?: return
        if (cur.cutOriginal) return
        _uiState.update {
            it.copy(
                areaSelection = cur.copy(cutOriginal = true),
                overlayHoldState = OverlayLongPressState(),
            )
        }
        showToast("MODO CORTE activo: mover/voltear dejará el área original transparente", 3000)
    }

    fun toggleAreaCutMode() {
        val cur = _uiState.value.areaSelection ?: return
        val nextCut = !cur.cutOriginal
        _uiState.update { it.copy(areaSelection = cur.copy(cutOriginal = nextCut)) }
        showToast(
            if (nextCut) "MODO CORTE: dejará el espacio original transparente"
            else "MODO COPIA: conservará el original intacto"
        )
    }

    fun setAreaKeepOnlyColor(colorIdx: Int?) {
        val cur = _uiState.value.areaSelection ?: return
        _uiState.update { it.copy(areaSelection = cur.copy(keepOnlyColorIdx = colorIdx)) }
        if (colorIdx == null) {
            showToast("Todos los colores visibles en el área")
        } else {
            val c = PhotonPalette.colorForIndex(colorIdx)
            showToast("Todo transparente EXCEPTO ${c.name} (idx $colorIdx)")
        }
    }

    fun clearAreaSelection() {
        _uiState.update { st ->
            st.copy(
                areaSelection = null,
                draftAreaRect = null,
                pickingAreaBgColor = false,
                pickingDoubleMirrorColor = false,
                doubleMirrorYRange = null,
                showCaptureAreaPatternDialog = false,
                areaTargetMode = AreaTargetMode.BASE_CANVAS,
                areaDetectedLayerIds = emptyList(),
                selectedId = if (st.tool == DrawTool.AREA_SELECT) null else st.selectedId,
                selectedIds = if (st.tool == DrawTool.AREA_SELECT) emptySet() else st.selectedIds,
                measureText = null,
            )
        }
    }

    /**
     * Synchronously turns the active [AreaSelectionRect] into a floating [ImageOverlayObj]
     * right when the user begins dragging inside the selection.
     * - If `cutOriginal == false` (default): leaves base BMP untouched (Copy mode).
     * - If `cutOriginal == true` (2-second hold): cuts the source region to transparent.
     */
    fun materializeAreaSelectionForDrag(): Pair<ImageOverlayObj, Boolean>? {
        return materializeAreaInternal(action = null, pushHistoryNow = false)
    }

    fun commitMaterializedAreaDrag(didCutBase: Boolean) {
        _uiState.update { it.copy(loupe = it.loupe.copy(active = false), measureText = null) }
        pushHistory(if (didCutBase) "Cortar y mover área" else "Copiar y mover área", includeBase = didCutBase)
    }

    /**
     * Mirrors or rotates the active area selection immediately:
     * behaves identically to moving it — creates a floating copy (leaving original intact)
     * or cuts the original to transparent if 2-second Cut Mode was activated.
     */
    fun transformAreaSelection(action: AreaTransformAction) {
        val res = materializeAreaInternal(action = action, pushHistoryNow = true)
        if (res == null) {
            showToast("El área seleccionada no tiene píxeles visibles con ese filtro")
        }
    }

    private fun buildCompositeIndexBuffer(st: StudioUiState): ByteArray {
        val visibleObjects = st.objects.filterNot { it.hidden }
        if (visibleObjects.isEmpty()) return baseIdx
        return HardRasterizer.rasterizeAllToIndexBuffer(
            baseIdx = baseIdx,
            width = st.canvasWidth,
            height = st.canvasHeight,
            objects = visibleObjects,
            protectedColors = st.protectedColors,
        )
    }

    private fun materializeAreaInternal(
        action: AreaTransformAction?,
        pushHistoryNow: Boolean,
    ): Pair<ImageOverlayObj, Boolean>? {
        val st = _uiState.value
        val rect = st.areaSelection ?: return null
        val w = st.canvasWidth
        val h = st.canvasHeight
        val composite = buildCompositeIndexBuffer(st)
        val extracted = AreaSelectionEngine.extractAreaCopy(
            compositeBuf = composite,
            canvasW = w,
            canvasH = h,
            rect = rect,
            palette = palette,
            baseTransparentMask = baseTransparent,
        )
        if (extracted.opaquePixelCount == 0) return null

        var didCutBase = false
        var newBaseBitmap = st.baseBitmap
        var nextHasCutouts = st.hasTransparentCutouts
        if (rect.cutOriginal) {
            val mask = baseTransparent ?: BooleanArray(w * h)
            val cutCount = AreaSelectionEngine.cutAreaToTransparent(
                baseIdx = baseIdx,
                baseTransparent = mask,
                canvasW = w,
                canvasH = h,
                rect = rect,
                protectedColors = st.protectedColors,
            )
            if (cutCount > 0) {
                baseTransparent = mask
                didCutBase = true
                nextHasCutouts = true
                val bmp = BmpCodec.indicesToBitmap(baseIdx, w, h, palette, baseTransparent)
                val oldBmp = backingBitmap
                backingBitmap = bmp
                newBaseBitmap = bmp.asImageBitmap()
                oldBmp?.recycle()
                if (st.protectedColors.isNotEmpty()) {
                    rebuildProtectedMaskAsync(st.protectedColors)
                }
            }
        }

        val labelPrefix = when {
            action == AreaTransformAction.FLIP_H -> "Espejo H"
            action == AreaTransformAction.FLIP_V -> "Espejo V"
            action == AreaTransformAction.ROTATE_90 -> "Giro 90°"
            rect.cutOriginal -> "Corte"
            else -> "Copia"
        }
        val colorSuffix = rect.keepOnlyColorIdx?.let { " idx $it" } ?: ""
        val overlay = ImageOverlayObj(
            id = nextId++,
            name = "$labelPrefix$colorSuffix",
            colorIdx = rect.keepOnlyColorIdx ?: st.colorIdx,
            strokeWidth = 1,
            srcWidth = extracted.width,
            srcHeight = extracted.height,
            slotMap = extracted.slotMap,
            slots = extracted.slots,
            colorIndices = extracted.colorIndices,
            transparentMask = extracted.transparentMask,
            flippedX = action == AreaTransformAction.FLIP_H,
            flippedY = action == AreaTransformAction.FLIP_V,
            x = rect.x.toFloat(),
            y = rect.y.toFloat(),
            w = extracted.width.toFloat(),
            h = extracted.height.toFloat(),
            rot = if (action == AreaTransformAction.ROTATE_90) (PI / 2.0).toFloat() else 0f,
        )

        _uiState.update { s ->
            s.copy(
                baseBitmap = newBaseBitmap,
                hasTransparentCutouts = nextHasCutouts,
                objects = s.objects + overlay,
                selectedId = overlay.id,
                tool = DrawTool.SELECT,
                areaSelection = null,
                draftAreaRect = null,
            )
        }

        if (pushHistoryNow) {
            val historyLabel = when (action) {
                AreaTransformAction.FLIP_H -> if (didCutBase) "Cortar y espejo H" else "Copiar y espejo H"
                AreaTransformAction.FLIP_V -> if (didCutBase) "Cortar y espejo V" else "Copiar y espejo V"
                AreaTransformAction.ROTATE_90 -> if (didCutBase) "Cortar y rotar 90°" else "Copiar y rotar 90°"
                null -> if (didCutBase) "Cortar área" else "Copiar área"
            }
            pushHistory(historyLabel, includeBase = didCutBase)
            val feedback = when (action) {
                AreaTransformAction.FLIP_H -> if (didCutBase) "Corte volteado (espejo H)" else "Copia creada en espejo H (original intacto)"
                AreaTransformAction.FLIP_V -> if (didCutBase) "Corte volteado (espejo V)" else "Copia creada en espejo V (original intacto)"
                AreaTransformAction.ROTATE_90 -> if (didCutBase) "Corte girado 90°" else "Copia girada 90° (original intacto)"
                null -> if (didCutBase) "Área cortada" else "Copia de área creada"
            }
            showToast(feedback, 2800)
        }
        return Pair(overlay, didCutBase)
    }

    // =========================================================================
    // GEMINI AI ASSISTANT WORKSPACE HELPERS (VISION SNAPSHOT & AI PATTERNS)
    // =========================================================================
    suspend fun captureCanvasPreviewBitmap(maxDim: Int = 896): Bitmap? {
        val st = _uiState.value
        val w = st.canvasWidth
        val h = st.canvasHeight
        if (w <= 0 || h <= 0) return null
        val baseSnap = baseIdx.copyOf()
        val palSnap = palette.copyOf()
        val objsSnap = st.objects.filterNot { it.hidden }
        val protSnap = st.protectedColors

        return withContext(Dispatchers.Default) {
            val composite = if (objsSnap.isEmpty()) {
                baseSnap
            } else {
                HardRasterizer.rasterizeAllToIndexBuffer(
                    baseIdx = baseSnap,
                    width = w,
                    height = h,
                    objects = objsSnap,
                    protectedColors = protSnap,
                )
            }
            val scale = maxDim.toFloat() / max(w, h).toFloat()
            val outW = if (scale < 1f) max(1, (w * scale).roundToInt()) else w
            val outH = if (scale < 1f) max(1, (h * scale).roundToInt()) else h
            val pixels = IntArray(outW * outH)
            for (oy in 0 until outH) {
                val sy = ((oy.toLong() * h) / outH).toInt().coerceIn(0, h - 1)
                val srcRow = sy * w
                val dstRow = oy * outW
                for (ox in 0 until outW) {
                    val sx = ((ox.toLong() * w) / outW).toInt().coerceIn(0, w - 1)
                    val ci = composite[srcRow + sx].toInt() and 0xFF
                    val pOff = ci * 3
                    val r = palSnap[pOff].toInt() and 0xFF
                    val g = palSnap[pOff + 1].toInt() and 0xFF
                    val b = palSnap[pOff + 2].toInt() and 0xFF
                    pixels[dstRow + ox] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
            Bitmap.createBitmap(pixels, outW, outH, Bitmap.Config.ARGB_8888)
        }
    }

    fun buildAiWorkspaceContext(): String {
        val st = _uiState.value
        val activeColor = PhotonPalette.colorForIndex(st.colorIdx)
        val protSummary = if (st.protectedColors.isEmpty()) {
            "ninguno"
        } else {
            st.protectedColors.sorted().take(12).joinToString(", ") { "#$it" }
        }
        val patSummary = st.activePattern?.let { "${it.name} (${it.width}×${it.height})" } ?: "ninguno (color sólido)"
        val areaSummary = st.areaSelection?.let {
            "${it.width}×${it.height}px en (${it.x},${it.y}), modo=${if (it.cutOriginal) "CORTE" else "COPIA"}, filtro=${it.keepOnlyColorIdx?.let { c -> "solo #$c" } ?: "todos"}"
        } ?: "ninguna"
        return buildString {
            appendLine("- Archivo: ${st.fileName} (${st.canvasWidth} agujas × ${st.canvasHeight} pasadas)")
            appendLine("- Paleta Santoni: ${st.paletteMode.name}")
            appendLine("- Color activo: ${activeColor.name} (idx ${st.colorIdx})")
            appendLine("- Herramienta activa: ${st.tool.name}")
            appendLine("- Modo espejo dibujo: ${st.mirrorMode.name}")
            appendLine("- Colores protegidos (${st.protectedColors.size}): $protSummary")
            appendLine("- Capas/objetos flotantes: ${st.objects.size}")
            appendLine("- Pattern activo: $patSummary")
            appendLine("- Selección de área activa: $areaSummary")
        }
    }

    fun saveAndActivateAiPattern(
        name: String,
        width: Int,
        height: Int,
        cells: ByteArray,
    ) {
        val st = _uiState.value
        val container = st.containers.firstOrNull { it.width == width && it.height == height }
            ?: createPatternContainer(width, height)
        val pattern = StitchPattern(
            id = "ai_${width}x${height}_${UUID.randomUUID().toString().take(6)}",
            containerId = container.id,
            name = name,
            width = width,
            height = height,
            cells = cells,
            isMultiColor = false,
        )
        _uiState.update { s ->
            s.copy(
                patterns = s.patterns + pattern,
                activePattern = pattern,
            )
        }
        persistPatternLibrary()
        showToast("Puntada IA \"$name\" (${width}×${height}) guardada y activada", 3200)
    }

    fun updateOverlayHoldProgress(active: Boolean, scrX: Float = 0f, scrY: Float = 0f, progress: Float = 0f) {
        _uiState.update {
            it.copy(
                overlayHoldState = OverlayLongPressState(
                    active = active,
                    scrX = scrX,
                    scrY = scrY,
                    progress = progress.coerceIn(0f, 1f),
                )
            )
        }
    }

    fun requestSaveOverlayToPattern(overlayId: Int) {
        _uiState.update {
            it.copy(
                saveOverlayToPatternId = overlayId,
                overlayHoldState = OverlayLongPressState(),
            )
        }
    }

    fun dismissSaveOverlayToPattern() {
        _uiState.update { it.copy(saveOverlayToPatternId = null) }
    }

    fun confirmSaveOverlayToPattern(overlayId: Int, patternName: String, targetW: Int, targetH: Int) {
        val overlay = _uiState.value.objects.firstOrNull { it.id == overlayId } as? ImageOverlayObj ?: return
        val w = targetW.coerceIn(1, PatternLimits.MAX_WIDTH)
        val h = targetH.coerceIn(1, PatternLimits.MAX_HEIGHT)
        val st = _uiState.value
        val existingContainer = st.containers.firstOrNull { it.width == w && it.height == h }
        val container = existingContainer ?: PatternContainer(
            id = "c_${w}x${h}_${UUID.randomUUID().toString().take(5)}",
            name = "${w}×${h}",
            width = w,
            height = h,
            isBuiltIn = false,
        )
        val createdNewContainer = existingContainer == null
        val cleanName = patternName.trim().ifEmpty { overlay.name }
        val isLarge = w.toLong() * h.toLong() > PatternLimits.BINARY_STORAGE_THRESHOLD

        if (isLarge) {
            viewModelScope.launch {
                _uiState.update { it.copy(isBusy = true, saveOverlayToPatternId = null) }
                val pattern = withContext(Dispatchers.Default) {
                    ImageImportProcessor.overlayToStitchPattern(
                        overlay = overlay,
                        patternId = "pat_${UUID.randomUUID().toString().take(8)}",
                        containerId = container.id,
                        name = cleanName,
                        targetW = w,
                        targetH = h,
                    )
                }
                _uiState.update { s ->
                    s.copy(
                        containers = if (createdNewContainer) s.containers + container else s.containers,
                        patterns = s.patterns + pattern,
                        isBusy = false,
                    )
                }
                persistPatternLibrary()
                showToast(
                    if (createdNewContainer) "Guardado en nuevo contenedor ${w}×${h}: \"$cleanName\""
                    else "Guardado en contenedor ${container.name}: \"$cleanName\"",
                    3600,
                )
            }
            return
        }

        val pattern = ImageImportProcessor.overlayToStitchPattern(
            overlay = overlay,
            patternId = "pat_${UUID.randomUUID().toString().take(8)}",
            containerId = container.id,
            name = cleanName,
            targetW = w,
            targetH = h,
        )

        _uiState.update { s ->
            s.copy(
                containers = if (createdNewContainer) s.containers + container else s.containers,
                patterns = s.patterns + pattern,
                saveOverlayToPatternId = null,
            )
        }
        persistPatternLibrary()
        showToast(
            if (createdNewContainer) "Guardado en nuevo contenedor ${w}×${h}: \"$cleanName\""
            else "Guardado en contenedor ${container.name}: \"$cleanName\"",
            3600,
        )
    }

    fun setShowResizeSelectedDialog(show: Boolean) {
        _uiState.update { it.copy(showResizeSelectedDialog = show) }
    }

    fun resizeSelectedObject(newW: Int, newH: Int) {
        val sel = _uiState.value.selectedObject as? BoxVectorObject ?: return
        val w = newW.coerceIn(2, PatternLimits.MAX_WIDTH).toFloat()
        val h = newH.coerceIn(2, PatternLimits.MAX_HEIGHT).toFloat()
        val cx = sel.x + sel.w / 2f
        val cy = sel.y + sel.h / 2f
        val updated = sel.withBox(
            x = round(cx - w / 2f),
            y = round(cy - h / 2f),
            w = w,
            h = h,
            rot = sel.rot,
        )
        _uiState.update { st ->
            st.copy(
                objects = st.objects.map { if (it.id == updated.id) updated else it },
                showResizeSelectedDialog = false,
            )
        }
        pushHistory("Redimensionar")
        showToast("Tamaño ajustado a ${newW}×${newH} px")
    }

    /**
     * Desplaza un borde exacto del objeto de caja seleccionado (izquierda/derecha/arriba/abajo)
     * exactamente [deltaPx] agujas o pasadas (±1 px) para ajuste de precisión con el dedo.
     */
    fun nudgeSelectedBoxEdge(edge: String, deltaPx: Int) {
        val sel = _uiState.value.selectedObject as? BoxVectorObject ?: return
        if (sel.locked || sel.hidden || deltaPx == 0) return
        val minSize = 2f
        var x = sel.x
        var y = sel.y
        var w = sel.w
        var h = sel.h
        when (edge) {
            "w" -> {
                val maxDelta = (w - minSize).toInt().coerceAtLeast(0)
                val d = deltaPx.coerceAtMost(maxDelta).toFloat()
                x = round(x + d)
                w = (w - d).coerceAtLeast(minSize)
            }
            "e" -> {
                w = (round(w + deltaPx)).coerceAtLeast(minSize)
            }
            "n" -> {
                val maxDelta = (h - minSize).toInt().coerceAtLeast(0)
                val d = deltaPx.coerceAtMost(maxDelta).toFloat()
                y = round(y + d)
                h = (h - d).coerceAtLeast(minSize)
            }
            "s" -> {
                h = (round(h + deltaPx)).coerceAtLeast(minSize)
            }
            else -> return
        }
        val updated = sel.withBox(x = x, y = y, w = w, h = h, rot = sel.rot)
        _uiState.update { st ->
            st.copy(objects = st.objects.map { if (it.id == updated.id) updated else it })
        }
        pushHistory("Ajuste borde $edge ${if (deltaPx > 0) "+$deltaPx" else "$deltaPx"} px")
    }

    // =========================================================================
    // VIEWPORT & ZOOM CONTROLS
    // =========================================================================
    fun fitToScreen() {
        val st = _uiState.value
        val cw = st.viewportWidth
        val ch = st.viewportHeight
        if (cw <= 0f || ch <= 0f) return
        val leftPad = 36f
        val rightPad = 140f
        val topPad = 150f
        val bottomPad = 210f
        val availW = max(80f, cw - leftPad - rightPad)
        val availH = max(80f, ch - topPad - bottomPad)
        val z = min(availW / st.canvasWidth, availH / st.canvasHeight).coerceIn(0.05f, 8f)
        val panX = leftPad + (availW - st.canvasWidth * z) / 2f
        val panY = topPad + (availH - st.canvasHeight * z) / 2f
        _uiState.update { it.copy(zoom = z, panX = panX, panY = panY) }
    }

    fun zoomBy(factor: Float) {
        val st = _uiState.value
        zoomAt(factor, st.viewportWidth / 2f, st.viewportHeight / 2f)
    }

    fun zoomAt(factor: Float, focusScrX: Float, focusScrY: Float) {
        _uiState.update { st ->
            val newZoom = (st.zoom * factor).coerceIn(0.05f, 80f)
            val ix = (focusScrX - st.panX) / st.zoom
            val iy = (focusScrY - st.panY) / st.zoom
            st.copy(
                zoom = newZoom,
                panX = focusScrX - ix * newZoom,
                panY = focusScrY - iy * newZoom,
            )
        }
    }

    fun setTransform(zoom: Float, panX: Float, panY: Float) {
        _uiState.update {
            it.copy(
                zoom = zoom.coerceIn(0.05f, 80f),
                panX = panX,
                panY = panY,
            )
        }
    }

    // =========================================================================
    // DRAWER & TOOL TOGGLES
    // =========================================================================
    fun toggleTopDrawer(open: Boolean? = null) = _uiState.update { it.copy(topDrawerOpen = open ?: !it.topDrawerOpen) }
    fun toggleLeftDrawer(open: Boolean? = null) = _uiState.update { it.copy(leftDrawerOpen = open ?: !it.leftDrawerOpen) }
    fun toggleRightDrawer(open: Boolean? = null) = _uiState.update { it.copy(rightDrawerOpen = open ?: !it.rightDrawerOpen) }
    fun setShowNewDialog(show: Boolean) = _uiState.update { it.copy(showNewDialog = show) }
    fun setTool(tool: DrawTool) {
        queuedSecondJoinCandidate = null
        draftStartJoinCandidate = null
        _uiState.update { st ->
            if (st.tool == tool) st
            else {
                val clearPendingSel = st.pendingConfirmObjectId != null && st.selectedId == st.pendingConfirmObjectId
                val leavingArea = st.tool == DrawTool.AREA_SELECT && tool != DrawTool.AREA_SELECT
                st.copy(
                    tool = tool,
                    pendingConfirmObjectId = null,
                    pendingCurveJoin = null,
                    pinnedCurveHandleIds = emptySet(),
                    pendingFill = null,
                    selectedId = if (clearPendingSel || leavingArea) null else st.selectedId,
                    selectedIds = if (clearPendingSel || leavingArea) emptySet() else st.selectedIds,
                    areaSelection = if (leavingArea) null else st.areaSelection,
                    draftAreaRect = if (leavingArea) null else st.draftAreaRect,
                    areaTargetMode = if (leavingArea) AreaTargetMode.BASE_CANVAS else st.areaTargetMode,
                    areaDetectedLayerIds = if (leavingArea) emptyList() else st.areaDetectedLayerIds,
                    pickingAreaBgColor = if (leavingArea) false else st.pickingAreaBgColor,
                    pickingDoubleMirrorColor = false,
                    doubleMirrorYRange = null,
                    loupe = st.loupe.copy(active = false),
                    measureText = null,
                )
            }
        }
    }
    fun setPaletteMode(mode: PaletteMode) = _uiState.update { it.copy(paletteMode = mode) }

    fun setMirrorMode(mode: MirrorMode) {
        _uiState.update { it.copy(mirrorMode = mode) }
        showToast(
            when (mode) {
                MirrorMode.NONE -> "Modo espejo desactivado"
                MirrorMode.FACE -> "Espejo activo: Cara 360|360"
                MirrorMode.CYLINDER -> "Espejo activo: Cilindro 720|720"
            }
        )
    }

    fun toggleGuides() = _uiState.update { it.copy(showGuides = !it.showGuides) }

    fun toggleLoupe() = _uiState.update {
        val next = !it.loupeEnabled
        it.copy(loupeEnabled = next, loupe = if (!next) it.loupe.copy(active = false) else it.loupe)
    }

    fun setLoupeMag(mag: Int) = _uiState.update { it.copy(loupeMag = mag) }

    fun setStrokeWidth(width: Int) {
        val clamped = width.coerceIn(1, 120)
        _uiState.update { st ->
            val targetIds = activeSelectedIds(st)
            val updated = if (targetIds.isNotEmpty()) {
                st.objects.map { o -> if (o.id in targetIds && !o.locked) o.withStrokeWidth(clamped) else o }
            } else {
                st.objects
            }
            st.copy(strokeWidth = clamped, objects = updated)
        }
    }

    fun setFilled(filled: Boolean) {
        var changedObj = false
        _uiState.update { st ->
            val targetIds = activeSelectedIds(st)
            val updated = if (targetIds.isNotEmpty()) {
                st.objects.map { o ->
                    if (o.id in targetIds && !o.locked && (o is RectObj || o is EllipseObj || o is TriangleObj)) {
                        changedObj = true
                        o.withFilled(filled)
                    } else {
                        o
                    }
                }
            } else {
                st.objects
            }
            st.copy(filled = filled, objects = updated)
        }
        if (changedObj) pushHistory("Relleno objeto")
    }

    fun setSnapAngle(snap: Boolean) = _uiState.update { it.copy(snapAngle = snap) }

    fun setSecondaryColor(idx: Int) {
        val color = PhotonPalette.colorForIndex(idx)
        _uiState.update {
            it.copy(
                patternColor2Idx = color.idx,
                colorOptionsTargetIdx = null,
            )
        }
        showToast("Color secundario (Color 2): ${color.name} (idx ${color.idx})")
    }

    fun setActiveColor(idx: Int, applyToSelected: Boolean = true) {
        val color = PhotonPalette.colorForIndex(idx)
        val st0 = _uiState.value

        if (st0.pickingAreaBgColor) {
            applyAreaStretchShrinkWithBgColor(color.idx)
            return
        }
        if (st0.pickingDoubleMirrorColor) {
            applyDoubleQuarterColorMirror(color.idx)
            return
        }

        // If Pattern Mode is active (and it's a 2-color stitch pattern), tapping a color sets Pattern Color 1 or 2 and saves it!
        if (st0.activePattern != null && !st0.activePattern.isMultiColor) {
            var modified = false
            _uiState.update { st ->
                val nextC1 = if (st.activePatternColorSlot == 1) color.idx else st.patternColor1Idx
                val nextC2 = if (st.activePatternColorSlot == 2) color.idx else st.patternColor2Idx
                val updatedPat = st.activePattern!!.copy(
                    defaultColor1Idx = nextC1,
                    defaultColor2Idx = nextC2,
                    savedTransparentBg = st.patternTransparentBg,
                )
                val nextPatterns = st.patterns.map { if (it.id == updatedPat.id) updatedPat else it }
                val spec = com.example.engine.PatternFillSpec(updatedPat, nextC1, nextC2, st.patternTransparentBg)
                val nextObjs = if (applyToSelected && st.selectedObjects.isNotEmpty()) {
                    val targetIds = activeSelectedIds(st)
                    st.objects.map { o ->
                        if (o.id in targetIds && !o.locked && o !is ImageOverlayObj) {
                            modified = true
                            o.withPatternFill(spec)
                        } else {
                            o
                        }
                    }
                } else {
                    st.objects
                }
                st.copy(
                    patterns = nextPatterns,
                    activePattern = updatedPat,
                    colorIdx = color.idx,
                    patternColor1Idx = nextC1,
                    patternColor2Idx = nextC2,
                    objects = nextObjs,
                )
            }
            persistPatternLibrary()
            if (modified) pushHistory("Color pattern")
            return
        }

        var modified = false
        _uiState.update { st ->
            val selId = st.selectedId
            val updated = if (applyToSelected && st.selectedObjects.isNotEmpty()) {
                val targetIds = activeSelectedIds(st)
                st.objects.map { o ->
                    if (o.id in targetIds && !o.locked) {
                        modified = true
                        o.withColorIdx(color.idx).withPatternFill(null)
                    } else {
                        o
                    }
                }
            } else {
                st.objects
            }
            st.copy(colorIdx = color.idx, objects = updated)
        }
        if (modified) pushHistory("Color")
    }

    // =========================================================================
    // CANVAS INTERACTION ENGINE HELPERS
    // =========================================================================
    fun updatePointerHud(imgX: Float, imgY: Float, scrX: Float, scrY: Float, showLoupe: Boolean, measure: String? = null) {
        val st = _uiState.value
        val loupeState = if (showLoupe && st.loupeEnabled) {
            LoupeState(
                active = true,
                imgX = imgX,
                imgY = imgY,
                scrX = scrX,
                scrY = scrY,
                pixelIdx = getPixelIndexAt(imgX, imgY),
            )
        } else {
            st.loupe.copy(active = false)
        }
        _uiState.update {
            it.copy(
                pointerX = imgX.roundToInt(),
                pointerY = imgY.roundToInt(),
                measureText = measure,
                loupe = loupeState,
            )
        }
    }

    fun hideLoupeAndMeasure() {
        _uiState.update { it.copy(loupe = it.loupe.copy(active = false), measureText = null) }
    }

    fun pickColorAt(ix: Float, iy: Float) {
        val st = _uiState.value
        val x = ix.roundToInt()
        val y = iy.roundToInt()
        if (x !in 0 until st.canvasWidth || y !in 0 until st.canvasHeight) return
        val tol = 4f / max(0.05f, st.zoom)
        var foundIdx: Int? = null
        for (i in st.objects.lastIndex downTo 0) {
            val o = st.objects[i]
            if (!o.hidden && VectorGeometry.hitTestObject(o, x.toFloat(), y.toFloat(), tol, ignoreLocked = true)) {
                foundIdx = o.colorIdx
                break
            }
        }
        if (foundIdx == null) {
            foundIdx = getPixelIndexAt(x.toFloat(), y.toFloat())
        }
        if (foundIdx != null) {
            setActiveColor(foundIdx, applyToSelected = false)
        }
    }

    /**
     * Relleno en dos toques — paso 1: marca el punto y muestra la lupa de precisión
     * (igual que al arrastrar la punta de una línea) SIN aplicar el relleno todavía.
     * La aplicación ocurre en [confirmPendingFill] (botón flotante ✓ o tecla Space).
     */
    fun requestFloodFill(imgX: Float, imgY: Float, scrX: Float, scrY: Float, globalColor: Boolean) {
        val st = _uiState.value
        val x = imgX.roundToInt()
        val y = imgY.roundToInt()
        if (x !in 0 until st.canvasWidth || y !in 0 until st.canvasHeight) return
        _uiState.update {
            it.copy(pendingFill = PendingFillState(imgX, imgY, scrX, scrY, globalColor))
        }
        updatePointerHud(imgX, imgY, scrX, scrY, showLoupe = true)
    }

    /** Relleno en dos toques — paso 2: aplica el relleno marcado con [requestFloodFill]. */
    fun confirmPendingFill() {
        val p = _uiState.value.pendingFill ?: return
        _uiState.update { it.copy(pendingFill = null) }
        hideLoupeAndMeasure()
        applyFloodFillAt(p.imgX, p.imgY, p.globalColor)
    }

    /** Descarta el relleno marcado sin aplicarlo y oculta la lupa. */
    fun cancelPendingFill() {
        if (_uiState.value.pendingFill == null) return
        _uiState.update { it.copy(pendingFill = null) }
        hideLoupeAndMeasure()
    }

    fun applyFloodFillAt(ix: Float, iy: Float, globalColor: Boolean) {
        val st = _uiState.value
        val x = ix.roundToInt()
        val y = iy.roundToInt()
        val w = st.canvasWidth
        val h = st.canvasHeight
        if (x !in 0 until w || y !in 0 until h) return
        val tappedIdx = getPixelIndexAt(ix, iy) ?: return
        if (tappedIdx in st.protectedColors) {
            val c = PhotonPalette.colorForIndex(tappedIdx)
            showToast("Color protegido: ${c.name} (idx $tappedIdx)")
            return
        }

        val solidIdx = st.colorIdx
        val patternSpec = st.activePatternFillSpec
        val protColors = st.protectedColors
        val visibleObjs = st.objects.filter { !it.hidden }
        val baseSnap = baseIdx.copyOf()
        val palSnap = palette.copyOf()

        viewModelScope.launch {
            val outcome = withContext(Dispatchers.Default) {
                val boundaryBuf = if (visibleObjs.isNotEmpty()) {
                    HardRasterizer.rasterizeAllToIndexBuffer(
                        baseIdx = baseSnap,
                        width = w,
                        height = h,
                        objects = visibleObjs,
                        protectedColors = protColors,
                    )
                } else {
                    baseSnap
                }

                val startPos = y * w + x
                if (boundaryBuf !== baseSnap && boundaryBuf[startPos] != baseSnap[startPos]) {
                    return@withContext Pair<ByteArray?, Bitmap?>(null, null) to true
                }

                val ok = if (globalColor) {
                    HardRasterizer.floodFillGlobalColor(
                        buf = baseSnap,
                        width = w,
                        height = h,
                        startX = x,
                        startY = y,
                        solidColorIdx = solidIdx,
                        patternFill = patternSpec,
                        protectedColors = protColors,
                        boundaryBuf = boundaryBuf,
                    )
                } else {
                    HardRasterizer.floodFillArea(
                        buf = baseSnap,
                        width = w,
                        height = h,
                        startX = x,
                        startY = y,
                        solidColorIdx = solidIdx,
                        patternFill = patternSpec,
                        protectedColors = protColors,
                        boundaryBuf = boundaryBuf,
                    )
                }
                if (ok) {
                    val bmp = BmpCodec.indicesToBitmap(baseSnap, w, h, palSnap)
                    Pair<ByteArray?, Bitmap?>(baseSnap, bmp) to false
                } else {
                    Pair<ByteArray?, Bitmap?>(null, null) to false
                }
            }
            val (resultPair, hitVector) = outcome
            if (hitVector) {
                showToast("Tocaste un trazo — toca dentro del área a rellenar")
                return@launch
            }
            val nextBase = resultPair.first
            val changed = resultPair.second
            if (nextBase != null && changed != null) {
                baseIdx = nextBase
                val oldBmp = backingBitmap
                backingBitmap = changed
                _uiState.update { it.copy(baseBitmap = changed.asImageBitmap()) }
                oldBmp?.recycle()
                if (protColors.isNotEmpty()) {
                    rebuildProtectedMaskAsync(protColors)
                }
                pushHistory(if (globalColor) "Relleno color" else "Relleno área", includeBase = true)
                showToast(
                    when {
                        globalColor && patternSpec != null -> "Todo el color rellenado con pattern"
                        globalColor -> "Todo el color reemplazado"
                        patternSpec != null -> "Área rellenada con pattern"
                        else -> "Área rellenada en capa base"
                    }
                )
            }
        }
    }

    private fun activeSelectedIds(st: StudioUiState): Set<Int> =
        if (st.selectedIds.isNotEmpty()) {
            st.objects.filter { it.id in st.selectedIds && !it.hidden && !it.locked }.map { it.id }.toSet()
        } else {
            val id = st.selectedId
            if (id != null && st.objects.any { it.id == id && !it.hidden && !it.locked }) setOf(id) else emptySet()
        }

    fun selectObjectById(id: Int?) {
        val st0 = _uiState.value
        if (id != null) {
            val obj = st0.objects.firstOrNull { it.id == id }
            if (obj?.locked == true) {
                showToast("Objeto bloqueado — desbloquéalo en TOOLS o manteniendo 2s el color")
                return
            }
            val groupMembers = if (obj?.groupId != null) {
                st0.objects.filter { !it.hidden && !it.locked && it.groupId == obj.groupId }.map { it.id }.toSet()
            } else {
                setOf(id)
            }
            _uiState.update { it.copy(selectedId = id, selectedIds = groupMembers) }
        } else {
            _uiState.update { it.copy(selectedId = null, selectedIds = emptySet()) }
        }
    }

    fun selectObjectFromLayer(id: Int) {
        val st0 = _uiState.value
        val obj = st0.objects.firstOrNull { it.id == id } ?: return
        if (obj.locked) {
            showToast("Objeto bloqueado — toca el candado para desbloquearlo")
            return
        }
        if (st0.pendingFill != null) cancelPendingFill()
        val groupMembers = if (obj.groupId != null) {
            st0.objects.filter { !it.hidden && !it.locked && it.groupId == obj.groupId }.map { it.id }.toSet()
        } else {
            setOf(id)
        }
        _uiState.update { it.copy(selectedId = id, selectedIds = groupMembers, tool = DrawTool.SELECT) }
    }

    fun startDraftObject(tool: DrawTool, startImg: Vec2, snapRadiusImg: Float = 0f): VectorObject? {
        val st = _uiState.value
        val id = nextId++
        val rx = round(startImg.x)
        val ry = round(startImg.y)
        val patSpec = st.activePatternFillSpec
        draftStartJoinCandidate = null
        queuedSecondJoinCandidate = null
        val draft: VectorObject = when (tool) {
            DrawTool.LINE -> {
                val match = if (snapRadiusImg > 0f) {
                    VectorGeometry.findNearestCurveEndpoint(rx, ry, st.objects, excludeObjId = id, maxDistImg = snapRadiusImg)
                } else {
                    null
                }
                val sx = match?.x ?: rx
                val sy = match?.y ?: ry
                if (match != null) {
                    draftStartJoinCandidate = CurveJoinState(
                        curveId = id,
                        handleId = "p1",
                        targetObjId = match.targetObjId,
                        targetHandleId = match.targetHandleId,
                        joinX = match.x,
                        joinY = match.y,
                        origX = rx,
                        origY = ry,
                        confirmed = false,
                    )
                }
                LineObj(
                    id = id,
                    colorIdx = st.colorIdx,
                    strokeWidth = st.strokeWidth,
                    patternFill = patSpec,
                    x1 = sx,
                    y1 = sy,
                    x2 = sx,
                    y2 = sy,
                )
            }
            DrawTool.CURVE -> {
                val match = if (snapRadiusImg > 0f) {
                    VectorGeometry.findNearestCurveEndpoint(rx, ry, st.objects, excludeObjId = id, maxDistImg = snapRadiusImg)
                } else {
                    null
                }
                val sx = match?.x ?: rx
                val sy = match?.y ?: ry
                if (match != null) {
                    draftStartJoinCandidate = CurveJoinState(
                        curveId = id,
                        handleId = "p1",
                        targetObjId = match.targetObjId,
                        targetHandleId = match.targetHandleId,
                        joinX = match.x,
                        joinY = match.y,
                        origX = rx,
                        origY = ry,
                        confirmed = false,
                    )
                }
                CurveObj(
                    id = id,
                    colorIdx = st.colorIdx,
                    strokeWidth = st.strokeWidth,
                    patternFill = patSpec,
                    x1 = sx,
                    y1 = sy,
                    cx = sx,
                    cy = sy,
                    x2 = sx,
                    y2 = sy,
                )
            }
            DrawTool.FREEHAND -> FreehandObj(
                id = id,
                colorIdx = st.colorIdx,
                strokeWidth = st.strokeWidth,
                patternFill = patSpec,
                pts = listOf(startImg),
                x = startImg.x,
                y = startImg.y,
                w = 1f,
                h = 1f,
                rot = 0f,
                origCx = startImg.x,
                origCy = startImg.y,
                origW = 1f,
                origH = 1f,
            )
            DrawTool.RECT -> RectObj(
                id = id,
                colorIdx = st.colorIdx,
                strokeWidth = st.strokeWidth,
                filled = st.filled || patSpec != null,
                patternFill = patSpec,
                x = rx,
                y = ry,
                w = 1f,
                h = 1f,
            )
            DrawTool.ELLIPSE -> EllipseObj(
                id = id,
                colorIdx = st.colorIdx,
                strokeWidth = st.strokeWidth,
                filled = st.filled || patSpec != null,
                patternFill = patSpec,
                x = rx,
                y = ry,
                w = 1f,
                h = 1f,
            )
            DrawTool.TRIANGLE -> TriangleObj(
                id = id,
                colorIdx = st.colorIdx,
                strokeWidth = st.strokeWidth,
                filled = st.filled || patSpec != null,
                patternFill = patSpec,
                x = rx,
                y = ry,
                w = 1f,
                h = 1f,
            )
            else -> return null
        }
        _uiState.update { it.copy(draftObject = draft) }
        return draft
    }

    fun updateDraftObject(startImg: Vec2, currentImg: Vec2, scrX: Float, scrY: Float) {
        val st = _uiState.value
        val draft = st.draftObject ?: return
        var measure: String? = null
        var loupePt = currentImg

        val updated: VectorObject = when (draft) {
            is LineObj -> {
                val snapped = VectorGeometry.applySnapAngle(draft.x1, draft.y1, currentImg.x, currentImg.y, st.snapAngle)
                val x2 = round(snapped.x)
                val y2 = round(snapped.y)
                val len = hypot((x2 - draft.x1).toDouble(), (y2 - draft.y1).toDouble()).roundToInt()
                val ang = (atan2((y2 - draft.y1).toDouble(), (x2 - draft.x1).toDouble()) * 180.0 / PI).roundToInt()
                measure = "L:${len}px · ΔX:${abs(x2 - draft.x1).roundToInt()} ΔY:${abs(y2 - draft.y1).roundToInt()} · $ang°"
                loupePt = Vec2(x2, y2)
                draft.copy(x2 = x2, y2 = y2)
            }
            is CurveObj -> {
                val x2 = round(currentImg.x)
                val y2 = round(currentImg.y)
                val mx = (draft.x1 + x2) / 2f
                val my = (draft.y1 + y2) / 2f
                val dx = x2 - draft.x1
                val dy = y2 - draft.y1
                loupePt = Vec2(x2, y2)
                draft.copy(
                    x2 = x2,
                    y2 = y2,
                    cx = round(mx - dy * 0.22f),
                    cy = round(my + dx * 0.22f),
                )
            }
            is FreehandObj -> {
                val last = draft.pts.last()
                val minDist = max(1.5f, 2f / max(0.05f, st.zoom))
                if (hypot((currentImg.x - last.x).toDouble(), (currentImg.y - last.y).toDouble()) >= minDist) {
                    val nextPts = draft.pts + currentImg
                    var minX = Float.POSITIVE_INFINITY
                    var maxX = Float.NEGATIVE_INFINITY
                    var minY = Float.POSITIVE_INFINITY
                    var maxY = Float.NEGATIVE_INFINITY
                    for (p in nextPts) {
                        if (p.x < minX) minX = p.x
                        if (p.x > maxX) maxX = p.x
                        if (p.y < minY) minY = p.y
                        if (p.y > maxY) maxY = p.y
                    }
                    val bw = max(2f, maxX - minX)
                    val bh = max(2f, maxY - minY)
                    draft.copy(
                        pts = nextPts,
                        x = minX,
                        y = minY,
                        w = bw,
                        h = bh,
                        origW = bw,
                        origH = bh,
                        origCx = minX + bw / 2f,
                        origCy = minY + bh / 2f,
                    )
                } else {
                    draft
                }
            }
            is BoxVectorObject -> {
                val sx = round(startImg.x)
                val sy = round(startImg.y)
                val ex = round(currentImg.x)
                val ey = round(currentImg.y)
                val nx = min(sx, ex)
                val ny = min(sy, ey)
                val nw = max(2f, abs(ex - sx))
                val nh = max(2f, abs(ey - sy))
                measure = "${nw.roundToInt()}×${nh.roundToInt()}px"
                loupePt = Vec2(ex, ey)
                draft.withBox(nx, ny, nw, nh)
            }
        }

        val loupeState = if (st.loupeEnabled) {
            LoupeState(
                active = true,
                imgX = loupePt.x,
                imgY = loupePt.y,
                scrX = scrX,
                scrY = scrY,
                pixelIdx = getPixelIndexAt(loupePt.x, loupePt.y),
            )
        } else {
            st.loupe.copy(active = false)
        }

        _uiState.update {
            it.copy(
                draftObject = updated,
                pointerX = currentImg.x.roundToInt(),
                pointerY = currentImg.y.roundToInt(),
                measureText = measure,
                loupe = loupeState,
            )
        }
    }

    fun cancelDraft() {
        draftStartJoinCandidate = null
        queuedSecondJoinCandidate = null
        _uiState.update { it.copy(draftObject = null, loupe = it.loupe.copy(active = false), measureText = null) }
    }

    fun commitDraft(snapRadiusImg: Float = 0f) {
        val st = _uiState.value
        var draft = st.draftObject ?: return
        val startJoin = draftStartJoinCandidate
        draftStartJoinCandidate = null
        queuedSecondJoinCandidate = null

        val valid = when (draft) {
            is LineObj -> hypot((draft.x2 - draft.x1).toDouble(), (draft.y2 - draft.y1).toDouble()) >= 2.0
            is CurveObj -> hypot((draft.x2 - draft.x1).toDouble(), (draft.y2 - draft.y1).toDouble()) >= 2.0
            is FreehandObj -> true
            is BoxVectorObject -> draft.w >= 2f && draft.h >= 2f
        }
        if (!valid) {
            cancelDraft()
            return
        }

        // Check if curve or line endpoint snapped at start (p1) and/or end (p2) to another curve/line
        var endJoin: CurveJoinState? = null
        if (snapRadiusImg > 0f) {
            when (val cur = draft) {
                is CurveObj -> {
                    val endMatch = VectorGeometry.findNearestCurveEndpoint(
                        x = cur.x2,
                        y = cur.y2,
                        objects = st.objects,
                        excludeObjId = cur.id,
                        maxDistImg = snapRadiusImg,
                    )
                    if (endMatch != null) {
                        val origX2 = cur.x2
                        val origY2 = cur.y2
                        val mx = (cur.x1 + endMatch.x) / 2f
                        val my = (cur.y1 + endMatch.y) / 2f
                        val dx = endMatch.x - cur.x1
                        val dy = endMatch.y - cur.y1
                        draft = cur.copy(
                            x2 = endMatch.x,
                            y2 = endMatch.y,
                            cx = round(mx - dy * 0.22f),
                            cy = round(my + dx * 0.22f),
                        )
                        endJoin = CurveJoinState(
                            curveId = cur.id,
                            handleId = "p2",
                            targetObjId = endMatch.targetObjId,
                            targetHandleId = endMatch.targetHandleId,
                            joinX = endMatch.x,
                            joinY = endMatch.y,
                            origX = origX2,
                            origY = origY2,
                            confirmed = false,
                        )
                    }
                }
                is LineObj -> {
                    val endMatch = VectorGeometry.findNearestCurveEndpoint(
                        x = cur.x2,
                        y = cur.y2,
                        objects = st.objects,
                        excludeObjId = cur.id,
                        maxDistImg = snapRadiusImg,
                    )
                    if (endMatch != null) {
                        val origX2 = cur.x2
                        val origY2 = cur.y2
                        draft = cur.copy(x2 = endMatch.x, y2 = endMatch.y)
                        endJoin = CurveJoinState(
                            curveId = cur.id,
                            handleId = "p2",
                            targetObjId = endMatch.targetObjId,
                            targetHandleId = endMatch.targetHandleId,
                            joinX = endMatch.x,
                            joinY = endMatch.y,
                            origX = origX2,
                            origY = origY2,
                            confirmed = false,
                        )
                    }
                }
                else -> Unit
            }
        }

        val validStartJoin = startJoin?.takeIf { it.curveId == draft.id }
        val detectedJoin = validStartJoin ?: endJoin
        if (validStartJoin != null && endJoin != null) {
            queuedSecondJoinCandidate = endJoin
        }

        val added = ArrayList<VectorObject>(2)
        added.add(draft)
        if (st.mirrorMode != MirrorMode.NONE) {
            added.add(VectorGeometry.createMirroredCopy(draft, nextId++, st.canvasWidth, st.mirrorMode))
        }

        val entersLiveConfirm = draft is CurveObj ||
            draft is LineObj ||
            draft is RectObj ||
            draft is EllipseObj ||
            draft is TriangleObj ||
            draft is FreehandObj

        _uiState.update {
            it.copy(
                objects = it.objects + added,
                draftObject = null,
                selectedId = draft.id,
                selectedIds = setOf(draft.id),
                pendingConfirmObjectId = if (entersLiveConfirm) draft.id else null,
                pendingCurveJoin = detectedJoin,
                pinnedCurveHandleIds = emptySet(),
                loupe = it.loupe.copy(active = false),
                measureText = null,
            )
        }
        pushHistory("Dibujar ${draft.displayName}")
        if (detectedJoin != null) {
            showToast("Unión detectada · Confirma o anula la unión", 3200)
        }
    }

    fun confirmActiveWork() {
        val st = _uiState.value
        if (st.pendingConfirmObjectId != null) {
            confirmPendingObject()
        } else if (st.areaSelection != null) {
            confirmAreaSelection()
        }
    }

    fun confirmAreaSelection() {
        val st = _uiState.value
        val cur = st.areaSelection ?: return
        if (cur.confirmed) return
        val comp = buildCompositeIndexBuffer(st)
        val detected = AreaSelectionEngine.detectColorsInArea(
            compositeBuf = comp,
            canvasW = st.canvasWidth,
            canvasH = st.canvasHeight,
            rect = cur,
            transparentMask = baseTransparent,
        )
        _uiState.update {
            it.copy(
                areaSelection = cur.copy(confirmed = true, detectedColors = detected),
                draftAreaRect = null,
                pickingAreaBgColor = false,
                loupe = it.loupe.copy(active = false),
                measureText = null,
            )
        }
        showToast("Área confirmada · Elige una acción abajo (Estirar, Pattern, Quitar pas/ag…)", 2800)
    }

    fun confirmPendingObject() {
        val st = _uiState.value
        if (st.pendingConfirmObjectId == null) return
        queuedSecondJoinCandidate = null
        _uiState.update {
            it.copy(
                pendingConfirmObjectId = null,
                pendingCurveJoin = null,
                pinnedCurveHandleIds = emptySet(),
                selectedId = null,
                selectedIds = emptySet(),
                loupe = it.loupe.copy(active = false),
                measureText = null,
            )
        }
        showToast("Trazo confirmado · Dibuja el siguiente", 2000)
    }

    fun checkCurveHandleJoinOnRelease(
        curveId: Int,
        handleId: String,
        snapRadiusImg: Float,
    ) {
        if (handleId != "p1" && handleId != "p2") return
        val st = _uiState.value
        if (handleId in st.pinnedCurveHandleIds) return
        val obj = st.objects.firstOrNull { it.id == curveId } ?: return
        if (obj !is CurveObj && obj !is LineObj) return
        val ep = VectorGeometry.getEndpointCoords(obj, handleId) ?: return
        val curX = ep.x
        val curY = ep.y
        val match = VectorGeometry.findNearestCurveEndpoint(
            x = curX,
            y = curY,
            objects = st.objects,
            excludeObjId = curveId,
            maxDistImg = snapRadiusImg,
        )
        if (match != null) {
            val alreadyJoined = st.endpointJoints.any { j ->
                j.involvesEndpoint(curveId, handleId) && j.involvesEndpoint(match.targetObjId, match.targetHandleId)
            }
            if (alreadyJoined) return
            val snappedObj = VectorGeometry.withEndpointCoords(obj, handleId, match.x, match.y)
            val join = CurveJoinState(
                curveId = curveId,
                handleId = handleId,
                targetObjId = match.targetObjId,
                targetHandleId = match.targetHandleId,
                joinX = match.x,
                joinY = match.y,
                origX = curX,
                origY = curY,
                confirmed = false,
            )
            _uiState.update { s ->
                s.copy(
                    objects = s.objects.map { if (it.id == curveId) snappedObj else it },
                    pendingCurveJoin = join,
                )
            }
            pushHistory("Aproximar unión")
            showToast("Unión detectada · Confirma o anula la unión", 3200)
        } else if (st.pendingCurveJoin?.curveId == curveId && st.pendingCurveJoin.handleId == handleId && !st.pendingCurveJoin.confirmed) {
            _uiState.update { it.copy(pendingCurveJoin = null) }
        }
    }

    fun confirmCurveJoin() {
        val st = _uiState.value
        val join = st.pendingCurveJoin ?: return
        val alreadyExists = st.endpointJoints.any { j ->
            j.involvesEndpoint(join.curveId, join.handleId) &&
                j.involvesEndpoint(join.targetObjId, join.targetHandleId)
        }
        val nextJoints = if (alreadyExists) {
            st.endpointJoints
        } else {
            st.endpointJoints + EndpointJoint(
                id = nextJointId++,
                objAId = join.curveId,
                handleA = join.handleId,
                objBId = join.targetObjId,
                handleB = join.targetHandleId,
            )
        }
        val nextPending = queuedSecondJoinCandidate?.also { queuedSecondJoinCandidate = null }
            ?: join.copy(confirmed = true)
        _uiState.update {
            it.copy(
                endpointJoints = nextJoints,
                pendingCurveJoin = nextPending,
                pinnedCurveHandleIds = it.pinnedCurveHandleIds + join.handleId,
            )
        }
        pushHistory("Confirmar unión")
        showToast("Unión confirmada · Punto fijo, ajusta el resto del trazo", 3200)
    }

    fun cancelCurveJoin() {
        val st = _uiState.value
        val join = st.pendingCurveJoin ?: return
        val obj = st.objects.firstOrNull { it.id == join.curveId }
        val updatedObj = if (obj is CurveObj || obj is LineObj) {
            var freeX = join.origX
            var freeY = join.origY
            val distFromJoin = hypot((freeX - join.joinX).toDouble(), (freeY - join.joinY).toDouble()).toFloat()
            if (distFromJoin < 10f) {
                val otherHandle = if (join.handleId == "p1") "p2" else "p1"
                val otherEp = VectorGeometry.getEndpointCoords(obj, otherHandle) ?: Vec2(freeX + 10f, freeY)
                val vx = otherEp.x - join.joinX
                val vy = otherEp.y - join.joinY
                val vLen = max(1f, hypot(vx.toDouble(), vy.toDouble()).toFloat())
                val nudge = (20f / max(0.05f, st.zoom)).coerceIn(8f, 44f)
                freeX = round(join.joinX + (vx / vLen) * nudge)
                freeY = round(join.joinY + (vy / vLen) * nudge)
            }
            VectorGeometry.withEndpointCoords(obj, join.handleId, freeX, freeY)
        } else {
            null
        }
        val nextJoints = st.endpointJoints.filterNot { j ->
            j.involvesEndpoint(join.curveId, join.handleId) &&
                j.involvesEndpoint(join.targetObjId, join.targetHandleId)
        }
        val nextPending = queuedSecondJoinCandidate?.also { queuedSecondJoinCandidate = null }
        _uiState.update { s ->
            s.copy(
                objects = if (updatedObj != null) {
                    s.objects.map { if (it.id == updatedObj.id) updatedObj else it }
                } else {
                    s.objects
                },
                endpointJoints = nextJoints,
                pendingCurveJoin = nextPending,
                pinnedCurveHandleIds = s.pinnedCurveHandleIds - join.handleId,
            )
        }
        pushHistory("Anular unión")
        showToast("Unión anulada · Punto libre", 2200)
    }

    fun moveEndpointHandleLive(
        updated: VectorObject,
        handleId: String,
        tx: Float,
        ty: Float,
        scrX: Float = 0f,
        scrY: Float = 0f,
        measure: String? = null,
    ) {
        _uiState.update { st ->
            // Transitive BFS over joints connected to (updated.id, handleId)
            val endpointUpdates = LinkedHashMap<Pair<Int, String>, Vec2>()
            val queue = ArrayDeque<Pair<Int, String>>()
            val startKey = updated.id to handleId
            endpointUpdates[startKey] = Vec2(tx, ty)
            queue.addLast(startKey)
            while (queue.isNotEmpty()) {
                val (oid, hid) = queue.removeFirst()
                for (j in st.endpointJoints) {
                    val partner = j.partnerOf(oid, hid) ?: continue
                    if (partner !in endpointUpdates) {
                        endpointUpdates[partner] = Vec2(tx, ty)
                        queue.addLast(partner)
                    }
                }
            }
            val nextObjs = st.objects.map { o ->
                var cur = if (o.id == updated.id) updated else o
                if (cur is LineObj || cur is CurveObj) {
                    for (hid in listOf("p1", "p2")) {
                        val pos = endpointUpdates[cur.id to hid]
                        if (pos != null && cur.id != updated.id) {
                            cur = VectorGeometry.withEndpointCoords(cur, hid, pos.x, pos.y)
                        }
                    }
                }
                cur
            }
            val nextLoupe = if (st.loupeEnabled) {
                LoupeState(
                    active = true,
                    imgX = tx,
                    imgY = ty,
                    scrX = scrX,
                    scrY = scrY,
                    pixelIdx = getPixelIndexAt(tx, ty),
                )
            } else {
                st.loupe.copy(active = false)
            }
            st.copy(objects = nextObjs, loupe = nextLoupe, measureText = measure)
        }
    }

    fun translateObjectsLive(
        origObjects: Map<Int, VectorObject>,
        dx: Float,
        dy: Float,
        ptrX: Float,
        ptrY: Float,
        scrX: Float,
        scrY: Float,
    ) {
        if (origObjects.isEmpty()) return
        _uiState.update { st ->
            val movedIds = origObjects.keys
            val movedById = origObjects.mapValues { (_, orig) -> orig.translated(dx, dy) }
            // Keep any external endpoints welded via EndpointJoint attached to moving group
            val externalUpdates = LinkedHashMap<Pair<Int, String>, Vec2>()
            for (j in st.endpointJoints) {
                if (j.objAId in movedIds && j.objBId !in movedIds) {
                    val movedObj = movedById[j.objAId] ?: continue
                    VectorGeometry.getEndpointCoords(movedObj, j.handleA)?.let {
                        externalUpdates[j.objBId to j.handleB] = it
                    }
                } else if (j.objBId in movedIds && j.objAId !in movedIds) {
                    val movedObj = movedById[j.objBId] ?: continue
                    VectorGeometry.getEndpointCoords(movedObj, j.handleB)?.let {
                        externalUpdates[j.objAId to j.handleA] = it
                    }
                }
            }
            val nextObjs = st.objects.map { o ->
                val moved = movedById[o.id]
                if (moved != null) {
                    moved
                } else if (o is LineObj || o is CurveObj) {
                    var cur = o
                    for (hid in listOf("p1", "p2")) {
                        externalUpdates[cur.id to hid]?.let { pt ->
                            cur = VectorGeometry.withEndpointCoords(cur, hid, pt.x, pt.y)
                        }
                    }
                    cur
                } else {
                    o
                }
            }
            st.copy(
                objects = nextObjs,
                pointerX = ptrX.roundToInt(),
                pointerY = ptrY.roundToInt(),
                loupe = st.loupe.copy(active = false),
            )
        }
    }

    fun groupSelectedObjects() {
        val st = _uiState.value
        val baseIds = activeSelectedIds(st)
        val validIds = st.objects.filter { !it.hidden && !it.locked }.map { it.id }.toSet()
        val targetIds = if (baseIds.size == 1) {
            val connected = VectorGeometry.findJointConnectedIds(baseIds, st.endpointJoints, validIds)
            if (connected.size >= 2) connected else baseIds
        } else {
            baseIds
        }
        if (targetIds.size < 2) {
            showToast("Selecciona al menos 2 capas o une trazos para agrupar", 2800)
            return
        }
        val gid = nextGroupId++
        _uiState.update { s ->
            s.copy(
                objects = s.objects.map { o -> if (o.id in targetIds) o.withGroupId(gid) else o },
                selectedIds = targetIds,
                selectedId = s.selectedId?.takeIf { it in targetIds } ?: targetIds.last(),
            )
        }
        pushHistory("Agrupar (${targetIds.size} capas)")
        showToast("${targetIds.size} capas agrupadas", 2400)
    }

    fun ungroupSelectedObjects() {
        val st = _uiState.value
        val baseIds = activeSelectedIds(st)
        if (baseIds.isEmpty()) return
        val groups = st.objects.filter { it.id in baseIds }.mapNotNull { it.groupId }.toSet()
        val targetIds = st.objects
            .filter { it.id in baseIds || (it.groupId != null && it.groupId in groups) }
            .map { it.id }
            .toSet()

        val singleObj = if (targetIds.size == 1) st.objects.firstOrNull { it.id == targetIds.first() } else null
        if (singleObj is VectorPathObj && singleObj.groupId == null && singleObj.subpaths.size > 1 && st.endpointJoints.none { it.involvesObject(singleObj.id) }) {
            // Split multi-subpath vector path into independent editable VectorPathObj layers
            val splitObjs = singleObj.subpaths.mapIndexed { idx, sp ->
                singleObj.copy(
                    id = nextId++,
                    name = "${singleObj.name}_${idx + 1}",
                    groupId = null,
                    subpaths = listOf(sp),
                )
            }
            _uiState.update { s ->
                s.copy(
                    objects = s.objects.filterNot { it.id == singleObj.id } + splitObjs,
                    selectedId = splitObjs.last().id,
                    selectedIds = setOf(splitObjs.last().id),
                )
            }
            pushHistory("Desagrupar trazado (${splitObjs.size})")
            showToast("Capas desagrupadas", 2400)
            return
        }

        val lastId = targetIds.lastOrNull()
        _uiState.update { s ->
            s.copy(
                objects = s.objects.map { o -> if (o.id in targetIds) o.withGroupId(null) else o },
                endpointJoints = s.endpointJoints.filterNot { it.objAId in targetIds || it.objBId in targetIds },
                selectedId = lastId,
                selectedIds = setOfNotNull(lastId),
                pinnedCurveHandleIds = emptySet(),
                pendingCurveJoin = null,
                disconnectJointCandidates = null,
            )
        }
        pushHistory("Desagrupar todo")
        showToast("Capas desagrupadas", 2400)
    }

    fun requestDisconnectJoint() {
        val st = _uiState.value
        val selIds = activeSelectedIds(st)
        val joints = st.endpointJoints.filter { j -> j.objAId in selIds || j.objBId in selIds }
        when {
            joints.isEmpty() -> showToast("No hay uniones activas en la selección", 2400)
            joints.size == 1 -> disconnectSingleJoint(joints[0].id)
            else -> _uiState.update { it.copy(disconnectJointCandidates = joints) }
        }
    }

    fun dismissDisconnectJointPicker() {
        _uiState.update { it.copy(disconnectJointCandidates = null) }
    }

    fun disconnectSingleJoint(jointId: Int) {
        val st = _uiState.value
        val joint = st.endpointJoints.firstOrNull { it.id == jointId } ?: return
        val remainingJoints = st.endpointJoints.filterNot { it.id == jointId }

        val objA = st.objects.firstOrNull { it.id == joint.objAId }
        val objB = st.objects.firstOrNull { it.id == joint.objBId }
        var nextObjects = st.objects

        // If objA and objB shared a groupId and are no longer connected via remaining joints, split into connected components
        val sharedGroup = objA?.groupId?.takeIf { it == objB?.groupId }
        if (sharedGroup != null) {
            val groupMembers = st.objects.filter { it.groupId == sharedGroup }.map { it.id }.toSet()
            val compA = VectorGeometry.findJointConnectedIds(setOf(joint.objAId), remainingJoints, groupMembers)
            if (joint.objBId !in compA) {
                val unassigned = groupMembers.toMutableSet()
                val groupUpdates = LinkedHashMap<Int, Int?>()
                while (unassigned.isNotEmpty()) {
                    val seed = unassigned.first()
                    val comp = VectorGeometry.findJointConnectedIds(setOf(seed), remainingJoints, unassigned)
                    unassigned.removeAll(comp)
                    val newGid = if (comp.size >= 2) nextGroupId++ else null
                    for (id in comp) groupUpdates[id] = newGid
                }
                nextObjects = st.objects.map { o ->
                    if (o.id in groupUpdates) o.withGroupId(groupUpdates[o.id]) else o
                }
            }
        }

        _uiState.update { s ->
            val clearPendingJoin = s.pendingCurveJoin?.let { pj ->
                (pj.curveId == joint.objAId && pj.handleId == joint.handleA && pj.targetObjId == joint.objBId) ||
                    (pj.curveId == joint.objBId && pj.handleId == joint.handleB && pj.targetObjId == joint.objAId)
            } == true
            s.copy(
                objects = nextObjects,
                endpointJoints = remainingJoints,
                disconnectJointCandidates = null,
                pendingCurveJoin = if (clearPendingJoin) null else s.pendingCurveJoin,
                pinnedCurveHandleIds = if (clearPendingJoin) {
                    s.pinnedCurveHandleIds - s.pendingCurveJoin.handleId
                } else {
                    s.pinnedCurveHandleIds
                },
            )
        }
        pushHistory("Desconectar unión")
        showToast("Unión desconectada", 2400)
    }

    fun replaceObjectLive(
        updated: VectorObject,
        loupeImg: Vec2? = null,
        scrX: Float = 0f,
        scrY: Float = 0f,
        measure: String? = null,
    ) {
        _uiState.update { st ->
            val nextObjs = st.objects.map { if (it.id == updated.id) updated else it }
            val nextLoupe = if (loupeImg != null && st.loupeEnabled) {
                LoupeState(
                    active = true,
                    imgX = loupeImg.x,
                    imgY = loupeImg.y,
                    scrX = scrX,
                    scrY = scrY,
                    pixelIdx = getPixelIndexAt(loupeImg.x, loupeImg.y),
                )
            } else {
                st.loupe.copy(active = false)
            }
            st.copy(objects = nextObjs, loupe = nextLoupe, measureText = measure)
        }
    }

    fun commitTransform() {
        hideLoupeAndMeasure()
        pushHistory("Transformar")
    }

    // =========================================================================
    // LAYER / OBJECT ACTIONS
    // =========================================================================
    fun toggleObjectLock(id: Int) {
        var nowLocked = false
        _uiState.update { st ->
            val nextObjs = st.objects.map { o ->
                if (o.id == id) {
                    nowLocked = !o.locked
                    o.withLocked(nowLocked)
                } else {
                    o
                }
            }
            val nextSel = if (nowLocked && st.selectedId == id) null else st.selectedId
            st.copy(objects = nextObjs, selectedId = nextSel)
        }
        pushHistory(if (nowLocked) "Bloquear" else "Desbloquear")
    }

    fun lockSelectedObject() {
        val targetIds = activeSelectedIds(_uiState.value)
        if (targetIds.isEmpty()) return
        _uiState.update { st ->
            st.copy(
                objects = st.objects.map { o -> if (o.id in targetIds) o.withLocked(true) else o },
                selectedId = null,
                selectedIds = emptySet(),
            )
        }
        pushHistory("Bloquear")
        showToast("Objeto bloqueado (desbloquéalo en panel TOOLS)")
    }

    fun toggleObjectHidden(id: Int) {
        _uiState.update { st ->
            var nowHidden = false
            val nextObjs = st.objects.map { o ->
                if (o.id == id) {
                    nowHidden = !o.hidden
                    o.withHidden(nowHidden)
                } else {
                    o
                }
            }
            val nextSel = if (nowHidden && st.selectedId == id) null else st.selectedId
            val nextSelIds = if (nowHidden) st.selectedIds - id else st.selectedIds
            st.copy(objects = nextObjs, selectedId = nextSel, selectedIds = nextSelIds)
        }
    }

    fun deleteObject(id: Int) {
        _uiState.update { st ->
            val clearPending = st.pendingConfirmObjectId == id
            st.copy(
                objects = st.objects.filterNot { it.id == id },
                endpointJoints = st.endpointJoints.filterNot { it.involvesObject(id) },
                selectedId = if (st.selectedId == id) null else st.selectedId,
                selectedIds = st.selectedIds - id,
                pendingConfirmObjectId = if (clearPending) null else st.pendingConfirmObjectId,
                pendingCurveJoin = if (clearPending || st.pendingCurveJoin?.targetObjId == id) null else st.pendingCurveJoin,
                pinnedCurveHandleIds = if (clearPending) emptySet() else st.pinnedCurveHandleIds,
            )
        }
        pushHistory("Eliminar")
    }

    fun deleteSelectedObject() {
        val st0 = _uiState.value
        val targetIds = activeSelectedIds(st0)
        if (targetIds.isEmpty()) return
        if (targetIds.size == 1) {
            deleteObject(targetIds.first())
            return
        }
        _uiState.update { st ->
            val clearPending = st.pendingConfirmObjectId != null && st.pendingConfirmObjectId in targetIds
            st.copy(
                objects = st.objects.filterNot { it.id in targetIds },
                endpointJoints = st.endpointJoints.filterNot { it.objAId in targetIds || it.objBId in targetIds },
                selectedId = null,
                selectedIds = emptySet(),
                pendingConfirmObjectId = if (clearPending) null else st.pendingConfirmObjectId,
                pendingCurveJoin = null,
                pinnedCurveHandleIds = emptySet(),
                areaSelection = if (st.areaTargetMode == AreaTargetMode.FLOATING_LAYERS) null else st.areaSelection,
                areaTargetMode = if (st.areaTargetMode == AreaTargetMode.FLOATING_LAYERS) AreaTargetMode.BASE_CANVAS else st.areaTargetMode,
                areaDetectedLayerIds = emptyList(),
            )
        }
        pushHistory("Eliminar (${targetIds.size})")
    }

    fun duplicateSelectedObject() {
        val selList = _uiState.value.selectedObjects
        if (selList.isEmpty()) return
        if (selList.size == 1) {
            val copy = selList[0].duplicated(nextId++, 24f)
            _uiState.update {
                it.copy(
                    objects = it.objects + copy,
                    selectedId = copy.id,
                    selectedIds = setOf(copy.id),
                    tool = DrawTool.SELECT,
                )
            }
            pushHistory("Duplicar")
            showToast("Objeto copiado — arrastra para moverlo libremente")
            return
        }
        val newGid = if (selList.first().groupId != null && selList.all { it.groupId == selList.first().groupId }) nextGroupId++ else null
        val idMap = LinkedHashMap<Int, Int>()
        val copies = selList.map { orig ->
            val cid = nextId++
            idMap[orig.id] = cid
            orig.duplicated(cid, 24f).withGroupId(newGid)
        }
        val st0 = _uiState.value
        val newJoints = st0.endpointJoints.mapNotNull { j ->
            val na = idMap[j.objAId]
            val nb = idMap[j.objBId]
            if (na != null && nb != null) {
                EndpointJoint(nextJointId++, na, j.handleA, nb, j.handleB)
            } else null
        }
        val copyIds = copies.map { it.id }.toSet()
        _uiState.update {
            it.copy(
                objects = it.objects + copies,
                endpointJoints = it.endpointJoints + newJoints,
                selectedId = copies.last().id,
                selectedIds = copyIds,
                tool = DrawTool.SELECT,
            )
        }
        pushHistory("Duplicar (${copies.size})")
        showToast("Objeto copiado — arrastra para moverlo libremente")
    }

    fun rotateSelectedObject(degrees: Float = 90f) {
        val selList = _uiState.value.selectedObjects
        if (selList.isEmpty()) return
        val rad = (degrees * PI / 180.0).toFloat()
        val rotatedMap = VectorGeometry.rotateObjectsAroundCenter(selList, rad).associateBy { it.id }
        _uiState.update { st ->
            st.copy(
                objects = st.objects.map { rotatedMap[it.id] ?: it },
                tool = if (st.areaTargetMode == AreaTargetMode.FLOATING_LAYERS) st.tool else DrawTool.SELECT,
            )
        }
        pushHistory("Rotar ${degrees.roundToInt()}°")
        showToast("Rotado ${degrees.roundToInt()}°")
    }

    fun flipSelectedHorizontal() {
        val selList = _uiState.value.selectedObjects
        if (selList.isEmpty()) return
        val flippedMap = VectorGeometry.flipObjectsHorizontalAroundCenter(selList).associateBy { it.id }
        _uiState.update { st ->
            st.copy(
                objects = st.objects.map { flippedMap[it.id] ?: it },
                tool = if (st.areaTargetMode == AreaTargetMode.FLOATING_LAYERS) st.tool else DrawTool.SELECT,
            )
        }
        pushHistory("Espejo horizontal")
        showToast("Volteado en espejo horizontal")
    }

    fun flipSelectedVertical() {
        val selList = _uiState.value.selectedObjects
        if (selList.isEmpty()) return
        val flippedMap = VectorGeometry.flipObjectsVerticalAroundCenter(selList).associateBy { it.id }
        _uiState.update { st ->
            st.copy(
                objects = st.objects.map { flippedMap[it.id] ?: it },
                tool = if (st.areaTargetMode == AreaTargetMode.FLOATING_LAYERS) st.tool else DrawTool.SELECT,
            )
        }
        pushHistory("Espejo vertical")
        showToast("Volteado en espejo vertical")
    }

    fun extendSelectedOrNewRect(mode: com.example.engine.RectExtendMode) {
        val st = _uiState.value
        val sel = st.selectedObject
        val modeLabel = when (mode) {
            com.example.engine.RectExtendMode.FULL_HEIGHT -> "a todo lo alto (${st.canvasHeight} px)"
            com.example.engine.RectExtendMode.FULL_WIDTH -> "a todo lo ancho (${st.canvasWidth} px)"
            com.example.engine.RectExtendMode.BOTH -> "a todo el lienzo (${st.canvasWidth}×${st.canvasHeight})"
        }
        if (sel is RectObj) {
            if (sel.locked) {
                showToast("Rectángulo bloqueado — desbloquéalo primero")
                return
            }
            val extended = VectorGeometry.extendRect(sel, st.canvasWidth, st.canvasHeight, mode)
            _uiState.update { s ->
                s.copy(
                    objects = s.objects.map { if (it.id == extended.id) extended else it },
                    showResizeSelectedDialog = false,
                )
            }
            pushHistory("Extender rectángulo")
            showToast("Rectángulo extendido $modeLabel")
            return
        }

        // No RectObj selected: create a new RectObj already extended across the canvas!
        val centerImgX = if (st.viewportWidth > 0f) {
            ((st.viewportWidth / 2f) - st.panX) / max(0.05f, st.zoom)
        } else {
            st.canvasWidth / 2f
        }
        val centerImgY = if (st.viewportHeight > 0f) {
            ((st.viewportHeight / 2f) - st.panY) / max(0.05f, st.zoom)
        } else {
            st.canvasHeight / 2f
        }
        val defaultW = min(240f, max(32f, st.canvasWidth * 0.25f))
        val defaultH = min(240f, max(32f, st.canvasHeight * 0.15f))
        val initX = round(centerImgX - defaultW / 2f).coerceIn(0f, max(0f, st.canvasWidth - defaultW))
        val initY = round(centerImgY - defaultH / 2f).coerceIn(0f, max(0f, st.canvasHeight - defaultH))
        val patSpec = st.activePatternFillSpec
        val baseRect = RectObj(
            id = nextId++,
            colorIdx = st.colorIdx,
            strokeWidth = st.strokeWidth,
            filled = st.filled || patSpec != null,
            patternFill = patSpec,
            x = initX,
            y = initY,
            w = defaultW,
            h = defaultH,
        )
        val created = VectorGeometry.extendRect(baseRect, st.canvasWidth, st.canvasHeight, mode)
        _uiState.update { s ->
            s.copy(
                objects = s.objects + created,
                selectedId = created.id,
                tool = DrawTool.SELECT,
            )
        }
        pushHistory("Rectángulo $modeLabel")
        showToast("Rectángulo creado $modeLabel")
    }

    fun mirrorSelectedObject() {
        val st = _uiState.value
        val selList = st.selectedObjects
        if (selList.isEmpty()) return
        val mode = if (st.mirrorMode == MirrorMode.CYLINDER) MirrorMode.CYLINDER else MirrorMode.FACE
        if (selList.size == 1) {
            val mirrored = VectorGeometry.createMirroredCopy(selList[0], nextId++, st.canvasWidth, mode)
            _uiState.update { it.copy(objects = it.objects + mirrored, selectedId = mirrored.id, selectedIds = setOf(mirrored.id), tool = DrawTool.SELECT) }
            pushHistory("Espejar objeto")
            showToast("Copia en espejo creada")
            return
        }
        val newGid = if (selList.first().groupId != null && selList.all { it.groupId == selList.first().groupId }) nextGroupId++ else null
        val idMap = LinkedHashMap<Int, Int>()
        val copies = selList.map { orig ->
            val cid = nextId++
            idMap[orig.id] = cid
            VectorGeometry.createMirroredCopy(orig, cid, st.canvasWidth, mode).withGroupId(newGid)
        }
        val newJoints = st.endpointJoints.mapNotNull { j ->
            val na = idMap[j.objAId]
            val nb = idMap[j.objBId]
            if (na != null && nb != null) EndpointJoint(nextJointId++, na, j.handleA, nb, j.handleB) else null
        }
        _uiState.update {
            it.copy(
                objects = it.objects + copies,
                endpointJoints = it.endpointJoints + newJoints,
                selectedId = copies.last().id,
                selectedIds = copies.map { c -> c.id }.toSet(),
                tool = DrawTool.SELECT,
            )
        }
        pushHistory("Espejar grupo")
        showToast("Copia en espejo creada")
    }

    fun bakeSelectedObjectsToBase() {
        val st = _uiState.value
        val targetObjs = st.selectedObjects
        if (targetObjs.isEmpty()) return
        if (targetObjs.size == 1) {
            bakeObjectToBase(targetObjs[0].id)
            return
        }
        val targetIds = targetObjs.map { it.id }.toSet()
        val w = st.canvasWidth
        val h = st.canvasHeight
        val baseSnap = baseIdx.copyOf()
        val transSnap = baseTransparent?.copyOf()
        val palSnap = palette.copyOf()
        val protColors = st.protectedColors
        val cleanObjs = targetObjs.map { o -> if (o is ImageOverlayObj) o.copy(previewAlpha = 1f) else o }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = withContext(Dispatchers.Default) {
                val merged = HardRasterizer.rasterizeAllToIndexBuffer(
                    baseIdx = baseSnap,
                    width = w,
                    height = h,
                    objects = cleanObjs,
                    protectedColors = protColors,
                )
                val nextTrans = if (transSnap != null) {
                    var anyRemaining = false
                    for (i in merged.indices) {
                        if (transSnap[i] && merged[i] != baseSnap[i]) transSnap[i] = false
                        if (transSnap[i]) anyRemaining = true
                    }
                    if (anyRemaining) transSnap else null
                } else null
                val bmp = BmpCodec.indicesToBitmap(merged, w, h, palSnap, nextTrans)
                Triple(merged, nextTrans, bmp)
            }
            baseIdx = result.first
            baseTransparent = result.second
            val oldBmp = backingBitmap
            backingBitmap = result.third
            _uiState.update { s ->
                s.copy(
                    baseBitmap = result.third.asImageBitmap(),
                    objects = s.objects.filterNot { it.id in targetIds },
                    endpointJoints = s.endpointJoints.filterNot { it.objAId in targetIds || it.objBId in targetIds },
                    selectedId = null,
                    selectedIds = emptySet(),
                    areaSelection = if (s.areaTargetMode == AreaTargetMode.FLOATING_LAYERS) null else s.areaSelection,
                    areaTargetMode = if (s.areaTargetMode == AreaTargetMode.FLOATING_LAYERS) AreaTargetMode.BASE_CANVAS else s.areaTargetMode,
                    areaDetectedLayerIds = emptyList(),
                    hasTransparentCutouts = result.second != null,
                    isBusy = false,
                )
            }
            oldBmp?.recycle()
            if (protColors.isNotEmpty()) rebuildProtectedMaskAsync(protColors)
            pushHistory("Aplicar grupo al BMP", includeBase = true)
            showToast("Capa aplicada al BMP base")
        }
    }

    fun bringSelectedToFront() {
        val st = _uiState.value
        val targetIds = activeSelectedIds(st)
        if (targetIds.isEmpty()) return
        val rest = st.objects.filterNot { it.id in targetIds }
        val moved = st.objects.filter { it.id in targetIds }
        if (rest.size == st.objects.size) return
        _uiState.update { it.copy(objects = rest + moved) }
        pushHistory("Al frente")
    }

    fun sendSelectedToBack() {
        val st = _uiState.value
        val targetIds = activeSelectedIds(st)
        if (targetIds.isEmpty()) return
        val moved = st.objects.filter { it.id in targetIds }
        val rest = st.objects.filterNot { it.id in targetIds }
        if (moved.isEmpty()) return
        _uiState.update { it.copy(objects = moved + rest) }
        pushHistory("Atrás")
    }

    fun unlockAllObjects() {
        val lockedCount = _uiState.value.objects.count { it.locked }
        if (lockedCount == 0) return
        _uiState.update { st ->
            st.copy(objects = st.objects.map { if (it.locked) it.withLocked(false) else it })
        }
        pushHistory("Desbloquear todos")
        showToast("$lockedCount objeto(s) desbloqueado(s)")
    }

    fun clearAllObjects() {
        if (_uiState.value.objects.isEmpty()) return
        _uiState.update {
            it.copy(
                objects = emptyList(),
                endpointJoints = emptyList(),
                selectedId = null,
                selectedIds = emptySet(),
                pendingConfirmObjectId = null,
                pendingCurveJoin = null,
                pinnedCurveHandleIds = emptySet(),
                disconnectJointCandidates = null,
            )
        }
        pushHistory("Limpiar objetos")
    }

    // =========================================================================
    // UNDO / REDO
    // =========================================================================
    private fun pushHistory(label: String, includeBase: Boolean = false) {
        while (history.size > historyPos + 1) history.removeAt(history.lastIndex)
        val st = _uiState.value
        history.add(
            HistoryEntry(
                label = label,
                objects = st.objects,
                selectedId = st.selectedId,
                baseIdxSnapshot = if (includeBase) baseIdx.copyOf() else null,
                baseTransparentSnapshot = if (includeBase) baseTransparent?.copyOf() else null,
                selectedIds = st.selectedIds,
                endpointJoints = st.endpointJoints,
            )
        )
        if (history.size > 35) history.removeAt(0)
        historyPos = history.lastIndex
        syncHistoryFlags()
    }

    fun undo() = applyHistoryAt(historyPos - 1)
    fun redo() = applyHistoryAt(historyPos + 1)

    private fun applyHistoryAt(pos: Int) {
        if (pos !in history.indices) return
        historyPos = pos
        val snap = history[pos]
        var latestBase: ByteArray? = null
        var latestTrans: BooleanArray? = null
        for (i in pos downTo 0) {
            val b = history[i].baseIdxSnapshot
            if (b != null) {
                latestBase = b
                latestTrans = history[i].baseTransparentSnapshot
                break
            }
        }
        val transChanged = (latestTrans == null) != (baseTransparent == null) ||
            (latestTrans != null && baseTransparent != null && !latestTrans.contentEquals(baseTransparent))
        if (latestBase != null && (!latestBase.contentEquals(baseIdx) || transChanged)) {
            baseIdx = latestBase.copyOf()
            baseTransparent = latestTrans?.copyOf()
            val st = _uiState.value
            val bmp = BmpCodec.indicesToBitmap(baseIdx, st.canvasWidth, st.canvasHeight, palette, baseTransparent)
            val oldBmp = backingBitmap
            backingBitmap = bmp
            _uiState.update {
                it.copy(
                    baseBitmap = bmp.asImageBitmap(),
                    objects = snap.objects,
                    selectedId = snap.selectedId,
                    selectedIds = snap.selectedIds,
                    endpointJoints = snap.endpointJoints,
                    pendingConfirmObjectId = null,
                    pendingCurveJoin = null,
                    pinnedCurveHandleIds = emptySet(),
                    disconnectJointCandidates = null,
                    draftObject = null,
                    areaSelection = null,
                    draftAreaRect = null,
                    areaTargetMode = AreaTargetMode.BASE_CANVAS,
                    areaDetectedLayerIds = emptyList(),
                    hasTransparentCutouts = baseTransparent != null,
                )
            }
            oldBmp?.recycle()
            if (st.protectedColors.isNotEmpty()) rebuildProtectedMaskAsync(st.protectedColors)
        } else {
            _uiState.update {
                it.copy(
                    objects = snap.objects,
                    selectedId = snap.selectedId,
                    selectedIds = snap.selectedIds,
                    endpointJoints = snap.endpointJoints,
                    pendingConfirmObjectId = null,
                    pendingCurveJoin = null,
                    pinnedCurveHandleIds = emptySet(),
                    disconnectJointCandidates = null,
                    draftObject = null,
                    areaSelection = null,
                    draftAreaRect = null,
                    areaTargetMode = AreaTargetMode.BASE_CANVAS,
                    areaDetectedLayerIds = emptyList(),
                )
            }
        }
        syncHistoryFlags()
    }

    private fun syncHistoryFlags() {
        _uiState.update { it.copy(canUndo = historyPos > 0, canRedo = historyPos < history.lastIndex) }
    }

    fun setShowLanguageDialog(show: Boolean) {
        _uiState.update { it.copy(showLanguageDialog = show) }
    }

    fun setAppLanguage(context: Context, language: AppLanguage) {
        LanguagePreferences.save(context.applicationContext, language)
        val effective = AppLanguage.resolveEffective(language)
        _uiState.update {
            it.copy(
                selectedLanguage = language,
                effectiveLanguage = effective,
            )
        }
        showToast("Idioma cambiado a ${effective.nativeName}", 2600)
    }

    fun showToast(msg: String, durationMs: Long = 2600L) {
        toastJob?.cancel()
        val localized = AppTranslations.translateDynamic(msg, _uiState.value.effectiveLanguage)
        _uiState.update { it.copy(toastMessage = localized) }
        toastJob = viewModelScope.launch {
            delay(durationMs)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }

    private fun resolveDisplayName(cr: ContentResolver, uri: Uri): String? {
        return try {
            cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        } catch (_: Throwable) {
            null
        }
    }

    override fun onCleared() {
        super.onCleared()
        backingBitmap?.recycle()
        backingBitmap = null
        backingProtectedBitmap?.recycle()
        backingProtectedBitmap = null
        vectorizeOriginalBitmap?.recycle()
        vectorizeOriginalBitmap = null
    }
}
