package com.kvrae.easykitchen.domain.model

import kotlin.math.roundToInt
import androidx.annotation.StringRes
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.local.entity.FoodLog
import java.time.LocalDate

/** When something was eaten. The planner's meals plus snacks. */
enum class EatingTime(@StringRes val labelRes: Int) {
    BREAKFAST(R.string.kitchen_slot_breakfast),
    LUNCH(R.string.kitchen_slot_lunch),
    DINNER(R.string.kitchen_slot_dinner),
    SNACK(R.string.nutrition_snack);

    companion object {
        fun fromName(name: String): EatingTime = entries.firstOrNull { it.name == name } ?: SNACK

        fun atHour(hour: Int): EatingTime = when (hour) {
            in 5..10 -> BREAKFAST
            in 11..15 -> LUNCH
            in 18..22 -> DINNER
            else -> SNACK
        }

        /** For something cooked, which is a meal at any hour. */
        fun mealAtHour(hour: Int): EatingTime = when (hour) {
            in 4..10 -> BREAKFAST
            in 11..15 -> LUNCH
            else -> DINNER
        }
    }
}

enum class Sex(@StringRes val labelRes: Int) {
    FEMALE(R.string.nutrition_sex_female),
    MALE(R.string.nutrition_sex_male),
}

/** [factor]: energy used in a day compared with resting all day. */
enum class ActivityLevel(val factor: Double, @StringRes val labelRes: Int, @StringRes val hintRes: Int) {
    LOW(1.2, R.string.nutrition_activity_low, R.string.nutrition_activity_low_hint),
    LIGHT(1.375, R.string.nutrition_activity_light, R.string.nutrition_activity_light_hint),
    MODERATE(1.55, R.string.nutrition_activity_moderate, R.string.nutrition_activity_moderate_hint),
    HIGH(1.725, R.string.nutrition_activity_high, R.string.nutrition_activity_high_hint),
}

enum class BodyGoal(@StringRes val labelRes: Int) {
    LOSE(R.string.nutrition_goal_lose),
    MAINTAIN(R.string.nutrition_goal_maintain),
    GAIN(R.string.nutrition_goal_gain),
    BUILD_MUSCLE(R.string.nutrition_goal_muscle),
}

data class BodyProfile(
    val sex: Sex,
    val birthYear: Int,
    val heightCm: Double,
    val weightKg: Double,
    val activity: ActivityLevel,
    val goal: BodyGoal,
    /** The weight to get to, if one was given. Only for losing or gaining weight. */
    val goalWeightKg: Double? = null,
)

/** What to eat in a day: kcal and grams. */
data class NutritionTargets(
    val calories: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val fibre: Double,
)

/** Why the calories differ from what the goal alone would give. */
enum class NeedsNote { UNDERWEIGHT, MINIMUM }

/** Why a goal weight can't be used. */
enum class GoalWeightProblem { TOO_LOW, TOO_HIGH, NOT_BELOW, NOT_ABOVE }

data class DailyNeeds(
    val targets: NutritionTargets,
    val restingCalories: Double,
    val maintenanceCalories: Double,
    val bmi: Double,
    val healthyWeightKg: ClosedFloatingPointRange<Double>,
    /** From drinks and food together. */
    val waterLitres: Double,
    val note: NeedsNote? = null,
    val goalWeightProblem: GoalWeightProblem? = null,
    /** A rough estimate, for a goal weight without a problem. */
    val weeksToGoal: Int? = null,
) {
    /** About a fifth of the water comes from food, so the rest is for drinks. */
    val drinksMl: Int get() = (waterLitres * 0.8 * 1000).roundToInt()
}

/** Food added up. The nutrients only cover the foods they are known for: [caloriesWithNutrients] of [Nutrition.calories]. */
data class FoodTotal(
    val nutrition: Nutrition = Nutrition(),
    val caloriesWithNutrients: Double = 0.0,
) {
    val isMissingNutrients: Boolean get() = nutrition.calories - caloriesWithNutrients >= 1

    operator fun div(days: Int) = FoodTotal(nutrition * (1.0 / days), caloriesWithNutrients / days)
}

fun List<FoodLog>.total() = FoodTotal(
    nutrition = Nutrition(
        calories = sumOf { it.calories },
        protein = sumOf { it.protein ?: 0.0 },
        carbs = sumOf { it.carbs ?: 0.0 },
        fat = sumOf { it.fat ?: 0.0 },
        fibre = sumOf { it.fibre ?: 0.0 },
        sugar = sumOf { it.sugar ?: 0.0 },
    ),
    caloriesWithNutrients = filter { it.protein != null && it.carbs != null && it.fat != null }.sumOf { it.calories },
)

/** Water and other drinks of a day, or the average day of a longer period. */
data class WaterSummary(val ml: Int = 0, val targetMl: Int = DEFAULT_TARGET_ML) {
    companion object {
        /** Until the user fills in their details. */
        const val DEFAULT_TARGET_ML = 2000
    }
}

data class NutritionDay(val date: LocalDate, val calories: Double, val hasFood: Boolean)

data class NutritionSummary(
    val days: List<NutritionDay> = emptyList(),
    val total: FoodTotal = FoodTotal(),
    /** Per day with food. Leaves out today, which isn't over, unless it's the only one. */
    val average: FoodTotal = FoodTotal(),
    val loggedDays: Int = 0,
    val leavesOutToday: Boolean = false,
    /** Days with food, without today, that ended within 10% of the target. */
    val daysOnTarget: Int = 0,
    val finishedDays: Int = 0,
)
