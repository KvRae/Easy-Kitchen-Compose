package com.kvrae.easykitchen.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.kvrae.easykitchen.data.local.entity.WaterLog
import kotlinx.coroutines.flow.Flow

@Dao
interface WaterLogDao {
    /** Dates are ISO strings, so lexical comparison matches chronological order. */
    @Query("SELECT * FROM water_log WHERE date BETWEEN :from AND :to ORDER BY date, id")
    fun observeRange(from: String, to: String): Flow<List<WaterLog>>

    @Insert
    suspend fun insert(log: WaterLog): Long

    @Query("DELETE FROM water_log WHERE id = :id")
    suspend fun delete(id: Long)
}
