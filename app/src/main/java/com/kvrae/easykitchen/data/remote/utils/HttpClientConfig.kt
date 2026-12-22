package com.kvrae.easykitchen.data.remote.utils

import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.HttpRequest
import io.ktor.http.HttpMethod

/** The backend sleeps when idle and needs about a minute to wake up before it answers. */
const val COLD_START_TIMEOUT_MILLIS = 90_000L

/** Reaching the host is quick even while the backend sleeps, so being offline is noticed early. */
const val CONNECT_TIMEOUT_MILLIS = 15_000L

private const val RETRY_DELAY_MILLIS = 3_000L
private val UNAVAILABLE = setOf(502, 503, 504)

/** Lets requests survive the backend waking up or restarting. */
fun HttpClientConfig<*>.surviveColdStart(retryDelayMillis: Long = RETRY_DELAY_MILLIS) {
    install(HttpRequestRetry) {
        // Only reads: repeating a login or registration could have side effects
        retryIf(maxRetries = 3) { request: HttpRequest, response ->
            request.method == HttpMethod.Get && response.status.value in UNAVAILABLE
        }
        constantDelay(millis = retryDelayMillis, randomizationMs = 0)
    }
    install(HttpTimeout) {
        requestTimeoutMillis = COLD_START_TIMEOUT_MILLIS
        socketTimeoutMillis = COLD_START_TIMEOUT_MILLIS
        connectTimeoutMillis = CONNECT_TIMEOUT_MILLIS
    }
}
