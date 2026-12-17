package com.kvrae.easykitchen.domain.model

import com.kvrae.easykitchen.data.remote.dto.MealResponse

data class MealMatch(
    val meal: MealResponse,
    /** How many of the recipe's ingredients the user already has. */
    val haveCount: Int,
    /** Recipe ingredients the user doesn't have (staples like salt and water excluded). */
    val missing: List<String>,
)

data class PantryMatchResult(
    /** Nothing missing. */
    val readyToCook: List<MealMatch> = emptyList(),
    /** Missing one or two ingredients. */
    val almostThere: List<MealMatch> = emptyList(),
    /** Uses at least one of the user's ingredients but needs more shopping. */
    val moreIdeas: List<MealMatch> = emptyList(),
) {
    val isEmpty get() = readyToCook.isEmpty() && almostThere.isEmpty() && moreIdeas.isEmpty()
}
