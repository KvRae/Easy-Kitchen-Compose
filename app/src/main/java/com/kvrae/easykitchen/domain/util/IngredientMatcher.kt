package com.kvrae.easykitchen.domain.util

/**
 * Name matching between what the user has and what a recipe asks for.
 * "chicken" matches "Chicken Breast" and "eggs" matches "Egg", but "egg" does not match "Eggplant".
 */
object IngredientMatcher {

    /** Things almost every kitchen has; never reported as missing. */
    private val STAPLES = setOf("salt", "pepper", "black pepper", "ice", "sea salt", "salt and pepper")

    /** Words that leave water plain water: "Warm Water", "ice-cold water", but not "Rose Water". */
    private val PLAIN_WATER = setOf(
        "water", "warm", "lukewarm", "hot", "boiling", "just", "boiled", "cold", "cool", "ice", "iced",
        "tap", "pure", "filtered", "chlorine", "free", "metric", "us", "cup", "gallon", "of", "as", "needed",
    )

    private val WHITESPACE = Regex("\\s+")

    fun normalize(name: String): String = name.trim().lowercase().replace(WHITESPACE, " ")

    fun isStaple(name: String): Boolean = normalize(name) in STAPLES || isPlainWater(name)

    fun isPlainWater(name: String): Boolean {
        val words = words(name)
        return "water" in words && PLAIN_WATER.containsAll(words)
    }

    fun matches(have: String, need: String): Boolean {
        val a = words(have)
        val b = words(need)
        if (a.isEmpty() || b.isEmpty()) return false
        return a.containsRun(b) || b.containsRun(a)
    }

    /** True if [phrase] appears in [ingredient] as whole words ("soy" in "Soy Sauce", not in "Soybean"). */
    fun containsPhrase(ingredient: String, phrase: String): Boolean =
        containsWords(words(ingredient), words(phrase))

    /** Same as [containsPhrase] for callers that tokenized both sides once with [words]. */
    fun containsWords(ingredientWords: List<String>, phraseWords: List<String>): Boolean =
        phraseWords.isNotEmpty() && ingredientWords.containsRun(phraseWords)

    fun hasIngredient(pantry: Collection<String>, need: String): Boolean =
        pantry.any { matches(it, need) }

    /** Normalized, singularized words of [name]; the unit all matching works on. */
    fun words(name: String): List<String> =
        normalize(name).split(' ', '-').filter { it.isNotBlank() }.map { singular(it) }

    private fun singular(word: String): String = when {
        word.length > 4 && word.endsWith("oes") -> word.dropLast(2) // tomatoes -> tomato
        word.length > 3 && word.endsWith("s") && !word.endsWith("ss") -> word.dropLast(1)
        else -> word
    }

    /** True if [other] appears in this list as a contiguous run of words. */
    private fun List<String>.containsRun(other: List<String>): Boolean {
        if (other.size > size) return false
        return (0..size - other.size).any { start -> other.indices.all { this[start + it] == other[it] } }
    }
}
