package com.kvrae.easykitchen.presentation.miscellaneous.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.kvrae.easykitchen.R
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
                HeaderAction(Icons.AutoMirrored.Rounded.Chat, contentDescription = stringResource(R.string.shell_new_chat), onClick = onResetChat)
            }
        }
    }
}
