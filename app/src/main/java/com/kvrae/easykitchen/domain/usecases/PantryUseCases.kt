package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.data.local.entity.PantryItem
import com.kvrae.easykitchen.data.local.entity.ShoppingExtra
import com.kvrae.easykitchen.data.repository.PantryRepository
import com.kvrae.easykitchen.domain.util.IngredientMatcher
import java.time.LocalDate

class ObservePantryUseCase(private val repository: PantryRepository) {
    operator fun invoke() = repository.observePantry()
}

class AddToPantryUseCase(private val repository: PantryRepository) {
    suspend operator fun invoke(name: String, ingredientId: String? = null, description: String? = null) {
        if (name.isBlank()) return
        repository.add(listOf(pantryItem(name, ingredientId, description)))
    }
}

class RemoveFromPantryUseCase(private val repository: PantryRepository) {
    suspend operator fun invoke(key: String) = repository.remove(key)
}

class ClearPantryUseCase(private val repository: PantryRepository) {
    suspend operator fun invoke() = repository.clear()

    suspend fun undo(items: List<PantryItem>) = repository.add(items)
}

class SetPantryExpiryUseCase(private val repository: PantryRepository) {
    suspend operator fun invoke(key: String, date: LocalDate?) = repository.setExpiry(key, date)
}

class ObserveShoppingExtrasUseCase(private val repository: PantryRepository) {
    operator fun invoke() = repository.observeShoppingExtras()
}

class AddToShoppingListUseCase(private val repository: PantryRepository) {
    suspend operator fun invoke(names: List<String>, forMeal: String?) {
        val items = names.map { it.trim() }.filter { it.isNotEmpty() }.map {
            ShoppingExtra(key = IngredientMatcher.normalize(it), name = it, forMeal = forMeal)
        }
        if (items.isNotEmpty()) repository.addShoppingExtras(items)
    }
}

class RemoveShoppingExtraUseCase(private val repository: PantryRepository) {
    suspend operator fun invoke(key: String) = repository.removeShoppingExtra(key)
}

class MoveBoughtToPantryUseCase(private val repository: PantryRepository) {
    suspend operator fun invoke(names: List<String>) =
        repository.moveBoughtToPantry(names.filter { it.isNotBlank() }.map { pantryItem(it) })
}

private fun pantryItem(name: String, ingredientId: String? = null, description: String? = null) = PantryItem(
    key = IngredientMatcher.normalize(name),
    name = name.trim(),
    ingredientId = ingredientId,
    description = description,
    addedAt = System.currentTimeMillis(),
)
