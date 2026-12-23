package com.kvrae.easykitchen.presentation.login

import android.app.Activity
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialUnknownException
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.remote.dto.LoginResponse
import com.kvrae.easykitchen.data.remote.dto.User
import com.kvrae.easykitchen.data.repository.AuthRepository
import com.kvrae.easykitchen.data.repository.LoginRepository
import com.kvrae.easykitchen.domain.exceptions.AuthException
import com.kvrae.easykitchen.domain.usecases.GoogleSignInUseCase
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
class GoogleAuthViewModelTest {
    private val activity = mockk<Activity>()
    private val auth = mockk<AuthRepository>()
    private val login = mockk<LoginRepository>()
    private val saved = mutableListOf<User>()

    @Before
    fun setup() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun signIn(): GoogleAuthState {
        val viewModel = GoogleAuthViewModel(GoogleSignInUseCase(auth, login)) { response, remember -> if (remember) saved += response.user }
        viewModel.signIn(activity, "web-client")
        return viewModel.googleAuthState.value
    }

    private fun googleReturns(result: Result<String>) = coEvery { auth.getGoogleIdToken(activity, any()) } returns result
    private fun error(id: Int) = GoogleAuthState.Error(UiText.Res(id))

    @Test
    fun `saves the account returned by the server`() {
        val user = User(username = "Sam", email = "s@example.com")
        googleReturns(Result.success("google-token"))
        coEvery { login.loginWithGoogle("google-token") } returns Result.success(LoginResponse(user = user, token = "t"))

        assertEquals(GoogleAuthState.Success(user), signIn())
        assertEquals(listOf(user), saved)
    }

    @Test
    fun `is not logged in when the server refuses`() {
        googleReturns(Result.success("google-token"))
        coEvery { login.loginWithGoogle(any()) } returns Result.failure(AuthException.Login.EmailInUse())
        assertEquals(error(R.string.account_google_email_in_use), signIn())

        coEvery { login.loginWithGoogle(any()) } returns Result.failure(AuthException.Login.InvalidCredentials())
        assertEquals(error(R.string.account_google_failed), signIn())
        assertEquals(emptyList<User>(), saved)
    }

    @Test
    fun `closing the account chooser shows no error, but Google problems do`() {
        googleReturns(Result.failure(GetCredentialCancellationException("activity is cancelled by the user.")))
        assertEquals(GoogleAuthState.Idle, signIn())

        googleReturns(Result.failure(GetCredentialCancellationException("[16] Account reauth failed.")))
        assertEquals(error(R.string.account_google_unavailable), signIn())

        googleReturns(Result.failure(GetCredentialUnknownException("no")))
        assertEquals(error(R.string.account_google_auth_service_unavailable), signIn())
        coVerify(exactly = 0) { login.loginWithGoogle(any()) }
    }
}
