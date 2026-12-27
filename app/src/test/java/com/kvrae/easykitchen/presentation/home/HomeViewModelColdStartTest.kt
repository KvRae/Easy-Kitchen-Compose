package com.kvrae.easykitchen.presentation.home

import com.kvrae.easykitchen.data.remote.datasource.utils.testMeal
import com.kvrae.easykitchen.data.remote.dto.CategoryResponse
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.data.repository.CategoryRepository
import com.kvrae.easykitchen.data.repository.DietProfileRepository
import com.kvrae.easykitchen.data.repository.LocationRepository
import com.kvrae.easykitchen.data.repository.MealRepository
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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelColdStartTest {

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(
        meals: Flow<Result<List<MealResponse>>>,
        categories: Flow<Result<List<CategoryResponse>>>,
    ) = HomeViewModel(
        GetMealsUseCase(object : MealRepository { override fun observeMeals() = meals }),
        GetCategoryUseCase(object : CategoryRepository { override fun observeCategories() = categories }),
        GetUserLocationUseCase(object : LocationRepository {
            // Location may never answer: Home must not wait for it
            override suspend fun getUserLocation() = CompletableDeferred<Result<UserLocation>>().await()
            override fun hasLocationPermission() = false
        }),
        FilterMealsByAreaUseCase(),
        ObserveDietProfileUseCase(object : DietProfileRepository {
            override val profile = MutableStateFlow(DietProfile())
            override suspend fun save(profile: DietProfile) {}
        }),
        CheckMealDietUseCase(),
        ObserveMealPlanUseCase(mockk { every { observePlan(any(), any()) } returns flowOf(emptyList()) }),
        ObservePantryUseCase(mockk { every { observePantry() } returns flowOf(emptyList()) }),
        ObserveCookLogUseCase(mockk { every { observeAll() } returns flowOf(emptyList()) }),
        ComputeCookingStatsUseCase(),
        MatchMealsToPantryUseCase(),
        object : DateProvider { override fun todayKey() = "2026-12-17" },
    )

    /** The state passes through Dispatchers.Default, so wait (bounded) for it. */
    private fun HomeViewModel.stateWhen(predicate: (HomeState) -> Boolean) =
        runBlocking { withTimeout(5_000) { homeState.first(predicate) } }

    private val sleepingServer = flow<Result<List<CategoryResponse>>> { CompletableDeferred<Unit>().await() }
    private val failure = Result.failure<Nothing>(Exception("Request timeout has expired"))

    @Test
    fun `saved recipes are shown while everything else is still waiting`() {
        val vm = viewModel(flowOf(Result.success(listOf(testMeal("Pie")))), sleepingServer)
        val state = vm.stateWhen { it is HomeState.Success } as HomeState.Success
        assertEquals(listOf("Pie"), state.meals.map { it.strMeal })
    }

    @Test
    fun `an error is shown only when nothing could be loaded, and can be retried`() {
        var attempts = 0
        val meals = flow {
            emit(if (attempts++ == 0) failure else Result.success(listOf(testMeal("Pie"))))
        }
        val vm = viewModel(meals, flowOf(failure))
        vm.stateWhen { it is HomeState.Error }

        vm.getData()
        vm.stateWhen { it is HomeState.Success }
    }

    @Test
    fun `a failed refresh keeps the recipes on screen`() {
        var attempts = 0
        val meals = flow {
            emit(if (attempts++ == 0) Result.success(listOf(testMeal("Pie"))) else failure)
        }
        val vm = viewModel(meals, flowOf(failure))
        vm.stateWhen { it is HomeState.Success }

        vm.getData()
        assertEquals(2, attempts)
        assertTrue(vm.stateWhen { it !is HomeState.Loading } is HomeState.Success)
    }

    @Test
    fun `the first recipes stay when the connection drops before the others arrive`() {
        val dropped = CompletableDeferred<Unit>()
        val meals = flow {
            emit(Result.success(listOf(testMeal("Pie"))))
            dropped.await()
            emit(failure)
        }
        val category = CategoryResponse("1", "Dessert", null, null)
        val vm = viewModel(meals, flowOf(Result.success(listOf(category))))
        vm.stateWhen { it is HomeState.Success && it.categories.isNotEmpty() }

        dropped.complete(Unit)
        Thread.sleep(200)
        val state = vm.homeState.value as HomeState.Success
        assertEquals(listOf("Pie"), state.meals.map { it.strMeal })
    }
}
