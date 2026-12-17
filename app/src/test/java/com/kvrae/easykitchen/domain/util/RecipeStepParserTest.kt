package com.kvrae.easykitchen.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeStepParserTest {

    @Test
    fun `blank instructions give no steps`() {
        assertTrue(RecipeStepParser.parse(null).isEmpty())
        assertTrue(RecipeStepParser.parse("  \r\n ").isEmpty())
    }

    @Test
    fun `STEP header lines are dropped`() {
        val steps = RecipeStepParser.parse("STEP 1\r\nHeat the oil.\r\n\r\nSTEP 2\r\nAdd the onions.")
        assertEquals(listOf("Heat the oil.", "Add the onions."), steps)
    }

    @Test
    fun `leading numbering is stripped`() {
        val steps = RecipeStepParser.parse("1. Preheat oven.\n2) Mix flour.\nStep 3: Bake.\n- serve warm.")
        assertEquals(listOf("Preheat oven.", "Mix flour.", "Bake.", "Serve warm."), steps)
    }

    @Test
    fun `one long paragraph is split every two sentences`() {
        val steps = RecipeStepParser.parse(
            "Heat the oil. Add the onions and fry for 5 minutes. Add garlic. Stir in tomatoes. Simmer."
        )
        assertEquals(
            listOf("Heat the oil. Add the onions and fry for 5 minutes.", "Add garlic. Stir in tomatoes.", "Simmer."),
            steps
        )
    }

    @Test
    fun `short single paragraph stays one step`() {
        assertEquals(listOf("Mix everything. Serve."), RecipeStepParser.parse("Mix everything. Serve."))
    }

    @Test
    fun `decimal numbers do not split sentences`() {
        val steps = RecipeStepParser.parse("Add 1.5 cups of stock. Stir well. Season to taste.")
        assertEquals("Add 1.5 cups of stock. Stir well.", steps.first())
    }
}
