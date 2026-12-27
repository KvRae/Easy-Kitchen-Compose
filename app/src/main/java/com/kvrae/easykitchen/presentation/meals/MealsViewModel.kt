package com.kvrae.easykitchen.presentation.meals

import java.util.Locale
import java.text.Collator
import com.kvrae.easykitchen.domain.model.RecipeTexts
import com.kvrae.easykitchen.data.repository.RecipeTextsRepository
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.local.entity.toSavedMeal
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.data.remote.dto.asDto
import com.kvrae.easykitchen.domain.model.FilterOptions
import com.kvrae.easykitchen.domain.model.MealFilter
import com.kvrae.easykitchen.domain.model.SortOption
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.usecases.CheckMealDietUseCase
import com.kvrae.easykitchen.domain.usecases.DeleteSavedMealUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveDietProfileUseCase
import com.kvrae.easykitchen.domain.usecases.isCompatible
import com.kvrae.easykitchen.domain.usecases.GetMealsUseCase
import com.kvrae.easykitchen.domain.usecases.GetSavedMealsUseCase
import com.kvrae.easykitchen.domain.usecases.SaveMealUseCase
import com.kvrae.easykitchen.utils.UiText
import com.kvrae.easykitchen.presentation.miscellaneous.kit.Refresher
import com.kvrae.easykitchen.utils.getMealCategoryByTime
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MealsViewModel(
    private val getMealsUseCase: GetMealsUseCase,
    private val saveMealUseCase: SaveMealUseCase,
    private val deleteSavedMealUseCase: DeleteSavedMealUseCase,
    private val getSavedMealsUseCase: GetSavedMealsUseCase,
    observeDietProfile: ObserveDietProfileUseCase,
    private val checkMealDiet: CheckMealDietUseCase,
    private val recipeTexts: RecipeTextsRepository,
) : ViewModel() {

    private val refresher = Refresher(viewModelScope)
    val isRefreshing: StateFlow<Boolean> = refresher.isRefreshing

    private val _dietProfile = MutableStateFlow(DietProfile())
    val dietProfile: StateFlow<DietProfile> = _dietProfile

    /** Whether the Meals list hides recipes that don't fit the diet profile. */
    private val _dietFilterEnabled = MutableStateFlow(true)
    val dietFilterEnabled: StateFlow<Boolean> = _dietFilterEnabled

    /** How many recipes the diet filter is currently hiding. */
    private val _hiddenByDiet = MutableStateFlow(0)
    val hiddenByDiet: StateFlow<Int> = _hiddenByDiet

    /** Diet compatibility per meal id, computed once per profile (keyword checks over ~20 ingredients). */
    @Volatile
    private var compatibilityCache: Pair<DietProfile, MutableMap<String, Boolean>> =
        DietProfile() to java.util.concurrent.ConcurrentHashMap()

    private fun fitsDiet(meal: MealResponse): Boolean {
        val profile = _dietProfile.value
        if (!profile.isActive) return true
        if (compatibilityCache.first != profile) compatibilityCache = profile to java.util.concurrent.ConcurrentHashMap()
        val key = meal.idResponse ?: return checkMealDiet.isCompatible(meal, profile)
        return compatibilityCache.second.getOrPut(key) { checkMealDiet.isCompatible(meal, profile) }
    }

    fun setDietFilterEnabled(enabled: Boolean) {
        _dietFilterEnabled.value = enabled
        applyFilter(_currentFilter.value)
    }

    private val _mealState = MutableStateFlow<MealState>(MealState.Loading)
    val mealState : StateFlow<MealState> = _mealState

    private val _meals = MutableStateFlow<List<MealResponse>>(emptyList())
    val meals: StateFlow<List<MealResponse>> = _meals

    private val _filteredMeals = MutableStateFlow<List<MealResponse>>(emptyList())
    val filteredMeals: StateFlow<List<MealResponse>> = _filteredMeals

    private val _currentFilter = MutableStateFlow(MealFilter())
    val currentFilter: StateFlow<MealFilter> = _currentFilter

    private val _filterOptions = MutableStateFlow(FilterOptions())
    val filterOptions: StateFlow<FilterOptions> = _filterOptions

    private val _mealsByTime = MutableStateFlow<List<MealResponse>>(emptyList())
    val mealsByTime: StateFlow<List<MealResponse>> = _mealsByTime

    var searchQuery = mutableStateOf("")

    private val _searchResults = MutableStateFlow<List<MealResponse>>(emptyList())
    val searchResults: StateFlow<List<MealResponse>> = _searchResults

    private val _savedMealIds = MutableStateFlow<Set<String>>(emptySet())
    val savedMealIds: StateFlow<Set<String>> = _savedMealIds

    // Declared before init, which starts the first load
    private var loadJob: Job? = null

    init {
        fetchMeals()
        refreshSavedMeals()
        // Names sort and match differently in each language
        viewModelScope.launch { recipeTexts.texts.collect { applyFilter(_currentFilter.value) } }
        viewModelScope.launch {
            observeDietProfile().collect { profile ->
                _dietProfile.value = profile
                applyFilter(_currentFilter.value)
            }
        }
    }

    /** Reloads saved ids, e.g. after the saved screen changed them. */
    fun refreshSavedMeals() {
        viewModelScope.launch {
            val saved = getSavedMealsUseCase()
            _savedMealIds.value = saved.mapNotNull { it.id }.toSet()
        }
    }

    /** Pull to refresh. Joins a load that is already running, e.g. while the server wakes up. */
    fun refresh() = refresher.refresh { load() }

    /** Asks the server for the recipes and returns when they are here. */
    suspend fun load() {
        fetchMeals()
        loadJob?.join()
    }

    /** Loads recipes. Recipes already on screen stay there while the server is asked for newer ones. */
    fun fetchMeals() {
        // Several screens ask for this; one request is enough, especially while the server wakes up
        if (loadJob?.isActive == true) return
        if (_meals.value.isEmpty()) _mealState.value = MealState.Loading
        loadJob = viewModelScope.launch {
            getMealsUseCase.observe().collect { result ->
                result.fold(
                    onSuccess = { data ->
                        _meals.value = data
                        updateFilterOptions(data)
                        if (data.isEmpty()) showNoResults() else applyFilter(_currentFilter.value)
                    },
                    onFailure = { error ->
                        if (_meals.value.isEmpty()) {
                            _mealState.value = MealState.Error(
                                error.message?.let { UiText.Raw(it) } ?: UiText.Res(R.string.recipes_error_load)
                            )
                        }
                    }
                )
            }
        }
    }

    private fun showNoResults() {
        _filteredMeals.value = emptyList()
        _mealState.value = MealState.Error(UiText.Res(R.string.recipes_error_no_filter_results))
    }

    fun updateSearchQuery(query: String) {
        viewModelScope.launch {
            _currentFilter.value = _currentFilter.value.copy(searchQuery = query)
            applyFilter(_currentFilter.value)
        }
    }

    fun applyFilter(filter: MealFilter) {
        viewModelScope.launch {
            _currentFilter.value = filter
            val texts = recipeTexts.texts.value
            var filtered = _meals.value
            // Nothing to filter yet: keep showing the loading or error state
            if (filtered.isEmpty()) return@launch

            // Apply search query filter
            if (filter.searchQuery.isNotBlank()) {
                filtered = filtered.filter { meal ->
                    texts.matchesMeal(filter.searchQuery, meal.strMeal, meal.strArea, meal.strCategory)
                }
            }

            if (filter.communityOnly) filtered = filtered.filter { it.credit?.author != null }

            // Apply category filter
            if (filter.categories.isNotEmpty()) {
                filtered = filtered.filter { meal ->
                    meal.strCategory in filter.categories
                }
            }

            // Apply area filter
            if (filter.areas.isNotEmpty()) {
                filtered = filtered.filter { meal ->
                    meal.strArea in filter.areas
                }
            }

            // Apply diet profile
            if (_dietFilterEnabled.value && _dietProfile.value.isActive) {
                val before = filtered.size
                // Keyword checks over every recipe: keep them off the main thread.
                val list = filtered
                filtered = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                    list.filter { fitsDiet(it) }
                }
                _hiddenByDiet.value = before - filtered.size
            } else {
                _hiddenByDiet.value = 0
            }

            // Apply sorting
            filtered = when (filter.sortBy) {
                SortOption.NAME_ASC -> filtered.sortedByText(texts) { texts.meal(it.strMeal) }
                SortOption.NAME_DESC -> filtered.sortedByText(texts) { texts.meal(it.strMeal) }.asReversed()
                SortOption.CATEGORY -> filtered.sortedByText(texts) { texts.category(it.strCategory) }
                SortOption.AREA -> filtered.sortedByText(texts) { texts.area(it.strArea) }
            }

            if (filtered.isEmpty()) {
                showNoResults()
            } else {
                _filteredMeals.value = filtered
                _mealState.value = MealState.Success(filtered)
            }
        }
    }

    /** Alphabetical order of the app's language, so É sorts with E. English keeps the plain order it always had. */
    private suspend fun List<MealResponse>.sortedByText(texts: RecipeTexts, text: (MealResponse) -> String): List<MealResponse> {
        if (texts.isEnglish) return sortedBy(text)
        val list = this
        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            val collator = Collator.getInstance(Locale.forLanguageTag(texts.language))
            list.map { it to collator.getCollationKey(text(it)) }.sortedBy { it.second }.map { it.first }
        }
    }

    fun clearFilters() {
        viewModelScope.launch {
            applyFilter(MealFilter())
        }
    }

    private fun updateFilterOptions(meals: List<MealResponse>) {
        val categories = meals.mapNotNull { it.strCategory }.distinct().sorted()
        val areas = meals.mapNotNull { it.strArea }.distinct().sorted()
        _filterOptions.value = FilterOptions(
            availableCategories = categories,
            availableAreas = areas,
            hasCommunityRecipes = meals.any { it.credit?.author != null }
        )
    }

    fun findMealById(mealId: String?): MealResponse? {
        return meals.value.find { it.idResponse == mealId }
    }

    private fun filterMealsByTime() {
        viewModelScope.launch {
            _mealsByTime.emit(meals.value.filter { it.asDto().category == getMealCategoryByTime() })
        }
    }

    fun hasActiveFilters(): Boolean {
        val filter = _currentFilter.value
        return filter.searchQuery.isNotBlank() ||
                filter.categories.isNotEmpty() ||
                filter.areas.isNotEmpty() ||
                filter.communityOnly ||
                filter.sortBy != SortOption.NAME_ASC
    }

    fun searchMeals(query: String) {
        searchQuery.value = query
        viewModelScope.launch {
            _searchResults.value = if (query.isBlank()) {
                meals.value
            } else {
                meals.value.filter { meal ->
                    recipeTexts.texts.value.matchesMeal(query, meal.strMeal, meal.strArea, meal.strCategory)
                }
            }
        }
    }

    fun isSaved(mealId: String?): Boolean {
        return mealId != null && _savedMealIds.value.contains(mealId)
    }

    fun toggleFavorite(meal: MealResponse) {
        val id = meal.idResponse ?: return
        viewModelScope.launch {
            if (isSaved(id)) {
                deleteSavedMealUseCase(id)
            } else {
                saveMealUseCase(meal.toSavedMeal())
            }
            refreshSavedMeals()
        }
    }
}

sealed class MealState {
    data object Loading: MealState()
    data class Success(val data : List<MealResponse>): MealState()
    data class Error(val message: UiText): MealState()
}