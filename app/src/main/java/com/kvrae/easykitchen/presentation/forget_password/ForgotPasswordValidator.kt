package com.kvrae.easykitchen.presentation.forget_password

import androidx.annotation.StringRes
import com.kvrae.easykitchen.R

/**
 * Validation utilities for forgot password screens
 */
object ForgotPasswordValidator {
    private const val EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Z|a-z]{2,}$"

    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.isNotEmpty() && trimmed.matches(EMAIL_REGEX.toRegex())
    }

    /** Returns the error message resource for [email], or null when there is nothing to show. */
    @StringRes
    fun getEmailError(email: String): Int? {
        return when {
            email.isBlank() -> null
            !isValidEmail(email) -> R.string.account_invalid_email
            else -> null
        }
    }

    fun sanitizeEmail(email: String): String = email.trim().lowercase()

    fun isValidOtp(otp: String): Boolean {
        val trimmed = otp.trim()
        return trimmed.length == 6 && trimmed.all { it.isDigit() }
    }

    @StringRes
    fun getOtpError(otp: String): Int? {
        return when {
            otp.isBlank() -> null
            !otp.all { it.isDigit() || it.isWhitespace() } -> R.string.account_fp_otp_numbers_only
            otp.trim().length < 6 -> R.string.account_fp_otp_too_short
            otp.trim().length > 6 -> R.string.account_fp_otp_too_long
            else -> null
        }
    }

    fun sanitizeOtp(otp: String): String {
        return otp.filter { it.isDigit() }.take(6)
    }
}
