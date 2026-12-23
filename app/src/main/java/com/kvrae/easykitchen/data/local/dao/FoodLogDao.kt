package com.kvrae.easykitchen.data.local.dao

import androidx.room.Update
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.kvrae.easykitchen.data.local.entity.FoodLog
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodLogDao {
    /** Dates are ISO strings, so lexical comparison matches chronological order. */
    @Query("SELECT * FROM food_log WHERE date BETWEEN :from AND :to ORDER BY date, createdAt, id")
    fun observeRange(from: String, to: String): Flow<List<FoodLog>>

    @Insert
    suspend fun insert(log: FoodLog): Long

    @Update
    suspend fun update(log: FoodLog)

    @Query("DELETE FROM food_log WHERE id = :id")
    suspend fun delete(id: Long)
}
