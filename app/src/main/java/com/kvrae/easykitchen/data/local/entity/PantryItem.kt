package com.kvrae.easykitchen.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** An ingredient the user has at home. Keyed by normalized name so recipes can be matched against it. */
@Entity(tableName = "pantry_item")
data class PantryItem(
    @PrimaryKey
    val key: String,
    val name: String,
    val ingredientId: String? = null,
    val description: String? = null,
    val addedAt: Long = 0,
    /** ISO-8601 date the item should be used by, or null if not tracked. */
    val expiresOn: String? = null,
)

/** A shopping list item added by hand (e.g. a recipe's missing ingredient), outside of the meal plan. */
@Entity(tableName = "shopping_extra")
data class ShoppingExtra(
    @PrimaryKey
    val key: String,
    val name: String,
    /** Recipe the item was added for, shown as context on the list. */
    val forMeal: String? = null,
)
