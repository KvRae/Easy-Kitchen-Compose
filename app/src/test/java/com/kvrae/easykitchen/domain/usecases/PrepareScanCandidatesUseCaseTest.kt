package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.domain.model.DetectedFood
import com.kvrae.easykitchen.domain.model.ScanConfidence.HIGH
import com.kvrae.easykitchen.domain.model.ScanConfidence.LOW
import com.kvrae.easykitchen.domain.model.ScanConfidence.MEDIUM
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrepareScanCandidatesUseCaseTest {

    private val useCase = PrepareScanCandidatesUseCase()
    private val catalogue = listOf("Eggs", "Milk", "Coconut Milk", "Cheddar Cheese", "Red Pepper", "Chicken Breast")

    @Test
    fun `names map onto the catalogue without becoming more specific`() {
        assertEquals("Eggs", useCase.canonicalName("large brown eggs", catalogue))
        assertEquals("Milk", useCase.canonicalName("MILK", catalogue))
        assertEquals("Milk", useCase.canonicalName("Semi Skimmed Milk", catalogue))
        assertEquals("Cheddar Cheese", useCase.canonicalName("Mature Cheddar Cheese", catalogue))
        assertEquals("Kimchi", useCase.canonicalName("kimchi", catalogue))
    }

    @Test
    fun `duplicates collapse to the most confident sighting`() {
        val result = useCase(
            listOf(DetectedFood("Egg", LOW), DetectedFood("Free range eggs", HIGH)),
            catalogue, emptyList()
        )
        assertEquals(1, result.size)
        assertEquals(HIGH, result.single().confidence)
        assertTrue(result.single().selected)
    }

    @Test
    fun `pantry items and unsure guesses are not preselected`() {
        val result = useCase(
            listOf(DetectedFood("Milk", HIGH), DetectedFood("Red pepper", LOW), DetectedFood("Chicken breast", MEDIUM)),
            catalogue, pantryNames = listOf("Milk")
        )
        val byName = result.associateBy { it.name }
        assertTrue(byName.getValue("Milk").alreadyInPantry)
        assertFalse(byName.getValue("Milk").selected)
        assertFalse(byName.getValue("Red Pepper").selected)
        assertTrue(byName.getValue("Chicken Breast").selected)
        // To-add first, pantry items last.
        assertEquals("Milk", result.last().name)
    }

    @Test
    fun `blank names are dropped`() {
        assertTrue(useCase(listOf(DetectedFood("  ", HIGH)), catalogue, emptyList()).isEmpty())
    }
}
