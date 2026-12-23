package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.data.local.entity.PlannedMeal
import com.kvrae.easykitchen.data.repository.MealPlanRepository
import com.kvrae.easykitchen.domain.model.MealSlot
import java.time.LocalDate

class ObserveMealPlanUseCase(private val repository: MealPlanRepository) {
    operator fun invoke(from: LocalDate, to: LocalDate) = repository.observePlan(from, to)
}

class AddMealToPlanUseCase(private val repository: MealPlanRepository) {
    suspend operator fun invoke(
        date: LocalDate,
        slot: MealSlot,
        mealId: String,
        name: String,
        image: String?,
        ingredients: List<String>,
        measures: List<String>,
    ): Boolean = repository.addMeal(
        PlannedMeal(
            date = date.toString(),
            slot = slot.name,
            mealId = mealId,
            name = name,
            image = image,
            ingredients = ingredients,
            measures = measures,
        )
    )
}

class RemovePlannedMealUseCase(private val repository: MealPlanRepository) {
    suspend operator fun invoke(id: Long) = repository.removeMeal(id)
}

class ClearWeekPlanUseCase(private val repository: MealPlanRepository) {
    suspend operator fun invoke(from: LocalDate, to: LocalDate) = repository.clearRange(from, to)

    suspend fun undo(meals: List<PlannedMeal>) = meals.forEach { repository.addMeal(it) }
}

class ObserveShoppingCheckedUseCase(private val repository: MealPlanRepository) {
    operator fun invoke() = repository.observeCheckedItems()
}

class ToggleShoppingItemUseCase(private val repository: MealPlanRepository) {
    suspend operator fun invoke(key: String, checked: Boolean) = repository.setChecked(key, checked)
}

class ClearShoppingChecksUseCase(private val repository: MealPlanRepository) {
    suspend operator fun invoke() = repository.clearChecked()
}
