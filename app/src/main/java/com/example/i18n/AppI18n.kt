package com.example.i18n

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import java.util.Locale

/**
 * Idiomas soportados por Photon BMP, seleccionados para los principales polos textiles
 * Santoni / tejido circular del mundo (incluyendo África anglófona, francófona, lusófona y árabe).
 */
enum class AppLanguage(
    val code: String,
    val localeTag: String,
    val nativeName: String,
    val flag: String,
    val isRtl: Boolean = false,
) {
    SYSTEM("system", "", "Automático (Sistema)", "🌐", false),
    ES("es", "es", "Español", "🇪🇸", false),
    EN("en", "en", "English", "🇬🇧", false),
    FR("fr", "fr", "Français", "🇫🇷", false),
    PT("pt", "pt", "Português", "🇧🇷", false),
    IT("it", "it", "Italiano", "🇮🇹", false),
    TR("tr", "tr", "Türkçe", "🇹🇷", false),
    AR("ar", "ar", "العربية", "🇪🇬", true),
    UR("ur", "ur", "اردو", "🇵🇰", true),
    ZH("zh", "zh", "中文 (简体)", "🇨🇳", false);

    companion object {
        val SELECTABLE: List<AppLanguage> = entries

        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SYSTEM

        fun resolveEffective(selected: AppLanguage, systemLocale: Locale = Locale.getDefault()): AppLanguage {
            if (selected != SYSTEM) return selected
            return when (systemLocale.language.lowercase(Locale.ROOT)) {
                "es" -> ES
                "fr" -> FR
                "pt" -> PT
                "it" -> IT
                "tr" -> TR
                "ar" -> AR
                "ur" -> UR
                "zh" -> ZH
                "en" -> EN
                else -> EN // Fallback internacional más universal para equipos de capacitación
            }
        }
    }
}

object LanguagePreferences {
    private const val PREFS_NAME = "photon_language_prefs"
    private const val KEY_LANG = "selected_language_code"

    fun load(context: Context): AppLanguage {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return AppLanguage.fromCode(prefs.getString(KEY_LANG, AppLanguage.SYSTEM.code))
    }

    fun save(context: Context, language: AppLanguage) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANG, language.code)
            .apply()
    }

    fun createLocalizedContext(base: Context, effective: AppLanguage): Context {
        val tag = effective.localeTag.ifBlank { "es" }
        val locale = Locale.forLanguageTag(tag)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }
}

val LocalAppLanguage = compositionLocalOf { AppLanguage.ES }
val LocalLocalizedContext = compositionLocalOf<Context?> { null }

/**
 * Traduce un literal español de la UI al idioma activo instantáneamente (reactivo en Compose).
 */
@Composable
fun tr(esText: String): String {
    val lang = LocalAppLanguage.current
    return AppTranslations.translate(esText, lang)
}

/**
 * Resuelve un recurso Android `R.string.*` respetando el idioma elegido dentro de la app
 * en tiempo real (sin reiniciar la Activity ni perder el diseño abierto).
 */
@Composable
fun str(@StringRes resId: Int, vararg formatArgs: Any): String {
    val localized = LocalLocalizedContext.current
    val ctx = localized ?: androidx.compose.ui.platform.LocalContext.current
    return if (formatArgs.isEmpty()) {
        ctx.getString(resId)
    } else {
        ctx.getString(resId, *formatArgs)
    }
}
