package com.kvrae.easykitchen.domain.model

/** Calories in kcal, the rest in grams. */
data class Nutrition(
    val calories: Double = 0.0,
    val protein: Double = 0.0,
    val carbs: Double = 0.0,
    val fat: Double = 0.0,
    val fibre: Double = 0.0,
    val sugar: Double = 0.0,
) {
    operator fun plus(other: Nutrition) = Nutrition(
        calories + other.calories, protein + other.protein, carbs + other.carbs,
        fat + other.fat, fibre + other.fibre, sugar + other.sugar,
    )

    operator fun times(factor: Double) = Nutrition(
        calories * factor, protein * factor, carbs * factor, fat * factor, fibre * factor, sugar * factor,
    )

    /** How much of the energy comes from protein, carbs and fat, adding up to 1. Null without any. */
    fun energyShares(): Triple<Float, Float, Float>? {
        val total = protein * 4 + carbs * 4 + fat * 9
        if (total <= 0) return null
        return Triple((protein * 4 / total).toFloat(), (carbs * 4 / total).toFloat(), (fat * 9 / total).toFloat())
    }
}

/** One food in a photographed meal, with the nutrition of [grams] of it. */
data class MealFood(
    val name: String,
    val grams: Double,
    val nutrition: Nutrition,
    val confidence: ScanConfidence,
)

data class ScannedMeal(val dish: String, val foods: List<MealFood>)
