package com.kvrae.easykitchen.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.kvrae.easykitchen.data.local.entity.CookLog
import kotlinx.coroutines.flow.Flow

@Dao
interface CookLogDao {
    @Query("SELECT * FROM cook_log ORDER BY cookedOn DESC, createdAt DESC")
    fun observeAll(): Flow<List<CookLog>>

    @Query("SELECT * FROM cook_log WHERE mealId = :mealId ORDER BY cookedOn DESC, createdAt DESC")
    fun observeForMeal(mealId: String): Flow<List<CookLog>>

    @Insert
    suspend fun insert(log: CookLog): Long

    @Query("DELETE FROM cook_log WHERE id = :id")
    suspend fun delete(id: Long)
}
