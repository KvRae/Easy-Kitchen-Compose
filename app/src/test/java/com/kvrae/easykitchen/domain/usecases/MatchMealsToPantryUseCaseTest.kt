package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.data.remote.dto.MealResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchMealsToPantryUseCaseTest {

    private val useCase = MatchMealsToPantryUseCase()

    private fun meal(id: String, vararg ingredients: String): MealResponse {
        val i = ingredients.toList() + List(20 - ingredients.size) { null }
        return MealResponse(
            idResponse = id, strArea = null, strCategory = null, strImageSource = null,
            strIngredient1 = i[0], strIngredient2 = i[1], strIngredient3 = i[2], strIngredient4 = i[3],
            strIngredient5 = i[4], strIngredient6 = i[5], strIngredient7 = i[6], strIngredient8 = i[7],
            strIngredient9 = i[8], strIngredient10 = i[9], strIngredient11 = i[10], strIngredient12 = i[11],
            strIngredient13 = i[12], strIngredient14 = i[13], strIngredient15 = i[14], strIngredient16 = i[15],
            strIngredient17 = i[16], strIngredient18 = i[17], strIngredient19 = i[18], strIngredient20 = i[19],
            strInstructions = null, strMeal = "Meal $id", strMealThumb = null,
            strMeasure1 = null, strMeasure2 = null, strMeasure3 = null, strMeasure4 = null, strMeasure5 = null,
            strMeasure6 = null, strMeasure7 = null, strMeasure8 = null, strMeasure9 = null, strMeasure10 = null,
            strMeasure11 = null, strMeasure12 = null, strMeasure13 = null, strMeasure14 = null, strMeasure15 = null,
            strMeasure16 = null, strMeasure17 = null, strMeasure18 = null, strMeasure19 = null, strMeasure20 = null,
            strSource = null, strYoutube = null,
        )
    }

    @Test
    fun `no ingredients gives empty result`() {
        assertTrue(useCase(listOf(meal("1", "Egg")), emptyList()).isEmpty)
    }

    @Test
    fun `meals are bucketed by how many ingredients are missing`() {
        val meals = listOf(
            meal("ready", "Eggs", "Butter", "Salt"),           // salt is a staple
            meal("one", "Egg", "Milk"),
            meal("two", "Chicken Breast", "Garlic", "Lemon"),
            meal("many", "Egg", "Flour", "Sugar", "Vanilla"),
            meal("none", "Beef", "Onion"),
        )

        val result = useCase(meals, listOf("Egg", "Butter", "Chicken"))

        assertEquals(listOf("ready"), result.readyToCook.map { it.meal.idResponse })
        assertEquals(listOf("one", "two"), result.almostThere.map { it.meal.idResponse })
        assertEquals(listOf("Milk"), result.almostThere[0].missing)
        assertEquals(listOf("Garlic", "Lemon"), result.almostThere[1].missing)
        assertEquals(listOf("many"), result.moreIdeas.map { it.meal.idResponse })
    }

    @Test
    fun `within a bucket meals using more of the pantry come first`() {
        val meals = listOf(
            meal("a", "Egg", "Milk"),
            meal("b", "Egg", "Butter", "Milk"),
        )

        val result = useCase(meals, listOf("Egg", "Butter"))

        assertEquals(listOf("b", "a"), result.almostThere.map { it.meal.idResponse })
    }
}
