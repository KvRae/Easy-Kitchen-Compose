package com.kvrae.easykitchen.data.repository

import android.util.Log
import com.kvrae.easykitchen.data.remote.datasource.LoginRemoteDataSource
import com.kvrae.easykitchen.data.remote.dto.GoogleAuthRequest
import com.kvrae.easykitchen.data.remote.dto.LoginRequest
import com.kvrae.easykitchen.data.remote.dto.LoginResponse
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

    private suspend fun checked(send: suspend () -> LoginResponse): Result<LoginResponse> = try {
        val response = send()
        check(response.token.isNotEmpty() && !response.user.username.isNullOrEmpty()) { "Login answer without token or user" }
        Result.success(response)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("LoginRepository", "Login failed", e)
        Result.failure(e)
    }
}
