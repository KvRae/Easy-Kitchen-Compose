package com.kvrae.easykitchen.data.remote.datasource

import com.kvrae.easykitchen.domain.exceptions.ServerException
import android.util.Log
import com.kvrae.easykitchen.data.remote.dto.IngredientApiResponse
import com.kvrae.easykitchen.data.remote.dto.IngredientErrorResponse
import com.kvrae.easykitchen.data.remote.dto.IngredientResponse
import com.kvrae.easykitchen.utils.INGREDIENTS_URL
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json

interface IngredientRemoteDataSource {
    suspend fun getIngredients(): List<IngredientResponse>
}

class IngredientRemoteDataSourceImpl(private val client: HttpClient) : IngredientRemoteDataSource {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    override suspend fun getIngredients(): List<IngredientResponse> {
        try {
            val response = client.get(INGREDIENTS_URL)
            val bodyText = response.bodyAsText()

            if (!response.status.isSuccess()) {
                val serverMessage =
                    runCatching { json.decodeFromString<IngredientErrorResponse>(bodyText) }
                        .getOrNull()
                        ?.let { it.message ?: it.error }
                throw ServerException(response.status.value, serverMessage)
            }

            // 1. Wrapped response: { message, count, data, error }
            val apiResponse =
                runCatching { json.decodeFromString<IngredientApiResponse>(bodyText) }.getOrNull()
            if (apiResponse != null) {
                apiResponse.error?.let { throw Exception(it) }
                return apiResponse.data?.takeIf { it.isNotEmpty() }
                    ?: throw Exception(apiResponse.message ?: "No ingredients found")
            }

            // 2. Bare array response
            return runCatching { json.decodeFromString<List<IngredientResponse>>(bodyText) }
                .getOrElse {
                    throw Exception(
                        "Unable to parse ingredients response. Server may be returning unexpected format.",
                        it
                    )
                }
        } catch (e: Exception) {
            Log.e("IngredientDataSource", "Error fetching ingredients", e)
            throw e
        }
    }
}
