package com.kvrae.easykitchen.utils

import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.domain.exceptions.AuthException
import com.kvrae.easykitchen.domain.exceptions.ServerException
import io.ktor.client.plugins.HttpRequestTimeoutException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import org.junit.Assert.assertEquals
import org.junit.Test

class ErrorTextTest {
    private val fallback = R.string.recipes_error_load

    private fun assertText(id: Int, error: Throwable?) = assertEquals(UiText.Res(id), authErrorText(error, fallback))

    @Test
    fun `connection problems are told apart by their kind`() {
        assertText(R.string.account_error_timeout, HttpRequestTimeoutException("https://example.com", 90_000))
        assertText(R.string.account_error_timeout, SocketTimeoutException())
        assertText(R.string.account_error_unable_to_connect, UnknownHostException("Unable to resolve host"))
        assertText(R.string.account_error_unable_to_connect, Exception("wrapped", UnknownHostException()))
    }

    @Test
    fun `error answers are told apart by their status`() {
        assertText(R.string.account_error_service_unavailable, ServerException(503, "<html>Bad gateway</html>"))
        assertText(R.string.account_error_too_many_tries, ServerException(429))
        assertText(fallback, ServerException(418))
    }

    @Test
    fun `an unexpected error never shows its own message`() {
        assertText(fallback, IllegalStateException("No transformation found: class io.ktor.utils.io.ByteChannelNative"))
        assertText(fallback, null)
    }

    @Test
    fun `refusals say what to do`() {
        assertText(R.string.account_login_error_invalid_credentials, AuthException.Login.InvalidCredentials())
        assertText(R.string.account_fp_error_no_account, AuthException.PasswordRecovery.UserNotFound())
        assertText(R.string.account_error_wrong_code, AuthException.OtpVerification.InvalidCode())
    }
}
