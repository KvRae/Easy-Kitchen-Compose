package com.kvrae.easykitchen.data.repository

import com.kvrae.easykitchen.data.remote.datasource.AiRemoteDataSource
import com.kvrae.easykitchen.domain.model.DetectedFood
import com.kvrae.easykitchen.domain.model.ScanSource
import com.kvrae.easykitchen.domain.model.ScannedMeal
import kotlinx.coroutines.CancellationException

interface FoodScanRepository {
    suspend fun scan(jpeg: ByteArray, source: ScanSource): Result<List<DetectedFood>>
    suspend fun scanMeal(jpeg: ByteArray, language: String, dish: String = ""): Result<ScannedMeal>
}

/**
 * One AI request per photo. The last result is kept for the same image bytes, so
 * "Retry"/recomposition or re-reviewing the same photo never counts twice.
 */
class FoodScanRepositoryImpl(private val remote: AiRemoteDataSource) : FoodScanRepository {
    private var last: Pair<Any, Any>? = null

    override suspend fun scan(jpeg: ByteArray, source: ScanSource): Result<List<DetectedFood>> =
        once(jpeg.contentHashCode() to source) { remote.scan(jpeg, source) }

    override suspend fun scanMeal(jpeg: ByteArray, language: String, dish: String): Result<ScannedMeal> =
        once(Triple(jpeg.contentHashCode(), language, dish)) { remote.scanMeal(jpeg, language, dish) }

    private suspend inline fun <reified T : Any> once(request: Any, send: () -> T): Result<T> {
        last?.let { (same, answer) -> if (same == request && answer is T) return Result.success(answer) }
        return try {
            Result.success(send().also { last = request to it })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
