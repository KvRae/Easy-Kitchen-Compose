package com.kvrae.easykitchen.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A meal scheduled for a given day and slot. Name, image and ingredients are
 * snapshotted so the plan and shopping list keep working offline.
 */
@Entity(
    tableName = "planned_meal",
    indices = [Index(value = ["date", "slot", "mealId"], unique = true)]
)
data class PlannedMeal(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    /** ISO-8601 date, e.g. 2026-12-17. */
    val date: String,
    /** [com.kvrae.easykitchen.domain.model.MealSlot] name. */
    val slot: String,
    val mealId: String,
    val name: String,
    val image: String? = null,
    val ingredients: List<String> = emptyList(),
    val measures: List<String> = emptyList(),
)

/** An ingredient name the user ticked off on the shopping list. */
@Entity(tableName = "shopping_checked")
data class ShoppingChecked(
    @PrimaryKey
    val name: String,
)
