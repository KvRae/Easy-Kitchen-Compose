package com.kvrae.easykitchen.presentation.meal_detail

import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.data.local.entity.RecipeInfo
import com.kvrae.easykitchen.data.remote.dto.MealDetail
import com.kvrae.easykitchen.data.repository.DietProfileRepository
import com.kvrae.easykitchen.data.repository.PantryRepository
import com.kvrae.easykitchen.data.repository.RecipeInfoRepository
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.data.remote.datasource.RecipeInfoRequest
import com.kvrae.easykitchen.domain.usecases.AddToShoppingListUseCase
import com.kvrae.easykitchen.domain.usecases.CheckMealDietUseCase
import com.kvrae.easykitchen.domain.usecases.GetRecipeInfoUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveDietProfileUseCase
import com.kvrae.easykitchen.domain.usecases.ObservePantryUseCase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** Gemini has a small quota, so estimates are only fetched when the user asks. */
@OptIn(ExperimentalCoroutinesApi::class)
class RecipeInfoViewModelEstimateTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private class FakeInfoRepo(var cached: RecipeInfo? = null, var fail: Boolean = false) : RecipeInfoRepository {
        var calls = 0
        override suspend fun saveFromServer(meals: List<MealResponse>) = Unit
        override suspend fun getCached(mealId: String) = cached
        override suspend fun getInfo(mealId: String, request: RecipeInfoRequest): Result<RecipeInfo> {
            calls++
            return if (fail) Result.failure(Exception("quota")) else Result.success(info(mealId)).also { cached = it.getOrNull() }
        }
    }

    companion object {
        fun info(id: String) = RecipeInfo(id, 30, 10, 20, "Easy", 4, 450, 1, 0L)
    }

    private val pantryRepo = mockk<PantryRepository>(relaxed = true) {
        every { observePantry() } returns MutableStateFlow(emptyList())
    }
    private val dietRepo = mockk<DietProfileRepository> {
        every { profile } returns MutableStateFlow(DietProfile())
    }
    private val curry = MealDetail(id = "1", name = "Curry", ingredients = listOf("Rice"))

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vm(repo: RecipeInfoRepository) = RecipeInfoViewModel(
        GetRecipeInfoUseCase(repo),
        ObserveDietProfileUseCase(dietRepo),
        CheckMealDietUseCase(),
        ObservePantryUseCase(pantryRepo),
        AddToShoppingListUseCase(pantryRepo),
    )

    @Test
    fun `opening a recipe never calls Gemini`() = runTest(dispatcher) {
        val repo = FakeInfoRepo()
        val vm = vm(repo)
        vm.load(curry)
        assertEquals(RecipeInfoState.NotRequested, vm.info.value)
        assertEquals(0, repo.calls)
    }

    @Test
    fun `estimates already cached show straight away`() = runTest(dispatcher) {
        val repo = FakeInfoRepo(cached = info("1"))
        val vm = vm(repo)
        vm.load(curry)
        assertEquals(RecipeInfoState.Loaded(info("1")), vm.info.value)
        assertEquals(0, repo.calls)
    }

    @Test
    fun `asking estimates once, and repeated taps do not call again`() = runTest(dispatcher) {
        val repo = FakeInfoRepo()
        val vm = vm(repo)
        vm.load(curry)
        vm.requestEstimate(curry)
        vm.requestEstimate(curry)
        assertEquals(RecipeInfoState.Loaded(info("1")), vm.info.value)
        assertEquals(1, repo.calls)
    }

    @Test
    fun `a failed estimate can be retried`() = runTest(dispatcher) {
        val repo = FakeInfoRepo(fail = true)
        val vm = vm(repo)
        vm.load(curry)
        vm.requestEstimate(curry)
        assert(vm.info.value is RecipeInfoState.Error)
        repo.fail = false
        vm.requestEstimate(curry)
        assertEquals(RecipeInfoState.Loaded(info("1")), vm.info.value)
        assertEquals(2, repo.calls)
    }
}
