package com.kvrae.easykitchen.presentation.chat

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


    /** Asks the server how many questions are left, e.g. when the tab opens on a new day. */
    fun refreshLimit() {
        viewModelScope.launch { refreshChefLimit() }
    }

    fun sendMessage() {
        viewModelScope.launch {
            try {
                _chatState.value = ChatState.Idle
                if (userMessage.isBlank()) {
                    _chatState.value = ChatState.Error(UiText.Res(R.string.account_chat_error_empty_message))
                    return@launch
                }

                val currentMessage = userMessage
                userMessage = ""

                _chatState.value = ChatState.Loading
                chatMessages.add(Message(Role.USER, currentMessage))

                val context = if (_personalize.value) chefContext.value else null
                val response = askChef(buildChefContext.wrap(context, currentMessage))

                response.fold(
                    onSuccess = { result ->
                        _chatState.value = ChatState.Success(result)
                        chatMessages.add(Message(Role.ASSISTANT, result))
                    },
                    onFailure = { error ->
                        _chatState.value = errorState(error)
                        // Don't add error messages to chat history to keep it clean
                    }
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