package dev.frijol.photonbmp.desktop

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.awt.BorderLayout
import java.awt.Color
import java.awt.Desktop
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Font
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.awt.image.BufferedImage
import java.net.HttpURLConnection
import java.net.URI
import javax.swing.BorderFactory
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.ImageIcon
import javax.swing.JDialog
import javax.swing.JFrame
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.SwingConstants
import javax.swing.SwingWorker

object DesktopQrGenerator {
    const val RELEASES_LATEST_URL = "https://github.com/vn-1993/photon-bmp/releases/latest"
    private const val RELEASES_API_URL = "https://api.github.com/repos/vn-1993/photon-bmp/releases/latest"

    fun renderQrImage(content: String, sizePx: Int = 280): BufferedImage {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 2,
            EncodeHintType.CHARACTER_SET to "UTF-8",
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val img = BufferedImage(sizePx, sizePx, BufferedImage.TYPE_INT_RGB)
        for (y in 0 until sizePx) {
            for (x in 0 until sizePx) {
                img.setRGB(x, y, if (matrix.get(x, y)) 0x000000 else 0xFFFFFF)
            }
        }
        return img
    }

    /**
     * Consulta la última release en GitHub para obtener el enlace directo al archivo `.apk`.
     * Si no hay conexión o no se encuentra, usa [RELEASES_LATEST_URL].
     */
    fun resolveLatestApkUrl(): Pair<String, String> {
        return runCatching {
            val conn = (URI(RELEASES_API_URL).toURL().openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "PhotonBMP-Desktop/24")
            }
            if (conn.responseCode !in 200..299) return RELEASES_LATEST_URL to "latest"
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val tag = Regex("\"tag_name\"\\s*:\\s*\"([^\"]+)\"").find(body)?.groupValues?.get(1) ?: "latest"
            val apkUrl = Regex("\"browser_download_url\"\\s*:\\s*\"([^\"]+\\.apk)\"")
                .find(body)?.groupValues?.get(1)
            (apkUrl ?: RELEASES_LATEST_URL) to tag
        }.getOrElse {
            RELEASES_LATEST_URL to "latest"
        }
    }
}

/**
 * Diálogo modal con código QR escaneable para descargar la app Android (.apk) directamente al celular.
 */
class DesktopQrDialog(owner: JFrame) : JDialog(owner, "Descargar Photon BMP en Android (QR)", true) {

    private var currentUrl = DesktopQrGenerator.RELEASES_LATEST_URL
    private val qrLabel = JLabel("", SwingConstants.CENTER)
    private val versionLabel = JLabel("Escanea este código QR con la cámara de tu celular", SwingConstants.CENTER)
    private val urlLabel = JLabel(currentUrl, SwingConstants.CENTER)
    private val statusLabel = JLabel("Buscando enlace directo al último .apk…", SwingConstants.CENTER)

    init {
        val tc = DesktopThemeManager.colors
        setSize(430, 520)
        isResizable = false
        setLocationRelativeTo(owner)
        layout = BorderLayout()
        contentPane.background = tc.bg

        // Encabezado
        val header = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            background = tc.surface
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, tc.border),
                BorderFactory.createEmptyBorder(12, 16, 12, 16),
            )
            add(JLabel("Photon BMP · App Android (.apk)").apply {
                foreground = tc.textPrimary
                font = Font("Segoe UI", Font.BOLD, 16)
                alignmentX = CENTER_ALIGNMENT
            })
            add(Box.createVerticalStrut(4))
            versionLabel.apply {
                foreground = tc.textMuted
                font = Font("Segoe UI", Font.PLAIN, 12)
                alignmentX = CENTER_ALIGNMENT
            }
            add(versionLabel)
        }
        add(header, BorderLayout.NORTH)

        // Centro: Tarjeta blanca con el QR
        val center = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            background = tc.bg
            border = BorderFactory.createEmptyBorder(16, 20, 10, 20)
        }
        val qrCard = JPanel(BorderLayout()).apply {
            background = Color.WHITE
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(tc.accent, 2),
                BorderFactory.createEmptyBorder(8, 8, 8, 8),
            )
            maximumSize = Dimension(296, 296)
            preferredSize = Dimension(296, 296)
            alignmentX = CENTER_ALIGNMENT
            qrLabel.icon = ImageIcon(DesktopQrGenerator.renderQrImage(currentUrl, 276))
            add(qrLabel, BorderLayout.CENTER)
        }
        center.add(qrCard)
        center.add(Box.createVerticalStrut(10))

        statusLabel.apply {
            foreground = tc.success
            font = Font("Segoe UI", Font.BOLD, 12)
            alignmentX = CENTER_ALIGNMENT
        }
        center.add(statusLabel)
        center.add(Box.createVerticalStrut(4))

        urlLabel.apply {
            foreground = tc.textMuted
            font = Font("Consolas", Font.PLAIN, 10)
            alignmentX = CENTER_ALIGNMENT
        }
        center.add(urlLabel)
        add(center, BorderLayout.CENTER)

        // Botones inferiores
        val bottom = JPanel(FlowLayout(FlowLayout.CENTER, 10, 12)).apply {
            background = tc.surface
            border = BorderFactory.createMatteBorder(1, 0, 0, 0, tc.border)
        }
        val copyBtn = FlatButton("Copiar enlace", bg = tc.accentBg, borderColor = tc.accent).apply {
            addActionListener {
                Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(currentUrl), null)
                statusLabel.text = "Enlace copiado al portapapeles"
            }
        }
        val openBtn = FlatButton("Abrir en navegador", bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
            addActionListener {
                runCatching {
                    if (Desktop.isDesktopSupported()) Desktop.getDesktop().browse(URI(currentUrl))
                }
            }
        }
        val closeBtn = FlatButton(dtr("Cerrar"), bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
            addActionListener { dispose() }
        }
        bottom.add(copyBtn)
        bottom.add(openBtn)
        bottom.add(closeBtn)
        add(bottom, BorderLayout.SOUTH)

        // Resolver enlace directo al APK más reciente en segundo plano
        object : SwingWorker<Pair<String, String>, Unit>() {
            override fun doInBackground() = DesktopQrGenerator.resolveLatestApkUrl()
            override fun done() {
                val (resolvedUrl, tag) = runCatching { get() }.getOrNull() ?: return
                currentUrl = resolvedUrl
                qrLabel.icon = ImageIcon(DesktopQrGenerator.renderQrImage(currentUrl, 276))
                val isDirectApk = resolvedUrl.endsWith(".apk", ignoreCase = true)
                statusLabel.text = if (isDirectApk) {
                    "QR listo · Descarga directa APK ($tag)"
                } else {
                    "QR listo · Página oficial de descargas ($tag)"
                }
                urlLabel.text = if (currentUrl.length > 58) currentUrl.take(55) + "…" else currentUrl
            }
        }.execute()
    }
}
