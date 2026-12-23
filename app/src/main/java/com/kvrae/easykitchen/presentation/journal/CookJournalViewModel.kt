package com.kvrae.easykitchen.presentation.journal

import com.kvrae.easykitchen.domain.model.EatingTime
import com.kvrae.easykitchen.domain.usecases.LogFoodUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveRecipeInfoUseCase
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.utils.UiText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.data.local.entity.CookLog
import com.kvrae.easykitchen.data.remote.dto.MealDetail
import com.kvrae.easykitchen.domain.model.CookingStats
import com.kvrae.easykitchen.domain.model.RecipeCookHistory
import com.kvrae.easykitchen.domain.usecases.ComputeCookingStatsUseCase
import com.kvrae.easykitchen.domain.usecases.DeleteCookLogUseCase
import com.kvrae.easykitchen.domain.usecases.LogCookedMealUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveCookLogUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveRecipeCookHistoryUseCase
import com.kvrae.easykitchen.domain.util.DateProvider
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class CookJournalViewModel(
    private val observeCookLog: ObserveCookLogUseCase,
    private val logCookedMeal: LogCookedMealUseCase,
    private val deleteCookLog: DeleteCookLogUseCase,
    private val observeRecipeHistory: ObserveRecipeCookHistoryUseCase,
    private val computeStats: ComputeCookingStatsUseCase,
    private val dateProvider: DateProvider,
    private val observeRecipeInfo: ObserveRecipeInfoUseCase,
    private val logFood: LogFoodUseCase,
) : ViewModel() {

    val today: LocalDate get() = LocalDate.parse(dateProvider.todayKey())

    val logs: StateFlow<List<CookLog>> = observeCookLog()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val stats: StateFlow<CookingStats> = observeCookLog()
        .map { computeStats(it, today) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CookingStats())

    private val _messages = Channel<UiText>(Channel.BUFFERED)
    val messages: Flow<UiText> = _messages.receiveAsFlow()

    fun historyFor(mealId: String): Flow<RecipeCookHistory> = observeRecipeHistory(mealId)

    /** Null when the recipe's calories aren't known. */
    fun caloriesPerServing(meal: MealDetail): Flow<Int?> = observeRecipeInfo(meal).map { it?.caloriesPerServing?.takeIf { kcal -> kcal > 0 } }

    /** [servingsEaten] also go in the food log, if the recipe's calories are known. */
    fun log(meal: MealDetail, cookedOn: LocalDate, rating: Int?, note: String?, servingsEaten: Double = 0.0, time: EatingTime = EatingTime.DINNER) {
        if (meal.id.isNullOrBlank()) return
        viewModelScope.launch {
            logCookedMeal(meal, cookedOn, rating, note)
            if (servingsEaten > 0) caloriesPerServing(meal).first()?.let { calories ->
                logFood.recipe(meal, servingsEaten, calories, cookedOn, time)
            }
            val stats = computeStatsNow()
            _messages.send(
                if (stats.currentStreak > 1) UiText.Plural(R.plurals.kitchen_journal_logged_streak, stats.currentStreak)
                else UiText.Res(R.string.kitchen_journal_logged)
            )
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch { deleteCookLog(id) }
    }

    suspend fun undoDelete(log: CookLog) = deleteCookLog.undo(log)

    private suspend fun computeStatsNow(): CookingStats = computeStats(observeCookLog().first(), today)
}
