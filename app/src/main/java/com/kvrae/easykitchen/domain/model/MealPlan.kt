package com.kvrae.easykitchen.domain.model

enum class MealSlot(val label: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner");

    companion object {
        fun fromName(name: String): MealSlot = entries.firstOrNull { it.name == name } ?: DINNER
    }
}

/** One line of the aggregated shopping list. [key] is the normalized ingredient name. */
data class ShoppingListItem(
    val key: String,
    val name: String,
    val measures: List<String>,
    val mealNames: List<String>,
    val isChecked: Boolean,
)
