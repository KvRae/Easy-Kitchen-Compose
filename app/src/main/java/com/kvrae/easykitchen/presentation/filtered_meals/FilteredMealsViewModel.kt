package com.kvrae.easykitchen.presentation.filtered_meals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.domain.model.MealMatch
import com.kvrae.easykitchen.domain.model.PantryMatchResult
import com.kvrae.easykitchen.domain.usecases.AddToShoppingListUseCase
import com.kvrae.easykitchen.domain.usecases.CheckMealDietUseCase
import com.kvrae.easykitchen.domain.usecases.GetMealsUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveDietProfileUseCase
import com.kvrae.easykitchen.domain.usecases.isCompatible
import kotlinx.coroutines.flow.first
import com.kvrae.easykitchen.utils.UiText
import com.kvrae.easykitchen.domain.usecases.MatchMealsToPantryUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class FilteredMealsViewModel(
    private val getMealsUseCase: GetMealsUseCase,
    private val matchMealsToPantryUseCase: MatchMealsToPantryUseCase,
    private val addToShoppingListUseCase: AddToShoppingListUseCase,
    private val observeDietProfile: ObserveDietProfileUseCase,
    private val checkMealDiet: CheckMealDietUseCase,
) : ViewModel() {

    /** Recipes matching the user's diet profile only. */
    private suspend fun dietMeals(meals: List<MealResponse>): List<MealResponse> {
        val profile = observeDietProfile().first()
        return if (profile.isActive) meals.filter { checkMealDiet.isCompatible(it, profile) } else meals
    }

    private val _messages = Channel<UiText>(Channel.BUFFERED)
    val messages: Flow<UiText> = _messages.receiveAsFlow()

    /** Adds a recipe's missing ingredients to the shopping list. */
    fun addMissingToShoppingList(match: MealMatch) {
        if (match.missing.isEmpty()) return
        viewModelScope.launch {
            addToShoppingListUseCase(match.missing, forMeal = match.meal.strMeal)
            _messages.send(UiText.Plural(R.plurals.recipes_added_items, match.missing.size))
        }
    }

    private val _filteredMealsState =
        MutableStateFlow<FilteredMealsState>(FilteredMealsState.Loading)
    val filteredMealsState: StateFlow<FilteredMealsState> = _filteredMealsState

    private val _exactMatches = MutableStateFlow<List<MealResponse>>(emptyList())
    val exactMatches: StateFlow<List<MealResponse>> = _exactMatches

    private val _partialMatches = MutableStateFlow<List<MealResponse>>(emptyList())
    val partialMatches: StateFlow<List<MealResponse>> = _partialMatches

    fun filterMealsByIngredients(selectedIngredientNames: List<String>) {
        if (selectedIngredientNames.isEmpty()) {
            _filteredMealsState.value = FilteredMealsState.Error(UiText.Res(R.string.recipes_err_no_ingredients))
            return
        }

        viewModelScope.launch {
            _filteredMealsState.value = FilteredMealsState.Loading

            try {
                val result = getMealsUseCase()

                result.fold(
                    onSuccess = { meals ->
                        val result = matchMealsToPantryUseCase(
                            meals = dietMeals(meals),
                            haveIngredients = selectedIngredientNames
                        )
                        _filteredMealsState.value = if (result.isEmpty) {
                            FilteredMealsState.Error(UiText.Res(R.string.recipes_err_none_with_ingredients))
                        } else {
                            FilteredMealsState.PantryMatches(result)
                        }
                    },
                    onFailure = { error ->
                        _filteredMealsState.value = FilteredMealsState.Error(
                            error.message?.let { UiText.Raw(it) } ?: UiText.Res(R.string.recipes_error_load)
                        )
                    }
                )
            } catch (e: Exception) {
                _filteredMealsState.value = FilteredMealsState.Error(
                    e.message?.let { UiText.Raw(it) } ?: UiText.Res(R.string.recipes_err_unexpected)
                )
            }
        }
    }

    fun filterMealsByCategory(categoryName: String) {
        if (categoryName.isBlank()) {
            _filteredMealsState.value = FilteredMealsState.Error(UiText.Res(R.string.recipes_err_no_category))
            return
        }
        viewModelScope.launch {
            _filteredMealsState.value = FilteredMealsState.Loading
            try {
                val result = getMealsUseCase()
                result.fold(
                    onSuccess = { meals ->
                        val matches = dietMeals(meals).filter {
                            it.strCategory.equals(categoryName, ignoreCase = true)
                        }
                        _exactMatches.value = matches
                        _partialMatches.value = emptyList()
                        if (matches.isEmpty()) {
                            _filteredMealsState.value = FilteredMealsState.Error(
                                UiText.Res(R.string.recipes_err_none_in_category, UiText.Category(categoryName))
                            )
                        } else {
                            _filteredMealsState.value = FilteredMealsState.Success(
                                exactMatches = matches,
                                partialMatches = emptyList()
                            )
                        }
                    },
                    onFailure = { error ->
                        _filteredMealsState.value = FilteredMealsState.Error(
                            error.message?.let { UiText.Raw(it) } ?: UiText.Res(R.string.recipes_error_load)
                        )
                    }
                )
            } catch (e: Exception) {
                _filteredMealsState.value = FilteredMealsState.Error(
                    e.message?.let { UiText.Raw(it) } ?: UiText.Res(R.string.recipes_err_unexpected)
                )
            }
        }
    }
}

sealed class FilteredMealsState {
    data object Loading : FilteredMealsState()
    data class Success(
        val exactMatches: List<MealResponse>,
        val partialMatches: List<MealResponse>
    ) : FilteredMealsState()

    /** Ingredient search: recipes ranked by how many ingredients are missing. */
    data class PantryMatches(val result: PantryMatchResult) : FilteredMealsState()

    data class Error(val message: UiText) : FilteredMealsState()
}
