package com.kvrae.easykitchen.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.kvrae.easykitchen.data.local.entity.PlannedMeal
import com.kvrae.easykitchen.data.local.entity.ShoppingChecked
import kotlinx.coroutines.flow.Flow

@Dao
interface MealPlanDao {
    /** Dates are ISO strings, so lexical comparison matches chronological order. */
    @Query("SELECT * FROM planned_meal WHERE date BETWEEN :from AND :to ORDER BY date, id")
    fun observeRange(from: String, to: String): Flow<List<PlannedMeal>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(meal: PlannedMeal): Long

    @Query("DELETE FROM planned_meal WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM planned_meal WHERE date BETWEEN :from AND :to")
    suspend fun deleteRange(from: String, to: String)

    @Query("SELECT name FROM shopping_checked")
    fun observeChecked(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun check(item: ShoppingChecked)

    @Query("DELETE FROM shopping_checked WHERE name = :name")
    suspend fun uncheck(name: String)

    @Query("DELETE FROM shopping_checked")
    suspend fun clearChecked()
}
