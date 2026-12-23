package com.kvrae.easykitchen.presentation.account

import com.kvrae.easykitchen.presentation.miscellaneous.kit.LocalAppSnackbar
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.domain.model.AiProblem
import com.kvrae.easykitchen.domain.usecases.ConfirmEmailUseCase
import com.kvrae.easykitchen.domain.usecases.SendEmailCodeUseCase
import com.kvrae.easykitchen.presentation.miscellaneous.kit.ScreenHeader
import org.koin.androidx.compose.koinViewModel

class ConfirmEmailViewModel(sendCode: SendEmailCodeUseCase, confirmEmail: ConfirmEmailUseCase) : ViewModel() {
    val flow = EmailCodeFlow(viewModelScope, { sendCode() }, { token, code -> confirmEmail(token, code) })

    init {
        flow.send()
    }
}

/** For a signed-in account whose email isn't confirmed yet. Goes back when it's done. */
@Composable
fun ConfirmEmailScreen(navController: NavController) {
    val viewModel = koinViewModel<ConfirmEmailViewModel>()
    val state by viewModel.flow.state.collectAsState()
    val context = LocalContext.current
    val snackbar = LocalAppSnackbar.current

    LaunchedEffect(state.done) {
        if (!state.done) return@LaunchedEffect
        snackbar.show(context.getString(R.string.account_code_done))
        navController.popBackStack()
    }

    Scaffold(
        topBar = {
            ScreenHeader(
                title = stringResource(R.string.account_confirm_email),
                onBack = { navController.popBackStack() }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(top = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            EmailCodeContent(state, onConfirm = viewModel.flow::confirm, onResend = viewModel.flow::send)
            if (state.signedOut) AccountFixButton(AiProblem.SIGNED_OUT, navController::navigate)
        }
    }
}
