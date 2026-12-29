package com.example

import com.example.library.CloudStorageClient
import com.example.library.CloudUrlResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudStorageClientTest {

    @Test
    fun urlResolver_convertsDriveAndDropboxLinksAndBlocksUnsafeSchemes() {
        assertEquals(
            "https://drive.google.com/uc?export=download&id=abc123_-X",
            CloudUrlResolver.resolveDirectDownloadUrl("https://drive.google.com/file/d/abc123_-X/view?usp=sharing"),
        )
        assertEquals(
            "https://drive.google.com/uc?export=download&id=999ZZZ",
            CloudUrlResolver.resolveDirectDownloadUrl("https://drive.google.com/open?id=999ZZZ"),
        )
        assertEquals(
            "https://www.dropbox.com/s/test/modelo.bmp?dl=1",
            CloudUrlResolver.resolveDirectDownloadUrl("https://www.dropbox.com/s/test/modelo.bmp?dl=0"),
        )
        assertNull(CloudUrlResolver.resolveDirectDownloadUrl("file:///sdcard/secret.bmp"))
        assertNull(CloudUrlResolver.resolveDirectDownloadUrl("content://media/external/images/1"))
    }

    @Test
    fun sanitizeSegment_stripsTraversalAndSlashes() {
        assertEquals("__a_b_c.bmp", CloudStorageClient.sanitizeSegment("../a/b\\c.bmp"))
        assertEquals("archivo", CloudStorageClient.sanitizeSegment("   "))
        assertEquals("_", CloudStorageClient.sanitizeSegment("..."))
        assertEquals("diseno_1.bmp", CloudStorageClient.sanitizeSegment("  diseno_1.bmp\n "))
    }

    @Test
    fun parseWebDavPropfindXml_parsesAndRejectsDoctype() {
        val xml = """
            <?xml version="1.0" encoding="utf-8"?>
            <d:multistatus xmlns:d="DAV:">
              <d:response>
                <d:href>/remote.php/dav/files/user/Photon/</d:href>
                <d:propstat><d:prop><d:resourcetype><d:collection/></d:resourcetype></d:prop></d:propstat>
              </d:response>
              <d:response>
                <d:href>/remote.php/dav/files/user/Photon/TOP2%20Logo.bmp</d:href>
                <d:propstat><d:prop><d:resourcetype/><d:getcontentlength>2048</d:getcontentlength></d:prop></d:propstat>
              </d:response>
            </d:multistatus>
        """.trimIndent()
        val list = CloudStorageClient.parseWebDavPropfindXml(xml, "https://nx.example/remote.php/dav/files/user/Photon/")
        assertEquals(1, list.size)
        assertEquals("TOP2 Logo.bmp", list[0].name)
        assertEquals(2048L, list[0].sizeBytes)

        var threw = false
        try {
            CloudStorageClient.parseWebDavPropfindXml("<!DOCTYPE x><d:multistatus/>", "/")
        } catch (_: SecurityException) {
            threw = true
        }
        assertTrue(threw)
    }

    @Test
    fun encodeBase64_matchesStandardVectors() {
        assertEquals("", CloudStorageClient.encodeBase64(ByteArray(0)))
        assertEquals("Zg==", CloudStorageClient.encodeBase64("f".toByteArray()))
        assertEquals("Zm8=", CloudStorageClient.encodeBase64("fo".toByteArray()))
        assertEquals("Zm9v", CloudStorageClient.encodeBase64("foo".toByteArray()))
        assertEquals("Zm9vYmFy", CloudStorageClient.encodeBase64("foobar".toByteArray()))
    }
}
