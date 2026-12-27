package com.kvrae.easykitchen.presentation.scan

import com.kvrae.easykitchen.domain.usecases.LogFoodUseCase
import com.kvrae.easykitchen.presentation.nutrition.FakeNutritionRepository
import com.kvrae.easykitchen.utils.UiText
import com.kvrae.easykitchen.domain.model.AiQuota
import com.kvrae.easykitchen.domain.model.AiProblem
import com.kvrae.easykitchen.domain.model.AiException
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.local.entity.PantryItem
import com.kvrae.easykitchen.data.repository.FoodScanRepository
import com.kvrae.easykitchen.data.repository.PantryRepository
import com.kvrae.easykitchen.domain.model.DetectedFood
import com.kvrae.easykitchen.domain.model.MealFood
import com.kvrae.easykitchen.domain.model.Nutrition
import com.kvrae.easykitchen.domain.model.ScannedMeal
import com.kvrae.easykitchen.domain.model.ScanConfidence
import com.kvrae.easykitchen.domain.model.ScanSource
import com.kvrae.easykitchen.domain.usecases.MoveBoughtToPantryUseCase
import com.kvrae.easykitchen.domain.usecases.ObservePantryUseCase
import com.kvrae.easykitchen.domain.usecases.PrepareScanCandidatesUseCase
import com.kvrae.easykitchen.domain.usecases.ScanFoodUseCase
import com.kvrae.easykitchen.domain.usecases.ScanMealUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FoodScanViewModelTest {

    private val scanRepo = mockk<FoodScanRepository>()
    private val pantryRepo = mockk<PantryRepository>(relaxed = true) {
        every { observePantry() } returns flowOf(listOf(PantryItem(key = "milk", name = "Milk")))
    }

    private val foodLog = FakeNutritionRepository()

    private fun vm() = FoodScanViewModel(
        ScanFoodUseCase(scanRepo),
        PrepareScanCandidatesUseCase(),
        ObservePantryUseCase(pantryRepo),
        MoveBoughtToPantryUseCase(pantryRepo),
        ScanMealUseCase(scanRepo),
        LogFoodUseCase(foodLog),
        com.kvrae.easykitchen.domain.usecases.DeleteFoodUseCase(foodLog),
        object : com.kvrae.easykitchen.domain.util.DateProvider { override fun todayKey() = "2026-12-23" },
    )

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `scan, untick, and add the rest to the pantry`() {
        coEvery { scanRepo.scan(any(), ScanSource.FRIDGE) } returns Result.success(
            listOf(
                DetectedFood("Eggs", ScanConfidence.HIGH),
                DetectedFood("Butter", ScanConfidence.HIGH),
                DetectedFood("Milk", ScanConfidence.HIGH),
            )
        )
        val vm = vm()

        vm.analyze(byteArrayOf(1), ScanSource.FRIDGE, listOf("Eggs", "Butter", "Milk"))
        val review = vm.state.value as ScanState.Review
        assertEquals(2, review.selectedCount) // Milk is already in the pantry

        vm.toggle("Butter")
        vm.addSelected()

        coVerify(exactly = 1) { pantryRepo.moveBoughtToPantry(match { it.single().name == "Eggs" }) }
        assertEquals(ScanState.Added(1), vm.state.value)
    }

    @Test
    fun `nothing found is an error, and retry resends the same photo`() {
        coEvery { scanRepo.scan(any(), any()) } returns Result.success(emptyList())
        val vm = vm()

        vm.analyze(byteArrayOf(7), ScanSource.FRIDGE, emptyList())
        assertTrue(vm.state.value is ScanState.Error)

        vm.retry()
        coVerify(exactly = 2) { scanRepo.scan(match { it.contentEquals(byteArrayOf(7)) }, ScanSource.FRIDGE) }
    }

    @Test
    fun `a used up daily limit is explained and can't be retried`() {
        coEvery { scanRepo.scan(any(), any()) } returns Result.failure(AiException(AiProblem.DEVICE_LIMIT, AiQuota(0, 5)))
        val vm = vm()
        vm.analyze(byteArrayOf(1), ScanSource.FRIDGE, emptyList())
        assertEquals(ScanState.Error(UiText.Plural(R.plurals.kitchen_scan_limit_reached, 5), canRetry = false, AiProblem.DEVICE_LIMIT), vm.state.value)
    }

    @Test
    fun `being offline can be retried`() {
        coEvery { scanRepo.scan(any(), any()) } returns Result.failure(AiException(AiProblem.OFFLINE))
        val vm = vm()
        vm.analyze(byteArrayOf(1), ScanSource.FRIDGE, emptyList())
        assertEquals(ScanState.Error(UiText.Res(R.string.ai_error_offline), canRetry = true, AiProblem.OFFLINE), vm.state.value)
    }

    @Test
    fun `receipt scans use the receipt source`() {
        coEvery { scanRepo.scan(any(), ScanSource.RECEIPT) } returns Result.success(
            listOf(DetectedFood("Chicken Breast", ScanConfidence.HIGH))
        )
        val vm = vm()
        vm.analyze(byteArrayOf(2), ScanSource.RECEIPT, emptyList())
        assertEquals(1, (vm.state.value as ScanState.Review).selectedCount)
        coVerify { scanRepo.scan(any(), ScanSource.RECEIPT) }
    }

    @Test
    fun `a meal shows totals for the foods and portion chosen`() {
        val rice = MealFood("Riz", 200.0, Nutrition(260.0, 5.0, 56.0, 1.0, 1.0, 0.0), ScanConfidence.HIGH)
        val chicken = MealFood("Poulet", 150.0, Nutrition(240.0, 45.0, 0.0, 6.0), ScanConfidence.LOW)
        coEvery { scanRepo.scanMeal(any(), "fr") } returns Result.success(ScannedMeal("Poulet au riz", listOf(rice, chicken)))
        val vm = vm()

        vm.analyze(byteArrayOf(3), ScanSource.MEAL, emptyList(), "fr")
        assertEquals(Nutrition(500.0, 50.0, 56.0, 7.0, 1.0, 0.0), (vm.state.value as ScanState.Meal).total)

        vm.toggleFood(0)
        vm.setPortion(0.5)
        assertEquals(Nutrition(120.0, 22.5, 0.0, 3.0), (vm.state.value as ScanState.Meal).total)
        vm.toggleFood(0)
        assertEquals(250.0, (vm.state.value as ScanState.Meal).total.calories, 0.001)
    }

    @Test
    fun `a photo without food is an error, and an account problem can be retried once fixed`() {
        coEvery { scanRepo.scanMeal(any(), any()) } returns Result.success(ScannedMeal("", emptyList()))
        val vm = vm()
        vm.analyze(byteArrayOf(3), ScanSource.MEAL, emptyList())
        assertEquals(ScanState.Error(UiText.Res(R.string.kitchen_scan_no_food), canRetry = false), vm.state.value)

        coEvery { scanRepo.scanMeal(any(), any()) } returns Result.failure(AiException(AiProblem.EMAIL_UNCONFIRMED))
        vm.retry()
        val error = vm.state.value as ScanState.Error
        assertEquals(AiProblem.EMAIL_UNCONFIRMED to true, error.problem to error.canRetry)
    }

    @Test
    fun `a meal is in today's food log at once, and follows the changes`() {
        val rice = MealFood("Riz", 200.0, Nutrition(260.0, 5.0, 56.0, 1.0, 1.0, 0.0), ScanConfidence.HIGH)
        coEvery { scanRepo.scanMeal(any(), any()) } returns Result.success(ScannedMeal("", listOf(rice)))
        val vm = vm()
        vm.analyze(byteArrayOf(3), ScanSource.MEAL, emptyList(), unnamed = "Scanned meal")
        val saved = foodLog.food.value.single()
        assertEquals(listOf("Scanned meal", "2026-12-23"), listOf(saved.name, saved.date))
        assertEquals(listOf(260.0, 5.0, 56.0, 1.0, 1.0, 0.0), listOf(saved.calories, saved.protein, saved.carbs, saved.fat, saved.fibre, saved.sugar))

        vm.setPortion(2.0)
        vm.setTime(com.kvrae.easykitchen.domain.model.EatingTime.BREAKFAST)
        val changed = foodLog.food.value.single()
        assertEquals(saved.id to saved.createdAt, changed.id to changed.createdAt)
        assertEquals("BREAKFAST", changed.time)
        assertEquals(520.0, changed.calories, 0.0)
        assertEquals(112.0, changed.carbs!!, 0.0)

        // Without any food there is nothing to save, until one is ticked again
        vm.toggleFood(0)
        assertTrue(foodLog.food.value.isEmpty())
        vm.toggleFood(0)
        assertEquals(520.0, foodLog.food.value.single().calories, 0.0)
    }

    @Test
    fun `naming the dish estimates the same photo again and changes the saved row`() {
        val paste = MealFood("Hummus", 200.0, Nutrition(400.0, 12.0, 30.0, 24.0), ScanConfidence.LOW)
        val bsissa = MealFood("Bsissa", 150.0, Nutrition(600.0, 15.0, 70.0, 28.0), ScanConfidence.HIGH)
        coEvery { scanRepo.scanMeal(any(), "en", "") } returns Result.success(ScannedMeal("Hummus", listOf(paste)))
        coEvery { scanRepo.scanMeal(any(), "en", "bsissa") } returnsMany listOf(
            Result.failure(AiException(AiProblem.OFFLINE)),
            Result.success(ScannedMeal("Bsissa", listOf(bsissa))),
        )
        val vm = vm()
        vm.analyze(byteArrayOf(3), ScanSource.MEAL, emptyList())
        vm.setPortion(0.5)

        // A failure keeps the meal as it was
        vm.correctDish("bsissa")
        assertEquals("Hummus", (vm.state.value as ScanState.Meal).meal.dish)
        assertEquals(false, (vm.state.value as ScanState.Meal).isCorrecting)

        vm.correctDish(" bsissa ")
        val meal = vm.state.value as ScanState.Meal
        assertEquals(0.5, meal.portion, 0.0)
        assertEquals(300.0, meal.total.calories, 0.001)
        val row = foodLog.food.value.single()
        assertEquals("Bsissa", row.name)
        assertEquals(300.0, row.calories, 0.001)

        vm.renameDish("Bsissa with dates")
        assertEquals("Bsissa with dates", foodLog.food.value.single().name)
        assertEquals(300.0, foodLog.food.value.single().calories, 0.001)
    }

    @Test
    fun `undo removes only the meal just scanned`() {
        val rice = MealFood("Riz", 200.0, Nutrition(260.0, 5.0, 56.0, 1.0), ScanConfidence.HIGH)
        coEvery { scanRepo.scanMeal(any(), any()) } returns Result.success(ScannedMeal("Riz", listOf(rice)))
        vm().analyze(byteArrayOf(3), ScanSource.MEAL, emptyList())
        val earlier = foodLog.food.value.single()

        val vm = vm()
        vm.analyze(byteArrayOf(3), ScanSource.MEAL, emptyList())
        assertEquals(2, foodLog.food.value.size)
        vm.undoMeal()
        assertEquals(listOf(earlier), foodLog.food.value)
        assertEquals(ScanState.Idle, vm.state.value)
        // Scanning again adds a new one
        vm.analyze(byteArrayOf(4), ScanSource.MEAL, emptyList())
        assertEquals(2, foodLog.food.value.size)
    }
}
