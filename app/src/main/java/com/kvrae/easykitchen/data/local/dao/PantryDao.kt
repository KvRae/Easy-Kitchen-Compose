package com.kvrae.easykitchen.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.kvrae.easykitchen.data.local.entity.PantryItem
import com.kvrae.easykitchen.data.local.entity.ShoppingExtra
import kotlinx.coroutines.flow.Flow

@Dao
interface PantryDao {
    @Query("SELECT * FROM pantry_item ORDER BY name COLLATE NOCASE")
    fun observePantry(): Flow<List<PantryItem>>

    /** Keeps an existing row (and its expiry date) if the item is already in the pantry. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<PantryItem>)

    @Query("DELETE FROM pantry_item WHERE `key` = :key")
    suspend fun delete(key: String)

    @Query("DELETE FROM pantry_item")
    suspend fun clear()

    @Query("UPDATE pantry_item SET expiresOn = :expiresOn WHERE `key` = :key")
    suspend fun setExpiry(key: String, expiresOn: String?)

    @Query("SELECT * FROM shopping_extra")
    fun observeExtras(): Flow<List<ShoppingExtra>>

    @Upsert
    suspend fun upsertExtras(items: List<ShoppingExtra>)

    @Query("DELETE FROM shopping_extra WHERE `key` = :key")
    suspend fun deleteExtra(key: String)

    @Query("DELETE FROM shopping_extra WHERE `key` IN (:keys)")
    suspend fun deleteExtras(keys: List<String>)
}
