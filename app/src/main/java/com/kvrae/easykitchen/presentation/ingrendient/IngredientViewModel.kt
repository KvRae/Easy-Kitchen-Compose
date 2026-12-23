package com.kvrae.easykitchen.presentation.ingrendient

import com.kvrae.easykitchen.data.repository.RecipeTextsRepository
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.utils.UiText
import com.kvrae.easykitchen.presentation.miscellaneous.kit.Refresher
import com.kvrae.easykitchen.data.remote.dto.IngredientResponse
import com.kvrae.easykitchen.data.local.entity.PantryItem
import com.kvrae.easykitchen.domain.usecases.AddToPantryUseCase
import com.kvrae.easykitchen.domain.usecases.ClearPantryUseCase
import com.kvrae.easykitchen.domain.usecases.GetIngredientsUseCase
import com.kvrae.easykitchen.domain.usecases.ObservePantryUseCase
import com.kvrae.easykitchen.domain.usecases.RemoveFromPantryUseCase
import com.kvrae.easykitchen.domain.usecases.SetPantryExpiryUseCase
import com.kvrae.easykitchen.domain.util.IngredientMatcher
import java.time.LocalDate
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class IngredientViewModel(
    private val getIngredientsUseCase: GetIngredientsUseCase,
    observePantry: ObservePantryUseCase,
    private val addToPantry: AddToPantryUseCase,
    private val removeFromPantry: RemoveFromPantryUseCase,
    private val clearPantry: ClearPantryUseCase,
    private val setPantryExpiry: SetPantryExpiryUseCase,
    private val recipeTexts: RecipeTextsRepository,
) : ViewModel() {

    private val refresher = Refresher(viewModelScope)
    val isRefreshing: StateFlow<Boolean> = refresher.isRefreshing
    private val _ingredientsState = MutableStateFlow<IngredientState>(IngredientState.Loading)
    val ingredientsState: StateFlow<IngredientState> = _ingredientsState

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _filteredIngredientsState =
        MutableStateFlow<IngredientState>(IngredientState.Loading)
    val filteredIngredientsState: StateFlow<IngredientState> = _filteredIngredientsState

    /** Pantry keys, as snapshot state so ingredient cards recompose when they change. */
    private val pantryKeys = mutableStateListOf<String>()

    private val _basketCount = MutableStateFlow(0)
    val basketCount: StateFlow<Int> = _basketCount

    /** The user's pantry (persisted). Kept under the "basket" name used across the screens. */
    private val _basketItems = MutableStateFlow<List<PantryItem>>(emptyList())
    val basketItems: StateFlow<List<PantryItem>> = _basketItems

    private var isDataLoaded = false

    // Declared before init, which starts the first load
    private var loadJob: Job? = null

    init {
        getIngredients()
        viewModelScope.launch {
            observePantry().collect { items ->
                _basketItems.value = items
                _basketCount.value = items.size
                pantryKeys.clear()
                pantryKeys.addAll(items.map { it.key })
            }
        }
    }

    /** Pull to refresh. Joins a load that is already running, e.g. while the server wakes up. */
    fun refresh() = refresher.refresh {
        getIngredients()
        loadJob?.join()
    }

    /** Loads ingredients. Those already on screen stay there while the server is asked for newer ones. */
    fun getIngredients() {
        // One request is enough, especially while the server wakes up
        if (loadJob?.isActive == true) return
        if (!isDataLoaded) {
            _ingredientsState.value = IngredientState.Loading
            _filteredIngredientsState.value = IngredientState.Loading
        }
        loadJob = viewModelScope.launch {
            getIngredientsUseCase.observe()
                .catch { e -> emit(Result.failure(e)) }
                .collect { result ->
                    result.fold(
                        onSuccess = { ingredients ->
                            if (ingredients.isEmpty()) {
                                showError(R.string.kitchen_ingredients_none_available)
                            } else {
                                isDataLoaded = true
                                _ingredientsState.value = IngredientState.Success(ingredients)
                                // Re-apply search filter if there's an active query
                                filterIngredients(_searchQuery.value)
                            }
                        },
                        onFailure = { error ->
                            android.util.Log.e("IngredientViewModel", "Error loading ingredients", error)
                            showError(errorMessage(error))
                        }
                    )
                }
        }
    }

    /** Never replaces ingredients with an error. */
    private fun showError(message: Int) {
        if (isDataLoaded) return
        val error = IngredientState.Error(UiText.Res(message))
        _filteredIngredientsState.value = error
        _ingredientsState.value = error
    }

    private fun errorMessage(error: Throwable): Int {
        val message = error.message.orEmpty()
        return when {
            message.contains("timeout", ignoreCase = true) -> R.string.kitchen_error_timeout
            message.contains("Unable to resolve host", ignoreCase = true) -> R.string.kitchen_error_no_internet
            message.contains("500") -> R.string.kitchen_error_server
            message.contains("unexpected format", ignoreCase = true) -> R.string.kitchen_ingredients_load_error
            else -> R.string.kitchen_ingredients_load_error_connection
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        filterIngredients(query)
    }

    private fun filterIngredients(query: String) {
        val currentState = _ingredientsState.value
        if (currentState is IngredientState.Success) {
            val allIngredients = currentState.ingredients

            if (query.isBlank()) {
                _filteredIngredientsState.value = IngredientState.Success(allIngredients)
            } else {
                val filtered = allIngredients.filter { ingredient ->
                    recipeTexts.texts.value.matchesIngredient(query, ingredient.strIngredient) ||
                            ingredient.strDescription?.contains(query, ignoreCase = true) == true
                }
                _filteredIngredientsState.value = IngredientState.Success(filtered)
            }
        }
    }

    fun clearSearch() {
        _searchQuery.value = ""
        val currentState = _ingredientsState.value
        if (currentState is IngredientState.Success) {
            _filteredIngredientsState.value = currentState
        }
    }


    fun updateIngredientInBasket(ingredient: IngredientResponse) {
        val name = ingredient.strIngredient ?: return
        val key = IngredientMatcher.normalize(name)
        viewModelScope.launch {
            if (key in pantryKeys) {
                removeFromPantry(key)
            } else {
                addToPantry(name, ingredient.idResponse, ingredient.strDescription)
            }
        }
    }

    fun removeFromBasket(key: String) {
        viewModelScope.launch { removeFromPantry(key) }
    }

    fun clearBasket() {
        viewModelScope.launch { clearPantry() }
    }

    suspend fun undoClear(items: List<PantryItem>) = clearPantry.undo(items)

    fun setExpiry(key: String, date: LocalDate?) {
        viewModelScope.launch { setPantryExpiry(key, date) }
    }

    fun isIngredientInBasket(ingredient: IngredientResponse): Boolean {
        val name = ingredient.strIngredient ?: return false
        return IngredientMatcher.normalize(name) in pantryKeys
    }

    fun getSelectedIngredientNames(): List<String> = _basketItems.value.map { it.name }
}

sealed class IngredientState {
    data object Loading : IngredientState()
    data class Success(val ingredients: List<IngredientResponse>) : IngredientState()
    data class Error(val message: UiText) : IngredientState()
}
