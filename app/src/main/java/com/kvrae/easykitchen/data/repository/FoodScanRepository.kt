package com.kvrae.easykitchen.data.repository

import com.kvrae.easykitchen.data.remote.datasource.FoodScanRemoteDataSource
import com.kvrae.easykitchen.domain.model.DetectedFood
import com.kvrae.easykitchen.domain.model.ScanSource

interface FoodScanRepository {
    suspend fun scan(jpeg: ByteArray, source: ScanSource): Result<List<DetectedFood>>
}

/**
 * One Gemini call per photo. The last result is kept for the same image bytes, so
 * "Retry"/recomposition or re-reviewing the same photo never pays twice.
 */
class FoodScanRepositoryImpl(private val remote: FoodScanRemoteDataSource) : FoodScanRepository {
    private var last: Triple<Int, ScanSource, List<DetectedFood>>? = null

    override suspend fun scan(jpeg: ByteArray, source: ScanSource): Result<List<DetectedFood>> {
        val hash = jpeg.contentHashCode()
        last?.let { (h, s, items) -> if (h == hash && s == source) return Result.success(items) }
        return try {
            val items = remote.scan(jpeg, source)
            last = Triple(hash, source, items)
            Result.success(items)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
