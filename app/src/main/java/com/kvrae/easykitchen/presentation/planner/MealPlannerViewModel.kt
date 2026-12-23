package com.kvrae.easykitchen.presentation.planner

import com.kvrae.easykitchen.domain.model.RecipeTexts
import android.content.Context
import androidx.lifecycle.ViewModel
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.utils.UiText
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.data.local.entity.PlannedMeal
import com.kvrae.easykitchen.data.remote.dto.MealDetail
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import com.kvrae.easykitchen.data.remote.dto.asMealDetail
import com.kvrae.easykitchen.domain.model.MealSlot
import com.kvrae.easykitchen.domain.model.ShoppingListItem
import com.kvrae.easykitchen.domain.usecases.AddMealToPlanUseCase
import com.kvrae.easykitchen.domain.usecases.BuildShoppingListUseCase
import com.kvrae.easykitchen.domain.usecases.ClearShoppingChecksUseCase
import com.kvrae.easykitchen.domain.usecases.ClearWeekPlanUseCase
import com.kvrae.easykitchen.domain.usecases.CheckMealDietUseCase
import com.kvrae.easykitchen.domain.usecases.GetMealsUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveDietProfileUseCase
import com.kvrae.easykitchen.domain.usecases.isCompatible
import kotlinx.coroutines.flow.first
import com.kvrae.easykitchen.domain.usecases.MoveBoughtToPantryUseCase
import com.kvrae.easykitchen.domain.usecases.ObservePantryUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveShoppingExtrasUseCase
import com.kvrae.easykitchen.domain.usecases.RemoveShoppingExtraUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveMealPlanUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveShoppingCheckedUseCase
import com.kvrae.easykitchen.domain.usecases.RemovePlannedMealUseCase
import com.kvrae.easykitchen.domain.usecases.ToggleShoppingItemUseCase
import com.kvrae.easykitchen.domain.util.DateProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class DayPlan(
    val date: LocalDate,
    val slots: Map<MealSlot, List<PlannedMeal>>,
)

sealed interface RecipePickerState {
    data object Idle : RecipePickerState
    data object Loading : RecipePickerState
    data class Loaded(val meals: List<MealResponse>) : RecipePickerState
    data class Error(val message: UiText) : RecipePickerState
}

@OptIn(ExperimentalCoroutinesApi::class)
class MealPlannerViewModel(
    private val observeMealPlan: ObserveMealPlanUseCase,
    private val addMealToPlan: AddMealToPlanUseCase,
    private val removePlannedMeal: RemovePlannedMealUseCase,
    private val clearWeekPlan: ClearWeekPlanUseCase,
    observeShoppingChecked: ObserveShoppingCheckedUseCase,
    private val toggleShoppingItem: ToggleShoppingItemUseCase,
    private val clearShoppingChecks: ClearShoppingChecksUseCase,
    private val buildShoppingList: BuildShoppingListUseCase,
    private val getMeals: GetMealsUseCase,
    dateProvider: DateProvider,
    observeShoppingExtras: ObserveShoppingExtrasUseCase,
    observePantry: ObservePantryUseCase,
    private val removeShoppingExtra: RemoveShoppingExtraUseCase,
    private val moveBoughtToPantry: MoveBoughtToPantryUseCase,
    private val observeDietProfile: ObserveDietProfileUseCase,
    private val checkMealDiet: CheckMealDietUseCase,
) : ViewModel() {

    val today: LocalDate = LocalDate.parse(dateProvider.todayKey())

    private val _weekStart = MutableStateFlow(today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)))
    val weekStart: StateFlow<LocalDate> = _weekStart.asStateFlow()

    private val weekMeals: Flow<List<PlannedMeal>> = _weekStart.flatMapLatest { start ->
        observeMealPlan(start, start.plusDays(6))
    }

    val week: StateFlow<List<DayPlan>> = combine(_weekStart, weekMeals) { start, meals ->
        val byDate = meals.groupBy { it.date }
        (0L..6L).map { offset ->
            val date = start.plusDays(offset)
            val dayMeals = byDate[date.toString()].orEmpty()
            DayPlan(
                date = date,
                slots = MealSlot.entries.associateWith { slot ->
                    dayMeals.filter { MealSlot.fromName(it.slot) == slot }
                }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val plannedCount: StateFlow<Int> = weekMeals.map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val shoppingList: StateFlow<List<ShoppingListItem>> =
        combine(
            weekMeals,
            observeShoppingChecked(),
            observeShoppingExtras(),
            observePantry(),
        ) { meals, checked, extras, pantry ->
            buildShoppingList(meals, checked, extras, pantry.map { it.name })
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _pickerState = MutableStateFlow<RecipePickerState>(RecipePickerState.Idle)
    val pickerState: StateFlow<RecipePickerState> = _pickerState.asStateFlow()

    private val _messages = Channel<UiText>(Channel.BUFFERED)
    val messages: Flow<UiText> = _messages.receiveAsFlow()

    fun previousWeek() = _weekStart.update { it.minusWeeks(1) }
    fun nextWeek() = _weekStart.update { it.plusWeeks(1) }
    fun currentWeek() {
        _weekStart.value = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }

    fun loadRecipes() {
        if (_pickerState.value is RecipePickerState.Loaded || _pickerState.value is RecipePickerState.Loading) return
        _pickerState.value = RecipePickerState.Loading
        viewModelScope.launch {
            _pickerState.value = getMeals().fold(
                onSuccess = { meals ->
                    val profile = observeDietProfile().first()
                    RecipePickerState.Loaded(
                        meals.filter { !it.idResponse.isNullOrBlank() && checkMealDiet.isCompatible(it, profile) }
                    )
                },
                onFailure = { RecipePickerState.Error(
                        it.message?.let { msg -> UiText.Raw(msg) } ?: UiText.Res(R.string.kitchen_plan_recipes_error)
                    ) }
            )
        }
    }

    fun addMeal(date: LocalDate, slot: MealSlot, meal: MealResponse) = addMeal(date, slot, meal.asMealDetail())

    fun addMeal(date: LocalDate, slot: MealSlot, meal: MealDetail) {
        val id = meal.id
        if (id.isNullOrBlank()) return
        viewModelScope.launch {
            val added = addMealToPlan(
                date = date,
                slot = slot,
                mealId = id,
                name = meal.name.orEmpty(),
                image = meal.image,
                ingredients = meal.ingredients,
                measures = meal.measures,
            )
            _messages.send(
                if (added) UiText.Res(slot.addedRes, date.dayOfWeek.displayName())
                else UiText.Res(R.string.kitchen_plan_already_planned)
            )
        }
    }

    fun removeMeal(id: Long) {
        viewModelScope.launch { removePlannedMeal(id) }
    }

    /** Returns the meals taken out, for [undoClearWeek]. */
    fun clearWeek(): List<PlannedMeal> {
        val start = _weekStart.value
        val removed = week.value.flatMap { it.slots.values.flatten() }
        viewModelScope.launch { clearWeekPlan(start, start.plusDays(6)) }
        return removed
    }

    suspend fun undoClearWeek(meals: List<PlannedMeal>) = clearWeekPlan.undo(meals)

    fun toggleItem(item: ShoppingListItem) {
        viewModelScope.launch { toggleShoppingItem(item.key, !item.isChecked) }
    }

    fun removeExtra(item: ShoppingListItem) {
        viewModelScope.launch { removeShoppingExtra(item.key) }
    }

    /** Puts every checked (bought) item into the pantry and clears it from the list. */
    fun moveCheckedToPantry() {
        val bought = shoppingList.value.filter { it.isChecked }
        if (bought.isEmpty()) return
        viewModelScope.launch {
            moveBoughtToPantry(bought.map { it.name })
            _messages.send(UiText.Plural(R.plurals.kitchen_plan_moved_to_pantry, bought.size))
        }
    }

    fun clearChecks() {
        viewModelScope.launch { clearShoppingChecks() }
    }

    private inline fun MutableStateFlow<LocalDate>.update(transform: (LocalDate) -> LocalDate) {
        value = transform(value)
    }
}

fun DayOfWeek.displayName(): String =
    getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault())

/** "Added to Monday dinner" in a form that reads naturally in each language. */
private val MealSlot.addedRes: Int
    get() = when (this) {
        MealSlot.BREAKFAST -> R.string.kitchen_plan_added_breakfast
        MealSlot.LUNCH -> R.string.kitchen_plan_added_lunch
        MealSlot.DINNER -> R.string.kitchen_plan_added_dinner
    }

/** Plain-text version of the list, for sharing to notes / messaging apps. */
fun List<ShoppingListItem>.toShareText(weekStart: LocalDate, context: Context, texts: RecipeTexts): String = buildString {
    val date = weekStart.format(
        java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM)
            .withLocale(java.util.Locale.getDefault())
    )
    appendLine(context.getString(R.string.kitchen_plan_share_header, date))
    this@toShareText.filter { !it.isChecked && !it.inPantry }.forEach { item ->
        append("• ").append(texts.ingredient(item.name))
        if (item.measures.isNotEmpty()) append(" (").append(item.measures.joinToString(", ") { texts.measure(it) }).append(")")
        appendLine()
    }
}.trimEnd()
