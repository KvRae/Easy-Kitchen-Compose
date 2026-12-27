package com.kvrae.easykitchen.utils

import java.util.Locale

/**
 * The app always shows 0-9, also in Arabic, where Android would use ٠-٩ by default. The locale
 * keeps its language and region and only asks for Latin digits, so formatted numbers, dates and
 * string resources all follow.
 */
fun Locale.withLatinDigits(): Locale =
    if (language == "ar") Locale.Builder().setLocale(this).setUnicodeLocaleKeyword("nu", "latn").build() else this

/** For text that isn't formatted by the app, such as the AI chef's answers. */
fun String.withLatinDigits(): String =
    if (none { it in '٠'..'٩' || it in '۰'..'۹' }) this
    else map {
        when (it) {
            in '٠'..'٩' -> '0' + (it - '٠')
            in '۰'..'۹' -> '0' + (it - '۰')
            else -> it
        }
    }.joinToString("")
