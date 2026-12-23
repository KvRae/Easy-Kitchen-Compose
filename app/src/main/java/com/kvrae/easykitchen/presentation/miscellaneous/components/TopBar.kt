package com.kvrae.easykitchen.presentation.miscellaneous.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.kvrae.easykitchen.R
import androidx.compose.ui.text.font.FontWeight
import com.kvrae.easykitchen.presentation.home.HomeGreeting
import com.kvrae.easykitchen.presentation.miscellaneous.kit.HeaderAction
import com.kvrae.easykitchen.presentation.miscellaneous.kit.ScreenHeader
import com.kvrae.easykitchen.utils.MAIN_CHAT_ROUTE
import com.kvrae.easykitchen.utils.MAIN_HOME_ROUTE
import com.kvrae.easykitchen.utils.MAIN_MEALS_ROUTE
import java.util.Calendar

/** Header for the Home, Recipes and Chef tabs; each gets one action that fits it. */
@Composable
fun TopBar(
    modifier: Modifier = Modifier,
    name: String,
    title: String? = null,
    description: String? = null,
    onMenuClick: () -> Unit,
    onSavedClick: () -> Unit,
    onResetChat: (() -> Unit)? = null,
    username: String = "",
    isLimitReached: Boolean = false
) {
    var showResetDialog by remember { mutableStateOf(false) }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(stringResource(R.string.shell_new_chat_title), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.shell_new_chat_body), style = MaterialTheme.typography.bodyMedium) },
            dismissButton = { TextButton(onClick = { showResetDialog = false }) { Text(stringResource(R.string.shell_cancel)) } },
            confirmButton = {
                Button(onClick = {
                    onResetChat?.invoke()
                    showResetDialog = false
                }) { Text(stringResource(R.string.shell_new_chat)) }
            }
        )
    }

    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val displayName = if (name == MAIN_HOME_ROUTE) HomeGreeting.displayName(username) else ""
    ScreenHeader(
        modifier = modifier,
        title = displayName.ifEmpty { title ?: name },
        subtitle = description.takeIf { displayName.isEmpty() },
        overline = if (displayName.isEmpty()) null else stringResource(HomeGreeting.forHour(hour)),
    ) {
        when (name) {
            MAIN_HOME_ROUTE -> HeaderAction(Icons.Rounded.Menu, contentDescription = stringResource(R.string.shell_menu), onClick = onMenuClick)
            MAIN_MEALS_ROUTE -> HeaderAction(Icons.Rounded.Favorite, contentDescription = stringResource(R.string.shell_saved_recipes), onClick = onSavedClick)
            MAIN_CHAT_ROUTE -> if (!isLimitReached && onResetChat != null) {
                HeaderAction(Icons.AutoMirrored.Rounded.Chat, contentDescription = stringResource(R.string.shell_new_chat), onClick = { showResetDialog = true })
            }
        }
    }
}
