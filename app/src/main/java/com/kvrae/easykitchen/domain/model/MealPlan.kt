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
    /** Already covered by something in the pantry. */
    val inPantry: Boolean = false,
    /** Added by hand (not only from the meal plan), so it can be removed from the list. */
    val isExtra: Boolean = false,
)
