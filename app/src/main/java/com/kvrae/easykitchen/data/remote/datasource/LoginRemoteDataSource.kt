package com.kvrae.easykitchen.data.remote.datasource

import com.kvrae.easykitchen.domain.exceptions.ServerException
import com.kvrae.easykitchen.data.remote.dto.GoogleAuthRequest
import com.kvrae.easykitchen.data.remote.dto.LoginRequest
import com.kvrae.easykitchen.data.remote.dto.LoginResponse
import com.kvrae.easykitchen.domain.exceptions.AuthException
import com.kvrae.easykitchen.utils.GOOGLE_LOGIN_URL
import com.kvrae.easykitchen.utils.LOGIN_URL
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType

interface LoginRemoteDataSource {
    suspend fun login(request: LoginRequest): LoginResponse

    /** Logs in with a Google ID token. The server creates the account on the first sign-in. */
    suspend fun loginWithGoogle(request: GoogleAuthRequest): LoginResponse
}

class LoginRemoteDataSourceImpl(private val client: HttpClient) : LoginRemoteDataSource {

    override suspend fun login(request: LoginRequest): LoginResponse = post(LOGIN_URL, request)

    override suspend fun loginWithGoogle(request: GoogleAuthRequest): LoginResponse = post(GOOGLE_LOGIN_URL, request)

    private suspend inline fun <reified T : Any> post(url: String, request: T): LoginResponse {
        val response = client.post(url) {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        // Only the status counts: a proxy in front of a restarting server answers with a web page
        return when (val status = response.status.value) {
            in 200..299 -> response.body()
            400, 401 -> throw AuthException.Login.InvalidCredentials()
            409 -> throw AuthException.Login.EmailInUse()
            else -> throw ServerException(status)
        }
    }
}
