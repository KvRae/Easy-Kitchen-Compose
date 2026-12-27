package com.kvrae.easykitchen.presentation.chat

import kotlinx.coroutines.flow.MutableSharedFlow
import com.kvrae.easykitchen.domain.usecases.ObserveEmailConfirmedUseCase
import com.kvrae.easykitchen.data.repository.AccountRepository
import com.kvrae.easykitchen.data.repository.DietProfileRepository
import com.kvrae.easykitchen.data.repository.ChefRepository
import com.kvrae.easykitchen.data.repository.PantryRepository
import com.kvrae.easykitchen.domain.model.AiException
import com.kvrae.easykitchen.domain.model.AiProblem
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.model.MessageLimitStatus
import com.kvrae.easykitchen.domain.usecases.BuildChefContextUseCase
import com.kvrae.easykitchen.domain.usecases.AskChefUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveChefLimitUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveDietProfileUseCase
import com.kvrae.easykitchen.domain.usecases.ObservePantryUseCase
import com.kvrae.easykitchen.domain.usecases.RefreshChefLimitUseCase
import com.kvrae.easykitchen.domain.util.DateProvider
import io.mockk.coEvery
import io.mockk.coVerify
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

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val left = MutableStateFlow<MessageLimitStatus>(MessageLimitStatus.Allowed(5, 5))
    private val chef = mockk<ChefRepository>(relaxUnitFun = true) { every { limit } returns left }
    private val diet = mockk<DietProfileRepository> { every { profile } returns MutableStateFlow(DietProfile()) }
    private val pantry = mockk<PantryRepository>(relaxed = true) { every { observePantry() } returns MutableStateFlow(emptyList()) }
    private val dates = object : DateProvider { override fun todayKey() = "2026-12-17" }
    private val confirmed = MutableSharedFlow<Unit>()
    private val account = mockk<AccountRepository> { every { emailConfirmed } returns confirmed }

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun vm() = ChatViewModel(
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
    fun `a question refused for the email is asked again once it is confirmed`() = runTest(dispatcher) {
        coEvery { chef.ask(any()) } returns Result.failure(AiException(AiProblem.EMAIL_UNCONFIRMED))
        val vm = vm()
        vm.userMessage = "Soup?"
        vm.sendMessage()
        assertEquals(AiProblem.EMAIL_UNCONFIRMED, (vm.chatState.value as ChatState.Error).problem)

        coEvery { chef.ask(any()) } returns Result.success("Lentil.")
        confirmed.emit(Unit)
        assertEquals(ChatState.Success("Lentil."), vm.chatState.value)
        assertEquals(listOf(Message(Role.USER, "Soup?"), Message(Role.ASSISTANT, "Lentil.")), vm.chatMessages.toList())
    }

    @Test
    fun `other failures are not asked again`() = runTest(dispatcher) {
        coEvery { chef.ask(any()) } returns Result.failure(AiException(AiProblem.OFFLINE))
        val vm = vm()
        vm.userMessage = "Soup?"
        vm.sendMessage()
        confirmed.emit(Unit)
        coVerify(exactly = 1) { chef.ask(any()) }
    }
}
