package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.data.remote.dto.asMealDetail
import com.kvrae.easykitchen.domain.model.MealMatch
import com.kvrae.easykitchen.domain.model.PantryMatchResult
import com.kvrae.easykitchen.domain.util.IngredientMatcher

/**
 * Ranks recipes by how little the user needs to buy to cook them.
 * Recipes that use none of the user's ingredients are left out.
 */
class MatchMealsToPantryUseCase {

    operator fun invoke(
        meals: List<MealResponse>,
        haveIngredients: List<String>,
        almostThereMax: Int = ALMOST_THERE_MAX,
    ): PantryMatchResult {
        val have = haveIngredients.map { it.trim() }.filter { it.isNotEmpty() }
        if (have.isEmpty() || meals.isEmpty()) return PantryMatchResult()

        val matches = meals.mapNotNull { meal ->
            val needed = meal.asMealDetail().ingredients
                .filterNot { IngredientMatcher.isStaple(it) }
                .distinctBy { IngredientMatcher.normalize(it) }
            if (needed.isEmpty()) return@mapNotNull null
            val (got, missing) = needed.partition { IngredientMatcher.hasIngredient(have, it) }
            if (got.isEmpty()) null else MealMatch(meal, got.size, missing)
        }.sortedWith(compareBy<MealMatch> { it.missing.size }.thenByDescending { it.haveCount })

        return PantryMatchResult(
            readyToCook = matches.filter { it.missing.isEmpty() },
            almostThere = matches.filter { it.missing.size in 1..almostThereMax },
            moreIdeas = matches.filter { it.missing.size > almostThereMax },
        )
    }

    companion object {
        const val ALMOST_THERE_MAX = 2
    }
}
