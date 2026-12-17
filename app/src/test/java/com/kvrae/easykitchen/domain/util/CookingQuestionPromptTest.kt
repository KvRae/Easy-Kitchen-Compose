package com.kvrae.easykitchen.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CookingQuestionPromptTest {

    private val steps = listOf("Chop the onion.", "Fry it until soft.", "Add the rice.")

    private fun build(
        stepIndex: Int = 1,
        question: String = "Can I use butter?",
        aboutMe: String? = null,
        previous: CookingQuestionPrompt.Exchange? = null,
        ingredients: List<String> = listOf("Onion", "Oil", "", "Rice"),
        measures: List<String> = listOf("1", "2 tbsp", "", ""),
    ) = CookingQuestionPrompt.build("Pilaf", ingredients, measures, steps, stepIndex, question, aboutMe, previous)

    @Test
    fun `names the recipe and where the cook is`() {
        val p = build()
        assertTrue(p.startsWith("I'm cooking \"Pilaf\" right now and I'm at step 2 of 3."))
        assertTrue(p.contains("Previous step: Chop the onion."))
        assertTrue(p.contains("Current step: Fry it until soft."))
        assertTrue(p.contains("Next step: Add the rice."))
    }

    @Test
    fun `first and last steps have no missing neighbour lines`() {
        assertFalse(build(stepIndex = 0).contains("Previous step"))
        assertFalse(build(stepIndex = 2).contains("Next step"))
    }

    @Test
    fun `ingredients keep their measures and skip blanks`() {
        assertTrue(build().contains("Ingredients: 1 Onion, 2 tbsp Oil, Rice."))
    }

    @Test
    fun `long ingredient lists are capped`() {
        val many = (1..40).map { "Item $it" }
        val p = build(ingredients = many, measures = emptyList())
        assertTrue(p.contains("Item 30 and 10 more."))
        assertFalse(p.contains("Item 31,"))
    }

    @Test
    fun `the question comes last, after diet notes and the previous answer`() {
        val p = build(
            aboutMe = "About me: no nuts.",
            previous = CookingQuestionPrompt.Exchange("Too salty?", "Add a potato."),
            question = "  What now?  "
        )
        assertTrue(p.contains("About me: no nuts."))
        assertTrue(p.contains("I asked before: Too salty?\nYou answered: Add a potato."))
        assertTrue(p.endsWith("My question: What now?"))
        assertTrue(p.indexOf("About me") < p.indexOf("I asked before") && p.indexOf("I asked before") < p.indexOf("My question"))
    }

    @Test
    fun `works without steps`() {
        val p = CookingQuestionPrompt.build("Soup", emptyList(), emptyList(), emptyList(), 0, "Salt?")
        assertEquals("I'm cooking \"Soup\" right now.", p.lineSequence().first())
        assertFalse(p.contains("Current step"))
    }
}
