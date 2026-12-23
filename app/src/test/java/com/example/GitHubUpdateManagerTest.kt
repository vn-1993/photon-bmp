package com.example

import com.example.update.GitHubUpdateManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubUpdateManagerTest {

    @Test
    fun `version comparison detects newer semantic tags and avoids re-prompting same version`() {
        assertTrue(GitHubUpdateManager.isNewerVersion("v18.0", "", "17.0-v8", 17))
        assertTrue(GitHubUpdateManager.isNewerVersion("v17.1", "", "17.0-v8", 17))
        assertTrue(GitHubUpdateManager.isNewerVersion("v17.0-v9", "", "17.0-v8", 17))
        assertFalse(GitHubUpdateManager.isNewerVersion("v17.0-v8", "", "17.0-v8", 17))
        assertFalse(GitHubUpdateManager.isNewerVersion("v17.0", "", "17.0-v8", 17))
        assertFalse(GitHubUpdateManager.isNewerVersion("v16.0-v7", "", "17.0-v8", 17))
    }

    @Test
    fun `explicit versionCode in release notes overrides tag comparison`() {
        assertTrue(
            GitHubUpdateManager.isNewerVersion(
                remoteTag = "v17.0",
                releaseNotes = "Correcciones menores\nversionCode: 18",
                currentVersionName = "17.0-v8",
                currentVersionCode = 17,
            )
        )
        assertFalse(
            GitHubUpdateManager.isNewerVersion(
                remoteTag = "v17.0",
                releaseNotes = "versionCode: 17",
                currentVersionName = "17.0-v8",
                currentVersionCode = 17,
            )
        )
    }

    @Test
    fun `parseReleaseJson prefers release apk asset over non-apk and debug assets`() {
        val sampleJson = """
            {
              "tag_name": "v18.0-v9",
              "name": "Photon BMP 18.0",
              "body": "- Vectorización PowerTRACE\n- Mejoras de rendimiento",
              "html_url": "https://github.com/vn-1993/photon-bmp/releases/tag/v18.0-v9",
              "published_at": "2026-12-23T18:00:00Z",
              "assets": [
                {
                  "name": "checksums.txt",
                  "size": 128,
                  "browser_download_url": "https://example.com/checksums.txt"
                },
                {
                  "name": "app-debug.apk",
                  "size": 17000000,
                  "browser_download_url": "https://example.com/app-debug.apk"
                },
                {
                  "name": "PhotonBMP-v18.0-v9-release.apk",
                  "size": 16550000,
                  "browser_download_url": "https://example.com/PhotonBMP-v18.0-v9-release.apk"
                }
              ]
            }
        """.trimIndent()

        val info = GitHubUpdateManager.parseReleaseJson(sampleJson)
        assertNotNull(info)
        assertEquals("v18.0-v9", info!!.tagName)
        assertEquals("Photon BMP 18.0", info.title)
        assertEquals("PhotonBMP-v18.0-v9-release.apk", info.apkFileName)
        assertEquals("https://example.com/PhotonBMP-v18.0-v9-release.apk", info.apkDownloadUrl)
        assertEquals(16550000L, info.apkSizeBytes)
    }
}
