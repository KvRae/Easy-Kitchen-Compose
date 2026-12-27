package com.kvrae.easykitchen.presentation.meal_detail

import androidx.annotation.StringRes
import com.kvrae.easykitchen.R

/** The translated name of a level. The server and the database keep it in English: "Easy", "Medium" or "Hard". */
@StringRes
fun recipeLevelRes(difficulty: String?): Int? = when (difficulty) {
    "Easy" -> R.string.recipes_level_easy
    "Medium" -> R.string.recipes_level_medium
    "Hard" -> R.string.recipes_level_hard
    else -> null
}
