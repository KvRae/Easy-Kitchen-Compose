package com.kvrae.easykitchen.presentation.forget_password

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.domain.exceptions.AuthException
import com.kvrae.easykitchen.domain.usecases.ForgetPasswordUseCase
import com.kvrae.easykitchen.domain.usecases.ResetPasswordUseCase
import com.kvrae.easykitchen.domain.usecases.VerifyResetCodeUseCase
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.utils.UiText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// State classes for email input
sealed class EmailInputState {
    data object Idle : EmailInputState()
    data object Loading : EmailInputState()
    data class Success(val token: String, val message: String) : EmailInputState()
    data class Error(val message: UiText) : EmailInputState()
}

// State classes for OTP verification
sealed class OtpVerificationState {
    data object Idle : OtpVerificationState()
    data object Loading : OtpVerificationState()
    data object Success : OtpVerificationState()
    data class Error(val message: UiText) : OtpVerificationState()
}

// State classes for password reset
sealed class PasswordResetState {
    data object Idle : PasswordResetState()
    data object Loading : PasswordResetState()
    data object Success : PasswordResetState()

    /** The verified code is no longer valid: the user has to request a new one. */
    data object VerificationExpired : PasswordResetState()
    data class Error(val message: UiText) : PasswordResetState()
}

class ForgetPasswordViewModel(
    private val forgetPasswordUseCase: ForgetPasswordUseCase,
    private val verifyResetCodeUseCase: VerifyResetCodeUseCase,
    private val resetPasswordUseCase: ResetPasswordUseCase
) : ViewModel() {

    private val _emailInputState = MutableStateFlow<EmailInputState>(EmailInputState.Idle)
    val emailInputState: StateFlow<EmailInputState> = _emailInputState

    private val _otpVerificationState =
        MutableStateFlow<OtpVerificationState>(OtpVerificationState.Idle)
    val otpVerificationState: StateFlow<OtpVerificationState> = _otpVerificationState

    private val _passwordResetState = MutableStateFlow<PasswordResetState>(PasswordResetState.Idle)
    val passwordResetState: StateFlow<PasswordResetState> = _passwordResetState

    // Store email and tokens for use in subsequent steps. Never log these or the reset code.
    private var storedEmail: String = ""
    private var storedToken: String = ""
    private var resetToken: String? = null

    fun requestPasswordReset(email: String) {
        viewModelScope.launch {
            try {
                Log.d("ForgetPasswordViewModel", "Requesting password reset")
                _emailInputState.value = EmailInputState.Loading

                val result = forgetPasswordUseCase(email)

                if (result.isSuccess) {
                    val response = result.getOrNull()
                    storedEmail = email
                    storedToken = response?.token ?: ""
                    resetToken = null
                    Log.d("ForgetPasswordViewModel", "Reset email sent successfully")
                    _emailInputState.value = EmailInputState.Success(
                        token = storedToken,
                        message = response?.message ?: ""
                    )
                } else {
                    val errorMessage = result.exceptionOrNull()?.message
                    Log.e("ForgetPasswordViewModel", "Error: $errorMessage")
                    _emailInputState.value = EmailInputState.Error(
                        errorMessage.toUiText(R.string.account_fp_error_send_code)
                    )
                }
            } catch (e: Exception) {
                Log.e("ForgetPasswordViewModel", "Exception: ${e.message}", e)
                _emailInputState.value =
                    EmailInputState.Error(e.message.toUiText(R.string.account_error_generic))
            }
        }
    }

    fun verifyResetCode(resetCode: String) {
        viewModelScope.launch {
            try {
                Log.d("ForgetPasswordViewModel", "Verifying reset code")
                _otpVerificationState.value = OtpVerificationState.Loading

                val result = verifyResetCodeUseCase(resetCode, storedToken)

                if (result.isSuccess) {
                    resetToken = result.getOrNull()?.resetToken
                    Log.d("ForgetPasswordViewModel", "Reset code verified successfully")
                    _otpVerificationState.value = OtpVerificationState.Success
                } else {
                    val errorMessage = result.exceptionOrNull()?.message
                    Log.e("ForgetPasswordViewModel", "Error: $errorMessage")
                    _otpVerificationState.value = OtpVerificationState.Error(
                        errorMessage.toUiText(R.string.account_fp_error_invalid_code)
                    )
                }
            } catch (e: Exception) {
                Log.e("ForgetPasswordViewModel", "Exception: ${e.message}", e)
                _otpVerificationState.value =
                    OtpVerificationState.Error(e.message.toUiText(R.string.account_error_generic))
            }
        }
    }

    fun resetPassword(newPassword: String) {
        viewModelScope.launch {
            try {
                Log.d("ForgetPasswordViewModel", "Resetting password")
                _passwordResetState.value = PasswordResetState.Loading

                val result = resetPasswordUseCase(storedEmail, newPassword, resetToken)

                if (result.isSuccess) {
                    Log.d("ForgetPasswordViewModel", "Password reset successfully")
                    _passwordResetState.value = PasswordResetState.Success
                } else if (result.exceptionOrNull() is AuthException.PasswordReset.VerificationExpired) {
                    _passwordResetState.value = PasswordResetState.VerificationExpired
                } else {
                    val errorMessage = result.exceptionOrNull()?.message
                    Log.e("ForgetPasswordViewModel", "Error: $errorMessage")
                    _passwordResetState.value = PasswordResetState.Error(
                        errorMessage.toUiText(R.string.account_fp_error_reset)
                    )
                }
            } catch (e: Exception) {
                Log.e("ForgetPasswordViewModel", "Exception: ${e.message}", e)
                _passwordResetState.value =
                    PasswordResetState.Error(e.message.toUiText(R.string.account_error_generic))
            }
        }
    }

    /** Returns to the first step. Codes work once, so going back always means requesting a new one. */
    fun resetState() {
        _emailInputState.value = EmailInputState.Idle
        _otpVerificationState.value = OtpVerificationState.Idle
        _passwordResetState.value = PasswordResetState.Idle
        storedEmail = ""
        storedToken = ""
        resetToken = null
    }
}

/** Server messages are shown as-is; when there is none, fall back to a translated message. */
private fun String?.toUiText(fallback: Int): UiText =
    if (isNullOrBlank()) UiText.Res(fallback) else UiText.Raw(this)
