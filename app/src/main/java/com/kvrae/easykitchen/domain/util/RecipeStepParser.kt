package com.kvrae.easykitchen.domain.util

/**
 * Splits free-text recipe instructions into steps for cook mode.
 * Handles the shapes recipes come in: "STEP 1" header lines, "1." / "1)" numbering,
 * one paragraph per line, or one long paragraph (split into ~2-sentence steps).
 */
object RecipeStepParser {

    private val STEP_HEADER = Regex("""^\s*(step\s*\d+|\d+)\s*[:.)\-]?\s*$""", RegexOption.IGNORE_CASE)
    private val LEADING_NUMBER = Regex("""^\s*(step\s*\d+\s*[:.)\-]?|\d+\s*[.)]|\d+\s*-|[•\-*▢])\s*""", RegexOption.IGNORE_CASE)
    private val SENTENCE_END = Regex("""(?<=[.!?])\s+(?=[A-Z0-9])""")

    /** Single long paragraphs are cut into chunks of this many sentences. */
    private const val SENTENCES_PER_STEP = 2

    fun parse(instructions: String?): List<String> {
        if (instructions.isNullOrBlank()) return emptyList()
        val lines = instructions
            .replace("\r\n", "\n").replace('\r', '\n')
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() && !STEP_HEADER.matches(it) }
            .map { it.replace(LEADING_NUMBER, "").trim() }
            .filter { it.isNotEmpty() }

        val steps = if (lines.size == 1) splitLongParagraph(lines.single()) else lines
        return steps.map { it.replaceFirstChar { c -> c.uppercase() } }
    }

    private fun splitLongParagraph(text: String): List<String> {
        val sentences = text.split(SENTENCE_END).map { it.trim() }.filter { it.isNotEmpty() }
        if (sentences.size <= SENTENCES_PER_STEP) return listOf(text)
        return sentences.chunked(SENTENCES_PER_STEP).map { it.joinToString(" ") }
    }
}
