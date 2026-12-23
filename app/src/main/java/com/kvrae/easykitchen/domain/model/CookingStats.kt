package com.kvrae.easykitchen.domain.model

data class CookingStats(
    val totalCooked: Int = 0,
    val distinctRecipes: Int = 0,
    val cookedThisWeek: Int = 0,
    /** Consecutive days with at least one meal cooked, ending today (or yesterday, so it isn't lost before dinner). */
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    /** Cuisines (areas) cooked, most frequent first. */
    val cuisines: List<Pair<String, Int>> = emptyList(),
    /** Most cooked recipe and how many times, if any was cooked more than once. */
    val favourite: Pair<String, Int>? = null,
    val averageRating: Double? = null,
    /** Whether something was logged today (streak is "safe" for the day). */
    val cookedToday: Boolean = false,
)

/** Summary for one recipe, shown on its details page. */
data class RecipeCookHistory(
    val timesCooked: Int,
    val lastCookedOn: String?,
    val averageRating: Double?,
)
