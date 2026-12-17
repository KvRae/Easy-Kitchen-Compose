package com.kvrae.easykitchen.utils

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/** How the app picks light or dark colours. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Languages the app is translated into; [tag] is null for "follow the phone". */
enum class AppLanguage(val tag: String?, val label: String) {
    SYSTEM(null, "System default"),
    ENGLISH("en", "English"),
    FRENCH("fr", "Français"),
    ARABIC("ar", "العربية");

    companion object {
        /** The language chosen in the app, read from AppCompat's per-app locale. */
        fun current(): AppLanguage {
            val tag = AppCompatDelegate.getApplicationLocales().get(0)?.language
            return entries.firstOrNull { it.tag != null && it.tag == tag } ?: SYSTEM
        }
    }

    /** Switches the app's language; AppCompat stores it and recreates the screen. */
    fun apply() {
        AppCompatDelegate.setApplicationLocales(
            if (tag == null) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag)
        )
    }
}
