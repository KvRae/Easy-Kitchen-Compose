package com.kvrae.easykitchen.data.repository

import com.kvrae.easykitchen.data.local.dao.MealPlanDao
import com.kvrae.easykitchen.data.local.entity.PlannedMeal
import com.kvrae.easykitchen.data.local.entity.ShoppingChecked
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

interface MealPlanRepository {
    fun observePlan(from: LocalDate, to: LocalDate): Flow<List<PlannedMeal>>
    /** Returns false when that meal is already planned for the same day and slot. */
    suspend fun addMeal(meal: PlannedMeal): Boolean
    suspend fun removeMeal(id: Long)
    suspend fun clearRange(from: LocalDate, to: LocalDate)
    fun observeCheckedItems(): Flow<Set<String>>
    suspend fun setChecked(key: String, checked: Boolean)
    suspend fun clearChecked()
}

class MealPlanRepositoryImpl(
    private val dao: MealPlanDao
) : MealPlanRepository {
    override fun observePlan(from: LocalDate, to: LocalDate): Flow<List<PlannedMeal>> =
        dao.observeRange(from.toString(), to.toString())

    override suspend fun addMeal(meal: PlannedMeal): Boolean = dao.insert(meal) != -1L

    override suspend fun removeMeal(id: Long) = dao.deleteById(id)

    override suspend fun clearRange(from: LocalDate, to: LocalDate) =
        dao.deleteRange(from.toString(), to.toString())

    override fun observeCheckedItems(): Flow<Set<String>> =
        dao.observeChecked().map { it.toSet() }

    override suspend fun setChecked(key: String, checked: Boolean) {
        if (checked) dao.check(ShoppingChecked(key)) else dao.uncheck(key)
    }

    override suspend fun clearChecked() = dao.clearChecked()
}
