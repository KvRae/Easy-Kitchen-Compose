package com.kvrae.easykitchen.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.kvrae.easykitchen.data.local.entity.RecipeInfo
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeInfoDao {
    @Query("SELECT * FROM recipe_info WHERE mealId = :mealId AND promptVersion = :promptVersion")
    suspend fun get(mealId: String, promptVersion: Int): RecipeInfo?

    @Query("SELECT * FROM recipe_info WHERE mealId = :mealId AND promptVersion = :promptVersion")
    fun observe(mealId: String, promptVersion: Int): Flow<RecipeInfo?>

    @Upsert
    suspend fun upsert(info: RecipeInfo)

    @Upsert
    suspend fun upsertAll(infos: List<RecipeInfo>)
}
