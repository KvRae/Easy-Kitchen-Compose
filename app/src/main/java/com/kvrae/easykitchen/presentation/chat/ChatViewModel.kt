package com.kvrae.easykitchen.presentation.chat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.domain.model.MessageLimitStatus
import com.kvrae.easykitchen.domain.usecases.GeminiChatUseCase
import com.kvrae.easykitchen.domain.usecases.GetMessageLimitStatusUseCase
import com.kvrae.easykitchen.domain.usecases.TryConsumeMessageUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import com.kvrae.easykitchen.domain.usecases.BuildChefContextUseCase
import com.kvrae.easykitchen.domain.model.CHEF_MESSAGES_PER_DAY
import com.kvrae.easykitchen.domain.usecases.ObserveDietProfileUseCase
import com.kvrae.easykitchen.domain.usecases.ObservePantryUseCase
import com.kvrae.easykitchen.domain.util.DateProvider
import com.kvrae.easykitchen.utils.ErrorMessageMapper
import com.kvrae.easykitchen.utils.UiText
import java.time.LocalDate
import kotlinx.coroutines.launch

class ChatViewModel(
    private val geminiChatUseCase: GeminiChatUseCase,
    private val tryConsumeMessageUseCase: TryConsumeMessageUseCase,
    private val getMessageLimitStatusUseCase: GetMessageLimitStatusUseCase,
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

    private val maxDailyMessages = CHEF_MESSAGES_PER_DAY

    private val _messageLimitStatus = MutableStateFlow<MessageLimitStatus>(
        MessageLimitStatus.Allowed(remaining = maxDailyMessages, maxPerDay = maxDailyMessages)
    )
    val messageLimitStatus: StateFlow<MessageLimitStatus> = _messageLimitStatus

    var userMessage by mutableStateOf("")

    val chatMessages = mutableStateListOf<Message>()


    init {
        viewModelScope.launch {
            _messageLimitStatus.value = getMessageLimitStatusUseCase(maxDailyMessages)
        }
    }

    fun sendMessage() {
        viewModelScope.launch {
            try {
                _chatState.value = ChatState.Idle
                if (userMessage.isBlank()) {
                    _chatState.value = ChatState.Error(UiText.Res(R.string.account_chat_error_empty_message))
                    return@launch
                }

                val limitStatus = tryConsumeMessageUseCase(maxDailyMessages)
                _messageLimitStatus.value = limitStatus
                if (limitStatus is MessageLimitStatus.LimitReached) {
                    _chatState.value = ChatState.Error(
                        UiText.Plural(R.plurals.account_chat_limit_reached, limitStatus.maxPerDay)
                    )
                    return@launch
                }

                val currentMessage = userMessage
                userMessage = ""

                _chatState.value = ChatState.Loading
                chatMessages.add(Message(Role.USER, currentMessage))

                val context = if (_personalize.value) chefContext.value else null
                val response = geminiChatUseCase(buildChefContext.wrap(context, currentMessage))

                response.fold(
                    onSuccess = { result ->
                        _chatState.value = ChatState.Success(result)
                        chatMessages.add(Message(Role.ASSISTANT, result))
                    },
                    onFailure = { error ->
                        _chatState.value = errorState(error.message, R.string.account_chat_error_no_answer)
                        // Don't add error messages to chat history to keep it clean
                    }
                )

            } catch (e: Exception) {
                _chatState.value = errorState(e.message, R.string.account_error_unexpected)
            }

        }
    }

    /** Turns a raw error into a translated message, remembering whether it was a network problem. */
    private fun errorState(rawMessage: String?, fallback: Int): ChatState.Error {
        if (rawMessage.isNullOrBlank()) return ChatState.Error(UiText.Res(fallback))
        val isNetworkError = rawMessage.contains("connection", ignoreCase = true) ||
                rawMessage.contains("timeout", ignoreCase = true) ||
                rawMessage.contains("offline", ignoreCase = true)
        return ChatState.Error(ErrorMessageMapper.mapErrorMessage(rawMessage), isNetworkError)
    }

    fun clearMessages() {
        chatMessages.clear()
        _chatState.value = ChatState.Idle
        userMessage = ""
    }
}

sealed class ChatState {
    data object Idle : ChatState()
    data object Loading : ChatState()
    data class Success(val response: String) : ChatState()
    data class Error(val message: UiText, val isNetworkError: Boolean = false) : ChatState()
}

data class Message(
    val role: Role,
    val content: String
)

enum class Role {
    USER,
    ASSISTANT
}