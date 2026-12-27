package com.kvrae.easykitchen.data.remote.datasource

import android.util.Log
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.repository.LoginRepositoryImpl
import com.kvrae.easykitchen.utils.UiText
import com.kvrae.easykitchen.utils.authErrorText
import com.kvrae.easykitchen.data.remote.dto.GoogleAuthRequest
import com.kvrae.easykitchen.domain.exceptions.AuthException
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import io.mockk.every
import io.mockk.mockkStatic
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GoogleLoginRemoteDataSourceTest {
    private var sentTo = ""
    private var sentBody = ""

    @Before
    fun setup() {
        mockkStatic(Log::class)
        every { Log.w(any(), any<String>(), any()) } returns 0
    }

    private fun source(status: HttpStatusCode, body: String, type: String = "application/json") = LoginRemoteDataSourceImpl(
        HttpClient(MockEngine { request ->
            sentTo = request.url.toString()
            sentBody = request.body.toByteArray().decodeToString()
            respond(body, status, headersOf(HttpHeaders.ContentType, type))
        }) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
    )

    @Test
    fun `sends only the token and reads the account`() = runTest {
        val response = source(
            HttpStatusCode.OK,
            """{"message":"ok","user":{"id":"1","username":"Sam","email":"s@example.com"},"token":"t","refreshToken":"r"}"""
        ).loginWithGoogle(GoogleAuthRequest("google-token"))

        assertTrue(sentTo.endsWith("auth/google"))
        assertEquals("""{"idToken":"google-token"}""", sentBody)
        assertEquals("Sam", response.user.username)
        assertEquals("t", response.token)
    }

    @Test
    fun `an email that has a password account is reported as such`() = runTest {
        val error = runCatching {
            source(HttpStatusCode.Conflict, """{"error":"exists","code":"email_in_use"}""")
                .loginWithGoogle(GoogleAuthRequest("google-token"))
        }.exceptionOrNull()
        assertTrue(error is AuthException.Login.EmailInUse)
    }

    @Test
    fun `a web page instead of an answer gives a short translated message`() = runTest {
        listOf(HttpStatusCode.BadGateway to R.string.account_error_service_unavailable, HttpStatusCode.OK to R.string.account_google_failed)
            .forEach { (status, text) ->
                val error = LoginRepositoryImpl(source(status, "<html>Starting</html>", "text/html")).loginWithGoogle("google-token").exceptionOrNull()
                assertEquals(UiText.Res(text), authErrorText(error, R.string.account_google_failed))
            }
    }
}
