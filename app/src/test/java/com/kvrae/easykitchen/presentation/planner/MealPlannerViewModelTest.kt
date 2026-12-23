package com.kvrae.easykitchen.presentation.planner

import com.kvrae.easykitchen.data.local.entity.PlannedMeal
import com.kvrae.easykitchen.data.repository.MealPlanRepository
import com.kvrae.easykitchen.domain.model.MealSlot
import com.kvrae.easykitchen.domain.usecases.AddMealToPlanUseCase
import com.kvrae.easykitchen.domain.usecases.BuildShoppingListUseCase
import com.kvrae.easykitchen.domain.usecases.ClearShoppingChecksUseCase
import com.kvrae.easykitchen.domain.usecases.ClearWeekPlanUseCase
import com.kvrae.easykitchen.domain.usecases.GetMealsUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveMealPlanUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveShoppingCheckedUseCase
import com.kvrae.easykitchen.domain.usecases.RemovePlannedMealUseCase
import com.kvrae.easykitchen.domain.usecases.ToggleShoppingItemUseCase
import com.kvrae.easykitchen.domain.util.DateProvider
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import com.kvrae.easykitchen.data.repository.PantryRepository
import com.kvrae.easykitchen.domain.usecases.MoveBoughtToPantryUseCase
import com.kvrae.easykitchen.domain.usecases.ObservePantryUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveShoppingExtrasUseCase
import com.kvrae.easykitchen.domain.usecases.RemoveShoppingExtraUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class MealPlannerViewModelTest {

    /** In-memory stand-in for the Room-backed repository. */
    private class FakeRepository : MealPlanRepository {
        val meals = MutableStateFlow<List<PlannedMeal>>(emptyList())
        val checked = MutableStateFlow<Set<String>>(emptySet())
        private var nextId = 1L

        override fun observePlan(from: LocalDate, to: LocalDate): Flow<List<PlannedMeal>> =
            meals.map { list -> list.filter { it.date >= from.toString() && it.date <= to.toString() } }

        override suspend fun addMeal(meal: PlannedMeal): Boolean {
            if (meals.value.any { it.date == meal.date && it.slot == meal.slot && it.mealId == meal.mealId }) return false
            meals.value = meals.value + meal.copy(id = nextId++)
            return true
        }

        override suspend fun removeMeal(id: Long) {
            meals.value = meals.value.filterNot { it.id == id }
        }

        override suspend fun clearRange(from: LocalDate, to: LocalDate) {
            meals.value = meals.value.filterNot { it.date >= from.toString() && it.date <= to.toString() }
        }

        override fun observeCheckedItems(): Flow<Set<String>> = checked

        override suspend fun setChecked(key: String, checked: Boolean) {
            this.checked.value = if (checked) this.checked.value + key else this.checked.value - key
        }

        override suspend fun clearChecked() {
            checked.value = emptySet()
        }
    }

    private val dispatcher = UnconfinedTestDispatcher()
    private lateinit var repo: FakeRepository
    private val pantryRepo = mockk<PantryRepository>(relaxed = true) {
        every { observePantry() } returns flowOf(emptyList())
        every { observeShoppingExtras() } returns flowOf(emptyList())
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repo = FakeRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // 2026-12-17 is a Thursday; its week starts Monday 2026-12-14.
    private fun viewModel(today: String = "2026-12-17") = MealPlannerViewModel(
        ObserveMealPlanUseCase(repo),
        AddMealToPlanUseCase(repo),
        RemovePlannedMealUseCase(repo),
        ClearWeekPlanUseCase(repo),
        ObserveShoppingCheckedUseCase(repo),
        ToggleShoppingItemUseCase(repo),
        ClearShoppingChecksUseCase(repo),
        BuildShoppingListUseCase(),
        mockk<GetMealsUseCase>(relaxed = true),
        object : DateProvider {
            override fun todayKey() = today
        },
        ObserveShoppingExtrasUseCase(pantryRepo),
        ObservePantryUseCase(pantryRepo),
        RemoveShoppingExtraUseCase(pantryRepo),
        MoveBoughtToPantryUseCase(pantryRepo),
        com.kvrae.easykitchen.domain.usecases.ObserveDietProfileUseCase(
            mockk { every { profile } returns flowOf(com.kvrae.easykitchen.domain.model.DietProfile()) }
        ),
        com.kvrae.easykitchen.domain.usecases.CheckMealDietUseCase(),
        com.kvrae.easykitchen.domain.usecases.ObserveFoodLogUseCase(foodLog),
        com.kvrae.easykitchen.domain.usecases.LogFoodUseCase(foodLog),
        com.kvrae.easykitchen.domain.usecases.DeleteFoodUseCase(foodLog),
        com.kvrae.easykitchen.domain.usecases.ObserveRecipeInfoUseCase(
            mockk { every { observeInfo(any()) } answers { flowOf(recipeInfo) } }
        ),
        com.kvrae.easykitchen.domain.usecases.ObserveBodyProfileUseCase(foodLog),
        com.kvrae.easykitchen.domain.usecases.CalculateDailyNeedsUseCase(),
    )

    private val foodLog = com.kvrae.easykitchen.presentation.nutrition.FakeNutritionRepository()
    private var recipeInfo: com.kvrae.easykitchen.data.local.entity.RecipeInfo? =
        com.kvrae.easykitchen.data.local.entity.RecipeInfo("a", 40, 10, 30, "Easy", 4, 450, 1, 0)

    private fun planned(date: String, slot: MealSlot, id: String, ingredients: List<String> = emptyList()) =
        PlannedMeal(date = date, slot = slot.name, mealId = id, name = id, ingredients = ingredients)

    @Test
    fun `week starts on monday of current week`() {
        assertEquals(LocalDate.parse("2026-12-14"), viewModel().weekStart.value)
    }

    @Test
    fun `week starts on same day when today is monday`() {
        assertEquals(LocalDate.parse("2026-12-14"), viewModel("2026-12-14").weekStart.value)
    }

    @Test
    fun `meals are grouped into seven days and slots`() = runTest(dispatcher) {
        repo.meals.value = listOf(
            planned("2026-12-14", MealSlot.BREAKFAST, "a"),
            planned("2026-12-20", MealSlot.DINNER, "b"),
            planned("2026-12-21", MealSlot.DINNER, "next-week"),
        )
        val vm = viewModel()
        backgroundScope.launch { vm.week.collect {} }

        val week = vm.week.first { it.isNotEmpty() }
        assertEquals(7, week.size)
        assertEquals(listOf("a"), week[0].slots[MealSlot.BREAKFAST]!!.map { it.mealId })
        assertEquals(listOf("b"), week[6].slots[MealSlot.DINNER]!!.map { it.mealId })
        assertTrue(week.flatMap { it.slots.values.flatten() }.none { it.mealId == "next-week" })
    }

    @Test
    fun `next week shows that week's meals`() = runTest(dispatcher) {
        repo.meals.value = listOf(planned("2026-12-21", MealSlot.DINNER, "next-week"))
        val vm = viewModel()
        backgroundScope.launch { vm.week.collect {} }

        vm.nextWeek()
        advanceUntilIdle()

        assertEquals(LocalDate.parse("2026-12-21"), vm.week.value.first().date)
        assertEquals(listOf("next-week"), vm.week.value[0].slots[MealSlot.DINNER]!!.map { it.mealId })
    }

    @Test
    fun `shopping list reflects week meals and toggling`() = runTest(dispatcher) {
        repo.meals.value = listOf(planned("2026-12-15", MealSlot.LUNCH, "salad", listOf("Lettuce", "Tomato")))
        val vm = viewModel()
        backgroundScope.launch { vm.shoppingList.collect {} }

        val list = vm.shoppingList.first { it.isNotEmpty() }
        assertEquals(listOf("lettuce", "tomato"), list.map { it.key })

        vm.toggleItem(list.first())
        advanceUntilIdle()

        assertTrue(vm.shoppingList.value.single { it.key == "lettuce" }.isChecked)
        assertFalse(vm.shoppingList.value.first().isChecked)
    }

    @Test
    fun `adding a duplicate reports it`() = runTest(dispatcher) {
        val vm = viewModel()
        val messages = mutableListOf<com.kvrae.easykitchen.utils.UiText>()
        backgroundScope.launch { vm.messages.collect { messages += it } }

        val meal = com.kvrae.easykitchen.data.remote.dto.MealDetail(id = "1", name = "Curry")
        vm.addMeal(LocalDate.parse("2026-12-18"), MealSlot.DINNER, meal)
        vm.addMeal(LocalDate.parse("2026-12-18"), MealSlot.DINNER, meal)
        advanceUntilIdle()

        assertEquals(1, repo.meals.value.size)
        assertEquals(2, messages.size)
        assertEquals(
            com.kvrae.easykitchen.utils.UiText.Res(com.kvrae.easykitchen.R.string.kitchen_plan_already_planned),
            messages[1]
        )
    }

    @Test
    fun `checked items are moved to the pantry`() = runTest(dispatcher) {
        repo.meals.value = listOf(planned("2026-12-15", MealSlot.LUNCH, "salad", listOf("Lettuce", "Tomato")))
        repo.checked.value = setOf("lettuce")
        val vm = viewModel()
        backgroundScope.launch { vm.shoppingList.collect {} }
        vm.shoppingList.first { it.isNotEmpty() }

        vm.moveCheckedToPantry()
        advanceUntilIdle()

        io.mockk.coVerify { pantryRepo.moveBoughtToPantry(match { items -> items.map { it.key } == listOf("lettuce") }) }
    }

    @Test
    fun `a cleared week can be put back`() = runTest(dispatcher) {
        val week = listOf(planned("2026-12-15", MealSlot.LUNCH, "salad"), planned("2026-12-20", MealSlot.DINNER, "soup"))
        val nextWeek = planned("2026-12-21", MealSlot.DINNER, "next-week")
        repo.meals.value = week + nextWeek
        val vm = viewModel()
        backgroundScope.launch { vm.week.collect {} }

        val removed = vm.clearWeek()
        assertEquals(listOf("next-week"), repo.meals.value.map { it.mealId })

        vm.undoClearWeek(removed)
        assertEquals(setOf("salad", "soup", "next-week"), repo.meals.value.map { it.mealId }.toSet())
    }

    @Test
    fun `a planned meal marked as eaten is logged once, at its meal time`() = runTest(dispatcher) {
        val vm = viewModel()
        backgroundScope.launch { vm.eaten.collect {} }
        val lunch = planned("2026-12-16", MealSlot.LUNCH, "a").copy(id = 1)
        vm.markEaten(lunch)
        vm.markEaten(lunch)

        val eaten = vm.eaten.value.getValue(LocalDate.parse("2026-12-16")).single()
        assertEquals(450.0, eaten.calories, 0.0)
        assertEquals("LUNCH", eaten.time)
        assertTrue(eaten.isServingOf(lunch))

        vm.removeEaten(eaten)
        assertTrue(vm.eaten.value.isEmpty())
        vm.undoRemoveEaten(eaten)
        assertEquals(1, vm.eaten.value.size)
    }

    @Test
    fun `a recipe without calories isn't logged as zero`() = runTest(dispatcher) {
        recipeInfo = null
        viewModel().markEaten(planned("2026-12-16", MealSlot.LUNCH, "a").copy(id = 1))
        assertTrue(foodLog.food.value.isEmpty())
    }
}
