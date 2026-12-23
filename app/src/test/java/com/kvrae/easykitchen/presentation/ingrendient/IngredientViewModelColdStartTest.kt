package com.kvrae.easykitchen.presentation.ingrendient

import com.kvrae.easykitchen.data.repository.FakeRecipeTexts
import android.util.Log
import com.kvrae.easykitchen.data.remote.dto.IngredientResponse
import com.kvrae.easykitchen.data.repository.IngredientRepository
import com.kvrae.easykitchen.data.repository.PantryRepository
import com.kvrae.easykitchen.domain.usecases.AddToPantryUseCase
import com.kvrae.easykitchen.domain.usecases.ClearPantryUseCase
import com.kvrae.easykitchen.domain.usecases.GetIngredientsUseCase
import com.kvrae.easykitchen.domain.usecases.ObservePantryUseCase
import com.kvrae.easykitchen.domain.usecases.RemoveFromPantryUseCase
import com.kvrae.easykitchen.domain.usecases.SetPantryExpiryUseCase
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.flowOf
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
class IngredientViewModelColdStartTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private var updates = Channel<Result<List<IngredientResponse>>>(Channel.UNLIMITED)
    private var loads = 0

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        mockkStatic(Log::class)
        every { Log.e(any(), any(), any()) } returns 0
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    private fun viewModel(): IngredientViewModel {
        val pantry = mockk<PantryRepository> { every { observePantry() } returns flowOf(emptyList()) }
        return IngredientViewModel(
            GetIngredientsUseCase(object : IngredientRepository {
                override fun observeIngredients() = updates.consumeAsFlow().also { loads++ }
            }),
            ObservePantryUseCase(pantry),
            AddToPantryUseCase(pantry),
            RemoveFromPantryUseCase(pantry),
            ClearPantryUseCase(pantry),
            SetPantryExpiryUseCase(pantry),
            FakeRecipeTexts(),
        )
    }

    @Test
    fun `a new user waits on one request and can retry when it fails`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.getIngredients()
        assertEquals(1, loads)
        assertEquals(IngredientState.Loading, vm.ingredientsState.value)

        updates.send(Result.failure(Exception("timeout")))
        updates.close()
        assertTrue(vm.ingredientsState.value is IngredientState.Error)
        assertTrue(vm.filteredIngredientsState.value is IngredientState.Error)

        updates = Channel(Channel.UNLIMITED)
        vm.getIngredients()
        assertEquals(IngredientState.Loading, vm.ingredientsState.value)
    }

    @Test
    fun `ingredients stay visible when a refresh fails`() = runTest(dispatcher) {
        val vm = viewModel()
        updates.send(Result.success(listOf(mockk(relaxed = true))))
        updates.close()

        updates = Channel(Channel.UNLIMITED)
        vm.getIngredients()
        updates.send(Result.failure(Exception("timeout")))
        assertEquals(2, loads)
        assertTrue(vm.ingredientsState.value is IngredientState.Success)
        assertTrue(vm.filteredIngredientsState.value is IngredientState.Success)
    }
}
