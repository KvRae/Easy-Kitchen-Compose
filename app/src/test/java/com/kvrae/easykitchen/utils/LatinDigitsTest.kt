package com.kvrae.easykitchen.utils

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class LatinDigitsTest {
    @Test
    fun `Arabic keeps its language but formats numbers with 0-9`() {
        val arabic = Locale.forLanguageTag("ar-EG").withLatinDigits()
        assertEquals("ar", arabic.language)
        assertEquals("EG", arabic.country)
        assertEquals("1:05", String.format(arabic, "%d:%02d", 1, 5))
        assertEquals(Locale.FRENCH, Locale.FRENCH.withLatinDigits())
    }

    @Test
    fun `digits in answers are replaced and the rest is kept`() {
        assertEquals("اخبز 25 دقيقة على 180", "اخبز ٢٥ دقيقة على ۱۸۰".withLatinDigits())
        assertEquals("Bake 25 min", "Bake 25 min".withLatinDigits())
    }
}
