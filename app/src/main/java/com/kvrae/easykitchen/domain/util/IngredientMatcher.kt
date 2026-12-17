package com.kvrae.easykitchen.domain.util

/**
 * Name matching between what the user has and what a recipe asks for.
 * "chicken" matches "Chicken Breast" and "eggs" matches "Egg", but "egg" does not match "Eggplant".
 */
object IngredientMatcher {

    /** Things almost every kitchen has; never reported as missing. */
    private val STAPLES = setOf("salt", "water", "pepper", "black pepper", "ice", "sea salt", "salt and pepper")

    fun normalize(name: String): String = name.trim().lowercase().replace(Regex("\\s+"), " ")

    fun isStaple(name: String): Boolean = normalize(name) in STAPLES

    fun matches(have: String, need: String): Boolean {
        val a = words(have)
        val b = words(need)
        if (a.isEmpty() || b.isEmpty()) return false
        return a.containsRun(b) || b.containsRun(a)
    }

    /** True if [phrase] appears in [ingredient] as whole words ("soy" in "Soy Sauce", not in "Soybean"). */
    fun containsPhrase(ingredient: String, phrase: String): Boolean {
        val words = words(ingredient)
        val target = words(phrase)
        return target.isNotEmpty() && words.containsRun(target)
    }

    fun hasIngredient(pantry: Collection<String>, need: String): Boolean =
        pantry.any { matches(it, need) }

    private fun words(name: String): List<String> =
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
