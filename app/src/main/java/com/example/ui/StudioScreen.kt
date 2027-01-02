package com.example.ui

import android.app.Activity
import android.content.Intent
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.engine.AutoPicturesSaver
import com.example.engine.DrawTool
import com.example.engine.EdgeCleanupMode
import com.example.engine.SdiDisFolders
import com.example.engine.StitchPattern
import com.example.i18n.LanguagePreferences
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalLocalizedContext
import com.example.i18n.tr
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonEmerald
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioOnPrimary
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceMuted
import com.example.ui.theme.StudioSurfaceElevated
import com.example.studio.StudioViewModel
import com.example.ui.canvas.LoupeOverlay
import com.example.ui.canvas.StudioCanvas
import com.example.ui.panels.AppearanceDialog
import com.example.ui.panels.BatchCompressionDialog
import com.example.ui.panels.BottomToolCategory
import com.example.ui.panels.BusyOverlay
import com.example.ui.panels.CaptureAreaToPatternDialog
import com.example.ui.panels.CloudStorageDialog
import com.example.ui.panels.ColorProtectionOptionsDialog
import com.example.ui.panels.ContourDialog
import com.example.ui.panels.CropCanvasDialog
import com.example.ui.panels.RemoveCoursesNeedlesDialog
import com.example.ui.panels.DisconnectJointPickerDialog
import com.example.ui.panels.EdgeCleanupDialog
import com.example.ui.panels.EdgeCleanupSourcePickerDialog
import com.example.ui.panels.FillConfirmOverlay
import com.example.ui.panels.FixedRightColorRail
import com.example.ui.panels.FloatingToolDock
import com.example.ui.panels.BmpConversionDialog
import com.example.ui.panels.ConversionDialog
import com.example.ui.panels.GalleryDialog
import com.example.ui.panels.GitHubUpdateDialog
import com.example.ui.panels.GuidedTourPreferences
import com.example.ui.panels.GuidedTourStep
import com.example.ui.panels.HomeTemplatesScreen
import com.example.ui.panels.ImportOverlayDialog
import com.example.ui.panels.InteractiveTourOverlay
import com.example.ui.panels.LanguagePickerDialog
import com.example.ui.panels.MagneticFloatingMenusOverlay
import com.example.ui.panels.SaveHubDialog
import com.example.ui.panels.NewCanvasDialog
import com.example.ui.panels.OverlayAlignmentPanel
import com.example.ui.panels.PatternEditorDialog
import com.example.ui.panels.PatternLibraryDialog
import com.example.ui.panels.PerfectionStudioDialog
import com.example.ui.panels.PhotonTabletWorkspace
import com.example.ui.panels.PicsArtTopBar
import com.example.ui.panels.PrecisionHandleNudgeOverlay
import com.example.ui.panels.ResizeObjectDialog
import com.example.ui.panels.SaveOverlayToPatternDialog
import com.example.ui.panels.ShapeConfirmOverlay
import com.example.ui.panels.StudioMenuDialog
import com.example.ui.panels.StudioToastOverlay
import com.example.ui.panels.VectorizeDialog
import com.example.ui.panels.VectorizeSourcePickerDialog
import com.example.ui.theme.PhotonStudioTheme
import com.example.ui.theme.StudioBackground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun StudioScreen(
    viewModel: StudioViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var toolsMenuExpanded by remember { mutableStateOf(false) }
    var colorsMenuExpanded by remember { mutableStateOf(false) }
    var showLayersSheet by remember { mutableStateOf(false) }
    var showPerfectionStudio by remember { mutableStateOf(false) }
    var showBatchCompress by remember { mutableStateOf(false) }
    var showCloudDialog by remember { mutableStateOf(false) }
    var showExitConfirmDialog by remember { mutableStateOf(false) }
    var showEdgeCleanupSourcePicker by remember { mutableStateOf(false) }
    var pendingOpenEdgeCleanup by remember { mutableStateOf(false) }
    var activeTourStep by remember { mutableStateOf<GuidedTourStep?>(null) }
    var tourMenuRect by remember { mutableStateOf<Rect?>(null) }
    var tourToolsRect by remember { mutableStateOf<Rect?>(null) }
    var tourColorsRect by remember { mutableStateOf<Rect?>(null) }
    var tourZoomRect by remember { mutableStateOf<Rect?>(null) }
    var tourSaveRect by remember { mutableStateOf<Rect?>(null) }
    var showConversion by remember { mutableStateOf(false) }
    var showSaveHub by remember { mutableStateOf(false) }
    var pendingSaveSdi by remember { mutableStateOf(false) }
    var pendingExportPattern by remember { mutableStateOf<Triple<StitchPattern, Int, Int>?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.ensurePatternRepositoryLoaded(context)
        viewModel.checkUpdatesOnStartupIfNeeded()
    }

    // Lanzar automáticamente la visita guiada interactiva para nuevos usuarios (o tras actualización v25)
    LaunchedEffect(state.hasEnteredStudio, state.showHomeScreen) {
        if (state.hasEnteredStudio && !state.showHomeScreen && activeTourStep == null && GuidedTourPreferences.shouldAutoShow(context)) {
            activeTourStep = GuidedTourStep.HAMBURGER_MENU
        }
    }

    // Sincronizar contraste de íconos de barra de estado/navegación y mantener pantalla activa
    val view = LocalView.current
    val isDarkTheme = state.appearance.theme.isDark
    val keepScreenOn = state.appearance.keepScreenOn
    SideEffect {
        view.keepScreenOn = keepScreenOn
        val window = (view.context as? Activity)?.window
        if (window != null) {
            if (keepScreenOn) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            val ctrl = WindowCompat.getInsetsController(window, view)
            ctrl.isAppearanceLightStatusBars = !isDarkTheme
            ctrl.isAppearanceLightNavigationBars = !isDarkTheme
        }
    }

    // Foco de teclado físico: Space confirma el relleno en dos toques pendiente
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
    LaunchedEffect(state.pendingFill) {
        if (state.pendingFill != null) focusRequester.requestFocus()
    }

    // Colapsar menús flotantes cuando el usuario selecciona un objeto o área
    LaunchedEffect(state.selectedId, state.areaSelection != null) {
        if (state.selectedId != null || state.areaSelection != null) {
            toolsMenuExpanded = false
            colorsMenuExpanded = false
        }
    }

    // Zero-permission SAF launchers
    LaunchedEffect(state.isBusy, state.showHomeScreen, pendingOpenEdgeCleanup) {
        if (pendingOpenEdgeCleanup && !state.isBusy && !state.showHomeScreen) {
            pendingOpenEdgeCleanup = false
            viewModel.openEdgeCleanupDialog(EdgeCleanupMode.DEJAG)
        }
    }

    val openBmpForCleanupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            pendingOpenEdgeCleanup = true
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            viewModel.loadImageFromUri(context.contentResolver, uri, context.applicationContext)
        }
    }

    val openBmpLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            viewModel.loadImageFromUri(context.contentResolver, uri, context.applicationContext)
        }
    }

    val importOverlayLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.startImportOverlayFromUri(context.contentResolver, uri)
        }
    }

    val saveBmpLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/bmp"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportPhotonBmpToUri(context.contentResolver, uri, compressedRle8 = false)
        }
    }

    val saveBmpRle8Launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/bmp"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportPhotonBmpToUri(context.contentResolver, uri, compressedRle8 = true)
        }
    }

    val exportPatternBmpLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/bmp"),
    ) { uri ->
        val pending = pendingExportPattern
        pendingExportPattern = null
        if (uri != null && pending != null) {
            viewModel.exportPatternBmpToUri(
                contentResolver = context.contentResolver,
                uri = uri,
                pattern = pending.first,
                color1Idx = pending.second,
                color2Idx = pending.third,
            )
        }
    }

    val vectorizeImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.startVectorizeFromUri(context.contentResolver, uri)
        }
    }

    val exportSvgLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/svg+xml"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportVectorizeSvgToUri(context.contentResolver, uri)
        }
    }

    // Carpeta base SDI/DIS (árbol SAF persistente para guardar machotes y diseños)
    val treeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri == null) {
            // Selector cancelado: ya no queda pendiente el guardado en SDI
            pendingSaveSdi = false
        }
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            } catch (_: Throwable) {
                // Sin permiso persistente la carpeta solo servirá durante esta sesión
            }
            SdiDisFolders.setTreeUri(context, uri)
            viewModel.refreshGallery(context)
            viewModel.showToast("Carpeta guardada")
        }
    }

    val openBmpAction: () -> Unit = {
        openBmpLauncher.launch(
            arrayOf("image/bmp", "image/x-ms-bmp", "image/png", "image/jpeg", "image/*", "*/*")
        )
    }
    val importOverlayAction: () -> Unit = {
        importOverlayLauncher.launch(
            arrayOf("image/png", "image/jpeg", "image/bmp", "image/webp", "image/*", "*/*")
        )
    }
    val savedInPicturesPrefix = tr("Guardado en")
    val savePicturesErrorMsg = tr("No se pudo guardar en Pictures/Photon")

    // Guardado directo automático en Pictures/Photon/<nombre>.bmp sin pedir carpeta cada vez
    fun autoSaveToPicturesPhoton(onSaved: (() -> Unit)? = null) {
        val targetName = state.fileName
        scope.launch {
            val (savedUri, savedName) = withContext(Dispatchers.IO) {
                val bytes = viewModel.saveCurrentCanvasBmpBytes() ?: return@withContext (null to "")
                AutoPicturesSaver.saveBmpToPicturesPhoton(context, targetName, bytes)
            }
            if (savedUri != null) {
                viewModel.refreshGallery(context)
                viewModel.showToast("$savedInPicturesPrefix: Pictures/Photon/$savedName", 3200)
                onSaved?.invoke()
            } else {
                viewModel.showToast(savePicturesErrorMsg, 3200)
            }
        }
    }

    val saveBmpAction: () -> Unit = {
        autoSaveToPicturesPhoton()
    }

    // Guarda el diseño actual como machote en la subcarpeta SDI de la carpeta base
    fun guardarEnSdi() {
        val fileName = "${state.fileName}.bmp"
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                val bytes = viewModel.saveCurrentCanvasBmpBytes()
                bytes != null && SdiDisFolders.writeBmpToSubfolder(context, "SDI", fileName, bytes)
            }
            viewModel.showToast(
                if (ok) "Machote guardado en SDI" else "No se pudo guardar en SDI"
            )
        }
    }

    // Si el guardado en SDI quedó pendiente de elegir carpeta, en cuanto haya una se guarda solo
    LaunchedEffect(pendingSaveSdi) {
        if (pendingSaveSdi && SdiDisFolders.getTreeUri(context) != null) {
            pendingSaveSdi = false
            guardarEnSdi()
        }
    }

    // Comparte el BMP actual con Drive, OneDrive, Dropbox, WhatsApp o cualquier app instalada
    fun shareCurrentBmpToCloud() {
        val rawName = state.fileName.ifBlank { "diseno_photon" }
        val safeName = rawName.replace(Regex("[^a-zA-Z0-9._ -]"), "_").ifBlank { "diseno_photon" }
        scope.launch {
            val file = withContext(Dispatchers.IO) {
                val bytes = viewModel.saveCurrentCanvasBmpBytes(compressedRle8 = false) ?: return@withContext null
                val dir = java.io.File(context.cacheDir, "shared").apply { mkdirs() }
                java.io.File(dir, "$safeName.bmp").apply { writeBytes(bytes) }
            }
            if (file == null) {
                viewModel.showToast("No se pudo preparar el archivo para compartir")
                return@launch
            }
            runCatching {
                val uri = androidx.core.content.FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file,
                )
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/bmp"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(sendIntent, "Enviar BMP a la nube / app"))
            }.onFailure {
                viewModel.showToast("No se pudo abrir el menú para compartir")
            }
        }
    }

    // System Back closes open modals, trays, expanded fan menus, or selection cleanly before exiting
    val hasOpenOverlay = activeTourStep != null ||
        state.pendingFill != null ||
        showSaveHub ||
        showConversion ||
        state.showGallery ||
        state.conversionUi != null ||
        state.editingPatternTarget != null ||
        state.showPatternLibrary ||
        state.importOverlayUi != null ||
        state.saveOverlayToPatternId != null ||
        state.showResizeSelectedDialog ||
        state.colorOptionsTargetIdx != null ||
        state.contourUi != null ||
        state.edgeCleanupUi != null ||
        state.cropBounds != null ||
        state.removeKnitUi != null ||
        state.showCaptureAreaPatternDialog ||
        state.pickingAreaBgColor ||
        state.pickingDoubleMirrorColor ||
        state.showAppearanceDialog ||
        state.showStudioMenu ||
        showPerfectionStudio ||
        showBatchCompress ||
        showCloudDialog ||
        state.vectorizeUi != null ||
        state.showVectorizeSourcePicker ||
        state.updateUi != null ||
        state.showLanguageDialog ||
        state.showNewDialog ||
        (state.showHomeScreen && state.hasEnteredStudio) ||
        state.aligningOverlay != null ||
        showLayersSheet ||
        toolsMenuExpanded ||
        colorsMenuExpanded ||
        state.areaSelection != null ||
        state.tool == DrawTool.AREA_SELECT ||
        state.pendingConfirmObjectId != null ||
        state.selectedId != null

    BackHandler(enabled = true) {
        when {
            showExitConfirmDialog -> showExitConfirmDialog = false
            showCloudDialog -> showCloudDialog = false
            activeTourStep != null -> {
                activeTourStep = null
                GuidedTourPreferences.markCompleted(context)
            }
            state.pickingAreaBgColor -> viewModel.cancelAreaBgColorPick()
            state.pickingDoubleMirrorColor -> viewModel.cancelDoubleMirrorColorPick()
            state.showCaptureAreaPatternDialog -> viewModel.dismissCaptureAreaToPattern()
            state.removeKnitUi != null -> viewModel.dismissRemoveCoursesNeedlesDialog()
            state.pendingFill != null -> viewModel.cancelPendingFill()
            showSaveHub -> showSaveHub = false
            showConversion -> showConversion = false
            state.conversionUi != null -> viewModel.dismissConversion()
            state.showGallery -> viewModel.setShowGallery(false)
            state.editingPatternTarget != null -> viewModel.closePatternEditor()
            state.showPatternLibrary -> viewModel.setShowPatternLibrary(false)
            state.importOverlayUi != null -> viewModel.dismissImportOverlayDialog()
            state.saveOverlayToPatternId != null -> viewModel.dismissSaveOverlayToPattern()
            state.showResizeSelectedDialog -> viewModel.setShowResizeSelectedDialog(false)
            state.colorOptionsTargetIdx != null -> viewModel.dismissColorOptions()
            state.contourUi != null -> viewModel.dismissContourDialog()
            state.edgeCleanupUi != null -> viewModel.dismissEdgeCleanupDialog()
            showEdgeCleanupSourcePicker -> showEdgeCleanupSourcePicker = false
            state.disconnectJointCandidates != null -> viewModel.dismissDisconnectJointPicker()
            state.cropBounds != null -> viewModel.dismissCropDialog()
            state.showAppearanceDialog -> viewModel.setShowAppearanceDialog(false)
            state.showStudioMenu -> viewModel.setShowStudioMenu(false)
            showPerfectionStudio -> showPerfectionStudio = false
            showBatchCompress -> showBatchCompress = false
            state.vectorizeUi != null -> viewModel.dismissVectorizeDialog()
            state.showVectorizeSourcePicker -> viewModel.setShowVectorizeSourcePicker(false)
            state.updateUi != null -> viewModel.dismissUpdateDialog()
            state.showLanguageDialog -> viewModel.setShowLanguageDialog(false)
            state.showNewDialog -> viewModel.setShowNewDialog(false)
            state.showHomeScreen && state.hasEnteredStudio -> viewModel.setShowHomeScreen(false)
            state.aligningOverlay != null -> viewModel.finishAlignOverlay(bakeToBase = false)
            showLayersSheet -> showLayersSheet = false
            toolsMenuExpanded -> toolsMenuExpanded = false
            colorsMenuExpanded -> colorsMenuExpanded = false
            state.areaSelection != null -> viewModel.clearAreaSelection()
            state.tool == DrawTool.AREA_SELECT -> viewModel.setTool(DrawTool.SELECT)
            state.pendingConfirmObjectId != null -> viewModel.confirmPendingObject()
            state.selectedId != null -> viewModel.selectObjectById(null)
            else -> showExitConfirmDialog = true
        }
    }

    val localizedContext = remember(state.effectiveLanguage, context) {
        LanguagePreferences.createLocalizedContext(context, state.effectiveLanguage)
    }
    val layoutDir = if (state.effectiveLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    // NUNCA reemplazar LocalContext con createConfigurationContext(): Dialog/AlertDialog/Popup
    // necesitan el Context de la Activity (con su Window token) o lanzan BadTokenException.
    // LocalResources actualiza stringResource(R.string.*) en vivo manteniendo la Activity intacta.
    PhotonStudioTheme(themePreset = state.appearance.theme) {
    CompositionLocalProvider(
        LocalResources provides localizedContext.resources,
        LocalConfiguration provides localizedContext.resources.configuration,
        LocalAppLanguage provides state.effectiveLanguage,
        LocalLocalizedContext provides localizedContext,
        LocalLayoutDirection provides layoutDir,
    ) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackground)
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp && event.key == Key.Spacebar && state.pendingFill != null) {
                    viewModel.confirmPendingFill()
                    true
                } else {
                    false
                }
            },
    ) {
        // Adaptive Window Size Class switch:
        // Tablet / Expanded (>= 600dp wide) -> Classic Santoni Photon Desktop CAD Workstation
        // Compact Phone (< 600dp wide) -> Photon-themed Mobile PicsArt + Floating Dock layout
        val isTabletWorkspace = maxWidth >= 600.dp

        if (isTabletWorkspace) {
            PhotonTabletWorkspace(
                state = state,
                viewModel = viewModel,
                onOpenBmpClick = openBmpAction,
                onImportOverlayClick = importOverlayAction,
                onConvertClick = { autoSaveToPicturesPhoton() },
                onSaveBmpClick = { autoSaveToPicturesPhoton() },
                onGalleryClick = { viewModel.setShowGallery(true) },
            )
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                // 1. Full-bleed interactive native Canvas
                StudioCanvas(
                    state = state,
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize(),
                )

                // 2. Barra superior minimalista sin duplicados (Menú ☰, Undo/Redo, Zoom %, Guardar)
                PicsArtTopBar(
                    state = state,
                    viewModel = viewModel,
                    onOpenBmpClick = openBmpAction,
                    onImportOverlayClick = importOverlayAction,
                    onConvertClick = {
                        toolsMenuExpanded = false
                        colorsMenuExpanded = false
                        autoSaveToPicturesPhoton()
                    },
                    onSaveBmpClick = saveBmpAction,
                    onGalleryClick = { viewModel.setShowGallery(true) },
                    onMenuBounds = { tourMenuRect = it },
                    onZoomBounds = { tourZoomRect = it },
                    onSaveBounds = { tourSaveRect = it },
                )

                // 3. Únicamente 2 menús flotantes magnéticos (Herramientas y Colores) con imán a 4 lados y 4 esquinas en Modo Abanico
                MagneticFloatingMenusOverlay(
                    state = state,
                    viewModel = viewModel,
                    toolsExpanded = toolsMenuExpanded,
                    onToolsExpandedChange = { toolsMenuExpanded = it },
                    colorsExpanded = colorsMenuExpanded,
                    onColorsExpandedChange = { colorsMenuExpanded = it },
                    showLayersSheet = showLayersSheet,
                    onShowLayersSheetChange = { showLayersSheet = it },
                    onToolsAnchorBounds = { tourToolsRect = it },
                    onColorsAnchorBounds = { tourColorsRect = it },
                    onPerfectionClick = { showPerfectionStudio = true },
                    onVectorizeClick = { viewModel.setShowVectorizeSourcePicker(true) },
                    onCropClick = { viewModel.openCropDialog() },
                    onRemoveKnitClick = { viewModel.openRemoveCoursesNeedlesDialog() },
                    onDoubleMirrorClick = { viewModel.startDoubleMirrorColorPick() },
                    onEdgeCleanupClick = { viewModel.openEdgeCleanupDialog(com.example.engine.EdgeCleanupMode.DEJAG) },
                )

                // 5. Precision Pixel-by-Pixel Alignment Panel (replaces bottom dock while aligning)
                OverlayAlignmentPanel(state = state, viewModel = viewModel)

                // 5A. Flechas flotantes ±1 aguja / ±1 pasada junto a las 4 bolitas de selección/área
                PrecisionHandleNudgeOverlay(state = state, viewModel = viewModel)

                // 5B. Corner Confirm Button + Curve Join Confirmation HUD
                ShapeConfirmOverlay(
                    state = state,
                    viewModel = viewModel,
                    topPadding = 104.dp,
                    endPadding = 74.dp,
                    applyStatusBarPadding = true,
                )

                // 6. Precision Magnifier Loupe
                LoupeOverlay(state = state, palette = viewModel.palette)

                // 6B. Floating Confirm/Cancel for the two-tap flood fill
                FillConfirmOverlay(state = state, viewModel = viewModel)

                // 7. Floating Toast & Busy Indicator
                StudioToastOverlay(
                    message = state.toastMessage,
                    topDrawerOpen = false,
                )
                BusyOverlay(isBusy = state.isBusy)
            }
        }

        // 7B. Pantalla inicial: Galería local del usuario con permiso automático y filtros
        if (state.showHomeScreen) {
            HomeTemplatesScreen(
                state = state,
                viewModel = viewModel,
                isTablet = isTabletWorkspace,
                onOpenBmpClick = openBmpAction,
                onGalleryClick = { viewModel.setShowGallery(true) },
                onPickFolderClick = { treeLauncher.launch(null) },
                onEdgeCleanupClick = {
                    if (state.hasEnteredStudio) {
                        viewModel.setShowHomeScreen(false)
                        viewModel.openEdgeCleanupDialog(EdgeCleanupMode.DEJAG)
                    } else {
                        showEdgeCleanupSourcePicker = true
                    }
                },
                onBatchCompressClick = { showBatchCompress = true },
                onCloudStorageClick = { showCloudDialog = true },
            )
            StudioToastOverlay(
                message = state.toastMessage,
                topDrawerOpen = false,
            )
            BusyOverlay(isBusy = state.isBusy)
        }

        // 8. Studio Modals & Dialogs (shared cleanly across Phone & Tablet layouts)
        NewCanvasDialog(
            visible = state.showNewDialog,
            onDismiss = { viewModel.setShowNewDialog(false) },
            onCreate = { w, h ->
                viewModel.createBlankCanvas(
                    width = w,
                    height = h,
                    fillIdx = 11,
                    name = "nuevo_${w}x${h}",
                    withStarterBands = false,
                )
                viewModel.setShowHomeScreen(false)
            },
        )
        ColorProtectionOptionsDialog(state = state, viewModel = viewModel)
        ContourDialog(state = state, viewModel = viewModel)
        EdgeCleanupDialog(state = state, viewModel = viewModel)
        CropCanvasDialog(state = state, viewModel = viewModel)
        RemoveCoursesNeedlesDialog(state = state, viewModel = viewModel)
        AppearanceDialog(state = state, viewModel = viewModel)
        StudioMenuDialog(
            state = state,
            viewModel = viewModel,
            onOpenBmpClick = openBmpAction,
            onImportOverlayClick = importOverlayAction,
            onSaveHubClick = { autoSaveToPicturesPhoton() },
            onGalleryClick = { viewModel.setShowGallery(true) },
            onStartGuidedTour = {
                viewModel.setShowHomeScreen(false)
                toolsMenuExpanded = false
                colorsMenuExpanded = false
                activeTourStep = GuidedTourStep.HAMBURGER_MENU
            },
            onPerfectionClick = { showPerfectionStudio = true },
            onBatchCompressClick = { showBatchCompress = true },
            onCloudStorageClick = { showCloudDialog = true },
        )
        PerfectionStudioDialog(
            visible = showPerfectionStudio,
            state = state,
            viewModel = viewModel,
            onDismiss = { showPerfectionStudio = false },
        )
        BatchCompressionDialog(
            visible = showBatchCompress,
            onDismiss = { showBatchCompress = false },
        )
        DisconnectJointPickerDialog(state = state, viewModel = viewModel)
        EdgeCleanupSourcePickerDialog(
            visible = showEdgeCleanupSourcePicker,
            onDismiss = { showEdgeCleanupSourcePicker = false },
            onPickImage = {
                showEdgeCleanupSourcePicker = false
                openBmpForCleanupLauncher.launch(
                    arrayOf("image/bmp", "image/x-ms-bmp", "image/png", "image/jpeg", "image/*", "*/*")
                )
            },
            onUseCurrentCanvas = {
                showEdgeCleanupSourcePicker = false
                viewModel.setShowHomeScreen(false)
                viewModel.openEdgeCleanupDialog(EdgeCleanupMode.DEJAG)
            },
        )
        VectorizeSourcePickerDialog(
            visible = state.showVectorizeSourcePicker,
            onDismiss = { viewModel.setShowVectorizeSourcePicker(false) },
            onVectorizeCurrentCanvas = { viewModel.startVectorizeCurrentCanvas() },
            onPickImageToVectorize = {
                viewModel.setShowVectorizeSourcePicker(false)
                vectorizeImageLauncher.launch(
                    arrayOf("image/png", "image/jpeg", "image/bmp", "image/webp", "image/*", "*/*")
                )
            },
        )
        VectorizeDialog(
            state = state,
            viewModel = viewModel,
            onExportSvgClick = {
                exportSvgLauncher.launch(viewModel.suggestedVectorizeSvgFileName())
            },
        )
        GitHubUpdateDialog(state = state, viewModel = viewModel)
        LanguagePickerDialog(state = state, viewModel = viewModel)
        PatternLibraryDialog(
            state = state,
            viewModel = viewModel,
            onExportPatternBmp = { pat, c1, c2 ->
                pendingExportPattern = Triple(pat, c1, c2)
                val safeName = pat.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "puntada" }
                exportPatternBmpLauncher.launch("${safeName}_${pat.width}x${pat.height}.bmp")
            },
        )
        PatternEditorDialog(state = state, viewModel = viewModel)
        ImportOverlayDialog(state = state, viewModel = viewModel)
        GalleryDialog(state = state, viewModel = viewModel)
        BmpConversionDialog(state = state, viewModel = viewModel)
        ResizeObjectDialog(state = state, viewModel = viewModel)
        SaveOverlayToPatternDialog(state = state, viewModel = viewModel)
        CaptureAreaToPatternDialog(state = state, viewModel = viewModel)
        ConversionDialog(
            visible = showConversion,
            state = state,
            viewModel = viewModel,
            onDismiss = { showConversion = false },
            onPickFolderClick = { treeLauncher.launch(null) },
            folderChosen = SdiDisFolders.getTreeUri(context) != null,
        )
        SaveHubDialog(
            visible = showSaveHub,
            onDismiss = { showSaveHub = false },
            onConvertClick = {
                showSaveHub = false
                showConversion = true
            },
            onSaveSdiClick = {
                showSaveHub = false
                if (SdiDisFolders.getTreeUri(context) != null) {
                    guardarEnSdi()
                } else {
                    // Sin carpeta base: primero elegirla y el guardado en SDI sigue solo
                    pendingSaveSdi = true
                    treeLauncher.launch(null)
                }
            },
            onSaveBmpClick = {
                showSaveHub = false
                saveBmpAction()
            },
            onSaveBmpRle8Click = {
                showSaveHub = false
                saveBmpRle8Launcher.launch(viewModel.suggestedExportFileName(compressedRle8 = true))
            },
            onCloudSaveClick = {
                showSaveHub = false
                showCloudDialog = true
            },
        )
        CloudStorageDialog(
            visible = showCloudDialog,
            state = state,
            viewModel = viewModel,
            onDismiss = { showCloudDialog = false },
            onOpenFromSaf = openBmpAction,
            onSaveBmpToSaf = { saveBmpLauncher.launch(viewModel.suggestedExportFileName(compressedRle8 = false)) },
            onSaveRle8ToSaf = { saveBmpRle8Launcher.launch(viewModel.suggestedExportFileName(compressedRle8 = true)) },
            onShareBmp = { shareCurrentBmpToCloud() },
        )

        if (showExitConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showExitConfirmDialog = false },
                containerColor = StudioSurfaceElevated,
                title = {
                    Text(
                        text = tr("¿Salir de Photon BMP?"),
                        color = StudioOnSurface,
                    )
                },
                text = {
                    Text(
                        text = tr("¿Quieres guardar tu trabajo en Pictures/Photon antes de salir?"),
                        color = StudioOnSurfaceMuted,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showExitConfirmDialog = false
                            autoSaveToPicturesPhoton {
                                (context as? Activity)?.finish()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PhotonEmerald,
                            contentColor = StudioOnPrimary,
                        ),
                    ) {
                        Text(tr("Guardar y salir"))
                    }
                },
                dismissButton = {
                    androidx.compose.foundation.layout.Row {
                        TextButton(
                            onClick = { showExitConfirmDialog = false },
                        ) {
                            Text(tr("Seguir editando"), color = PhotonCyan)
                        }
                        OutlinedButton(
                            onClick = {
                                showExitConfirmDialog = false
                                (context as? Activity)?.finish()
                            },
                            border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
                        ) {
                            Text(tr("Salir sin guardar"), color = StudioOnSurface)
                        }
                    }
                },
            )
        }

        // 9. Visita guiada interactiva paso a paso (Coach Marks)
        if (!state.showHomeScreen && !isTabletWorkspace) {
            val tourRect = when (activeTourStep) {
                GuidedTourStep.HAMBURGER_MENU -> tourMenuRect
                GuidedTourStep.FLOATING_TOOLS -> tourToolsRect
                GuidedTourStep.FLOATING_COLORS -> tourColorsRect
                GuidedTourStep.ZOOM_AND_GRID -> tourZoomRect
                GuidedTourStep.SAVE_EXPORT -> tourSaveRect
                null -> null
            }
            InteractiveTourOverlay(
                step = activeTourStep,
                targetRect = tourRect,
                onTargetTapped = { current ->
                    when (current) {
                        GuidedTourStep.HAMBURGER_MENU -> {
                            toolsMenuExpanded = false
                            colorsMenuExpanded = false
                        }
                        GuidedTourStep.FLOATING_TOOLS -> {
                            toolsMenuExpanded = true
                        }
                        GuidedTourStep.FLOATING_COLORS -> {
                            toolsMenuExpanded = false
                            colorsMenuExpanded = true
                        }
                        GuidedTourStep.ZOOM_AND_GRID -> {
                            colorsMenuExpanded = false
                            viewModel.fitToScreen()
                        }
                        GuidedTourStep.SAVE_EXPORT -> {
                            toolsMenuExpanded = false
                            colorsMenuExpanded = false
                        }
                    }
                    val next = current.next()
                    if (next == null) {
                        activeTourStep = null
                        GuidedTourPreferences.markCompleted(context)
                    } else {
                        activeTourStep = next
                    }
                },
                onSkip = {
                    activeTourStep = null
                    toolsMenuExpanded = false
                    colorsMenuExpanded = false
                    GuidedTourPreferences.markCompleted(context)
                },
            )
        }
    }
    }
    }
}
