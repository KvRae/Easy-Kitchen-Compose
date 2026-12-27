package com.kvrae.easykitchen.presentation.chat

import com.kvrae.easykitchen.domain.usecases.ObserveEmailConfirmedUseCase
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.domain.model.AiException
import com.kvrae.easykitchen.domain.model.AiProblem
import com.kvrae.easykitchen.domain.model.MessageLimitStatus
import com.kvrae.easykitchen.domain.usecases.AskChefUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveChefLimitUseCase
import com.kvrae.easykitchen.domain.usecases.RefreshChefLimitUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import com.kvrae.easykitchen.domain.usecases.BuildChefContextUseCase
import com.kvrae.easykitchen.domain.usecases.ObserveDietProfileUseCase
import com.kvrae.easykitchen.domain.usecases.ObservePantryUseCase
import com.kvrae.easykitchen.domain.util.DateProvider
import com.kvrae.easykitchen.utils.UiText
import com.kvrae.easykitchen.utils.aiErrorText
import java.time.LocalDate
import kotlinx.coroutines.launch

class ChatViewModel(
    private val askChef: AskChefUseCase,
    observeLimit: ObserveChefLimitUseCase,
    private val refreshChefLimit: RefreshChefLimitUseCase,
    observeDietProfile: ObserveDietProfileUseCase,
    observePantry: ObservePantryUseCase,
    private val buildChefContext: BuildChefContextUseCase,
    private val dateProvider: DateProvider,
    observeEmailConfirmed: ObserveEmailConfirmedUseCase,
) : ViewModel() {

    /** Diet + pantry preamble for the AI chef, or null when there's nothing to tell it. */
    val chefContext: StateFlow<String?> = combine(observeDietProfile(), observePantry()) { profile, pantry ->
        buildChefContext(profile, pantry, LocalDate.parse(dateProvider.todayKey()))
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** User can switch personalisation off, e.g. to ask about a dish for someone else. */
    private val _personalize = MutableStateFlow(true)
    val personalize: StateFlow<Boolean> = _personalize

    fun setPersonalize(enabled: Boolean) {
        _personalize.value = enabled
    }
    private val _chatState = MutableStateFlow<ChatState>(ChatState.Idle)
    val chatState: StateFlow<ChatState> = _chatState

    val messageLimitStatus: StateFlow<MessageLimitStatus> = observeLimit()

    var userMessage by mutableStateOf("")

    val chatMessages = mutableStateListOf<Message>()

    init {
        viewModelScope.launch { observeEmailConfirmed().collect { retryAfterConfirming() } }
    }


    /** Asks the server how many questions are left, e.g. when the tab opens on a new day. */
    fun refreshLimit() {
        viewModelScope.launch { refreshChefLimit() }
    }

    fun sendMessage() {
        if (userMessage.isBlank()) {
            _chatState.value = ChatState.Error(UiText.Res(R.string.account_chat_error_empty_message))
            return
        }
        val question = userMessage
        userMessage = ""
        chatMessages.add(Message(Role.USER, question))
        ask(question)
    }

    /** Asks the last question again, when it was refused because the email wasn't confirmed. */
    private fun retryAfterConfirming() {
        if ((_chatState.value as? ChatState.Error)?.problem != AiProblem.EMAIL_UNCONFIRMED) return
        chatMessages.lastOrNull()?.takeIf { it.role == Role.USER }?.let { ask(it.content) }
    }

    private fun ask(question: String) {
        _chatState.value = ChatState.Loading
        viewModelScope.launch {
            try {
                val context = if (_personalize.value) chefContext.value else null
                askChef(buildChefContext.wrap(context, question)).fold(
                    onSuccess = { result ->
                        _chatState.value = ChatState.Success(result)
                        chatMessages.add(Message(Role.ASSISTANT, result))
                    },
                    // Errors stay out of the chat history to keep it clean
                    onFailure = { error -> _chatState.value = errorState(error) }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _chatState.value = errorState(e)
            }
        }
    }

    private fun errorState(error: Throwable) = ChatState.Error(
        message = aiErrorText(error, limitReached = R.plurals.account_chat_limit_reached),
        problem = (error as? AiException)?.problem
    )

    /** Returns the messages taken out, for [undoClear]. */
    fun clearMessages(): List<Message> {
        val removed = chatMessages.toList()
        chatMessages.clear()
        _chatState.value = ChatState.Idle
        userMessage = ""
        return removed
    }

    /** Puts the old messages back, above any asked since. */
    fun undoClear(messages: List<Message>) {
        chatMessages.addAll(0, messages)
    }
}

sealed class ChatState {
    data object Idle : ChatState()
    data object Loading : ChatState()
    data class Success(val response: String) : ChatState()
    data class Error(val message: UiText, val problem: AiProblem? = null) : ChatState()
}

data class Message(
    val role: Role,
    val content: String
)

enum class Role {
    USER,
    ASSISTANT
}