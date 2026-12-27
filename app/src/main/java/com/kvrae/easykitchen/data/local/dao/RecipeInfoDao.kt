package com.kvrae.easykitchen.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.kvrae.easykitchen.data.local.entity.RecipeInfo
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeInfoDao {
    @Query("SELECT * FROM recipe_info WHERE mealId = :mealId AND promptVersion = :promptVersion")
    fun observe(mealId: String, promptVersion: Int): Flow<RecipeInfo?>

    @Query("SELECT * FROM recipe_info WHERE promptVersion = :promptVersion")
    fun observeAll(promptVersion: Int): Flow<List<RecipeInfo>>

    @Upsert
    suspend fun upsertAll(infos: List<RecipeInfo>)
}
