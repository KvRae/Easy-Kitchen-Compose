package com.kvrae.easykitchen.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.utils.UiText
import com.kvrae.easykitchen.data.remote.dto.CategoryResponse
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.domain.model.UserLocation
import com.kvrae.easykitchen.domain.usecases.FilterMealsByAreaUseCase
import com.kvrae.easykitchen.domain.usecases.GetCategoryUseCase
import com.kvrae.easykitchen.domain.usecases.GetMealsUseCase
import com.kvrae.easykitchen.domain.usecases.GetUserLocationUseCase
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.stateIn
import com.kvrae.easykitchen.domain.usecases.CheckMealDietUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveDietProfileUseCase
import com.kvrae.easykitchen.domain.usecases.isCompatible
import kotlinx.coroutines.launch
import kotlin.math.min
import com.kvrae.easykitchen.domain.usecases.ComputeCookingStatsUseCase
import com.kvrae.easykitchen.domain.usecases.MatchMealsToPantryUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveCookLogUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveMealPlanUseCase
import com.kvrae.easykitchen.domain.usecases.ObservePantryUseCase
import com.kvrae.easykitchen.domain.util.DateProvider
import java.time.LocalDate

class HomeViewModel(
    private val mealsUseCase: GetMealsUseCase,
    private val categoryUseCase: GetCategoryUseCase,
    private val getUserLocationUseCase: GetUserLocationUseCase,
    private val filterMealsByAreaUseCase: FilterMealsByAreaUseCase,
    observeDietProfile: ObserveDietProfileUseCase,
    private val checkMealDiet: CheckMealDietUseCase,
    observeMealPlan: ObserveMealPlanUseCase,
    observePantry: ObservePantryUseCase,
    observeCookLog: ObserveCookLogUseCase,
    computeCookingStats: ComputeCookingStatsUseCase,
    matchMealsToPantry: MatchMealsToPantryUseCase,
    dateProvider: DateProvider,
) : ViewModel() {

    private val today: LocalDate = LocalDate.parse(dateProvider.todayKey())

    /** Unfiltered result of the last load; [homeState] applies the diet profile on top. */
    private val _homeState = MutableStateFlow<HomeState>(HomeState.Loading)

    /** Home content with recipes that don't fit the diet profile left out (all sections, featured included). */
    val homeState: StateFlow<HomeState> = combine(_homeState, observeDietProfile()) { state, profile ->
        if (state is HomeState.Success && profile.isActive) {
            state.copy(meals = state.meals.filter { checkMealDiet.isCompatible(it, profile) })
        } else state
    }
        // Keyword checks over every recipe: keep them off the main thread.
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, HomeState.Loading)

    /**
     * Today's plan, streak, pantry status and pantry-based picks. Matching recipes against the
     * pantry is CPU work, so it runs off the main thread like the diet filter.
     */
    val dashboard: StateFlow<HomeDashboard> = combine(
        observeMealPlan(today, today),
        observeCookLog(),
        observePantry(),
        homeState,
        observeDietProfile(),
    ) { plan, logs, pantry, state, profile ->
        val meals = (state as? HomeState.Success)?.meals.orEmpty()
        val useSoon = HomeDashboard.useSoon(pantry, today)
        val matches = if (pantry.isEmpty() || meals.isEmpty()) null
        else matchMealsToPantry(meals, pantry.map { it.name })
        HomeDashboard(
            todayPlan = plan,
            stats = computeCookingStats(logs, today),
            pantryCount = pantry.size,
            useSoon = useSoon,
            pantryPicks = matches?.let { HomeDashboard.pantryPicks(it, useSoon) }.orEmpty(),
            cookAgain = HomeDashboard.cookAgain(logs, meals),
            dietProfile = profile,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeDashboard())

    private val _userLocation = MutableStateFlow<UserLocation?>(null)
    val userLocation: StateFlow<UserLocation?> = _userLocation

    private val _lastViewedMealId = MutableStateFlow<String?>(null)
    val lastViewedMealId: StateFlow<String?> = _lastViewedMealId

    private var isDataLoaded = false

    init {
        getData()
    }

    fun getData(forceRefresh: Boolean = false) {
        _homeState.value = HomeState.Loading
        viewModelScope.launch {
            try {
                val categoryResult = async { categoryUseCase() }.await()
                val mealResult = async { mealsUseCase() }.await()
                val locationResult = async { getUserLocationUseCase() }.await()

                // Store user location
                locationResult.getOrNull()?.let {
                    _userLocation.value = it
                }

                _homeState.value = when {
                    categoryResult.isSuccess && mealResult.isSuccess -> {
                        val categories = categoryResult.getOrNull() ?: emptyList()
                        val meals = mealResult.getOrNull() ?: emptyList()

                        // Check if data is actually empty
                        if (categories.isEmpty() && meals.isEmpty()) {
                            HomeState.Error(UiText.Res(R.string.shell_error_no_recipes))
                        } else {
                            isDataLoaded = true
                            HomeState.Success(meals, categories)
                        }
                    }

                    categoryResult.isFailure && mealResult.isFailure -> {
                        // Both failed - likely network or server issue
                        val error = categoryResult.exceptionOrNull() ?: mealResult.exceptionOrNull()
                        val message = when {
                            error?.message?.contains("timeout", ignoreCase = true) == true ->
                                UiText.Res(R.string.shell_error_timeout)

                            error?.message?.contains(
                                "Unable to resolve host",
                                ignoreCase = true
                            ) == true ->
                                UiText.Res(R.string.shell_error_no_internet)

                            error?.message?.contains("500", ignoreCase = true) == true ->
                                UiText.Res(R.string.shell_error_server)

                            else ->
                                UiText.Res(R.string.shell_error_load_recipes_connection)
                        }
                        if (isDataLoaded) _homeState.value else HomeState.Error(message)
                    }

                    categoryResult.isFailure || mealResult.isFailure -> {
                        // One failed - try to show partial data
                        val categories = categoryResult.getOrNull() ?: emptyList()
                        val meals = mealResult.getOrNull() ?: emptyList()

                        if (categories.isNotEmpty() || meals.isNotEmpty()) {
                            isDataLoaded = true
                            HomeState.Success(meals, categories)
                        } else {
                            if (isDataLoaded) _homeState.value else HomeState.Error(UiText.Res(R.string.shell_error_load_recipes))
                        }
                    }

                    else -> {
                        if (isDataLoaded) _homeState.value else HomeState.Error(UiText.Res(R.string.shell_error_load_content))
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("HomeViewModel", "Error loading data", e)
                _homeState.value = if (isDataLoaded) {
                    _homeState.value
                } else {
                    HomeState.Error(UiText.Res(R.string.shell_error_unexpected))
                }
            }
        }
    }

    fun getMealsByLocation(meals: List<MealResponse>): List<MealResponse> {
        val location = _userLocation.value ?: return emptyList()
        val area = location.cuisineArea
        if (area.isBlank() || area.equals("Unknown", ignoreCase = true)) {
            return emptyList()
        }
        return filterMealsByAreaUseCase(meals, area)
    }

    fun onMealViewed(mealId: String?) {
        if (!mealId.isNullOrBlank()) {
            _lastViewedMealId.value = mealId
        }
    }

    fun getFeaturedMeal(meals: List<MealResponse>): MealResponse? {
        val lastId = _lastViewedMealId.value ?: return null
        return meals.firstOrNull { it.idResponse == lastId }
    }

    fun getLocationSection(meals: List<MealResponse>): Pair<UiText, List<MealResponse>> {
        val location = _userLocation.value
        val area = location?.cuisineArea.orEmpty()
        val areaMeals = getMealsByLocation(meals)

        if (areaMeals.isNotEmpty()) {
            val title = if (area.isNotBlank()) {
                UiText.Res(R.string.shell_based_on_location_area, area)
            } else {
                UiText.Res(R.string.shell_based_on_location)
            }
            return title to areaMeals
        }

        val fallbackMeals = getPopularOrSeasonalMeals(meals)
        return UiText.Res(R.string.shell_popular_picks) to fallbackMeals
    }

    fun getMealsByTimeOfDay(meals: List<MealResponse>): Pair<UiText, List<MealResponse>> {
        val timeOfDay = getCurrentTimeOfDay()
        val categories = getCategoriesForTimeOfDay(timeOfDay)

        val filteredMeals = meals.filter { meal ->
            categories.any { category ->
                meal.strCategory.equals(category, ignoreCase = true)
            }
        }.take(10)

        // timeOfDay is an internal key (it also picks the API categories); the title is translated.
        val title = UiText.Res(
            when (timeOfDay) {
                "Breakfast" -> R.string.shell_ideas_breakfast
                "Lunch" -> R.string.shell_ideas_lunch
                "Dinner" -> R.string.shell_ideas_dinner
                else -> R.string.shell_ideas_late_night
            }
        )
        return title to filteredMeals
    }

    private fun getCurrentTimeOfDay(): String {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        return when {
            hour in 5..10 -> "Breakfast"
            hour in 11..15 -> "Lunch"
            hour in 16..20 -> "Dinner"
            else -> "Late Night"
        }
    }

    private fun getCategoriesForTimeOfDay(timeOfDay: String): List<String> {
        return when (timeOfDay) {
            "Breakfast" -> listOf("Breakfast", "Dessert", "Starter")
            "Lunch" -> listOf("Pasta", "Chicken", "Beef", "Lamb", "Pork")
            "Dinner" -> listOf("Miscellaneous", "Seafood", "Vegetarian", "Vegan", "Side")
            "Late Night" -> listOf("Dessert", "Starter", "Side")
            else -> listOf("Breakfast")
        }
    }

    private fun getPopularOrSeasonalMeals(meals: List<MealResponse>): List<MealResponse> {
        if (meals.isEmpty()) return emptyList()
        val mealsByCategory = meals.groupBy { it.strCategory.orEmpty() }
        val sortedCategories = mealsByCategory.entries
            .sortedByDescending { it.value.size }
            .map { it.key }
        val selected = mutableListOf<MealResponse>()
        for (category in sortedCategories) {
            if (selected.size >= 10) break
            selected += mealsByCategory[category]
                .orEmpty()
                .take(maxOf(1, min(3, 10 - selected.size)))
        }
        return selected.take(min(10, selected.size))
    }
}

sealed class HomeState{
    data object Loading : HomeState()
    data class Success(
        val meals: List<MealResponse>,
        val categories: List<CategoryResponse>
    ) : HomeState()
    data class Error(val message: UiText) : HomeState()
}
