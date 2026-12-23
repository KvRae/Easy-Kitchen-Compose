package com.kvrae.easykitchen.data.repository

import com.kvrae.easykitchen.data.remote.datasource.LoginRemoteDataSource
import com.kvrae.easykitchen.data.remote.dto.GoogleAuthRequest
import com.kvrae.easykitchen.data.remote.dto.LoginRequest
import com.kvrae.easykitchen.data.remote.dto.LoginResponse
import com.kvrae.easykitchen.domain.exceptions.AuthException
import kotlinx.coroutines.CancellationException

interface LoginRepository {
    suspend fun login(request: LoginRequest): Result<LoginResponse>
    suspend fun loginWithGoogle(idToken: String): Result<LoginResponse>
}

class LoginRepositoryImpl(private val remoteDataSource: LoginRemoteDataSource) : LoginRepository {
    override suspend fun login(request: LoginRequest): Result<LoginResponse> =
        checked { remoteDataSource.login(request) }

    override suspend fun loginWithGoogle(idToken: String): Result<LoginResponse> =
        checked { remoteDataSource.loginWithGoogle(GoogleAuthRequest(idToken)) }

    private suspend fun checked(send: suspend () -> LoginResponse): Result<LoginResponse> {
        return try {
            val response = send()

            // Validate that we have a valid token and user
            if (response.token.isEmpty() || response.user.username.isNullOrEmpty()) {
                android.util.Log.d(
                    "LoginRepository",
                    "Invalid response: missing token or user data"
                )
                return Result.failure(
                    AuthException.Login.InvalidCredentials(
                        errorMessage = "Invalid credentials"
                    )
                )
            }

            android.util.Log.d(
                "LoginRepository",
                "Login successful for user: ${response.user.username}"
            )
            Result.success(response)
        } catch (e: AuthException) {
            android.util.Log.d("LoginRepository", "Authentication error: ${e.message}")
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.d("LoginRepository", "Unexpected error: ${e.message}", e)
            Result.failure(
                AuthException.Login.UnknownError(
                    e.message ?: "Unknown error occurred"
                )
            )
        }
    }
}

