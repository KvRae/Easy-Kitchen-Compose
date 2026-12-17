package com.kvrae.easykitchen.data.repository

import com.kvrae.easykitchen.data.remote.datasource.FoodScanRemoteDataSource
import com.kvrae.easykitchen.data.remote.datasource.FoodScanRemoteDataSourceImpl
import com.kvrae.easykitchen.domain.model.DetectedFood
import com.kvrae.easykitchen.domain.model.ScanConfidence
import com.kvrae.easykitchen.domain.model.ScanSource
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodScanRepositoryTest {

    private class FakeRemote(var fail: Boolean = false) : FoodScanRemoteDataSource {
        var calls = 0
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
    fun `response parsing tolerates fences, unknown confidence and blanks`() {
        val items = FoodScanRemoteDataSourceImpl.parse(
            """```json
            {"items":[{"name":"Eggs","confidence":"HIGH"},{"name":" Milk ","confidence":"maybe"},{"name":""}],"note":"x"}
            ```"""
        )
        assertEquals(listOf("Eggs", "Milk"), items.map { it.name })
        assertEquals(listOf(ScanConfidence.HIGH, ScanConfidence.MEDIUM), items.map { it.confidence })
    }

    @Test
    fun `empty result parses`() {
        assertTrue(FoodScanRemoteDataSourceImpl.parse("{\"items\":[]}").isEmpty())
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
    fun `receipt prompt asks for translation and skips non-food`() {
        val prompt = FoodScanRemoteDataSourceImpl.promptFor(ScanSource.RECEIPT)
        assertTrue(prompt.contains("receipt"))
        assertTrue(prompt.contains("Skip non-food"))
        assertTrue(ScanSource.RECEIPT.maxImageSide > ScanSource.FRIDGE.maxImageSide)
    }
}
