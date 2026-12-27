package com.kvrae.easykitchen.data.remote.datasource

import com.kvrae.easykitchen.data.remote.dto.RefreshRequest
import com.kvrae.easykitchen.data.remote.dto.RefreshResponse
import com.kvrae.easykitchen.utils.LOGOUT_URL
import com.kvrae.easykitchen.utils.REFRESH_URL
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import java.io.IOException

interface SessionRemoteDataSource {
    /** New tokens, or null when the session has ended. Any other failure is an [IOException]. */
    suspend fun refresh(refreshToken: String): RefreshResponse?

    suspend fun logout(refreshToken: String)
}

class SessionRemoteDataSourceImpl(private val client: HttpClient) : SessionRemoteDataSource {

    override suspend fun refresh(refreshToken: String): RefreshResponse? {
        val response = client.post(REFRESH_URL) {
            contentType(ContentType.Application.Json)
            setBody(RefreshRequest(refreshToken))
        }
        return when {
            response.status.isSuccess() -> response.body()
            response.status == HttpStatusCode.Unauthorized -> null
            else -> throw IOException("Refresh answered ${response.status.value}")
        }
    }

    override suspend fun logout(refreshToken: String) {
        client.post(LOGOUT_URL) {
            contentType(ContentType.Application.Json)
            setBody(RefreshRequest(refreshToken))
        }
    }
}
