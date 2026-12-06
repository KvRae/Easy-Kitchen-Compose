package com.kvrae.easykitchen.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.kvrae.easykitchen.data.local.entity.Ingredient

@Dao
interface IngredientDao {
    @Query("SELECT * FROM ingredient")
    suspend fun getAll(): List<Ingredient>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(ingredients: List<Ingredient>)

    @Query("DELETE FROM ingredient")
    suspend fun clear()

    /** Atomically replaces the cached ingredients so a failed insert never leaves the cache empty. */
    @Transaction
    suspend fun replaceAll(ingredients: List<Ingredient>) {
        clear()
        insertAll(ingredients)
    }
}
