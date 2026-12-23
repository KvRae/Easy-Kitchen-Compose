package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.data.local.entity.CookLog
import com.kvrae.easykitchen.data.local.entity.FoodLog
import com.kvrae.easykitchen.data.local.entity.RecipeInfo
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.domain.model.Avoid
import com.kvrae.easykitchen.domain.model.BodyGoal
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.model.DietType
import com.kvrae.easykitchen.domain.model.EatingTime
import com.kvrae.easykitchen.domain.model.NutritionTargets
import com.kvrae.easykitchen.domain.model.SuggestionReason
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SuggestMealsUseCaseTest {
    private val suggest = SuggestMealsUseCase(CheckMealDietUseCase())
    private val today = LocalDate.parse("2026-12-23")
    private val targets = NutritionTargets(calories = 2000.0, protein = 120.0, carbs = 230.0, fat = 65.0, fibre = 28.0)
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    private val meals = mutableListOf<MealResponse>()
    private val infos = mutableListOf<RecipeInfo>()

    private fun recipe(id: String, category: String, kcal: Int, protein: Double?, ingredient: String = "Rice") {
        meals += json.decodeFromString(MealResponse.serializer(), """{"_id":"$id","strMeal":"$id","strCategory":"$category","strArea":"$id","strIngredient1":"$ingredient"}""")
        infos += RecipeInfo(id, 30, 10, 20, "Easy", 4, kcal, 1, 0, protein = protein, carbs = 10.0, fat = 10.0, fibre = 2.0, sugar = 1.0)
    }

    private fun eaten(time: EatingTime, kcal: Double, mealId: String? = null, date: LocalDate = today) =
        FoodLog(date = date.toString(), time = time.name, name = "x", mealId = mealId, calories = kcal, protein = 10.0, carbs = 10.0, fat = 5.0)

    private fun ids(hour: Int = 12, goal: BodyGoal = BodyGoal.MAINTAIN, likes: FoodPreferences = FoodPreferences(), food: List<FoodLog> = emptyList()) =
        suggest(meals, infos, targets, goal, likes, food, today, hour).meals.map { it.meal.idResponse }

    @Test
    fun `allergies and diet always rule a recipe out, even one the user liked`() {
        recipe("prawns", "Seafood", 650, 40.0, "Prawns")
        recipe("beef", "Beef", 650, 40.0, "Beef")
        recipe("beans", "Vegan", 650, 25.0, "Kidney Beans")
        val liked = listOf(CookLog(mealId = "prawns", mealName = "prawns", cookedOn = "2026-12-01", rating = 5))

        assertFalse("prawns" in ids(likes = FoodPreferences(DietProfile(avoid = setOf(Avoid.SHELLFISH)), liked, setOf("prawns"))))
        assertEquals(listOf("beans"), ids(likes = FoodPreferences(DietProfile(DietType.VEGAN), liked)))
    }

    @Test
    fun `the meal fits its part of the day and what is left`() {
        recipe("eggs", "Breakfast", 480, 25.0)
        recipe("stew", "Beef", 700, 40.0)
        recipe("huge", "Beef", 1600, 90.0)
        recipe("sauce", "Side", 700, 40.0)
        recipe("cake", "Dessert", 700, 40.0)
        assertEquals(listOf("eggs"), ids(hour = 8))
        assertEquals(listOf("stew"), ids(hour = 12))
        // Lunch has been eaten, so it's dinner that comes next
        val afterLunch = suggest(meals, infos, targets, BodyGoal.MAINTAIN, FoodPreferences(), listOf(eaten(EatingTime.LUNCH, 700.0)), today, 13)
        assertEquals(EatingTime.DINNER, afterLunch.time)
    }

    @Test
    fun `building muscle puts protein first`() {
        recipe("pasta", "Pasta", 690, 12.0)
        recipe("chicken", "Chicken", 640, 55.0)
        val found = suggest(meals, infos, targets, BodyGoal.BUILD_MUSCLE, FoodPreferences(), emptyList(), today, 12).meals
        assertEquals("chicken", found.first().meal.idResponse)
        assertEquals(SuggestionReason.HIGH_PROTEIN, found.first().reason)
    }

    @Test
    fun `likes move up, dislikes and recent meals are left out`() {
        recipe("a", "Beef", 690, 30.0)
        recipe("b", "Lamb", 690, 30.0)
        recipe("bad", "Pork", 690, 30.0)
        recipe("yesterday", "Goat", 690, 30.0)
        val cooked = listOf(
            CookLog(mealId = "b", mealName = "b", cookedOn = "2026-12-01", rating = 5),
            CookLog(mealId = "bad", mealName = "bad", cookedOn = "2026-12-01", rating = 1),
        )
        val food = listOf(eaten(EatingTime.DINNER, 690.0, "yesterday", today.minusDays(1)))
        assertEquals(listOf("b", "a"), ids(likes = FoodPreferences(cooked = cooked), food = food))
    }

    @Test
    fun `once the target is reached only light ideas are left`() {
        recipe("salad", "Vegan", 120, 5.0)
        recipe("fruit", "Dessert", 90, 1.0)
        recipe("cake", "Dessert", 450, 5.0)
        val food = listOf(eaten(EatingTime.LUNCH, 1000.0), eaten(EatingTime.DINNER, 1100.0))
        val found = suggest(meals, infos, targets, BodyGoal.LOSE, FoodPreferences(), food, today, 20)
        assertTrue(found.targetReached)
        assertEquals(EatingTime.SNACK, found.time)
        assertEquals(listOf("fruit"), found.meals.map { it.meal.idResponse })
    }

    @Test
    fun `recipes without known nutrients are not suggested`() {
        recipe("unknown", "Beef", 690, null)
        assertTrue(ids().isEmpty())
    }
}
