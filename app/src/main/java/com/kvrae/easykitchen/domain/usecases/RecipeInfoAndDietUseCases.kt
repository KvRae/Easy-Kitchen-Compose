package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.data.local.entity.RecipeInfo
import com.kvrae.easykitchen.data.remote.dto.MealDetail
import com.kvrae.easykitchen.data.repository.DietProfileRepository
import com.kvrae.easykitchen.data.repository.RecipeInfoRepository
import com.kvrae.easykitchen.domain.model.DietProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class ObserveRecipeInfoUseCase(private val repository: RecipeInfoRepository) {
    operator fun invoke(meal: MealDetail): Flow<RecipeInfo?> =
        meal.id?.let { repository.observeInfo(it) } ?: flowOf(null)
}

class ObserveDietProfileUseCase(private val repository: DietProfileRepository) {
    operator fun invoke() = repository.profile
}

class SaveDietProfileUseCase(private val repository: DietProfileRepository) {
    suspend operator fun invoke(profile: DietProfile) = repository.save(profile)
}
