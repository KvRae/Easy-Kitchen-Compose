package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.data.local.entity.CookLog
import com.kvrae.easykitchen.data.remote.dto.MealDetail
import com.kvrae.easykitchen.data.repository.CookLogRepository
import com.kvrae.easykitchen.domain.model.CookingStats
import com.kvrae.easykitchen.domain.model.RecipeCookHistory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

class ObserveCookLogUseCase(private val repository: CookLogRepository) {
    operator fun invoke() = repository.observeAll()
}

class LogCookedMealUseCase(private val repository: CookLogRepository) {
    suspend operator fun invoke(meal: MealDetail, cookedOn: LocalDate, rating: Int?, note: String?): Long {
        val id = requireNotNull(meal.id) { "Recipe has no id" }
        return repository.add(
            CookLog(
                mealId = id,
                mealName = meal.name.orEmpty(),
                image = meal.image,
                category = meal.category,
                area = meal.area,
                cookedOn = cookedOn.toString(),
                rating = rating?.takeIf { it in 1..5 },
                note = note?.trim()?.takeIf { it.isNotEmpty() },
                createdAt = System.currentTimeMillis(),
            )
        )
    }
}

class DeleteCookLogUseCase(private val repository: CookLogRepository) {
    suspend operator fun invoke(id: Long) = repository.delete(id)

    suspend fun undo(log: CookLog) {
        repository.add(log)
    }
}

class ObserveRecipeCookHistoryUseCase(private val repository: CookLogRepository) {
    operator fun invoke(mealId: String): Flow<RecipeCookHistory> = repository.observeForMeal(mealId).map { logs ->
        RecipeCookHistory(
            timesCooked = logs.size,
            lastCookedOn = logs.maxOfOrNull { it.cookedOn },
            averageRating = logs.mapNotNull { it.rating }.takeIf { it.isNotEmpty() }?.average(),
        )
    }
}

/** Streaks, counts and favourites from the log. Pure, so it is unit-tested directly. */
class ComputeCookingStatsUseCase {
    operator fun invoke(logs: List<CookLog>, today: LocalDate): CookingStats {
        if (logs.isEmpty()) return CookingStats()

        val days = logs.mapNotNull { runCatching { LocalDate.parse(it.cookedOn) }.getOrNull() }
            .filter { !it.isAfter(today) }
            .toSortedSet()

        // Longest run of consecutive days.
        var longest = 0
        var run = 0
        var previous: LocalDate? = null
        days.forEach { day ->
            run = if (previous?.plusDays(1) == day) run + 1 else 1
            longest = maxOf(longest, run)
            previous = day
        }

        // Current run ends today, or yesterday if nothing is logged yet today.
        val anchor = when {
            today in days -> today
            today.minusDays(1) in days -> today.minusDays(1)
            else -> null
        }
        var current = 0
        if (anchor != null) {
            var day: LocalDate = anchor
            while (day in days) {
                current++
                day = day.minusDays(1)
            }
        }

        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toString()
        val todayKey = today.toString()
        val perRecipe = logs.groupingBy { it.mealId }.eachCount()
        val favouriteId = perRecipe.filterValues { it > 1 }.maxByOrNull { it.value }?.key

        return CookingStats(
            totalCooked = logs.size,
            distinctRecipes = perRecipe.size,
            cookedThisWeek = logs.count { it.cookedOn in weekStart..todayKey },
            currentStreak = current,
            longestStreak = longest,
            cuisines = logs.mapNotNull { it.area?.takeIf { a -> a.isNotBlank() && !a.equals("Unknown", true) } }
                .groupingBy { it }.eachCount()
                .entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                .map { it.key to it.value },
            favourite = favouriteId?.let { id -> logs.first { it.mealId == id }.mealName to perRecipe.getValue(id) },
            averageRating = logs.mapNotNull { it.rating }.takeIf { it.isNotEmpty() }?.average(),
            cookedToday = today in days,
        )
    }
}
