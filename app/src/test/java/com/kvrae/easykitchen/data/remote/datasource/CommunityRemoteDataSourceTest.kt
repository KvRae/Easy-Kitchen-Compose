package com.kvrae.easykitchen.data.remote.datasource

import android.util.Log
import com.kvrae.easykitchen.data.remote.dto.ReportRequest
import com.kvrae.easykitchen.data.remote.dto.ShareRecipeRequest
import com.kvrae.easykitchen.data.remote.dto.SharedIngredient
import com.kvrae.easykitchen.data.remote.utils.surviveColdStart
import com.kvrae.easykitchen.data.session.signedIn
import com.kvrae.easykitchen.domain.model.CommunityException
import com.kvrae.easykitchen.domain.model.CommunityProblem
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.DefaultRequest
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.header
import io.ktor.http.HttpMethod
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CommunityRemoteDataSourceTest {
    private val requests = mutableListOf<HttpRequestData>()
    private val recipe = ShareRecipeRequest("Brik", listOf(SharedIngredient("Egg", "1")), listOf("Fry."), "fr", consent = true)

    @Before
    fun setUp() {
        mockkStatic(Log::class)
        every { Log.w(any(), any<String>()) } returns 0
    }

    @After
    fun tearDown() = unmockkStatic(Log::class)

    private fun source(status: Int = 200, type: String = "application/json", body: () -> String) = CommunityRemoteDataSourceImpl(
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

    private suspend fun problem(source: CommunityRemoteDataSource, call: suspend CommunityRemoteDataSource.() -> Unit): CommunityProblem? =
        try {
            source.call()
            null
        } catch (e: CommunityException) {
            e.problem
        }

    @Test
    fun `a photo goes in the same request as the recipe`() = runTest {
        source(202) { """{"recipe":{"id":"1","name":"Brik"}}""" }.share(recipe, byteArrayOf(-1, -40, 5))
        val sent = requests.single()
        assertTrue(sent.body.contentType.toString().startsWith("multipart/form-data; boundary="))
        val form = sent.body.toByteArray().toString(Charsets.ISO_8859_1)
        assertTrue(form.contains("name=recipe") && form.contains("\"consent\":true"))
        assertTrue(form.contains("name=photo; filename=\"photo.jpg\"") && form.contains("Content-Type: image/jpeg"))
        assertEquals(CommunityProblem.PHOTO, problem(source(503) { """{"code":"photo_unavailable"}""" }) { share(recipe, byteArrayOf(1)) })
    }

    @Test
    fun `sends the recipe with the account's token`() = runTest {
        source(202) { """{"recipe":{"id":"1","name":"Brik"}}""" }.share(recipe)
        assertEquals("Bearer access-1", requests.single().headers["Authorization"])
        assertTrue(requests.single().url.toString().endsWith("community/recipes"))
        val sent = requests.single().body.toByteArray().decodeToString()
        assertTrue(sent, sent.contains("\"ingredients\":[{\"name\":\"Egg\",\"measure\":\"1\"}]") && sent.contains("\"language\":\"fr\"") && sent.contains("\"consent\":true"))
    }

    @Test
    fun `reads the shared recipes`() = runTest {
        val mine = source {
            """{"author":"sami","recipes":[{"id":"1","name":"Brik","status":"rejected","note":"Trop court","image":"","createdAt":"2026-12-27",
               "ingredients":[{"name":"Egg","measure":"1"}],"steps":["Fry."]},{"id":"2","name":"New","status":"something new"}]}"""
        }.mine()
        assertEquals("sami", mine.author)
        assertTrue(mine.recipes[0].isRejected)
        assertEquals("Egg", mine.recipes[0].ingredients.single().name)
        assertTrue(!mine.recipes[1].isPublished && !mine.recipes[1].isWaiting)
    }

    @Test
    fun `failures say what the user can do`() = runTest {
        fun answer(status: Int, code: String) = source(status) { """{"error":"x","code":"$code"}""" }
        assertEquals(CommunityProblem.EMAIL_UNCONFIRMED, problem(answer(403, "email_unverified")) { share(recipe) })
        assertEquals(CommunityProblem.LIMIT, problem(answer(429, "share_limit")) { share(recipe) })
        assertEquals(CommunityProblem.LIMIT, problem(answer(429, "report_limit")) { report(ReportRequest("1", "wrong", "")) })
        assertEquals(CommunityProblem.INVALID, problem(answer(400, "invalid")) { share(recipe) })
        assertEquals(CommunityProblem.OFFLINE, problem(source { throw IOException("offline") }) { share(recipe) })
        assertEquals(CommunityProblem.UNAVAILABLE, problem(source(502, "text/html") { "<html>" }) { share(recipe) })
        assertEquals(CommunityProblem.UNAVAILABLE, problem(source(200, "text/html") { "<html>" }) { mine() })
        assertEquals(CommunityProblem.NOT_FOUND, problem(source(404) { """{"error":"Recipe not found"}""" }) { remove("1") })
        // A server without this feature
        assertEquals(CommunityProblem.UNAVAILABLE, problem(source(404) { "{}" }) { share(recipe) })
    }

    @Test
    fun `a report says which phone it comes from`() = runTest {
        source(201) { "{}" }.report(ReportRequest("1", "wrong", ""))
        assertEquals("device-1234567890", requests.single().headers["X-Device-Id"])
    }

    @Test
    fun `a recipe is never sent twice by itself`() = runTest {
        problem(source(503) { "{}" }) { share(recipe) }
        assertEquals(1, requests.count { it.method == HttpMethod.Post })
    }
}
