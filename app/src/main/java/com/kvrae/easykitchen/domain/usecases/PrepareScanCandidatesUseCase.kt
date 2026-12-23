package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.domain.model.DetectedFood
import com.kvrae.easykitchen.domain.model.ScanCandidate
import com.kvrae.easykitchen.domain.model.ScanConfidence
import com.kvrae.easykitchen.domain.util.IngredientMatcher

/**
 * Turns raw model output into a clean review list: maps names onto the app's ingredient
 * catalogue, removes duplicates, and flags what's already in the pantry. Pure, on-device.
 */
class PrepareScanCandidatesUseCase {

    operator fun invoke(
        detected: List<DetectedFood>,
        knownIngredients: List<String>,
        pantryNames: List<String>,
    ): List<ScanCandidate> {
        val known = knownIngredients.filter { it.isNotBlank() }
        val byKey = linkedMapOf<String, ScanCandidate>()

        detected.forEach { food ->
            val raw = food.name.trim()
            if (raw.isEmpty()) return@forEach
            val name = canonicalName(raw, known)
            val key = IngredientMatcher.normalize(name)
            val inPantry = IngredientMatcher.hasIngredient(pantryNames, name)
            val candidate = ScanCandidate(
                name = name,
                detectedAs = raw,
                confidence = food.confidence,
                alreadyInPantry = inPantry,
                selected = !inPantry && food.confidence != ScanConfidence.LOW,
            )
            // Keep the most confident sighting of each ingredient.
            val existing = byKey[key]
            if (existing == null || candidate.confidence < existing.confidence) byKey[key] = candidate
        }
        return byKey.values.sortedWith(compareBy({ it.alreadyInPantry }, { it.confidence }, { it.name.lowercase() }))
    }

    /**
     * Exact catalogue match first, else the longest catalogue name contained in the detected one
     * ("Large Brown Eggs" -> "Eggs"). Never maps to a more specific item ("Milk" stays "Milk",
     * not "Coconut Milk").
     */
    internal fun canonicalName(detected: String, known: List<String>): String {
        val key = IngredientMatcher.normalize(detected)
        known.firstOrNull { IngredientMatcher.normalize(it) == key }?.let { return it }
        return known
            .filter { IngredientMatcher.containsPhrase(detected, it) }
            .maxByOrNull { IngredientMatcher.normalize(it).split(' ').size }
            ?: detected.split(' ').joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }
    }
}
