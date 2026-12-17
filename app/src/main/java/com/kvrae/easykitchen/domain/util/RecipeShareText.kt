package com.kvrae.easykitchen.domain.util

import com.kvrae.easykitchen.data.remote.dto.MealDetail

/** Content of a recipe share card, kept free of Android types so it can be unit tested. */
data class ShareCardContent(
    val title: String,
    val subtitle: String?,
    val facts: List<String>,
    val ingredients: List<String>,
    val moreIngredients: Int,
)

object RecipeShareText {

    const val MAX_CARD_INGREDIENTS = 10

    fun facts(totalMinutes: Int?, difficulty: String?, calories: Int?): List<String> = buildList {
        totalMinutes?.takeIf { it > 0 }?.let { add(formatMinutes(it)) }
        difficulty?.takeIf { it.isNotBlank() }?.let { add(it) }
        calories?.takeIf { it > 0 }?.let { add("$it kcal") }
    }

    fun ingredientLines(meal: MealDetail): List<String> =
        meal.ingredients.mapIndexedNotNull { i, name ->
            val n = name.trim()
            if (n.isEmpty()) return@mapIndexedNotNull null
            val m = meal.measures.getOrNull(i)?.trim().orEmpty()
            if (m.isEmpty()) n else "$m $n"
        }

    fun card(meal: MealDetail, facts: List<String>): ShareCardContent {
        val lines = ingredientLines(meal)
        val subtitle = listOfNotNull(
            meal.area?.takeIf { it.isNotBlank() && !it.equals("Unknown", true) },
            meal.category?.takeIf { it.isNotBlank() },
        ).joinToString(" · ").ifBlank { null }
        return ShareCardContent(
            title = meal.name?.trim().orEmpty().ifBlank { "A recipe" },
            subtitle = subtitle,
            facts = facts,
            ingredients = lines.take(MAX_CARD_INGREDIENTS),
            moreIngredients = (lines.size - MAX_CARD_INGREDIENTS).coerceAtLeast(0),
        )
    }

    /** Plain-text version sent alongside the image (and alone if the image can't be made). */
    fun message(meal: MealDetail, facts: List<String>): String = buildString {
        val card = card(meal, facts)
        append(card.title)
        card.subtitle?.let { append(" ($it)") }
        append('\n')
        if (facts.isNotEmpty()) append(facts.joinToString(" · ")).append('\n')
        val all = ingredientLines(meal)
        if (all.isNotEmpty()) {
            append("\nIngredients:\n")
            all.forEach { append("• ").append(it).append('\n') }
        }
        meal.youtube?.takeIf { it.isNotBlank() }?.let { append("\nVideo: ").append(it).append('\n') }
        meal.source?.takeIf { it.isNotBlank() }?.let { append("Recipe: ").append(it).append('\n') }
        append("\nShared from Easy Kitchen")
    }

    private fun formatMinutes(total: Int): String = when {
        total < 60 -> "$total min"
        total % 60 == 0 -> "${total / 60} h"
        else -> "${total / 60} h ${total % 60} min"
    }
}
