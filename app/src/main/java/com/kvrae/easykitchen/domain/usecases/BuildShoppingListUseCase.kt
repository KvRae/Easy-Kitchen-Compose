package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.data.local.entity.PlannedMeal
import com.kvrae.easykitchen.data.local.entity.ShoppingExtra
import com.kvrae.easykitchen.domain.model.ShoppingListItem
import com.kvrae.easykitchen.domain.util.IngredientMatcher

/**
 * Merges the ingredients of every planned meal, plus items added by hand, into one shopping list.
 * Ingredients are grouped case-insensitively; their measures are kept side by side
 * (free-text measures like "1 cup" / "2 tbsp" can't be summed reliably).
 * Plain water is only on it when added by hand.
 * Order: still to buy, then already in the pantry, then checked; each group sorted by name.
 */
class BuildShoppingListUseCase {
    operator fun invoke(
        plannedMeals: List<PlannedMeal>,
        checkedKeys: Set<String>,
        extras: List<ShoppingExtra> = emptyList(),
        pantryNames: List<String> = emptyList(),
    ): List<ShoppingListItem> {
        class Acc(val name: String) {
            val measures = mutableListOf<String>()
            val meals = linkedSetOf<String>()
            var isExtra = false
        }

        val grouped = linkedMapOf<String, Acc>()
        plannedMeals.forEach { meal ->
            meal.ingredients.forEachIndexed { index, raw ->
                val name = raw.trim()
                if (name.isEmpty() || IngredientMatcher.isPlainWater(name)) return@forEachIndexed
                val acc = grouped.getOrPut(normalize(name)) { Acc(name) }
                meal.measures.getOrNull(index)?.trim()?.takeIf { it.isNotEmpty() }?.let(acc.measures::add)
                acc.meals.add(meal.name)
            }
        }
        extras.forEach { extra ->
            val name = extra.name.trim()
            if (name.isEmpty()) return@forEach
            val acc = grouped.getOrPut(normalize(name)) { Acc(name) }
            acc.isExtra = true
            extra.forMeal?.takeIf { it.isNotBlank() }?.let(acc.meals::add)
        }

        return grouped.map { (key, acc) ->
            ShoppingListItem(
                key = key,
                name = acc.name.replaceFirstChar { it.uppercase() },
                measures = acc.measures,
                mealNames = acc.meals.toList(),
                isChecked = key in checkedKeys,
                inPantry = IngredientMatcher.hasIngredient(pantryNames, acc.name),
                isExtra = acc.isExtra,
            )
        }.sortedWith(
            compareBy<ShoppingListItem> { it.isChecked }.thenBy { it.inPantry }.thenBy { it.key }
        )
    }

    companion object {
        fun normalize(name: String): String = IngredientMatcher.normalize(name)
    }
}
