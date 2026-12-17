package com.kvrae.easykitchen.presentation.cook

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.remote.dto.MealDetail
import com.kvrae.easykitchen.domain.model.CHEF_MESSAGES_PER_DAY
import com.kvrae.easykitchen.domain.model.MessageLimitStatus
import com.kvrae.easykitchen.domain.usecases.BuildChefContextUseCase
import com.kvrae.easykitchen.domain.usecases.GeminiChatUseCase
import com.kvrae.easykitchen.domain.usecases.GetMessageLimitStatusUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveDietProfileUseCase
import com.kvrae.easykitchen.domain.usecases.ObservePantryUseCase
import com.kvrae.easykitchen.domain.usecases.TryConsumeMessageUseCase
import com.kvrae.easykitchen.domain.util.CookingQuestionPrompt
import com.kvrae.easykitchen.domain.util.DateProvider
import com.kvrae.easykitchen.utils.ErrorMessageMapper
import com.kvrae.easykitchen.utils.UiText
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
) {
    val isPending: Boolean get() = answer == null && error == null
}

/**
 * Questions to the AI chef from cook mode. Each one carries the recipe, the current step and the
 * user's diet, and counts toward the same daily limit as the Chef tab.
 */
class CookChefViewModel(
    private val geminiChat: GeminiChatUseCase,
    private val tryConsumeMessage: TryConsumeMessageUseCase,
    private val getMessageLimitStatus: GetMessageLimitStatusUseCase,
    observeDietProfile: ObserveDietProfileUseCase,
    observePantry: ObservePantryUseCase,
    private val buildChefContext: BuildChefContextUseCase,
    private val dateProvider: DateProvider,
) : ViewModel() {

    private val aboutMe: StateFlow<String?> = combine(observeDietProfile(), observePantry()) { profile, pantry ->
        buildChefContext(profile, pantry, LocalDate.parse(dateProvider.todayKey()))
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _exchanges = MutableStateFlow<List<ChefExchange>>(emptyList())
    val exchanges: StateFlow<List<ChefExchange>> = _exchanges.asStateFlow()

    private val _limit = MutableStateFlow<MessageLimitStatus>(
        MessageLimitStatus.Allowed(remaining = CHEF_MESSAGES_PER_DAY, maxPerDay = CHEF_MESSAGES_PER_DAY)
    )
    val limit: StateFlow<MessageLimitStatus> = _limit.asStateFlow()

    private var nextId = 1

    init {
        refreshLimit()
    }

    /** Re-reads the quota, e.g. when the sheet opens after using the Chef tab. */
    fun refreshLimit() {
        viewModelScope.launch { _limit.value = getMessageLimitStatus(CHEF_MESSAGES_PER_DAY) }
    }

    fun ask(meal: MealDetail, steps: List<String>, stepIndex: Int, question: String) {
        val text = question.trim()
        if (text.isEmpty() || _exchanges.value.any { it.isPending }) return
        val id = nextId++
        val previous = _exchanges.value.lastOrNull { it.answer != null }
            ?.let { CookingQuestionPrompt.Exchange(it.question, it.answer!!) }
        _exchanges.update { it + ChefExchange(id, text, stepIndex) }

        viewModelScope.launch {
            val status = tryConsumeMessage(CHEF_MESSAGES_PER_DAY)
            _limit.value = status
            if (status is MessageLimitStatus.LimitReached) {
                finish(id, error = UiText.Plural(R.plurals.account_chat_limit_reached, status.maxPerDay))
                return@launch
            }
            val prompt = CookingQuestionPrompt.build(
                mealName = meal.name.orEmpty(),
                ingredients = meal.ingredients,
                measures = meal.measures,
                steps = steps,
                stepIndex = stepIndex,
                question = text,
                aboutMe = aboutMe.value,
                previous = previous,
            )
            geminiChat(prompt).fold(
                onSuccess = { finish(id, answer = it.trim()) },
                onFailure = { e ->
                    finish(
                        id,
                        error = e.message?.takeIf { it.isNotBlank() }?.let(ErrorMessageMapper::mapErrorMessage)
                            ?: UiText.Res(R.string.account_chat_error_no_answer)
                    )
                }
            )
        }
    }

    private fun finish(id: Int, answer: String? = null, error: UiText? = null) {
        _exchanges.update { list -> list.map { if (it.id == id) it.copy(answer = answer, error = error) else it } }
    }
}
