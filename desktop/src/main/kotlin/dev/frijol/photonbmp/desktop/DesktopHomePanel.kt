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
import javax.swing.SwingConstants
import javax.swing.SwingWorker

private enum class DesktopGalleryFilter { ALL, BMP_ONLY, IMAGES_ONLY }

/**
 * Pantalla inicial de galería local para Windows:
 * Escanea las carpetas del usuario (Imágenes, Descargas, Documentos, Escritorio o una carpeta elegida)
 * con filtros rápidos (**Todos**, **Solo BMP**, **PNG / JPG**) y abre cualquier archivo directo en el estudio.
 */
class DesktopHomePanel(
    private val onOpenLocalFileObject: (File) -> Unit = {},
    private val onNewCanvas: () -> Unit,
    private val onOpenLocalFile: () -> Unit,
    private val onBackToStudio: () -> Unit,
    private val onShowAndroidQr: () -> Unit = {},
    private val onBatchCompress: () -> Unit = {},
    private val onEdgeCleanupClick: () -> Unit = {},
) : JPanel(BorderLayout()) {

    private var allFiles: List<File> = emptyList()
    private var filter: DesktopGalleryFilter = DesktopGalleryFilter.ALL
    private var customFolder: File? = null
    private var hasStudioOpen = false

    private val gridContainer = JPanel(GridLayout(0, 4, 14, 14)).apply {
        background = Color(18, 24, 34)
        border = BorderFactory.createEmptyBorder(16, 16, 16, 16)
    }
    private val statusLabel = JLabel("Escaneando tus archivos locales…")
    private val backBtn = FlatButton("Volver al lienzo", bg = Color(2, 132, 199), borderColor = Color(56, 189, 248)).apply {
        isVisible = false
        addActionListener { onBackToStudio() }
    }
    private val filterBar = JPanel(FlowLayout(FlowLayout.LEFT, 8, 6)).apply { background = Color(26, 34, 48) }

    init {
        background = Color(18, 24, 34)

        val header = JPanel(BorderLayout()).apply {
            background = Color(26, 34, 48)
            border = BorderFactory.createMatteBorder(0, 0, 1, 0, Color(52, 66, 90))
        }
        val titleRow = JPanel(BorderLayout()).apply {
            background = Color(26, 34, 48)
            border = BorderFactory.createEmptyBorder(10, 16, 6, 16)
        }
        val brand = JPanel(FlowLayout(FlowLayout.LEFT, 10, 0)).apply { isOpaque = false }
        loadLogoIcon(34)?.let { brand.add(JLabel(it)) }
        val titleStack = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS); isOpaque = false
            add(JLabel("Photon BMP · Windows Studio").apply {
                foreground = Color.WHITE; font = Font("Segoe UI", Font.BOLD, 17)
            })
            add(JLabel("Estudio de diseño 8-bit exacto y trazado vectorial (Galería local)").apply {
                foreground = Color(148, 163, 184); font = Font("Segoe UI", Font.PLAIN, 12)
            })
        }
        brand.add(titleStack)

        val rightActions = JPanel(FlowLayout(FlowLayout.RIGHT, 8, 0)).apply { isOpaque = false }
        val folderBtn = FlatButton("Elegir carpeta…", bg = Color(44, 56, 76)).apply {
            addActionListener { chooseFolder() }
        }
        val refineBtn = FlatButton("Refinar Bordes", bg = Color(2, 132, 199), borderColor = Color(56, 189, 248)).apply {
            addActionListener { onEdgeCleanupClick() }
        }
        val batchBtn = FlatButton("Comprimir Lote (RLE8)", bg = Color(15, 118, 110), borderColor = Color(45, 212, 191)).apply {
            addActionListener { onBatchCompress() }
        }
        val qrBtn = FlatButton("App Android (QR)", bg = Color(5, 150, 105), borderColor = Color(52, 211, 153)).apply {
            addActionListener { onShowAndroidQr() }
        }
        val refreshBtn = FlatButton("Actualizar", bg = Color(44, 56, 76)).apply {
            addActionListener { scanLocalFiles() }
        }
        rightActions.add(folderBtn); rightActions.add(refineBtn); rightActions.add(batchBtn)
        rightActions.add(qrBtn); rightActions.add(backBtn); rightActions.add(refreshBtn)
        titleRow.add(brand, BorderLayout.WEST)
        titleRow.add(rightActions, BorderLayout.EAST)

        header.add(titleRow, BorderLayout.NORTH)
        header.add(filterBar, BorderLayout.SOUTH)
        add(header, BorderLayout.NORTH)

        val gridWrap = JPanel(BorderLayout()).apply {
            background = Color(18, 24, 34)
            add(gridContainer, BorderLayout.NORTH)
        }
        val scroll = JScrollPane(gridWrap).apply {
            border = null; viewport.background = Color(18, 24, 34)
            verticalScrollBar.unitIncrement = 18
        }
        add(scroll, BorderLayout.CENTER)

        val bottom = JPanel(BorderLayout()).apply {
            background = Color(26, 34, 48)
            border = BorderFactory.createMatteBorder(1, 0, 0, 0, Color(52, 66, 90))
        }
        statusLabel.foreground = Color(148, 163, 184)
        statusLabel.border = BorderFactory.createEmptyBorder(0, 16, 0, 0)
        val centerBtns = JPanel(FlowLayout(FlowLayout.CENTER, 14, 10)).apply { isOpaque = false }
        val openLocalBtn = FlatButton("Abrir BMP / Imagen", bg = Color(44, 56, 76)).apply {
            font = Font("Segoe UI", Font.BOLD, 13); preferredSize = Dimension(190, 40)
            addActionListener { onOpenLocalFile() }
        }
        val plusBtn = FlatButton("+  Nuevo lienzo limpio", bg = Color(2, 132, 199), borderColor = Color(56, 189, 248), cornerRadius = 18).apply {
            font = Font("Segoe UI", Font.BOLD, 14); preferredSize = Dimension(220, 42)
            addActionListener { onNewCanvas() }
        }
        centerBtns.add(openLocalBtn); centerBtns.add(plusBtn)
        bottom.add(statusLabel, BorderLayout.WEST)
        bottom.add(centerBtns, BorderLayout.CENTER)
        add(bottom, BorderLayout.SOUTH)

        rebuildFilterTabs()
        scanLocalFiles()

        addComponentListener(object : java.awt.event.ComponentAdapter() {
            override fun componentResized(e: java.awt.event.ComponentEvent?) {
                val targetCols = if (height > width || width < 640) 2 else 4
                val current = gridContainer.layout as? GridLayout
                if (current != null && current.columns != targetCols && allFiles.isNotEmpty()) {
                    gridContainer.layout = GridLayout(0, targetCols, 14, 14)
                    gridContainer.revalidate()
                    gridContainer.repaint()
                }
            }
        })
    }

    fun setStudioOpen(open: Boolean) {
        hasStudioOpen = open
        backBtn.isVisible = open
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
        statusLabel.text = "Buscando imágenes y archivos .bmp en tu equipo…"
        val roots = customFolder?.let { listOf(it) } ?: run {
            val home = File(System.getProperty("user.home"))
            listOf("Pictures", "Downloads", "Documents", "Desktop")
                .map { File(home, it) }
                .filter { it.isDirectory }
        }
        object : SwingWorker<List<File>, Unit>() {
            override fun doInBackground(): List<File> {
                val allowed = setOf("bmp", "png", "jpg", "jpeg", "webp")
                val found = ArrayList<File>()
                fun walk(dir: File, depth: Int) {
                    if (depth > 2 || found.size >= 200) return
                    val list = dir.listFiles() ?: return
                    for (f in list) {
                        if (found.size >= 200) break
                        if (f.isFile) {
                            val ext = f.extension.lowercase()
                            if (ext in allowed) found.add(f)
                        } else if (f.isDirectory && !f.name.startsWith(".")) {
                            walk(f, depth + 1)
                        }
                    }
                }
                for (r in roots) walk(r, 0)
                return found.sortedByDescending { it.lastModified() }
            }

            override fun done() {
                allFiles = runCatching { get() }.getOrDefault(emptyList())
                val where = customFolder?.name ?: "Imágenes / Descargas / Documentos / Escritorio"
                statusLabel.text = "${allFiles.size} archivos encontrados en $where"
                rebuildFilterTabs()
                rebuildGrid()
            }
        }.execute()
    }

    private fun rebuildFilterTabs() {
        filterBar.removeAll()
        fun addTab(label: String, target: DesktopGalleryFilter, accent: Color) {
            val active = filter == target
            val btn = FlatButton(
                text = label,
                bg = if (active) accent else Color(40, 50, 68),
                fg = if (active) Color(12, 18, 28) else Color.WHITE,
                borderColor = if (active) accent else Color(66, 84, 114),
                cornerRadius = 14,
            ).apply {
                font = Font("Segoe UI", if (active) Font.BOLD else Font.PLAIN, 12)
                addActionListener { filter = target; rebuildFilterTabs(); rebuildGrid() }
            }
            filterBar.add(btn)
        }
        val bmpCount = allFiles.count { it.extension.equals("bmp", ignoreCase = true) }
        val imgCount = allFiles.size - bmpCount
        addTab("Todos (${allFiles.size})", DesktopGalleryFilter.ALL, Color(56, 189, 248))
        addTab("Solo BMP ($bmpCount)", DesktopGalleryFilter.BMP_ONLY, Color(52, 211, 153))
        addTab("PNG / JPG ($imgCount)", DesktopGalleryFilter.IMAGES_ONLY, Color(251, 191, 36))
        filterBar.revalidate(); filterBar.repaint()
    }

    private fun rebuildGrid() {
        gridContainer.removeAll()
        val shown = when (filter) {
            DesktopGalleryFilter.ALL -> allFiles
            DesktopGalleryFilter.BMP_ONLY -> allFiles.filter { it.extension.equals("bmp", ignoreCase = true) }
            DesktopGalleryFilter.IMAGES_ONLY -> allFiles.filter { !it.extension.equals("bmp", ignoreCase = true) }
        }
        if (shown.isEmpty()) {
            gridContainer.layout = FlowLayout(FlowLayout.CENTER)
            gridContainer.add(JLabel("No se encontraron archivos con este filtro. Usa «Elegir carpeta…» o «+ Nuevo lienzo».").apply {
                foreground = Color(148, 163, 184); font = Font("Segoe UI", Font.PLAIN, 14)
            })
        } else {
            val targetCols = if (height > width || width < 640) 2 else 4
            gridContainer.layout = GridLayout(0, targetCols, 14, 14)
            for (file in shown.take(80)) gridContainer.add(buildCard(file))
        }
        gridContainer.revalidate(); gridContainer.repaint()
    }

    private fun buildCard(file: File): JPanel {
        val ext = file.extension.uppercase()
        val isBmp = ext == "BMP"
        val badgeColor = if (isBmp) Color(52, 211, 153) else Color(251, 191, 36)

        val card = JPanel(BorderLayout(0, 0)).apply {
            background = Color(30, 39, 54)
            border = BorderFactory.createLineBorder(Color(58, 72, 98), 1)
            preferredSize = Dimension(220, 260)
            cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        }
        val imgLabel = JLabel("Cargando…", SwingConstants.CENTER).apply {
            foreground = Color(148, 163, 184)
            preferredSize = Dimension(220, 190)
            background = Color(15, 20, 28); isOpaque = true
        }
        object : SwingWorker<BufferedImage?, Unit>() {
            override fun doInBackground(): BufferedImage? = runCatching {
                val bytes = file.readBytes()
                if (isBmp) {
                    val dec = DesktopBmpCodec.decodeImageBytes(bytes)
                    if (dec != null) DesktopBmpCodec.indicesToBufferedImage(dec.indices, dec.width, dec.height, dec.palette)
                    else ImageIO.read(file)
                } else {
                    ImageIO.read(file)
                }
            }.getOrNull()

            override fun done() {
                val b = runCatching { get() }.getOrNull()
                if (b != null) {
                    val s = minOf(210.0 / maxOf(1, b.width), 185.0 / maxOf(1, b.height))
                    val scaled = b.getScaledInstance(maxOf(1, (b.width * s).toInt()), maxOf(1, (b.height * s).toInt()), Image.SCALE_SMOOTH)
                    imgLabel.text = ""; imgLabel.icon = ImageIcon(scaled)
                } else {
                    imgLabel.text = ext
                }
            }
        }.execute()

        val topOverlay = JPanel(BorderLayout()).apply {
            background = Color(22, 29, 41)
            border = BorderFactory.createEmptyBorder(4, 8, 4, 8)
            add(JLabel(ext).apply { foreground = badgeColor; font = Font("Segoe UI", Font.BOLD, 11) }, BorderLayout.WEST)
            add(JLabel(DesktopGitHubLibrary.formatSize(file.length())).apply { foreground = Color(148, 163, 184); font = Font("Segoe UI", Font.PLAIN, 10) }, BorderLayout.EAST)
        }
        val footer = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            background = Color(30, 39, 54)
            border = BorderFactory.createEmptyBorder(6, 8, 8, 8)
            add(JLabel(file.name).apply { foreground = Color.WHITE; font = Font("Segoe UI", Font.BOLD, 12) })
            add(Box.createVerticalStrut(2))
            add(JLabel(file.parentFile?.name.orEmpty()).apply { foreground = Color(148, 163, 184); font = Font("Segoe UI", Font.PLAIN, 10) })
        }

        val clickListener = object : java.awt.event.MouseAdapter() {
            override fun mouseClicked(e: java.awt.event.MouseEvent) { onOpenLocalFileObject(file) }
        }
        imgLabel.addMouseListener(clickListener)
        footer.addMouseListener(clickListener)

        card.add(topOverlay, BorderLayout.NORTH)
        card.add(imgLabel, BorderLayout.CENTER)
        card.add(footer, BorderLayout.SOUTH)
        return card
    }

    private fun loadLogoIcon(size: Int): ImageIcon? = runCatching {
        val stream = javaClass.getResourceAsStream("/ic_photon_logo.jpg") ?: return null
        val img = ImageIO.read(stream) ?: return null
        ImageIcon(img.getScaledInstance(size, size, Image.SCALE_SMOOTH))
    }.getOrNull()
}
