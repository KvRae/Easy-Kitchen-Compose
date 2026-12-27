package com.kvrae.easykitchen.presentation.filtered_meals

import com.kvrae.easykitchen.data.remote.datasource.utils.testMeal
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.data.repository.DietProfileRepository
import com.kvrae.easykitchen.data.repository.MealRepository
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.usecases.CheckMealDietUseCase
import com.kvrae.easykitchen.domain.usecases.GetMealsUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveDietProfileUseCase
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FilteredMealsRefreshTest {

    private val dispatcher = UnconfinedTestDispatcher()

    /** The copy on the phone at once, the server's after a few seconds. */
    private val meals = object : MealRepository {
        override fun observeMeals() = flow<Result<List<MealResponse>>> {
            emit(Result.success(listOf(dessert("Pie"))))
            delay(5_000)
            emit(Result.success(listOf(dessert("Pie"), dessert("Cake"))))
        }
    }

    private fun dessert(name: String) = testMeal(name).copy(strCategory = "Dessert")

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `refreshing keeps the recipes on screen, then shows the server's`() = runTest(dispatcher) {
        val viewModel = FilteredMealsViewModel(
            getMealsUseCase = GetMealsUseCase(meals),
            matchMealsToPantryUseCase = mockk(),
            addToShoppingListUseCase = mockk(),
            observeDietProfile = ObserveDietProfileUseCase(object : DietProfileRepository {
                override val profile = MutableStateFlow(DietProfile())
                override suspend fun save(profile: DietProfile) {}
            }),
            checkMealDiet = CheckMealDietUseCase(),
        )
        fun names() = (viewModel.filteredMealsState.value as FilteredMealsState.Success).exactMatches.map { it.strMeal }

        viewModel.filterMealsByCategory("Dessert")
        assertEquals(listOf("Pie"), names())

        viewModel.refresh()
        advanceTimeBy(3_000)
        assertTrue(viewModel.isRefreshing.value)
        assertEquals(listOf("Pie"), names())

        advanceUntilIdle()
        assertFalse(viewModel.isRefreshing.value)
        assertEquals(listOf("Pie", "Cake"), names())
    }
}
