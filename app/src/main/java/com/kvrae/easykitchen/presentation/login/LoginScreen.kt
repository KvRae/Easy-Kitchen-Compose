package com.kvrae.easykitchen.presentation.login

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.kvrae.easykitchen.BuildConfig
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.presentation.meals.MealsViewModel
import com.kvrae.easykitchen.presentation.miscellaneous.components.GoogleSignInButton
import com.kvrae.easykitchen.presentation.miscellaneous.components.PasswordInput
import com.kvrae.easykitchen.presentation.miscellaneous.components.TextBoxForm
import com.kvrae.easykitchen.presentation.miscellaneous.components.TextFormButton
import com.kvrae.easykitchen.presentation.miscellaneous.components.TextInput
import com.kvrae.easykitchen.presentation.miscellaneous.kit.AuthHero
import com.kvrae.easykitchen.presentation.miscellaneous.kit.OrDivider
import com.kvrae.easykitchen.presentation.miscellaneous.screens.LoadingTransparentScreen
import com.kvrae.easykitchen.utils.FORGET_PASS_SCREEN_ROUTE
import com.kvrae.easykitchen.utils.LOGIN_SCREEN_ROUTE
import com.kvrae.easykitchen.utils.MAIN_SCREEN_ROUTE
import com.kvrae.easykitchen.utils.REGISTER_SCREEN_ROUTE
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun LoginScreen(
    navController: NavController,
) {
    val loginViewModel = koinViewModel<LoginViewModel>()
    val loginState = loginViewModel.loginState.collectAsState().value
    val mealsViewModel = koinViewModel<MealsViewModel>()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        loginViewModel.resetLoginState()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LoginUILayout(
            navController = navController,
            loginViewModel = loginViewModel,
            onError = { message -> scope.launch { snackbarHostState.showSnackbar(message, withDismissAction = true) } }
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp)
        )

        when (loginState) {
            is LoginState.Loading -> LoadingTransparentScreen()

            is LoginState.Success -> {
                LaunchedEffect(loginState) {
                    mealsViewModel.fetchMeals()
                    navController.navigate(MAIN_SCREEN_ROUTE) {
                        launchSingleTop = true
                        popUpTo(LOGIN_SCREEN_ROUTE) { inclusive = true }
                    }
                }
            }

            is LoginState.Error -> {
                val errorMessage = loginState.message.asString()
                LaunchedEffect(loginState.message) {
                    snackbarHostState.showSnackbar(message = errorMessage, withDismissAction = true)
                    loginViewModel.resetLoginState()
                }
            }

            else -> {}
        }
    }
}

@Composable
fun LoginUILayout(
    navController: NavController,
    loginViewModel: LoginViewModel,
    onError: (String) -> Unit,
) {
    val username = loginViewModel.userName.value
    val password = loginViewModel.password.value
    val canSubmit = username.isNotBlank() && password.isNotBlank()
    val submit = { if (canSubmit) loginViewModel.login(username = username, password = password) }

    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { isVisible = true }
    val reveal by animateFloatAsState(if (isVisible) 1f else 0f, tween(500, delayMillis = 80), label = "reveal")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .verticalScroll(rememberScrollState())
            .imePadding()
            .navigationBarsPadding()
    ) {
        AuthHero(
            title = stringResource(R.string.account_login_title),
            subtitle = stringResource(R.string.account_login_subtitle),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(top = 24.dp)
                .alpha(reveal)
                .offset(y = ((1f - reveal) * 24).dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TextInput(
                value = username,
                onValueChange = { loginViewModel.userName.value = it },
                placeholder = stringResource(R.string.account_login_username_label),
                label = stringResource(R.string.account_login_username_label),
                leadingIcon = Icons.Rounded.Person,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            PasswordInput(
                value = password,
                onValueChange = { loginViewModel.password.value = it },
                placeholder = stringResource(R.string.account_password_placeholder),
                label = stringResource(R.string.account_password_label),
                leadingIcon = Icons.Rounded.Lock,
                keyboardActions = KeyboardActions(onDone = { submit() }),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextBoxForm(
                    text = stringResource(R.string.remember_me),
                    onClick = { loginViewModel.onRememberMeChanged() },
                    enabled = loginViewModel.rememberMe.value
                )
                TextFormButton(
                    text = stringResource(R.string.forget_password),
                    onClick = { navController.navigate(FORGET_PASS_SCREEN_ROUTE) }
                )
            }

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = submit,
                enabled = canSubmit,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(stringResource(R.string.login), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            if (BuildConfig.GOOGLE_SIGN_IN) {
                Spacer(Modifier.height(16.dp))
                OrDivider()
                Spacer(Modifier.height(16.dp))

                GoogleSignInButton(
                    onSignInSuccess = {
                        navController.navigate(MAIN_SCREEN_ROUTE) {
                            launchSingleTop = true
                            popUpTo(LOGIN_SCREEN_ROUTE) { inclusive = true }
                        }
                    },
                    onSignInError = onError
                )
            }
        }

        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.don_t_have_an_account),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextFormButton(
                text = stringResource(R.string.sign_up),
                onClick = { navController.navigate(REGISTER_SCREEN_ROUTE) }
            )
        }
    }
}
