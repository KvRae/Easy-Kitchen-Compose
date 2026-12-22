package com.kvrae.easykitchen.data.repository

import android.util.Log
import com.kvrae.easykitchen.data.local.dao.RecipeInfoDao
import com.kvrae.easykitchen.data.local.entity.RecipeInfo
import com.kvrae.easykitchen.data.remote.datasource.RecipeInfoDto
import com.kvrae.easykitchen.data.remote.datasource.RecipeInfoRemoteDataSource
import com.kvrae.easykitchen.data.remote.datasource.RecipeInfoRequest
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async

interface RecipeInfoRepository {
    /** Cached info if present, otherwise one Gemini call whose result is cached. */
    suspend fun getInfo(mealId: String, request: RecipeInfoRequest): Result<RecipeInfo>

    /** Cached info only; never calls Gemini. */
    suspend fun getCached(mealId: String): RecipeInfo?

    /** Caches the info that came with the server's recipes, so they need no Gemini call. */
    suspend fun saveFromServer(meals: List<MealResponse>)
}

/**
 * Keeps Gemini usage low:
 * - The server sends info with most recipes; Gemini is only asked about the others.
 * - Room cache that never expires (keyed by meal id + [PROMPT_VERSION]).
 * - Concurrent requests for the same recipe share one in-flight call.
 * - Calls run in the repository's own scope, so leaving the screen mid-request
 *   doesn't throw away an answer that was already paid for; it still gets cached.
 * - After a failure, the same recipe isn't retried for [FAILURE_COOLDOWN_MS].
 */
class RecipeInfoRepositoryImpl(
    private val dao: RecipeInfoDao,
    private val remote: RecipeInfoRemoteDataSource,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    private val clock: () -> Long = System::currentTimeMillis,
) : RecipeInfoRepository {

    private val lock = Any()
    private val inFlight = mutableMapOf<String, Deferred<Result<RecipeInfo>>>()
    private val failedAt = mutableMapOf<String, Pair<Long, Throwable>>()

    override suspend fun getCached(mealId: String): RecipeInfo? = dao.get(mealId, PROMPT_VERSION)

    override suspend fun saveFromServer(meals: List<MealResponse>) {
        val infos = meals.mapNotNull { meal ->
            val id = meal.idResponse?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            // An incomplete entry would hide the button that asks for an estimate
            meal.info?.toEntity(id, clock())?.takeIf { it.totalMinutes != null && it.caloriesPerServing != null }
        }
        if (infos.isEmpty()) return
        try {
            dao.upsertAll(infos)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // The recipes matter more: without this cache the app asks for an estimate as before
            Log.w("RecipeInfoRepository", "Couldn't cache recipe info", e)
        }
    }

    override suspend fun getInfo(mealId: String, request: RecipeInfoRequest): Result<RecipeInfo> {
        dao.get(mealId, PROMPT_VERSION)?.let { return Result.success(it) }

        val deferred = synchronized(lock) {
            failedAt[mealId]?.let { (time, error) ->
                if (clock() - time < FAILURE_COOLDOWN_MS) return Result.failure(error)
                failedAt.remove(mealId)
            }
            inFlight.getOrPut(mealId) {
                // LAZY so the job can't finish (and clean up) before it is registered.
                scope.async(start = CoroutineStart.LAZY) { fetch(mealId, request) }
            }
        }
        deferred.start()
        return deferred.await()
    }

    private suspend fun fetch(mealId: String, request: RecipeInfoRequest): Result<RecipeInfo> {
        val result = try {
            // Re-check: an earlier call may have cached it while this one was queued.
            val info = dao.get(mealId, PROMPT_VERSION)
                ?: remote.estimate(request).toEntity(mealId, clock()).also { dao.upsert(it) }
            Result.success(info)
        } catch (e: Exception) {
            Result.failure(e)
        }
        synchronized(lock) {
            inFlight.remove(mealId)
            result.exceptionOrNull()?.let { failedAt[mealId] = clock() to it }
        }
        return result
    }

    companion object {
        /** Bump when the prompt or fields change, so old cached rows are re-estimated. */
        const val PROMPT_VERSION = 1
        const val FAILURE_COOLDOWN_MS = 60_000L

        private val DIFFICULTIES = setOf("Easy", "Medium", "Hard")

        internal fun RecipeInfoDto.toEntity(mealId: String, now: Long): RecipeInfo {
            fun Int?.inRange(range: IntRange) = this?.takeIf { it in range }
            val prep = prepMinutes.inRange(0..24 * 60)
            val cook = cookMinutes.inRange(0..24 * 60)
            // Up to two weeks: some recipes ferment or dry for days
            val total = totalMinutes.inRange(1..14 * 24 * 60)
                ?: listOfNotNull(prep, cook).takeIf { it.isNotEmpty() }?.sum()?.takeIf { it > 0 }
            return RecipeInfo(
                mealId = mealId,
                totalMinutes = total,
                prepMinutes = prep,
                cookMinutes = cook,
                difficulty = difficulty?.trim()?.lowercase()?.replaceFirstChar { it.uppercase() }
                    ?.takeIf { it in DIFFICULTIES },
                servings = servings.inRange(1..50),
                caloriesPerServing = caloriesPerServing.inRange(10..5000),
                promptVersion = PROMPT_VERSION,
                createdAt = now,
            )
        }
    }
}
