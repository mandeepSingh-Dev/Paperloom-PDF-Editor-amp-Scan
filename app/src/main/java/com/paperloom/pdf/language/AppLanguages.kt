/** App-scoped locale preferences on Android 13+ and a legacy activity context wrapper. */
package com.paperloom.pdf.language

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList

/** Supported app language choices. An empty tag follows the system language. */
internal enum class AppLanguage(val tag: String) { System(""), English("en"), Hindi("hi") }

/** Uses the system's per-app language setting where available. */
internal object AppLanguages {
    /** Returns the current explicit language choice. */
    fun selected(context: Context): AppLanguage {
        val tag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java)?.applicationLocales?.get(0)?.language
        } else {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "")
        }
        return AppLanguage.entries.firstOrNull { it.tag == tag } ?: AppLanguage.System
    }

    /** Saves the app preference. Returns true when the activity must recreate on older Android. */
    fun select(context: Context, language: AppLanguage): Boolean {
        if (selected(context) == language) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java)?.applicationLocales =
                LocaleList.forLanguageTags(language.tag)
            return false
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, language.tag).apply()
        return true
    }

    /** Applies the chosen app language to a base context on Android 9–12. */
    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
        val language = selected(base)
        if (language == AppLanguage.System) return base
        val config = Configuration(base.resources.configuration).apply {
            setLocales(LocaleList.forLanguageTags(language.tag))
        }
        return base.createConfigurationContext(config)
    }

    private const val PREFS = "app-language"
    private const val KEY = "tag"
}
