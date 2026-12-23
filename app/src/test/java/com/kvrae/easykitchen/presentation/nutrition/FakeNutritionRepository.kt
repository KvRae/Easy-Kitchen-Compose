package com.kvrae.easykitchen.presentation.nutrition

import com.kvrae.easykitchen.data.local.entity.WaterLog
import com.kvrae.easykitchen.data.local.entity.FoodLog
import com.kvrae.easykitchen.data.repository.NutritionRepository
import com.kvrae.easykitchen.domain.model.BodyProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/** In-memory stand-in for the Room and DataStore one. */
class FakeNutritionRepository : NutritionRepository {
    val food = MutableStateFlow<List<FoodLog>>(emptyList())
    override val profile = MutableStateFlow<BodyProfile?>(null)
    private var nextId = 1L

    override fun observeFood(from: LocalDate, to: LocalDate) =
        food.map { list -> list.filter { it.date in from.toString()..to.toString() } }

    override suspend fun addFood(log: FoodLog): Long {
        val id = if (log.id != 0L) log.id else nextId++
        food.value = food.value + log.copy(id = id)
        return id
    }

    override suspend fun updateFood(log: FoodLog) {
        food.value = food.value.map { if (it.id == log.id) log else it }
    }

    override suspend fun deleteFood(id: Long) {
        food.value = food.value.filterNot { it.id == id }
    }

    val water = MutableStateFlow<List<WaterLog>>(emptyList())

    override fun observeWater(from: LocalDate, to: LocalDate) =
        water.map { list -> list.filter { it.date in from.toString()..to.toString() } }

    override suspend fun addWater(log: WaterLog): Long {
        val id = nextId++
        water.value = water.value + log.copy(id = id)
        return id
    }

    override suspend fun deleteWater(id: Long) {
        water.value = water.value.filterNot { it.id == id }
    }

    override suspend fun saveProfile(profile: BodyProfile?) {
        this.profile.value = profile
    }
}
