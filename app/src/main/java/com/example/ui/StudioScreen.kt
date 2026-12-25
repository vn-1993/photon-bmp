package com.example.ui

import android.content.Intent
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.engine.SdiDisFolders
import com.example.engine.StitchPattern
import com.example.i18n.LanguagePreferences
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalLocalizedContext
import com.example.studio.StudioViewModel
import com.example.ui.canvas.LoupeOverlay
import com.example.ui.canvas.StudioCanvas
import com.example.ui.panels.AppearanceDialog
import com.example.ui.panels.BottomToolCategory
import com.example.ui.panels.BusyOverlay
import com.example.ui.panels.ColorProtectionOptionsDialog
import com.example.ui.panels.ContourDialog
import com.example.ui.panels.CropCanvasDialog
import com.example.ui.panels.EdgeCleanupDialog
import com.example.ui.panels.FillConfirmOverlay
import com.example.ui.panels.FixedRightColorRail
import com.example.ui.panels.FloatingToolDock
import com.example.ui.panels.BmpConversionDialog
import com.example.ui.panels.ConversionDialog
import com.example.ui.panels.GalleryDialog
import com.example.ui.panels.GitHubUpdateDialog
import com.example.ui.panels.HomeTemplatesScreen
import com.example.ui.panels.ImportOverlayDialog
import com.example.ui.panels.LanguagePickerDialog
import com.example.ui.panels.SaveHubDialog
import com.example.ui.panels.NewCanvasDialog
import com.example.ui.panels.OverlayAlignmentPanel
import com.example.ui.panels.PatternEditorDialog
import com.example.ui.panels.PatternLibraryDialog
import com.example.ui.panels.PhotonTabletWorkspace
import com.example.ui.panels.PicsArtBottomDock
import com.example.ui.panels.PicsArtTopBar
import com.example.ui.panels.ResizeObjectDialog
import com.example.ui.panels.SaveOverlayToPatternDialog
import com.example.ui.panels.ShapeConfirmOverlay
import com.example.ui.panels.StudioMenuDialog
import com.example.ui.panels.StudioToastOverlay
import com.example.ui.panels.VectorizeDialog
import com.example.ui.panels.VectorizeSourcePickerDialog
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

    var openBottomCategory by remember { mutableStateOf<BottomToolCategory?>(null) }
    var colorRailExpanded by remember { mutableStateOf(false) }
    var showConversion by remember { mutableStateOf(false) }
    var showSaveHub by remember { mutableStateOf(false) }
    var pendingSaveSdi by remember { mutableStateOf(false) }
    var pendingExportPattern by remember { mutableStateOf<Triple<StitchPattern, Int, Int>?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.ensurePatternRepositoryLoaded(context)
        viewModel.checkUpdatesOnStartupIfNeeded()
    }

    // Foco de teclado físico: Space confirma el relleno en dos toques pendiente
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
    LaunchedEffect(state.pendingFill) {
        if (state.pendingFill != null) focusRequester.requestFocus()
    }

    // Automatically collapse open sub-tool tray when user selects an object or area on canvas
    // so the contextual quick bars appear cleanly without overlap.
    LaunchedEffect(state.selectedId, state.areaSelection != null) {
        if ((state.selectedId != null || state.areaSelection != null) && openBottomCategory != BottomToolCategory.LAYERS) {
            openBottomCategory = null
        }
    }

    // Zero-permission SAF launchers
    val openBmpLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.loadImageFromUri(context.contentResolver, uri)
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
            viewModel.showToast("Carpeta base SDI/DIS guardada")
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
    val saveBmpAction: () -> Unit = {
        saveBmpLauncher.launch(viewModel.suggestedExportFileName())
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

    // System Back closes open modals, trays, expanded rail, or selection cleanly before exiting
    val hasOpenOverlay = state.pendingFill != null ||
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
        state.showAppearanceDialog ||
        state.showStudioMenu ||
        state.vectorizeUi != null ||
        state.showVectorizeSourcePicker ||
        state.updateUi != null ||
        state.showLanguageDialog ||
        state.showNewDialog ||
        (state.showHomeScreen && state.hasEnteredStudio) ||
        state.aligningOverlay != null ||
        openBottomCategory != null ||
        colorRailExpanded ||
        state.areaSelection != null ||
        state.pendingConfirmObjectId != null ||
        state.selectedId != null

    BackHandler(enabled = hasOpenOverlay) {
        when {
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
            state.cropBounds != null -> viewModel.dismissCropDialog()
            state.showAppearanceDialog -> viewModel.setShowAppearanceDialog(false)
            state.showStudioMenu -> viewModel.setShowStudioMenu(false)
            state.vectorizeUi != null -> viewModel.dismissVectorizeDialog()
            state.showVectorizeSourcePicker -> viewModel.setShowVectorizeSourcePicker(false)
            state.updateUi != null -> viewModel.dismissUpdateDialog()
            state.showLanguageDialog -> viewModel.setShowLanguageDialog(false)
            state.showNewDialog -> viewModel.setShowNewDialog(false)
            state.showHomeScreen && state.hasEnteredStudio -> viewModel.setShowHomeScreen(false)
            state.aligningOverlay != null -> viewModel.finishAlignOverlay(bakeToBase = false)
            openBottomCategory != null -> openBottomCategory = null
            colorRailExpanded -> colorRailExpanded = false
            state.areaSelection != null -> viewModel.clearAreaSelection()
            state.pendingConfirmObjectId != null -> viewModel.confirmPendingObject()
            state.selectedId != null -> viewModel.selectObjectById(null)
        }
    }

    // Keep FixedRightColorRail comfortably clear of whichever bottom bar is visible on phone
    val rightRailBottomInset = when {
        state.aligningOverlay != null -> 224
        openBottomCategory != null -> 196
        state.areaSelection != null -> 186
        state.selectedObject != null -> 148
        else -> 80
    }

    val localizedContext = remember(state.effectiveLanguage, context) {
        LanguagePreferences.createLocalizedContext(context, state.effectiveLanguage)
    }
    val layoutDir = if (state.effectiveLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    // NUNCA reemplazar LocalContext con createConfigurationContext(): Dialog/AlertDialog/Popup
    // necesitan el Context de la Activity (con su Window token) o lanzan BadTokenException.
    // LocalResources actualiza stringResource(R.string.*) en vivo manteniendo la Activity intacta.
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
                onConvertClick = { showConversion = true },
                onSaveBmpClick = saveBmpAction,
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

                // 2. Classic Photon-styled Top Bar + compact top-left telemetry HUD
                PicsArtTopBar(
                    state = state,
                    viewModel = viewModel,
                    onOpenBmpClick = openBmpAction,
                    onImportOverlayClick = importOverlayAction,
                    onConvertClick = {
                        openBottomCategory = null
                        showSaveHub = true
                    },
                    onSaveBmpClick = saveBmpAction,
                    onGalleryClick = { viewModel.setShowGallery(true) },
                )

                // 3. Fixed Right Color Rail (ancho fijo 44dp, 1-tap primary, 2x/right-click/hold options)
                FixedRightColorRail(
                    state = state,
                    viewModel = viewModel,
                    expanded = colorRailExpanded,
                    onExpandedChange = { colorRailExpanded = it },
                    bottomInsetDp = rightRailBottomInset,
                )

                // 3B. Draggable & Edge-Dockable Floating Quick-Tools Button / Nav Bar
                FloatingToolDock(
                    state = state,
                    viewModel = viewModel,
                )

                // 4. Bottom Tool Dock + Pop-Up Sub-Tools Trays + Inline Selection Quick Bar
                PicsArtBottomDock(
                    state = state,
                    viewModel = viewModel,
                    openCategory = openBottomCategory,
                    onSelectCategory = { cat ->
                        openBottomCategory = cat
                        if (cat != null) colorRailExpanded = false
                    },
                    onOpenBmpClick = openBmpAction,
                    onImportOverlayClick = importOverlayAction,
                )

                // 5. Precision Pixel-by-Pixel Alignment Panel (replaces bottom dock while aligning)
                OverlayAlignmentPanel(state = state, viewModel = viewModel)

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

        // 7B. Pantalla inicial estilo PicsArt (Biblioteca GitHub SDI/DIS/PAT + botón central "+")
        if (state.showHomeScreen) {
            HomeTemplatesScreen(
                state = state,
                viewModel = viewModel,
                isTablet = isTabletWorkspace,
                onOpenBmpClick = openBmpAction,
                onGalleryClick = { viewModel.setShowGallery(true) },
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
        AppearanceDialog(state = state, viewModel = viewModel)
        StudioMenuDialog(
            state = state,
            viewModel = viewModel,
            onOpenBmpClick = openBmpAction,
            onImportOverlayClick = importOverlayAction,
            onSaveHubClick = { showSaveHub = true },
            onGalleryClick = { viewModel.setShowGallery(true) },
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
        )
    }
    }
}
