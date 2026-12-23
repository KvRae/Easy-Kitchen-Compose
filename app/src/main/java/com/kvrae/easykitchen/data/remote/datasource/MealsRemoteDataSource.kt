package com.kvrae.easykitchen.data.remote.datasource

import android.util.Log
import com.kvrae.easykitchen.data.remote.dto.MealApiResponse
import com.kvrae.easykitchen.data.remote.dto.MealErrorResponse
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.utils.MEALS_URL
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json

interface MealRemoteDataSource {
    suspend fun getMeals(): List<MealResponse>
}

class MealsRemoteDataSourceImpl(private val client: HttpClient) : MealRemoteDataSource {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    override suspend fun getMeals(): List<MealResponse> {
        try {
            val response = client.get(MEALS_URL)
            val bodyText = response.bodyAsText()

            if (!response.status.isSuccess()) {
                val serverMessage =
                    runCatching { json.decodeFromString<MealErrorResponse>(bodyText) }
                        .getOrNull()
                        ?.let { it.message ?: it.error }
                throw Exception(serverMessage ?: "Server returned error: ${response.status.value}")
            }

            // 1. Wrapped response: { message, count, data, error }
            val apiResponse =
                runCatching { json.decodeFromString<MealApiResponse>(bodyText) }.getOrNull()
            if (apiResponse != null) {
                apiResponse.error?.let { throw Exception(it) }
                return apiResponse.data?.takeIf { it.isNotEmpty() }
                    ?: throw Exception(apiResponse.message ?: "No meals found")
            }

            // 2. Bare array response
            return runCatching { json.decodeFromString<List<MealResponse>>(bodyText) }
                .getOrElse {
                    throw Exception(
                        "Unable to parse meals response. Server may be returning unexpected format.",
                        it
                    )
                }
        } catch (e: Exception) {
            Log.e("MealsDataSource", "Error fetching meals", e)
            throw e
        }
    }
}
