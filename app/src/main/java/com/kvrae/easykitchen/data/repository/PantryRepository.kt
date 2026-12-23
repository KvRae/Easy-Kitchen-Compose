package com.kvrae.easykitchen.data.repository

import androidx.room.withTransaction
import com.kvrae.easykitchen.data.local.dao.MealPlanDao
import com.kvrae.easykitchen.data.local.dao.PantryDao
import com.kvrae.easykitchen.data.local.database.EasyKitchenDb
import com.kvrae.easykitchen.data.local.entity.PantryItem
import com.kvrae.easykitchen.data.local.entity.ShoppingExtra
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface PantryRepository {
    fun observePantry(): Flow<List<PantryItem>>
    suspend fun add(items: List<PantryItem>)
    suspend fun remove(key: String)
    suspend fun clear()
    suspend fun setExpiry(key: String, date: LocalDate?)
    fun observeShoppingExtras(): Flow<List<ShoppingExtra>>
    suspend fun addShoppingExtras(items: List<ShoppingExtra>)
    suspend fun removeShoppingExtra(key: String)
    /** Adds bought items to the pantry and takes them off the shopping list, atomically. */
    suspend fun moveBoughtToPantry(items: List<PantryItem>)
}

class PantryRepositoryImpl(
    private val db: EasyKitchenDb,
    private val pantryDao: PantryDao,
    private val mealPlanDao: MealPlanDao,
) : PantryRepository {
    override fun observePantry() = pantryDao.observePantry()

    override suspend fun add(items: List<PantryItem>) = pantryDao.insertAll(items)

    override suspend fun remove(key: String) = pantryDao.delete(key)

    override suspend fun clear() = pantryDao.clear()

    override suspend fun setExpiry(key: String, date: LocalDate?) =
        pantryDao.setExpiry(key, date?.toString())

    override fun observeShoppingExtras() = pantryDao.observeExtras()

    override suspend fun addShoppingExtras(items: List<ShoppingExtra>) = pantryDao.upsertExtras(items)

    override suspend fun removeShoppingExtra(key: String) = pantryDao.deleteExtra(key)

    override suspend fun moveBoughtToPantry(items: List<PantryItem>) {
        if (items.isEmpty()) return
        db.withTransaction {
            pantryDao.insertAll(items)
            val keys = items.map { it.key }
            pantryDao.deleteExtras(keys)
            keys.forEach { mealPlanDao.uncheck(it) }
        }
    }
}
