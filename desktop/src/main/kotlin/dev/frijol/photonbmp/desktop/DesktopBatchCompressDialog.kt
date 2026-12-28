package dev.frijol.photonbmp.desktop

import java.awt.BorderLayout
import java.awt.Color
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Font
import java.io.File
import java.util.Locale
import javax.swing.BorderFactory
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.JDialog
import javax.swing.JFileChooser
import javax.swing.JFrame
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.JProgressBar
import javax.swing.SwingWorker

object DesktopBatchCompressor {
    data class BatchSummary(
        val compressedCount: Int,
        val skippedCount: Int,
        val originalBytes: Long,
        val finalBytes: Long,
        val outputDir: File,
    )

    fun compressFolderRle8(
        folder: File,
        onProgress: (done: Int, total: Int, name: String) -> Unit = { _, _, _ -> },
    ): BatchSummary {
        val bmpFiles = folder.listFiles { f ->
            f.isFile && f.name.endsWith(".bmp", ignoreCase = true)
        }?.sortedBy { it.name.lowercase(Locale.ROOT) } ?: emptyList()

        val outDir = File(folder, "RLE8_Comprimidos").apply { mkdirs() }
        var compressed = 0
        var skipped = 0
        var origTotal = 0L
        var newTotal = 0L

        bmpFiles.forEachIndexed { idx, file ->
            onProgress(idx, bmpFiles.size, file.name)
            val raw = runCatching { file.readBytes() }.getOrNull()
            val decoded = raw?.let { DesktopBmpCodec.decode8BitBmp(it) }
            if (raw != null && decoded != null) {
                val rle = DesktopBmpCodec.encode8BitBmpRle8(decoded.width, decoded.height, decoded.indices, decoded.palette)
                val chosen = if (rle.size < raw.size) rle else raw
                File(outDir, file.name).writeBytes(chosen)
                origTotal += raw.size.toLong()
                newTotal += chosen.size.toLong()
                compressed++
            } else {
                skipped++
            }
        }
        onProgress(bmpFiles.size, bmpFiles.size, "")
        return BatchSummary(compressed, skipped, origTotal, newTotal, outDir)
    }
}

/**
 * Diálogo de Compresión Masiva sin pérdida (BMP 8-bit → BI_RLE8) para Windows Desktop.
 * Nunca sobrescribe los originales: guarda todos los archivos en `RLE8_Comprimidos/`.
 */
class DesktopBatchCompressDialog(owner: JFrame) : JDialog(owner, "Compresión Masiva BMP (RLE8 sin pérdida)", true) {

    private val statusLabel = JLabel("Elige una carpeta con archivos .bmp para comprimirlos en lote.")
    private val detailLabel = JLabel("Se creará una subcarpeta RLE8_Comprimidos sin tocar los originales.")
    private val progressBar = JProgressBar(0, 100).apply { isStringPainted = true }
    private val pickBtn = FlatButton("Elegir carpeta y comprimir", bg = Color(5, 150, 105), borderColor = Color(52, 211, 153))

    init {
        val tc = DesktopThemeManager.colors
        setSize(520, 270)
        isResizable = false
        setLocationRelativeTo(owner)
        layout = BorderLayout()
        contentPane.background = tc.bg

        val header = JPanel(BorderLayout()).apply {
            background = tc.surface
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, tc.border),
                BorderFactory.createEmptyBorder(12, 16, 12, 16),
            )
            add(JLabel("Compresión Masiva (BI_RLE8 · 100% sin pérdida)").apply {
                foreground = tc.textPrimary; font = Font("Segoe UI", Font.BOLD, 15)
            }, BorderLayout.WEST)
        }
        add(header, BorderLayout.NORTH)

        val body = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            background = tc.bg
            border = BorderFactory.createEmptyBorder(18, 20, 14, 20)
            statusLabel.foreground = tc.textPrimary; statusLabel.font = Font("Segoe UI", Font.BOLD, 13)
            detailLabel.foreground = tc.textMuted; detailLabel.font = Font("Segoe UI", Font.PLAIN, 12)
            progressBar.maximumSize = Dimension(480, 26)
            progressBar.alignmentX = LEFT_ALIGNMENT
            statusLabel.alignmentX = LEFT_ALIGNMENT
            detailLabel.alignmentX = LEFT_ALIGNMENT
            add(statusLabel); add(Box.createVerticalStrut(6))
            add(detailLabel); add(Box.createVerticalStrut(14))
            add(progressBar)
        }
        add(body, BorderLayout.CENTER)

        val footer = JPanel(FlowLayout(FlowLayout.RIGHT, 10, 10)).apply {
            background = tc.surface
            border = BorderFactory.createMatteBorder(1, 0, 0, 0, tc.border)
        }
        val closeBtn = FlatButton(dtr("Cerrar"), bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply { addActionListener { dispose() } }
        pickBtn.addActionListener { chooseAndCompress() }
        footer.add(pickBtn); footer.add(closeBtn)
        add(footer, BorderLayout.SOUTH)
    }

    private fun chooseAndCompress() {
        val chooser = JFileChooser().apply {
            fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
            dialogTitle = "Selecciona carpeta con archivos .bmp"
        }
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return
        val folder = chooser.selectedFile ?: return

        pickBtn.isEnabled = false
        progressBar.value = 0
        statusLabel.text = "Comprimiendo ${folder.name}…"

        object : SwingWorker<DesktopBatchCompressor.BatchSummary, Triple<Int, Int, String>>() {
            override fun doInBackground(): DesktopBatchCompressor.BatchSummary {
                return DesktopBatchCompressor.compressFolderRle8(folder) { done, total, name ->
                    publish(Triple(done, total, name))
                }
            }
            override fun process(chunks: List<Triple<Int, Int, String>>) {
                val (done, total, name) = chunks.last()
                val pct = if (total > 0) ((done * 100) / total).coerceIn(0, 100) else 0
                progressBar.value = pct
                detailLabel.text = if (name.isNotEmpty()) "$done / $total · $name" else "$done / $total"
            }
            override fun done() {
                pickBtn.isEnabled = true
                val sum = runCatching { get() }.getOrNull() ?: return
                val savedBytes = (sum.originalBytes - sum.finalBytes).coerceAtLeast(0L)
                val savedPct = if (sum.originalBytes > 0L) savedBytes * 100.0 / sum.originalBytes else 0.0
                progressBar.value = 100
                statusLabel.text = "Listo: ${sum.compressedCount} comprimidos · ${sum.skippedCount} omitidos"
                detailLabel.text = "${DesktopGitHubLibrary.formatSize(sum.originalBytes)} → ${DesktopGitHubLibrary.formatSize(sum.finalBytes)} (-${String.format(Locale.US, "%.1f", savedPct)}%) en RLE8_Comprimidos/"
            }
        }.execute()
    }
}
