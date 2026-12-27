package com.kvrae.easykitchen.data.remote.datasource

import com.kvrae.easykitchen.domain.exceptions.ServerException
import android.util.Log
import com.kvrae.easykitchen.data.remote.dto.MealApiResponse
import com.kvrae.easykitchen.data.remote.dto.MealErrorResponse
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.utils.MEALS_URL
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json

/** The recipes and the version (ETag) the server gave them. */
data class MealsDownload(val meals: List<MealResponse>, val version: String?)

interface MealRemoteDataSource {
    /** Every recipe, or null when the server still has [knownVersion]. */
    suspend fun getMeals(knownVersion: String? = null): MealsDownload?

    /** The first [count] recipes, to have something to show while the others arrive. */
    suspend fun getFirstMeals(count: Int): List<MealResponse>
}

class MealsRemoteDataSourceImpl(private val client: HttpClient) : MealRemoteDataSource {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    override suspend fun getMeals(knownVersion: String?): MealsDownload? = logErrors {
        val response = client.get(MEALS_URL) {
            knownVersion?.let { header(HttpHeaders.IfNoneMatch, it) }
        }
        if (response.status == HttpStatusCode.NotModified) null
        else MealsDownload(parse(response), response.headers[HttpHeaders.ETag])
    }

    override suspend fun getFirstMeals(count: Int): List<MealResponse> = logErrors {
        parse(client.get(MEALS_URL) {
            parameter("page", 1)
            parameter("limit", count)
        })
    }

    private suspend fun parse(response: HttpResponse): List<MealResponse> {
        val bodyText = response.bodyAsText()

        if (!response.status.isSuccess()) {
            val serverMessage =
                runCatching { json.decodeFromString<MealErrorResponse>(bodyText) }
                    .getOrNull()
                    ?.let { it.message ?: it.error }
            throw ServerException(response.status.value, serverMessage)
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
    }

    private inline fun <T> logErrors(request: () -> T): T = try {
        request()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e("MealsDataSource", "Error fetching meals", e)
        throw e
    }
}
