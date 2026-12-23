package com.kvrae.easykitchen.presentation.home

import android.util.Log
import com.kvrae.easykitchen.data.local.entity.CookLog
import com.kvrae.easykitchen.data.local.entity.PantryItem
import com.kvrae.easykitchen.data.local.entity.PlannedMeal
import com.kvrae.easykitchen.data.remote.dto.CategoryResponse
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.data.repository.CategoryRepository
import com.kvrae.easykitchen.data.repository.CookLogRepository
import com.kvrae.easykitchen.data.repository.DietProfileRepository
import com.kvrae.easykitchen.data.repository.LocationRepository
import com.kvrae.easykitchen.data.repository.MealPlanRepository
import com.kvrae.easykitchen.data.repository.MealRepository
import com.kvrae.easykitchen.data.repository.PantryRepository
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.model.UserLocation
import com.kvrae.easykitchen.domain.usecases.CheckMealDietUseCase
import com.kvrae.easykitchen.domain.usecases.ComputeCookingStatsUseCase
import com.kvrae.easykitchen.domain.usecases.FilterMealsByAreaUseCase
import com.kvrae.easykitchen.domain.usecases.GetCategoryUseCase
import com.kvrae.easykitchen.domain.usecases.GetMealsUseCase
import com.kvrae.easykitchen.domain.usecases.GetUserLocationUseCase
import com.kvrae.easykitchen.domain.usecases.MatchMealsToPantryUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveCookLogUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveDietProfileUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveMealPlanUseCase
import com.kvrae.easykitchen.domain.usecases.ObservePantryUseCase
import com.kvrae.easykitchen.domain.util.DateProvider
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelDashboardTest {

    private val pantry = MutableStateFlow(
        listOf(
            PantryItem(key = "spinach", name = "Spinach"),
            PantryItem(key = "paneer", name = "Paneer", expiresOn = "2026-12-18"),
        )
    )
    private val plan = MutableStateFlow(
        listOf(PlannedMeal(date = "2026-12-17", slot = "DINNER", mealId = "beef", name = "Beef stew"))
    )
    private val logs = MutableStateFlow(
        listOf(CookLog(mealId = "veg", mealName = "Palak", cookedOn = "2026-12-16"))
    )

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

    private fun vm(): HomeViewModel {
        val meals = listOf(
            meal("veg", "Spinach", "Paneer", "Salt"),
            meal("almost", "Spinach", "Rice", "Cream"),
            meal("beef", "Beef", "Onion", "Carrot", "Potato"),
        )
        return HomeViewModel(
            GetMealsUseCase(object : MealRepository {
                override fun observeMeals() = flowOf(Result.success(meals))
            }),
            GetCategoryUseCase(object : CategoryRepository {
                override fun observeCategories() = flowOf(Result.success(emptyList<CategoryResponse>()))
            }),
            GetUserLocationUseCase(object : LocationRepository {
                override suspend fun getUserLocation() = Result.failure<UserLocation>(Exception("no permission"))
                override fun hasLocationPermission() = false
            }),
            FilterMealsByAreaUseCase(),
            ObserveDietProfileUseCase(object : DietProfileRepository {
                override val profile = MutableStateFlow(DietProfile())
                override suspend fun save(profile: DietProfile) {}
            }),
            CheckMealDietUseCase(),
            ObserveMealPlanUseCase(mockk<MealPlanRepository> { every { observePlan(any(), any()) } returns plan }),
            ObservePantryUseCase(mockk<PantryRepository> { every { observePantry() } returns pantry }),
            ObserveCookLogUseCase(mockk<CookLogRepository> { every { observeAll() } returns logs }),
            ComputeCookingStatsUseCase(),
            MatchMealsToPantryUseCase(),
            object : DateProvider { override fun todayKey() = "2026-12-17" },
        )
    }

    private fun HomeViewModel.dashboardWhen(predicate: (HomeDashboard) -> Boolean): HomeDashboard = runBlocking {
        withTimeout(5_000) { dashboard.first(predicate) }
    }

    @Test
    fun `dashboard brings together plan, streak, pantry and pantry picks`() {
        val vm = vm()
        val collector = kotlinx.coroutines.CoroutineScope(Dispatchers.Unconfined).launch { vm.dashboard.collect {} }

        val d = vm.dashboardWhen { it.pantryPicks.isNotEmpty() }
        assertEquals(listOf("Beef stew"), d.todayPlan.map { it.name })
        assertEquals(1, d.stats.currentStreak)
        assertEquals(2, d.pantryCount)
        assertEquals(listOf("Paneer"), d.useSoon)
        // Ready-to-cook first, then "missing 1-2"; recipes using nothing from the pantry are left out.
        // Paneer expires soon, so the recipe using it comes first and says so.
        assertEquals(listOf("veg", "almost"), d.pantryPicks.map { it.match.meal.idResponse })
        assertEquals(listOf("Paneer"), d.pantryPicks.first().usesSoon)
        // One cooking without a rating isn't enough to suggest cooking it again.
        assertEquals(emptyList<Any>(), d.cookAgain)

        pantry.value = emptyList()
        val empty = vm.dashboardWhen { it.pantryCount == 0 }
        assertEquals(emptyList<Any>(), empty.pantryPicks)
        collector.cancel()
    }
}
