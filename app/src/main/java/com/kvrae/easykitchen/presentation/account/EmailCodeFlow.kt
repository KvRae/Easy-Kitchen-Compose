package com.kvrae.easykitchen.presentation.account

import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.remote.dto.CodeSentResponse
import com.kvrae.easykitchen.domain.model.AccountException
import com.kvrae.easykitchen.domain.model.AccountProblem
import com.kvrae.easykitchen.utils.UiText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EmailCodeState(
    /** Where the last code went. Null until one is sent. */
    val email: String? = null,
    val sending: Boolean = false,
    val confirming: Boolean = false,
    val error: UiText? = null,
    /** Counts the codes sent, so the screen can restart its waiting time. */
    val codesSent: Int = 0,
    val signedOut: Boolean = false,
    val done: Boolean = false,
) {
    val busy: Boolean get() = sending || confirming
}

/** Sending a code to an email and checking it, for new accounts and for existing ones. */
class EmailCodeFlow(
    private val scope: CoroutineScope,
    private val sendCode: suspend () -> Result<CodeSentResponse>,
    private val confirmCode: suspend (token: String, code: String) -> Result<Unit>,
) {
    private val _state = MutableStateFlow(EmailCodeState())
    val state: StateFlow<EmailCodeState> = _state.asStateFlow()

    // Belongs to the last code. Never log it.
    private var token = ""

    fun send() {
        if (_state.value.busy) return
        _state.update { it.copy(sending = true, error = null) }
        scope.launch {
            sendCode().fold(
                onSuccess = { sent ->
                    token = sent.token
                    _state.update { it.copy(email = sent.email, sending = false, codesSent = it.codesSent + 1) }
                },
                onFailure = ::fail
            )
        }
    }

    fun confirm(code: String) {
        if (_state.value.busy) return
        _state.update { it.copy(confirming = true, error = null) }
        scope.launch {
            confirmCode(token, code).fold(
                onSuccess = { _state.update { it.copy(confirming = false, done = true) } },
                onFailure = ::fail
            )
        }
    }

    fun showError(message: UiText) = _state.update { it.copy(error = message) }

    /** Back to before a code was sent. */
    fun restart() {
        token = ""
        _state.value = EmailCodeState()
    }

    private fun fail(error: Throwable) {
        val problem = (error as? AccountException)?.problem ?: AccountProblem.UNAVAILABLE
        _state.update {
            it.copy(
                sending = false,
                confirming = false,
                error = if (problem == AccountProblem.ALREADY_CONFIRMED) null else accountErrorText(problem),
                signedOut = problem == AccountProblem.SIGNED_OUT,
                done = problem == AccountProblem.ALREADY_CONFIRMED,
            )
        }
    }
}

fun accountErrorText(problem: AccountProblem): UiText = UiText.Res(
    when (problem) {
        AccountProblem.ACCOUNT_EXISTS -> R.string.account_error_exists
        AccountProblem.INVALID_DETAILS -> R.string.account_error_invalid_details
        AccountProblem.WRONG_CODE -> R.string.account_error_wrong_code
        AccountProblem.EXPIRED_CODE -> R.string.account_error_expired_code
        AccountProblem.TOO_MANY_CODES -> R.string.account_error_too_many_codes
        AccountProblem.EMAIL_FAILED -> R.string.account_error_email_failed
        AccountProblem.SIGNED_OUT -> R.string.ai_error_signed_out
        AccountProblem.OFFLINE -> R.string.ai_error_offline
        AccountProblem.ALREADY_CONFIRMED, AccountProblem.UNAVAILABLE -> R.string.account_error_generic
    }
)
