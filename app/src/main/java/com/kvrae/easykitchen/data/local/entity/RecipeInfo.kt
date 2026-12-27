package com.kvrae.easykitchen.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Time, difficulty and calories of a recipe, saved from the server's recipes. [promptVersion]
 * lets a future change invalidate old rows.
 */
@Entity(tableName = "recipe_info")
data class RecipeInfo(
    @PrimaryKey
    val mealId: String,
    val totalMinutes: Int?,
    val prepMinutes: Int?,
    val cookMinutes: Int?,
    /** "Easy", "Medium" or "Hard". */
    val difficulty: String?,
    val servings: Int?,
    val caloriesPerServing: Int?,
    val promptVersion: Int,
    val createdAt: Long,
    /** Grams per serving, null when unknown. */
    val protein: Double? = null,
    val carbs: Double? = null,
    val fat: Double? = null,
    val fibre: Double? = null,
    val sugar: Double? = null,
)
