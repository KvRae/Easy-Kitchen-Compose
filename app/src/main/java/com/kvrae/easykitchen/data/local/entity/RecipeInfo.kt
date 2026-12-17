package com.kvrae.easykitchen.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * AI-estimated facts about a recipe, cached forever: a recipe's ingredients and steps don't change,
 * so each recipe costs at most one Gemini call. [promptVersion] lets a future prompt change
 * invalidate old rows.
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
)
