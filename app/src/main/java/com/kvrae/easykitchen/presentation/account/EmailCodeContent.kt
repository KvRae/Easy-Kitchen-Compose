package com.kvrae.easykitchen.presentation.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.presentation.forget_password.ForgotPasswordValidator
import com.kvrae.easykitchen.presentation.miscellaneous.components.FormButton
import com.kvrae.easykitchen.presentation.miscellaneous.components.SlowServerHint
import com.kvrae.easykitchen.presentation.miscellaneous.components.TextInput
import kotlinx.coroutines.delay

private const val RESEND_WAIT_SECONDS = 30

/** The box for the code sent to [EmailCodeState.email], with a button to send another one. */
@Composable
fun EmailCodeContent(
    state: EmailCodeState,
    onConfirm: (String) -> Unit,
    onResend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var code by rememberSaveable { mutableStateOf("") }
    var wait by remember { mutableIntStateOf(0) }
    LaunchedEffect(state.codesSent) {
        if (state.codesSent == 0) return@LaunchedEffect
        // The previous code no longer matches
        if (state.codesSent > 1) code = ""
        wait = RESEND_WAIT_SECONDS
        while (wait > 0) {
            delay(1_000)
            wait--
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            Icons.Rounded.MarkEmailRead,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(56.dp)
        )
        Text(
            stringResource(R.string.account_code_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Text(
            state.email?.let { stringResource(R.string.account_code_sent, it) } ?: stringResource(R.string.account_code_sending),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        TextInput(
            modifier = Modifier.fillMaxWidth(),
            placeholder = "000000",
            label = stringResource(R.string.account_fp_otp_label),
            value = code,
            onValueChange = { code = ForgotPasswordValidator.sanitizeOtp(it) },
            leadingIcon = Icons.Rounded.Pin,
            enabled = state.email != null && !state.busy,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        )
        state.error?.let {
            Text(
                it.asString(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        FormButton(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            text = stringResource(if (state.confirming) R.string.account_fp_otp_verifying else R.string.account_code_confirm),
            onClick = { onConfirm(code) },
            enabled = state.email != null && !state.busy && ForgotPasswordValidator.isValidOtp(code)
        )
        TextButton(onClick = onResend, enabled = !state.busy && wait == 0) {
            Text(
                if (wait > 0) stringResource(R.string.account_code_resend_wait, wait)
                else stringResource(R.string.account_code_resend)
            )
        }
        SlowServerHint(waiting = state.busy)
        Text(
            stringResource(R.string.account_code_help),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
    }
}
