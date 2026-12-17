package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.data.local.entity.CookLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ComputeCookingStatsUseCaseTest {

    private val useCase = ComputeCookingStatsUseCase()
    private val today = LocalDate.parse("2026-12-17") // Thursday

    private fun log(day: String, meal: String = "m", area: String? = null, rating: Int? = null) =
        CookLog(mealId = meal, mealName = "Meal $meal", cookedOn = day, area = area, rating = rating)

    @Test
    fun `empty log gives zero stats`() {
        val stats = useCase(emptyList(), today)
        assertEquals(0, stats.totalCooked)
        assertEquals(0, stats.currentStreak)
        assertNull(stats.averageRating)
    }

    @Test
    fun `streak counts consecutive days ending today`() {
        val stats = useCase(
            listOf(log("2026-12-17"), log("2026-12-16"), log("2026-12-16"), log("2026-12-15"), log("2026-12-12")),
            today
        )
        assertEquals(3, stats.currentStreak)
        assertEquals(3, stats.longestStreak)
        assertTrue(stats.cookedToday)
    }

    @Test
    fun `streak survives until tonight if yesterday was logged`() {
        val stats = useCase(listOf(log("2026-12-16"), log("2026-12-15")), today)
        assertEquals(2, stats.currentStreak)
        assertFalse(stats.cookedToday)
    }

    @Test
    fun `streak is broken after a missed day but longest is kept`() {
        val stats = useCase(
            listOf(log("2026-12-15"), log("2026-12-01"), log("2026-12-02"), log("2026-12-03"), log("2026-12-04")),
            today
        )
        assertEquals(0, stats.currentStreak)
        assertEquals(4, stats.longestStreak)
    }

    @Test
    fun `streak crosses month boundaries`() {
        val stats = useCase(listOf(log("2026-03-01"), log("2026-02-28")), LocalDate.parse("2026-03-01"))
        assertEquals(2, stats.currentStreak)
    }

    @Test
    fun `future-dated entries do not count towards streaks`() {
        val stats = useCase(listOf(log("2026-12-18")), today)
        assertEquals(0, stats.currentStreak)
        assertEquals(0, stats.longestStreak)
    }

    @Test
    fun `this week counts from monday`() {
        val stats = useCase(listOf(log("2026-12-14"), log("2026-12-17"), log("2026-12-13")), today)
        assertEquals(2, stats.cookedThisWeek)
    }

    @Test
    fun `cuisines, favourite and rating`() {
        val stats = useCase(
            listOf(
                log("2026-12-10", meal = "curry", area = "Indian", rating = 5),
                log("2026-12-11", meal = "curry", area = "Indian", rating = 4),
                log("2026-12-12", meal = "tacos", area = "Mexican"),
                log("2026-12-13", meal = "mystery", area = "Unknown", rating = 3),
            ),
            today
        )
        assertEquals(listOf("Indian" to 2, "Mexican" to 1), stats.cuisines)
        assertEquals("Meal curry" to 2, stats.favourite)
        assertEquals(4.0, stats.averageRating!!, 0.001)
        assertEquals(3, stats.distinctRecipes)
    }

    @Test
    fun `no favourite until something is cooked twice`() {
        assertNull(useCase(listOf(log("2026-12-10", "a"), log("2026-12-11", "b")), today).favourite)
    }
}
