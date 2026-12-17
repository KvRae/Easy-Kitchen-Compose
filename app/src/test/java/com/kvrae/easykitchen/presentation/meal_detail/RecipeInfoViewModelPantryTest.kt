package com.kvrae.easykitchen.presentation.meal_detail

import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.local.entity.PantryItem
import com.kvrae.easykitchen.data.local.entity.ShoppingExtra
import com.kvrae.easykitchen.data.remote.dto.MealDetail
import com.kvrae.easykitchen.data.repository.DietProfileRepository
import com.kvrae.easykitchen.data.repository.PantryRepository
import com.kvrae.easykitchen.data.repository.RecipeInfoRepository
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.usecases.AddToShoppingListUseCase
import com.kvrae.easykitchen.domain.usecases.CheckMealDietUseCase
import com.kvrae.easykitchen.domain.usecases.GetRecipeInfoUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveDietProfileUseCase
import com.kvrae.easykitchen.domain.usecases.ObservePantryUseCase
import com.kvrae.easykitchen.utils.UiText
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecipeInfoViewModelPantryTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val pantry = MutableStateFlow(listOf(PantryItem(key = "chicken", name = "Chicken")))
    private val pantryRepo = mockk<PantryRepository>(relaxed = true) {
        every { observePantry() } returns pantry
    }
    private val infoRepo = mockk<RecipeInfoRepository> {
        coEvery { getInfo(any(), any()) } returns Result.failure(Exception("offline"))
        coEvery { getCached(any()) } returns null
    }
    private val dietRepo = mockk<DietProfileRepository> {
        every { profile } returns MutableStateFlow(DietProfile())
    }

    private val curry = MealDetail(
        id = "1", name = "Curry",
        ingredients = listOf("Chicken breast", "Salt", "Coconut milk", "", "Onion")
    )

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vm() = RecipeInfoViewModel(
        GetRecipeInfoUseCase(infoRepo),
        ObserveDietProfileUseCase(dietRepo),
        CheckMealDietUseCase(),
        ObservePantryUseCase(pantryRepo),
        AddToShoppingListUseCase(pantryRepo),
    )

    @Test
    fun `marks ingredients at home, staples included, and follows the pantry`() = runTest(dispatcher) {
        val vm = vm()
        backgroundScope.launch { vm.atHome.collect {} }
        vm.load(curry)
        assertEquals(listOf(true, true, false, false, false), vm.atHome.value)

        pantry.value = pantry.value + PantryItem(key = "onion", name = "Onions")
        assertEquals(listOf(true, true, false, false, true), vm.atHome.value)
    }

    @Test
    fun `adds only missing, non-blank ingredients to the shopping list`() = runTest(dispatcher) {
        val vm = vm()
        val messages = mutableListOf<UiText>()
        backgroundScope.launch { vm.atHome.collect {} }
        backgroundScope.launch { vm.messages.collect { messages += it } }
        vm.load(curry)

        val added = slot<List<ShoppingExtra>>()
        coEvery { pantryRepo.addShoppingExtras(capture(added)) } returns Unit
        vm.addMissingToShoppingList(curry)

        assertEquals(listOf("Coconut milk", "Onion"), added.captured.map { it.name })
        assertEquals("Curry", added.captured.first().forMeal)
        assertEquals(UiText.Plural(R.plurals.recipes_added_ingredients, 2), messages.last())
    }

    @Test
    fun `nothing to add when everything is at home`() = runTest(dispatcher) {
        pantry.value = listOf("Chicken", "Coconut milk", "Onion").map { PantryItem(key = it.lowercase(), name = it) }
        val vm = vm()
        val messages = mutableListOf<UiText>()
        backgroundScope.launch { vm.atHome.collect {} }
        backgroundScope.launch { vm.messages.collect { messages += it } }
        vm.load(curry)

        vm.addMissingToShoppingList(curry)
        coVerify(exactly = 0) { pantryRepo.addShoppingExtras(any()) }
        assertEquals(UiText.Res(R.string.recipes_already_have_everything), messages.last())
    }
}
