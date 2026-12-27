package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.data.repository.FoodScanRepository

/** Estimates the nutrition of a photographed meal. Names come back in [invoke]'s language (en, fr or ar). [invoke]'s dish is what the user says it is. */
class ScanMealUseCase(private val repository: FoodScanRepository) {
    suspend operator fun invoke(jpeg: ByteArray, language: String, dish: String = "") = repository.scanMeal(jpeg, language, dish)
}
