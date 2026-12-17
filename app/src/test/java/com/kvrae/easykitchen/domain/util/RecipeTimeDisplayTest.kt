package com.kvrae.easykitchen.domain.util

import com.kvrae.easykitchen.domain.util.RecipeTimeDisplay.Display
import com.kvrae.easykitchen.domain.util.RecipeTimeDisplay.Kind
import com.kvrae.easykitchen.domain.util.RecipeTimeDisplay.Note
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecipeTimeDisplayTest {

    @Test
    fun `normal recipes show the total`() {
        assertEquals(Display(45, Kind.TOTAL, null), RecipeTimeDisplay.of(45, 15, 30))
        assertEquals(Display(90, Kind.TOTAL, null), RecipeTimeDisplay.of(90, null, null))
    }

    @Test
    fun `long totals show hands-on time with a note`() {
        assertEquals(Display(60, Kind.HANDS_ON, Note.IncludesResting(1500)), RecipeTimeDisplay.of(1500, 20, 40))
    }

    @Test
    fun `very long totals without a breakdown are flagged as waiting`() {
        assertEquals(Display(1500, Kind.TOTAL, Note.MostlyWaiting), RecipeTimeDisplay.of(1500, null, null))
    }

    @Test
    fun `falls back to prep plus cook, or nothing`() {
        assertEquals(Display(35, Kind.TOTAL, null), RecipeTimeDisplay.of(null, 10, 25))
        assertNull(RecipeTimeDisplay.of(null, null, null))
        assertNull(RecipeTimeDisplay.of(0, 0, 0))
    }
}
