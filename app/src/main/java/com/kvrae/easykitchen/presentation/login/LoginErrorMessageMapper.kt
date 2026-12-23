package com.kvrae.easykitchen.presentation.login

import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.domain.exceptions.AuthException
import com.kvrae.easykitchen.utils.UiText

/**
 * Maps authentication errors to user-friendly messages for the login screen
 */
object LoginErrorMessageMapper {

    fun mapToUserFriendlyMessage(error: Throwable?): UiText {
        return when (error) {
            is AuthException.Login.InvalidCredentials ->
                UiText.Res(R.string.account_login_error_invalid_credentials)

            is AuthException.Login.EmailInUse ->
                UiText.Res(R.string.account_google_email_in_use)

            is AuthException.Login.ConnectionTimeout ->
                UiText.Res(R.string.account_login_error_timeout)

            is AuthException.Login.ServerUnreachable ->
                UiText.Res(R.string.account_login_error_server_unreachable)

            is AuthException.Login.UnknownError -> {
                // Check if the message contains specific keywords and make it more friendly
                val message = error.message ?: ""
                when {
                    message.contains("secure connection", ignoreCase = true) ->
                        UiText.Res(R.string.account_login_error_connection)

                    message.contains("Invalid response", ignoreCase = true) ->
                        UiText.Res(R.string.account_error_service_unavailable)

                    message.contains("Unable to sign in", ignoreCase = true) ->
                        UiText.Res(R.string.account_login_error_check_credentials)

                    message.isBlank() -> UiText.Res(R.string.account_error_generic)

                    else -> UiText.Raw(message)
                }
            }

            else -> {
                // Generic fallback for unexpected errors
                val message = error?.message ?: ""
                when {
                    message.contains("Failed to load data", ignoreCase = true) ->
                        UiText.Res(R.string.account_login_error_unable_to_connect)

                    message.contains("timeout", ignoreCase = true) ->
                        UiText.Res(R.string.account_login_error_timeout_short)

                    message.contains("network", ignoreCase = true) ||
                            message.contains("connection", ignoreCase = true) ->
                        UiText.Res(R.string.account_error_network)

                    message.isBlank() ->
                        UiText.Res(R.string.account_login_error_generic)

                    else -> UiText.Raw(message)
                }
            }
        }
    }
}
