package com.kvrae.easykitchen.presentation.cook

import com.kvrae.easykitchen.domain.usecases.ObserveEmailConfirmedUseCase
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.remote.dto.MealDetail
import com.kvrae.easykitchen.domain.model.AiException
import com.kvrae.easykitchen.domain.model.AiProblem
import com.kvrae.easykitchen.domain.model.MessageLimitStatus
import com.kvrae.easykitchen.domain.usecases.AskChefUseCase
import com.kvrae.easykitchen.domain.usecases.BuildChefContextUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveChefLimitUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveDietProfileUseCase
import com.kvrae.easykitchen.domain.usecases.ObservePantryUseCase
import com.kvrae.easykitchen.domain.usecases.RefreshChefLimitUseCase
import com.kvrae.easykitchen.domain.util.CookingQuestionPrompt
import com.kvrae.easykitchen.domain.util.DateProvider
import com.kvrae.easykitchen.utils.UiText
import com.kvrae.easykitchen.utils.aiErrorText
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** One question asked while cooking, and the chef's answer once it arrives. */
data class ChefExchange(
    val id: Int,
    val question: String,
    /** The step (0-based) the cook was on when asking. */
    val stepIndex: Int,
    val answer: String? = null,
    val error: UiText? = null,
    val problem: AiProblem? = null,
) {
    val isPending: Boolean get() = answer == null && error == null
}

/**
 * Questions to the AI chef from cook mode. Each one carries the recipe, the current step and the
 * user's diet, and counts toward the same daily limit as the Chef tab.
 */
class CookChefViewModel(
    private val askChef: AskChefUseCase,
    observeLimit: ObserveChefLimitUseCase,
    private val refreshChefLimit: RefreshChefLimitUseCase,
    observeDietProfile: ObserveDietProfileUseCase,
    observePantry: ObservePantryUseCase,
    private val buildChefContext: BuildChefContextUseCase,
    private val dateProvider: DateProvider,
    observeEmailConfirmed: ObserveEmailConfirmedUseCase,
) : ViewModel() {

    private val aboutMe: StateFlow<String?> = combine(observeDietProfile(), observePantry()) { profile, pantry ->
        buildChefContext(profile, pantry, LocalDate.parse(dateProvider.todayKey()))
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _exchanges = MutableStateFlow<List<ChefExchange>>(emptyList())
    val exchanges: StateFlow<List<ChefExchange>> = _exchanges.asStateFlow()

    val limit: StateFlow<MessageLimitStatus> = observeLimit()

    private var nextId = 1
    private val prompts = mutableMapOf<Int, String>()

    init {
        refreshLimit()
        viewModelScope.launch { observeEmailConfirmed().collect { retryAfterConfirming() } }
    }

    /** Re-reads the quota, e.g. when the sheet opens after using the Chef tab. */
    fun refreshLimit() {
        viewModelScope.launch { refreshChefLimit() }
    }

    fun ask(meal: MealDetail, steps: List<String>, stepIndex: Int, question: String) {
        val text = question.trim()
        if (text.isEmpty() || _exchanges.value.any { it.isPending }) return
        val id = nextId++
        val previous = _exchanges.value.lastOrNull { it.answer != null }
            ?.let { CookingQuestionPrompt.Exchange(it.question, it.answer!!) }
        _exchanges.update { it + ChefExchange(id, text, stepIndex) }

        prompts[id] = CookingQuestionPrompt.build(
            mealName = meal.name.orEmpty(),
            ingredients = meal.ingredients,
            measures = meal.measures,
            steps = steps,
            stepIndex = stepIndex,
            question = text,
            aboutMe = aboutMe.value,
            previous = previous,
        )
        send(id)
    }

    /** Asks the last question again, when it was refused because the email wasn't confirmed. */
    private fun retryAfterConfirming() {
        val last = _exchanges.value.lastOrNull()?.takeIf { it.problem == AiProblem.EMAIL_UNCONFIRMED } ?: return
        update(last.id) { it.copy(error = null, problem = null) }
        send(last.id)
    }

    private fun send(id: Int) {
        val prompt = prompts[id] ?: return
        viewModelScope.launch {
            askChef(prompt).fold(
                onSuccess = { answer -> update(id) { it.copy(answer = answer.trim()) } },
                onFailure = { fail(id, it) }
            )
        }
    }

    private fun fail(id: Int, error: Throwable) = update(id) {
        it.copy(
            error = aiErrorText(error, limitReached = R.plurals.account_chat_limit_reached),
            problem = (error as? AiException)?.problem
        )
    }

    private fun update(id: Int, change: (ChefExchange) -> ChefExchange) {
        _exchanges.update { list -> list.map { if (it.id == id) change(it) else it } }
    }
}
