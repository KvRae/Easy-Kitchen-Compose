package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.data.repository.MealRepository
import kotlinx.coroutines.flow.Flow

class GetMealsUseCase(
    private val repository: MealRepository
) {
    suspend operator fun invoke(): Result<List<MealResponse>> = repository.getMeals()

    /** Saved data at once, then the server's when it arrives. */
    fun observe(): Flow<Result<List<MealResponse>>> = repository.observeMeals()
}
