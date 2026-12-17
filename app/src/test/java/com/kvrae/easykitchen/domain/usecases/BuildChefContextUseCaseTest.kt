package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.data.local.entity.PantryItem
import com.kvrae.easykitchen.domain.model.Avoid
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.model.DietType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BuildChefContextUseCaseTest {

    private val useCase = BuildChefContextUseCase()
    private val today = LocalDate.parse("2026-12-17")
    private fun item(name: String, expires: String? = null) = PantryItem(key = name.lowercase(), name = name, expiresOn = expires)

    @Test
    fun `nothing to say gives no context and the message is sent as is`() {
        val context = useCase(DietProfile(), emptyList(), today)
        assertNull(context)
        assertEquals("What's for dinner?", useCase.wrap(context, "What's for dinner?"))
    }

    @Test
    fun `diet and allergies are stated with a substitution rule`() {
        val context = useCase(DietProfile(DietType.VEGETARIAN, setOf(Avoid.DAIRY)), emptyList(), today)!!
        assertTrue(context.contains("Diet: vegetarian."))
        assertTrue(context.contains("Must avoid (allergies or beliefs): dairy."))
        assertTrue(context.contains("substitute"))
        assertFalse(context.contains("Ingredients at home"))
    }

    @Test
    fun `pantry is listed with expiring items called out`() {
        val context = useCase(
            DietProfile(),
            listOf(item("Spinach", "2026-12-19"), item("Rice", "2027-03-01"), item("Eggs"), item("Milk", "2026-12-16")),
            today
        )!!
        assertTrue(context.contains("Ingredients at home: Spinach, Rice, Eggs, Milk."))
        assertTrue(context.contains("Use soon (expiring): Spinach, Milk."))
    }

    @Test
    fun `long pantry is capped`() {
        val pantry = (1..45).map { item("Item$it") }
        val context = useCase(DietProfile(), pantry, today)!!
        assertTrue(context.contains("Item40 and 5 more."))
        assertFalse(context.contains("Item41"))
    }

    @Test
    fun `wrapped message keeps the question last`() {
        val wrapped = useCase.wrap("About me:\nDiet: vegan.", "Ideas for lunch?")
        assertTrue(wrapped.endsWith("My question: Ideas for lunch?"))
        assertTrue(wrapped.startsWith("About me:"))
    }
}
