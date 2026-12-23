package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.data.repository.FoodScanRepository

/** Estimates the nutrition of a photographed meal. Names come back in [invoke]'s language (en, fr or ar). */
class ScanMealUseCase(private val repository: FoodScanRepository) {
    suspend operator fun invoke(jpeg: ByteArray, language: String) = repository.scanMeal(jpeg, language)
}
