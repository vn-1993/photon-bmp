package dev.frijol.photonbmp.desktop

import java.awt.BorderLayout
import java.awt.Color
import java.awt.Component
import java.awt.Cursor
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Font
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import java.awt.GridLayout
import java.awt.Insets
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.Locale
import javax.swing.BorderFactory
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.DefaultListCellRenderer
import javax.swing.DefaultListModel
import javax.swing.JComboBox
import javax.swing.JDialog
import javax.swing.JFileChooser
import javax.swing.JFrame
import javax.swing.JLabel
import javax.swing.JList
import javax.swing.JOptionPane
import javax.swing.JPanel
import javax.swing.JPasswordField
import javax.swing.JScrollPane
import javax.swing.JTabbedPane
import javax.swing.JTable
import javax.swing.JTextField
import javax.swing.ListSelectionModel
import javax.swing.SwingConstants
import javax.swing.SwingWorker
import javax.swing.table.DefaultTableModel

/**
 * Hub unificado de Nube y Almacenamientos para Windows:
 * 1) Nubes locales sincronizadas (Google Drive, OneDrive, Dropbox, iCloud, Nextcloud, MEGA, pCloud o cualquier carpeta).
 * 2) Nube remota universal sin OAuth (WebDAV: Koofr/Nextcloud/pCloud/NAS + GitHub Repos privados o públicos).
 * 3) Enlace directo de Google Drive / Dropbox / URL.
 */
class DesktopCloudDialog(
    owner: JFrame,
    private val currentFileName: String,
    private val buildCurrentBmpBytes: (compressedRle8: Boolean) -> ByteArray,
    private val onOpenDownloadedBytes: (name: String, bytes: ByteArray) -> Unit,
    private val exportPatternsJson: () -> String,
    private val importPatternsJson: (String) -> Int,
) : JDialog(owner, "Nube y Almacenamientos · Photon BMP", true) {

    private val tc = DesktopThemeManager.colors
    private val statusLabel = JLabel("Listo · Los tokens y contraseñas se guardan solo en esta PC.")

    // Tab 1: Nubes locales
    private val mountsModel = DefaultListModel<DesktopLocalCloudMount>()
    private val mountsList = JList(mountsModel)
    private val localPathLabel = JLabel("—")
    private val localTableModel = object : DefaultTableModel(arrayOf("Nombre", "Tipo", "Tamaño"), 0) {
        override fun isCellEditable(row: Int, column: Int): Boolean = false
    }
    private val localTable = JTable(localTableModel)
    private var localCurrentDir: File? = null
    private var localEntries: List<File> = emptyList()

    // Tab 2: Nube remota (WebDAV / GitHub)
    private var profiles: MutableList<DesktopCloudProfile> = DesktopCloudProfileStore.load().toMutableList()
    private val profileModel = DefaultListModel<DesktopCloudProfile>()
    private val profileList = JList(profileModel)
    private val remotePathLabel = JLabel("/")
    private val remoteTableModel = object : DefaultTableModel(arrayOf("Nombre", "Tipo", "Tamaño"), 0) {
        override fun isCellEditable(row: Int, column: Int): Boolean = false
    }
    private val remoteTable = JTable(remoteTableModel)
    private var remoteCurrentSubPath: String = ""
    private var remoteEntries: List<DesktopCloudEntry> = emptyList()

    // Tab 3: Enlace directo / Google Drive
    private val urlField = JTextField()
    private val urlHint = JLabel(" ")

    private val allowedImageExts = setOf("bmp", "png", "jpg", "jpeg", "webp")

    init {
        setSize(960, 640)
        minimumSize = Dimension(780, 520)
        setLocationRelativeTo(owner)
        contentPane.background = tc.bg
        layout = BorderLayout()

        val header = JPanel(BorderLayout()).apply {
            background = tc.surface
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, tc.border),
                BorderFactory.createEmptyBorder(10, 16, 10, 16),
            )
            val titleStack = JPanel().apply {
                layout = BoxLayout(this, BoxLayout.Y_AXIS)
                isOpaque = false
                add(JLabel("Nube y Almacenamientos").apply {
                    foreground = tc.textPrimary; font = Font("Segoe UI", Font.BOLD, 17)
                })
                add(JLabel("Google Drive, OneDrive, Dropbox, WebDAV (Koofr / Nextcloud / pCloud / NAS) y GitHub privado").apply {
                    foreground = tc.textMuted; font = Font("Segoe UI", Font.PLAIN, 12)
                })
            }
            val titleRow = JPanel(FlowLayout(FlowLayout.LEFT, 10, 0)).apply {
                isOpaque = false
                add(JLabel(DesktopIcons.action(DesktopActionIcon.CLOUD, 26, tc.accent)))
                add(titleStack)
            }
            add(titleRow, BorderLayout.WEST)
        }
        add(header, BorderLayout.NORTH)

        val tabs = JTabbedPane().apply {
            background = tc.surface
            foreground = tc.textPrimary
            font = Font("Segoe UI", Font.BOLD, 12)
            addTab("Nubes en esta PC · Drive / OneDrive / Dropbox", buildLocalCloudTab())
            addTab("Nube Remota · WebDAV / GitHub", buildRemoteCloudTab())
            addTab("Enlace Google Drive / URL", buildDirectUrlTab())
        }
        add(tabs, BorderLayout.CENTER)

        val footer = JPanel(BorderLayout()).apply {
            background = tc.surface
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, tc.border),
                BorderFactory.createEmptyBorder(6, 14, 6, 14),
            )
            statusLabel.foreground = tc.textMuted
            statusLabel.font = Font("Segoe UI", Font.PLAIN, 12)
            add(statusLabel, BorderLayout.CENTER)
            add(FlatButton("Cerrar", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
                addActionListener { dispose() }
            }, BorderLayout.EAST)
        }
        add(footer, BorderLayout.SOUTH)

        reloadLocalMounts()
        reloadProfileList()
    }

    // ── TAB 1: Nubes locales sincronizadas ──────────────────────────────

    private fun buildLocalCloudTab(): JPanel {
        val root = JPanel(BorderLayout(10, 10)).apply {
            background = tc.bg
            border = BorderFactory.createEmptyBorder(12, 12, 12, 12)
        }

        mountsList.selectionMode = ListSelectionModel.SINGLE_SELECTION
        mountsList.background = tc.surface
        mountsList.foreground = tc.textPrimary
        mountsList.cellRenderer = object : DefaultListCellRenderer() {
            override fun getListCellRendererComponent(
                list: JList<*>?, value: Any?, index: Int, isSelected: Boolean, cellHasFocus: Boolean,
            ): Component {
                val c = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus) as JLabel
                val m = value as? DesktopLocalCloudMount
                if (m != null) {
                    text = "${m.displayName}"
                    toolTipText = m.rootDir.absolutePath
                    icon = DesktopIcons.action(DesktopActionIcon.CLOUD, 14, if (isSelected) Color.WHITE else tc.accent)
                }
                border = BorderFactory.createEmptyBorder(6, 8, 6, 8)
                return c
            }
        }
        mountsList.addListSelectionListener { e ->
            if (!e.valueIsAdjusting) {
                mountsList.selectedValue?.let { navigateLocalDir(it.rootDir) }
            }
        }

        val left = JPanel(BorderLayout(6, 6)).apply {
            background = tc.surface
            preferredSize = Dimension(240, 0)
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(tc.border, 1),
                BorderFactory.createEmptyBorder(8, 8, 8, 8),
            )
            add(JLabel("Carpetas detectadas").apply {
                foreground = tc.textPrimary; font = Font("Segoe UI", Font.BOLD, 12)
            }, BorderLayout.NORTH)
            add(JScrollPane(mountsList).apply { border = BorderFactory.createLineBorder(tc.border, 1) }, BorderLayout.CENTER)
            val leftBtns = JPanel(GridLayout(0, 1, 6, 6)).apply {
                isOpaque = false
                add(FlatButton("Elegir otra carpeta…", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
                    addActionListener { pickCustomLocalFolder() }
                })
                add(FlatButton("Detectar de nuevo", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
                    addActionListener { reloadLocalMounts() }
                })
            }
            add(leftBtns, BorderLayout.SOUTH)
        }

        localTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION)
        localTable.rowHeight = 26
        localTable.background = tc.surface
        localTable.foreground = tc.textPrimary
        localTable.gridColor = tc.border
        localTable.addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                if (e.clickCount == 2) openSelectedLocalEntry()
            }
        })

        val topBar = JPanel(BorderLayout(6, 6)).apply {
            isOpaque = false
            val navBtns = JPanel(FlowLayout(FlowLayout.LEFT, 5, 0)).apply {
                isOpaque = false
                add(FlatButton("↑", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
                    toolTipText = "Subir una carpeta"
                    addActionListener {
                        val cur = localCurrentDir ?: return@addActionListener
                        cur.parentFile?.takeIf { it.isDirectory }?.let { navigateLocalDir(it) }
                    }
                })
                add(FlatButton("+ Carpeta", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
                    addActionListener { createLocalFolder() }
                })
                add(FlatButton("Actualizar", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
                    addActionListener { localCurrentDir?.let { navigateLocalDir(it) } }
                })
            }
            localPathLabel.foreground = tc.accent
            localPathLabel.font = Font("Consolas", Font.PLAIN, 11)
            add(navBtns, BorderLayout.WEST)
            add(localPathLabel, BorderLayout.CENTER)
        }

        val actionBar = JPanel(FlowLayout(FlowLayout.LEFT, 6, 4)).apply {
            isOpaque = false
            add(FlatButton("Abrir", bg = Color(2, 132, 199), borderColor = Color(56, 189, 248)).apply {
                addActionListener { openSelectedLocalEntry() }
            })
            add(FlatButton("Guardar aquí (BMP)", bg = Color(5, 150, 105), borderColor = Color(52, 211, 153)).apply {
                addActionListener { saveCurrentBmpLocal(false) }
            })
            add(FlatButton("Guardar aquí (RLE8)", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = Color(45, 212, 191)).apply {
                addActionListener { saveCurrentBmpLocal(true) }
            })
            add(FlatButton("Exportar Patterns", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
                addActionListener { exportPatternsLocal() }
            })
            add(FlatButton("Importar Patterns", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
                addActionListener { importPatternsLocal() }
            })
        }

        val right = JPanel(BorderLayout(6, 6)).apply {
            isOpaque = false
            add(topBar, BorderLayout.NORTH)
            add(JScrollPane(localTable).apply { border = BorderFactory.createLineBorder(tc.border, 1) }, BorderLayout.CENTER)
            add(actionBar, BorderLayout.SOUTH)
        }

        root.add(left, BorderLayout.WEST)
        root.add(right, BorderLayout.CENTER)
        return root
    }

    private fun reloadLocalMounts() {
        mountsModel.clear()
        val mounts = DesktopLocalCloudDetector.detect()
        mounts.forEach { mountsModel.addElement(it) }
        if (mounts.isNotEmpty()) {
            mountsList.selectedIndex = 0
            setStatus("${mounts.size} carpeta(s) de nube detectadas en esta PC.")
        } else {
            localCurrentDir = null
            localEntries = emptyList()
            localTableModel.rowCount = 0
            localPathLabel.text = "No se detectó Drive/OneDrive/Dropbox instalado · usa 'Elegir otra carpeta…' o la pestaña WebDAV/GitHub."
            setStatus("Sin nubes locales detectadas automáticamente. Puedes elegir una carpeta manual o usar WebDAV/GitHub.")
        }
    }

    private fun pickCustomLocalFolder() {
        val ch = JFileChooser(localCurrentDir ?: File(System.getProperty("user.home"))).apply {
            dialogTitle = "Elegir carpeta de nube, unidad de red o NAS"
            fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
        }
        if (ch.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            val dir = ch.selectedFile
            val mount = DesktopLocalCloudMount("Carpeta", dir.name.ifBlank { dir.absolutePath }, dir)
            mountsModel.addElement(mount)
            mountsList.selectedIndex = mountsModel.size - 1
            navigateLocalDir(dir)
        }
    }

    private fun navigateLocalDir(dir: File) {
        if (!dir.isDirectory) return
        localCurrentDir = dir
        localPathLabel.text = dir.absolutePath
        localTableModel.rowCount = 0
        val children = dir.listFiles().orEmpty()
            .filter {
                !it.name.startsWith(".") && (it.isDirectory || it.extension.lowercase(Locale.ROOT) in allowedImageExts || it.extension.equals("json", ignoreCase = true))
            }
            .sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase(Locale.ROOT) })
        localEntries = children
        for (f in children) {
            localTableModel.addRow(
                arrayOf(
                    if (f.isDirectory) "[Carpeta] ${f.name}" else f.name,
                    if (f.isDirectory) "Carpeta" else f.extension.uppercase(Locale.ROOT),
                    if (f.isDirectory) "" else DesktopGitHubLibrary.formatSize(f.length()),
                )
            )
        }
    }

    private fun openSelectedLocalEntry() {
        val row = localTable.selectedRow
        if (row !in localEntries.indices) return
        val file = localEntries[row]
        if (file.isDirectory) {
            navigateLocalDir(file)
            return
        }
        if (file.name.equals("photon_patterns.json", ignoreCase = true) || file.extension.equals("json", ignoreCase = true)) {
            val txt = runCatching { file.readText(StandardCharsets.UTF_8) }.getOrNull() ?: return
            val count = importPatternsJson(txt)
            setStatus("Importados $count pattern(s) desde ${file.name}.")
            JOptionPane.showMessageDialog(this, "Se importaron $count pattern(s) desde ${file.name}.", "Patterns", JOptionPane.INFORMATION_MESSAGE)
            return
        }
        val bytes = runCatching { file.readBytes() }.getOrElse {
            setStatus("No se pudo leer ${file.name}.")
            return
        }
        dispose()
        onOpenDownloadedBytes(file.name, bytes)
    }

    private fun saveCurrentBmpLocal(compressedRle8: Boolean) {
        val dir = localCurrentDir ?: run {
            JOptionPane.showMessageDialog(this, "Elige primero una carpeta.", "Nube local", JOptionPane.WARNING_MESSAGE)
            return
        }
        val defaultName = if (compressedRle8) "${currentFileName}_rle8.bmp" else "$currentFileName.bmp"
        val input = JOptionPane.showInputDialog(this, "Nombre del archivo:", defaultName) ?: return
        var safe = DesktopCloudClient.sanitizeSegment(input)
        if (!safe.endsWith(".bmp", ignoreCase = true)) safe += ".bmp"
        val target = File(dir, safe)
        runCatching {
            val bytes = buildCurrentBmpBytes(compressedRle8)
            target.writeBytes(bytes)
            setStatus("Guardado en ${target.absolutePath} (${DesktopGitHubLibrary.formatSize(bytes.size.toLong())})")
            navigateLocalDir(dir)
        }.onFailure { e ->
            JOptionPane.showMessageDialog(this, "Error al guardar: ${e.localizedMessage}", "Error", JOptionPane.ERROR_MESSAGE)
        }
    }

    private fun createLocalFolder() {
        val dir = localCurrentDir ?: return
        val name = JOptionPane.showInputDialog(this, "Nombre de la nueva carpeta:", "PhotonBMP") ?: return
        val safe = DesktopCloudClient.sanitizeSegment(name)
        val created = File(dir, safe).mkdirs()
        if (created || File(dir, safe).isDirectory) {
            setStatus("Carpeta lista: $safe")
            navigateLocalDir(dir)
        }
    }

    private fun exportPatternsLocal() {
        val dir = localCurrentDir ?: return
        val target = File(dir, "photon_patterns.json")
        runCatching {
            target.writeText(exportPatternsJson(), StandardCharsets.UTF_8)
            setStatus("Patterns exportados a ${target.absolutePath}")
            navigateLocalDir(dir)
        }.onFailure { e ->
            JOptionPane.showMessageDialog(this, "No se pudo exportar Patterns: ${e.localizedMessage}", "Error", JOptionPane.ERROR_MESSAGE)
        }
    }

    private fun importPatternsLocal() {
        val dir = localCurrentDir ?: return
        val selRow = localTable.selectedRow
        val candidate = if (selRow in localEntries.indices && localEntries[selRow].extension.equals("json", ignoreCase = true)) {
            localEntries[selRow]
        } else {
            File(dir, "photon_patterns.json")
        }
        if (!candidate.isFile) {
            JOptionPane.showMessageDialog(this, "No se encontró photon_patterns.json en esta carpeta. Selecciona un archivo .json.", "Patterns", JOptionPane.INFORMATION_MESSAGE)
            return
        }
        val txt = runCatching { candidate.readText(StandardCharsets.UTF_8) }.getOrNull() ?: return
        val count = importPatternsJson(txt)
        setStatus("Importados $count pattern(s) desde ${candidate.name}.")
        JOptionPane.showMessageDialog(this, "Se sincronizaron $count pattern(s) desde ${candidate.name}.", "Patterns", JOptionPane.INFORMATION_MESSAGE)
    }

    // ── TAB 2: Nube Remota (WebDAV / GitHub) ────────────────────────────

    private fun buildRemoteCloudTab(): JPanel {
        val root = JPanel(BorderLayout(10, 10)).apply {
            background = tc.bg
            border = BorderFactory.createEmptyBorder(12, 12, 12, 12)
        }

        profileList.selectionMode = ListSelectionModel.SINGLE_SELECTION
        profileList.background = tc.surface
        profileList.foreground = tc.textPrimary
        profileList.cellRenderer = object : DefaultListCellRenderer() {
            override fun getListCellRendererComponent(
                list: JList<*>?, value: Any?, index: Int, isSelected: Boolean, cellHasFocus: Boolean,
            ): Component {
                val c = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus) as JLabel
                val p = value as? DesktopCloudProfile
                if (p != null) {
                    val tag = if (p.provider == DesktopCloudProvider.GITHUB) "GH" else "DAV"
                    text = "[$tag] ${p.name}"
                    toolTipText = p.url
                }
                border = BorderFactory.createEmptyBorder(6, 8, 6, 8)
                return c
            }
        }
        profileList.addListSelectionListener { e ->
            if (!e.valueIsAdjusting) {
                profileList.selectedValue?.let {
                    remoteCurrentSubPath = ""
                    refreshRemoteList(it)
                }
            }
        }

        val leftBtns = JPanel(GridLayout(2, 2, 5, 5)).apply {
            isOpaque = false
            add(FlatButton("+ Nueva", bg = Color(2, 132, 199), borderColor = Color(56, 189, 248)).apply {
                addActionListener { openProfileEditor(null) }
            })
            add(FlatButton("Editar", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
                addActionListener { profileList.selectedValue?.let { openProfileEditor(it) } }
            })
            add(FlatButton("Probar", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
                addActionListener { profileList.selectedValue?.let { testRemoteProfile(it) } }
            })
            add(FlatButton("Eliminar", bg = tc.surfaceElevated, fg = Color(248, 113, 113), borderColor = tc.border).apply {
                addActionListener { deleteSelectedProfile() }
            })
        }

        val left = JPanel(BorderLayout(6, 6)).apply {
            background = tc.surface
            preferredSize = Dimension(240, 0)
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(tc.border, 1),
                BorderFactory.createEmptyBorder(8, 8, 8, 8),
            )
            add(JLabel("Conexiones guardadas").apply {
                foreground = tc.textPrimary; font = Font("Segoe UI", Font.BOLD, 12)
            }, BorderLayout.NORTH)
            add(JScrollPane(profileList).apply { border = BorderFactory.createLineBorder(tc.border, 1) }, BorderLayout.CENTER)
            add(leftBtns, BorderLayout.SOUTH)
        }

        remoteTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION)
        remoteTable.rowHeight = 26
        remoteTable.background = tc.surface
        remoteTable.foreground = tc.textPrimary
        remoteTable.gridColor = tc.border
        remoteTable.addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                if (e.clickCount == 2) openSelectedRemoteEntry()
            }
        })

        val topBar = JPanel(BorderLayout(6, 6)).apply {
            isOpaque = false
            val navBtns = JPanel(FlowLayout(FlowLayout.LEFT, 5, 0)).apply {
                isOpaque = false
                add(FlatButton("↑", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
                    addActionListener {
                        val p = profileList.selectedValue ?: return@addActionListener
                        remoteCurrentSubPath = if (remoteCurrentSubPath.contains('/')) remoteCurrentSubPath.substringBeforeLast('/') else ""
                        refreshRemoteList(p)
                    }
                })
                add(FlatButton("+ Carpeta", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
                    addActionListener { createRemoteFolder() }
                })
                add(FlatButton("Actualizar", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
                    addActionListener { profileList.selectedValue?.let { refreshRemoteList(it) } }
                })
            }
            remotePathLabel.foreground = tc.accent
            remotePathLabel.font = Font("Consolas", Font.PLAIN, 11)
            add(navBtns, BorderLayout.WEST)
            add(remotePathLabel, BorderLayout.CENTER)
        }

        val actions = JPanel(FlowLayout(FlowLayout.LEFT, 6, 4)).apply {
            isOpaque = false
            add(FlatButton("Abrir", bg = Color(2, 132, 199), borderColor = Color(56, 189, 248)).apply {
                addActionListener { openSelectedRemoteEntry() }
            })
            add(FlatButton("Subir BMP", bg = Color(5, 150, 105), borderColor = Color(52, 211, 153)).apply {
                addActionListener { uploadCurrentBmpRemote(false) }
            })
            add(FlatButton("Subir RLE8", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = Color(45, 212, 191)).apply {
                addActionListener { uploadCurrentBmpRemote(true) }
            })
            add(FlatButton("↑ Patterns", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
                addActionListener { uploadPatternsRemote() }
            })
            add(FlatButton("↓ Patterns", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
                addActionListener { downloadPatternsRemote() }
            })
            add(FlatButton("Eliminar", bg = tc.surfaceElevated, fg = Color(248, 113, 113), borderColor = tc.border).apply {
                addActionListener { deleteSelectedRemoteEntry() }
            })
        }

        val privacyNote = JLabel("Privacidad: los tokens/contraseñas se guardan SOLO en ~/.photon-bmp/cloud-profiles.properties en esta PC (nunca en el repositorio público).").apply {
            foreground = tc.textMuted
            font = Font("Segoe UI", Font.ITALIC, 11)
        }
        val southStack = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            isOpaque = false
            add(actions)
            add(Box.createVerticalStrut(3))
            add(privacyNote)
        }

        val right = JPanel(BorderLayout(6, 6)).apply {
            isOpaque = false
            add(topBar, BorderLayout.NORTH)
            add(JScrollPane(remoteTable).apply { border = BorderFactory.createLineBorder(tc.border, 1) }, BorderLayout.CENTER)
            add(southStack, BorderLayout.SOUTH)
        }

        root.add(left, BorderLayout.WEST)
        root.add(right, BorderLayout.CENTER)
        return root
    }

    private fun reloadProfileList(selectId: String? = null) {
        profileModel.clear()
        profiles.forEach { profileModel.addElement(it) }
        val idx = if (selectId != null) profiles.indexOfFirst { it.id == selectId } else if (profiles.isNotEmpty()) 0 else -1
        if (idx >= 0) {
            profileList.selectedIndex = idx
        } else {
            remoteEntries = emptyList()
            remoteTableModel.rowCount = 0
            remotePathLabel.text = "Agrega una conexión con '+ Nueva' (GitHub privado, Koofr, Nextcloud, pCloud o NAS)."
        }
    }

    private fun openProfileEditor(existing: DesktopCloudProfile?) {
        val dlg = JDialog(this, if (existing == null) "Nueva conexión en la nube" else "Editar conexión", true).apply {
            setSize(520, 400)
            setLocationRelativeTo(this@DesktopCloudDialog)
            contentPane.background = tc.surface
            layout = BorderLayout(10, 10)
        }
        val nameField = JTextField(existing?.name.orEmpty())
        val providerBox = JComboBox(DesktopCloudProvider.entries.toTypedArray()).apply {
            selectedItem = existing?.provider ?: DesktopCloudProvider.GITHUB
        }
        val urlFieldEd = JTextField(existing?.url.orEmpty())
        val userField = JTextField(existing?.username.orEmpty())
        val secretField = JPasswordField(existing?.secret.orEmpty())
        val branchField = JTextField(existing?.branch ?: "main")
        val basePathField = JTextField(existing?.basePath.orEmpty())

        val presets = JPanel(FlowLayout(FlowLayout.LEFT, 4, 4)).apply {
            isOpaque = false
            fun presetBtn(lbl: String, fn: () -> Unit) {
                add(FlatButton(lbl, bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border, cornerRadius = 6).apply {
                    font = Font("Segoe UI", Font.PLAIN, 11)
                    margin = Insets(2, 6, 2, 6)
                    addActionListener { fn() }
                })
            }
            presetBtn("GitHub") {
                providerBox.selectedItem = DesktopCloudProvider.GITHUB
                if (nameField.text.isBlank()) nameField.text = "Mi Repo Privado"
                if (urlFieldEd.text.isBlank()) urlFieldEd.text = "usuario/mis-disenos-photon"
                branchField.text = "main"
            }
            presetBtn("Koofr") {
                providerBox.selectedItem = DesktopCloudProvider.WEBDAV
                if (nameField.text.isBlank()) nameField.text = "Koofr"
                urlFieldEd.text = "https://app.koofr.net/dav/Koofr"
            }
            presetBtn("Nextcloud") {
                providerBox.selectedItem = DesktopCloudProvider.WEBDAV
                if (nameField.text.isBlank()) nameField.text = "Nextcloud"
                urlFieldEd.text = "https://TU-SERVIDOR/remote.php/dav/files/TU-USUARIO"
            }
            presetBtn("pCloud") {
                providerBox.selectedItem = DesktopCloudProvider.WEBDAV
                if (nameField.text.isBlank()) nameField.text = "pCloud"
                urlFieldEd.text = "https://webdav.pcloud.com"
            }
            presetBtn("NAS / WebDAV") {
                providerBox.selectedItem = DesktopCloudProvider.WEBDAV
                if (nameField.text.isBlank()) nameField.text = "Mi NAS"
                urlFieldEd.text = "http://192.168.1.100:5005"
            }
        }

        val form = JPanel(GridBagLayout()).apply {
            isOpaque = false
            border = BorderFactory.createEmptyBorder(8, 14, 8, 14)
            fun row(y: Int, label: String, comp: Component) {
                add(JLabel(label).apply { foreground = tc.textPrimary }, GridBagConstraints().apply {
                    gridx = 0; gridy = y; anchor = GridBagConstraints.WEST; insets = Insets(4, 0, 4, 10)
                })
                add(comp, GridBagConstraints().apply {
                    gridx = 1; gridy = y; weightx = 1.0; fill = GridBagConstraints.HORIZONTAL; insets = Insets(4, 0, 4, 0)
                })
            }
            row(0, "Preset rápido:", presets)
            row(1, "Nombre:", nameField)
            row(2, "Tipo:", providerBox)
            row(3, "URL / usuario/repo:", urlFieldEd)
            row(4, "Usuario (WebDAV):", userField)
            row(5, "Token / Contraseña:", secretField)
            row(6, "Rama (GitHub):", branchField)
            row(7, "Subcarpeta base:", basePathField)
        }

        val hint = JLabel("GitHub privado: crea un repo privado aparte y usa un Fine-grained Token con permiso Contents (Read & Write).").apply {
            foreground = tc.textMuted
            font = Font("Segoe UI", Font.ITALIC, 11)
            border = BorderFactory.createEmptyBorder(0, 14, 4, 14)
        }

        val buttons = JPanel(FlowLayout(FlowLayout.RIGHT, 8, 8)).apply {
            background = tc.surfaceElevated
            add(FlatButton("Cancelar", bg = tc.surface, fg = tc.textPrimary, borderColor = tc.border).apply {
                addActionListener { dlg.dispose() }
            })
            add(FlatButton("Guardar", bg = Color(5, 150, 105), borderColor = Color(52, 211, 153)).apply {
                addActionListener {
                    val nm = nameField.text.trim()
                    val u = urlFieldEd.text.trim()
                    if (nm.isEmpty() || u.isEmpty()) {
                        JOptionPane.showMessageDialog(dlg, "Completa Nombre y URL / usuario/repo.", "Faltan datos", JOptionPane.WARNING_MESSAGE)
                        return@addActionListener
                    }
                    val updated = DesktopCloudProfile(
                        id = existing?.id ?: java.util.UUID.randomUUID().toString(),
                        name = nm,
                        provider = (providerBox.selectedItem as? DesktopCloudProvider) ?: DesktopCloudProvider.WEBDAV,
                        url = u,
                        username = userField.text.trim(),
                        secret = String(secretField.password),
                        branch = branchField.text.trim().ifBlank { "main" },
                        basePath = DesktopCloudClient.normalizeRelativePath(basePathField.text),
                    )
                    val idx = profiles.indexOfFirst { it.id == updated.id }
                    if (idx >= 0) profiles[idx] = updated else profiles.add(updated)
                    DesktopCloudProfileStore.save(profiles)
                    reloadProfileList(updated.id)
                    dlg.dispose()
                }
            })
        }

        val centerStack = JPanel(BorderLayout()).apply {
            isOpaque = false
            add(form, BorderLayout.CENTER)
            add(hint, BorderLayout.SOUTH)
        }
        dlg.add(centerStack, BorderLayout.CENTER)
        dlg.add(buttons, BorderLayout.SOUTH)
        dlg.isVisible = true
    }

    private fun deleteSelectedProfile() {
        val sel = profileList.selectedValue ?: return
        val ok = JOptionPane.showConfirmDialog(this, "¿Eliminar la conexión '${sel.name}' de esta PC?", "Eliminar conexión", JOptionPane.YES_NO_OPTION)
        if (ok == JOptionPane.YES_OPTION) {
            profiles.removeAll { it.id == sel.id }
            DesktopCloudProfileStore.save(profiles)
            reloadProfileList()
            setStatus("Conexión '${sel.name}' eliminada.")
        }
    }

    private fun testRemoteProfile(profile: DesktopCloudProfile) {
        setBusy(true, "Probando conexión con ${profile.name}…")
        object : SwingWorker<DesktopCloudResult<String>, Unit>() {
            override fun doInBackground() = DesktopCloudClient.testConnection(profile)
            override fun done() {
                setBusy(false, "")
                when (val res = runCatching { get() }.getOrElse { DesktopCloudResult.Err(it.localizedMessage ?: "Error") }) {
                    is DesktopCloudResult.Ok -> {
                        setStatus(res.value)
                        JOptionPane.showMessageDialog(this@DesktopCloudDialog, res.value, "Conexión exitosa", JOptionPane.INFORMATION_MESSAGE)
                    }
                    is DesktopCloudResult.Err -> {
                        setStatus(res.message)
                        JOptionPane.showMessageDialog(this@DesktopCloudDialog, res.message, "Error de conexión", JOptionPane.ERROR_MESSAGE)
                    }
                }
            }
        }.execute()
    }

    private fun refreshRemoteList(profile: DesktopCloudProfile) {
        val sub = remoteCurrentSubPath
        remotePathLabel.text = "/$sub"
        setBusy(true, "Cargando /${sub} en ${profile.name}…")
        object : SwingWorker<DesktopCloudResult<List<DesktopCloudEntry>>, Unit>() {
            override fun doInBackground() = DesktopCloudClient.listDirectory(profile, sub)
            override fun done() {
                setBusy(false, "")
                when (val res = runCatching { get() }.getOrElse { DesktopCloudResult.Err(it.localizedMessage ?: "Error") }) {
                    is DesktopCloudResult.Ok -> {
                        remoteEntries = res.value
                        remoteTableModel.rowCount = 0
                        for (e in res.value) {
                            val ext = if (e.isDirectory) "Carpeta" else e.name.substringAfterLast('.', "").uppercase(Locale.ROOT)
                            remoteTableModel.addRow(
                                arrayOf(
                                    if (e.isDirectory) "[Carpeta] ${e.name}" else e.name,
                                    ext,
                                    if (e.isDirectory) "" else DesktopGitHubLibrary.formatSize(e.sizeBytes),
                                )
                            )
                        }
                        setStatus("${res.value.size} elemento(s) en ${profile.name}: /$sub")
                    }
                    is DesktopCloudResult.Err -> {
                        remoteEntries = emptyList()
                        remoteTableModel.rowCount = 0
                        setStatus(res.message)
                    }
                }
            }
        }.execute()
    }

    private fun openSelectedRemoteEntry() {
        val profile = profileList.selectedValue ?: return
        val row = remoteTable.selectedRow
        if (row !in remoteEntries.indices) return
        val entry = remoteEntries[row]
        if (entry.isDirectory) {
            remoteCurrentSubPath = entry.path
            refreshRemoteList(profile)
            return
        }
        setBusy(true, "Descargando ${entry.name}…")
        object : SwingWorker<DesktopCloudResult<ByteArray>, Unit>() {
            override fun doInBackground() = DesktopCloudClient.downloadFile(profile, entry)
            override fun done() {
                setBusy(false, "")
                when (val res = runCatching { get() }.getOrElse { DesktopCloudResult.Err(it.localizedMessage ?: "Error") }) {
                    is DesktopCloudResult.Ok -> {
                        if (entry.name.endsWith(".json", ignoreCase = true)) {
                            val count = importPatternsJson(String(res.value, StandardCharsets.UTF_8))
                            setStatus("Importados $count pattern(s) desde ${entry.name}.")
                            JOptionPane.showMessageDialog(this@DesktopCloudDialog, "Se sincronizaron $count pattern(s) desde ${entry.name}.", "Patterns", JOptionPane.INFORMATION_MESSAGE)
                        } else {
                            dispose()
                            onOpenDownloadedBytes(entry.name, res.value)
                        }
                    }
                    is DesktopCloudResult.Err -> {
                        setStatus(res.message)
                        JOptionPane.showMessageDialog(this@DesktopCloudDialog, res.message, "Error al descargar", JOptionPane.ERROR_MESSAGE)
                    }
                }
            }
        }.execute()
    }

    private fun uploadCurrentBmpRemote(compressedRle8: Boolean) {
        val profile = profileList.selectedValue ?: run {
            JOptionPane.showMessageDialog(this, "Selecciona o crea una conexión primero.", "Nube remota", JOptionPane.WARNING_MESSAGE)
            return
        }
        val def = if (compressedRle8) "${currentFileName}_rle8.bmp" else "$currentFileName.bmp"
        val input = JOptionPane.showInputDialog(this, "Nombre del archivo a subir:", def) ?: return
        var safe = DesktopCloudClient.sanitizeSegment(input)
        if (!safe.endsWith(".bmp", ignoreCase = true)) safe += ".bmp"
        val bytes = buildCurrentBmpBytes(compressedRle8)
        val sub = remoteCurrentSubPath
        setBusy(true, "Subiendo $safe (${DesktopGitHubLibrary.formatSize(bytes.size.toLong())})…")
        object : SwingWorker<DesktopCloudResult<String>, Unit>() {
            override fun doInBackground() = DesktopCloudClient.uploadFile(profile, sub, safe, bytes)
            override fun done() {
                setBusy(false, "")
                when (val res = runCatching { get() }.getOrElse { DesktopCloudResult.Err(it.localizedMessage ?: "Error") }) {
                    is DesktopCloudResult.Ok -> {
                        setStatus(res.value)
                        refreshRemoteList(profile)
                    }
                    is DesktopCloudResult.Err -> {
                        setStatus(res.message)
                        JOptionPane.showMessageDialog(this@DesktopCloudDialog, res.message, "Error al subir", JOptionPane.ERROR_MESSAGE)
                    }
                }
            }
        }.execute()
    }

    private fun createRemoteFolder() {
        val profile = profileList.selectedValue ?: return
        val name = JOptionPane.showInputDialog(this, "Nombre de la nueva carpeta:", "PhotonBMP") ?: return
        val sub = remoteCurrentSubPath
        setBusy(true, "Creando carpeta $name…")
        object : SwingWorker<DesktopCloudResult<String>, Unit>() {
            override fun doInBackground() = DesktopCloudClient.createFolder(profile, sub, name)
            override fun done() {
                setBusy(false, "")
                when (val res = runCatching { get() }.getOrElse { DesktopCloudResult.Err(it.localizedMessage ?: "Error") }) {
                    is DesktopCloudResult.Ok -> { setStatus(res.value); refreshRemoteList(profile) }
                    is DesktopCloudResult.Err -> {
                        setStatus(res.message)
                        JOptionPane.showMessageDialog(this@DesktopCloudDialog, res.message, "Error", JOptionPane.ERROR_MESSAGE)
                    }
                }
            }
        }.execute()
    }

    private fun uploadPatternsRemote() {
        val profile = profileList.selectedValue ?: return
        val json = exportPatternsJson().toByteArray(StandardCharsets.UTF_8)
        val sub = remoteCurrentSubPath
        setBusy(true, "Subiendo photon_patterns.json…")
        object : SwingWorker<DesktopCloudResult<String>, Unit>() {
            override fun doInBackground() = DesktopCloudClient.uploadFile(profile, sub, "photon_patterns.json", json)
            override fun done() {
                setBusy(false, "")
                when (val res = runCatching { get() }.getOrElse { DesktopCloudResult.Err(it.localizedMessage ?: "Error") }) {
                    is DesktopCloudResult.Ok -> { setStatus("Patterns sincronizados: photon_patterns.json"); refreshRemoteList(profile) }
                    is DesktopCloudResult.Err -> JOptionPane.showMessageDialog(this@DesktopCloudDialog, res.message, "Error", JOptionPane.ERROR_MESSAGE)
                }
            }
        }.execute()
    }

    private fun downloadPatternsRemote() {
        val profile = profileList.selectedValue ?: return
        val entry = remoteEntries.firstOrNull { !it.isDirectory && it.name.equals("photon_patterns.json", ignoreCase = true) }
            ?: DesktopCloudEntry(
                name = "photon_patterns.json",
                path = DesktopCloudClient.joinRelativePath(remoteCurrentSubPath, "photon_patterns.json"),
                isDirectory = false,
            )
        setBusy(true, "Descargando photon_patterns.json…")
        object : SwingWorker<DesktopCloudResult<ByteArray>, Unit>() {
            override fun doInBackground() = DesktopCloudClient.downloadFile(profile, entry)
            override fun done() {
                setBusy(false, "")
                when (val res = runCatching { get() }.getOrElse { DesktopCloudResult.Err(it.localizedMessage ?: "Error") }) {
                    is DesktopCloudResult.Ok -> {
                        val count = importPatternsJson(String(res.value, StandardCharsets.UTF_8))
                        setStatus("Importados $count pattern(s) desde ${profile.name}.")
                        JOptionPane.showMessageDialog(this@DesktopCloudDialog, "Se sincronizaron $count pattern(s).", "Patterns", JOptionPane.INFORMATION_MESSAGE)
                    }
                    is DesktopCloudResult.Err -> JOptionPane.showMessageDialog(this@DesktopCloudDialog, res.message, "Patterns", JOptionPane.WARNING_MESSAGE)
                }
            }
        }.execute()
    }

    private fun deleteSelectedRemoteEntry() {
        val profile = profileList.selectedValue ?: return
        val row = remoteTable.selectedRow
        if (row !in remoteEntries.indices) return
        val entry = remoteEntries[row]
        if (JOptionPane.showConfirmDialog(this, "¿Eliminar '${entry.name}' de ${profile.name}?", "Confirmar", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return
        setBusy(true, "Eliminando ${entry.name}…")
        object : SwingWorker<DesktopCloudResult<String>, Unit>() {
            override fun doInBackground() = DesktopCloudClient.deleteEntry(profile, entry)
            override fun done() {
                setBusy(false, "")
                when (val res = runCatching { get() }.getOrElse { DesktopCloudResult.Err(it.localizedMessage ?: "Error") }) {
                    is DesktopCloudResult.Ok -> { setStatus(res.value); refreshRemoteList(profile) }
                    is DesktopCloudResult.Err -> JOptionPane.showMessageDialog(this@DesktopCloudDialog, res.message, "Error", JOptionPane.ERROR_MESSAGE)
                }
            }
        }.execute()
    }

    // ── TAB 3: Enlace directo de Google Drive / Dropbox / URL ───────────

    private fun buildDirectUrlTab(): JPanel {
        val root = JPanel(BorderLayout()).apply {
            background = tc.bg
            border = BorderFactory.createEmptyBorder(30, 40, 30, 40)
        }
        val card = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            background = tc.surface
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(tc.border, 1),
                BorderFactory.createEmptyBorder(24, 28, 24, 28),
            )
            add(JLabel("Abrir enlace compartido de Google Drive, Dropbox o URL directa").apply {
                foreground = tc.textPrimary
                font = Font("Segoe UI", Font.BOLD, 16)
                alignmentX = Component.LEFT_ALIGNMENT
            })
            add(Box.createVerticalStrut(6))
            add(JLabel("Pega un enlace de Google Drive ('Cualquier persona con el enlace'), Dropbox o enlace directo a .bmp/.png/.jpg.").apply {
                foreground = tc.textMuted
                font = Font("Segoe UI", Font.PLAIN, 12)
                alignmentX = Component.LEFT_ALIGNMENT
            })
            add(Box.createVerticalStrut(14))
            urlField.maximumSize = Dimension(Int.MAX_VALUE, 36)
            urlField.font = Font("Consolas", Font.PLAIN, 13)
            urlField.alignmentX = Component.LEFT_ALIGNMENT
            add(urlField)
            add(Box.createVerticalStrut(12))
            val btn = FlatButton("Descargar y abrir en lienzo", DesktopIcons.action(DesktopActionIcon.CLOUD, 16, Color.WHITE), bg = Color(2, 132, 199), borderColor = Color(56, 189, 248)).apply {
                font = Font("Segoe UI", Font.BOLD, 13)
                alignmentX = Component.LEFT_ALIGNMENT
                addActionListener { downloadFromDirectUrl() }
            }
            add(btn)
            add(Box.createVerticalStrut(10))
            urlHint.foreground = tc.textMuted
            urlHint.horizontalAlignment = SwingConstants.LEFT
            urlHint.alignmentX = Component.LEFT_ALIGNMENT
            add(urlHint)
        }
        root.add(card, BorderLayout.NORTH)
        return root
    }

    private fun downloadFromDirectUrl() {
        val raw = urlField.text.trim()
        if (raw.isEmpty()) {
            urlHint.text = "Pega un enlace primero."
            return
        }
        setBusy(true, "Descargando desde enlace…")
        urlHint.text = "Descargando archivo…"
        object : SwingWorker<DesktopCloudResult<Pair<String, ByteArray>>, Unit>() {
            override fun doInBackground() = DesktopCloudUrlResolver.downloadDirectUrl(raw)
            override fun done() {
                setBusy(false, "")
                when (val res = runCatching { get() }.getOrElse { DesktopCloudResult.Err(it.localizedMessage ?: "Error") }) {
                    is DesktopCloudResult.Ok -> {
                        val (name, bytes) = res.value
                        setStatus("Descargado: $name (${DesktopGitHubLibrary.formatSize(bytes.size.toLong())})")
                        dispose()
                        onOpenDownloadedBytes(name, bytes)
                    }
                    is DesktopCloudResult.Err -> {
                        urlHint.text = res.message
                        setStatus(res.message)
                    }
                }
            }
        }.execute()
    }

    private fun setStatus(msg: String) {
        statusLabel.text = msg
    }

    private fun setBusy(busy: Boolean, msg: String) {
        cursor = Cursor.getPredefinedCursor(if (busy) Cursor.WAIT_CURSOR else Cursor.DEFAULT_CURSOR)
        if (msg.isNotEmpty()) statusLabel.text = msg
    }
}
