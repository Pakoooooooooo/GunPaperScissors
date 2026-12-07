package com.pamage.gunpaperscissors

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

object AppLanguage {
    const val PREFERENCE_KEY = "app_language"
    const val DEFAULT_LANGUAGE = "en"

    data class Language(val tag: String, val nativeName: String)

    val supportedLanguages = listOf(
        Language("en", "English"),
        Language("fr", "Français"),
        Language("es", "Español"),
        Language("de", "Deutsch"),
        Language("pt", "Português"),
        Language("ru", "Русский"),
        Language("uk", "Українська"),
        Language("hi", "हिन्दी"),
        Language("zh-CN", "简体中文"),
        Language("ar", "العربية"),
        Language("tr", "Türkçe"),
        Language("zh-HK", "繁體中文（香港）"),
        Language("te", "తెలుగు"),
        Language("id", "Bahasa Indonesia"),
        Language("pl", "Polski"),
        Language("ca", "Català"),
        Language("nl", "Nederlands"),
        Language("it", "Italiano"),
        Language("el", "Ελληνικά")
    )

    fun selectedLanguage(context: Context): String {
        val preferences = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val savedLanguage = preferences.getString(PREFERENCE_KEY, null)
        if (!savedLanguage.isNullOrBlank()) return savedLanguage

        val deviceLocale = context.resources.configuration.locales[0]
        val language = deviceLocale?.language.orEmpty()
        val deviceTag = deviceLocale?.toLanguageTag().orEmpty()
        return when {
            language == "yue" || deviceTag.equals("zh-HK", ignoreCase = true) ||
                deviceTag.equals("zh-TW", ignoreCase = true) ||
                deviceTag.equals("zh-MO", ignoreCase = true) -> "zh-HK"
            language == "zh" -> "zh-CN"
            supportedLanguages.any { it.tag.equals(language, ignoreCase = true) } -> language
            else -> DEFAULT_LANGUAGE
        }
    }

    fun wrap(context: Context): Context {
        val languageTag = selectedLanguage(context)
        val locale = Locale.forLanguageTag(languageTag)
        val configuration = Configuration(context.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        return context.createConfigurationContext(configuration)
    }
}
