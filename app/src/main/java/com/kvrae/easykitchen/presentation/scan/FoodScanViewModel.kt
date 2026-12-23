package com.kvrae.easykitchen.presentation.scan

import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.utils.UiText
import com.kvrae.easykitchen.utils.aiErrorText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.domain.model.AiException
import com.kvrae.easykitchen.domain.model.AiProblem
import com.kvrae.easykitchen.domain.model.ScanCandidate
import com.kvrae.easykitchen.domain.model.ScanSource
import com.kvrae.easykitchen.domain.usecases.MoveBoughtToPantryUseCase
import com.kvrae.easykitchen.domain.usecases.ObservePantryUseCase
import com.kvrae.easykitchen.domain.usecases.PrepareScanCandidatesUseCase
import com.kvrae.easykitchen.domain.usecases.ScanFoodUseCase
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
    /** [canRetry]: resending the same photo could help (network/quota), unlike "no food found". */
    data class Error(val message: UiText, val canRetry: Boolean = true) : ScanState
    data class Added(val count: Int) : ScanState
}

class FoodScanViewModel(
    private val scanFood: ScanFoodUseCase,
    private val prepareCandidates: PrepareScanCandidatesUseCase,
    private val observePantry: ObservePantryUseCase,
    private val moveBoughtToPantry: MoveBoughtToPantryUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow<ScanState>(ScanState.Idle)
    val state: StateFlow<ScanState> = _state.asStateFlow()

    private var lastImage: ByteArray? = null
    private var lastKnown: List<String> = emptyList()
    private var lastSource: ScanSource = ScanSource.FRIDGE

    fun analyze(jpeg: ByteArray, source: ScanSource, knownIngredients: List<String>) {
        if (_state.value == ScanState.Analyzing) return
        lastImage = jpeg
        lastKnown = knownIngredients
        lastSource = source
        _state.value = ScanState.Analyzing
        viewModelScope.launch {
            _state.value = scanFood(jpeg, source).fold(
                onSuccess = { detected ->
                    val pantry = observePantry().first().map { it.name }
                    val candidates = prepareCandidates(detected, knownIngredients, pantry)
                    if (candidates.isEmpty()) ScanState.Error(UiText.Res(R.string.kitchen_scan_no_food), canRetry = false)
                    else ScanState.Review(candidates)
                },
                onFailure = {
                    val problem = (it as? AiException)?.problem
                    ScanState.Error(
                        aiErrorText(it, limitReached = R.plurals.kitchen_scan_limit_reached),
                        canRetry = problem != AiProblem.DEVICE_LIMIT && problem != AiProblem.SHARED_LIMIT
                    )
                }
            )
        }
    }

    /** Retries the same photo (no new picture needed). */
    fun retry() {
        lastImage?.let { analyze(it, lastSource, lastKnown) }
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

    fun reset() {
        lastImage = null
        _state.value = ScanState.Idle
    }
}
