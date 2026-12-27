package com.kvrae.easykitchen.data.remote.datasource

import com.kvrae.easykitchen.domain.exceptions.ServerException
import android.util.Log
import com.kvrae.easykitchen.data.remote.dto.CategoryApiResponse
import com.kvrae.easykitchen.data.remote.dto.CategoryErrorResponse
import com.kvrae.easykitchen.data.remote.dto.CategoryResponse
import com.kvrae.easykitchen.utils.CATEGORIES_URL
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json

interface CategoryRemoteDataSource {
    suspend fun getCategories(): List<CategoryResponse>
}


class CategoryRemoteDataSourceImpl(
    private val client: HttpClient
) : CategoryRemoteDataSource {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    override suspend fun getCategories(): List<CategoryResponse> {
        try {
            val response = client.get(CATEGORIES_URL)
            val bodyText = response.bodyAsText()

            if (!response.status.isSuccess()) {
                val serverMessage =
                    runCatching { json.decodeFromString<CategoryErrorResponse>(bodyText) }
                        .getOrNull()
                        ?.let { it.message ?: it.error }
                throw ServerException(response.status.value, serverMessage)
            }

            // 1. Wrapped response: { message, count, data }
            val apiResponse =
                runCatching { json.decodeFromString<CategoryApiResponse>(bodyText) }.getOrNull()
            if (apiResponse != null) {
                return apiResponse.data?.takeIf { it.isNotEmpty() }
                    ?: throw Exception(apiResponse.message ?: "No categories found")
            }

            // 2. Bare array response
            return runCatching { json.decodeFromString<List<CategoryResponse>>(bodyText) }
                .getOrElse {
                    throw Exception(
                        "Unable to parse categories response. Server may be returning unexpected format.",
                        it
                    )
                }
        } catch (e: Exception) {
            Log.e("CategoryDataSource", "Error fetching categories", e)
            throw e
        }
    }
}
