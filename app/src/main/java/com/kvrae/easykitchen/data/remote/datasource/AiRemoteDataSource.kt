package com.kvrae.easykitchen.data.remote.datasource

import android.util.Log
import com.kvrae.easykitchen.data.remote.dto.AiChatRequest
import com.kvrae.easykitchen.data.remote.dto.AiChatResponse
import com.kvrae.easykitchen.data.remote.dto.AiErrorResponse
import com.kvrae.easykitchen.data.remote.dto.AiLimitsResponse
import com.kvrae.easykitchen.data.remote.dto.AiScanResponse
import com.kvrae.easykitchen.domain.model.AiException
import com.kvrae.easykitchen.domain.model.AiProblem
import com.kvrae.easykitchen.domain.model.AiQuota
import com.kvrae.easykitchen.domain.model.DetectedFood
import com.kvrae.easykitchen.domain.model.ScanConfidence
import com.kvrae.easykitchen.domain.model.ScanSource
import com.kvrae.easykitchen.utils.AI_CHAT_URL
import com.kvrae.easykitchen.utils.AI_LIMITS_URL
import com.kvrae.easykitchen.utils.AI_SCAN_URL
import io.ktor.client.HttpClient
import io.ktor.client.call.body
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

/** A random id for this install, which the server uses to count the requests of each device. */
fun interface DeviceIdProvider {
    suspend fun deviceId(): String
}

/** The AI features of the backend, which holds the Gemini key and the daily limits. Failures are [AiException]s. */
interface AiRemoteDataSource {
    suspend fun chat(message: String): AiChatResponse

    /** Questions this device has left today. */
    suspend fun chatQuota(): AiQuota

    /** Sends one JPEG and returns the foods in it. */
    suspend fun scan(jpeg: ByteArray, source: ScanSource): List<DetectedFood>
}

class AiRemoteDataSourceImpl(
    private val client: HttpClient,
    private val device: DeviceIdProvider,
) : AiRemoteDataSource {

    override suspend fun chat(message: String): AiChatResponse = request {
        client.post(AI_CHAT_URL) {
            header(DEVICE_HEADER, device.deviceId())
            contentType(ContentType.Application.Json)
            setBody(AiChatRequest(message))
        }
    }.read()

    override suspend fun chatQuota(): AiQuota = request {
        client.get(AI_LIMITS_URL) { header(DEVICE_HEADER, device.deviceId()) }
    }.read<AiLimitsResponse>().chat.let { AiQuota(it.remaining, it.limit) }

    override suspend fun scan(jpeg: ByteArray, source: ScanSource): List<DetectedFood> = request {
        client.post(AI_SCAN_URL) {
            parameter("source", source.name.lowercase())
            header(DEVICE_HEADER, device.deviceId())
            contentType(ContentType.Image.JPEG)
            setBody(jpeg)
        }
    }.read<AiScanResponse>().items.map { item ->
        DetectedFood(
            name = item.name,
            confidence = when (item.confidence) {
                "high" -> ScanConfidence.HIGH
                "low" -> ScanConfidence.LOW
                else -> ScanConfidence.MEDIUM
            }
        )
    }

    private suspend fun request(send: suspend () -> HttpResponse): HttpResponse {
        val response = try {
            send()
        } catch (e: CancellationException) {
            throw e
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
                "device_limit" -> AiProblem.DEVICE_LIMIT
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
