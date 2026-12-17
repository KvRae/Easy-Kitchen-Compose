package com.kvrae.easykitchen.presentation.cook

import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.remote.dto.MealDetail
import com.kvrae.easykitchen.data.repository.DietProfileRepository
import com.kvrae.easykitchen.data.repository.GeminiRepository
import com.kvrae.easykitchen.data.repository.PantryRepository
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.model.MessageLimitStatus
import com.kvrae.easykitchen.domain.repository.MessageLimitRepository
import com.kvrae.easykitchen.domain.usecases.BuildChefContextUseCase
import com.kvrae.easykitchen.domain.usecases.GeminiChatUseCase
import com.kvrae.easykitchen.domain.usecases.GetMessageLimitStatusUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveDietProfileUseCase
import com.kvrae.easykitchen.domain.usecases.ObservePantryUseCase
import com.kvrae.easykitchen.domain.usecases.TryConsumeMessageUseCase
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
    private val gemini = mockk<GeminiRepository>()
    private val limits = mockk<MessageLimitRepository> {
        coEvery { getStatus(any()) } returns MessageLimitStatus.Allowed(5, 5)
        coEvery { tryConsume(any()) } returns MessageLimitStatus.Allowed(4, 5)
    }
    private val diet = mockk<DietProfileRepository> { every { profile } returns MutableStateFlow(DietProfile()) }
    private val pantry = mockk<PantryRepository>(relaxed = true) { every { observePantry() } returns MutableStateFlow(emptyList()) }
    private val dates = object : DateProvider { override fun todayKey() = "2026-12-17" }
    private val meal = MealDetail(id = "1", name = "Pilaf", ingredients = listOf("Rice"), measures = listOf("1 cup"))
    private val steps = listOf("Rinse the rice.", "Simmer 15 minutes.")

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun vm() = CookChefViewModel(
        GeminiChatUseCase(gemini),
        TryConsumeMessageUseCase(limits),
        GetMessageLimitStatusUseCase(limits),
        ObserveDietProfileUseCase(diet),
        ObservePantryUseCase(pantry),
        BuildChefContextUseCase(),
        dates,
    )

    @Test
    fun `sends the recipe and current step, then shows the answer`() = runTest(dispatcher) {
        val prompt = slot<String>()
        coEvery { gemini.sendMessage(capture(prompt)) } returns Result.success("  Cover it and wait.  ")
        val vm = vm()
        vm.ask(meal, steps, 1, "Lid on or off?")

        assertTrue(prompt.captured.contains("\"Pilaf\""))
        assertTrue(prompt.captured.contains("Current step: Simmer 15 minutes."))
        assertTrue(prompt.captured.endsWith("My question: Lid on or off?"))
        val ex = vm.exchanges.value.single()
        assertEquals("Cover it and wait.", ex.answer)
        assertEquals(1, ex.stepIndex)
        assertEquals(MessageLimitStatus.Allowed(4, 5), vm.limit.value)
    }

    @Test
    fun `out of daily questions shows the limit and never calls Gemini`() = runTest(dispatcher) {
        coEvery { limits.tryConsume(any()) } returns MessageLimitStatus.LimitReached(5)
        val vm = vm()
        vm.ask(meal, steps, 0, "Help?")

        assertEquals(UiText.Plural(R.plurals.account_chat_limit_reached, 5), vm.exchanges.value.single().error)
        coVerify(exactly = 0) { gemini.sendMessage(any()) }
    }

    @Test
    fun `a follow-up carries the previous answer`() = runTest(dispatcher) {
        val prompts = mutableListOf<String>()
        coEvery { gemini.sendMessage(capture(prompts)) } returns Result.success("Use stock.")
        val vm = vm()
        vm.ask(meal, steps, 0, "No water?")
        vm.ask(meal, steps, 0, "How much?")

        assertTrue(prompts[1].contains("I asked before: No water?\nYou answered: Use stock."))
        assertEquals(2, vm.exchanges.value.size)
    }

    @Test
    fun `blank questions are ignored`() = runTest(dispatcher) {
        val vm = vm()
        vm.ask(meal, steps, 0, "   ")
        assertTrue(vm.exchanges.value.isEmpty())
        coVerify(exactly = 0) { limits.tryConsume(any()) }
    }
}
