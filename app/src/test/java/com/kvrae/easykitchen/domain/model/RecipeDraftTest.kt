package com.kvrae.easykitchen.domain.model

import com.kvrae.easykitchen.data.remote.dto.SharedIngredient
import com.kvrae.easykitchen.data.remote.dto.SharedRecipe
import com.kvrae.easykitchen.domain.model.RecipeDraft.Missing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeDraftTest {
    private val full = RecipeDraft(
        name = " Lablabi ",
        ingredients = listOf(IngredientLine(0, " Chickpeas ", " 500 g "), IngredientLine(1)),
        steps = listOf(StepLine(0, "Boil."), StepLine(1, "  ")),
    )

    @Test
    fun `empty lines are not sent`() {
        val request = full.toRequest("en")
        assertEquals("Lablabi", request.name)
        assertEquals(listOf(SharedIngredient("Chickpeas", "500 g")), request.ingredients)
        assertEquals(listOf("Boil."), request.steps)
        assertNull(request.servings)
        assertTrue(full.missing.isEmpty())
    }

    @Test
    fun `says what is missing`() {
        assertEquals(setOf(Missing.NAME, Missing.INGREDIENTS, Missing.STEPS), RecipeDraft().missing)
        assertTrue(RecipeDraft().isBlank)
        // The amount would be lost without the ingredient's name
        assertEquals(setOf(Missing.INGREDIENTS), full.withIngredient(IngredientLine(1, "", "2 tsp")).missing)
    }

    @Test
    fun `lines keep their id when others are removed or added`() {
        val changed = full.removeIngredient(0).addIngredient()
        assertEquals(listOf(1, 2), changed.ingredients.map { it.id })
        assertEquals("Eggs", changed.withIngredient(IngredientLine(2, "Eggs")).ingredients.last().name)
        assertEquals(listOf(0), full.removeStep(1).steps.map { it.id })
        assertEquals(listOf(0), full.copy(steps = emptyList()).addStep().steps.map { it.id })
    }

    @Test
    fun `stops at the limits of the server`() {
        var draft = RecipeDraft()
        repeat(50) { draft = draft.addIngredient().addStep() }
        assertEquals(20, draft.ingredients.size)
        assertEquals(30, draft.steps.size)
        assertFalse(draft.canAddIngredient)
    }

    @Test
    fun `numbers are 0-9 whatever the keyboard, and never too large`() {
        assertEquals("45", RecipeDraft.number("٤٥", 2880))
        assertEquals("50", RecipeDraft.number("999999999999", 50))
        assertEquals("", RecipeDraft.number("0", 50))
        assertEquals("", RecipeDraft.number("abc", 50))
        assertEquals("12", RecipeDraft.number("1-2", 50))
    }

    @Test
    fun `a refused recipe comes back complete`() {
        val draft = RecipeDraft.from(
            SharedRecipe("id1", "Brik", ingredients = listOf(SharedIngredient("Egg", "1")), steps = listOf("Fry."), servings = 2)
        )
        assertEquals("id1", draft.replaces)
        assertEquals(2, draft.toRequest("fr").servings)
        assertEquals(listOf("Fry."), draft.toRequest("fr").steps)
    }
}
