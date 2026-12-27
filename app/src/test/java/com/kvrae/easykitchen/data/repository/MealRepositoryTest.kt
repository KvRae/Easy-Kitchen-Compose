package com.kvrae.easykitchen.data.repository

import android.util.Log
import com.kvrae.easykitchen.data.local.CatalogueVersion
import com.kvrae.easykitchen.data.local.CatalogueVersionFile
import com.kvrae.easykitchen.data.local.dao.MealDao
import com.kvrae.easykitchen.data.local.entity.Meal
import com.kvrae.easykitchen.data.mapper.toEntity
import com.kvrae.easykitchen.data.remote.datasource.MealRemoteDataSource
import com.kvrae.easykitchen.data.remote.datasource.MealsDownload
import com.kvrae.easykitchen.data.remote.datasource.MealsRemoteDataSourceImpl
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.data.remote.datasource.utils.testMeal
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class MealRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private fun meals(vararg names: String) = names.map { testMeal(it) }
    private val Result<List<MealResponse>>.names get() = getOrThrow().map { it.strMeal }

    private var rows = emptyList<Meal>()
    private val dao = mockk<MealDao> {
        coEvery { getAllMeals() } answers { rows }
        coEvery { replaceAll(any()) } answers { rows = firstArg() }
    }
    private var infoSaved = true
    private val info = mockk<RecipeInfoRepository> { coEvery { saveFromServer(any()) } answers { infoSaved } }
    private val version = object : CatalogueVersion {
        var value: String? = null
        override fun read() = value
        override fun save(version: String?) { value = version }
    }

    private inner class Server : MealRemoteDataSource {
        var full = CompletableDeferred<MealsDownload?>()
        var page = CompletableDeferred<List<MealResponse>>()
        val asked = mutableListOf<String?>()
        override suspend fun getMeals(knownVersion: String?): MealsDownload? { asked += knownVersion; return full.await() }
        override suspend fun getFirstMeals(count: Int) = page.await()
    }

    private val server = Server()
    private fun TestScope.repository() =
        MealRepositoryImpl(server, dao, info, version, StandardTestDispatcher(testScheduler))

    @Before
    fun setUp() {
        mockkStatic(Log::class)
        every { Log.e(any(), any(), any()) } returns 0
    }

    @After
    fun tearDown() = unmockkAll()

    @Test
    fun `a new phone shows the first page and then every recipe`() = runTest {
        val shown = mutableListOf<List<String?>>()
        val job = launch { repository().observeMeals().collect { shown += it.names } }
        server.page.complete(meals("a"))
        runCurrent()
        assertEquals(listOf(listOf("a")), shown)
        assertTrue("a part of the list must never be saved as if it were all of it", rows.isEmpty())

        server.full.complete(MealsDownload(meals("a", "b"), "v1"))
        job.join()
        assertEquals(listOf(listOf("a"), listOf("a", "b")), shown)
        assertEquals(2, rows.size)
        assertEquals("v1", version.value)
    }

    @Test
    fun `tells when new recipes have come, but not when nothing changed`() = runTest {
        rows = meals("a").map { it.toEntity() }
        val repository = repository()
        var downloads = 0
        val listening = launch { repository.downloads.collect { downloads++ } }
        runCurrent()
        server.full.complete(null)
        repository.observeMeals().toList()
        runCurrent()
        assertEquals(0, downloads)
        server.full = CompletableDeferred(MealsDownload(meals("a", "b"), "v2"))
        repository.observeMeals().toList()
        runCurrent()
        assertEquals(1, downloads)
        listening.cancel()
    }

    @Test
    fun `a failed first page doesn't matter`() = runTest {
        server.page.completeExceptionally(Exception("old server"))
        server.full.complete(MealsDownload(meals("a", "b"), null))
        assertEquals(listOf(listOf("a", "b")), repository().observeMeals().toList().map { it.names })
    }

    @Test
    fun `one-shot callers get all recipes, never only the first page`() = runTest {
        server.page.complete(meals("a"))
        val result = async { repository().getMeals() }
        runCurrent()
        assertTrue(result.isActive)
        server.full.complete(MealsDownload(meals("a", "b"), "v1"))
        assertEquals(listOf("a", "b"), result.await().names)
    }

    @Test
    fun `unchanged recipes are neither downloaded nor shown again`() = runTest {
        rows = meals("a").map { it.toEntity() }
        version.value = "v1"
        server.full.complete(null)
        assertEquals(listOf(listOf("a")), repository().observeMeals().toList().map { it.names })
        assertEquals(listOf<String?>("v1"), server.asked)
        assertEquals("v1", version.value)
    }

    @Test
    fun `a version without saved recipes is not used`() = runTest {
        version.value = "v1"
        server.page.completeExceptionally(Exception())
        server.full.complete(MealsDownload(meals("a"), "v1"))
        repository().observeMeals().toList()
        assertEquals(listOf<String?>(null), server.asked)
    }

    @Test
    fun `two screens share one download`() = runTest {
        rows = meals("old").map { it.toEntity() }
        val repository = repository()
        val home = async { repository.observeMeals().toList() }
        val recipes = async { repository.observeMeals().toList() }
        runCurrent()
        server.full.complete(MealsDownload(meals("new"), "v2"))
        val expected = listOf(listOf("old"), listOf("new"))
        assertEquals(expected, home.await().map { it.names })
        assertEquals(expected, recipes.await().map { it.names })
        assertEquals(1, server.asked.size)

        repository.observeMeals().toList()
        assertEquals("a later refresh asks again", 2, server.asked.size)
    }

    @Test
    fun `closing the screen that downloads leaves the other one working`() = runTest {
        rows = meals("old").map { it.toEntity() }
        val repository = repository()
        val closed = launch { repository.observeMeals().collect {} }
        runCurrent()
        val open = async { repository.observeMeals().toList() }
        runCurrent()
        closed.cancel()
        server.full.complete(MealsDownload(meals("new"), "v2"))
        assertEquals(listOf(listOf("old"), listOf("new")), open.await().map { it.names })
    }

    @Test
    fun `failures are reported only when there is nothing saved`() = runTest {
        server.page.completeExceptionally(Exception("offline"))
        server.full.completeExceptionally(Exception("offline"))
        assertEquals("offline", repository().observeMeals().toList().single().exceptionOrNull()?.message)
        rows = meals("a").map { it.toEntity() }
        assertEquals(listOf(listOf("a")), repository().observeMeals().toList().map { it.names })
    }

    @Test
    fun `when the recipe info isn't saved everything is downloaded again next time`() = runTest {
        rows = meals("a").map { it.toEntity() }
        version.value = "v1"
        infoSaved = false
        server.full.complete(MealsDownload(meals("b"), "v2"))
        repository().observeMeals().toList()
        assertNull(version.value)
    }

    @Test
    fun `the version belongs to the app version that saved it`() {
        val file = File(folder.root, "recipes.version")
        CatalogueVersionFile(file, 5).save("W/\"abc\"")
        assertEquals("W/\"abc\"", CatalogueVersionFile(file, 5).read())
        assertNull(CatalogueVersionFile(file, 6).read())
        CatalogueVersionFile(file, 5).save(null)
        assertNull(CatalogueVersionFile(file, 5).read())
    }

    @Test
    fun `the server is asked with the known version and for pages`() = runTest {
        val urls = mutableListOf<String>()
        val source = MealsRemoteDataSourceImpl(HttpClient(MockEngine { request ->
            urls += request.url.encodedQuery
            if (request.headers[HttpHeaders.IfNoneMatch] == "v1") respond("", HttpStatusCode.NotModified)
            else respond(Json.encodeToString(meals("a")), HttpStatusCode.OK, headersOf(HttpHeaders.ETag, "v1"))
        }))
        val download = source.getMeals()!!
        assertEquals("v1", download.version)
        assertEquals("a", download.meals.single().strMeal)
        assertNull(source.getMeals("v1"))
        assertEquals("a", source.getFirstMeals(40).single().strMeal)
        assertEquals("page=1&limit=40", urls.last())
    }
}
