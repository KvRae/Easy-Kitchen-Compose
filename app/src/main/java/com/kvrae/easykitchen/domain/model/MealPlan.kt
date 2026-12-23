package com.kvrae.easykitchen.domain.model

import androidx.annotation.StringRes
import com.kvrae.easykitchen.R

/** [label] is the English name (logs, tests); show [labelRes] in the UI. */
enum class MealSlot(val label: String, @StringRes val labelRes: Int) {
    BREAKFAST("Breakfast", R.string.kitchen_slot_breakfast),
    LUNCH("Lunch", R.string.kitchen_slot_lunch),
    DINNER("Dinner", R.string.kitchen_slot_dinner);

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
