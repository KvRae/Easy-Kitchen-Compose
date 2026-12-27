package com.kvrae.easykitchen.data.remote.datasource

import android.util.Log
import com.kvrae.easykitchen.data.remote.dto.ConfirmCodeRequest
import com.kvrae.easykitchen.data.remote.dto.RegisterRequest
import com.kvrae.easykitchen.data.session.FakeSessionServer
import com.kvrae.easykitchen.data.session.MemorySessionStore
import com.kvrae.easykitchen.data.session.SessionManager
import com.kvrae.easykitchen.data.session.signedIn
import com.kvrae.easykitchen.domain.model.AccountException
import com.kvrae.easykitchen.domain.model.AccountProblem
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import java.io.IOException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class AccountRemoteDataSourceTest {
    private val requests = mutableListOf<HttpRequestData>()

    @Before
    fun setUp() {
        mockkStatic(Log::class)
        every { Log.w(any(), any<String>()) } returns 0
    }

    @After
    fun tearDown() = unmockkStatic(Log::class)

    private fun source(status: Int = 200, session: SessionManager = signedIn(), body: () -> String) = AccountRemoteDataSourceImpl(
        HttpClient(MockEngine { request ->
            requests += request
            respond(body(), HttpStatusCode.fromValue(status), headersOf("Content-Type", "application/json"))
        }) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } },
        session,
    )

    private suspend fun problem(request: suspend () -> Unit) =
        (runCatching { request() }.exceptionOrNull() as AccountException).problem

    @Test
    fun `signing up sends the details, and confirming returns the new session`() = runTest {
        val sent = source { """{"message":"x","email":"a@b.c","token":"t"}""" }.signUp(RegisterRequest("Sam", "a@b.c", "secret1"))
        assertEquals("a@b.c" to "t", sent.email to sent.token)
        assertEquals("""{"username":"Sam","email":"a@b.c","password":"secret1"}""", String(requests.single().body.toByteArray()))
        assertNull(requests.single().headers["Authorization"])

        val login = source(201) { """{"user":{"id":"1","username":"Sam","email":"a@b.c"},"token":"access","refreshToken":"refresh","expiresIn":900}""" }
            .confirmSignUp(ConfirmCodeRequest("t", "123456"))
        assertEquals(listOf("access", "refresh", 900L), listOf(login.token, login.refreshToken, login.expiresIn))
    }

    @Test
    fun `an existing account confirms its email with its session`() = runTest {
        source { """{"email":"a@b.c","token":"t"}""" }.sendEmailCode()
        source { "{}" }.confirmEmail(ConfirmCodeRequest("t", "123456"))
        assertEquals(listOf("Bearer access-1", "Bearer access-1"), requests.map { it.headers["Authorization"] })

        val signedOut = SessionManager(MemorySessionStore(), FakeSessionServer())
        assertEquals(AccountProblem.SIGNED_OUT, problem { source(session = signedOut) { "{}" }.sendEmailCode() })
    }

    @Test
    fun `server answers become problems`() = runTest {
        mapOf(
            "account_exists" to AccountProblem.ACCOUNT_EXISTS, "invalid" to AccountProblem.INVALID_DETAILS,
            "wrong_code" to AccountProblem.WRONG_CODE, "expired" to AccountProblem.EXPIRED_CODE,
            "too_many" to AccountProblem.TOO_MANY_CODES, "email_failed" to AccountProblem.EMAIL_FAILED,
            "other" to AccountProblem.UNAVAILABLE,
        ).forEach { (code, expected) ->
            assertEquals(expected, problem { source(400) { """{"error":"x","code":"$code"}""" }.confirmSignUp(ConfirmCodeRequest("t", "1")) })
        }
        assertEquals(AccountProblem.UNAVAILABLE, problem { source(502) { "<html>" }.confirmSignUp(ConfirmCodeRequest("t", "1")) })
        assertEquals(AccountProblem.OFFLINE, problem { source { throw IOException("no network") }.confirmSignUp(ConfirmCodeRequest("t", "1")) })
    }
}
