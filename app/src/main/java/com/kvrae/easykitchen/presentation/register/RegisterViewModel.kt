package com.kvrae.easykitchen.presentation.register

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.domain.usecases.RegisterUseCase
import com.kvrae.easykitchen.utils.UiText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class RegisterViewModel(
    private val registerUseCase: RegisterUseCase
): ViewModel() {
    private val _registerState = MutableStateFlow<RegisterState>(RegisterState.Idle)
    val registerState: MutableStateFlow<RegisterState> = _registerState

    val username = mutableStateOf("")
    val email = mutableStateOf("")
    val password = mutableStateOf("")
    val confirmPassword = mutableStateOf("")

    fun register() {
        val fUsername = username.value.trim()
        val fEmail = email.value.trim()
        val fPassword = password.value
        val fConfirm = confirmPassword.value

        if (fUsername.isEmpty() || fEmail.isEmpty() || fPassword.isEmpty() || fConfirm.isEmpty()) {
            _registerState.value = RegisterState.Error(UiText.Res(R.string.account_register_fill_all_fields))
            return
        }
        if (fPassword != fConfirm) {
            _registerState.value = RegisterState.Error(UiText.Res(R.string.account_passwords_do_not_match))
            return
        }

        viewModelScope.launch {
            _registerState.value = RegisterState.Loading
            val result = registerUseCase(fUsername, fEmail, fPassword)
            _registerState.value = when {
                result.isSuccess -> {
                    RegisterState.Success(result.getOrNull()?.message.orEmpty())
                }
                result.isFailure -> {
                    val message = result.exceptionOrNull()?.message
                    RegisterState.Error(
                        if (message.isNullOrBlank()) UiText.Res(R.string.account_error_generic)
                        else UiText.Raw(message)
                    )
                }
                else -> {
                    RegisterState.Error(UiText.Res(R.string.account_error_generic))
                }
            }
        }
    }

}

sealed class RegisterState {
    data object Idle : RegisterState()
    data object Loading : RegisterState()
    data class Success(val message: String) : RegisterState()
    data class Error(val message: UiText) : RegisterState()

}