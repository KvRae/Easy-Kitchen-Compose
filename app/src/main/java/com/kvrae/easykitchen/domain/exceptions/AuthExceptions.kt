package com.kvrae.easykitchen.domain.exceptions

/**
 * What the server refused about an account. The messages are for the log only: `authErrorText`
 * gives the text to show.
 */
sealed class AuthException(message: String) : Exception(message) {

    sealed class Login(message: String) : AuthException(message) {
        class InvalidCredentials : Login("Wrong username, email or password")

        /** Google sign-in with the email of an account that has a password. */
        class EmailInUse : Login("This email already has an account with a password")
    }

    sealed class PasswordRecovery(message: String) : AuthException(message) {
        class InvalidEmail : PasswordRecovery("Invalid email")
        class UserNotFound : PasswordRecovery("No account with this email")
    }

    sealed class OtpVerification(message: String) : AuthException(message) {
        class InvalidCode : OtpVerification("Wrong code")
        class ExpiredCode : OtpVerification("Expired code")
    }

    sealed class PasswordReset(message: String) : AuthException(message) {
        class WeakPassword : PasswordReset("Password refused")
        class AccountNotFound : PasswordReset("No account with this email")

        /** The verified code is no longer valid. */
        class VerificationExpired : PasswordReset("Verification expired")
    }
}
