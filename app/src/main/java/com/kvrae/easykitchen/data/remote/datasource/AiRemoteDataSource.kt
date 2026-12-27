package com.kvrae.easykitchen.data.remote.datasource

import com.kvrae.easykitchen.data.remote.dto.AiRecipeRequest
import com.kvrae.easykitchen.data.remote.dto.AiRecipeResponse
import com.kvrae.easykitchen.utils.AI_RECIPE_URL
import android.util.Log
import com.kvrae.easykitchen.data.remote.dto.AiChatRequest
import com.kvrae.easykitchen.data.remote.dto.AiChatResponse
import com.kvrae.easykitchen.data.remote.dto.AiErrorResponse
import com.kvrae.easykitchen.data.remote.dto.AiLimitsResponse
import com.kvrae.easykitchen.data.remote.dto.AiMealResponse
import com.kvrae.easykitchen.data.remote.dto.AiScanResponse
import com.kvrae.easykitchen.data.session.SessionManager
import com.kvrae.easykitchen.data.session.SignedOutException
import com.kvrae.easykitchen.domain.model.AiException
import com.kvrae.easykitchen.domain.model.AiProblem
import com.kvrae.easykitchen.domain.model.AiQuota
import com.kvrae.easykitchen.domain.model.DetectedFood
import com.kvrae.easykitchen.domain.model.MealFood
import com.kvrae.easykitchen.domain.model.Nutrition
import com.kvrae.easykitchen.domain.model.ScanConfidence
import com.kvrae.easykitchen.domain.model.ScanSource
import com.kvrae.easykitchen.domain.model.ScannedMeal
import com.kvrae.easykitchen.utils.AI_CHAT_URL
import com.kvrae.easykitchen.utils.AI_LIMITS_URL
import com.kvrae.easykitchen.utils.AI_SCAN_URL
import com.kvrae.easykitchen.utils.withLatinDigits
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import java.io.IOException
import kotlinx.coroutines.CancellationException

/** Identifies this phone, so the server can count its requests. */
fun interface DeviceIdProvider {
    suspend fun deviceId(): String
}

/** The AI features of the backend, which holds the Gemini key and the daily limits. Failures are [AiException]s. */
interface AiRemoteDataSource {
    suspend fun chat(message: String): AiChatResponse

    /** Completes a recipe that the user is writing. Counts as a question. */
    suspend fun fillRecipe(recipe: AiRecipeRequest): AiRecipeResponse

    /** Questions this device has left today. */
    suspend fun chatQuota(): AiQuota

    /** Sends one JPEG and returns the foods in it. */
    suspend fun scan(jpeg: ByteArray, source: ScanSource): List<DetectedFood>

    /** Sends a JPEG of a meal and returns the nutrition of each food, with names in [language]. [dish] is what the user says it is. */
    suspend fun scanMeal(jpeg: ByteArray, language: String, dish: String = ""): ScannedMeal
}

class AiRemoteDataSourceImpl(
    private val client: HttpClient,
    private val device: DeviceIdProvider,
    private val session: SessionManager,
) : AiRemoteDataSource {

    override suspend fun chat(message: String): AiChatResponse = request {
        client.post(AI_CHAT_URL) {
            identify(it)
            contentType(ContentType.Application.Json)
            setBody(AiChatRequest(message))
        }
    }.read<AiChatResponse>().let { it.copy(reply = it.reply.withLatinDigits()) }

    override suspend fun fillRecipe(recipe: AiRecipeRequest): AiRecipeResponse = request {
        client.post(AI_RECIPE_URL) {
            identify(it)
            contentType(ContentType.Application.Json)
            setBody(recipe)
        }
    }.read()

    override suspend fun chatQuota(): AiQuota = request {
        client.get(AI_LIMITS_URL) { identify(it) }
    }.read<AiLimitsResponse>().chat.let { AiQuota(it.remaining, it.limit) }

    override suspend fun scan(jpeg: ByteArray, source: ScanSource): List<DetectedFood> =
        sendPhoto(jpeg, source).read<AiScanResponse>().items.map { DetectedFood(it.name, confidence(it.confidence)) }

    override suspend fun scanMeal(jpeg: ByteArray, language: String, dish: String): ScannedMeal {
        val meal = sendPhoto(jpeg, ScanSource.MEAL, language, dish).read<AiMealResponse>()
        return ScannedMeal(
            dish = meal.dish,
            foods = meal.items.map {
                MealFood(
                    name = it.name,
                    grams = it.grams,
                    nutrition = Nutrition(it.calories, it.protein, it.carbs, it.fat, it.fibre, it.sugar),
                    confidence = confidence(it.confidence),
                )
            }
        )
    }

    private suspend fun sendPhoto(jpeg: ByteArray, source: ScanSource, language: String? = null, dish: String = "") = request {
        client.post(AI_SCAN_URL) {
            identify(it)
            parameter("source", source.name.lowercase())
            language?.let { code -> parameter("lang", code) }
            if (dish.isNotBlank()) parameter("dish", dish)
            contentType(ContentType.Image.JPEG)
            setBody(jpeg)
        }
    }

    private fun confidence(value: String?) = when (value) {
        "high" -> ScanConfidence.HIGH
        "low" -> ScanConfidence.LOW
        else -> ScanConfidence.MEDIUM
    }

    private suspend fun HttpRequestBuilder.identify(token: String) {
        header(DEVICE_HEADER, device.deviceId())
        bearerAuth(token)
    }

    private suspend fun request(send: suspend (token: String) -> HttpResponse): HttpResponse {
        val response = try {
            session.authorized(send)
        } catch (e: CancellationException) {
            throw e
        } catch (e: SignedOutException) {
            throw AiException(AiProblem.SIGNED_OUT, cause = e)
        } catch (e: IOException) {
            // Includes the timeouts
            throw AiException(AiProblem.OFFLINE, cause = e)
        }
        if (response.status.isSuccess()) return response

        // A proxy in front of a restarting server may answer with a web page
        val error = try {
            response.body<AiErrorResponse>()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AiErrorResponse()
        }
        Log.w("AiRemoteDataSource", "AI request answered ${response.status.value} ${error.code}")
        throw AiException(
            problem = when (error.code) {
                "device_limit", "account_limit" -> AiProblem.DEVICE_LIMIT
                "email_unverified" -> AiProblem.EMAIL_UNCONFIRMED
                "sign_in" -> AiProblem.SIGNED_OUT
                "network_limit", "app_limit" -> AiProblem.SHARED_LIMIT
                "busy", "too_fast" -> AiProblem.BUSY
                "blocked" -> AiProblem.BLOCKED
                else -> AiProblem.UNAVAILABLE
            },
            quota = if (error.remaining != null && error.limit != null) AiQuota(error.remaining, error.limit) else null,
        )
    }

    private suspend inline fun <reified R> HttpResponse.read(): R = try {
        body()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        throw AiException(AiProblem.UNAVAILABLE, cause = e)
    }

    private companion object {
        const val DEVICE_HEADER = "X-Device-Id"
    }
}
