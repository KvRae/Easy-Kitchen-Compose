package com.kvrae.easykitchen.data.remote.utils

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.http.HttpStatusCode
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HttpClientConfigTest {

    private var requests = 0
    private var requestTimeout: Long? = null

    /** Answers with [statuses] in order, repeating the last one. */
    private fun client(vararg statuses: HttpStatusCode) = HttpClient(MockEngine { request ->
        requestTimeout = request.getCapabilityOrNull(HttpTimeout)?.requestTimeoutMillis
        respond("", statuses[minOf(requests++, statuses.lastIndex)])
    }) { surviveColdStart(retryDelayMillis = 1) }

    @Test
    fun `reads are retried while the server restarts`() = runTest {
        val client = client(HttpStatusCode.BadGateway, HttpStatusCode.ServiceUnavailable, HttpStatusCode.OK)
        assertEquals(HttpStatusCode.OK, client.get("https://example.com/food").status)
        assertEquals(3, requests)
    }

    @Test
    fun `retrying stops, and ordinary errors are not retried`() = runTest {
        assertEquals(HttpStatusCode.BadGateway, client(HttpStatusCode.BadGateway).get("https://example.com").status)
        assertEquals(4, requests)

        requests = 0
        client(HttpStatusCode.InternalServerError).get("https://example.com")
        assertEquals(1, requests)
    }

    @Test
    fun `writes such as registration are never repeated`() = runTest {
        client(HttpStatusCode.BadGateway).post("https://example.com/register")
        assertEquals(1, requests)
    }

    @Test
    fun `when the connection drops only reads are repeated`() = runTest {
        val client = HttpClient(MockEngine {
            requests++
            throw IOException("connection reset")
        }) { surviveColdStart(retryDelayMillis = 1) }

        assertTrue(runCatching { client.post("https://example.com/register") }.isFailure)
        assertEquals(1, requests)

        requests = 0
        assertTrue(runCatching { client.get("https://example.com/food") }.isFailure)
        assertEquals(4, requests)
    }

    @Test
    fun `requests wait longer than a cold start`() = runTest {
        client(HttpStatusCode.OK).get("https://example.com")
        assertTrue(requestTimeout.toString(), requestTimeout!! > 60_000)
    }
}
