package com.kvrae.easykitchen.presentation.meals

import com.kvrae.easykitchen.data.remote.dto.RecipeCredit
import com.kvrae.easykitchen.domain.model.MealFilter
import com.kvrae.easykitchen.data.repository.FakeRecipeTexts
import com.kvrae.easykitchen.domain.model.RecipeTexts
import kotlinx.coroutines.flow.first
import com.kvrae.easykitchen.data.local.dao.SavedMealDao
import com.kvrae.easykitchen.data.remote.datasource.utils.testMeal
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.data.repository.DietProfileRepository
import com.kvrae.easykitchen.data.repository.MealRepository
import com.kvrae.easykitchen.data.repository.SavedMealRepository
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.usecases.CheckMealDietUseCase
import com.kvrae.easykitchen.domain.usecases.DeleteSavedMealUseCase
import com.kvrae.easykitchen.domain.usecases.GetMealsUseCase
import com.kvrae.easykitchen.domain.usecases.GetSavedMealsUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveDietProfileUseCase
import com.kvrae.easykitchen.domain.usecases.SaveMealUseCase
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.consumeAsFlow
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
class MealsViewModelColdStartTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private var updates = Channel<Result<List<MealResponse>>>(Channel.UNLIMITED)
    private var loads = 0
    private val recipeTexts = FakeRecipeTexts()
    private val meals = object : MealRepository {
        override fun observeMeals() = updates.consumeAsFlow().also { loads++ }
    }

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(): MealsViewModel {
        val saved = SavedMealRepository(mockk<SavedMealDao> { coEvery { getAllSavedMeals() } returns emptyList() })
        return MealsViewModel(
            getMealsUseCase = GetMealsUseCase(meals),
            saveMealUseCase = SaveMealUseCase(saved),
            deleteSavedMealUseCase = DeleteSavedMealUseCase(saved),
            getSavedMealsUseCase = GetSavedMealsUseCase(saved),
            observeDietProfile = ObserveDietProfileUseCase(object : DietProfileRepository {
                override val profile = MutableStateFlow(DietProfile())
                override suspend fun save(profile: DietProfile) {}
            }),
            checkMealDiet = CheckMealDietUseCase(),
            recipeTexts = recipeTexts,
        )
    }

    private fun MealsViewModel.names() = (mealState.value as MealState.Success).data.map { it.strMeal }

    @Test
    fun `a new user sees loading, not 'no results', while the server wakes up`() = runTest(dispatcher) {
        val viewModel = viewModel()
        assertEquals(MealState.Loading, viewModel.mealState.value)
        viewModel.updateSearchQuery("soup")
        assertEquals(MealState.Loading, viewModel.mealState.value)

        updates.send(Result.success(listOf(testMeal("Tomato soup"), testMeal("Pie"))))
        assertEquals(listOf("Tomato soup"), viewModel.names())
    }

    @Test
    fun `shows only shared recipes when asked`() = runTest(dispatcher) {
        val viewModel = viewModel()
        updates.send(Result.success(listOf(testMeal("Pie"), testMeal("Brik").copy(credit = RecipeCredit(author = "sami")))))
        assertEquals(true, viewModel.filterOptions.value.hasCommunityRecipes)
        viewModel.applyFilter(MealFilter(communityOnly = true))
        assertEquals(listOf("Brik"), viewModel.names())
        assertEquals(true, viewModel.hasActiveFilters())
    }

    @Test
    fun `asking again while waiting does not start a second request`() = runTest(dispatcher) {
        val viewModel = viewModel()
        repeat(3) { viewModel.fetchMeals() }
        assertEquals(1, loads)
    }

    @Test
    fun `recipes stay visible during a refresh and after it fails`() = runTest(dispatcher) {
        val viewModel = viewModel()
        updates.send(Result.success(listOf(testMeal("Pie"))))
        updates.close()

        updates = Channel(Channel.UNLIMITED)
        viewModel.fetchMeals()
        assertEquals(listOf("Pie"), viewModel.names())
        updates.send(Result.failure(Exception("timeout")))
        assertEquals(listOf("Pie"), viewModel.names())
    }

    @Test
    fun `the refresh spinner stays until the server has answered`() = runTest(dispatcher) {
        val viewModel = viewModel()
        updates.send(Result.success(listOf(testMeal("Pie"))))
        updates.close()

        updates = Channel(Channel.UNLIMITED)
        viewModel.refresh()
        advanceTimeBy(5_000)
        assertTrue(viewModel.isRefreshing.value)
        viewModel.refresh()
        assertEquals(2, loads)

        updates.send(Result.success(listOf(testMeal("Soup"))))
        updates.close()
        advanceUntilIdle()
        assertFalse(viewModel.isRefreshing.value)
        assertEquals(listOf("Soup"), viewModel.names())
    }

    @Test
    fun `refreshing while the first load is still running waits for it`() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.refresh()
        assertEquals(1, loads)
        advanceTimeBy(5_000)
        assertTrue(viewModel.isRefreshing.value)
        updates.close()
        advanceUntilIdle()
        assertFalse(viewModel.isRefreshing.value)
    }

    @Test
    fun `a new user can retry after a failure`() = runTest(dispatcher) {
        val viewModel = viewModel()
        updates.send(Result.failure(Exception("timeout")))
        updates.close()
        assertTrue(viewModel.mealState.value is MealState.Error)

        updates = Channel(Channel.UNLIMITED)
        viewModel.fetchMeals()
        assertEquals(MealState.Loading, viewModel.mealState.value)
    }

    @Test
    fun `recipes are searched and sorted in the app's language`() = runTest(dispatcher) {
        val viewModel = viewModel()
        updates.send(Result.success(listOf(testMeal("Apple tart"), testMeal("Spiced biscuit"), testMeal("Zebra cake"))))
        recipeTexts.texts.value = RecipeTexts(
            "fr", meals = mapOf("apple tart" to "Tarte aux pommes", "spiced biscuit" to "Épices en biscuit", "zebra cake" to "Gâteau zébré")
        )
        viewModel.mealState.first { it is MealState.Success && it.data.first().strMeal == "Spiced biscuit" }
        assertEquals(listOf("Spiced biscuit", "Zebra cake", "Apple tart"), viewModel.names())

        viewModel.updateSearchQuery("gateau")
        viewModel.mealState.first { it is MealState.Success && it.data.size == 1 }
        assertEquals(listOf("Zebra cake"), viewModel.names())
    }
}
