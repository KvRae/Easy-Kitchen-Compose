package com.kvrae.easykitchen.presentation.cook

import kotlinx.coroutines.flow.MutableSharedFlow
import com.kvrae.easykitchen.domain.usecases.ObserveEmailConfirmedUseCase
import com.kvrae.easykitchen.data.repository.AccountRepository
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.remote.dto.MealDetail
import com.kvrae.easykitchen.data.repository.DietProfileRepository
import com.kvrae.easykitchen.data.repository.ChefRepository
import com.kvrae.easykitchen.data.repository.PantryRepository
import com.kvrae.easykitchen.domain.model.AiException
import com.kvrae.easykitchen.domain.model.AiProblem
import com.kvrae.easykitchen.domain.model.AiQuota
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.model.MessageLimitStatus
import com.kvrae.easykitchen.domain.usecases.BuildChefContextUseCase
import com.kvrae.easykitchen.domain.usecases.AskChefUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveChefLimitUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveDietProfileUseCase
import com.kvrae.easykitchen.domain.usecases.ObservePantryUseCase
import com.kvrae.easykitchen.domain.usecases.RefreshChefLimitUseCase
import com.kvrae.easykitchen.domain.util.DateProvider
import com.kvrae.easykitchen.utils.UiText
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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
class CookChefViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val left = MutableStateFlow<MessageLimitStatus>(MessageLimitStatus.Allowed(5, 5))
    private val chef = mockk<ChefRepository>(relaxUnitFun = true) { every { limit } returns left }
    private val diet = mockk<DietProfileRepository> { every { profile } returns MutableStateFlow(DietProfile()) }
    private val pantry = mockk<PantryRepository>(relaxed = true) { every { observePantry() } returns MutableStateFlow(emptyList()) }
    private val dates = object : DateProvider { override fun todayKey() = "2026-12-17" }
    private val confirmed = MutableSharedFlow<Unit>()
    private val account = mockk<AccountRepository> { every { emailConfirmed } returns confirmed }
    private val meal = MealDetail(id = "1", name = "Pilaf", ingredients = listOf("Rice"), measures = listOf("1 cup"))
    private val steps = listOf("Rinse the rice.", "Simmer 15 minutes.")

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun vm() = CookChefViewModel(
        AskChefUseCase(chef),
        ObserveChefLimitUseCase(chef),
        RefreshChefLimitUseCase(chef),
        ObserveDietProfileUseCase(diet),
        ObservePantryUseCase(pantry),
        BuildChefContextUseCase(),
        dates,
        ObserveEmailConfirmedUseCase(account),
    )

    @Test
    fun `sends the recipe and current step, then shows the answer`() = runTest(dispatcher) {
        val prompt = slot<String>()
        coEvery { chef.ask(capture(prompt)) } returns Result.success("  Cover it and wait.  ")
        val vm = vm()
        vm.ask(meal, steps, 1, "Lid on or off?")

        assertTrue(prompt.captured.contains("\"Pilaf\""))
        assertTrue(prompt.captured.contains("Current step: Simmer 15 minutes."))
        assertTrue(prompt.captured.endsWith("My question: Lid on or off?"))
        val ex = vm.exchanges.value.single()
        assertEquals("Cover it and wait.", ex.answer)
        assertEquals(1, ex.stepIndex)
    }

    @Test
    fun `out of daily questions shows the server's limit`() = runTest(dispatcher) {
        coEvery { chef.ask(any()) } returns Result.failure(AiException(AiProblem.DEVICE_LIMIT, AiQuota(0, 5)))
        val vm = vm()
        vm.ask(meal, steps, 0, "Help?")

        assertEquals(UiText.Plural(R.plurals.account_chat_limit_reached, 5), vm.exchanges.value.single().error)
    }

    @Test
    fun `the limit comes from the server when the sheet opens`() = runTest(dispatcher) {
        coEvery { chef.refreshLimit() } answers { left.value = MessageLimitStatus.Allowed(2, 5) }
        assertEquals(MessageLimitStatus.Allowed(2, 5), vm().limit.value)
    }

    @Test
    fun `a follow-up carries the previous answer`() = runTest(dispatcher) {
        val prompts = mutableListOf<String>()
        coEvery { chef.ask(capture(prompts)) } returns Result.success("Use stock.")
        val vm = vm()
        vm.ask(meal, steps, 0, "No water?")
        vm.ask(meal, steps, 0, "How much?")

        assertTrue(prompts[1].contains("I asked before: No water?\nYou answered: Use stock."))
        assertEquals(2, vm.exchanges.value.size)
    }

    @Test
    fun `a question refused for the email is asked again once it is confirmed`() = runTest(dispatcher) {
        coEvery { chef.ask(any()) } returns Result.failure(AiException(AiProblem.EMAIL_UNCONFIRMED))
        val vm = vm()
        vm.ask(meal, steps, 0, "Help?")
        coEvery { chef.ask(any()) } returns Result.success("Stir.")
        confirmed.emit(Unit)
        confirmed.emit(Unit)

        val exchange = vm.exchanges.value.single()
        assertEquals("Stir.", exchange.answer)
        assertEquals(null, exchange.error)
        coVerify(exactly = 2) { chef.ask(any()) }
    }

    @Test
    fun `blank questions are ignored`() = runTest(dispatcher) {
        val vm = vm()
        vm.ask(meal, steps, 0, "   ")
        assertTrue(vm.exchanges.value.isEmpty())
        coVerify(exactly = 0) { chef.ask(any()) }
    }
}
