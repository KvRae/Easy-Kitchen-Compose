package com.kvrae.easykitchen.presentation.home

import com.kvrae.easykitchen.data.local.entity.PantryItem
import com.kvrae.easykitchen.data.local.entity.PlannedMeal
import com.kvrae.easykitchen.domain.model.MealSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class HomeDashboardTest {

    private val today = LocalDate.parse("2026-12-17")

    private fun planned(slot: MealSlot, name: String) =
        PlannedMeal(date = "2026-12-17", slot = slot.name, mealId = name, name = name)

    @Test
    fun `use soon lists items expiring within two days, soonest first`() {
        val pantry = listOf(
            PantryItem(key = "milk", name = "Milk", expiresOn = "2026-12-19"),
            PantryItem(key = "rice", name = "Rice", expiresOn = "2027-02-01"),
            PantryItem(key = "eggs", name = "Eggs"),
            PantryItem(key = "yogurt", name = "Yogurt", expiresOn = "2026-12-16"),
            PantryItem(key = "bad", name = "Bad date", expiresOn = "soon"),
        )
        assertEquals(listOf("Yogurt", "Milk"), HomeDashboard.useSoon(pantry, today))
    }

    @Test
    fun `next planned meal follows the time of day`() {
        val plan = listOf(planned(MealSlot.DINNER, "Curry"), planned(MealSlot.BREAKFAST, "Pancakes"))
        assertEquals("Pancakes", HomeDashboard.nextPlanned(plan, hour = 8)!!.name)
        assertEquals("Curry", HomeDashboard.nextPlanned(plan, hour = 13)!!.name)
        assertEquals("Curry", HomeDashboard.nextPlanned(plan, hour = 23)!!.name)
        // Only breakfast planned and it's evening: still show it rather than nothing.
        assertEquals("Pancakes", HomeDashboard.nextPlanned(listOf(planned(MealSlot.BREAKFAST, "Pancakes")), hour = 19)!!.name)
        assertNull(HomeDashboard.nextPlanned(emptyList(), hour = 12))
    }

    @Test
    fun `greeting changes through the day`() {
        assertEquals("Good morning", HomeGreeting.forHour(7))
        assertEquals("Good afternoon", HomeGreeting.forHour(14))
        assertEquals("Good evening", HomeGreeting.forHour(20))
        assertEquals("Late-night cravings", HomeGreeting.forHour(2))
    }
}
