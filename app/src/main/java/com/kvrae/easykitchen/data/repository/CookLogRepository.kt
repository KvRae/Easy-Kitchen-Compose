package com.kvrae.easykitchen.data.repository

import com.kvrae.easykitchen.data.local.dao.CookLogDao
import com.kvrae.easykitchen.data.local.entity.CookLog
import kotlinx.coroutines.flow.Flow

interface CookLogRepository {
    fun observeAll(): Flow<List<CookLog>>
    fun observeForMeal(mealId: String): Flow<List<CookLog>>
    suspend fun add(log: CookLog): Long
    suspend fun delete(id: Long)
}

class CookLogRepositoryImpl(private val dao: CookLogDao) : CookLogRepository {
    override fun observeAll() = dao.observeAll()
    override fun observeForMeal(mealId: String) = dao.observeForMeal(mealId)
    override suspend fun add(log: CookLog) = dao.insert(log)
    override suspend fun delete(id: Long) = dao.delete(id)
}
