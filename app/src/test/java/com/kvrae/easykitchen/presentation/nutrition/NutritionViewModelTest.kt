package com.kvrae.easykitchen.presentation.nutrition

import com.kvrae.easykitchen.domain.usecases.SummarizeWaterUseCase
import com.kvrae.easykitchen.domain.usecases.LogWaterUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveWaterUseCase
import com.kvrae.easykitchen.data.local.entity.FoodLog
import com.kvrae.easykitchen.domain.model.ActivityLevel
import com.kvrae.easykitchen.domain.model.BodyGoal
import com.kvrae.easykitchen.domain.model.BodyProfile
import com.kvrae.easykitchen.domain.model.EatingTime
import com.kvrae.easykitchen.domain.model.Sex
import com.kvrae.easykitchen.domain.usecases.CalculateDailyNeedsUseCase
import com.kvrae.easykitchen.domain.usecases.DeleteFoodUseCase
import com.kvrae.easykitchen.domain.usecases.LogFoodUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveBodyProfileUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveFoodLogUseCase
import com.kvrae.easykitchen.domain.usecases.SaveBodyProfileUseCase
import com.kvrae.easykitchen.domain.usecases.SummarizeNutritionUseCase
import com.kvrae.easykitchen.domain.util.DateProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class NutritionViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val repo = FakeNutritionRepository()
    private var today = "2026-12-23"

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.vm() = NutritionViewModel(
        ObserveFoodLogUseCase(repo), LogFoodUseCase(repo), DeleteFoodUseCase(repo),
        ObserveBodyProfileUseCase(repo), SaveBodyProfileUseCase(repo),
        CalculateDailyNeedsUseCase(), SummarizeNutritionUseCase(),
        ObserveWaterUseCase(repo), LogWaterUseCase(repo), SummarizeWaterUseCase(),
        object : DateProvider { override fun todayKey() = today },
    ).also { vm -> backgroundScope.launch { vm.state.collect {} } }

    private fun food(date: String, kcal: Double, protein: Double? = null) = FoodLog(
        date = date, time = EatingTime.LUNCH.name, name = "Soup", calories = kcal, protein = protein, carbs = protein, fat = protein,
    )

    @Test
    fun `a day adds up its own food only`() = runTest(dispatcher) {
        val vm = vm()
        vm.add(food("2026-12-23", 500.0, protein = 20.0))
        vm.add(food("2026-12-23", 300.0))
        vm.add(food("2026-12-22", 900.0))

        val total = vm.state.value.summary.total
        assertEquals(800.0, total.nutrition.calories, 0.0)
        assertEquals(20.0, total.nutrition.protein, 0.0)
        // The 300 kcal have no nutrients, and the screen says so
        assertTrue(total.isMissingNutrients)
        assertEquals(500.0, total.caloriesWithNutrients, 0.0)
    }

    @Test
    fun `the average counts finished days with food only`() = runTest(dispatcher) {
        repo.food.value = listOf(food("2026-12-21", 2000.0), food("2026-12-22", 1000.0), food("2026-12-23", 100.0), food("2026-12-14", 5000.0))
        val vm = vm()
        vm.setPeriod(NutritionPeriod.WEEK)

        val summary = vm.state.value.summary
        assertEquals(7, summary.days.size)
        assertEquals(3, summary.loggedDays)
        assertEquals(1500.0, summary.average.nutrition.calories, 0.0)
        assertEquals(3100.0, summary.total.nutrition.calories, 0.0)
        assertTrue(summary.leavesOutToday)
    }

    @Test
    fun `a month has all its days and stops at the current one`() = runTest(dispatcher) {
        val vm = vm()
        vm.setPeriod(NutritionPeriod.MONTH)
        assertEquals(31, vm.state.value.summary.days.size)
        assertFalse(vm.state.value.range.canGoForward)

        vm.previous()
        assertEquals(LocalDate.parse("2026-11-01"), vm.state.value.range.from)
        assertEquals(30, vm.state.value.summary.days.size)
        vm.next()
        vm.next()
        assertEquals(LocalDate.parse("2026-12-01"), vm.state.value.range.from)
    }

    @Test
    fun `targets come from the saved details, and go with them`() = runTest(dispatcher) {
        val vm = vm()
        assertNull(vm.state.value.targets)
        vm.saveProfile(BodyProfile(Sex.MALE, 1996, 180.0, 80.0, ActivityLevel.MODERATE, BodyGoal.MAINTAIN))
        assertEquals(2759.0, vm.state.value.targets!!.calories, 0.01)

        repo.food.value = listOf(food("2026-12-21", 2700.0), food("2026-12-22", 1000.0))
        vm.setPeriod(NutritionPeriod.WEEK)
        assertEquals(1, vm.state.value.summary.daysOnTarget)

        vm.saveProfile(null)
        assertNull(vm.state.value.targets)
    }

    @Test
    fun `a removed food can come back`() = runTest(dispatcher) {
        val vm = vm()
        vm.add(food("2026-12-23", 500.0, protein = 20.0))
        val saved = vm.state.value.foods.single()
        vm.remove(saved)
        assertTrue(vm.state.value.foods.isEmpty())
        vm.undoRemove(saved)
        assertEquals(500.0, vm.state.value.foods.single().calories, 0.0)
    }

    @Test
    fun `the screen moves on after midnight, unless an older day is open`() = runTest(dispatcher) {
        val vm = vm()
        today = "2026-12-24"
        vm.onShown()
        assertEquals(LocalDate.parse("2026-12-24"), vm.state.value.range.date)

        vm.previous()
        today = "2026-12-25"
        vm.onShown()
        assertEquals(LocalDate.parse("2026-12-23"), vm.state.value.range.date)
    }

    @Test
    fun `drinks add up for the day shown, and the last one can be taken back`() = runTest(dispatcher) {
        val vm = vm()
        vm.addWater(250)
        vm.addWater(500)
        assertEquals(750, vm.state.value.water.ml)
        assertEquals(2000, vm.state.value.water.targetMl)
        vm.removeLastWater()
        assertEquals(250, vm.state.value.water.ml)

        vm.previous()
        assertEquals(0, vm.state.value.water.ml)
        vm.addWater(1000)
        assertEquals("2026-12-22", repo.water.value.last().date)
        // Today isn't over, so a week's average leaves it out
        vm.next()
        vm.setPeriod(NutritionPeriod.WEEK)
        assertEquals(1000, vm.state.value.water.ml)
    }
}
