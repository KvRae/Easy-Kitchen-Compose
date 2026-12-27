package com.kvrae.easykitchen.presentation.scan

import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.channels.Channel
import com.kvrae.easykitchen.domain.usecases.DeleteFoodUseCase
import com.kvrae.easykitchen.data.local.entity.FoodLog
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlinx.coroutines.NonCancellable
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
    /**
     * The nutrition of a meal, which is in the food log as shown unless [total] is nothing.
     * [excluded] holds the positions of foods that weren't eaten or aren't there.
     */
    data class Meal(
        val meal: ScannedMeal,
        val date: LocalDate,
        val portion: Double = 1.0,
        val excluded: Set<Int> = emptySet(),
        val time: EatingTime = EatingTime.atHour(LocalTime.now().hour),
        /** Being estimated again for the dish the user named. */
        val isCorrecting: Boolean = false,
    ) : ScanState {
        /** Without the foods that the user unticked. */
        val eatenFoods = meal.foods.filterIndexed { index, _ -> index !in excluded }
        /** The weight of everything on the photo, before [portion]. */
        val wholeGrams: Double = eatenFoods.sumOf { it.grams }
        val total: Nutrition = eatenFoods
            .fold(Nutrition()) { sum, food -> sum + food.nutrition } * portion
        val isSaved: Boolean get() = total.calories > 0
    }
    /** [canRetry]: resending the same photo could help (network/quota), unlike "no food found". */
    data class Error(val message: UiText, val canRetry: Boolean = true, val problem: AiProblem? = null) : ScanState
    data class Added(val count: Int) : ScanState
}

class FoodScanViewModel(
    private val scanFood: ScanFoodUseCase,
    private val prepareCandidates: PrepareScanCandidatesUseCase,
    private val observePantry: ObservePantryUseCase,
    private val moveBoughtToPantry: MoveBoughtToPantryUseCase,
    private val scanMeal: ScanMealUseCase,
    private val logFood: LogFoodUseCase,
    private val deleteFood: DeleteFoodUseCase,
    private val dateProvider: DateProvider,
) : ViewModel() {

    private val _state = MutableStateFlow<ScanState>(ScanState.Idle)
    val state: StateFlow<ScanState> = _state.asStateFlow()

    private var lastImage: ByteArray? = null
    /** The scanned photo as a JPEG. */
    val photo: ByteArray? get() = lastImage
    private var lastKnown: List<String> = emptyList()
    private var lastSource: ScanSource = ScanSource.FRIDGE
    private var lastLanguage: String = "en"
    private var lastUnnamed: String = ""
    private var lastDish: String = ""

    private val _messages = Channel<UiText>(Channel.BUFFERED)
    val messages: Flow<UiText> = _messages.receiveAsFlow()

    /** The row of the meal on screen. Only used inside [logLock], so that quick changes are saved in order. */
    private var logged: FoodLog? = null
    private val logLock = Mutex()

    /**
     * [language] is for the names in a meal, which aren't matched with the app's ingredients.
     * A meal goes in the food log at once, as [unnamed] when the AI gave no name. [dish] is what the user says it is.
     */
    fun analyze(jpeg: ByteArray, source: ScanSource, knownIngredients: List<String>, language: String = "en", unnamed: String = "", dish: String = "") {
        if (_state.value == ScanState.Analyzing) return
        lastImage = jpeg
        lastKnown = knownIngredients
        lastSource = source
        lastLanguage = language
        lastUnnamed = unnamed
        lastDish = dish.trim()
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
            if (_state.value is ScanState.Meal) {
                logLock.withLock { logged = null }
                saveMeal()
            }
        }
    }

    private suspend fun analyzeMeal(jpeg: ByteArray, language: String): ScanState = scanMeal(jpeg, language, lastDish).fold(
        onSuccess = { meal ->
            if (meal.foods.isEmpty()) ScanState.Error(UiText.Res(R.string.kitchen_scan_no_food), canRetry = false)
            else ScanState.Meal(meal, LocalDate.parse(dateProvider.todayKey()))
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
        changeMeal(scanned.copy(time = time))
    }

    fun setPortion(portion: Double) {
        val meal = _state.value as? ScanState.Meal ?: return
        changeMeal(meal.copy(portion = portion))
    }

    fun toggleFood(index: Int) {
        val meal = _state.value as? ScanState.Meal ?: return
        changeMeal(meal.copy(excluded = if (index in meal.excluded) meal.excluded - index else meal.excluded + index))
    }

    /** Only the name: the amounts stay. */
    fun renameDish(name: String) {
        val scanned = _state.value as? ScanState.Meal ?: return
        if (name.isBlank() || scanned.isCorrecting) return
        changeMeal(scanned.copy(meal = scanned.meal.copy(dish = name.trim())))
    }

    /** Estimates the same photo again as [name], which counts as a scan. The meal stays as it was if that fails. */
    fun correctDish(name: String) {
        val scanned = _state.value as? ScanState.Meal ?: return
        val image = lastImage ?: return
        if (name.isBlank() || scanned.isCorrecting) return
        _state.value = scanned.copy(isCorrecting = true)
        viewModelScope.launch {
            val result = scanMeal(image, lastLanguage, name.trim())
            // Undone, or another photo, while waiting
            val current = (_state.value as? ScanState.Meal)?.takeIf { lastImage === image } ?: return@launch
            val corrected = result.getOrNull()?.takeIf { it.foods.isNotEmpty() }
            if (corrected != null) {
                lastDish = name.trim()
                changeMeal(ScanState.Meal(corrected.copy(dish = corrected.dish.ifBlank { lastDish }), current.date, current.portion, time = current.time))
            } else {
                _state.value = current.copy(isCorrecting = false)
                val error = result.exceptionOrNull()
                _messages.send(if (error == null) UiText.Res(R.string.kitchen_scan_no_food) else aiErrorText(error, limitReached = R.plurals.kitchen_scan_limit_reached))
            }
        }
    }

    /** Retries the same photo (no new picture needed). */
    fun retry() {
        lastImage?.let { analyze(it, lastSource, lastKnown, lastLanguage, lastUnnamed, lastDish) }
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

    private fun changeMeal(meal: ScanState.Meal) {
        _state.value = meal
        viewModelScope.launch { saveMeal() }
    }

    /** Makes the food log the same as the meal on screen, also when the screen is closed meanwhile. */
    private suspend fun saveMeal() = withContext(NonCancellable) {
        logLock.withLock {
            val scanned = _state.value as? ScanState.Meal ?: return@withLock
            if (scanned.isSaved) {
                logged = logFood.scanned(scanned.meal.dish.ifBlank { lastUnnamed }, scanned.total, scanned.date, scanned.time, saved = logged)
            } else {
                removeLogged()
            }
        }
    }

    private suspend fun removeLogged() {
        logged?.let { deleteFood(it.id) }
        logged = null
    }

    /** Takes the meal out of the food log and starts again. */
    fun undoMeal() {
        if (_state.value !is ScanState.Meal) return
        reset()
        viewModelScope.launch { withContext(NonCancellable) { logLock.withLock { removeLogged() } } }
    }

    fun reset() {
        lastImage = null
        _state.value = ScanState.Idle
    }
}
