package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.data.local.entity.PantryItem
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.model.DietType
import java.time.LocalDate

/**
 * Short preamble that tells the AI chef about the user's diet and what's in their pantry,
 * so answers respect allergies and favour ingredients already at home.
 * Kept compact (capped pantry list) because it's sent with every message.
 */
class BuildChefContextUseCase {

    operator fun invoke(profile: DietProfile, pantry: List<PantryItem>, today: LocalDate): String? {
        val lines = mutableListOf<String>()
        if (profile.diet != DietType.NONE) {
            lines += "Diet: ${profile.diet.label.lowercase()}."
        }
        if (profile.avoid.isNotEmpty()) {
            lines += "Must avoid (allergies or beliefs): ${profile.avoid.joinToString(", ") { it.label.lowercase() }}. " +
                "Never include these; if a dish normally has them, suggest a substitute."
        }
        if (pantry.isNotEmpty()) {
            val names = pantry.map { it.name }
            val shown = names.take(MAX_PANTRY_ITEMS)
            val more = names.size - shown.size
            lines += "Ingredients at home: ${shown.joinToString(", ")}" + (if (more > 0) " and $more more." else ".") +
                " Prefer these when suggesting dishes."
            val soon = pantry.filter { item ->
                item.expiresOn?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                    ?.let { !it.isAfter(today.plusDays(USE_SOON_DAYS)) } == true
            }.map { it.name }
            if (soon.isNotEmpty()) lines += "Use soon (expiring): ${soon.joinToString(", ")}."
        }
        if (lines.isEmpty()) return null
        return "About me (use this, don't repeat it back unless relevant):\n" + lines.joinToString("\n")
    }

    /** The message actually sent: context first, then the user's own words. */
    fun wrap(context: String?, message: String): String =
        if (context == null) message else "$context\n\nMy question: $message"

    companion object {
        const val MAX_PANTRY_ITEMS = 40
        const val USE_SOON_DAYS = 3L
    }
}
