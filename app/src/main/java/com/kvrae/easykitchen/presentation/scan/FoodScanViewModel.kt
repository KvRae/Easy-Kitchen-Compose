package com.kvrae.easykitchen.presentation.scan

import java.time.LocalTime
import java.time.LocalDate
import com.kvrae.easykitchen.domain.model.EatingTime
import com.kvrae.easykitchen.domain.util.DateProvider
import com.kvrae.easykitchen.domain.usecases.LogFoodUseCase
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.utils.UiText
import com.kvrae.easykitchen.utils.aiErrorText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.domain.model.AiException
import com.kvrae.easykitchen.domain.model.AiProblem
import com.kvrae.easykitchen.domain.model.Nutrition
import com.kvrae.easykitchen.domain.model.ScanCandidate
import com.kvrae.easykitchen.domain.model.ScanSource
import com.kvrae.easykitchen.domain.model.ScannedMeal
import com.kvrae.easykitchen.domain.usecases.MoveBoughtToPantryUseCase
import com.kvrae.easykitchen.domain.usecases.ObservePantryUseCase
import com.kvrae.easykitchen.domain.usecases.PrepareScanCandidatesUseCase
import com.kvrae.easykitchen.domain.usecases.ScanFoodUseCase
import com.kvrae.easykitchen.domain.usecases.ScanMealUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed interface ScanState {
    data object Idle : ScanState
    data object Analyzing : ScanState
    data class Review(val candidates: List<ScanCandidate>) : ScanState {
        val selectedCount get() = candidates.count { it.selected && !it.alreadyInPantry }
    }
    /** The nutrition of a meal. [excluded] holds the positions of foods that weren't eaten or aren't there. */
    data class Meal(
        val meal: ScannedMeal,
        val portion: Double = 1.0,
        val excluded: Set<Int> = emptySet(),
        val time: EatingTime = EatingTime.atHour(LocalTime.now().hour),
    ) : ScanState {
        val total: Nutrition = meal.foods
            .filterIndexed { index, _ -> index !in excluded }
            .fold(Nutrition()) { sum, food -> sum + food.nutrition } * portion
    }
    /** [canRetry]: resending the same photo could help (network/quota), unlike "no food found". */
    data class Error(val message: UiText, val canRetry: Boolean = true, val problem: AiProblem? = null) : ScanState
    data class Added(val count: Int) : ScanState
    /** The meal is in the food log. */
    data object Logged : ScanState
}

class FoodScanViewModel(
    private val scanFood: ScanFoodUseCase,
    private val prepareCandidates: PrepareScanCandidatesUseCase,
    private val observePantry: ObservePantryUseCase,
    private val moveBoughtToPantry: MoveBoughtToPantryUseCase,
    private val scanMeal: ScanMealUseCase,
    private val logFood: LogFoodUseCase,
    private val dateProvider: DateProvider,
) : ViewModel() {

    private val _state = MutableStateFlow<ScanState>(ScanState.Idle)
    val state: StateFlow<ScanState> = _state.asStateFlow()

    private var lastImage: ByteArray? = null
    private var lastKnown: List<String> = emptyList()
    private var lastSource: ScanSource = ScanSource.FRIDGE
    private var lastLanguage: String = "en"

    /** [language] is for the names in a meal, which aren't matched with the app's ingredients. */
    fun analyze(jpeg: ByteArray, source: ScanSource, knownIngredients: List<String>, language: String = "en") {
        if (_state.value == ScanState.Analyzing) return
        lastImage = jpeg
        lastKnown = knownIngredients
        lastSource = source
        lastLanguage = language
        _state.value = ScanState.Analyzing
        viewModelScope.launch {
            _state.value = if (source == ScanSource.MEAL) analyzeMeal(jpeg, language) else scanFood(jpeg, source).fold(
                onSuccess = { detected ->
                    val pantry = observePantry().first().map { it.name }
                    val candidates = prepareCandidates(detected, knownIngredients, pantry)
                    if (candidates.isEmpty()) ScanState.Error(UiText.Res(R.string.kitchen_scan_no_food), canRetry = false)
                    else ScanState.Review(candidates)
                },
                onFailure = ::failure
            )
        }
    }

    private suspend fun analyzeMeal(jpeg: ByteArray, language: String): ScanState = scanMeal(jpeg, language).fold(
        onSuccess = { meal ->
            if (meal.foods.isEmpty()) ScanState.Error(UiText.Res(R.string.kitchen_scan_no_food), canRetry = false)
            else ScanState.Meal(meal)
        },
        onFailure = ::failure
    )

    private fun failure(error: Throwable): ScanState {
        val problem = (error as? AiException)?.problem
        return ScanState.Error(
            aiErrorText(error, limitReached = R.plurals.kitchen_scan_limit_reached),
            canRetry = problem != AiProblem.DEVICE_LIMIT && problem != AiProblem.SHARED_LIMIT,
            problem = problem
        )
    }

    fun setTime(time: EatingTime) {
        val scanned = _state.value as? ScanState.Meal ?: return
        _state.value = scanned.copy(time = time)
    }

    fun setPortion(portion: Double) {
        val meal = _state.value as? ScanState.Meal ?: return
        _state.value = meal.copy(portion = portion)
    }

    fun toggleFood(index: Int) {
        val meal = _state.value as? ScanState.Meal ?: return
        _state.value = meal.copy(excluded = if (index in meal.excluded) meal.excluded - index else meal.excluded + index)
    }

    /** Retries the same photo (no new picture needed). */
    fun retry() {
        lastImage?.let { analyze(it, lastSource, lastKnown, lastLanguage) }
    }

    fun onImageError(message: UiText) {
        _state.value = ScanState.Error(message, canRetry = false)
    }

    fun toggle(name: String) {
        val review = _state.value as? ScanState.Review ?: return
        _state.value = review.copy(candidates = review.candidates.map {
            if (it.name == name && !it.alreadyInPantry) it.copy(selected = !it.selected) else it
        })
    }

    fun addSelected() {
        val review = _state.value as? ScanState.Review ?: return
        val toAdd = review.candidates.filter { it.selected && !it.alreadyInPantry }
        if (toAdd.isEmpty()) return
        viewModelScope.launch {
            // Adds to the pantry and takes the same items off the shopping list, in one transaction.
            moveBoughtToPantry(toAdd.map { it.name })
            _state.value = ScanState.Added(toAdd.size)
        }
    }

    private var isLogging = false

    /** Adds what was eaten of the meal to today. [unnamed] is used when the AI gave no name. */
    fun addMealToDay(unnamed: String) {
        val scanned = _state.value as? ScanState.Meal ?: return
        if (isLogging || scanned.total.calories <= 0) return
        isLogging = true
        viewModelScope.launch {
            logFood.scanned(
                name = scanned.meal.dish.ifBlank { unnamed },
                nutrition = scanned.total,
                date = LocalDate.parse(dateProvider.todayKey()),
                time = scanned.time,
            )
            _state.value = ScanState.Logged
        }
    }

    fun reset() {
        lastImage = null
        _state.value = ScanState.Idle
    }
}
