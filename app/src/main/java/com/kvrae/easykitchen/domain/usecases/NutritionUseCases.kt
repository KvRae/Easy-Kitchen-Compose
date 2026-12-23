package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.domain.model.WaterSummary
import com.kvrae.easykitchen.data.local.entity.WaterLog
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt
import kotlin.math.ceil
import com.kvrae.easykitchen.domain.model.GoalWeightProblem
import com.kvrae.easykitchen.data.local.entity.FoodLog
import com.kvrae.easykitchen.data.local.entity.RecipeInfo
import com.kvrae.easykitchen.data.repository.NutritionRepository
import com.kvrae.easykitchen.domain.model.BodyGoal
import com.kvrae.easykitchen.domain.model.BodyProfile
import com.kvrae.easykitchen.domain.model.DailyNeeds
import com.kvrae.easykitchen.domain.model.EatingTime
import com.kvrae.easykitchen.domain.model.NeedsNote
import com.kvrae.easykitchen.domain.model.Nutrition
import com.kvrae.easykitchen.domain.model.NutritionDay
import com.kvrae.easykitchen.domain.model.NutritionSummary
import com.kvrae.easykitchen.domain.model.NutritionTargets
import com.kvrae.easykitchen.domain.model.Sex
import com.kvrae.easykitchen.domain.model.total
import java.time.LocalDate
import kotlin.math.abs

class ObserveFoodLogUseCase(private val repository: NutritionRepository) {
    operator fun invoke(from: LocalDate, to: LocalDate) = repository.observeFood(from, to)
}

class LogFoodUseCase(private val repository: NutritionRepository) {
    suspend operator fun invoke(log: FoodLog): Long = repository.addFood(log.copy(createdAt = System.currentTimeMillis()))

    /** A photographed meal, with everything known about it. [saved] is its row when it's already in the log. */
    suspend fun scanned(name: String, nutrition: Nutrition, date: LocalDate, time: EatingTime, saved: FoodLog? = null): FoodLog {
        val log = FoodLog(
            id = saved?.id ?: 0, createdAt = saved?.createdAt ?: System.currentTimeMillis(),
            date = date.toString(), time = time.name, name = name, calories = nutrition.calories,
            protein = nutrition.protein, carbs = nutrition.carbs, fat = nutrition.fat,
            fibre = nutrition.fibre, sugar = nutrition.sugar,
        )
        if (saved == null) return log.copy(id = repository.addFood(log))
        repository.updateFood(log)
        return log
    }

    /** Saves changes to food that is in the log already. */
    suspend fun change(log: FoodLog) = repository.updateFood(log)

    /** Servings of a recipe. Null, and nothing is added, when its calories aren't known. */
    suspend fun recipe(mealId: String?, name: String, info: RecipeInfo?, servings: Double, date: LocalDate, time: EatingTime): Long? {
        val calories = info?.caloriesPerServing?.takeIf { it > 0 } ?: return null
        return invoke(
            FoodLog(
                date = date.toString(), time = time.name, name = name, mealId = mealId, calories = servings * calories,
                protein = info.protein?.times(servings), carbs = info.carbs?.times(servings), fat = info.fat?.times(servings),
                fibre = info.fibre?.times(servings), sugar = info.sugar?.times(servings),
            )
        )
    }
}

class DeleteFoodUseCase(private val repository: NutritionRepository) {
    suspend operator fun invoke(id: Long) = repository.deleteFood(id)

    suspend fun undo(log: FoodLog) {
        repository.addFood(log)
    }
}

class ObserveWaterUseCase(private val repository: NutritionRepository) {
    operator fun invoke(from: LocalDate, to: LocalDate) = repository.observeWater(from, to)
}

class LogWaterUseCase(private val repository: NutritionRepository) {
    suspend operator fun invoke(ml: Int, date: LocalDate) =
        repository.addWater(WaterLog(date = date.toString(), ml = ml, createdAt = System.currentTimeMillis()))

    /** Takes back the last drink added on [date]. */
    suspend fun removeLast(date: LocalDate) {
        repository.observeWater(date, date).first().maxByOrNull { it.id }?.let { repository.deleteWater(it.id) }
    }
}

/** The day's drinks, or for a longer period the average of the days with any. Leaves out today, which isn't over, unless it's the only one. */
class SummarizeWaterUseCase {
    operator fun invoke(logs: List<WaterLog>, today: LocalDate, targetMl: Int): WaterSummary {
        val days = logs.groupBy { it.date }.mapValues { (_, drinks) -> drinks.sumOf { it.ml } }
        val averaged = days.filterKeys { it != today.toString() }.ifEmpty { days }.values
        return WaterSummary(if (averaged.isEmpty()) 0 else averaged.average().roundToInt(), targetMl)
    }
}

class ObserveBodyProfileUseCase(private val repository: NutritionRepository) {
    operator fun invoke() = repository.profile
}

class SaveBodyProfileUseCase(private val repository: NutritionRepository) {
    suspend operator fun invoke(profile: BodyProfile?) = repository.saveProfile(profile)
}

/**
 * An adult's daily needs. Resting energy is the Mifflin-St Jeor formula, multiplied by activity.
 * Losing weight takes 15% off, never below the resting energy or [minimum]; gaining weight or muscle adds 10%.
 */
class CalculateDailyNeedsUseCase {
    /** Null when the details are outside what the formula is for, such as anyone under 18. */
    operator fun invoke(profile: BodyProfile, year: Int): DailyNeeds? {
        val age = year - profile.birthYear
        if (age !in AGES || profile.heightCm !in HEIGHTS || profile.weightKg !in WEIGHTS) return null

        val metres = profile.heightCm / 100
        val bmi = profile.weightKg / (metres * metres)
        val healthy = HEALTHY_BMI.start * metres * metres..HEALTHY_BMI.endInclusive * metres * metres

        val resting = 10 * profile.weightKg + 6.25 * profile.heightCm - 5 * age + if (profile.sex == Sex.MALE) 5 else -161
        val maintenance = resting * profile.activity.factor
        val minimum = maxOf(resting, if (profile.sex == Sex.MALE) 1500.0 else 1200.0).coerceAtMost(maintenance)

        var note: NeedsNote? = null
        val calories = when (profile.goal) {
            BodyGoal.MAINTAIN -> maintenance
            BodyGoal.GAIN, BodyGoal.BUILD_MUSCLE -> maintenance * 1.10
            BodyGoal.LOSE -> when {
                bmi < HEALTHY_BMI.start -> maintenance.also { note = NeedsNote.UNDERWEIGHT }
                maintenance * 0.85 < minimum -> minimum.also { note = NeedsNote.MINIMUM }
                else -> maintenance * 0.85
            }
        }
        val problem = profile.goalWeightKg?.let { goalWeightProblem(profile, it, healthy) }
        return DailyNeeds(
            targets = targets(profile, calories, healthy.endInclusive),
            restingCalories = resting,
            maintenanceCalories = maintenance,
            bmi = bmi,
            healthyWeightKg = healthy,
            waterLitres = if (profile.sex == Sex.MALE) 2.5 else 2.0,
            note = note,
            goalWeightProblem = problem,
            weeksToGoal = profile.goalWeightKg
                ?.takeIf { problem == null && (profile.goal == BodyGoal.LOSE || profile.goal == BodyGoal.GAIN) }
                ?.let { weeks(abs(it - profile.weightKg), abs(calories - maintenance)) },
        )
    }

    private fun goalWeightProblem(profile: BodyProfile, goalKg: Double, healthy: ClosedFloatingPointRange<Double>) = when (profile.goal) {
        BodyGoal.LOSE -> when {
            goalKg < healthy.start -> GoalWeightProblem.TOO_LOW
            goalKg >= profile.weightKg -> GoalWeightProblem.NOT_BELOW
            else -> null
        }
        BodyGoal.GAIN -> when {
            goalKg > healthy.endInclusive -> GoalWeightProblem.TOO_HIGH
            goalKg <= profile.weightKg -> GoalWeightProblem.NOT_ABOVE
            else -> null
        }
        BodyGoal.MAINTAIN, BodyGoal.BUILD_MUSCLE -> null
    }

    /** Null when the daily difference is too small to say. */
    private fun weeks(kg: Double, caloriesPerDay: Double): Int? =
        if (caloriesPerDay < 50) null else ceil(kg * CALORIES_PER_KG / (caloriesPerDay * 7)).toInt()

    private fun targets(profile: BodyProfile, calories: Double, healthyMaxKg: Double): NutritionTargets {
        // Extra body fat needs no extra protein, so heavier people count up to a healthy weight
        val kg = minOf(profile.weightKg, healthyMaxKg)
        val perKg = when (profile.goal) {
            BodyGoal.MAINTAIN -> 1.2
            BodyGoal.LOSE, BodyGoal.GAIN -> 1.6
            BodyGoal.BUILD_MUSCLE -> 2.0
        }
        val protein = (kg * perKg).coerceAtMost(calories * 0.30 / 4)
        val fat = calories * 0.30 / 9
        return NutritionTargets(
            calories = calories,
            protein = protein,
            carbs = (calories - protein * 4 - fat * 9) / 4,
            fat = fat,
            fibre = calories * 14 / 1000,
        )
    }

    companion object {
        val AGES = 18..100
        val HEIGHTS = 120.0..230.0
        val WEIGHTS = 30.0..300.0
        private val HEALTHY_BMI = 18.5..25.0
        /** The usual rule of thumb for a kilo of body weight. */
        private const val CALORIES_PER_KG = 7700.0
    }
}

/** Adds up [logs] for every day from [from] to [to]. Pure, so it is unit-tested directly. */
class SummarizeNutritionUseCase {
    operator fun invoke(logs: List<FoodLog>, from: LocalDate, to: LocalDate, today: LocalDate, targetCalories: Double?): NutritionSummary {
        val byDate = logs.groupBy { it.date }
        val days = generateSequence(from) { it.plusDays(1) }.takeWhile { !it.isAfter(to) }.map { date ->
            val food = byDate[date.toString()].orEmpty()
            NutritionDay(date, food.sumOf { it.calories }, food.isNotEmpty())
        }.toList()

        val logged = days.filter { it.hasFood }
        val finished = logged.filter { it.date.isBefore(today) }
        val averaged = finished.ifEmpty { logged }
        val averagedKeys = averaged.map { it.date.toString() }.toSet()
        return NutritionSummary(
            days = days,
            total = logs.total(),
            average = if (averaged.isEmpty()) logs.total() else logs.filter { it.date in averagedKeys }.total() / averaged.size,
            loggedDays = logged.size,
            leavesOutToday = finished.isNotEmpty() && logged.any { it.date == today },
            daysOnTarget = if (targetCalories == null) 0 else finished.count { abs(it.calories - targetCalories) <= targetCalories * 0.10 },
            finishedDays = finished.size,
        )
    }
}
