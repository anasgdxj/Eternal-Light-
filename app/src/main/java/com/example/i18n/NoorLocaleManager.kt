package com.example.i18n

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * App-level locale persistence and configuration for phones and Android TV.
 * An empty language tag means "follow the device language".
 */
object NoorLocaleManager {
    const val SYSTEM_LANGUAGE = "system"

    data class SupportedLanguage(
        val tag: String,
        val nativeName: String,
        val englishName: String
    )

    val supportedLanguages = listOf(
        SupportedLanguage("ar", "العربية", "Arabic"),
        SupportedLanguage("tr", "Türkçe", "Turkish"),
        SupportedLanguage("en", "English", "English"),
        SupportedLanguage("de", "Deutsch", "German"),
        SupportedLanguage("fr", "Français", "French"),
        SupportedLanguage("id", "Bahasa Indonesia", "Indonesian"),
        SupportedLanguage("ur", "اردو", "Urdu")
    )

    private const val PREFS_NAME = "noor_language_preferences"
    private const val KEY_LANGUAGE = "selected_language"

    fun getSelectedLanguage(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, SYSTEM_LANGUAGE)
            ?.takeIf { selected -> selected == SYSTEM_LANGUAGE || supportedLanguages.any { it.tag == selected } }
            ?: SYSTEM_LANGUAGE

    fun setLanguage(context: Context, languageTag: String) {
        val safeTag = languageTag.takeIf { candidate ->
            candidate == SYSTEM_LANGUAGE || supportedLanguages.any { it.tag == candidate }
        } ?: SYSTEM_LANGUAGE
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, safeTag)
            .apply()
    }

    fun wrapContext(context: Context): Context {
        val selected = getSelectedLanguage(context)
        if (selected == SYSTEM_LANGUAGE) return context

        val locale = Locale.forLanguageTag(selected)
        Locale.setDefault(locale)
        val configuration = Configuration(context.resources.configuration)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            configuration.setLocales(LocaleList(locale))
        } else {
            @Suppress("DEPRECATION")
            configuration.locale = locale
        }
        configuration.setLayoutDirection(locale)
        return context.createConfigurationContext(configuration)
    }

    fun isRtl(context: Context): Boolean {
        val selected = getSelectedLanguage(context)
        val locale = if (selected == SYSTEM_LANGUAGE) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                context.resources.configuration.locales[0] ?: Locale.getDefault()
            } else {
                @Suppress("DEPRECATION")
                context.resources.configuration.locale ?: Locale.getDefault()
            }
        } else {
            Locale.forLanguageTag(selected)
        }
        return when (locale.language) {
            "ar", "ur", "fa", "he", "ps", "sd" -> true
            else -> false
        }
    }

    fun languageDisplayName(tag: String): String =
        supportedLanguages.firstOrNull { it.tag == tag }?.nativeName ?: "لغة الجهاز"
}
