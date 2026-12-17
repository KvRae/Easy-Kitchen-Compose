package com.kvrae.easykitchen.data.repository

import com.kvrae.easykitchen.data.local.dao.RecipeInfoDao
import com.kvrae.easykitchen.data.local.entity.RecipeInfo
import com.kvrae.easykitchen.data.remote.datasource.RecipeInfoDto
import com.kvrae.easykitchen.data.remote.datasource.RecipeInfoRemoteDataSource
import com.kvrae.easykitchen.data.remote.datasource.RecipeInfoRemoteDataSourceImpl
import com.kvrae.easykitchen.data.remote.datasource.RecipeInfoRequest
import com.kvrae.easykitchen.data.repository.RecipeInfoRepositoryImpl.Companion.toEntity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeInfoRepositoryTest {

    private class FakeDao : RecipeInfoDao {
        val rows = mutableMapOf<String, RecipeInfo>()
        override suspend fun get(mealId: String, promptVersion: Int) =
            rows[mealId]?.takeIf { it.promptVersion == promptVersion }
        override fun observe(mealId: String, promptVersion: Int): Flow<RecipeInfo?> = flowOf(rows[mealId])
        override suspend fun upsert(info: RecipeInfo) { rows[info.mealId] = info }
    }

    private class FakeRemote(var answer: () -> RecipeInfoDto) : RecipeInfoRemoteDataSource {
        var calls = 0
        var gate: CompletableDeferred<Unit>? = null
        override suspend fun estimate(request: RecipeInfoRequest): RecipeInfoDto {
            calls++
            gate?.await()
            return answer()
        }
    }

    private val request = RecipeInfoRequest("Curry", "Chicken", "Indian", listOf("Chicken"), listOf("500g"), "Cook it.")
    private val good = RecipeInfoDto(prepMinutes = 15, cookMinutes = 30, totalMinutes = 45, difficulty = "easy", servings = 4, caloriesPerServing = 520)

    @Test
    fun `second request is served from the cache`() = runTest {
        val dao = FakeDao()
        val remote = FakeRemote { good }
        val repo = RecipeInfoRepositoryImpl(dao, remote, scope = backgroundScope)

        val first = repo.getInfo("1", request).getOrThrow()
        val second = repo.getInfo("1", request).getOrThrow()

        assertEquals(1, remote.calls)
        assertEquals(first, second)
        assertEquals(45, dao.rows["1"]?.totalMinutes)
    }

    @Test
    fun `concurrent requests for the same recipe share one call`() = runTest {
        val remote = FakeRemote { good }.apply { gate = CompletableDeferred() }
        val repo = RecipeInfoRepositoryImpl(FakeDao(), remote, scope = backgroundScope)

        val a = async { repo.getInfo("1", request) }
        val b = async { repo.getInfo("1", request) }
        testScheduler.advanceUntilIdle()
        remote.gate!!.complete(Unit)

        assertTrue(a.await().isSuccess && b.await().isSuccess)
        assertEquals(1, remote.calls)
    }

    @Test
    fun `failure is not retried during the cooldown, then is retried`() = runTest {
        var now = 0L
        val remote = FakeRemote { throw Exception("quota") }
        val repo = RecipeInfoRepositoryImpl(FakeDao(), remote, scope = backgroundScope, clock = { now })

        assertTrue(repo.getInfo("1", request).isFailure)
        assertTrue(repo.getInfo("1", request).isFailure)
        assertEquals(1, remote.calls)

        now += RecipeInfoRepositoryImpl.FAILURE_COOLDOWN_MS
        remote.answer = { good }
        assertTrue(repo.getInfo("1", request).isSuccess)
        assertEquals(2, remote.calls)
    }

    @Test
    fun `old prompt version rows are re-estimated`() = runTest {
        val dao = FakeDao()
        dao.rows["1"] = good.toEntity("1", 0).copy(promptVersion = 0)
        val remote = FakeRemote { good }
        val repo = RecipeInfoRepositoryImpl(dao, remote, scope = backgroundScope)

        repo.getInfo("1", request)

        assertEquals(1, remote.calls)
        assertEquals(RecipeInfoRepositoryImpl.PROMPT_VERSION, dao.rows["1"]?.promptVersion)
    }

    @Test
    fun `invalid values are dropped and total is derived`() {
        val info = RecipeInfoDto(
            prepMinutes = 10, cookMinutes = 20, totalMinutes = -5,
            difficulty = "Impossible", servings = 0, caloriesPerServing = 99999
        ).toEntity("1", 0)

        assertEquals(30, info.totalMinutes)
        assertNull(info.difficulty)
        assertNull(info.servings)
        assertNull(info.caloriesPerServing)
    }

    @Test
    fun `difficulty is normalised`() {
        assertEquals("Medium", RecipeInfoDto(difficulty = " MEDIUM ").toEntity("1", 0).difficulty)
    }

    @Test
    fun `json is parsed even inside markdown fences`() {
        val dto = RecipeInfoRemoteDataSourceImpl().parse(
            "```json\n{\"totalMinutes\": 40, \"difficulty\": \"Easy\", \"servings\": 2, \"extra\": true}\n```"
        )
        assertEquals(40, dto.totalMinutes)
        assertEquals("Easy", dto.difficulty)
        assertEquals(2, dto.servings)
    }
}
