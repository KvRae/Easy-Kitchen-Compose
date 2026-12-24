package com.kvrae.easykitchen.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Something the user ate. Amounts are for what was eaten, in kcal and grams. A nutrient is null when it
 * isn't known (some recipes only have calories), which is not the same as zero.
 */
@Entity(tableName = "food_log", indices = [Index("date")])
data class FoodLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    /** ISO-8601 date, e.g. 2026-12-17. */
    val date: String,
    /** [com.kvrae.easykitchen.domain.model.EatingTime] name. */
    val time: String,
    /** In English for a recipe, otherwise as scanned or typed. */
    val name: String,
    /** Set when it's one of the app's recipes. */
    val mealId: String? = null,
    val calories: Double,
    val protein: Double? = null,
    val carbs: Double? = null,
    val fat: Double? = null,
    val fibre: Double? = null,
    val sugar: Double? = null,
    val createdAt: Long = 0,
) {
    /** The same food, [factor] times as much of it. */
    fun times(factor: Double) = copy(
        calories = calories * factor, protein = protein?.times(factor), carbs = carbs?.times(factor),
        fat = fat?.times(factor), fibre = fibre?.times(factor), sugar = sugar?.times(factor),
    )
}
