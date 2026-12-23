package com.kvrae.easykitchen.domain.util

import com.kvrae.easykitchen.domain.model.Avoid
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.model.DietType
import com.kvrae.easykitchen.domain.model.FoodFlag
import com.kvrae.easykitchen.domain.usecases.CheckMealDietUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DietAnalyzerTest {

    private fun flags(name: String) = DietAnalyzer.flagsFor(name)

    @Test
    fun `detects common flags`() {
        assertEquals(setOf(FoodFlag.MEAT), flags("Chicken Breast"))
        assertEquals(setOf(FoodFlag.MEAT, FoodFlag.PORK), flags("Smoked Bacon"))
        assertEquals(setOf(FoodFlag.DAIRY), flags("Unsalted Butter"))
        assertEquals(setOf(FoodFlag.GLUTEN), flags("Plain Flour"))
        assertEquals(setOf(FoodFlag.SOY, FoodFlag.GLUTEN), flags("Soy Sauce"))
        assertEquals(setOf(FoodFlag.FISH), flags("Worcestershire Sauce"))
        assertEquals(setOf(FoodFlag.ALCOHOL), flags("Red Wine"))
        assertEquals(setOf(FoodFlag.EGGS), flags("Eggs"))
    }

    @Test
    fun `look-alike ingredients are not flagged`() {
        assertTrue(flags("Coconut Milk").isEmpty())
        assertTrue(flags("Peanut Butter") == setOf(FoodFlag.PEANUTS))
        assertTrue(flags("Butter Beans").isEmpty())
        assertTrue(flags("Eggplant").isEmpty())
        assertTrue(flags("Nutmeg").isEmpty())
        assertTrue(flags("Red Wine Vinegar").isEmpty())
        assertTrue(flags("Kidney Beans").isEmpty())
        assertTrue(flags("Ginger").isEmpty())
        assertTrue(flags("Vegetable Stock").isEmpty())
        assertTrue(flags("Rice Flour").isEmpty())
        assertTrue(flags("Cream of Tartar").isEmpty())
    }

    @Test
    fun `vegetarian allows dairy but not fish`() {
        val check = CheckMealDietUseCase()
        val veg = DietProfile(diet = DietType.VEGETARIAN)

        assertTrue(check(listOf("Paneer", "Spinach", "Garam Masala"), veg).isCompatible)
        val fish = check(listOf("Salmon", "Lemon"), veg)
        assertFalse(fish.isCompatible)
        assertEquals(listOf("Salmon"), fish.conflicts[FoodFlag.FISH])
    }

    @Test
    fun `vegan rejects dairy eggs and honey`() {
        val vegan = DietProfile(diet = DietType.VEGAN)
        val result = CheckMealDietUseCase()(listOf("Milk", "Egg", "Honey", "Oats"), vegan)
        assertEquals(setOf(FoodFlag.DAIRY, FoodFlag.EGGS, FoodFlag.HONEY), result.conflicts.keys)
    }

    @Test
    fun `pescatarian allows fish`() {
        val pesc = DietProfile(diet = DietType.PESCATARIAN)
        assertTrue(CheckMealDietUseCase()(listOf("Prawns", "Cod"), pesc).isCompatible)
        assertFalse(CheckMealDietUseCase()(listOf("Beef"), pesc).isCompatible)
    }

    @Test
    fun `avoid list adds to the diet`() {
        val profile = DietProfile(avoid = setOf(Avoid.PORK, Avoid.ALCOHOL))
        val check = CheckMealDietUseCase()
        assertTrue(check(listOf("Chicken", "Rice"), profile).isCompatible)
        assertFalse(check(listOf("Chorizo"), profile).isCompatible)
        assertFalse(check(listOf("Beef", "Red Wine"), profile).isCompatible)
        assertEquals("no pork, alcohol", profile.summary())
    }

    @Test
    fun `empty profile is inactive`() {
        assertFalse(DietProfile().isActive)
        assertTrue(DietProfile().excludedFlags.isEmpty())
    }
}
