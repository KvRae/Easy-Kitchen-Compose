package com.kvrae.easykitchen.presentation.nutrition

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.data.repository.RecipeInfoRepository
import com.kvrae.easykitchen.domain.model.MealSuggestions
import com.kvrae.easykitchen.domain.usecases.CalculateDailyNeedsUseCase
import com.kvrae.easykitchen.domain.usecases.FoodPreferences
import com.kvrae.easykitchen.domain.usecases.GetMealsUseCase
import com.kvrae.easykitchen.domain.usecases.GetSavedMealsUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveBodyProfileUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveCookLogUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveDietProfileUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveFoodLogUseCase
import com.kvrae.easykitchen.domain.usecases.SuggestMealsUseCase
import com.kvrae.easykitchen.domain.util.DateProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

/** Recipes for the next meal. Null until the user has worked out their needs and the recipes are loaded. */
@OptIn(ExperimentalCoroutinesApi::class)
class MealSuggestionsViewModel(
    private val getMeals: GetMealsUseCase,
    private val recipeInfos: RecipeInfoRepository,
    private val observeFood: ObserveFoodLogUseCase,
    private val observeProfile: ObserveBodyProfileUseCase,
    private val observeDiet: ObserveDietProfileUseCase,
    private val observeCooked: ObserveCookLogUseCase,
    private val getSavedMeals: GetSavedMealsUseCase,
    private val calculateNeeds: CalculateDailyNeedsUseCase,
    private val suggest: SuggestMealsUseCase,
    private val dateProvider: DateProvider,
    private val hour: () -> Int = { LocalTime.now().hour },
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private data class Moment(val today: LocalDate, val hour: Int, val savedIds: Set<String>)

    private val moment = MutableStateFlow<Moment?>(null)

    val suggestions: StateFlow<MealSuggestions?> = moment.filterNotNull().flatMapLatest { now ->
        val recipes = combine(getMeals.observe().mapNotNull { it.getOrNull() }, recipeInfos.observeAll(), ::Pair)
        val preferences = combine(observeDiet(), observeCooked()) { diet, cooked -> FoodPreferences(diet, cooked, now.savedIds) }
        val food = observeFood(now.today.minusDays(SuggestMealsUseCase.RECENT_DAYS - 1), now.today)
        combine(recipes, preferences, food, observeProfile()) { (meals, infos), liked, eaten, profile ->
            val needs = profile?.let { calculateNeeds(it, now.today.year) } ?: return@combine null
            suggest(meals, infos, needs.targets, profile.goal, liked, eaten, now.today, now.hour)
        }
    }.flowOn(dispatcher).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** The day, the hour and the saved recipes may have changed since the last time. */
    fun onShown() {
        viewModelScope.launch {
            moment.value = Moment(LocalDate.parse(dateProvider.todayKey()), hour(), getSavedMeals().mapNotNull { it.id }.toSet())
        }
    }
}
