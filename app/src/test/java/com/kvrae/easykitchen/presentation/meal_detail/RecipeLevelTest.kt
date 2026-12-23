package com.kvrae.easykitchen.presentation.meal_detail

import com.kvrae.easykitchen.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecipeLevelTest {
    @Test
    fun `every level from the server has a translated name`() {
        assertEquals(R.string.recipes_level_easy, recipeLevelRes("Easy"))
        assertEquals(R.string.recipes_level_medium, recipeLevelRes("Medium"))
        assertEquals(R.string.recipes_level_hard, recipeLevelRes("Hard"))
    }

    @Test
    fun `an unknown level is left out rather than shown in English`() {
        assertNull(recipeLevelRes(null))
        assertNull(recipeLevelRes("Expert"))
    }
}
