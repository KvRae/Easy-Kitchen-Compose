package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.data.remote.dto.asMealDetail
import com.kvrae.easykitchen.domain.model.DietCheck
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.util.DietAnalyzer

/** Checks a recipe's ingredients against the user's diet profile. Pure and on-device. */
class CheckMealDietUseCase {
    operator fun invoke(ingredients: List<String>, profile: DietProfile): DietCheck {
        val found = DietAnalyzer.analyze(ingredients)
        val excluded = profile.excludedFlags
        return DietCheck(
            flags = found.keys,
            conflicts = found.filterKeys { it in excluded },
        )
    }
}

/** Convenience for list filtering. */
fun CheckMealDietUseCase.isCompatible(
    meal: com.kvrae.easykitchen.data.remote.dto.MealResponse,
    profile: DietProfile,
): Boolean = !profile.isActive || this(meal.asMealDetail().ingredients, profile).isCompatible
