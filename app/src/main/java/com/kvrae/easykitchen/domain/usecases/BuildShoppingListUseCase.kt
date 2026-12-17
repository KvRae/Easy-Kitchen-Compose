package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.data.local.entity.PlannedMeal
import com.kvrae.easykitchen.domain.model.ShoppingListItem

/**
 * Merges the ingredients of every planned meal into one shopping list.
 * Ingredients are grouped case-insensitively; their measures are kept side by side
 * (free-text measures like "1 cup" / "2 tbsp" can't be summed reliably).
 * Unchecked items come first, each group sorted by name.
 */
class BuildShoppingListUseCase {
    operator fun invoke(
        plannedMeals: List<PlannedMeal>,
        checkedKeys: Set<String>,
    ): List<ShoppingListItem> {
        data class Acc(val name: String, val measures: MutableList<String>, val meals: LinkedHashSet<String>)

        val grouped = linkedMapOf<String, Acc>()
        plannedMeals.forEach { meal ->
            meal.ingredients.forEachIndexed { index, raw ->
                val name = raw.trim()
                if (name.isEmpty()) return@forEachIndexed
                val key = normalize(name)
                val acc = grouped.getOrPut(key) { Acc(name, mutableListOf(), linkedSetOf()) }
                meal.measures.getOrNull(index)?.trim()?.takeIf { it.isNotEmpty() }?.let(acc.measures::add)
                acc.meals.add(meal.name)
            }
        }

        return grouped.map { (key, acc) ->
            ShoppingListItem(
                key = key,
                name = acc.name.replaceFirstChar { it.uppercase() },
                measures = acc.measures,
                mealNames = acc.meals.toList(),
                isChecked = key in checkedKeys,
            )
        }.sortedWith(compareBy<ShoppingListItem> { it.isChecked }.thenBy { it.key })
    }

    companion object {
        fun normalize(name: String): String = name.trim().lowercase().replace(Regex("\\s+"), " ")
    }
}
