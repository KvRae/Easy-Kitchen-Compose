package com.kvrae.easykitchen.domain.util

/** A number as people type it: with a comma or a point, and in any digits (Arabic keyboards give ٠-٩). */
fun String.toTypedNumber(): Double? = trim()
    .map { char ->
        when {
            char.isDigit() -> Character.digit(char, 10).digitToChar()
            char == ',' || char == '٫' -> '.'
            else -> char
        }
    }
    .joinToString("")
    .takeIf { text -> text.any { it.isDigit() } && text.all { it.isDigit() || it == '.' } }
    ?.toDoubleOrNull()
