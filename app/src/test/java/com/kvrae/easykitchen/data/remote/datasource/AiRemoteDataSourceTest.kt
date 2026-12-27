package com.kvrae.easykitchen.data.remote.datasource

import com.kvrae.easykitchen.data.remote.dto.AiRecipeRequest
import android.util.Log
import com.kvrae.easykitchen.data.remote.utils.surviveColdStart
import com.kvrae.easykitchen.domain.model.AiException
import com.kvrae.easykitchen.domain.model.AiProblem
import com.kvrae.easykitchen.domain.model.AiQuota
import com.kvrae.easykitchen.domain.model.DetectedFood
import com.kvrae.easykitchen.data.session.signedIn
import com.kvrae.easykitchen.domain.model.MealFood
import com.kvrae.easykitchen.domain.model.Nutrition
import com.kvrae.easykitchen.domain.model.ScannedMeal
import com.kvrae.easykitchen.domain.model.ScanConfidence
import com.kvrae.easykitchen.domain.model.ScanSource
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.DefaultRequest
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.header
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import java.io.IOException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

class AiRemoteDataSourceTest {
    private val requests = mutableListOf<HttpRequestData>()

    @Before
    fun setUp() {
        mockkStatic(Log::class)
        every { Log.w(any(), any<String>()) } returns 0
    }

    @After
    fun tearDown() = unmockkStatic(Log::class)

    /** The same plugins as the app's client, which sends JSON headers by default. */
    private fun source(status: Int = 200, type: String = "application/json", body: () -> String) = AiRemoteDataSourceImpl(
        HttpClient(MockEngine { request ->
            requests += request
            respond(body(), HttpStatusCode.fromValue(status), headersOf("Content-Type", type))
        }) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true; isLenient = true }) }
            install(DefaultRequest) {
                header("Content-Type", "application/json")
                header("Accept", "application/json")
            }
            surviveColdStart(retryDelayMillis = 1)
        },
        device = { "device-1234567890" },
        session = signedIn(),
    )

    private suspend fun failure(source: AiRemoteDataSource): AiException {
        try {
            source.chat("Hi")
        } catch (e: AiException) {
            return e
        }
        fail("Expected an AiException")
        throw IllegalStateException()
    }

    @Test
    fun `chat sends the question with the device id`() = runTest {
        val answer = source { """{"reply":"Use oil.","remaining":4,"limit":5}""" }.chat("No butter?")

        assertEquals("Use oil.", answer.reply)
        assertEquals(4, answer.remaining)
        val request = requests.single()
        assertTrue(request.url.encodedPath.endsWith("ai/chat"))
        assertEquals("device-1234567890", request.headers["X-Device-Id"])
        assertEquals("Bearer access-1", request.headers["Authorization"])
        assertEquals("""{"message":"No butter?"}""", String(request.body.toByteArray()))
    }

    @Test
    fun `scan sends the photo itself as a jpeg`() = runTest {
        val foods = source { """{"items":[{"name":"Eggs","confidence":"high"},{"name":"Milk","confidence":"?"}],"remaining":4,"limit":5}""" }
            .scan(byteArrayOf(1, 2, 3), ScanSource.RECEIPT)

        assertEquals(listOf(DetectedFood("Eggs", ScanConfidence.HIGH), DetectedFood("Milk", ScanConfidence.MEDIUM)), foods)
        val request = requests.single()
        assertEquals("receipt", request.url.parameters["source"])
        assertEquals("image/jpeg", (request.body.contentType ?: request.headers["Content-Type"]).toString())
        assertTrue(request.headers.getAll("Content-Type").orEmpty().none { "json" in it })
        assertArrayEquals(byteArrayOf(1, 2, 3), request.body.toByteArray())
    }

    @Test
    fun `a meal scan returns the nutrition of each food`() = runTest {
        val meal = source {
            """{"dish":"Poulet","items":[{"name":"Riz","confidence":"low","grams":180,"calories":234.5,"protein":4.3,
                "carbs":51,"fat":0.4,"fibre":0.7,"sugar":0.1}],"remaining":4,"limit":5}"""
        }.scanMeal(byteArrayOf(1), "fr")

        assertEquals(
            ScannedMeal("Poulet", listOf(MealFood("Riz", 180.0, Nutrition(234.5, 4.3, 51.0, 0.4, 0.7, 0.1), ScanConfidence.LOW))),
            meal
        )
        assertEquals("meal", requests.single().url.parameters["source"])
        assertEquals("fr", requests.single().url.parameters["lang"])
    }

    @Test
    fun `quota is read from the limits`() = runTest {
        val quota = source { """{"chat":{"remaining":2,"limit":5},"scan":{"remaining":5,"limit":5}}""" }.chatQuota()
        assertEquals(AiQuota(2, 5), quota)
    }

    @Test
    fun `asks to complete a recipe`() = runTest {
        val answer = source { """{"recipe":{"name":"Brik","ingredients":[{"name":"Egg","measure":"1"}],"steps":["Fry."],"servings":2},"remaining":3,"limit":5}""" }
            .fillRecipe(AiRecipeRequest("Brik", emptyList(), emptyList(), "fr"))
        assertEquals("Egg", answer.recipe.ingredients.single().name)
        assertEquals(3, answer.remaining)
        assertEquals("device-1234567890", requests.single().headers["X-Device-Id"])
        assertTrue(requests.single().body.toByteArray().decodeToString().contains("\"language\":\"fr\""))
    }

    @Test
    fun `server answers become problems`() = runTest {
        val limited = failure(source(429) { """{"error":"x","code":"device_limit","remaining":0,"limit":5}""" })
        assertEquals(AiProblem.DEVICE_LIMIT, limited.problem)
        assertEquals(AiQuota(0, 5), limited.quota)
        mapOf(
            "account_limit" to AiProblem.DEVICE_LIMIT, "email_unverified" to AiProblem.EMAIL_UNCONFIRMED,
            "app_limit" to AiProblem.SHARED_LIMIT, "network_limit" to AiProblem.SHARED_LIMIT, "busy" to AiProblem.BUSY,
            "too_fast" to AiProblem.BUSY, "blocked" to AiProblem.BLOCKED, "unavailable" to AiProblem.UNAVAILABLE,
        ).forEach { (code, problem) ->
            assertEquals(problem, failure(source(429) { """{"error":"x","code":"$code"}""" }).problem)
        }
    }

    @Test
    fun `a backend without the endpoint, or a web page, is reported as unavailable`() = runTest {
        assertEquals(AiProblem.UNAVAILABLE, failure(source(404) { """{"error":{"message":"Not Found","status":404}}""" }).problem)
        assertEquals(AiProblem.UNAVAILABLE, failure(source(502, "text/html") { "<html>" }).problem)
        assertEquals(AiProblem.UNAVAILABLE, failure(source(200, "text/html") { "<html>" }).problem)
    }

    @Test
    fun `no connection is reported as offline, and questions are never sent twice`() = runTest {
        assertEquals(AiProblem.OFFLINE, failure(source { throw IOException("no network") }).problem)
        assertEquals(1, requests.size)
    }
}
