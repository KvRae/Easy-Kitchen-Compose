package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.data.remote.dto.IngredientResponse
import com.kvrae.easykitchen.data.repository.IngredientRepository
import kotlinx.coroutines.flow.Flow

class GetIngredientsUseCase(
    private val repository: IngredientRepository
) {
    suspend operator fun invoke(): Result<List<IngredientResponse>> = repository.getIngredients()

    /** Saved data at once, then the server's when it arrives. */
    fun observe(): Flow<Result<List<IngredientResponse>>> = repository.observeIngredients()
}
