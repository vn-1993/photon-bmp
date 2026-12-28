package dev.frijol.photonbmp.desktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DesktopUpdateManagerTest {

    @Test
    fun versionComparison_mirrorsAndroidLogic() {
        // Mismos casos que GitHubUpdateManagerTest de la APK, con el esquema vXX.0-vYY.
        assertTrue(DesktopUpdateManager.isNewerVersion("v35.0-v26", "", "34.0-v25", 34))
        assertTrue(DesktopUpdateManager.isNewerVersion("v34.1-v26", "", "34.0-v25", 34))
        assertTrue(DesktopUpdateManager.isNewerVersion("v34.0-v26", "", "34.0-v25", 34))
        assertFalse(DesktopUpdateManager.isNewerVersion("v34.0-v25", "", "34.0-v25", 34))
        assertFalse(DesktopUpdateManager.isNewerVersion("v34.0", "", "34.0-v25", 34))
        assertFalse(DesktopUpdateManager.isNewerVersion("v33.0-v24", "", "34.0-v25", 34))
    }

    @Test
    fun explicitVersionCodeInReleaseNotes_overridesTagComparison() {
        assertTrue(
            DesktopUpdateManager.isNewerVersion(
                remoteTag = "v34.0",
                releaseNotes = "Correcciones menores\nversionCode: 35",
                currentVersionName = "34.0-v25",
                currentVersionCode = 34,
            )
        )
        assertFalse(
            DesktopUpdateManager.isNewerVersion(
                remoteTag = "v34.0",
                releaseNotes = "versionCode: 34",
                currentVersionName = "34.0-v25",
                currentVersionCode = 34,
            )
        )
    }

    @Test
    fun parseReleaseJson_findsExactSetupAssetAmongOthers() {
        val sampleJson = """
            {
              "tag_name": "v35.0-v26",
              "name": "Photon BMP v35.0-v26",
              "body": "- Instalador Windows auto-actualizable",
              "html_url": "https://github.com/vn-1993/photon-bmp/releases/tag/v35.0-v26",
              "published_at": "2026-12-28T18:00:00Z",
              "assets": [
                {
                  "name": "PhotonBMP-v35.0-v26-release.apk",
                  "size": 17200000,
                  "browser_download_url": "https://example.com/PhotonBMP-v35.0-v26-release.apk"
                },
                {
                  "name": "PhotonBMP-win64-setup.exe",
                  "size": 45000000,
                  "browser_download_url": "https://example.com/PhotonBMP-win64-setup.exe"
                }
              ]
            }
        """.trimIndent()

        val info = DesktopUpdateManager.parseReleaseJson(sampleJson)
        assertNotNull(info)
        assertEquals("v35.0-v26", info!!.tagName)
        assertEquals("PhotonBMP-win64-setup.exe", info.setupFileName)
        assertEquals("https://example.com/PhotonBMP-win64-setup.exe", info.setupDownloadUrl)
        assertEquals(45000000L, info.setupSizeBytes)
    }

    @Test
    fun parseReleaseJson_withoutSetupAsset_leavesUrlNull() {
        val sampleJson = """
            {
              "tag_name": "v34.0-v25",
              "name": "Photon BMP v34.0-v25",
              "body": "",
              "html_url": "https://github.com/vn-1993/photon-bmp/releases/tag/v34.0-v25",
              "published_at": "2026-12-28T17:00:00Z",
              "assets": [
                {
                  "name": "PhotonBMP-v34.0-v25-release.apk",
                  "size": 17281941,
                  "browser_download_url": "https://example.com/PhotonBMP-v34.0-v25-release.apk"
                }
              ]
            }
        """.trimIndent()

        val info = DesktopUpdateManager.parseReleaseJson(sampleJson)
        assertNotNull(info)
        assertNull(info!!.setupDownloadUrl)
        assertNull(info.setupFileName)
    }

    @Test
    fun currentVersion_comesFromUnifiedProjectVersion() {
        // El recurso photon-version.properties se genera desde gradle.properties (fuente única):
        // esta entrega es la 36.0-v27 / code 36, igual que la APK.
        assertEquals("36.0-v27", DesktopUpdateManager.currentVersionName)
        assertEquals(36, DesktopUpdateManager.currentVersionCode)
    }
}
