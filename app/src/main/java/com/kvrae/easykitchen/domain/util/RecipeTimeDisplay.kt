package com.kvrae.easykitchen.domain.util

/**
 * Picks the most useful time to show for a recipe. Long totals usually hide marinating or
 * resting time, so when the hands-on part is known and much shorter, that's shown instead
 * with the full time as a note. Returns plain values; the screen words them in the app language.
 */
object RecipeTimeDisplay {

    enum class Kind { TOTAL, HANDS_ON }

    sealed interface Note {
        /** The full time, which includes marinating or resting. */
        data class IncludesResting(val totalMinutes: Int) : Note
        data object MostlyWaiting : Note
    }

    data class Display(val minutes: Int, val kind: Kind, val note: Note?)

    private const val LONG_TOTAL_MIN = 180
    private const val WAITING_TOTAL_MIN = 360

    fun of(totalMinutes: Int?, prepMinutes: Int?, cookMinutes: Int?): Display? {
        val total = totalMinutes?.takeIf { it > 0 }
        val active = if (prepMinutes == null && cookMinutes == null) null
        else ((prepMinutes ?: 0) + (cookMinutes ?: 0)).takeIf { it > 0 }

        if (total == null) return active?.let { Display(it, Kind.TOTAL, null) }
        if (total >= LONG_TOTAL_MIN && active != null && active < total) {
            return Display(active, Kind.HANDS_ON, Note.IncludesResting(total))
        }
        if (total >= WAITING_TOTAL_MIN) return Display(total, Kind.TOTAL, Note.MostlyWaiting)
        return Display(total, Kind.TOTAL, null)
    }
}
