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

/**
 * The words around the recipe content, so the app can pass translated ones. Format strings use
 * positional args (`%1$d`). Defaults are English, which keeps this class free of Android resources.
 */
data class ShareLabels(
    val minutes: String = "%1\$d min",
    val hours: String = "%1\$d h",
    val hoursMinutes: String = "%1\$d h %2\$d min",
    val kcal: String = "%1\$d kcal",
    val aRecipe: String = "A recipe",
    val ingredients: String = "Ingredients:",
    val video: String = "Video:",
    val source: String = "Recipe:",
    val recipeCredit: String = "Recipe: %1\$s",
    val photoCredit: String = "Photo: %1\$s",
    val footer: String = "Shared from Easy Kitchen",
    val more: String = "+ %1\$d more",
    val tagline: String = "Cook it tonight",
    /** Added to the credit when the recipe text is a translation. */
    val translated: String? = null,
)

object RecipeShareText {

    const val MAX_CARD_INGREDIENTS = 10

    fun facts(
        totalMinutes: Int?,
        difficulty: String?,
        calories: Int?,
        labels: ShareLabels = ShareLabels(),
    ): List<String> = buildList {
        totalMinutes?.takeIf { it > 0 }?.let { add(formatMinutes(it, labels)) }
        difficulty?.takeIf { it.isNotBlank() }?.let { add(it) }
        calories?.takeIf { it > 0 }?.let { add(labels.kcal.format(it)) }
    }

    fun ingredientLines(meal: MealDetail): List<String> =
        meal.ingredients.mapIndexedNotNull { i, name ->
            val n = name.trim()
            if (n.isEmpty()) return@mapIndexedNotNull null
            val m = meal.measures.getOrNull(i)?.trim().orEmpty()
            if (m.isEmpty()) n else "$m $n"
        }

    fun card(meal: MealDetail, facts: List<String>, labels: ShareLabels = ShareLabels()): ShareCardContent {
        val lines = ingredientLines(meal)
        val subtitle = listOfNotNull(
            meal.area?.takeIf { it.isNotBlank() && !it.equals("Unknown", true) },
            meal.category?.takeIf { it.isNotBlank() },
        ).joinToString(" · ").ifBlank { null }
        return ShareCardContent(
            title = meal.name?.trim().orEmpty().ifBlank { labels.aRecipe },
            subtitle = subtitle,
            facts = facts,
            ingredients = lines.take(MAX_CARD_INGREDIENTS),
            moreIngredients = (lines.size - MAX_CARD_INGREDIENTS).coerceAtLeast(0),
        )
    }

    /** Plain-text version sent alongside the image (and alone if the image can't be made). */
    fun message(meal: MealDetail, facts: List<String>, labels: ShareLabels = ShareLabels()): String = buildString {
        val card = card(meal, facts, labels)
        append(card.title)
        card.subtitle?.let { append(" ($it)") }
        append('\n')
        if (facts.isNotEmpty()) append(facts.joinToString(" · ")).append('\n')
        val all = ingredientLines(meal)
        if (all.isNotEmpty()) {
            append("\n").append(labels.ingredients).append('\n')
            all.forEach { append("• ").append(it).append('\n') }
        }
        meal.youtube?.takeIf { it.isNotBlank() }?.let { append("\n").append(labels.video).append(' ').append(it).append('\n') }
        meal.source?.takeIf { it.isNotBlank() }?.let { append(labels.source).append(' ').append(it).append('\n') }
        meal.credit?.recipeLine?.let {
            append(labels.recipeCredit.format(it))
            labels.translated?.let { note -> append(" · ").append(note) }
            append('\n')
        }
        meal.credit?.photoLine?.let { append(labels.photoCredit.format(it)).append('\n') }
        append("\n").append(labels.footer)
    }

    private fun formatMinutes(total: Int, labels: ShareLabels): String = when {
        total < 60 -> labels.minutes.format(total)
        total % 60 == 0 -> labels.hours.format(total / 60)
        else -> labels.hoursMinutes.format(total / 60, total % 60)
    }
}
