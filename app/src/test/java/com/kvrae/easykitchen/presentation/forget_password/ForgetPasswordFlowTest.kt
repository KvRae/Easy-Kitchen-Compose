package com.kvrae.easykitchen.presentation.forget_password

import com.kvrae.easykitchen.utils.UiText
import com.kvrae.easykitchen.R
import android.util.Log
import com.kvrae.easykitchen.data.remote.datasource.ForgetPasswordRemoteDataSourceImpl
import com.kvrae.easykitchen.data.remote.datasource.ResetPasswordRemoteDataSourceImpl
import com.kvrae.easykitchen.data.remote.datasource.VerifyOtpRemoteDataSourceImpl
import com.kvrae.easykitchen.data.repository.ForgetPasswordRepositoryImpl
import com.kvrae.easykitchen.domain.usecases.ForgetPasswordUseCase
import com.kvrae.easykitchen.domain.usecases.ResetPasswordUseCase
import com.kvrae.easykitchen.domain.usecases.VerifyResetCodeUseCase
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Runs the whole reset flow, from ViewModel to HTTP request, against a fake server. */
@OptIn(ExperimentalCoroutinesApi::class)
class ForgetPasswordFlowTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val logs = mutableListOf<String>()
    private val requests = mutableListOf<Pair<String, JsonObject>>()

    private var verifyBody = """{"message":"ok","verified":true,"resetToken":"$RESET_TOKEN"}"""
    private var resetResponse = HttpStatusCode.OK to """{"message":"ok","email":"$EMAIL"}"""

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        mockkStatic(Log::class)
        every { Log.d(any(), any()) } answers { logs += secondArg<String>(); 0 }
        every { Log.e(any(), any()) } answers { logs += secondArg<String>(); 0 }
        every { Log.e(any(), any(), any()) } answers { logs += secondArg<String>(); 0 }
    }

    @After
    fun tearDown() {
        unmockkStatic(Log::class)
        Dispatchers.resetMain()
    }

    private fun viewModel(): ForgetPasswordViewModel {
        val config = MockEngineConfig().apply {
            addHandler { request ->
                val step = request.url.encodedPath.substringAfterLast('/')
                val text = request.body.toByteArray().decodeToString()
                requests += step to Json.parseToJsonElement(text).jsonObject
                val (status, body) = when {
                    step.endsWith("forgot") -> HttpStatusCode.OK to """{"message":"sent","token":"$REQUEST_TOKEN"}"""
                    step.endsWith("verify") -> HttpStatusCode.OK to verifyBody
                    else -> resetResponse
                }
                respond(body, status, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
            }
        }
        // Same JSON settings as networkModule
        val client = HttpClient(MockEngine(config)) {
            install(ContentNegotiation) { json(Json { isLenient = true; ignoreUnknownKeys = true }) }
        }
        val repository = ForgetPasswordRepositoryImpl(
            ForgetPasswordRemoteDataSourceImpl(client),
            VerifyOtpRemoteDataSourceImpl(client),
            ResetPasswordRemoteDataSourceImpl(client)
        )
        return ForgetPasswordViewModel(
            ForgetPasswordUseCase(repository),
            VerifyResetCodeUseCase(repository),
            ResetPasswordUseCase(repository)
        )
    }

    private suspend fun ForgetPasswordViewModel.verified() = apply {
        requestPasswordReset(EMAIL)
        emailInputState.first { it is EmailInputState.Success }
        verifyResetCode(CODE)
        otpVerificationState.first { it is OtpVerificationState.Success }
    }

    private suspend fun ForgetPasswordViewModel.reset(): PasswordResetState {
        resetPassword(PASSWORD)
        return passwordResetState.first { it !is PasswordResetState.Idle && it !is PasswordResetState.Loading }
    }

    private fun JsonObject.text(key: String) = getValue(key).jsonPrimitive.content

    @Test
    fun `the token from verify is sent with the new password`() = runTest(dispatcher) {
        assertEquals(PasswordResetState.Success, viewModel().verified().reset())

        assertEquals(REQUEST_TOKEN, requests[1].second.text("token"))
        val body = requests.last().second
        assertEquals(RESET_TOKEN, body.text("resetToken"))
        assertEquals(PASSWORD, body.text("password"))
    }

    @Test
    fun `a server without reset tokens still gets the email and password only`() = runTest(dispatcher) {
        verifyBody = """{"message":"ok","verified":true}"""

        assertEquals(PasswordResetState.Success, viewModel().verified().reset())
        assertEquals(setOf("email", "password"), requests.last().second.keys)
        assertEquals(EMAIL, requests.last().second.text("email"))
    }

    @Test
    fun `an expired verification is reported separately and the flow can restart`() = runTest(dispatcher) {
        resetResponse = HttpStatusCode.Forbidden to """{"error":"Please verify a reset code"}"""
        val viewModel = viewModel().verified()
        assertEquals(PasswordResetState.VerificationExpired, viewModel.reset())

        viewModel.resetState()
        assertEquals(EmailInputState.Idle, viewModel.emailInputState.value)
        assertEquals(OtpVerificationState.Idle, viewModel.otpVerificationState.value)
        assertEquals(PasswordResetState.Idle, viewModel.passwordResetState.value)

        // Nothing from the first attempt is reused
        verifyBody = """{"message":"ok","verified":true,"resetToken":"second"}"""
        resetResponse = HttpStatusCode.OK to """{"message":"ok"}"""
        assertEquals(PasswordResetState.Success, viewModel.verified().reset())
        assertEquals("second", requests.last().second.text("resetToken"))
    }

    @Test
    fun `other reset errors keep the user on the password step`() = runTest(dispatcher) {
        resetResponse = HttpStatusCode.BadRequest to """{"error":"Too short"}"""
        assertEquals(PasswordResetState.Error(UiText.Res(R.string.account_password_too_short)), viewModel().verified().reset())
    }

    @Test
    fun `codes, tokens, passwords and emails are never logged`() = runTest(dispatcher) {
        viewModel().verified().reset()
        assertTrue(logs.isNotEmpty())
        listOf(CODE, REQUEST_TOKEN, RESET_TOKEN, PASSWORD, EMAIL).forEach { secret ->
            assertFalse(secret, logs.any { it.contains(secret) })
        }
    }

    private companion object {
        const val EMAIL = "ann@example.com"
        const val CODE = "482913"
        const val REQUEST_TOKEN = "request-token"
        const val RESET_TOKEN = "reset-token"
        const val PASSWORD = "new-password"
    }
}
