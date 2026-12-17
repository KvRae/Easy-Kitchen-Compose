package com.kvrae.easykitchen.presentation.meal_detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.local.entity.RecipeInfo
import com.kvrae.easykitchen.data.remote.dto.MealDetail
import com.kvrae.easykitchen.domain.model.DietCheck
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.usecases.CheckMealDietUseCase
import com.kvrae.easykitchen.domain.usecases.GetRecipeInfoUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveDietProfileUseCase
import com.kvrae.easykitchen.domain.usecases.AddToShoppingListUseCase
import com.kvrae.easykitchen.domain.usecases.ObservePantryUseCase
import com.kvrae.easykitchen.domain.util.IngredientMatcher
import com.kvrae.easykitchen.utils.UiText
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface RecipeInfoState {
    /** Not estimated yet: Gemini is only called when the user asks (it has a small quota). */
    data object NotRequested : RecipeInfoState
    data object Loading : RecipeInfoState
    data class Loaded(val info: RecipeInfo) : RecipeInfoState
    data class Error(val message: String) : RecipeInfoState
}

class RecipeInfoViewModel(
    private val getRecipeInfo: GetRecipeInfoUseCase,
    observeDietProfile: ObserveDietProfileUseCase,
    private val checkMealDiet: CheckMealDietUseCase,
    observePantry: ObservePantryUseCase,
    private val addToShoppingList: AddToShoppingListUseCase,
) : ViewModel() {

    private val _messages = Channel<UiText>(Channel.BUFFERED)
    val messages: Flow<UiText> = _messages.receiveAsFlow()

    private val _info = MutableStateFlow<RecipeInfoState>(RecipeInfoState.Loading)
    val info: StateFlow<RecipeInfoState> = _info.asStateFlow()

    private val ingredients = MutableStateFlow<List<String>>(emptyList())

    val profile: StateFlow<DietProfile> = observeDietProfile()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DietProfile())

    /** On-device diet check of the current recipe; no network involved. */
    val dietCheck: StateFlow<DietCheck?> = combine(ingredients, profile) { list, profile ->
        if (list.isEmpty()) null else checkMealDiet(list, profile)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /**
     * For each ingredient of the current recipe (same order), whether it's already at home:
     * in the pantry, or a staple like salt or water.
     */
    val atHome: StateFlow<List<Boolean>> = combine(ingredients, observePantry()) { list, pantry ->
        val names = pantry.map { it.name }
        list.map { IngredientMatcher.isStaple(it) || IngredientMatcher.hasIngredient(names, it) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Puts every ingredient that isn't at home on the shopping list, tagged with the recipe. */
    fun addMissingToShoppingList(meal: MealDetail) {
        val have = atHome.value
        val missing = meal.ingredients.filterIndexed { i, name ->
            name.isNotBlank() && have.getOrNull(i) != true
        }
        viewModelScope.launch {
            if (missing.isEmpty()) {
                _messages.send(UiText.Res(R.string.recipes_already_have_everything))
                return@launch
            }
            addToShoppingList(missing, meal.name)
            _messages.send(
                if (missing.size == 1) UiText.Res(R.string.recipes_added_one, missing.first())
                else UiText.Plural(R.plurals.recipes_added_ingredients, missing.size)
            )
        }
    }

    private var loadedFor: String? = null

    /** Shows cached estimates if this recipe was estimated before; never calls Gemini. */
    fun load(meal: MealDetail) {
        ingredients.value = meal.ingredients
        if (loadedFor == meal.id) return
        loadedFor = meal.id
        _info.value = RecipeInfoState.Loading
        viewModelScope.launch {
            _info.value = getRecipeInfo.cached(meal)?.let { RecipeInfoState.Loaded(it) } ?: RecipeInfoState.NotRequested
        }
    }

    /** The user asked for estimates (or a retry): one Gemini call, then cached for good. */
    fun requestEstimate(meal: MealDetail) {
        if (_info.value is RecipeInfoState.Loading || _info.value is RecipeInfoState.Loaded) return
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
