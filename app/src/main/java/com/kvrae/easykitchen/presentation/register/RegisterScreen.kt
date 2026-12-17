package com.kvrae.easykitchen.presentation.register

import com.kvrae.easykitchen.presentation.miscellaneous.components.EasyKitchenLogo
import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.presentation.miscellaneous.components.FormButton
import com.kvrae.easykitchen.presentation.miscellaneous.components.PasswordInput
import com.kvrae.easykitchen.presentation.miscellaneous.components.TermsAndConditionsText
import com.kvrae.easykitchen.presentation.miscellaneous.components.TextFormButton
import com.kvrae.easykitchen.presentation.miscellaneous.components.TextInput
import com.kvrae.easykitchen.presentation.miscellaneous.screens.LoadingTransparentScreen
import com.kvrae.easykitchen.utils.LOGIN_SCREEN_ROUTE
import com.kvrae.easykitchen.utils.REGISTER_SCREEN_ROUTE
import com.kvrae.easykitchen.utils.openUrl
import com.kvrae.easykitchen.utils.popThenNavigateTo
import org.koin.androidx.compose.koinViewModel

private const val TAG = "RegisterScreen"

@Composable
fun RegisterScreen(
    navController: NavController,
    context: Context = LocalContext.current
) {
    val registerViewModel = koinViewModel<RegisterViewModel>()
    val registerState by registerViewModel.registerState.collectAsState()

    RegisterScreenContent(
        viewModel = registerViewModel,
        onLoginClick = {
            navController.popThenNavigateTo(
                navigateRoute = LOGIN_SCREEN_ROUTE,
                popRoute = REGISTER_SCREEN_ROUTE
            )
        }

    )

    when(registerState) {

        is RegisterState.Idle -> return

        is RegisterState.Loading -> LoadingTransparentScreen()
        is RegisterState.Success -> {
            navController.popThenNavigateTo(
                navigateRoute = LOGIN_SCREEN_ROUTE,
                popRoute = REGISTER_SCREEN_ROUTE
            )
            Toast.makeText(context, stringResource(R.string.account_register_success), Toast.LENGTH_SHORT).show()
        }
        is RegisterState.Error -> {
            Toast.makeText(context, (registerState as RegisterState.Error).message.asString(), Toast.LENGTH_SHORT).show()
        }
    }

}

@Composable
fun RegisterScreenContent(
    modifier: Modifier = Modifier,
    viewModel: RegisterViewModel,
    onLoginClick: () -> Unit,
    context: Context = LocalContext.current
) {
    var isVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isVisible = true
    }

    val contentAlpha by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = tween(600, delayMillis = 100),
        label = "Content alpha"
    )

    val contentOffset by animateFloatAsState(
        targetValue = if (isVisible) 0f else 30f,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "Content offset"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Spacer(modifier = Modifier.height(32.dp))

        EasyKitchenLogo(
            size = 140.dp,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Main Title
        Text(
            text = stringResource(R.string.account_register_title),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp
            ),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(bottom = 8.dp)
                .alpha(contentAlpha)
        )

        // Subtitle
        Text(
            text = stringResource(R.string.account_register_subtitle),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.sp,
                lineHeight = 20.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .alpha(contentAlpha)
        )

        // Form Container with animation
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .offset(y = contentOffset.dp)
                .alpha(contentAlpha),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Username Input
            TextInput(
                value = viewModel.username.value,
                onValueChange = {
                    viewModel.username.value = it
                },
                placeholder = stringResource(R.string.account_register_username_placeholder),
                label = stringResource(R.string.account_register_username_label),
                leadingIcon = Icons.Rounded.AccountCircle,
            )

            // Email Input
            TextInput(
                value = viewModel.email.value,
                onValueChange = {
                    viewModel.email.value = it
                },
                placeholder = "email@example.com",
                label = stringResource(R.string.account_email_label),
                leadingIcon = Icons.Rounded.Email,
            )

            // Password Input
            PasswordInput(
                value = viewModel.password.value,
                onValueChange = {
                    viewModel.password.value = it
                },
                placeholder = stringResource(R.string.account_register_password_placeholder),
                label = stringResource(R.string.account_password_label),
                leadingIcon = Icons.Rounded.Lock,
            )

            // Confirm Password Input
            PasswordInput(
                value = viewModel.confirmPassword.value,
                onValueChange = { viewModel.confirmPassword.value = it },
                placeholder = stringResource(R.string.account_register_confirm_placeholder),
                label = stringResource(R.string.account_confirm_password_label),
                leadingIcon = Icons.Rounded.Lock,
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Sign Up Button
        FormButton(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 24.dp)
                .alpha(contentAlpha),
            text = stringResource(R.string.account_register_create_account),
            onClick = {
                viewModel.register()
            }
        )
        Spacer(modifier = Modifier.height(16.dp))


        // Terms & Conditions with clickable links
        TermsAndConditionsText(
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .alpha(contentAlpha),
            onPrivacyClick = {
                Log.d(TAG, "Privacy Policy clicked")
                openUrl(
                    context = context,
                    uri = "https://kvrae.github.io/EasyKitchenWebsite/privacy.html"
                )
            },
            onTermsClick = {
                Log.d(TAG, "Terms & Conditions clicked")
                openUrl(
                    context = context,
                    uri = "https://kvrae.github.io/EasyKitchenWebsite/terms.html"
                )
            },
            contentAlpha = contentAlpha
        )
        Spacer(modifier = Modifier.height(8.dp))
        Spacer(modifier = Modifier.weight(1f))

        // Login Link Section
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .alpha(contentAlpha),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ){
            Text(
                text = stringResource(R.string.account_register_have_account),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            TextFormButton(
                text = stringResource(R.string.account_register_sign_in),
                onClick = {
                    onLoginClick()
                }
            )
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}