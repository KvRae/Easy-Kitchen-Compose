package com.kvrae.easykitchen.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class AiChatRequest(val message: String)

@Serializable
data class AiChatResponse(val reply: String, val remaining: Int, val limit: Int)

@Serializable
data class AiScanResponse(val items: List<AiScanItem> = emptyList())

@Serializable
data class AiScanItem(val name: String, val confidence: String? = null)

@Serializable
data class AiMealResponse(val dish: String = "", val items: List<AiMealItem> = emptyList())

@Serializable
data class AiMealItem(
    val name: String,
    val confidence: String? = null,
    val grams: Double = 0.0,
    val calories: Double = 0.0,
    val protein: Double = 0.0,
    val carbs: Double = 0.0,
    val fat: Double = 0.0,
    val fibre: Double = 0.0,
    val sugar: Double = 0.0,
)

@Serializable
data class AiLimitsResponse(val chat: AiQuotaDto)

@Serializable
data class AiQuotaDto(val remaining: Int, val limit: Int)

@Serializable
data class AiErrorResponse(val code: String? = null, val remaining: Int? = null, val limit: Int? = null)

/** What the user has written of a recipe so far. The answer has the same fields, complete. */
@Serializable
data class AiRecipeRequest(
    val name: String,
    val ingredients: List<SharedIngredient>,
    val steps: List<String>,
    val language: String,
    val servings: Int? = null,
    val minutes: Int? = null,
)

@Serializable
data class AiRecipe(
    val name: String = "",
    val ingredients: List<SharedIngredient> = emptyList(),
    val steps: List<String> = emptyList(),
    val servings: Int? = null,
    val minutes: Int? = null,
)

@Serializable
data class AiRecipeResponse(val recipe: AiRecipe, val remaining: Int, val limit: Int)
