package com.kvrae.easykitchen.domain.util

/** A duration mentioned in a recipe step, e.g. "simmer for 20-25 minutes". */
data class DetectedTimer(
    /** The text as written, e.g. "20-25 minutes". */
    val text: String,
    /** Seconds to count down; for ranges, the upper bound (it's easier to stop early than to guess more). */
    val seconds: Int,
)

object StepTimerDetector {

    private const val NUMBER = """(\d+(?:[.,]\d+)?|\d+\s+\d/\d|\d/\d|½|one|two|three|four|five|six|seven|eight|nine|ten|fifteen|twenty|thirty|forty|forty-five|sixty|a|an|half an?)"""
    private const val UNIT = """(hours?|hrs?|h|minutes?|mins?|m|seconds?|secs?|s)\b"""

    private val DURATION = Regex(
        """\b$NUMBER(?:\s*(?:-|–|to|or)\s*$NUMBER)?\s*$UNIT""",
        RegexOption.IGNORE_CASE
    )
    private val HALF_HOUR = Regex("""\bhalf\s+an?\s+hour\b""", RegexOption.IGNORE_CASE)

    private val WORDS = mapOf(
        "a" to 1.0, "an" to 1.0, "one" to 1.0, "two" to 2.0, "three" to 3.0, "four" to 4.0, "five" to 5.0,
        "six" to 6.0, "seven" to 7.0, "eight" to 8.0, "nine" to 9.0, "ten" to 10.0, "fifteen" to 15.0,
        "twenty" to 20.0, "thirty" to 30.0, "forty" to 40.0, "forty-five" to 45.0, "sixty" to 60.0,
        "½" to 0.5,
    )

    /** Longest timer we offer; anything longer (e.g. "marinate 24 hours") is still detected but capped. */
    private const val MAX_SECONDS = 24 * 60 * 60

    fun detect(step: String): List<DetectedTimer> {
        val found = mutableListOf<Pair<IntRange, DetectedTimer>>()

        HALF_HOUR.findAll(step).forEach { found += it.range to DetectedTimer(it.value, 30 * 60) }

        DURATION.findAll(step).forEach { match ->
            if (found.any { it.first.overlaps(match.range) }) return@forEach
            val (first, second, unit) = match.destructured
            // Bare "m", "s" or "h" only count right after a digit ("10m"), not "a m...".
            if (unit.length == 1 && !first.first().isDigit()) return@forEach
            val amount = parseNumber(second.ifBlank { first }) ?: return@forEach
            val unitSeconds = when (unit.lowercase().first()) {
                'h' -> 3600
                'm' -> 60
                else -> 1
            }
            val seconds = (amount * unitSeconds).toInt()
            if (seconds in 1..MAX_SECONDS) {
                found += match.range to DetectedTimer(match.value.trim(), seconds)
            }
        }
        return found.sortedBy { it.first.first }.map { it.second }.distinctBy { it.seconds }
    }

    private fun parseNumber(raw: String): Double? {
        val s = raw.trim().lowercase()
        WORDS[s]?.let { return it }
        if (s.startsWith("half")) return 0.5
        // "1 1/2" or "1/2"
        val parts = s.split(Regex("\\s+"))
        return parts.sumOf { part ->
            if ('/' in part) {
                val (n, d) = part.split('/').map { it.toDoubleOrNull() ?: return null }
                if (d == 0.0) return null else n / d
            } else {
                part.replace(',', '.').toDoubleOrNull() ?: return null
            }
        }
    }

    private fun IntRange.overlaps(other: IntRange) = first <= other.last && other.first <= last
}
