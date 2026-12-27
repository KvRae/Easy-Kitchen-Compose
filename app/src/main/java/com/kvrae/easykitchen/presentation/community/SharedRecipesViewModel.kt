package com.kvrae.easykitchen.presentation.community

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.data.remote.dto.SharedRecipe
import com.kvrae.easykitchen.data.repository.CommunityRepository
import com.kvrae.easykitchen.domain.model.CommunityProblem
import com.kvrae.easykitchen.domain.model.RecipeDraft
import com.kvrae.easykitchen.presentation.miscellaneous.kit.Refresher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

sealed interface SharedRecipesState {
    data object Loading : SharedRecipesState
    data class Error(val problem: CommunityProblem) : SharedRecipesState
    data class Success(val recipes: List<SharedRecipe>) : SharedRecipesState
}

/** The recipes that the user has shared, and what became of them. */
class SharedRecipesViewModel(private val community: CommunityRepository) : ViewModel() {
    private val _state = MutableStateFlow<SharedRecipesState>(SharedRecipesState.Loading)
    val state: StateFlow<SharedRecipesState> = _state

    private val refresher = Refresher(viewModelScope)
    val isRefreshing = refresher.isRefreshing

    fun refresh() = refresher.refresh { load() }

    fun retry() {
        _state.value = SharedRecipesState.Loading
        refresh()
    }

    private suspend fun load() {
        community.mine()
            .onSuccess { _state.value = SharedRecipesState.Success(it.recipes) }
            // Recipes already on screen stay there
            .onFailure { if (_state.value !is SharedRecipesState.Success) _state.value = SharedRecipesState.Error(it.communityProblem) }
    }

    /** Runs while the screen is shown. A review often takes less than a minute, so its result appears by itself. */
    suspend fun follow() {
        load()
        repeat(MAX_CHECKS) {
            val shown = _state.value as? SharedRecipesState.Success ?: return
            if (shown.recipes.none { it.isWaiting }) return
            delay(CHECK_EVERY_MILLIS)
            load()
        }
    }

    /** Null when it worked. */
    suspend fun remove(id: String): CommunityProblem? {
        val problem = community.remove(id).exceptionOrNull()?.communityProblem
        if (problem == null) {
            (_state.value as? SharedRecipesState.Success)?.let { shown ->
                _state.value = SharedRecipesState.Success(shown.recipes.filterNot { it.id == id })
            }
        }
        return problem
    }

    suspend fun hasOtherDraft(recipe: SharedRecipe): Boolean = community.draft().let { !it.isBlank && it.replaces != recipe.id }

    /** Puts a refused recipe in the form. Keeps corrections that were already started. */
    suspend fun correct(recipe: SharedRecipe) {
        if (community.draft().replaces != recipe.id) community.keepDraft(RecipeDraft.from(recipe))
    }

    private companion object {
        const val CHECK_EVERY_MILLIS = 15_000L
        const val MAX_CHECKS = 12
    }
}
