package com.kvrae.easykitchen.data.repository

import android.util.Log
import com.kvrae.easykitchen.data.local.dao.RecipeInfoDao
import com.kvrae.easykitchen.data.local.entity.RecipeInfo
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.data.remote.dto.RecipeInfoDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow

/** Time, difficulty and calories of recipes. They come with the server's recipes and are kept for offline use. */
interface RecipeInfoRepository {
    /** The saved info, updated when the server's arrives. Null when there is none. */
    fun observeInfo(mealId: String): Flow<RecipeInfo?>

    fun observeAll(): Flow<List<RecipeInfo>>

    /** False when it could not be saved. */
    suspend fun saveFromServer(meals: List<MealResponse>): Boolean
}

class RecipeInfoRepositoryImpl(
    private val dao: RecipeInfoDao,
    private val clock: () -> Long = System::currentTimeMillis,
) : RecipeInfoRepository {

    override fun observeInfo(mealId: String): Flow<RecipeInfo?> = dao.observe(mealId, PROMPT_VERSION)

    override fun observeAll(): Flow<List<RecipeInfo>> = dao.observeAll(PROMPT_VERSION)

    override suspend fun saveFromServer(meals: List<MealResponse>): Boolean {
        val infos = meals.mapNotNull { meal ->
            val id = meal.idResponse?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            meal.info?.toEntity(id, clock())
        }
        if (infos.isEmpty()) return true
        return try {
            dao.upsertAll(infos)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // The recipes matter more, so they still load without their info
            Log.w("RecipeInfoRepository", "Couldn't save recipe info", e)
            false
        }
    }

    companion object {
        /** Bump when the fields change, so old saved rows are ignored until the server's replace them. */
        const val PROMPT_VERSION = 1

        private val DIFFICULTIES = setOf("Easy", "Medium", "Hard")

        internal fun RecipeInfoDto.toEntity(mealId: String, now: Long): RecipeInfo {
            fun Double?.grams() = this?.takeIf { it in 0.0..1000.0 }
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
                protein = nutrition?.protein.grams(),
                carbs = nutrition?.carbs.grams(),
                fat = nutrition?.fat.grams(),
                fibre = nutrition?.fibre.grams(),
                sugar = nutrition?.sugar.grams(),
            )
        }
    }
}
