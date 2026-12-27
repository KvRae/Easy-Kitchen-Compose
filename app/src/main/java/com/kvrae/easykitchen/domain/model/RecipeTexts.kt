package com.kvrae.easykitchen.domain.model

import com.kvrae.easykitchen.data.remote.dto.MealDetail
import java.text.Normalizer
import java.util.Locale

/**
 * Shows recipe texts in the app's language. The recipe data itself stays in English, because
 * allergy checks, pantry matching, timers and pictures all read it: translate a text only when
 * showing it, never before storing or comparing it. Anything without a translation stays English.
 */
class RecipeTexts(
    /** ISO language of these texts. */
    val language: String,
    private val meals: Map<String, String> = emptyMap(),
    private val ingredients: Map<String, String> = emptyMap(),
    private val measures: Map<String, String> = emptyMap(),
    private val areas: Map<String, String> = emptyMap(),
    private val categories: Map<String, String> = emptyMap(),
    private val steps: Map<String, List<String>> = emptyMap(),
) {
    val isEnglish: Boolean get() = language == "en"

    fun meal(name: String?): String = lookUp(meals, name)

    fun ingredient(name: String?): String = lookUp(ingredients, name)

    fun area(name: String?): String = lookUp(areas, name)

    fun category(name: String?): String = lookUp(categories, name)

    /** Measures are stored once for all amounts: "2 cups" is looked up as "# cups". */
    fun measure(measure: String?): String {
        val text = tidy(measure)
        val numbers = NUMBER.findAll(text).map { it.value.trim() }.toList()
        val translated = measures[key(NUMBER.replace(text, "#"))] ?: return text
        if (translated.count { it == '#' } != numbers.size) return text
        val next = numbers.iterator()
        return buildString { translated.forEach { if (it == '#') append(next.next()) else append(it) } }
    }

    /** [english] in this language, or as it is when the translation doesn't have the same steps. */
    fun steps(mealId: String?, english: List<String>): List<String> =
        steps[mealId]?.takeIf { it.size == english.size } ?: english

    fun hasSteps(mealId: String?): Boolean = mealId in steps

    /** The recipe as people should read it, for sharing. */
    fun meal(meal: MealDetail): MealDetail = meal.copy(
        name = meal.name?.let(::meal),
        area = meal.area?.let(::area),
        category = meal.category?.let(::category),
        ingredients = meal.ingredients.map(::ingredient),
        measures = meal.measures.map(::measure),
    )

    fun matchesMeal(query: String, name: String?, area: String?, category: String?): Boolean =
        matches(query, name, area, category, meal(name), area(area), category(category))

    fun matchesIngredient(query: String, name: String?): Boolean = matches(query, name, ingredient(name))

    private fun lookUp(texts: Map<String, String>, english: String?): String =
        texts[key(tidy(english))] ?: english.orEmpty()

    companion object {
        val English = RecipeTexts("en")

        /** Languages the server has recipe texts for. */
        val TRANSLATED = setOf("fr", "ar")

        // Also "1 1/2", "1½" and "½" as one number
        private const val NUM = """(?:\d+(?:[.,]\d+)?(?:\s*[/⁄]\s*\d+)?|[¼½¾⅓⅔⅛⅜⅝⅞⅙⅚⅕])"""
        private val NUMBER = Regex("""$NUM(?:\s*$NUM)*""")
        private val SPACES = Regex("""[\s\u00A0]+""")
        private val ACCENTS = Regex("""\p{Mn}+""")

        private fun tidy(text: String?) = text.orEmpty().replace(SPACES, " ").trim()

        private fun key(text: String) = text.lowercase(Locale.ROOT)

        /** True when any text contains [query], whatever the case, accents or Arabic letter forms. */
        fun matches(query: String, vararg texts: String?): Boolean {
            val wanted = searchable(query)
            return texts.any { it != null && searchable(it).contains(wanted) }
        }

        private fun searchable(text: String): String =
            Normalizer.normalize(tidy(text), Normalizer.Form.NFD)
                .replace(ACCENTS, "") // also turns أ إ آ into ا
                .replace("œ", "oe").replace("Œ", "oe")
                .replace('ة', 'ه').replace('ى', 'ي')
                .lowercase(Locale.ROOT)
    }
}
