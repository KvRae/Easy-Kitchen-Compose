package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.data.local.entity.RecipeInfo
import com.kvrae.easykitchen.data.remote.dto.MealDetail
import com.kvrae.easykitchen.data.remote.datasource.RecipeInfoRequest
import com.kvrae.easykitchen.data.repository.DietProfileRepository
import com.kvrae.easykitchen.data.repository.RecipeInfoRepository
import com.kvrae.easykitchen.domain.model.DietProfile

class GetRecipeInfoUseCase(private val repository: RecipeInfoRepository) {
    /** Info estimated earlier, without spending a Gemini call. */
    suspend fun cached(meal: MealDetail): RecipeInfo? = meal.id?.let { repository.getCached(it) }

    suspend operator fun invoke(meal: MealDetail): Result<RecipeInfo> {
        val id = meal.id ?: return Result.failure(IllegalArgumentException("Recipe has no id"))
        return repository.getInfo(id, RecipeInfoRequest(
            name = meal.name.orEmpty(),
            category = meal.category,
            area = meal.area,
            ingredients = meal.ingredients,
            measures = meal.measures,
            instructions = meal.instructions,
        ))
    }
}

class ObserveDietProfileUseCase(private val repository: DietProfileRepository) {
    operator fun invoke() = repository.profile
}

class SaveDietProfileUseCase(private val repository: DietProfileRepository) {
    suspend operator fun invoke(profile: DietProfile) = repository.save(profile)
}
