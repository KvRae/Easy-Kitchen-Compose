package com.kvrae.easykitchen.presentation.meals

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
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MealsViewModelColdStartTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private var updates = Channel<Result<List<MealResponse>>>(Channel.UNLIMITED)
    private var loads = 0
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
    fun `a new user can retry after a failure`() = runTest(dispatcher) {
        val viewModel = viewModel()
        updates.send(Result.failure(Exception("timeout")))
        updates.close()
        assertTrue(viewModel.mealState.value is MealState.Error)

        updates = Channel(Channel.UNLIMITED)
        viewModel.fetchMeals()
        assertEquals(MealState.Loading, viewModel.mealState.value)
    }
}
