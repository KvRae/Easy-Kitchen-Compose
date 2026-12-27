package com.kvrae.easykitchen.data.remote.dto

import kotlinx.serialization.Serializable

/** An ingredient as its author typed it, in any language. */
@Serializable
data class SharedIngredient(val name: String, val measure: String = "")

@Serializable
data class ShareRecipeRequest(
    val name: String,
    val ingredients: List<SharedIngredient>,
    val steps: List<String>,
    val language: String,
    /** The user agreed that everyone can see the recipe with their name. The server refuses it otherwise. */
    val consent: Boolean,
    val servings: Int? = null,
    val minutes: Int? = null,
)

/** One of the user's own shared recipes. The text is what they wrote, not the corrected version. */
@Serializable
data class SharedRecipe(
    val id: String,
    val name: String,
    val status: String = "",
    val note: String = "",
    val image: String = "",
    /** The user's own photo didn't show the dish well enough. */
    val photoRefused: Boolean = false,
    val ingredients: List<SharedIngredient> = emptyList(),
    val steps: List<String> = emptyList(),
    val servings: Int? = null,
    val minutes: Int? = null,
) {
    val isWaiting get() = status == "waiting"
    val isPublished get() = status == "published"
    val isRejected get() = status == "rejected"
}

/** [author] is the name other users see. */
@Serializable
data class MySharedRecipes(val author: String = "", val recipes: List<SharedRecipe> = emptyList())

@Serializable
data class ReportRequest(val recipe: String, val reason: String, val details: String)

@Serializable
data class CommunityErrorResponse(val code: String? = null)
