package com.example

import com.example.i18n.AppLanguage
import com.example.i18n.AppTranslations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class AppI18nTest {

    @Test
    fun `system locale resolves supported textile languages and falls back to English`() {
        assertEquals(AppLanguage.FR, AppLanguage.resolveEffective(AppLanguage.SYSTEM, Locale.FRENCH))
        assertEquals(AppLanguage.AR, AppLanguage.resolveEffective(AppLanguage.SYSTEM, Locale.forLanguageTag("ar-EG")))
        assertEquals(AppLanguage.TR, AppLanguage.resolveEffective(AppLanguage.SYSTEM, Locale.forLanguageTag("tr-TR")))
        assertEquals(AppLanguage.PT, AppLanguage.resolveEffective(AppLanguage.SYSTEM, Locale.forLanguageTag("pt-BR")))
        assertEquals(AppLanguage.IT, AppLanguage.resolveEffective(AppLanguage.SYSTEM, Locale.ITALIAN))
        assertEquals(AppLanguage.ZH, AppLanguage.resolveEffective(AppLanguage.SYSTEM, Locale.SIMPLIFIED_CHINESE))
        assertEquals(AppLanguage.UR, AppLanguage.resolveEffective(AppLanguage.SYSTEM, Locale.forLanguageTag("ur-PK")))
        assertEquals(AppLanguage.ES, AppLanguage.resolveEffective(AppLanguage.SYSTEM, Locale.forLanguageTag("es-MX")))
        // Swahili / Amharic / other locales fall back cleanly to English
        assertEquals(AppLanguage.EN, AppLanguage.resolveEffective(AppLanguage.SYSTEM, Locale.forLanguageTag("sw-KE")))
    }

    @Test
    fun `arabic enables RTL and all non-spanish languages translate core terms`() {
        assertTrue(AppLanguage.AR.isRtl)
        assertTrue(AppLanguage.UR.isRtl)
        assertFalse(AppLanguage.FR.isRtl)
        assertFalse(AppLanguage.EN.isRtl)

        val coreKeys = listOf(
            "Dibujar",
            "Figuras",
            "Vectorizar",
            "Suavizado",
            "Exportar SVG",
            "Guardar",
            "Actualizar",
        )
        val targetLangs = listOf(
            AppLanguage.EN,
            AppLanguage.FR,
            AppLanguage.PT,
            AppLanguage.IT,
            AppLanguage.TR,
            AppLanguage.AR,
            AppLanguage.UR,
            AppLanguage.ZH,
        )
        for (lang in targetLangs) {
            for (key in coreKeys) {
                val translated = AppTranslations.translate(key, lang)
                assertTrue("Translation blank for $key in $lang", translated.isNotBlank())
                if (key == "Dibujar" || key == "Suavizado" || key == "Guardar") {
                    assertNotEquals("Expected non-Spanish translation for $key in $lang", key, translated)
                }
            }
        }
    }

    @Test
    fun `dynamic patterns and palette colors translate cleanly`() {
        assertEquals("3 active layers", AppTranslations.translate("3 capas activas", AppLanguage.EN))
        assertEquals("3 calques actifs", AppTranslations.translate("3 capas activas", AppLanguage.FR))
        assertEquals("3 فعال لیئرز", AppTranslations.translate("3 capas activas", AppLanguage.UR))
        assertEquals("Apply contour (42 px)", AppTranslations.translate("Aplicar contorno (42 px)", AppLanguage.EN))
        assertEquals("Red", AppTranslations.translateColorName("Rojo", AppLanguage.EN))
        assertEquals("Rouge", AppTranslations.translateColorName("Rojo", AppLanguage.FR))
        assertEquals("أحمر", AppTranslations.translateColorName("Rojo", AppLanguage.AR))
        assertEquals("لال", AppTranslations.translateColorName("Rojo", AppLanguage.UR))
    }

    @Test
    fun `curve join overlays and dynamic studio toasts translate across all 8 non-spanish languages`() {
        val targetLangs = listOf(
            AppLanguage.EN,
            AppLanguage.FR,
            AppLanguage.PT,
            AppLanguage.IT,
            AppLanguage.TR,
            AppLanguage.AR,
            AppLanguage.UR,
            AppLanguage.ZH,
        )
        val criticalMessages = listOf(
            "Punto unido fijo · Ajusta el centro o el otro extremo (o anula unión)",
            "Unión fija · Anular",
            "Confirmar unión",
            "Unión con trazo #21",
            "Lienzo recortado a 168×220 px",
            "Dentado limpiado: 15 px corregidos",
            "Enviar versión PC (Windows .exe)",
            "CORTE (transp.)",
        )
        for (lang in targetLangs) {
            for (msg in criticalMessages) {
                val out = AppTranslations.translate(msg, lang)
                assertTrue("Empty translation for '$msg' in $lang", out.isNotBlank())
                assertNotEquals("Untranslated Spanish leak for '$msg' in $lang", msg, out)
            }
        }
    }
}
