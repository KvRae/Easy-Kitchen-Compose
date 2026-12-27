package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.domain.model.RecipeDraft
import com.kvrae.easykitchen.data.repository.ChefRepository
import com.kvrae.easykitchen.domain.model.MessageLimitStatus
import kotlinx.coroutines.flow.StateFlow

class AskChefUseCase(private val repository: ChefRepository) {
    suspend operator fun invoke(prompt: String): Result<String> = repository.ask(prompt)
}

class FillRecipeUseCase(private val repository: ChefRepository) {
    suspend operator fun invoke(draft: RecipeDraft, language: String): Result<RecipeDraft> = repository.fillRecipe(draft, language)
}

class ObserveChefLimitUseCase(private val repository: ChefRepository) {
    operator fun invoke(): StateFlow<MessageLimitStatus> = repository.limit
}

class RefreshChefLimitUseCase(private val repository: ChefRepository) {
    suspend operator fun invoke() = repository.refreshLimit()
}
