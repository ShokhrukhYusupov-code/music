package com.shokhrukhyusupov.music.core.locale

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import com.shokhrukhyusupov.music.domain.model.AppLanguage
import java.util.Locale
import androidx.core.content.edit

object AppLanguageManager {

    private const val PREFS_NAME = "app_language_prefs"
    private const val KEY_LANGUAGE = "selected_language"

    fun saveLanguage(context: Context, language: AppLanguage) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit {
                putString(KEY_LANGUAGE, language.name)
            }
    }

    fun readSavedLanguageSync(context: Context): AppLanguage {
        if (Build.VERSION.SDK_INT >= 33) {
            val locales = context.getSystemService(LocaleManager::class.java).applicationLocales
            if (locales.isEmpty) return AppLanguage.SYSTEM
            return when (locales.get(0)?.language) {
                "ru" -> AppLanguage.RUSSIAN
                "en" -> AppLanguage.ENGLISH
                "uz" -> AppLanguage.UZBEK
                else -> AppLanguage.SYSTEM
            }
        }
        val rawName = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, AppLanguage.SYSTEM.name)
        return runCatching { AppLanguage.valueOf(rawName ?: AppLanguage.SYSTEM.name) }
            .getOrDefault(AppLanguage.SYSTEM)
    }

    fun apply(context: Context, language: AppLanguage) {
        saveLanguage(context, language)

        val tag = when (language) {
            AppLanguage.SYSTEM -> ""
            AppLanguage.RUSSIAN -> "ru"
            AppLanguage.ENGLISH -> "en"
            AppLanguage.UZBEK -> "uz"
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            val currentTags = localeManager.applicationLocales.toLanguageTags()
            if (currentTags != tag) {
                localeManager.applicationLocales = if (tag.isEmpty()) {
                    LocaleList.getEmptyLocaleList()
                } else {
                    LocaleList.forLanguageTags(tag)
                }
            }
        }
    }

    fun wrapContext(context: Context, language: AppLanguage): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU || language == AppLanguage.SYSTEM) {
            return context
        }

        val tag = when (language) {
            AppLanguage.RUSSIAN -> "ru"
            AppLanguage.ENGLISH -> "en"
            AppLanguage.UZBEK -> "uz"
            AppLanguage.SYSTEM -> return context
        }

        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)

        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }
}
