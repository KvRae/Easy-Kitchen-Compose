package com.kvrae.easykitchen.domain.util

import com.kvrae.easykitchen.data.remote.dto.MealDetail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeShareTextTest {

    private val curry = MealDetail(
        id = "1", name = " Chicken Curry ", area = "Indian", category = "Chicken",
        ingredients = listOf("Chicken", "Onion", " ", "Garam masala"),
        measures = listOf("500g", "", "", "2 tsp"),
        youtube = "https://youtube.com/watch?v=x",
    )

    @Test
    fun `facts skip missing values and format time`() {
        assertEquals(listOf("45 min", "Easy", "520 kcal"), RecipeShareText.facts(45, "Easy", 520))
        assertEquals(listOf("1 h 30 min"), RecipeShareText.facts(90, " ", 0))
        assertEquals(listOf("2 h"), RecipeShareText.facts(120, null, null))
        assertTrue(RecipeShareText.facts(null, null, null).isEmpty())
    }

    @Test
    fun `ingredient lines pair measures and drop blanks`() {
        assertEquals(listOf("500g Chicken", "Onion", "2 tsp Garam masala"), RecipeShareText.ingredientLines(curry))
    }

    @Test
    fun `card trims title, builds subtitle and caps ingredients`() {
        val many = curry.copy(ingredients = (1..14).map { "Item$it" }, measures = emptyList(), area = "Unknown")
        val card = RecipeShareText.card(many, emptyList())
        assertEquals("Chicken Curry", card.title)
        assertEquals("Chicken", card.subtitle)
        assertEquals(RecipeShareText.MAX_CARD_INGREDIENTS, card.ingredients.size)
        assertEquals(4, card.moreIngredients)
    }

    @Test
    fun `card handles an almost empty meal`() {
        val card = RecipeShareText.card(MealDetail(), emptyList())
        assertEquals("A recipe", card.title)
        assertNull(card.subtitle)
        assertEquals(0, card.moreIngredients)
    }

    @Test
    fun `message lists everything and credits the app`() {
        val msg = RecipeShareText.message(curry, listOf("45 min"))
        assertTrue(msg.startsWith("Chicken Curry (Indian · Chicken)\n45 min\n"))
        assertTrue(msg.contains("• 500g Chicken\n• Onion\n• 2 tsp Garam masala\n"))
        assertTrue(msg.contains("Video: https://youtube.com/watch?v=x"))
        assertFalse(msg.contains("Recipe:"))
        assertTrue(msg.endsWith("Shared from Easy Kitchen"))
    }
}
