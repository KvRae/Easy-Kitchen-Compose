package com.kvrae.easykitchen.data.repository

import com.kvrae.easykitchen.domain.model.RecipeTexts
import kotlinx.coroutines.flow.MutableStateFlow

class FakeRecipeTexts(initial: RecipeTexts = RecipeTexts.English) : RecipeTextsRepository {
    override val texts = MutableStateFlow(initial)
    override suspend fun use(language: String) {}
    override suspend fun refresh(language: String) {}
}
