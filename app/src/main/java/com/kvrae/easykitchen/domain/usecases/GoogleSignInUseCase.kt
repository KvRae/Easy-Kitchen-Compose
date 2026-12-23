package com.kvrae.easykitchen.domain.usecases

import android.app.Activity
import com.kvrae.easykitchen.data.remote.dto.LoginResponse
import com.kvrae.easykitchen.data.repository.AuthRepository
import com.kvrae.easykitchen.data.repository.LoginRepository

/** Gets a Google ID token from the account chooser, then logs in to the server, which creates the account if needed. */
class GoogleSignInUseCase(
    private val authRepository: AuthRepository,
    private val loginRepository: LoginRepository,
) {
    suspend operator fun invoke(activity: Activity, serverClientId: String): Result<LoginResponse> =
        authRepository.getGoogleIdToken(activity, serverClientId).fold(
            onSuccess = { loginRepository.loginWithGoogle(it) },
            onFailure = { Result.failure(it) }
        )
}
