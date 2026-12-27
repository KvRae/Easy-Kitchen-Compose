package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.data.local.entity.PlannedMeal
import com.kvrae.easykitchen.data.local.entity.ShoppingExtra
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

class BuildShoppingListWithPantryTest {
    private val useCase = BuildShoppingListUseCase()

    @Test
    fun `hand-added items merge with plan items and keep their recipe`() {
        val planned = PlannedMeal(
            date = "2026-12-14", slot = "DINNER", mealId = "1", name = "Curry",
            ingredients = listOf("Garlic"), measures = listOf("2 cloves")
        )
        val result = useCase(
            plannedMeals = listOf(planned),
            checkedKeys = emptySet(),
            extras = listOf(
                ShoppingExtra("garlic", "garlic", "Pasta"),
                ShoppingExtra("lemon", "Lemon", "Pasta"),
            ),
        )

        val garlic = result.single { it.key == "garlic" }
        assertEquals(listOf("Curry", "Pasta"), garlic.mealNames)
        assertTrue(garlic.isExtra)
        assertTrue(result.single { it.key == "lemon" }.isExtra)
    }

    @Test
    fun `items covered by the pantry are flagged and sorted after items to buy`() {
        val planned = PlannedMeal(
            date = "2026-12-14", slot = "DINNER", mealId = "1", name = "Stir fry",
            ingredients = listOf("Chicken Breast", "Soy Sauce")
        )
        val result = useCase(listOf(planned), emptySet(), pantryNames = listOf("Chicken"))

        assertEquals(listOf("soy sauce", "chicken breast"), result.map { it.key })
        assertTrue(result.last().inPantry)
        assertFalse(result.first().inPantry)
    }

    @Test
    fun `plain water is only on the list when added by hand`() {
        val bread = PlannedMeal(
            date = "2026-12-14", slot = "DINNER", mealId = "1", name = "Bread",
            ingredients = listOf("Warm Water", "Rose Water", "Flour"), measures = listOf("100 ml", "1 tsp", "1 kg")
        )
        assertEquals(listOf("Flour", "Rose Water"), useCase(listOf(bread), emptySet()).map { it.name })
        assertEquals(listOf("Water"), useCase(emptyList(), emptySet(), listOf(ShoppingExtra("water", "water"))).map { it.name })
    }
}
