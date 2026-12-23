package com.kvrae.easykitchen.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NutritionTest {
    @Test
    fun `energy shares count 4 kcal for protein and carbs and 9 for fat`() {
        val (protein, carbs, fat) = Nutrition(protein = 10.0, carbs = 5.0, fat = 20.0 / 9).energyShares()!!
        assertEquals(0.5f, protein, 0.001f)
        assertEquals(0.25f, carbs, 0.001f)
        assertEquals(0.25f, fat, 0.001f)
        assertNull(Nutrition(calories = 0.0).energyShares())
    }
}
