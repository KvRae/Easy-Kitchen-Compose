package com.kvrae.easykitchen.presentation.chat

import androidx.compose.runtime.saveable.rememberSaveable
import com.kvrae.easykitchen.presentation.miscellaneous.kit.isShortWindow
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.SoupKitchen
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.SignalWifiConnectedNoInternet4
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.easykitchen.domain.model.AiProblem
import com.kvrae.easykitchen.domain.model.MessageLimitStatus
import com.kvrae.easykitchen.presentation.account.AccountFixButton
import com.kvrae.easykitchen.presentation.miscellaneous.screens.NoDataScreen
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.utils.rememberNetworkConnectivity
import com.kvrae.easykitchen.utils.stripMarkdown
import org.koin.androidx.compose.koinViewModel

@Composable
fun ChatScreen(
    onOpen: (route: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel = koinViewModel<ChatViewModel>()
    val chatState by viewModel.chatState.collectAsState()
    val messageLimitStatus by viewModel.messageLimitStatus.collectAsState()
    LaunchedEffect(Unit) { viewModel.refreshLimit() }
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val isNetworkOn = rememberNetworkConnectivity()

    val isLoading = chatState is ChatState.Loading
    val isLimitReached = messageLimitStatus is MessageLimitStatus.LimitReached
    val isInputEnabled = !isLoading && !isLimitReached

    if (!isNetworkOn) {
        NoDataScreen(
            message = stringResource(R.string.account_chat_offline_title),
            subtitle = stringResource(R.string.account_chat_offline_subtitle),
            icon = Icons.Rounded.SignalWifiConnectedNoInternet4
        )
        return
    }

    Column(
        modifier = modifier.background(MaterialTheme.colorScheme.surface)
    ) {

        // Chat Messages or Error/Empty State
        when {
            // Handle Limit Exceeded State when no messages
            isLimitReached && viewModel.chatMessages.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val maxPerDay = (messageLimitStatus as MessageLimitStatus.LimitReached).maxPerDay
                    ChatErrorPlaceHolder(
                        message = pluralStringResource(R.plurals.account_chat_limit_reached, maxPerDay, maxPerDay),
                        isNetworkError = false
                    )
                }
            }

            // Handle Error State ONLY when no messages exist
            chatState is ChatState.Error && viewModel.chatMessages.isEmpty() -> {
                val error = chatState as ChatState.Error

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ChatErrorPlaceHolder(
                        message = error.message.asString(),
                        isNetworkError = error.problem == AiProblem.OFFLINE
                    )
                    AccountFixButton(error.problem, onOpen)
                }
            }

            // Handle Empty State
            viewModel.chatMessages.isEmpty() && chatState !is ChatState.Loading -> {
                val chefContext by viewModel.chefContext.collectAsState()
                val personalize by viewModel.personalize.collectAsState()
                EmptyChatPlaceHolder(
                    enabled = isInputEnabled,
                    usesPantry = chefContext != null && personalize,
                    onSuggestion = { text ->
                        viewModel.userMessage = text
                        viewModel.sendMessage()
                    }
                )
            }

            // Handle Messages Display (including when there's an error but messages exist)
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    state = listState,
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(viewModel.chatMessages.size) { index ->
                        MessageItem(message = viewModel.chatMessages[index])
                    }

                    // Show error banner if there's an error but messages exist
                    if (chatState is ChatState.Error && viewModel.chatMessages.isNotEmpty()) {
                        item {
                            val error = chatState as ChatState.Error
                            ErrorMessageBanner(message = error.message.asString())
                            AccountFixButton(error.problem, onOpen, Modifier.padding(top = 8.dp))
                        }
                    }

                    if (chatState is ChatState.Loading) {
                        item {
                            ChefTypingIndicator()
                        }
                    }
                }
            }
        }

        // Input Area (Hidden when limit reached and no messages)
        if (!(isLimitReached && viewModel.chatMessages.isEmpty())) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column {
                val chefContext by viewModel.chefContext.collectAsState()
                val personalize by viewModel.personalize.collectAsState()
                if (chefContext != null) {
                    androidx.compose.material3.FilterChip(
                        selected = personalize,
                        onClick = { viewModel.setPersonalize(!personalize) },
                        label = {
                            Text(
                                if (personalize) stringResource(R.string.account_chat_personalize_on) else stringResource(R.string.account_chat_personalize_off),
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        leadingIcon = {
                            androidx.compose.material3.Icon(
                                Icons.Rounded.Eco,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.padding(start = 20.dp, top = 8.dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, top = if (isShortWindow()) 4.dp else 8.dp, bottom = if (isShortWindow()) 4.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    var textFieldValue by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue("")) }

                    TextField(
                        value = textFieldValue,
                        onValueChange = {
                            textFieldValue = it
                            viewModel.userMessage = it.text
                        },
                        enabled = isInputEnabled,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.account_chat_input_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(28.dp)),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                            cursorColor = MaterialTheme.colorScheme.primary
                        ),
                        maxLines = 4,
                        textStyle = MaterialTheme.typography.bodyMedium
                    )

                    val isNotEmpty = textFieldValue.text.isNotBlank()
                    val isSendEnabled = isInputEnabled && isNotEmpty

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSendEnabled) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            )
                            .clickable(enabled = isSendEnabled) {
                                viewModel.sendMessage()
                                textFieldValue = TextFieldValue("")
                                focusManager.clearFocus()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.account_chat_send),
                            tint = if (isSendEnabled) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                }
            }
        }
    }

    LaunchedEffect(viewModel.chatMessages.size) {
        if (viewModel.chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(viewModel.chatMessages.size - 1)
        }
    }
}

/** A ready-made question: tapping it sends it straight to the chef. */
private data class Suggestion(val icon: androidx.compose.ui.graphics.vector.ImageVector, val text: String)

@Composable
private fun ColumnScope.EmptyChatPlaceHolder(
    enabled: Boolean,
    usesPantry: Boolean,
    onSuggestion: (String) -> Unit,
) {
    // Sent to the chef as the user's own words, so they follow the app language.
    val pantryPrompt = stringResource(R.string.account_chat_suggestion_pantry)
    val dinnerPrompt = stringResource(R.string.account_chat_suggestion_dinner)
    val quickPrompt = stringResource(R.string.account_chat_suggestion_quick)
    val eggsPrompt = stringResource(R.string.account_chat_suggestion_eggs)
    val pastaPrompt = stringResource(R.string.account_chat_suggestion_pasta)
    val suggestions = remember(usesPantry, pantryPrompt, dinnerPrompt, quickPrompt, eggsPrompt, pastaPrompt) {
        listOfNotNull(
            if (usesPantry) Suggestion(Icons.Rounded.Kitchen, pantryPrompt)
            else Suggestion(Icons.Rounded.Lightbulb, dinnerPrompt),
            Suggestion(Icons.Rounded.Timer, quickPrompt),
            Suggestion(Icons.Rounded.SwapHoriz, eggsPrompt),
            Suggestion(Icons.Rounded.SoupKitchen, pastaPrompt),
        )
    }
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = if (isShortWindow()) 4.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // The icon would push the suggestions off a short screen.
        if (!isShortWindow()) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = androidx.compose.ui.res.painterResource(com.kvrae.easykitchen.R.drawable.chef_hat_filled),
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
        Text(
            text = stringResource(R.string.account_chat_empty_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = if (usesPantry) stringResource(R.string.account_chat_empty_subtitle_personal)
            else stringResource(R.string.account_chat_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(6.dp))
        suggestions.forEach { suggestion ->
            SuggestionCard(suggestion, enabled = enabled, onClick = { onSuggestion(suggestion.text) })
        }
    }
}

@Composable
private fun SuggestionCard(suggestion: Suggestion, enabled: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(suggestion.icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(22.dp))
        }
        Text(
            suggestion.text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Icon(
            Icons.AutoMirrored.Rounded.Send,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun MessageItem(message: Message) {
    val isUser = message.role == Role.USER

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {

        if (!isUser) {
            ChefAvatar()
            Spacer(modifier = Modifier.width(8.dp))
        }

        Box(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = if (isUser) 16.dp else 4.dp,
                        topEnd = 16.dp,
                        bottomStart = 16.dp,
                        bottomEnd = if (isUser) 4.dp else 16.dp
                    )
                )
                .background(
                    if (isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
                    else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                )
                .padding(12.dp)
        ) {
            Text(
                text = if (isUser) message.content else message.content.stripMarkdown(),
                style = MaterialTheme.typography.bodyMedium,
                color = if (isUser) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
fun ChefAvatar() {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.RestaurantMenu,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun ChefTypingIndicator() {
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ChefAvatar()
        Spacer(modifier = Modifier.width(8.dp))
        CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
        )
        Text(
            text = stringResource(R.string.account_chat_thinking),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}

@Composable
fun ErrorMessageBanner(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = stringResource(R.string.account_error_icon_description),
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

