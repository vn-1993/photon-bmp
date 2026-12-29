package dev.frijol.photonbmp.desktop

import java.awt.BorderLayout
import java.awt.Color
import java.awt.Cursor
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Font
import java.awt.GridLayout
import java.awt.Image
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import javax.swing.BorderFactory
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.ImageIcon
import javax.swing.JFileChooser
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.JTextField
import javax.swing.SwingConstants
import javax.swing.SwingWorker
import javax.swing.event.DocumentEvent
import javax.swing.event.DocumentListener

private enum class DesktopGalleryFilter { ALL, RECENT, BMP_ONLY, IMAGES_ONLY }

/**
 * Pantalla inicial moderna para Windows:
 * - Buscador instantáneo + pestañas Todos / Recientes / Solo BMP / PNG-JPG.
 * - Barra de lanzadores rápidos con iconos vectoriales (Nuevo, Abrir, Convertir a BMP, PowerTRACE, Perfección, Refinar Bordes, Lote RLE8, QR, Tema, Idioma).
 * - Adaptable dinámicamente al tema e idioma activos.
 */
class DesktopHomePanel(
    private val onOpenLocalFileObject: (File) -> Unit = {},
    private val onNewCanvas: () -> Unit,
    private val onOpenLocalFile: () -> Unit,
    private val onBackToStudio: () -> Unit,
    private val onShowAndroidQr: () -> Unit = {},
    private val onBatchCompress: () -> Unit = {},
    private val onEdgeCleanupClick: () -> Unit = {},
    private val onConvertClick: () -> Unit = {},
    private val onVectorizeClick: () -> Unit = {},
    private val onPerfectionClick: () -> Unit = {},
    private val onThemeClick: () -> Unit = {},
    private val onLanguageClick: () -> Unit = {},
    private val onCloudStorageClick: () -> Unit = {},
    private val getRecentFiles: () -> List<File> = { emptyList() },
) : JPanel(BorderLayout()) {

    private var allFiles: List<File> = emptyList()
    private var filter: DesktopGalleryFilter = DesktopGalleryFilter.ALL
    private var searchQuery: String = ""
    private var customFolder: File? = null

    private val header = JPanel(BorderLayout())
    private val titleRow = JPanel(BorderLayout())
    private val brandTitle = JLabel("Photon BMP · Windows Studio")
    private val brandSub = JLabel("Estudio CAD 8-bit exacto, trazado vectorial PowerTRACE y patterns")
    private val filterBar = JPanel(BorderLayout(8, 0))
    private val tabsFlow = JPanel(FlowLayout(FlowLayout.LEFT, 6, 5)).apply { isOpaque = false }
    private val searchField = JTextField(18).apply {
        toolTipText = dtr("Buscar…")
        preferredSize = Dimension(180, 28)
    }
    private val launcherBar = JPanel(FlowLayout(FlowLayout.LEFT, 6, 6))
    private val gridContainer = JPanel(GridLayout(0, 4, 14, 14))
    private val gridWrap = JPanel(BorderLayout())
    private val scroll = JScrollPane(gridWrap)
    private val bottom = JPanel(BorderLayout())
    private val statusLabel = JLabel("Escaneando tus archivos locales…")
    private val backBtn = FlatButton(dtr("Volver al lienzo"), bg = Color(2, 132, 199), borderColor = Color(56, 189, 248)).apply {
        isVisible = false
        addActionListener { onBackToStudio() }
    }
    private val rightActions = JPanel(FlowLayout(FlowLayout.RIGHT, 6, 0)).apply { isOpaque = false }

    init {
        val brand = JPanel(FlowLayout(FlowLayout.LEFT, 10, 0)).apply { isOpaque = false }
        loadLogoIcon(36)?.let { brand.add(JLabel(it)) }
        val titleStack = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS); isOpaque = false
            brandTitle.font = Font("Segoe UI", Font.BOLD, 17)
            brandSub.font = Font("Segoe UI", Font.PLAIN, 12)
            add(brandTitle); add(brandSub)
        }
        brand.add(titleStack)
        titleRow.border = BorderFactory.createEmptyBorder(10, 16, 6, 16)
        titleRow.add(brand, BorderLayout.WEST)
        titleRow.add(rightActions, BorderLayout.EAST)

        searchField.document.addDocumentListener(object : DocumentListener {
            override fun insertUpdate(e: DocumentEvent?) = onSearchChanged()
            override fun removeUpdate(e: DocumentEvent?) = onSearchChanged()
            override fun changedUpdate(e: DocumentEvent?) = onSearchChanged()
            private fun onSearchChanged() { searchQuery = searchField.text.trim().lowercase(); rebuildGrid() }
        })

        val searchWrap = JPanel(FlowLayout(FlowLayout.RIGHT, 6, 5)).apply {
            isOpaque = false
            add(JLabel("🔎"))
            add(searchField)
        }
        filterBar.border = BorderFactory.createEmptyBorder(0, 12, 0, 12)
        filterBar.add(tabsFlow, BorderLayout.WEST)
        filterBar.add(searchWrap, BorderLayout.EAST)

        val headerCenter = JPanel(BorderLayout()).apply {
            isOpaque = false
            add(launcherBar, BorderLayout.NORTH)
            add(filterBar, BorderLayout.SOUTH)
        }
        header.add(titleRow, BorderLayout.NORTH)
        header.add(headerCenter, BorderLayout.SOUTH)
        add(header, BorderLayout.NORTH)

        gridContainer.border = BorderFactory.createEmptyBorder(14, 16, 14, 16)
        gridWrap.add(gridContainer, BorderLayout.NORTH)
        scroll.border = null
        scroll.verticalScrollBar.unitIncrement = 18
        add(scroll, BorderLayout.CENTER)

        statusLabel.border = BorderFactory.createEmptyBorder(0, 16, 0, 0)
        val centerBtns = JPanel(FlowLayout(FlowLayout.CENTER, 12, 9)).apply { isOpaque = false }
        centerBtns.add(FlatButton(dtr("Abrir") + " BMP / Imagen", DesktopIcons.action(DesktopActionIcon.OPEN, 15, Color.WHITE), bg = Color(44, 56, 76)).apply {
            font = Font("Segoe UI", Font.BOLD, 13); preferredSize = Dimension(190, 38)
            addActionListener { onOpenLocalFile() }
        })
        centerBtns.add(FlatButton("+  " + dtr("Nuevo lienzo"), DesktopIcons.action(DesktopActionIcon.NEW, 15, Color.WHITE), bg = Color(2, 132, 199), borderColor = Color(56, 189, 248), cornerRadius = 16).apply {
            font = Font("Segoe UI", Font.BOLD, 13); preferredSize = Dimension(210, 40)
            addActionListener { onNewCanvas() }
        })
        bottom.add(statusLabel, BorderLayout.WEST)
        bottom.add(centerBtns, BorderLayout.CENTER)
        add(bottom, BorderLayout.SOUTH)

        applyThemeAndLanguage()
        scanLocalFiles()

        addComponentListener(object : java.awt.event.ComponentAdapter() {
            override fun componentResized(e: java.awt.event.ComponentEvent?) {
                val targetCols = if (height > width || width < 680) 2 else if (width >= 1400) 5 else 4
                val current = gridContainer.layout as? GridLayout
                if (current != null && current.columns != targetCols && (allFiles.isNotEmpty() || getRecentFiles().isNotEmpty())) {
                    gridContainer.layout = GridLayout(0, targetCols, 14, 14)
                    gridContainer.revalidate(); gridContainer.repaint()
                }
            }
        })
    }

    fun setStudioOpen(open: Boolean) {
        backBtn.isVisible = open
    }

    fun applyThemeAndLanguage() {
        val tc = DesktopThemeManager.colors
        background = tc.bg
        header.background = tc.surface
        header.border = BorderFactory.createMatteBorder(0, 0, 1, 0, tc.border)
        titleRow.background = tc.surface
        brandTitle.foreground = tc.textPrimary
        brandSub.foreground = tc.textMuted
        launcherBar.background = tc.bg
        launcherBar.border = BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 1, 0, tc.border),
            BorderFactory.createEmptyBorder(2, 12, 2, 12),
        )
        filterBar.background = tc.surface
        gridContainer.background = tc.bg
        gridWrap.background = tc.bg
        scroll.viewport.background = tc.bg
        bottom.background = tc.surface
        bottom.border = BorderFactory.createMatteBorder(1, 0, 0, 0, tc.border)
        statusLabel.foreground = tc.textMuted
        backBtn.text = dtr("Volver al lienzo")

        rightActions.removeAll()
        rightActions.add(FlatButton(dtr("Elegir carpeta…"), DesktopIcons.action(DesktopActionIcon.OPEN, 14, tc.textPrimary), bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
            addActionListener { chooseFolder() }
        })
        rightActions.add(FlatButton(dtr("Actualizar"), DesktopIcons.action(DesktopActionIcon.UPDATE, 14, tc.textPrimary), bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
            addActionListener { scanLocalFiles() }
        })
        rightActions.add(FlatButton("", DesktopIcons.action(DesktopActionIcon.THEME, 15, tc.accent), bg = tc.surfaceElevated, borderColor = tc.border).apply {
            toolTipText = dtr("Apariencia y Tema"); addActionListener { onThemeClick() }
        })
        rightActions.add(FlatButton(DesktopI18n.effectiveLanguage.flag, bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
            toolTipText = dtr("Idioma"); addActionListener { onLanguageClick() }
        })
        rightActions.add(backBtn)

        launcherBar.removeAll()
        fun chip(label: String, icon: DesktopActionIcon, accent: Color, onClick: () -> Unit) {
            launcherBar.add(FlatButton(label, DesktopIcons.action(icon, 14, Color.WHITE), bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = accent, cornerRadius = 10).apply {
                iconTextGap = 6; font = Font("Segoe UI", Font.BOLD, 11)
                addActionListener { onClick() }
            })
        }
        chip(dtr("Convertir a BMP"), DesktopActionIcon.CONVERT_BMP, tc.accent, onConvertClick)
        chip(dtr("Vectorizar"), DesktopActionIcon.VECTORIZE, Color(167, 139, 250), onVectorizeClick)
        chip(dtr("Perfección"), DesktopActionIcon.PERFECTION, Color(232, 121, 249), onPerfectionClick)
        chip(dtr("Refinar Bordes"), DesktopActionIcon.CLEANUP, Color(56, 189, 248), onEdgeCleanupClick)
        chip("Comprimir RLE8", DesktopActionIcon.SAVE_RLE8, Color(45, 212, 191), onBatchCompress)
        chip("Nube / Drive", DesktopActionIcon.CLOUD, Color(56, 189, 248), onCloudStorageClick)
        chip(dtr("App Android (QR)"), DesktopActionIcon.QR, Color(52, 211, 153), onShowAndroidQr)

        rebuildFilterTabs()
        rebuildGrid()
        revalidate(); repaint()
    }

    private fun chooseFolder() {
        val chooser = JFileChooser(customFolder ?: File(System.getProperty("user.home"))).apply {
            dialogTitle = "Elegir carpeta con imágenes o archivos BMP"
            fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
        }
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            customFolder = chooser.selectedFile
            scanLocalFiles()
        }
    }

    fun scanLocalFiles() {
        statusLabel.text = "Buscando imágenes y archivos .bmp…"
        val roots = customFolder?.let { listOf(it) } ?: run {
            val home = File(System.getProperty("user.home"))
            listOf("Pictures", "Downloads", "Documents", "Desktop").map { File(home, it) }.filter { it.isDirectory }
        }
        object : SwingWorker<List<File>, Unit>() {
            override fun doInBackground(): List<File> {
                val allowed = setOf("bmp", "png", "jpg", "jpeg", "webp")
                val found = ArrayList<File>()
                fun walk(dir: File, depth: Int) {
                    if (depth > 2 || found.size >= 240) return
                    val list = dir.listFiles() ?: return
                    for (f in list) {
                        if (found.size >= 240) break
                        if (f.isFile && f.extension.lowercase() in allowed) found.add(f)
                        else if (f.isDirectory && !f.name.startsWith(".")) walk(f, depth + 1)
                    }
                }
                for (r in roots) walk(r, 0)
                return found.sortedByDescending { it.lastModified() }
            }
            override fun done() {
                allFiles = runCatching { get() }.getOrDefault(emptyList())
                val where = customFolder?.name ?: "Imágenes / Descargas / Documentos / Escritorio"
                statusLabel.text = "${allFiles.size} archivos en $where"
                rebuildFilterTabs()
                rebuildGrid()
            }
        }.execute()
    }

    private fun rebuildFilterTabs() {
        val tc = DesktopThemeManager.colors
        tabsFlow.removeAll()
        fun addTab(label: String, target: DesktopGalleryFilter, accent: Color) {
            val active = filter == target
            tabsFlow.add(FlatButton(label, bg = if (active) accent else tc.surfaceElevated, fg = if (active) Color(12, 18, 28) else tc.textPrimary, borderColor = if (active) accent else tc.border, cornerRadius = 14).apply {
                font = Font("Segoe UI", if (active) Font.BOLD else Font.PLAIN, 12)
                addActionListener { filter = target; rebuildFilterTabs(); rebuildGrid() }
            })
        }
        val recents = getRecentFiles()
        val bmpCount = allFiles.count { it.extension.equals("bmp", ignoreCase = true) }
        val imgCount = allFiles.size - bmpCount
        addTab("${dtr("Todos")} (${allFiles.size})", DesktopGalleryFilter.ALL, Color(56, 189, 248))
        addTab("${dtr("Recientes")} (${recents.size})", DesktopGalleryFilter.RECENT, Color(167, 139, 250))
        addTab("${dtr("Solo BMP")} ($bmpCount)", DesktopGalleryFilter.BMP_ONLY, Color(52, 211, 153))
        addTab("PNG / JPG ($imgCount)", DesktopGalleryFilter.IMAGES_ONLY, Color(251, 191, 36))
        if (customFolder != null) {
            tabsFlow.add(FlatButton("Local", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.accent, cornerRadius = 14).apply {
                font = Font("Segoe UI", Font.BOLD, 11)
                toolTipText = "Volver a carpetas locales predeterminadas"
                addActionListener { customFolder = null; scanLocalFiles() }
            })
        }
        val cloudMounts = DesktopLocalCloudDetector.detect()
        for (mount in cloudMounts.take(4)) {
            val active = customFolder?.absolutePath == mount.rootDir.absolutePath
            tabsFlow.add(FlatButton(mount.providerName, DesktopIcons.action(DesktopActionIcon.CLOUD, 13, if (active) Color(12, 18, 28) else tc.accent), bg = if (active) tc.accent else tc.surfaceElevated, fg = if (active) Color(12, 18, 28) else tc.textPrimary, borderColor = if (active) tc.accent else tc.border, cornerRadius = 14).apply {
                font = Font("Segoe UI", if (active) Font.BOLD else Font.PLAIN, 11)
                toolTipText = mount.rootDir.absolutePath
                addActionListener { customFolder = mount.rootDir; scanLocalFiles() }
            })
        }
        tabsFlow.revalidate(); tabsFlow.repaint()
    }

    private fun rebuildGrid() {
        val tc = DesktopThemeManager.colors
        gridContainer.removeAll()
        val baseList = when (filter) {
            DesktopGalleryFilter.ALL -> allFiles
            DesktopGalleryFilter.RECENT -> getRecentFiles()
            DesktopGalleryFilter.BMP_ONLY -> allFiles.filter { it.extension.equals("bmp", ignoreCase = true) }
            DesktopGalleryFilter.IMAGES_ONLY -> allFiles.filter { !it.extension.equals("bmp", ignoreCase = true) }
        }
        val shown = if (searchQuery.isEmpty()) baseList else baseList.filter { it.name.lowercase().contains(searchQuery) }
        if (shown.isEmpty()) {
            gridContainer.layout = FlowLayout(FlowLayout.CENTER)
            gridContainer.add(JLabel("Sin archivos para mostrar con este filtro.").apply { foreground = tc.textMuted; font = Font("Segoe UI", Font.PLAIN, 14) })
        } else {
            val cols = if (height > width || width < 680) 2 else if (width >= 1400) 5 else 4
            gridContainer.layout = GridLayout(0, cols, 14, 14)
            for (file in shown.take(80)) gridContainer.add(buildCard(file, tc))
        }
        gridContainer.revalidate(); gridContainer.repaint()
    }

    private fun buildCard(file: File, tc: DesktopThemeColors): JPanel {
        val ext = file.extension.uppercase()
        val isBmp = ext == "BMP"
        val badgeColor = if (isBmp) tc.success else tc.warning
        val card = JPanel(BorderLayout()).apply {
            background = tc.surfaceElevated
            border = BorderFactory.createLineBorder(tc.border, 1)
            preferredSize = Dimension(210, 248)
            cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        }
        val imgLabel = JLabel("…", SwingConstants.CENTER).apply {
            foreground = tc.textMuted; preferredSize = Dimension(210, 180)
            background = tc.bg; isOpaque = true
        }
        object : SwingWorker<BufferedImage?, Unit>() {
            override fun doInBackground(): BufferedImage? = runCatching {
                if (isBmp) {
                    val dec = DesktopBmpCodec.decodeImageBytes(file.readBytes())
                    if (dec != null) DesktopBmpCodec.indicesToBufferedImage(dec.indices, dec.width, dec.height, dec.palette) else ImageIO.read(file)
                } else ImageIO.read(file)
            }.getOrNull()
            override fun done() {
                val b = runCatching { get() }.getOrNull()
                if (b != null) {
                    val s = minOf(200.0 / maxOf(1, b.width), 174.0 / maxOf(1, b.height))
                    imgLabel.text = ""; imgLabel.icon = ImageIcon(b.getScaledInstance(maxOf(1, (b.width * s).toInt()), maxOf(1, (b.height * s).toInt()), Image.SCALE_SMOOTH))
                } else imgLabel.text = ext
            }
        }.execute()

        val topOverlay = JPanel(BorderLayout()).apply {
            background = tc.surface
            border = BorderFactory.createEmptyBorder(4, 8, 4, 8)
            add(JLabel(ext).apply { foreground = badgeColor; font = Font("Segoe UI", Font.BOLD, 11) }, BorderLayout.WEST)
            add(JLabel(DesktopGitHubLibrary.formatSize(file.length())).apply { foreground = tc.textMuted; font = Font("Segoe UI", Font.PLAIN, 10) }, BorderLayout.EAST)
        }
        val footer = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS); background = tc.surfaceElevated
            border = BorderFactory.createEmptyBorder(5, 8, 7, 8)
            add(JLabel(file.name).apply { foreground = tc.textPrimary; font = Font("Segoe UI", Font.BOLD, 12) })
            add(Box.createVerticalStrut(2))
            add(JLabel(file.parentFile?.name.orEmpty()).apply { foreground = tc.textMuted; font = Font("Segoe UI", Font.PLAIN, 10) })
        }
        val click = object : java.awt.event.MouseAdapter() {
            override fun mouseClicked(e: java.awt.event.MouseEvent) = onOpenLocalFileObject(file)
        }
        imgLabel.addMouseListener(click); footer.addMouseListener(click)
        card.add(topOverlay, BorderLayout.NORTH); card.add(imgLabel, BorderLayout.CENTER); card.add(footer, BorderLayout.SOUTH)
        return card
    }

    private fun loadLogoIcon(size: Int): ImageIcon? = runCatching {
        val stream = javaClass.getResourceAsStream("/ic_photon_logo.jpg") ?: return null
        ImageIcon(ImageIO.read(stream)?.getScaledInstance(size, size, Image.SCALE_SMOOTH) ?: return null)
    }.getOrNull()
}
