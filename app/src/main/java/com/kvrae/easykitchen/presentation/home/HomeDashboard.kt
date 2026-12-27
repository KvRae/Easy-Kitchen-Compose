package com.kvrae.easykitchen.presentation.home

import androidx.annotation.StringRes
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.local.entity.PantryItem
import com.kvrae.easykitchen.data.local.entity.PlannedMeal
import com.kvrae.easykitchen.domain.model.CookingStats
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.model.MealMatch
import com.kvrae.easykitchen.domain.model.MealSlot
import java.time.LocalDate
import com.kvrae.easykitchen.data.local.entity.CookLog
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.data.remote.dto.asMealDetail
import com.kvrae.easykitchen.domain.model.PantryMatchResult
import com.kvrae.easykitchen.domain.util.IngredientMatcher

/** A pantry-based suggestion, with the expiring items it would use up. */
data class PantryPick(val match: MealMatch, val usesSoon: List<String>)

/** Everything Home shows besides the recipe rows: today's plan, streak, pantry and diet. */
data class HomeDashboard(
    val todayPlan: List<PlannedMeal> = emptyList(),
    val stats: CookingStats = CookingStats(),
    val pantryCount: Int = 0,
    val useSoon: List<String> = emptyList(),
    val pantryPicks: List<PantryPick> = emptyList(),
    /** Recipes the user cooked and liked (rated 4+ or cooked more than once). */
    val cookAgain: List<MealResponse> = emptyList(),
    val dietProfile: DietProfile = DietProfile(),
) {
    companion object {
        const val USE_SOON_DAYS = 2L
        const val MAX_PANTRY_PICKS = 10
        const val MAX_COOK_AGAIN = 10
        const val MAX_COMMUNITY = 10

        /**
         * Recipes to cook from the pantry. Ones that use up expiring items come first, even if
         * they need a bit more shopping; then the fewest missing ingredients.
         */
        fun pantryPicks(result: PantryMatchResult, useSoon: List<String>): List<PantryPick> {
            fun usesSoon(match: MealMatch): List<String> {
                if (useSoon.isEmpty()) return emptyList()
                val ingredients = match.meal.asMealDetail().ingredients
                return useSoon.filter { item -> ingredients.any { IngredientMatcher.matches(item, it) } }
            }
            val candidates = (result.readyToCook + result.almostThere).map { PantryPick(it, usesSoon(it)) } +
                result.moreIdeas.map { PantryPick(it, usesSoon(it)) }.filter { it.usesSoon.isNotEmpty() }
            return candidates
                .sortedWith(compareBy<PantryPick> { it.usesSoon.isEmpty() }.thenBy { it.match.missing.size })
                .take(MAX_PANTRY_PICKS)
        }

        /**
         * Removes recipes already shown in an earlier row, so each recipe appears once on Home.
         * Rows are given in screen order; [alreadyShown] holds ids shown above them.
         */
        fun distinctRows(rows: List<List<MealResponse>>, alreadyShown: Set<String?> = emptySet()): List<List<MealResponse>> {
            val seen = alreadyShown.toMutableSet()
            return rows.map { row -> row.filter { seen.add(it.idResponse) } }
        }

        /** Recipes shared by users, newest first: their ids start with the time they were shared. */
        fun community(meals: List<MealResponse>): List<MealResponse> =
            meals.filter { !it.credit?.author.isNullOrBlank() }.sortedByDescending { it.idResponse }.take(MAX_COMMUNITY)

        /** Liked recipes from the journal, best first, limited to recipes currently shown. */
        fun cookAgain(logs: List<CookLog>, meals: List<MealResponse>): List<MealResponse> {
            val byId = meals.associateBy { it.idResponse }
            return logs.groupBy { it.mealId }
                .mapNotNull { (id, entries) ->
                    val meal = byId[id] ?: return@mapNotNull null
                    val ratings = entries.mapNotNull { it.rating }
                    val avg = if (ratings.isEmpty()) null else ratings.average()
                    val liked = (avg != null && avg >= 4.0) || entries.size > 1
                    if (!liked) null else Triple(meal, avg ?: 0.0, entries)
                }
                .sortedWith(
                    compareByDescending<Triple<MealResponse, Double, List<CookLog>>> { it.second }
                        .thenByDescending { it.third.size }
                        .thenByDescending { t -> t.third.maxOf { it.cookedOn } }
                )
                .map { it.first }
                .take(MAX_COOK_AGAIN)
        }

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
    @StringRes
    fun forHour(hour: Int): Int = when (hour) {
        in 5..11 -> R.string.shell_greeting_morning
        in 12..17 -> R.string.shell_greeting_afternoon
        in 18..22 -> R.string.shell_greeting_evening
        else -> R.string.shell_greeting_late
    }

    /** The name to greet with: first word only, and never a full email address (people can sign in with one). */
    fun displayName(username: String): String {
        val name = username.trim()
        val short = if ('@' in name) {
            val mailbox = name.substringBefore('@')
            // "sam.taylor" -> "sam", but keep "s.taylor" whole
            mailbox.split('.', '_', '-', '+').first().takeIf { it.length > 2 } ?: mailbox
        } else {
            name.substringBefore(' ')
        }
        return short.replaceFirstChar { it.titlecase() }
    }
}
