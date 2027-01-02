package com.example.studio

import androidx.compose.ui.graphics.ImageBitmap
import com.example.engine.AreaSelectionRect
import com.example.engine.ClashCloseOptions
import com.example.engine.CleanupViewMode
import com.example.engine.CropBounds
import com.example.engine.DejagOptions
import com.example.engine.DoubleMirrorSides
import com.example.engine.DrawTool
import com.example.engine.EdgeCleanupMode
import com.example.engine.EndpointJoint
import com.example.engine.ImageOverlayObj
import com.example.engine.KnitCourseColorStats
import com.example.engine.KnitRemoveAxis
import com.example.engine.KnitRemoveMode
import com.example.engine.LineObj
import com.example.engine.MirrorMode
import com.example.engine.PaletteMode
import com.example.engine.PatternContainer
import com.example.engine.PatternFillSpec
import com.example.engine.PatternViewMode
import com.example.engine.PreparedOverlayImport
import com.example.engine.StitchPattern
import com.example.engine.StraightenHVOptions
import com.example.engine.TraceParams
import com.example.engine.TracePreviewMode
import com.example.engine.VectorGeometry
import com.example.engine.VectorObject
import com.example.engine.VectorTraceResult
import com.example.i18n.AppLanguage
import com.example.library.GitHubTemplateItem
import com.example.library.LibraryCategory
import com.example.ui.theme.StudioAppearanceConfig
import com.example.update.GitHubReleaseInfo
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

enum class AreaTargetMode {
    BASE_CANVAS,
    ASK_USER,
    FLOATING_LAYERS,
}

data class LoupeState(
    val active: Boolean = false,
    val imgX: Float = 0f,
    val imgY: Float = 0f,
    val scrX: Float = 0f,
    val scrY: Float = 0f,
    val pixelIdx: Int? = null,
)

/**
 * Relleno en dos toques: el primer toque solo marca el punto (con lupa de precisión)
 * y el relleno se aplica al confirmar con el botón flotante ✓ o la tecla Space.
 */
data class PendingFillState(
    val imgX: Float,
    val imgY: Float,
    val scrX: Float,
    val scrY: Float,
    val globalColor: Boolean,
)

data class ImportOverlayUiState(
    val draft: PreparedOverlayImport,
    val previewBitmap: ImageBitmap,
    val editingExistingOverlayId: Int? = null,
)

/** Un archivo de imagen en la galería (carpeta SAF base o MediaStore). */
data class GalleryItem(
    val uriString: String,
    val name: String,
    val lastModified: Long,
    val sizeBytes: Long,
    val fromMediaStore: Boolean = false,
)

/**
 * Flujo v5 «Convertir a BMP»: imagen elegida en la galería (o en el selector)
 * que se cuantiza a la paleta Photon con zoom, agrupación de colores,
 * brillo/sombras y limpieza profesional antes de quedar como lienzo base.
 */
data class ConversionUiState(
    val draft: PreparedOverlayImport,
    val previewBitmap: ImageBitmap,
    val sourceUriString: String? = null,
    val brightness: Int = 0,
    val shadows: Int = 0,
    val selectedSlotIds: Set<Int> = emptySet(),
    /** Índices ya limpiados (motas/bordes); si existe, manda sobre el draft. */
    val cleanedIndices: ByteArray? = null,
    val lastCleanupChanged: Int = 0,
    val lastCleanupLabel: String? = null,
    val working: Boolean = false,
)

/**
 * Flujo «Contorno» (v6; corregido en v7): modal que se abre desde el menú de
 * un color o desde la herramienta Contorno del botón flotante. El usuario
 * elige el color OBJETIVO y el COLOR DEL CONTORNO (otro color, con el que se
 * pinta el borde); la app lista los colores vecinos que el contorno tocaría
 * y permite protegerlos (los protegidos no se sobrescriben). El preview
 * (mitad de la pantalla, con zoom) se recalcula en vivo.
 */
data class ContourUiState(
    val targetIdx: Int,
    /** Color con el que se pinta el borde (v7: SIEMPRE distinto del objetivo). */
    val contourIdx: Int,
    /** Índices afectados (vecinos) ordenados por píxeles tocados, mayor primero. */
    val affectedColors: List<Int> = emptyList(),
    /** Píxeles que cambiarían por cada índice afectado, con la protección actual. */
    val changedByColor: Map<Int, Int> = emptyMap(),
    /** Copia de trabajo de la protección dentro del modal (se sincroniza con la global). */
    val protectedInModal: Set<Int> = emptySet(),
    val thickness: Int = 1,
    val previewBitmap: ImageBitmap? = null,
    val totalChanged: Int = 0,
    val working: Boolean = false,
)

/**
 * Estado del estudio nativo 1:1 «Limpiar Dentado + Auto-Cierre Choques 8S»:
 * opera a resolución nativa del BMP con ZERO anti-aliasing, vista previa con
 * «Zoom al cambio» (Después / Cambios en magenta / Antes) y respeto total a colores protegidos.
 */
data class EdgeCleanupUiState(
    val mode: EdgeCleanupMode = EdgeCleanupMode.DEJAG,
    val canvasColors: List<Int> = emptyList(),
    val dejagOptions: DejagOptions = DejagOptions(),
    val straightenOptions: StraightenHVOptions = StraightenHVOptions(),
    val clashOptions: ClashCloseOptions = ClashCloseOptions(),
    val viewMode: CleanupViewMode = CleanupViewMode.AFTER,
    val zoomToFocus: Boolean = false,
    val focusIndex: Int = 0,
    val focusPoints: List<Pair<Int, Int>> = emptyList(),
    val previewBitmap: ImageBitmap? = null,
    val changedPixels: Int = 0,
    val regionsAffected: Int = 0,
    val working: Boolean = false,
)

enum class VectorizeSourceKind {
    EXTERNAL_IMAGE,
    CURRENT_CANVAS,
    EXISTING_OVERLAY,
}

/**
 * Estado del estudio de Vectorización estilo CorelDRAW PowerTRACE («Vectorización por contorno»):
 * presets (Logotipo, Logo detallado, Clipart, Dibujo lineal, Alta calidad), sliders de Detalle,
 * Suavizado y Suavizado de esquinas, eliminación de color de fondo, fusión/remapeo de colores
 * Photon, vista previa interactiva (Resultado, Antes/Después, Líneas/Nodos, Original) y salida
 * como objetos vectoriales editables, BMP base limpio o exportación SVG real.
 */
data class VectorizeUiState(
    val sourceKind: VectorizeSourceKind,
    val draft: PreparedOverlayImport,
    val params: TraceParams = TraceParams(),
    val previewMode: TracePreviewMode = TracePreviewMode.SPLIT,
    val previewBitmap: ImageBitmap? = null,
    val traceResult: VectorTraceResult? = null,
    val detectedBackgroundSlotId: Int? = null,
    val selectedSlotIds: Set<Int> = emptySet(),
    val sourceOverlayId: Int? = null,
    val targetOriginX: Float = 0f,
    val targetOriginY: Float = 0f,
    val working: Boolean = false,
)

data class UpdateUiState(
    val release: GitHubReleaseInfo,
    val downloading: Boolean = false,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val downloadedApkPath: String? = null,
    val needsInstallPermission: Boolean = false,
    val errorMessage: String? = null,
)

data class OverlayLongPressState(
    val active: Boolean = false,
    val scrX: Float = 0f,
    val scrY: Float = 0f,
    val progress: Float = 0f, // 0f..1f over 2 seconds
)

data class CurveJoinState(
    val curveId: Int,
    val handleId: String,       // "p1" or "p2" on curveId
    val targetObjId: Int,
    val targetHandleId: String, // "p1" or "p2" on targetObjId
    val joinX: Float,
    val joinY: Float,
    val origX: Float,
    val origY: Float,
    val confirmed: Boolean = false,
)

data class RemoveKnitUiState(
    val axis: KnitRemoveAxis = KnitRemoveAxis.COURSES_Y,
    val mode: KnitRemoveMode = KnitRemoveMode.CONTIGUOUS_RANGE,
    val start: Int = 0,
    val endExclusive: Int = 0,
    val count: Int = 10,
)

data class StudioUiState(
    val fileName: String = "lienzo_santoni",
    val canvasWidth: Int = 1440,
    val canvasHeight: Int = 4360,
    val baseBitmap: ImageBitmap? = null,
    val protectedMaskBitmap: ImageBitmap? = null,
    val objects: List<VectorObject> = emptyList(),
    val draftObject: VectorObject? = null,
    val selectedId: Int? = null,
    val selectedIds: Set<Int> = emptySet(),
    val endpointJoints: List<EndpointJoint> = emptyList(),

    // Post-Draw Live Manipulation & Curve/Line Endpoint Join Workflow
    val pendingConfirmObjectId: Int? = null,
    val pendingCurveJoin: CurveJoinState? = null,
    val pinnedCurveHandleIds: Set<String> = emptySet(),
    val disconnectJointCandidates: List<EndpointJoint>? = null,

    // Viewport transform
    val zoom: Float = 0.2f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val viewportWidth: Float = 0f,
    val viewportHeight: Float = 0f,

    // Tool & drawing settings
    val tool: DrawTool = DrawTool.SELECT,
    val colorIdx: Int = 3, // Rojo (#FF0000)
    val paletteMode: PaletteMode = PaletteMode.TOP2,
    val strokeWidth: Int = 6,
    val filled: Boolean = true,
    val snapAngle: Boolean = false,
    val mirrorMode: MirrorMode = MirrorMode.NONE,
    val showGuides: Boolean = true,
    val loupeEnabled: Boolean = true,
    val loupeMag: Int = 6,

    // Color Protection (base BMP pixels with these indices cannot be overwritten)
    val protectedColors: Set<Int> = emptySet(),
    val colorOptionsTargetIdx: Int? = null, // Opened by 2-second hold on a color swatch

    // Pattern Containers & Active 2-Color Pattern Mode
    val containers: List<PatternContainer> = emptyList(),
    val patterns: List<StitchPattern> = emptyList(),
    val patternViewMode: PatternViewMode = PatternViewMode.GALLERY,
    val activePattern: StitchPattern? = null,
    val patternColor1Idx: Int = 1, // Negro (puntadas)
    val patternColor2Idx: Int = 4, // Amarillo limón (fondo)
    val patternTransparentBg: Boolean = false,
    val activePatternColorSlot: Int = 1, // 1 = Stitch color, 2 = Background color
    val showPatternLibrary: Boolean = false,
    val editingPatternTarget: Pair<PatternContainer, StitchPattern?>? = null,

    // Area Selection (2-phase: adjust frame -> Confirm -> options incl. Stretch/Shrink, Capture Pattern, Remove courses/needles)
    val areaSelection: AreaSelectionRect? = null,
    val draftAreaRect: AreaSelectionRect? = null,
    val areaTargetMode: AreaTargetMode = AreaTargetMode.BASE_CANVAS,
    val areaDetectedLayerIds: List<Int> = emptyList(),
    val hasTransparentCutouts: Boolean = false,
    val pickingAreaBgColor: Boolean = false,
    val pickingDoubleMirrorColor: Boolean = false,
    val doubleMirrorSides: DoubleMirrorSides = DoubleMirrorSides.BOTH,
    val doubleMirrorAsLayer: Boolean = false,
    val doubleMirrorYRange: Pair<Int, Int>? = null,
    val showCaptureAreaPatternDialog: Boolean = false,

    // Import Overlay, Pixel Alignment & Save-to-Pattern Dialogs
    val importOverlayUi: ImportOverlayUiState? = null,

    // Galería + Conversión a BMP (v5)
    val showGallery: Boolean = false,
    val galleryItems: List<GalleryItem> = emptyList(),
    val galleryLoading: Boolean = false,
    val conversionUi: ConversionUiState? = null,

    // Contorno de un color (v6)
    val contourUi: ContourUiState? = null,
    // Limpieza nativa 1:1 (Refinar Bordes + Alinear Ortogonales + Colisiones 8S)
    val edgeCleanupUi: EdgeCleanupUiState? = null,
    // Recorte de lienzo visual + numérico (Crop Canvas)
    val cropBounds: CropBounds? = null,
    // Quitar pasadas (Y) o agujas (X)
    val removeKnitUi: RemoveKnitUiState? = null,
    // Apariencia / Tema / Cuadrícula de píxeles + Menú organizado del estudio
    val appearance: StudioAppearanceConfig = StudioAppearanceConfig(),
    val showAppearanceDialog: Boolean = false,
    val showStudioMenu: Boolean = false,
    val courseColorStats: KnitCourseColorStats? = null,
    // Vectorización estilo CorelDRAW PowerTRACE
    val vectorizeUi: VectorizeUiState? = null,
    val showVectorizeSourcePicker: Boolean = false,

    // Actualizaciones OTA desde GitHub Releases (vn-1993/photon-bmp)
    val updateUi: UpdateUiState? = null,
    val checkingUpdates: Boolean = false,

    // Pantalla inicial estilo PicsArt + Biblioteca GitHub (SDI / DIS / PAT)
    val showHomeScreen: Boolean = true,
    val hasEnteredStudio: Boolean = false,
    val libraryItems: List<GitHubTemplateItem> = emptyList(),
    val libraryCategory: LibraryCategory? = null,
    val libraryLoading: Boolean = false,
    val libraryError: String? = null,
    val libraryOpeningItemId: String? = null,

    // Multi-idioma (ES, EN, FR, PT, IT, TR, AR, ZH + Automático del sistema)
    val selectedLanguage: AppLanguage = AppLanguage.SYSTEM,
    val effectiveLanguage: AppLanguage = AppLanguage.resolveEffective(AppLanguage.SYSTEM),
    val showLanguageDialog: Boolean = false,
    val aligningOverlayId: Int? = null,
    val alignStepPx: Int = 1,
    val saveOverlayToPatternId: Int? = null,
    val showResizeSelectedDialog: Boolean = false,
    val overlayHoldState: OverlayLongPressState = OverlayLongPressState(),

    // Drawers & Modals
    val topDrawerOpen: Boolean = false,
    val leftDrawerOpen: Boolean = false,
    val rightDrawerOpen: Boolean = false,
    val showNewDialog: Boolean = false,

    // Live HUD & Feedback
    val pointerX: Int = 0,
    val pointerY: Int = 0,
    val measureText: String? = null,
    val loupe: LoupeState = LoupeState(),
    val pendingFill: PendingFillState? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isBusy: Boolean = false,
    val toastMessage: String? = null,
) {
    val selectedObject: VectorObject?
        get() = objects.firstOrNull { it.id == selectedId && !it.locked && !it.hidden }

    val selectedObjects: List<VectorObject>
        get() = if (selectedIds.isNotEmpty()) {
            objects.filter { it.id in selectedIds && !it.locked && !it.hidden }
        } else {
            listOfNotNull(selectedObject)
        }

    val pendingConfirmObject: VectorObject?
        get() = pendingConfirmObjectId?.let { id ->
            objects.firstOrNull { it.id == id && !it.locked && !it.hidden }
        }

    val hasActiveConfirmableWork: Boolean
        get() = pendingConfirmObject != null || (areaSelection != null && !areaSelection.confirmed)

    val persistentNeedlesCourses: Pair<Int, Int>?
        get() {
            val d = draftObject
            if (d != null) return VectorGeometry.computeNeedlesAndCourses(d)
            val p = pendingConfirmObject
            if (p != null) return VectorGeometry.computeNeedlesAndCourses(p)
            val da = draftAreaRect
            if (da != null) return da.width to da.height
            val a = areaSelection
            if (a != null) {
                if (areaTargetMode == AreaTargetMode.FLOATING_LAYERS && selectedObjects.isNotEmpty()) {
                    val b = VectorGeometry.computeCombinedBounds(selectedObjects)
                    if (b != null) {
                        return b.width.roundToInt().coerceAtLeast(1) to b.height.roundToInt().coerceAtLeast(1)
                    }
                }
                return a.width to a.height
            }
            return null
        }

    val persistentLineExtra: String?
        get() {
            val line = (draftObject ?: pendingConfirmObject) as? LineObj ?: return null
            val len = hypot((line.x2 - line.x1).toDouble(), (line.y2 - line.y1).toDouble()).roundToInt()
            val ang = (atan2((line.y2 - line.y1).toDouble(), (line.x2 - line.x1).toDouble()) * 180.0 / PI).roundToInt()
            return "L:${len} · $ang°"
        }

    val activePatternFillSpec: PatternFillSpec?
        get() = activePattern?.let {
            PatternFillSpec(
                pattern = it,
                color1Idx = patternColor1Idx,
                color2Idx = patternColor2Idx,
                transparentBg = patternTransparentBg,
            )
        }

    val saveOverlayCandidate: ImageOverlayObj?
        get() = saveOverlayToPatternId?.let { id ->
            objects.firstOrNull { it.id == id } as? ImageOverlayObj
        }

    val aligningOverlay: ImageOverlayObj?
        get() = aligningOverlayId?.let { id ->
            objects.firstOrNull { it.id == id && !it.hidden } as? ImageOverlayObj
        }
}
