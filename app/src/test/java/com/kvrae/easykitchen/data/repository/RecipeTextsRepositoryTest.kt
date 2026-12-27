package com.kvrae.easykitchen.data.repository

import android.util.Log
import com.kvrae.easykitchen.data.remote.datasource.TranslationDownload
import com.kvrae.easykitchen.data.remote.datasource.TranslationRemoteDataSource
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class RecipeTextsRepositoryTest {

    @get:Rule val folder = TemporaryFolder()

    private val asked = mutableListOf<Pair<String, String?>>()
    private var answer: () -> TranslationDownload? = { file("Tarte", "v1") }
    private val remote = object : TranslationRemoteDataSource {
        override suspend fun download(language: String, knownVersion: String?): TranslationDownload? {
            asked += language to knownVersion
            return answer()
        }
    }

    private fun file(pie: String, version: String) = TranslationDownload("""{"meals":{"pie":"$pie"},"new":1}""", version)

    // A new one stands for a restarted app
    private fun repository() = RecipeTextsRepositoryImpl(remote, folder.root, UnconfinedTestDispatcher())

    @Before fun setUp() {
        mockkStatic(Log::class)
        every { Log.w(any(), any<String>()) } returns 0
    }

    @After fun tearDown() = unmockkStatic(Log::class)

    @Test
    fun `English needs no download`() = runTest {
        val repository = repository().apply { use("en") }
        assertEquals("Pie", repository.texts.value.meal("Pie"))
        assertEquals(emptyList<Any>(), asked)
    }

    @Test
    fun `texts are downloaded once, then work offline`() = runTest {
        repository().apply { use("fr"); use("fr") }
        assertEquals(listOf<Pair<String, String?>>("fr" to null), asked)

        answer = { throw Exception("offline") }
        val restarted = repository().apply { use("fr") }
        assertEquals("Tarte", restarted.texts.value.meal("Pie"))
        assertEquals("fr" to "v1", asked.last())
    }

    @Test
    fun `an unchanged file is kept and a new one replaces it`() = runTest {
        repository().use("fr")
        answer = { null }
        assertEquals("Tarte", repository().apply { use("fr") }.texts.value.meal("Pie"))
        answer = { file("Tourte", "v2") }
        assertEquals("Tourte", repository().apply { use("fr") }.texts.value.meal("Pie"))
        answer = { null }
        repository().use("fr")
        assertEquals("fr" to "v2", asked.last())
    }

    @Test
    fun `new recipes are translated without restarting the app`() = runTest {
        val repository = repository().apply { use("fr") }
        answer = { file("Tourte", "v2") }
        repository.use("fr")
        assertEquals("Tarte", repository.texts.value.meal("Pie"))
        repository.refresh("fr")
        assertEquals("Tourte", repository.texts.value.meal("Pie"))
        assertEquals("fr" to "v1", asked.last())
        repository.refresh("en")
        assertEquals("Pie", repository.texts.value.meal("Pie"))
    }

    @Test
    fun `a broken answer never replaces a good copy`() = runTest {
        repository().use("fr")
        answer = { TranslationDownload("<html>", "v2") }
        assertEquals("Tarte", repository().apply { use("fr") }.texts.value.meal("Pie"))
        answer = { null }
        assertEquals("Tarte", repository().apply { use("fr") }.texts.value.meal("Pie"))
    }

    @Test
    fun `it tries again after a failure`() = runTest {
        answer = { throw Exception("offline") }
        val repository = repository().apply { use("fr") }
        assertEquals("Pie", repository.texts.value.meal("Pie"))
        answer = { file("Tarte", "v1") }
        repository.use("fr")
        assertEquals("Tarte", repository.texts.value.meal("Pie"))
    }

    @Test
    fun `switching language never shows the previous one`() = runTest {
        val repository = repository().apply { use("fr") }
        answer = { throw Exception("offline") }
        repository.use("ar")
        assertEquals("Pie", repository.texts.value.meal("Pie"))
        repository.use("fr")
        assertEquals("Tarte", repository.texts.value.meal("Pie"))
    }
}
