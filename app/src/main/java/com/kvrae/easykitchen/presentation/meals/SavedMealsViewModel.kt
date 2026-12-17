package com.kvrae.easykitchen.presentation.meals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.data.local.entity.SavedMeal
import com.kvrae.easykitchen.domain.usecases.ClearSavedMealsUseCase
import com.kvrae.easykitchen.domain.usecases.DeleteSavedMealUseCase
import com.kvrae.easykitchen.domain.usecases.GetSavedMealsUseCase
import com.kvrae.easykitchen.domain.usecases.SaveMealUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class SavedMealsViewModel(
    private val getSavedMealsUseCase: GetSavedMealsUseCase,
    private val deleteSavedMealUseCase: DeleteSavedMealUseCase,
    private val clearSavedMealsUseCase: ClearSavedMealsUseCase,
    private val saveMealUseCase: SaveMealUseCase,
) : ViewModel() {

    private val _savedMeals = MutableStateFlow<List<SavedMeal>>(emptyList())
    val savedMeals: StateFlow<List<SavedMeal>> = _savedMeals

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _savedMeals.value = getSavedMealsUseCase()
        }
    }

    /** [onDone] runs once the database is updated, so other screens can reload. */
    fun remove(id: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            deleteSavedMealUseCase(id)
            _savedMeals.value = getSavedMealsUseCase()
            onDone()
        }
    }

    /** Puts back a recipe removed by mistake (the Undo on the saved screen). */
    fun restore(meal: SavedMeal, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            saveMealUseCase(meal.copy(idTable = 0))
            _savedMeals.value = getSavedMealsUseCase()
            onDone()
        }
    }

    fun clearAll() {
        viewModelScope.launch {
            clearSavedMealsUseCase()
            refresh()
        }
    }
}
