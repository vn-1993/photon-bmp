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
import javax.imageio.ImageIO
import javax.swing.BorderFactory
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.ImageIcon
import javax.swing.JButton
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.SwingConstants
import javax.swing.SwingWorker

/**
 * Pantalla inicial estilo PicsArt para Windows:
 * Lista en vivo las carpetas `SDI`, `DIS` y `PAT` de `vn-1993/photon-bmp`, emparejando
 * automáticamente cada `.bmp` con su foto portada (`.jpg`/`.png`/`.webp`), con botón
 * para espiar el `.bmp` y barra inferior con el botón central `+` (Nuevo lienzo / Abrir).
 */
class DesktopHomePanel(
    private val onOpenTemplate: (DesktopTemplateItem) -> Unit,
    private val onNewCanvas: () -> Unit,
    private val onOpenLocalFile: () -> Unit,
    private val onBackToStudio: () -> Unit,
    private val onShowAndroidQr: () -> Unit = {},
    private val onBatchCompress: () -> Unit = {},
    private val onPerfectionClick: () -> Unit = {},
) : JPanel(BorderLayout()) {

    private var allItems: List<DesktopTemplateItem> = emptyList()
    private var selectedCat: DesktopLibCategory? = null
    private var hasStudioOpen = false

    private val gridContainer = JPanel(GridLayout(0, 4, 14, 14)).apply {
        background = Color(18, 24, 34)
        border = BorderFactory.createEmptyBorder(16, 16, 16, 16)
    }
    private val statusLabel = JLabel("Cargando plantillas desde GitHub (SDI / DIS / PAT)…")
    private val backBtn = FlatButton("Volver al lienzo", bg = Color(2, 132, 199), borderColor = Color(56, 189, 248)).apply {
        isVisible = false
        addActionListener { onBackToStudio() }
    }
    private val catBar = JPanel(FlowLayout(FlowLayout.LEFT, 8, 6)).apply { background = Color(26, 34, 48) }

    init {
        background = Color(18, 24, 34)

        // Encabezado superior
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
            add(JLabel("Estudio de diseño 8-bit exacto y trazado vectorial (sin anti-aliasing)").apply {
                foreground = Color(148, 163, 184); font = Font("Segoe UI", Font.PLAIN, 12)
            })
        }
        brand.add(titleStack)

        val rightActions = JPanel(FlowLayout(FlowLayout.RIGHT, 8, 0)).apply { isOpaque = false }
        val perfBtn = FlatButton("Perfección", bg = Color(147, 51, 234), borderColor = Color(216, 180, 254)).apply {
            toolTipText = "Limpieza automática + separador de capas por color"
            addActionListener { onPerfectionClick() }
        }
        val batchBtn = FlatButton("Comprimir Lote (RLE8)", bg = Color(15, 118, 110), borderColor = Color(45, 212, 191)).apply {
            toolTipText = "Comprime todos los .bmp de una carpeta sin pérdida"
            addActionListener { onBatchCompress() }
        }
        val qrBtn = FlatButton("App Android (QR)", bg = Color(5, 150, 105), borderColor = Color(52, 211, 153)).apply {
            toolTipText = "Escanea el código QR para descargar el .apk en tu celular"
            addActionListener { onShowAndroidQr() }
        }
        val refreshBtn = FlatButton("Actualizar", bg = Color(44, 56, 76)).apply {
            addActionListener { loadLibrary(forceRefresh = true) }
        }
        rightActions.add(perfBtn); rightActions.add(batchBtn); rightActions.add(qrBtn); rightActions.add(backBtn); rightActions.add(refreshBtn)
        titleRow.add(brand, BorderLayout.WEST)
        titleRow.add(rightActions, BorderLayout.EAST)

        header.add(titleRow, BorderLayout.NORTH)
        header.add(catBar, BorderLayout.SOUTH)
        add(header, BorderLayout.NORTH)

        // Centro con scroll
        val gridWrap = JPanel(BorderLayout()).apply {
            background = Color(18, 24, 34)
            add(gridContainer, BorderLayout.NORTH)
        }
        val scroll = JScrollPane(gridWrap).apply {
            border = null; viewport.background = Color(18, 24, 34)
            verticalScrollBar.unitIncrement = 18
        }
        add(scroll, BorderLayout.CENTER)

        // Barra inferior estilo PicsArt con botón central "+"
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

        rebuildCategoryTabs()
        loadLibrary(forceRefresh = false)
    }

    fun setStudioOpen(open: Boolean) {
        hasStudioOpen = open
        backBtn.isVisible = open
    }

    fun loadLibrary(forceRefresh: Boolean) {
        statusLabel.text = "Cargando plantillas desde GitHub…"
        object : SwingWorker<Pair<List<DesktopTemplateItem>, String?>, Unit>() {
            override fun doInBackground() = DesktopGitHubLibrary.fetchAll(forceRefresh)
            override fun done() {
                val (items, err) = runCatching { get() }.getOrNull() ?: (emptyList<DesktopTemplateItem>() to "Error de red")
                allItems = items
                statusLabel.text = when {
                    err != null && items.isEmpty() -> "Sin conexión: $err · Usa '+' o 'Abrir BMP'"
                    else -> "${items.size} plantillas disponibles · Arrastra cualquier .bmp aquí para abrirlo"
                }
                rebuildCategoryTabs()
                rebuildGrid()
            }
        }.execute()
    }

    private fun rebuildCategoryTabs() {
        catBar.removeAll()
        fun addTab(label: String, cat: DesktopLibCategory?, accent: Color) {
            val active = selectedCat == cat
            val btn = FlatButton(
                text = label,
                bg = if (active) accent else Color(40, 50, 68),
                fg = if (active) Color(12, 18, 28) else Color.WHITE,
                borderColor = if (active) accent else Color(66, 84, 114),
                cornerRadius = 14,
            ).apply {
                font = Font("Segoe UI", if (active) Font.BOLD else Font.PLAIN, 12)
                addActionListener { selectedCat = cat; rebuildCategoryTabs(); rebuildGrid() }
            }
            catBar.add(btn)
        }
        addTab("Todos (${allItems.size})", null, Color(56, 189, 248))
        addTab("Plantillas (${allItems.count { it.category == DesktopLibCategory.SDI }})", DesktopLibCategory.SDI, Color(56, 189, 248))
        addTab("Diseños (${allItems.count { it.category == DesktopLibCategory.DIS }})", DesktopLibCategory.DIS, Color(251, 191, 36))
        addTab("Patrones (${allItems.count { it.category == DesktopLibCategory.PAT }})", DesktopLibCategory.PAT, Color(52, 211, 153))
        catBar.revalidate(); catBar.repaint()
    }

    private fun rebuildGrid() {
        gridContainer.removeAll()
        val shown = if (selectedCat == null) allItems else allItems.filter { it.category == selectedCat }
        if (shown.isEmpty()) {
            gridContainer.layout = FlowLayout(FlowLayout.CENTER)
            gridContainer.add(JLabel("No hay archivos .bmp en esta carpeta todavía. Usa '+' abajo para empezar.").apply {
                foreground = Color(148, 163, 184); font = Font("Segoe UI", Font.PLAIN, 14)
            })
        } else {
            gridContainer.layout = GridLayout(0, 4, 14, 14)
            for (item in shown) gridContainer.add(buildCard(item))
        }
        gridContainer.revalidate(); gridContainer.repaint()
    }

    private fun buildCard(item: DesktopTemplateItem): JPanel {
        var peekBmp = false
        val card = JPanel(BorderLayout(0, 0)).apply {
            background = Color(30, 39, 54)
            border = BorderFactory.createLineBorder(Color(58, 72, 98), 1)
            preferredSize = Dimension(220, 280)
            cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        }
        val imgLabel = JLabel("Cargando…", SwingConstants.CENTER).apply {
            foreground = Color(148, 163, 184)
            preferredSize = Dimension(220, 210)
            background = Color(15, 20, 28); isOpaque = true
        }
        fun fetchThumb() {
            imgLabel.icon = null; imgLabel.text = "Cargando…"
            val showBmp = peekBmp
            object : SwingWorker<BufferedImage?, Unit>() {
                override fun doInBackground() = DesktopGitHubLibrary.loadThumbnail(item, showBmp, 240)
                override fun done() {
                    val b = runCatching { get() }.getOrNull()
                    if (b != null) {
                        val s = minOf(210.0 / maxOf(1, b.width), 200.0 / maxOf(1, b.height))
                        val scaled = b.getScaledInstance(maxOf(1, (b.width * s).toInt()), maxOf(1, (b.height * s).toInt()), Image.SCALE_SMOOTH)
                        imgLabel.text = ""; imgLabel.icon = ImageIcon(scaled)
                    } else imgLabel.text = item.bmpFileName
                }
            }.execute()
        }
        fetchThumb()

        val topOverlay = JPanel(BorderLayout()).apply {
            background = Color(22, 29, 41)
            border = BorderFactory.createEmptyBorder(4, 8, 4, 8)
        }
        val catColor = when (item.category) {
            DesktopLibCategory.SDI -> Color(56, 189, 248)
            DesktopLibCategory.DIS -> Color(251, 191, 36)
            DesktopLibCategory.PAT -> Color(52, 211, 153)
        }
        val catLabel = when (item.category) {
            DesktopLibCategory.SDI -> "Plantilla"
            DesktopLibCategory.DIS -> "Diseño"
            DesktopLibCategory.PAT -> "Patrón"
        }
        topOverlay.add(JLabel(catLabel).apply { foreground = catColor; font = Font("Segoe UI", Font.BOLD, 11) }, BorderLayout.WEST)
        if (item.hasCompanionPhoto) {
            val toggleBtn = FlatButton("Ver BMP", bg = Color(44, 56, 76), cornerRadius = 6).apply {
                font = Font("Segoe UI", Font.BOLD, 10)
                margin = java.awt.Insets(2, 7, 2, 7)
                addActionListener {
                    peekBmp = !peekBmp
                    text = if (peekBmp) "Ver Foto" else "Ver BMP"
                    fillColor = if (peekBmp) Color(2, 132, 199) else Color(44, 56, 76)
                    fetchThumb()
                }
            }
            topOverlay.add(toggleBtn, BorderLayout.EAST)
        } else {
            topOverlay.add(JLabel("BMP").apply { foreground = Color(148, 163, 184); font = Font("Segoe UI", Font.BOLD, 10) }, BorderLayout.EAST)
        }

        val footer = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            background = Color(30, 39, 54)
            border = BorderFactory.createEmptyBorder(6, 8, 8, 8)
            add(JLabel(item.displayTitle).apply { foreground = Color.WHITE; font = Font("Segoe UI", Font.BOLD, 12) })
            add(Box.createVerticalStrut(2))
            add(JLabel("${item.bmpFileName} · ${DesktopGitHubLibrary.formatSize(item.bmpSizeBytes)}").apply {
                foreground = Color(148, 163, 184); font = Font("Segoe UI", Font.PLAIN, 10)
            })
        }

        val clickListener = object : java.awt.event.MouseAdapter() {
            override fun mouseClicked(e: java.awt.event.MouseEvent) { onOpenTemplate(item) }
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
