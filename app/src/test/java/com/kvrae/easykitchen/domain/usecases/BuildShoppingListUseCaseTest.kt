package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.data.local.entity.PlannedMeal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildShoppingListUseCaseTest {

    private val useCase = BuildShoppingListUseCase()

    private fun meal(name: String, ingredients: List<String>, measures: List<String>) = PlannedMeal(
        date = "2026-12-14",
        slot = "DINNER",
        mealId = name,
        name = name,
        ingredients = ingredients,
        measures = measures,
    )

    @Test
    fun `empty plan gives empty list`() {
        assertTrue(useCase(emptyList(), emptySet()).isEmpty())
    }

    @Test
    fun `same ingredient across meals is merged case-insensitively`() {
        val result = useCase(
            listOf(
                meal("Curry", listOf("Onion", "Rice"), listOf("1", "2 cups")),
                meal("Soup", listOf(" onion ", "Carrot"), listOf("2", "3")),
            ),
            emptySet()
        )

        val onion = result.single { it.key == "onion" }
        assertEquals(listOf("1", "2"), onion.measures)
        assertEquals(listOf("Curry", "Soup"), onion.mealNames)
        assertEquals(3, result.size)
    }

    @Test
    fun `blank ingredients and measures are skipped`() {
        val result = useCase(listOf(meal("Toast", listOf("Bread", "  "), listOf(""))), emptySet())

        assertEquals(1, result.size)
        assertTrue(result.single().measures.isEmpty())
    }

    @Test
    fun `checked items are flagged and sorted last`() {
        val result = useCase(
            listOf(meal("Pasta", listOf("Basil", "Garlic", "Tomato"), emptyList())),
            setOf("basil")
        )

        assertEquals(listOf("garlic", "tomato", "basil"), result.map { it.key })
        assertTrue(result.last().isChecked)
        assertFalse(result.first().isChecked)
    }

    @Test
    fun `same meal planned twice lists it once per ingredient`() {
        val pasta = meal("Pasta", listOf("Garlic"), listOf("2 cloves"))
        val result = useCase(listOf(pasta, pasta.copy(slot = "LUNCH")), emptySet())

        assertEquals(listOf("2 cloves", "2 cloves"), result.single().measures)
        assertEquals(listOf("Pasta"), result.single().mealNames)
    }
}
