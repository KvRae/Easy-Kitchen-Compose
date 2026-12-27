package com.kvrae.easykitchen.data.repository

import android.util.Log
import com.kvrae.easykitchen.data.local.dao.RecipeInfoDao
import com.kvrae.easykitchen.data.local.entity.RecipeInfo
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.data.remote.dto.RecipeInfoDto
import com.kvrae.easykitchen.data.repository.RecipeInfoRepositoryImpl.Companion.toEntity
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecipeInfoRepositoryTest {

    private class FakeDao(private val fail: Boolean = false) : RecipeInfoDao {
        val rows = MutableStateFlow(emptyMap<String, RecipeInfo>())
        override fun observe(mealId: String, promptVersion: Int): Flow<RecipeInfo?> =
            rows.map { all -> all[mealId]?.takeIf { it.promptVersion == promptVersion } }
        override fun observeAll(promptVersion: Int) = rows.map { all -> all.values.filter { it.promptVersion == promptVersion } }
        override suspend fun upsertAll(infos: List<RecipeInfo>) {
            if (fail) throw IllegalStateException("disk full")
            rows.value += infos.associateBy { it.mealId }
        }
    }

    private fun meal(json: String) = Json { ignoreUnknownKeys = true; explicitNulls = false }
        .decodeFromString(MealResponse.serializer(), json)

    @Test
    fun `info from the server is saved`() = runTest {
        val repo = RecipeInfoRepositoryImpl(FakeDao())
        repo.saveFromServer(listOf(meal("""{"_id":"1","info":{"prepMinutes":10,"cookMinutes":20,"totalMinutes":30,"difficulty":"Easy","servings":2,"caloriesPerServing":410}}""")))

        val info = repo.observeInfo("1").first()

        assertEquals(30, info?.totalMinutes)
        assertEquals("Easy", info?.difficulty)
        assertEquals(410, info?.caloriesPerServing)
    }

    @Test
    fun `newer info from the server replaces the saved one`() = runTest {
        val repo = RecipeInfoRepositoryImpl(FakeDao())
        repo.saveFromServer(listOf(meal("""{"_id":"1","info":{"totalMinutes":30}}""")))
        repo.saveFromServer(listOf(meal("""{"_id":"1","info":{"totalMinutes":45}}""")))
        assertEquals(45, repo.observeInfo("1").first()?.totalMinutes)
    }

    @Test
    fun `a recipe without info has none`() = runTest {
        val repo = RecipeInfoRepositoryImpl(FakeDao())
        repo.saveFromServer(listOf(meal("""{"_id":"1"}""")))
        assertNull(repo.observeInfo("1").first())
    }

    @Test
    fun `a failure to save does not stop the recipes`() = runTest {
        mockkStatic(Log::class)
        every { Log.w(any(), any<String>(), any()) } returns 0
        try {
            RecipeInfoRepositoryImpl(FakeDao(fail = true)).saveFromServer(listOf(meal("""{"_id":"1","info":{"totalMinutes":30}}""")))
        } finally {
            unmockkStatic(Log::class)
        }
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
    fun `nutrients are kept, and stay unknown when the server has none`() {
        val known = RecipeInfoDto(nutrition = com.kvrae.easykitchen.data.remote.dto.RecipeNutritionDto(20.5, 50.0, 10.0, 4.0, -1.0)).toEntity("1", 0)
        assertEquals(listOf(20.5, 50.0, 10.0, 4.0, null), listOf(known.protein, known.carbs, known.fat, known.fibre, known.sugar))
        assertNull(RecipeInfoDto(caloriesPerServing = 300).toEntity("1", 0).protein)
    }
}
