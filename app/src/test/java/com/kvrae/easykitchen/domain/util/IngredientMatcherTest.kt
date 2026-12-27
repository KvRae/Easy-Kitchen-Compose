package com.kvrae.easykitchen.domain.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IngredientMatcherTest {
    @Test
    fun `whole word matches either way`() {
        assertTrue(IngredientMatcher.matches("Chicken", "Chicken Breast"))
        assertTrue(IngredientMatcher.matches("chicken breast", "Chicken"))
        assertTrue(IngredientMatcher.matches("  Olive  Oil ", "olive oil"))
    }

    @Test
    fun `partial words do not match`() {
        assertFalse(IngredientMatcher.matches("Egg", "Eggplant"))
        assertFalse(IngredientMatcher.matches("Oil", "Boiling water"))
    }

    @Test
    fun `simple plurals match`() {
        assertTrue(IngredientMatcher.matches("Eggs", "Egg"))
        assertTrue(IngredientMatcher.matches("Tomatoes", "tomato"))
        assertTrue(IngredientMatcher.matches("Onion", "Red Onions"))
    }

    @Test
    fun `staples are recognised`() {
        assertTrue(IngredientMatcher.isStaple(" Salt "))
        assertTrue(IngredientMatcher.isStaple("Water"))
        assertFalse(IngredientMatcher.isStaple("Butter"))
    }

    @Test
    fun `plain water is a staple, flavoured water is not`() {
        listOf("Warm Water", "ice-cold water", "Boiling water", "just-boiled water", "water as needed").forEach {
            assertTrue(it, IngredientMatcher.isStaple(it))
        }
        listOf("Rose Water", "orange blossom water", "soda water", "water chestnut", "meat stock or water", "Cold Milk").forEach {
            assertFalse(it, IngredientMatcher.isStaple(it))
        }
    }
}
