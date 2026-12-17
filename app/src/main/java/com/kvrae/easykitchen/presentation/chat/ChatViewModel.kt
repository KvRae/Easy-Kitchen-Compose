package com.kvrae.easykitchen.presentation.chat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import com.kvrae.easykitchen.domain.usecases.ObserveDietProfileUseCase
import com.kvrae.easykitchen.domain.usecases.ObservePantryUseCase
import com.kvrae.easykitchen.domain.util.DateProvider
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

    private val maxDailyMessages = 5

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
                    _chatState.value = ChatState.Error("Please enter a message")
                    return@launch
                }

                val limitStatus = tryConsumeMessageUseCase(maxDailyMessages)
                _messageLimitStatus.value = limitStatus
                if (limitStatus is MessageLimitStatus.LimitReached) {
                    _chatState.value = ChatState.Error(
                        "You have reached the daily limit of ${limitStatus.maxPerDay} messages. Try again tomorrow."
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
                        val errorMsg = error.message ?: "Unable to get a response from Chef"
                        _chatState.value = ChatState.Error(errorMsg)
                        // Don't add error messages to chat history to keep it clean
                    }
                )

            } catch (e: Exception) {
                val errorMsg = e.message ?: "An unexpected error occurred. Please try again."
                _chatState.value = ChatState.Error(errorMsg)
            }

        }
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
    data class Error(val message: String) : ChatState()
}

data class Message(
    val role: Role,
    val content: String
)

enum class Role {
    USER,
    ASSISTANT
}