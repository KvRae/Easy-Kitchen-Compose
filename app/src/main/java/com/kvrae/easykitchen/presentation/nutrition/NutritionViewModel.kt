package com.kvrae.easykitchen.presentation.nutrition

import com.kvrae.easykitchen.domain.model.WaterSummary
import com.kvrae.easykitchen.domain.usecases.SummarizeWaterUseCase
import com.kvrae.easykitchen.domain.usecases.LogWaterUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveWaterUseCase
import com.kvrae.easykitchen.domain.model.BodyGoal
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.data.local.entity.FoodLog
import com.kvrae.easykitchen.domain.model.BodyProfile
import com.kvrae.easykitchen.domain.model.NutritionSummary
import com.kvrae.easykitchen.domain.model.NutritionTargets
import com.kvrae.easykitchen.domain.usecases.CalculateDailyNeedsUseCase
import com.kvrae.easykitchen.domain.usecases.DeleteFoodUseCase
import com.kvrae.easykitchen.domain.usecases.LogFoodUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveBodyProfileUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveFoodLogUseCase
import com.kvrae.easykitchen.domain.usecases.SaveBodyProfileUseCase
import com.kvrae.easykitchen.domain.usecases.SummarizeNutritionUseCase
import com.kvrae.easykitchen.domain.util.DateProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

enum class NutritionPeriod { DAY, WEEK, MONTH }

/** The days on screen: the day, week or month that [date] is in. */
data class NutritionRange(val period: NutritionPeriod, val date: LocalDate, val today: LocalDate) {
    val from: LocalDate = when (period) {
        NutritionPeriod.DAY -> date
        NutritionPeriod.WEEK -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        NutritionPeriod.MONTH -> date.withDayOfMonth(1)
    }
    val to: LocalDate = when (period) {
        NutritionPeriod.DAY -> date
        NutritionPeriod.WEEK -> from.plusDays(6)
        NutritionPeriod.MONTH -> date.with(TemporalAdjusters.lastDayOfMonth())
    }
    val canGoForward: Boolean get() = to.isBefore(today)

    fun moved(steps: Long): NutritionRange {
        val moved = when (period) {
            NutritionPeriod.DAY -> date.plusDays(steps)
            NutritionPeriod.WEEK -> date.plusWeeks(steps)
            NutritionPeriod.MONTH -> date.plusMonths(steps)
        }
        return copy(date = minOf(moved, today))
    }
}

data class NutritionUiState(
    val range: NutritionRange,
    val foods: List<FoodLog> = emptyList(),
    val summary: NutritionSummary = NutritionSummary(),
    /** Null until the user has worked out their needs. */
    val targets: NutritionTargets? = null,
    val goal: BodyGoal? = null,
    val water: WaterSummary = WaterSummary(),
    val isLoading: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
class NutritionViewModel(
    private val observeFood: ObserveFoodLogUseCase,
    private val logFood: LogFoodUseCase,
    private val deleteFood: DeleteFoodUseCase,
    observeProfile: ObserveBodyProfileUseCase,
    private val saveBodyProfile: SaveBodyProfileUseCase,
    private val calculateNeeds: CalculateDailyNeedsUseCase,
    private val summarize: SummarizeNutritionUseCase,
    private val observeWater: ObserveWaterUseCase,
    private val logWater: LogWaterUseCase,
    private val summarizeWater: SummarizeWaterUseCase,
    private val dateProvider: DateProvider,
) : ViewModel() {

    private val today: LocalDate get() = LocalDate.parse(dateProvider.todayKey())
    private val range = MutableStateFlow(NutritionRange(NutritionPeriod.DAY, today, today))

    val profile: StateFlow<BodyProfile?> = observeProfile()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val state: StateFlow<NutritionUiState> = range.flatMapLatest { range ->
        combine(observeFood(range.from, range.to), observeWater(range.from, range.to), observeProfile()) { foods, drinks, profile ->
            val needs = profile?.let(::needsOf)
            val targets = needs?.targets
            NutritionUiState(
                range = range,
                foods = foods,
                summary = summarize(foods, range.from, range.to, range.today, targets?.calories),
                targets = targets,
                goal = profile?.goal,
                water = summarizeWater(drinks, range.today, needs?.drinksMl ?: WaterSummary.DEFAULT_TARGET_ML),
                isLoading = false,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NutritionUiState(range.value))

    fun needsOf(profile: BodyProfile) = calculateNeeds(profile, today.year)

    /** Moves on to the new day if midnight has passed since the last time. */
    fun onShown() = range.update { shown ->
        val now = today
        if (shown.today == now) shown
        else shown.copy(today = now, date = if (shown.date == shown.today) now else shown.date)
    }

    fun setPeriod(period: NutritionPeriod) = range.update { it.copy(period = period) }
    fun previous() = range.update { it.moved(-1) }
    fun next() = range.update { it.moved(1) }
    fun openDay(date: LocalDate) = range.update {
        if (date.isAfter(it.today)) it else it.copy(period = NutritionPeriod.DAY, date = date)
    }

    fun add(food: FoodLog) {
        viewModelScope.launch { logFood(food) }
    }

    fun change(food: FoodLog) {
        viewModelScope.launch { logFood.change(food) }
    }

    fun remove(food: FoodLog) {
        viewModelScope.launch { deleteFood(food.id) }
    }

    suspend fun undoRemove(food: FoodLog) = deleteFood.undo(food)

    /** On the day shown. */
    fun addWater(ml: Int) {
        viewModelScope.launch { logWater(ml, range.value.date) }
    }

    fun removeLastWater() {
        viewModelScope.launch { logWater.removeLast(range.value.date) }
    }

    /** Null forgets the details. */
    suspend fun saveProfile(profile: BodyProfile?) = saveBodyProfile(profile)
}
