package com.kvrae.easykitchen.domain.model

import androidx.annotation.StringRes
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.remote.dto.MealResponse

enum class SuggestionReason(@StringRes val labelRes: Int) {
    LIKED(R.string.nutrition_reason_liked),
    SAVED(R.string.nutrition_reason_saved),
    HIGH_PROTEIN(R.string.nutrition_reason_protein),
    HIGH_FIBRE(R.string.nutrition_reason_fibre),
}

/** [calories] and [protein] are for one serving. */
data class MealSuggestion(val meal: MealResponse, val calories: Int, val protein: Double, val reason: SuggestionReason?)

data class MealSuggestions(
    val time: EatingTime,
    val meals: List<MealSuggestion>,
    /** Today's calories have been eaten, so these are light. */
    val targetReached: Boolean = false,
)
