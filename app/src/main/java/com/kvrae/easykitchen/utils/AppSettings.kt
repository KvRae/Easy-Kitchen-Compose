package com.kvrae.easykitchen.utils

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.kvrae.easykitchen.R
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

    /**
     * The name shown in the language picker. Languages keep their own name (so anyone can find
     * theirs); only "System default" follows the app language.
     */
    @Composable
    fun displayName(): String = if (this == SYSTEM) stringResource(R.string.shell_language_system) else label

    /** Switches the app's language; AppCompat stores it and MainActivity redraws the screens. */
    fun apply() {
        AppCompatDelegate.setApplicationLocales(
            if (tag == null) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag)
        )
    }
}
