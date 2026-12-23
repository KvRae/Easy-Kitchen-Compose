package com.kvrae.easykitchen.presentation.cook

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.domain.model.MessageLimitStatus
import com.kvrae.easykitchen.presentation.account.AccountFixButton
import com.kvrae.easykitchen.utils.stripMarkdown

private val SUGGESTIONS = listOf(
    R.string.kitchen_cook_chef_q_swap,
    R.string.kitchen_cook_chef_q_done,
    R.string.kitchen_cook_chef_q_fix,
    R.string.kitchen_cook_chef_q_ahead,
)

/**
 * The "Ask the chef" panel in cook mode: ready-made questions, the answers so far for this
 * cooking session, and a box to type a question. Goes in a ModalBottomSheet.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AskChefSheet(
    stepNumber: Int,
    exchanges: List<ChefExchange>,
    limit: MessageLimitStatus,
    onAsk: (String) -> Unit,
    onOpen: (route: String) -> Unit,
) {
    var draft by rememberSaveable { mutableStateOf("") }
    val busy = exchanges.any { it.isPending }
    val outOfQuestions = limit is MessageLimitStatus.LimitReached
    val canSend = draft.isNotBlank() && !busy && !outOfQuestions
    val send = {
        if (canSend) {
            onAsk(draft)
            draft = ""
        }
    }
    val listState = rememberLazyListState()
    LaunchedEffect(exchanges.size, exchanges.lastOrNull()?.isPending) {
        if (exchanges.isNotEmpty()) listState.animateScrollToItem(exchanges.lastIndex)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.kitchen_cook_chef_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    text = when (limit) {
                        is MessageLimitStatus.Allowed -> stringResource(
                            R.string.kitchen_cook_chef_subtitle,
                            stepNumber,
                            pluralStringResource(R.plurals.kitchen_cook_chef_left, limit.remaining, limit.remaining)
                        )
                        is MessageLimitStatus.LimitReached -> pluralStringResource(R.plurals.account_chat_limit_reached, limit.maxPerDay, limit.maxPerDay)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (outOfQuestions) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (exchanges.isEmpty()) {
            Text(
                stringResource(R.string.kitchen_cook_chef_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SUGGESTIONS.forEach { res ->
                    val text = stringResource(res)
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                            .clickable(enabled = !busy && !outOfQuestions) { onAsk(text) }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(exchanges, key = { it.id }) { ExchangeItem(it, onOpen) }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                enabled = !outOfQuestions,
                placeholder = { Text(stringResource(R.string.kitchen_cook_chef_placeholder)) },
                shape = RoundedCornerShape(24.dp),
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { send() }),
                colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.weight(1f)
            )
            FilledIconButton(onClick = send, enabled = canSend, modifier = Modifier.size(52.dp)) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = stringResource(R.string.kitchen_cook_chef_send))
            }
        }
    }
}

@Composable
private fun ExchangeItem(exchange: ChefExchange, onOpen: (route: String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        // The question, on the right like a sent message.
        Row(Modifier.fillMaxWidth()) {
            Spacer(Modifier.weight(1f))
            Text(
                text = exchange.question,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
        val shape = RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
        when {
            exchange.isPending -> Row(
                modifier = Modifier
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                Text(
                    stringResource(R.string.kitchen_cook_chef_thinking),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            exchange.error != null -> Row(
                modifier = Modifier
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(18.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(exchange.error.asString(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                    AccountFixButton(exchange.problem, onOpen)
                }
            }

            else -> Text(
                text = exchange.answer.orEmpty().stripMarkdown(),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            )
        }
    }
}
