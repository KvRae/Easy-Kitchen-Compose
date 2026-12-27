package com.kvrae.easykitchen.presentation.account

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.domain.model.AiProblem
import com.kvrae.easykitchen.utils.CONFIRM_EMAIL_ROUTE
import com.kvrae.easykitchen.utils.LOGIN_SCREEN_ROUTE

/** Opens the screen that solves an AI [problem] with the account. Shows nothing for other problems. */
@Composable
fun AccountFixButton(problem: AiProblem?, onOpen: (route: String) -> Unit, modifier: Modifier = Modifier) {
    val (label, route) = when (problem) {
        AiProblem.SIGNED_OUT -> R.string.account_register_sign_in to LOGIN_SCREEN_ROUTE
        AiProblem.EMAIL_UNCONFIRMED -> R.string.account_confirm_email to CONFIRM_EMAIL_ROUTE
        else -> return
    }
    Button(onClick = { onOpen(route) }, modifier = modifier) { Text(stringResource(label)) }
}
