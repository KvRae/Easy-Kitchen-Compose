package com.kvrae.easykitchen.data.remote.dto

import com.kvrae.easykitchen.domain.model.RecipeTexts
import kotlinx.serialization.Serializable

/** Recipe texts in one language. Keys are the English texts in lower case, except for [steps] (recipe id). */
@Serializable
data class RecipeTranslations(
    val meals: Map<String, String> = emptyMap(),
    val ingredients: Map<String, String> = emptyMap(),
    /** Keys and texts have # in place of every number. */
    val measures: Map<String, String> = emptyMap(),
    val areas: Map<String, String> = emptyMap(),
    val categories: Map<String, String> = emptyMap(),
    val steps: Map<String, List<String>> = emptyMap(),
) {
    fun toTexts(language: String) = RecipeTexts(language, meals, ingredients, measures, areas, categories, steps)
}
