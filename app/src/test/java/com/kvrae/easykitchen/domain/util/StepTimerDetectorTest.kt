package com.kvrae.easykitchen.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StepTimerDetectorTest {

    private fun seconds(step: String) = StepTimerDetector.detect(step).map { it.seconds }

    @Test
    fun `simple durations`() {
        assertEquals(listOf(20 * 60), seconds("Simmer for 20 minutes."))
        assertEquals(listOf(5 * 60), seconds("Fry 5 mins until golden"))
        assertEquals(listOf(2 * 3600), seconds("Roast for 2 hours"))
        assertEquals(listOf(30), seconds("Blend for 30 seconds"))
        assertEquals(listOf(10 * 60), seconds("Rest 10m"))
    }

    @Test
    fun `ranges use the upper bound`() {
        assertEquals(listOf(25 * 60), seconds("Bake for 20-25 minutes"))
        assertEquals(listOf(4 * 60), seconds("cook 3 to 4 minutes per side"))
        assertEquals("20-25 minutes", StepTimerDetector.detect("Bake for 20-25 minutes").single().text)
    }

    @Test
    fun `words and fractions`() {
        assertEquals(listOf(3600), seconds("Leave for an hour"))
        assertEquals(listOf(1800), seconds("Chill for half an hour"))
        assertEquals(listOf(90 * 60), seconds("Braise for 1 1/2 hours"))
        assertEquals(listOf(10 * 60), seconds("Cook for ten minutes"))
        assertEquals(listOf(60), seconds("Stir for a minute"))
    }

    @Test
    fun `several timers in one step`() {
        assertEquals(listOf(5 * 60, 15 * 60), seconds("Fry for 5 minutes, then simmer for 15 minutes."))
    }

    @Test
    fun `non durations are ignored`() {
        assertTrue(seconds("Add 2 minced garlic cloves").isEmpty())
        assertTrue(seconds("Use 2 medium onions").isEmpty())
        assertTrue(seconds("Preheat oven to 180C").isEmpty())
        assertTrue(seconds("Serve in a mug").isEmpty())
    }

    @Test
    fun `very long durations are capped out`() {
        assertTrue(seconds("Ferment for 72 hours").isEmpty())
        assertEquals(listOf(24 * 3600), seconds("Marinate for 24 hours"))
    }
}
