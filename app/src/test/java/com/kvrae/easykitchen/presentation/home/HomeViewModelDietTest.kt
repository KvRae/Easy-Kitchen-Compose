package com.kvrae.easykitchen.presentation.home

import android.util.Log
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.data.repository.DietProfileRepository
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.model.DietType
import com.kvrae.easykitchen.domain.usecases.CheckMealDietUseCase
import com.kvrae.easykitchen.domain.usecases.FilterMealsByAreaUseCase
import com.kvrae.easykitchen.domain.usecases.GetCategoryUseCase
import com.kvrae.easykitchen.domain.usecases.GetMealsUseCase
import com.kvrae.easykitchen.domain.usecases.GetUserLocationUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveDietProfileUseCase
import com.kvrae.easykitchen.data.remote.dto.CategoryResponse
import com.kvrae.easykitchen.data.repository.CategoryRepository
import com.kvrae.easykitchen.data.repository.LocationRepository
import com.kvrae.easykitchen.data.repository.MealRepository
import com.kvrae.easykitchen.domain.model.UserLocation
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import com.kvrae.easykitchen.domain.usecases.ComputeCookingStatsUseCase
import com.kvrae.easykitchen.domain.usecases.MatchMealsToPantryUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveCookLogUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveMealPlanUseCase
import com.kvrae.easykitchen.domain.usecases.ObservePantryUseCase
import com.kvrae.easykitchen.domain.util.DateProvider
import io.mockk.mockkStatic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelDietTest {

    private val profile = MutableStateFlow(DietProfile())

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkStatic(Log::class)
        every { Log.e(any(), any(), any()) } returns 0
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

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

    /** Filtering runs on Dispatchers.Default, so wait (bounded) for the expected list. */
    private fun HomeViewModel.mealIdsOnceThere(count: Int): List<String?> = runBlocking {
        withTimeout(5_000) {
            homeState.first { it is HomeState.Success && it.meals.size == count }
        }.let { (it as HomeState.Success).meals.map { m -> m.idResponse } }
    }

    @Test
    fun `home recipes follow the diet profile live`() {
        val meals = listOf(meal("veg", "Spinach", "Paneer"), meal("beef", "Beef", "Onion"))
        val getMeals = GetMealsUseCase(object : MealRepository {
            override fun observeMeals() = flowOf(Result.success(meals))
        })
        val getCategories = GetCategoryUseCase(object : CategoryRepository {
            override fun observeCategories() = flowOf(Result.success(emptyList<CategoryResponse>()))
        })
        val getLocation = GetUserLocationUseCase(object : LocationRepository {
            override suspend fun getUserLocation() = Result.failure<UserLocation>(Exception("no permission"))
            override fun hasLocationPermission() = false
        })
        val profileRepo = object : DietProfileRepository {
            override val profile = this@HomeViewModelDietTest.profile
            override suspend fun save(profile: DietProfile) {}
        }

        val vm = HomeViewModel(
            getMeals, getCategories, getLocation, FilterMealsByAreaUseCase(),
            ObserveDietProfileUseCase(profileRepo), CheckMealDietUseCase(),
            ObserveMealPlanUseCase(mockk { every { observePlan(any(), any()) } returns flowOf(emptyList()) }),
            ObservePantryUseCase(mockk { every { observePantry() } returns flowOf(emptyList()) }),
            ObserveCookLogUseCase(mockk { every { observeAll() } returns flowOf(emptyList()) }),
            ComputeCookingStatsUseCase(),
            MatchMealsToPantryUseCase(),
            object : DateProvider { override fun todayKey() = "2026-12-17" },
        )

        assertEquals(listOf("veg", "beef"), vm.mealIdsOnceThere(2))

        profile.value = DietProfile(diet = DietType.VEGETARIAN)
        assertEquals(listOf("veg"), vm.mealIdsOnceThere(1))

        profile.value = DietProfile()
        assertEquals(listOf("veg", "beef"), vm.mealIdsOnceThere(2))
    }
}
