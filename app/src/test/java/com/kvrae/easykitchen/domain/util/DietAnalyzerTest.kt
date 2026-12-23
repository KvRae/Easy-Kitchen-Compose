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
    fun `allergens are found under less common names and with punctuation`() {
        fun has(flag: FoodFlag, vararg names: String) = names.forEach { assertTrue("$it: $flag", flag in flags(it)) }
        has(FoodFlag.EGGS, "Free-range Eggs, Beaten", "Aïoli", "Tartar sauce")
        has(FoodFlag.GLUTEN, "Sesame Seed Burger Buns", "Panko", "Ciabatta", "Hoisin Sauce", "Freekeh", "Vermicelli", "Flour, sifted")
        has(FoodFlag.DAIRY, "Béchamel", "White Chocolate", "Parmigiano-reggiano", "Curds/yogurt", "Butter beans and butter")
        has(FoodFlag.FISH, "barramundi", "Hake", "Cured anchovies", "Frozen Seafood mix")
        has(FoodFlag.SHELLFISH, "Frozen Seafood mix", "Fish/Oyster Sauce", "Crabmeat", "Terasi")
        has(FoodFlag.NUTS, "Coconut and almonds", "Hazlenuts", "Candlenut")
        has(FoodFlag.PEANUTS, "Ground Nut Oil")
        has(FoodFlag.SESAME, "Hummus")
        // Sausages and gelatine are usually pork unless they say otherwise
        has(FoodFlag.PORK, "Sausages", "Gelatine Leafs", "Mortadella", "Char siu")
        assertFalse(FoodFlag.PORK in flags("Beef Sausages"))
    }

    @Test
    fun `names that only sound like an allergen are not flagged`() {
        listOf(
            "Rice Stick Noodles", "Rice Vermicelli", "Cassava Flour", "Buckwheat flour", "Oyster Mushrooms", "Water Chestnut", "Egg Plants",
            "Beef tomatoes", "Gluten-free bread", "Vegan sausages", "Coconut",
        ).forEach { assertEquals(it, emptySet<FoodFlag>(), flags(it)) }
        assertEquals(setOf(FoodFlag.DAIRY), flags("Goats Cheese"))
        assertEquals(setOf(FoodFlag.EGGS), flags("Quail eggs"))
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
