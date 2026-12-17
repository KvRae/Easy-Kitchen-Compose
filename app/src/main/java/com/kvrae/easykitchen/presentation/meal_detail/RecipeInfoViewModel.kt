package com.kvrae.easykitchen.presentation.meal_detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.data.local.entity.RecipeInfo
import com.kvrae.easykitchen.data.remote.dto.MealDetail
import com.kvrae.easykitchen.domain.model.DietCheck
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.usecases.CheckMealDietUseCase
import com.kvrae.easykitchen.domain.usecases.GetRecipeInfoUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveDietProfileUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface RecipeInfoState {
    data object Loading : RecipeInfoState
    data class Loaded(val info: RecipeInfo) : RecipeInfoState
    data class Error(val message: String) : RecipeInfoState
}

class RecipeInfoViewModel(
    private val getRecipeInfo: GetRecipeInfoUseCase,
    observeDietProfile: ObserveDietProfileUseCase,
    private val checkMealDiet: CheckMealDietUseCase,
) : ViewModel() {

    private val _info = MutableStateFlow<RecipeInfoState>(RecipeInfoState.Loading)
    val info: StateFlow<RecipeInfoState> = _info.asStateFlow()

    private val ingredients = MutableStateFlow<List<String>>(emptyList())

    val profile: StateFlow<DietProfile> = observeDietProfile()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DietProfile())

    /** On-device diet check of the current recipe; no network involved. */
    val dietCheck: StateFlow<DietCheck?> = combine(ingredients, profile) { list, profile ->
        if (list.isEmpty()) null else checkMealDiet(list, profile)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private var loadedFor: String? = null

    fun load(meal: MealDetail, force: Boolean = false) {
        ingredients.value = meal.ingredients
        if (!force && loadedFor == meal.id && _info.value !is RecipeInfoState.Error) return
        loadedFor = meal.id
        _info.value = RecipeInfoState.Loading
        viewModelScope.launch {
            _info.value = getRecipeInfo(meal).fold(
                onSuccess = { RecipeInfoState.Loaded(it) },
                onFailure = { RecipeInfoState.Error(it.message ?: "Couldn't load recipe info") }
            )
        }
    }
}
