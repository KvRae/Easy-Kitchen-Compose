package com.kvrae.easykitchen.domain.util

/**
 * The message sent to the AI chef when someone asks a question in cook mode. It carries the
 * recipe and where they are in it, so "can I use butter instead?" needs no explaining, and asks
 * for a short answer because they are standing at the stove.
 */
object CookingQuestionPrompt {

    const val MAX_INGREDIENTS = 30
    const val MAX_PREVIOUS_ANSWER = 600

    data class Exchange(val question: String, val answer: String)

    fun build(
        mealName: String,
        ingredients: List<String>,
        measures: List<String>,
        steps: List<String>,
        stepIndex: Int,
        question: String,
        aboutMe: String? = null,
        previous: Exchange? = null,
    ): String = buildString {
        val name = mealName.ifBlank { "a recipe" }
        if (steps.isNotEmpty() && stepIndex in steps.indices) {
            appendLine("I'm cooking \"$name\" right now and I'm at step ${stepIndex + 1} of ${steps.size}.")
        } else {
            appendLine("I'm cooking \"$name\" right now.")
        }
        appendLine("Answer briefly and practically (a few sentences, no long intro): my hands are busy.")

        val listed = ingredients.mapIndexedNotNull { i, ingredient ->
            ingredient.trim().takeIf { it.isNotEmpty() }?.let { item ->
                val measure = measures.getOrNull(i)?.trim().orEmpty()
                if (measure.isEmpty()) item else "$measure $item"
            }
        }
        if (listed.isNotEmpty()) {
            val shown = listed.take(MAX_INGREDIENTS)
            val more = listed.size - shown.size
            appendLine("Ingredients: ${shown.joinToString(", ")}" + if (more > 0) " and $more more." else ".")
        }

        if (stepIndex in steps.indices) {
            steps.getOrNull(stepIndex - 1)?.let { appendLine("Previous step: ${it.trim()}") }
            appendLine("Current step: ${steps[stepIndex].trim()}")
            steps.getOrNull(stepIndex + 1)?.let { appendLine("Next step: ${it.trim()}") }
        }

        aboutMe?.takeIf { it.isNotBlank() }?.let {
            appendLine()
            appendLine(it.trim())
        }

        previous?.let {
            appendLine()
            appendLine("I asked before: ${it.question.trim()}")
            appendLine("You answered: ${it.answer.trim().take(MAX_PREVIOUS_ANSWER)}")
        }

        appendLine()
        append("My question: ${question.trim()}")
    }
}
