package com.example

import com.example.library.GitHubLibraryManager
import com.example.library.LibraryCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubLibraryManagerTest {

    @Test
    fun pairFolderEntries_matchesBmpWithCompanionPhotoCaseInsensitive() {
        val sampleJson = """
            [
              {"type":"file","name":"README.md","sha":"r1","size":200,"download_url":"https://raw.example/SDI/README.md"},
              {"type":"file","name":"Top_Deportivo.BMP","sha":"b1","size":245760,"download_url":"https://raw.example/SDI/Top_Deportivo.BMP"},
              {"type":"file","name":"top_deportivo.jpg","sha":"p1","size":48120,"download_url":"https://raw.example/SDI/top_deportivo.jpg"},
              {"type":"file","name":"basico_solo.bmp","sha":"b2","size":65536,"download_url":"https://raw.example/SDI/basico_solo.bmp"},
              {"type":"file","name":"foto_huerfana.png","sha":"o1","size":12345,"download_url":"https://raw.example/SDI/foto_huerfana.png"},
              {"type":"dir","name":"sub","sha":"d1","size":0,"download_url":null}
            ]
        """.trimIndent()

        val items = GitHubLibraryManager.pairFolderEntries(LibraryCategory.SDI, sampleJson)

        assertEquals("Solo deben listarse los 2 archivos .bmp reales", 2, items.size)

        // Primero aparece el que tiene foto asociada
        val paired = items[0]
        assertEquals("Top_Deportivo.BMP", paired.bmpFileName)
        assertEquals("top_deportivo.jpg", paired.previewFileName)
        assertTrue(paired.hasCompanionPhoto)
        assertFalse(paired.cardThumbIsBmp)
        assertEquals("https://raw.example/SDI/top_deportivo.jpg", paired.cardThumbUrl)
        assertEquals("https://raw.example/SDI/Top_Deportivo.BMP", paired.bmpDownloadUrl)

        // Segundo aparece el BMP sin foto acompañante (usa el propio BMP como portada)
        val solo = items[1]
        assertEquals("basico_solo.bmp", solo.bmpFileName)
        assertNull(solo.previewFileName)
        assertFalse(solo.hasCompanionPhoto)
        assertTrue(solo.cardThumbIsBmp)
        assertEquals("https://raw.example/SDI/basico_solo.bmp", solo.cardThumbUrl)
    }
}
