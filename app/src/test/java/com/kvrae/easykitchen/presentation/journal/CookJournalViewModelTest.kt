package com.kvrae.easykitchen.presentation.journal

import com.kvrae.easykitchen.domain.usecases.LogFoodUseCase
import com.kvrae.easykitchen.presentation.nutrition.FakeNutritionRepository
import com.kvrae.easykitchen.data.local.entity.CookLog
import com.kvrae.easykitchen.data.remote.dto.MealDetail
import com.kvrae.easykitchen.data.repository.CookLogRepository
import com.kvrae.easykitchen.domain.usecases.ComputeCookingStatsUseCase
import com.kvrae.easykitchen.domain.usecases.DeleteCookLogUseCase
import com.kvrae.easykitchen.domain.usecases.LogCookedMealUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveCookLogUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveRecipeCookHistoryUseCase
import com.kvrae.easykitchen.domain.util.DateProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class CookJournalViewModelTest {

    private class FakeRepo : CookLogRepository {
        val rows = MutableStateFlow<List<CookLog>>(emptyList())
        private var id = 1L
        override fun observeAll(): Flow<List<CookLog>> = rows.map { it.sortedByDescending { r -> r.cookedOn } }
        override fun observeForMeal(mealId: String) = rows.map { list -> list.filter { it.mealId == mealId } }
        override suspend fun add(log: CookLog): Long = id++.also { rows.value = rows.value + log.copy(id = it) }
        override suspend fun delete(id: Long) { rows.value = rows.value.filterNot { it.id == id } }
    }

    private val dispatcher = UnconfinedTestDispatcher()
    private val repo = FakeRepo()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val foodLog = FakeNutritionRepository()
    private val info = MutableStateFlow<com.kvrae.easykitchen.data.local.entity.RecipeInfo?>(null)
    private val recipeInfo = io.mockk.mockk<com.kvrae.easykitchen.data.repository.RecipeInfoRepository>(relaxed = true) {
        io.mockk.every { observeInfo(any()) } returns info
    }

    private fun vm() = CookJournalViewModel(
        ObserveCookLogUseCase(repo),
        LogCookedMealUseCase(repo),
        DeleteCookLogUseCase(repo),
        ObserveRecipeCookHistoryUseCase(repo),
        ComputeCookingStatsUseCase(),
        object : DateProvider { override fun todayKey() = "2026-12-17" },
        com.kvrae.easykitchen.domain.usecases.ObserveRecipeInfoUseCase(recipeInfo),
        LogFoodUseCase(foodLog),
    )

    private val curry = MealDetail(id = "52772", name = "Chicken Curry", area = "Indian", image = "img")

    @Test
    fun `logging builds history, stats and a streak message`() = runTest(dispatcher) {
        val vm = vm()
        val messages = mutableListOf<com.kvrae.easykitchen.utils.UiText>()
        backgroundScope.launch { vm.messages.collect { messages += it } }
        backgroundScope.launch { vm.stats.collect {} }

        vm.log(curry, LocalDate.parse("2026-12-16"), rating = 4, note = "  ")
        vm.log(curry, LocalDate.parse("2026-12-17"), rating = 6, note = "More chilli")

        val saved = repo.rows.value
        assertEquals(2, saved.size)
        assertNull(saved[0].note)          // blank note dropped
        assertNull(saved[1].rating)        // out-of-range rating dropped
        assertEquals("Indian", saved[1].area)

        val history = vm.historyFor("52772").first()
        assertEquals(2, history.timesCooked)
        assertEquals("2026-12-17", history.lastCookedOn)
        assertEquals(4.0, history.averageRating!!, 0.001)

        assertEquals(2, vm.stats.value.currentStreak)
        assertEquals(
            com.kvrae.easykitchen.utils.UiText.Plural(com.kvrae.easykitchen.R.plurals.kitchen_journal_logged_streak, 2),
            messages.last()
        )
    }

    @Test
    fun `delete removes the entry`() = runTest(dispatcher) {
        val vm = vm()
        backgroundScope.launch { vm.logs.collect {} }
        vm.log(curry, LocalDate.parse("2026-12-17"), null, null)
        vm.delete(repo.rows.value.single().id)
        assertEquals(0, vm.logs.value.size)
    }

    @Test
    fun `a removed entry comes back with its rating and note`() = runTest(dispatcher) {
        val vm = vm()
        vm.log(curry, LocalDate.parse("2026-12-16"), rating = 4, note = "More chilli")
        val entry = repo.rows.value.single()

        vm.delete(entry.id)
        assertEquals(0, repo.rows.value.size)

        vm.undoDelete(entry)
        assertEquals(entry, repo.rows.value.single().copy(id = entry.id))
    }

    @Test
    fun `servings eaten go in the food log with the recipe's calories`() = runTest(dispatcher) {
        info.value = com.kvrae.easykitchen.data.local.entity.RecipeInfo("52772", 40, 10, 30, "Easy", 4, 450, 1, 0, protein = 20.0, carbs = 50.0, fat = 10.0)
        val vm = vm()
        vm.log(curry, LocalDate.parse("2026-12-16"), null, null, servingsEaten = 1.5, time = com.kvrae.easykitchen.domain.model.EatingTime.DINNER)
        vm.log(curry, LocalDate.parse("2026-12-16"), null, null, servingsEaten = 0.0)

        val eaten = foodLog.food.value.single()
        assertEquals(675.0, eaten.calories, 0.0)
        assertEquals("2026-12-16", eaten.date)
        assertEquals("DINNER", eaten.time)
        assertEquals(listOf(30.0, 75.0, 15.0), listOf(eaten.protein, eaten.carbs, eaten.fat))
        // Unknown stays unknown, not zero
        assertNull(eaten.fibre)
    }

    @Test
    fun `a recipe without calories is still logged as cooked`() = runTest(dispatcher) {
        vm().log(curry, LocalDate.parse("2026-12-16"), null, null, servingsEaten = 1.0)
        assertEquals(1, repo.rows.value.size)
        assertEquals(0, foodLog.food.value.size)
    }
}
