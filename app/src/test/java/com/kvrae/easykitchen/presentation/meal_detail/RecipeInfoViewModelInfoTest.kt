package com.kvrae.easykitchen.presentation.meal_detail

import com.kvrae.easykitchen.data.local.entity.RecipeInfo
import com.kvrae.easykitchen.data.remote.dto.MealDetail
import com.kvrae.easykitchen.data.repository.DietProfileRepository
import com.kvrae.easykitchen.data.repository.PantryRepository
import com.kvrae.easykitchen.data.repository.RecipeInfoRepository
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.usecases.AddToShoppingListUseCase
import com.kvrae.easykitchen.domain.usecases.CheckMealDietUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveDietProfileUseCase
import com.kvrae.easykitchen.domain.usecases.ObservePantryUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveRecipeInfoUseCase
import io.mockk.every
import io.mockk.mockk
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecipeInfoViewModelInfoTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val saved = MutableStateFlow<RecipeInfo?>(null)
    private val infoRepo = mockk<RecipeInfoRepository> {
        every { observeInfo("1") } returns saved
    }
    private val info = RecipeInfo("1", 30, 10, 20, "Easy", 4, 450, 1, 0L)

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

    private fun vm() = RecipeInfoViewModel(
        ObserveRecipeInfoUseCase(infoRepo),
        ObserveDietProfileUseCase(dietRepo),
        CheckMealDietUseCase(),
        ObservePantryUseCase(pantryRepo),
        AddToShoppingListUseCase(pantryRepo),
    )

    @Test
    fun `saved info shows straight away`() = runTest(dispatcher) {
        saved.value = info
        val vm = vm()
        backgroundScope.launch { vm.info.collect {} }
        vm.load(curry)
        assertEquals(info, vm.info.value)
    }

    @Test
    fun `info shows by itself when the server's recipes arrive`() = runTest(dispatcher) {
        val vm = vm()
        backgroundScope.launch { vm.info.collect {} }
        vm.load(curry)
        assertNull(vm.info.value)
        saved.value = info
        assertEquals(info, vm.info.value)
    }
}
