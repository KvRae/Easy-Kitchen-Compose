package com.kvrae.easykitchen.utils

import androidx.annotation.StringRes
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.domain.exceptions.AuthException
import com.kvrae.easykitchen.domain.exceptions.ServerException
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import java.io.IOException
import java.net.SocketTimeoutException
import java.nio.channels.UnresolvedAddressException

/**
 * The translated message for a failed request. It is chosen by the kind of error: the error's own
 * message is technical, in English and can be long, so it must never be shown.
 * [fallback] says what didn't work, for errors nobody expected.
 */
fun requestErrorText(error: Throwable?, @StringRes fallback: Int): UiText {
    val causes = generateSequence(error) { it.cause }.take(MAX_CAUSES).toList()
    val status = causes.firstNotNullOfOrNull { (it as? ServerException)?.status }
    return UiText.Res(
        when {
            status == TOO_MANY_REQUESTS -> R.string.account_error_too_many_tries
            status != null && status >= 500 -> R.string.account_error_service_unavailable
            // These are IOExceptions too, so they come first
            causes.any { it is HttpRequestTimeoutException || it is SocketTimeoutException || it is ConnectTimeoutException } ->
                R.string.account_error_timeout
            causes.any { it is IOException || it is UnresolvedAddressException } -> R.string.account_error_unable_to_connect
            else -> fallback
        }
    )
}

/** Like [requestErrorText], for signing in and resetting a password. */
fun authErrorText(error: Throwable?, @StringRes fallback: Int): UiText = when (error) {
    is AuthException -> UiText.Res(
        when (error) {
            is AuthException.Login.InvalidCredentials -> R.string.account_login_error_invalid_credentials
            is AuthException.Login.EmailInUse -> R.string.account_google_email_in_use
            is AuthException.PasswordRecovery.InvalidEmail -> R.string.account_invalid_email
            is AuthException.PasswordRecovery.UserNotFound,
            is AuthException.PasswordReset.AccountNotFound -> R.string.account_fp_error_no_account
            is AuthException.OtpVerification.InvalidCode -> R.string.account_error_wrong_code
            is AuthException.OtpVerification.ExpiredCode -> R.string.account_error_expired_code
            is AuthException.PasswordReset.WeakPassword -> R.string.account_password_too_short
            is AuthException.PasswordReset.VerificationExpired -> R.string.account_fp_error_verification_expired
        }
    )
    else -> requestErrorText(error, fallback)
}

private const val MAX_CAUSES = 5
private const val TOO_MANY_REQUESTS = 429
