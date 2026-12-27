package com.kvrae.easykitchen.presentation.register

import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.remote.dto.CodeSentResponse
import com.kvrae.easykitchen.data.repository.AccountRepository
import com.kvrae.easykitchen.domain.usecases.ConfirmSignUpUseCase
import com.kvrae.easykitchen.domain.usecases.SignUpUseCase
import com.kvrae.easykitchen.utils.UiText
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RegisterViewModelTest {
    private val accounts = mockk<AccountRepository> {
        coEvery { signUp(any(), any(), any()) } returns Result.success(CodeSentResponse("a@b.c", "token"))
    }

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `a password needs 8 characters, as when resetting it`() {
        val vm = RegisterViewModel(SignUpUseCase(accounts), ConfirmSignUpUseCase(accounts))
        vm.username.value = "cook"
        vm.email.value = "a@b.c"
        fun signUpWith(password: String) {
            vm.password.value = password
            vm.confirmPassword.value = password
            vm.register()
        }

        signUpWith("seven77")
        assertEquals(UiText.Res(R.string.account_password_too_short), vm.flow.state.value.error)
        coVerify(exactly = 0) { accounts.signUp(any(), any(), any()) }

        signUpWith("eight888")
        assertEquals("a@b.c", vm.flow.state.value.email)
    }
}
