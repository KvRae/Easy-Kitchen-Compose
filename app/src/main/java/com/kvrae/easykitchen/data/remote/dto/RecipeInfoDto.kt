package com.kvrae.easykitchen.data.remote.dto

import kotlinx.serialization.Serializable

/** Time, difficulty and calories the server stores with a recipe. All fields optional. */
@Serializable
data class RecipeInfoDto(
    val prepMinutes: Int? = null,
    val cookMinutes: Int? = null,
    val totalMinutes: Int? = null,
    val difficulty: String? = null,
    val servings: Int? = null,
    val caloriesPerServing: Int? = null,
)
