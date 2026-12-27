package com.kvrae.easykitchen.data.repository

import com.kvrae.easykitchen.data.remote.datasource.AiRemoteDataSource
import com.kvrae.easykitchen.domain.model.DetectedFood
import com.kvrae.easykitchen.domain.model.ScanConfidence
import com.kvrae.easykitchen.domain.model.ScanSource
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodScanRepositoryTest {

    private class FakeRemote(var fail: Boolean = false) : AiRemoteDataSource {
        override suspend fun fillRecipe(recipe: com.kvrae.easykitchen.data.remote.dto.AiRecipeRequest) = error("Not used")
        override suspend fun scanMeal(jpeg: ByteArray, language: String, dish: String): com.kvrae.easykitchen.domain.model.ScannedMeal {
            mealCalls++
            return com.kvrae.easykitchen.domain.model.ScannedMeal(language, emptyList())
        }
        var mealCalls = 0

        var calls = 0
        override suspend fun chat(message: String) = error("not used")
        override suspend fun chatQuota() = error("not used")
        override suspend fun scan(jpeg: ByteArray, source: ScanSource): List<DetectedFood> {
            calls++
            if (fail) throw Exception("offline")
            return listOf(DetectedFood("Eggs", ScanConfidence.HIGH))
        }
    }

    @Test
    fun `same photo is only sent once`() = runTest {
        val remote = FakeRemote()
        val repo = FoodScanRepositoryImpl(remote)

        repo.scan(byteArrayOf(1, 2, 3), ScanSource.FRIDGE)
        repo.scan(byteArrayOf(1, 2, 3), ScanSource.FRIDGE)
        repo.scan(byteArrayOf(9), ScanSource.FRIDGE)

        assertEquals(2, remote.calls)
    }

    @Test
    fun `failures are not cached`() = runTest {
        val remote = FakeRemote(fail = true)
        val repo = FoodScanRepositoryImpl(remote)

        assertTrue(repo.scan(byteArrayOf(1), ScanSource.FRIDGE).isFailure)
        remote.fail = false
        assertTrue(repo.scan(byteArrayOf(1), ScanSource.FRIDGE).isSuccess)
        assertEquals(2, remote.calls)
    }

    @Test
    fun `same photo scanned as a different source is a new call`() = runTest {
        val remote = FakeRemote()
        val repo = FoodScanRepositoryImpl(remote)
        repo.scan(byteArrayOf(1), ScanSource.FRIDGE)
        repo.scan(byteArrayOf(1), ScanSource.RECEIPT)
        assertEquals(2, remote.calls)
    }

    @Test
    fun `the same meal photo is asked once per language`() = runTest {
        val remote = FakeRemote()
        val repository = FoodScanRepositoryImpl(remote)
        repeat(2) { assertEquals("en", repository.scanMeal(byteArrayOf(1), "en").getOrThrow().dish) }
        assertEquals(1, remote.mealCalls)
        assertEquals("fr", repository.scanMeal(byteArrayOf(1), "fr").getOrThrow().dish)
        assertEquals(2, remote.mealCalls)
        repeat(2) { repository.scanMeal(byteArrayOf(1), "fr", "Bsissa").getOrThrow() }
        assertEquals(3, remote.mealCalls)
    }
}
