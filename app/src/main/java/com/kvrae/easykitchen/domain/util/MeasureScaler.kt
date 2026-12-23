package com.kvrae.easykitchen.domain.util

import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Reads the leading quantity of a recipe measure ("1 1/2 tsp", "½ cup", "400g", "2-3 cloves"),
 * scales it, and writes it back with kitchen-friendly fractions ("1½ tsp").
 * Measures without a leading number ("pinch", "to taste") are returned unchanged.
 */
object MeasureScaler {

    private val UNICODE_FRACTIONS = mapOf(
        '½' to 0.5, '⅓' to 1.0 / 3, '⅔' to 2.0 / 3, '¼' to 0.25, '¾' to 0.75,
        '⅛' to 0.125, '⅜' to 0.375, '⅝' to 0.625, '⅞' to 0.875,
    )

    /** Fractions we print, in order of preference when two are equally close. */
    private val PRINTABLE = listOf(
        0.0 to "", 0.25 to "¼", 1.0 / 3 to "⅓", 0.5 to "½", 2.0 / 3 to "⅔", 0.75 to "¾", 0.125 to "⅛",
    )

    // number = mixed ("1 1/2"), fraction ("1/2"), decimal ("1.5" / "1,5"), integer, optional unicode fraction ("1½", "½")
    private const val NUM = """(?:\d+\s+\d+/\d+|\d+/\d+|\d+(?:[.,]\d+)?\s*[½⅓⅔¼¾⅛⅜⅝⅞]?|[½⅓⅔¼¾⅛⅜⅝⅞])"""
    private val LEADING = Regex("""^\s*($NUM)(?:\s*(?:-|–|to)\s*($NUM))?""")

    fun parse(token: String): Double? {
        val t = token.trim()
        if (t.isEmpty()) return null
        val mixed = Regex("""^(\d+)\s+(\d+)/(\d+)$""").find(t)
        if (mixed != null) {
            val (w, n, d) = mixed.destructured
            return if (d.toInt() == 0) null else w.toInt() + n.toDouble() / d.toInt()
        }
        val frac = Regex("""^(\d+)/(\d+)$""").find(t)
        if (frac != null) {
            val (n, d) = frac.destructured
            return if (d.toInt() == 0) null else n.toDouble() / d.toInt()
        }
        val last = t.last()
        UNICODE_FRACTIONS[last]?.let { f ->
            val whole = t.dropLast(1).trim()
            return if (whole.isEmpty()) f else whole.replace(',', '.').toDoubleOrNull()?.plus(f)
        }
        return t.replace(',', '.').toDoubleOrNull()
    }

    fun format(value: Double): String {
        if (value <= 0) return "0"
        // Large amounts (grams, ml) read better as whole numbers.
        if (value >= 20) return value.roundToInt().toString()
        val whole = floor(value)
        val rest = value - whole
        val (fracValue, glyph) = PRINTABLE.minBy { abs(it.first - rest) }
        // Close enough to a kitchen fraction (or to the next whole number)?
        if (abs(1 - rest) < 0.06) return (whole.toInt() + 1).toString()
        if (abs(fracValue - rest) < 0.02) {
            return when {
                whole == 0.0 && glyph.isEmpty() -> "0"
                whole == 0.0 -> glyph
                else -> "${whole.toInt()}$glyph"
            }
        }
        return String.format(Locale.US, "%.1f", value).trimEnd('0').trimEnd('.')
    }

    /** Scales [measure] by [factor]; with factor 1 it only tidies the number ("1 1/2" → "1½"). */
    fun scale(measure: String, factor: Double): String {
        val m = LEADING.find(measure) ?: return measure.trim()
        val a = parse(m.groupValues[1]) ?: return measure.trim()
        val b = m.groupValues[2].takeIf { it.isNotEmpty() }?.let(::parse)
        val qty = if (b != null) "${format(a * factor)}–${format(b * factor)}" else format(a * factor)
        val rest = measure.substring(m.range.last + 1)
        // Keep "400g" glued, but "2 tbs" spaced.
        val glue = rest.isNotEmpty() && rest.first().isLetter() && measure[m.range.last].isDigit() &&
            !measure.substring(m.range).contains(' ') && rest.takeWhile { it.isLetter() }.length <= 2
        val tail = rest.trim()
        return when {
            tail.isEmpty() -> qty
            glue || tail.first() in ",;.)،" -> qty + tail
            else -> "$qty $tail"
        }
    }
}
