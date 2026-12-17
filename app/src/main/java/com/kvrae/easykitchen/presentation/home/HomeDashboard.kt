package com.kvrae.easykitchen.presentation.home

import com.kvrae.easykitchen.data.local.entity.PantryItem
import com.kvrae.easykitchen.data.local.entity.PlannedMeal
import com.kvrae.easykitchen.domain.model.CookingStats
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.model.MealMatch
import com.kvrae.easykitchen.domain.model.MealSlot
import java.time.LocalDate

/** Everything Home shows besides the recipe rows: today's plan, streak, pantry and diet. */
data class HomeDashboard(
    val todayPlan: List<PlannedMeal> = emptyList(),
    val stats: CookingStats = CookingStats(),
    val pantryCount: Int = 0,
    val useSoon: List<String> = emptyList(),
    val pantryPicks: List<MealMatch> = emptyList(),
    val dietProfile: DietProfile = DietProfile(),
) {
    companion object {
        const val USE_SOON_DAYS = 2L
        const val MAX_PANTRY_PICKS = 10

        fun useSoon(pantry: List<PantryItem>, today: LocalDate): List<String> =
            pantry.mapNotNull { item ->
                val date = item.expiresOn?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return@mapNotNull null
                if (date.isAfter(today.plusDays(USE_SOON_DAYS))) null else item.name to date
            }.sortedBy { it.second }.map { it.first }

        /** The planned meal that matters now: the first slot not yet past, else the last of the day. */
        fun nextPlanned(plan: List<PlannedMeal>, hour: Int): PlannedMeal? {
            if (plan.isEmpty()) return null
            val current = slotForHour(hour)
            val ordered = plan.sortedBy { MealSlot.fromName(it.slot).ordinal }
            return ordered.firstOrNull { MealSlot.fromName(it.slot).ordinal >= current.ordinal } ?: ordered.last()
        }

        fun slotForHour(hour: Int): MealSlot = when (hour) {
            in 0..10 -> MealSlot.BREAKFAST
            in 11..15 -> MealSlot.LUNCH
            else -> MealSlot.DINNER
        }
    }
}

object HomeGreeting {
    fun forHour(hour: Int): String = when (hour) {
        in 5..11 -> "Good morning"
        in 12..17 -> "Good afternoon"
        in 18..22 -> "Good evening"
        else -> "Late-night cravings"
    }
}
