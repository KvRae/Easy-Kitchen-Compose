package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.data.repository.AccountRepository

class SignUpUseCase(private val repository: AccountRepository) {
    suspend operator fun invoke(username: String, email: String, password: String) =
        repository.signUp(username, email, password)
}

class ConfirmSignUpUseCase(private val repository: AccountRepository) {
    suspend operator fun invoke(token: String, code: String) = repository.confirmSignUp(token, code)
}

class SendEmailCodeUseCase(private val repository: AccountRepository) {
    suspend operator fun invoke() = repository.sendEmailCode()
}

class ConfirmEmailUseCase(private val repository: AccountRepository) {
    suspend operator fun invoke(token: String, code: String) = repository.confirmEmail(token, code)
}
