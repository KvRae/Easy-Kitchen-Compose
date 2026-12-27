package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.data.local.entity.CookLog
import com.kvrae.easykitchen.data.local.entity.FoodLog
import com.kvrae.easykitchen.data.local.entity.RecipeInfo
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.domain.model.BodyGoal
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.model.EatingTime
import com.kvrae.easykitchen.domain.model.MealSuggestion
import com.kvrae.easykitchen.domain.model.MealSuggestions
import com.kvrae.easykitchen.domain.model.NutritionTargets
import com.kvrae.easykitchen.domain.model.SuggestionReason
import com.kvrae.easykitchen.domain.model.total
import java.time.LocalDate
import kotlin.math.abs

/** What the user likes and must not eat. */
data class FoodPreferences(
    val diet: DietProfile = DietProfile(),
    val cooked: List<CookLog> = emptyList(),
    val savedIds: Set<String> = emptySet(),
)

/**
 * Recipes for the next meal: about the calories that are left for it, with the nutrients the goal needs.
 * The diet and allergies always rule a recipe out; what the user likes only moves it up. Pure and on the phone.
 */
class SuggestMealsUseCase(private val checkDiet: CheckMealDietUseCase) {

    /** [recentFood] is what was eaten in the last days, today included. */
    operator fun invoke(
        meals: List<MealResponse>,
        infos: List<RecipeInfo>,
        targets: NutritionTargets,
        goal: BodyGoal,
        preferences: FoodPreferences,
        recentFood: List<FoodLog>,
        today: LocalDate,
        hour: Int,
    ): MealSuggestions {
        val eatenToday = recentFood.filter { it.date == today.toString() }
        val time = nextTime(hour, eatenToday)
        val eaten = eatenToday.total().nutrition
        val left = targets.calories - eaten.calories
        val reached = left < targets.calories * REACHED_SHARE

        val timesLeft = DAY_ORDER.drop(DAY_ORDER.indexOf(time)).filter { t -> t == time || eatenToday.none { it.time == t.name } }
        val share = SHARES.getValue(time) / timesLeft.sumOf { SHARES.getValue(it) }
        // A day with little food logged must not turn into one huge meal
        val calories = if (reached) targets.calories * LIGHT_SHARE
        else (left * share).coerceIn(targets.calories * LIGHT_SHARE, targets.calories * SHARES.getValue(time) * 1.2)
        val range = if (reached) 0.0..calories else calories * 0.6..calories * 1.15
        val protein = ((targets.protein - eaten.protein) * share).coerceAtLeast(calories * 0.15 / 4)

        val infoById = infos.associateBy { it.mealId }
        val ratings = preferences.cooked.groupBy { it.mealId }.mapValues { (_, logs) -> logs.mapNotNull { it.rating }.average() }
        val likedIds = preferences.cooked.groupBy { it.mealId }
            .filter { (id, logs) -> ratings.getValue(id) >= 4 || (ratings.getValue(id).isNaN() && logs.size > 1) }.keys
        val eatenIds = recentFood.mapNotNull { it.mealId }.toSet()
        val likedAreas = meals.filter { it.idResponse in likedIds || it.idResponse in preferences.savedIds }.mapNotNull { it.strArea }.toSet()

        val ranked = meals.asSequence().mapNotNull { meal ->
            val id = meal.idResponse ?: return@mapNotNull null
            val info = infoById[id] ?: return@mapNotNull null
            val kcal = info.caloriesPerServing?.takeIf { it > 0 && it.toDouble() in range } ?: return@mapNotNull null
            val grams = info.protein ?: return@mapNotNull null
            if (!suits(meal.strCategory, time) || id in eatenIds || ratings[id]?.let { it <= 2 } == true) return@mapNotNull null

            val fibre = info.fibre ?: 0.0
            val liked = id in likedIds
            val saved = id in preferences.savedIds
            val score = -abs(kcal - calories) / calories +
                (grams / protein).coerceAtMost(1.0) * proteinWeight(goal) +
                (fibre / (kcal * 0.014)).coerceAtMost(1.0) * (if (goal == BodyGoal.LOSE) 0.8 else 0.4) -
                (info.sugar ?: 0.0) * 4 / kcal * 0.5 +
                (if (liked) 0.6 else 0.0) + (if (saved) 0.4 else 0.0) + (if (meal.strArea in likedAreas) 0.15 else 0.0) +
                // Different ideas every day among recipes that are about as good
                abs((id + today).hashCode() % 100) / 100.0 * 0.4
            val reason = when {
                liked -> SuggestionReason.LIKED
                saved -> SuggestionReason.SAVED
                grams * 4 >= kcal * HIGH_PROTEIN_SHARE -> SuggestionReason.HIGH_PROTEIN
                fibre >= kcal * HIGH_FIBRE_PER_KCAL -> SuggestionReason.HIGH_FIBRE
                else -> null
            }
            MealSuggestion(meal, kcal, grams, reason) to score
        }.sortedByDescending { it.second }.map { it.first }

        // The diet check reads every ingredient, so it only runs until there are enough
        val perCategory = mutableMapOf<String?, Int>()
        val picked = ranked
            .filter { checkDiet.isCompatible(it.meal, preferences.diet) }
            .filter { time == EatingTime.BREAKFAST || perCategory.merge(it.meal.strCategory, 1, Int::plus)!! <= MAX_PER_CATEGORY }
            .take(MAX_SUGGESTIONS).toList()
        return MealSuggestions(time, picked, targetReached = reached)
    }

    private fun proteinWeight(goal: BodyGoal) = when (goal) {
        BodyGoal.BUILD_MUSCLE -> 2.0
        BodyGoal.LOSE -> 1.5
        BodyGoal.GAIN -> 1.2
        BodyGoal.MAINTAIN -> 0.8
    }

    companion object {
        const val MAX_SUGGESTIONS = 8
        /** Eaten recipes are left out for this many days, today included. */
        const val RECENT_DAYS = 3L
        private const val MAX_PER_CATEGORY = 3
        /** With less than this left, the day's target counts as reached. */
        private const val REACHED_SHARE = 0.05
        private const val LIGHT_SHARE = 0.08
        /** The EU's limits for calling food high in protein or fibre. */
        private const val HIGH_PROTEIN_SHARE = 0.20
        private const val HIGH_FIBRE_PER_KCAL = 0.03

        private val DAY_ORDER = listOf(EatingTime.BREAKFAST, EatingTime.LUNCH, EatingTime.DINNER, EatingTime.SNACK)
        private val SHARES = mapOf(EatingTime.BREAKFAST to 0.25, EatingTime.LUNCH to 0.35, EatingTime.DINNER to 0.30, EatingTime.SNACK to 0.10)

        /** The meal of this hour, or the one after it when that has been eaten. */
        internal fun nextTime(hour: Int, eatenToday: List<FoodLog>): EatingTime {
            val now = EatingTime.atHour(hour)
            if (now == EatingTime.SNACK) return now
            return DAY_ORDER.drop(DAY_ORDER.indexOf(now)).firstOrNull { time -> eatenToday.none { it.time == time.name } } ?: EatingTime.SNACK
        }

        /** Sides also hold sauces and breads, so they aren't suggested as a meal. */
        private fun suits(category: String?, time: EatingTime): Boolean = when (time) {
            EatingTime.BREAKFAST -> category == "Breakfast"
            EatingTime.SNACK -> category in setOf("Breakfast", "Starter", "Dessert")
            EatingTime.LUNCH, EatingTime.DINNER -> category !in setOf("Breakfast", "Dessert", "Side", "Starter", "Miscellaneous")
        }
    }
}
