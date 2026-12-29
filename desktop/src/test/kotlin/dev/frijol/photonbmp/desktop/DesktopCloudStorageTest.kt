package dev.frijol.photonbmp.desktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class DesktopCloudStorageTest {

    @Test
    fun localCloudDetector_detectsEnvAndHomeAndDeduplicates() {
        val tmpHome = Files.createTempDirectory("photon-cloud-home").toFile()
        val tmpRoot = Files.createTempDirectory("photon-cloud-root").toFile()
        try {
            val oneDrive = File(tmpHome, "OneDrive").apply { mkdirs() }
            val gDrive = File(tmpRoot, "Mi unidad").apply { mkdirs() }
            val dropbox = File(tmpHome, "Dropbox").apply { mkdirs() }
            val mounts = DesktopLocalCloudDetector.detect(
                env = mapOf(
                    "OneDrive" to oneDrive.absolutePath,
                    "OneDriveConsumer" to oneDrive.absolutePath, // duplicate
                ),
                userHome = tmpHome,
                roots = listOf(tmpRoot),
            )
            val paths = mounts.map { it.rootDir.canonicalPath }
            assertEquals(3, mounts.size)
            assertTrue(oneDrive.canonicalPath in paths)
            assertTrue(gDrive.canonicalPath in paths)
            assertTrue(dropbox.canonicalPath in paths)
        } finally {
            tmpHome.deleteRecursively()
            tmpRoot.deleteRecursively()
        }
    }

    @Test
    fun urlResolver_handlesGoogleDriveDropboxAndRejectsUnsafeSchemes() {
        assertEquals(
            "https://drive.google.com/uc?export=download&id=1AbC_dEf-123",
            DesktopCloudUrlResolver.resolveDirectDownloadUrl("https://drive.google.com/file/d/1AbC_dEf-123/view?usp=sharing"),
        )
        assertEquals(
            "https://drive.google.com/uc?export=download&id=XYZ_987",
            DesktopCloudUrlResolver.resolveDirectDownloadUrl("https://drive.google.com/open?id=XYZ_987"),
        )
        assertEquals(
            "https://www.dropbox.com/s/abc/patron.bmp?dl=1",
            DesktopCloudUrlResolver.resolveDirectDownloadUrl("https://www.dropbox.com/s/abc/patron.bmp?dl=0"),
        )
        assertEquals(
            "https://example.com/diseno.bmp",
            DesktopCloudUrlResolver.resolveDirectDownloadUrl("https://example.com/diseno.bmp"),
        )
        assertNull(DesktopCloudUrlResolver.resolveDirectDownloadUrl("file:///etc/passwd"))
        assertNull(DesktopCloudUrlResolver.resolveDirectDownloadUrl("javascript:alert(1)"))
    }

    @Test
    fun parseWebDavPropfindXml_parsesEntriesSkipsSelfAndRejectsDoctype() {
        val xml = """
            <?xml version="1.0" encoding="utf-8"?>
            <d:multistatus xmlns:d="DAV:">
              <d:response>
                <d:href>/dav/Photon/</d:href>
                <d:propstat><d:prop><d:resourcetype><d:collection/></d:resourcetype></d:prop></d:propstat>
              </d:response>
              <d:response>
                <d:href>/dav/Photon/Mi%20Diseno.bmp</d:href>
                <d:propstat><d:prop><d:resourcetype/><d:getcontentlength>4096</d:getcontentlength></d:prop></d:propstat>
              </d:response>
              <d:response>
                <d:href>/dav/Photon/Plantillas/</d:href>
                <d:propstat><d:prop><d:resourcetype><d:collection/></d:resourcetype></d:prop></d:propstat>
              </d:response>
            </d:multistatus>
        """.trimIndent()
        val entries = DesktopCloudClient.parseWebDavPropfindXml(xml, "https://cloud.example.com/dav/Photon/")
        assertEquals(2, entries.size)
        assertTrue(entries[0].isDirectory)
        assertEquals("Plantillas", entries[0].name)
        assertEquals("Mi Diseno.bmp", entries[1].name)
        assertEquals(4096L, entries[1].sizeBytes)

        var threw = false
        try {
            DesktopCloudClient.parseWebDavPropfindXml("<!DOCTYPE foo [<!ENTITY xxe SYSTEM \"file:///etc/passwd\">]><d:multistatus/>", "/")
        } catch (_: SecurityException) {
            threw = true
        }
        assertTrue("Expected SecurityException on DOCTYPE/ENTITY XML", threw)
    }

    @Test
    fun parseGitHubContentsJson_sortsDirsBeforeFiles() {
        val json = """
            [
              {"name":"logo.bmp","path":"SDI/logo.bmp","type":"file","size":1024,"sha":"abc123","download_url":"https://raw.example/logo.bmp"},
              {"name":"Calcetin","path":"SDI/Calcetin","type":"dir","size":0,"sha":"def456"}
            ]
        """.trimIndent()
        val entries = DesktopCloudClient.parseGitHubContentsJson(json)
        assertEquals(2, entries.size)
        assertTrue(entries[0].isDirectory)
        assertEquals("Calcetin", entries[0].name)
        assertEquals("logo.bmp", entries[1].name)
        assertEquals("abc123", entries[1].sha)
        assertEquals(1024L, entries[1].sizeBytes)
    }

    @Test
    fun profileStore_roundTripsSecretSafely() {
        val prev = DesktopCloudProfileStore.storeFile
        val tmp = Files.createTempFile("photon-cloud-profiles", ".properties").toFile()
        try {
            DesktopCloudProfileStore.storeFile = tmp
            val list = listOf(
                DesktopCloudProfile(
                    id = "p1",
                    name = "Repo Privado",
                    provider = DesktopCloudProvider.GITHUB,
                    url = "usuario/privado",
                    secret = "ghp_TEST_VALUE_123",
                    branch = "main",
                    basePath = "BMP",
                )
            )
            DesktopCloudProfileStore.save(list)
            val rawText = tmp.readText(Charsets.UTF_8)
            assertTrue("Secret should be b64 encoded on disk", rawText.contains("b64\\:") || rawText.contains("b64:"))
            assertTrue("Plaintext secret should not appear on disk", !rawText.contains("ghp_TEST_VALUE_123"))
            val loaded = DesktopCloudProfileStore.load()
            assertEquals(1, loaded.size)
            assertEquals("ghp_TEST_VALUE_123", loaded[0].secret)
            assertEquals("usuario/privado", loaded[0].url)
            assertEquals("BMP", loaded[0].basePath)
        } finally {
            DesktopCloudProfileStore.storeFile = prev
            tmp.delete()
        }
    }

    @Test
    fun sharedPatternsJson_roundTripsCustomContainerAndPattern() {
        val containers = listOf(DesktopPatternContainer("c_custom", "Prueba 4x4", 4, 4, false))
        val cells = ByteArray(16) { if (it % 2 == 0) 1 else 0 }
        val mask = ByteArray(16) { if (it < 4) 1 else 0 }
        val patterns = listOf(
            DesktopStitchPattern(
                id = "custom_p1",
                containerId = "c_custom",
                name = "Rayas",
                width = 4,
                height = 4,
                cells = cells,
                isMultiColor = true,
                transparentMask = mask,
                defaultColor1Idx = 1,
                defaultColor2Idx = 4,
                savedTransparentBg = true,
            )
        )
        val json = DesktopCloudClient.encodePatternsToSharedJson(containers, patterns)
        val decoded = DesktopCloudClient.decodePatternsFromSharedJson(json)
        assertNotNull(decoded)
        val (dCont, dPat) = decoded!!
        assertEquals(1, dCont.size)
        assertEquals("Prueba 4x4", dCont[0].name)
        assertEquals(1, dPat.size)
        assertEquals("Rayas", dPat[0].name)
        assertTrue(cells.contentEquals(dPat[0].cells))
        assertTrue(mask.contentEquals(dPat[0].transparentMask))
        assertEquals(1, dPat[0].defaultColor1Idx)
        assertEquals(4, dPat[0].defaultColor2Idx)
        assertTrue(dPat[0].savedTransparentBg)
    }
}
