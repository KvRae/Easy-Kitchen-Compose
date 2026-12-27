package com.kvrae.easykitchen.presentation.register

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.domain.usecases.ConfirmSignUpUseCase
import com.kvrae.easykitchen.domain.usecases.SignUpUseCase
import com.kvrae.easykitchen.presentation.account.EmailCodeFlow
import com.kvrae.easykitchen.utils.UiText

/** For new passwords. The server also takes shorter ones, from older app versions. */
const val MIN_PASSWORD_LENGTH = 8

/** Collects the details, then the code emailed to the address. The account is created with the code. */
class RegisterViewModel(signUp: SignUpUseCase, confirmSignUp: ConfirmSignUpUseCase) : ViewModel() {
    val username = mutableStateOf("")
    val email = mutableStateOf("")
    val password = mutableStateOf("")
    val confirmPassword = mutableStateOf("")

    val flow = EmailCodeFlow(
        scope = viewModelScope,
        sendCode = { signUp(username.value.trim(), email.value.trim(), password.value) },
        confirmCode = { token, code -> confirmSignUp(token, code) },
    )

    fun register() {
        val problem = when {
            listOf(username, email, password, confirmPassword).any { it.value.isBlank() } ->
                R.string.account_register_fill_all_fields
            password.value.trim().length < MIN_PASSWORD_LENGTH -> R.string.account_password_too_short
            password.value != confirmPassword.value -> R.string.account_passwords_do_not_match
            else -> null
        }
        if (problem == null) flow.send() else flow.showError(UiText.Res(problem))
    }
}
