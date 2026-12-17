package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.data.repository.FoodScanRepository
import com.kvrae.easykitchen.domain.model.ScanSource

class ScanFoodUseCase(private val repository: FoodScanRepository) {
    suspend operator fun invoke(jpeg: ByteArray, source: ScanSource) = repository.scan(jpeg, source)
}
