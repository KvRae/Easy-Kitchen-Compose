package com.kvrae.easykitchen.presentation.community

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.domain.model.ReportReason
import com.kvrae.easykitchen.presentation.account.AccountFixButton

private const val MAX_DETAILS = 500

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportRecipeSheet(
    recipeName: String,
    state: ReportState,
    onDismiss: () -> Unit,
    onOpen: (route: String) -> Unit,
    onSend: (ReportReason, details: String) -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        ReportRecipeForm(recipeName, state, onOpen, onSend)
    }
}

@Composable
internal fun ReportRecipeForm(
    recipeName: String,
    state: ReportState,
    onOpen: (route: String) -> Unit,
    onSend: (ReportReason, details: String) -> Unit,
) {
    var reason by rememberSaveable { mutableStateOf<ReportReason?>(null) }
    var details by rememberSaveable { mutableStateOf("") }
    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .imePadding()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column {
            Text(stringResource(R.string.community_report_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(recipeName, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(Modifier.selectableGroup()) {
            ReportReason.entries.forEach { option ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .selectable(selected = option == reason, role = Role.RadioButton) { reason = option },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RadioButton(selected = option == reason, onClick = null)
                    Text(stringResource(option.labelRes), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        OutlinedTextField(
            value = details,
            onValueChange = { details = it.take(MAX_DETAILS) },
            label = { Text(stringResource(R.string.community_report_details)) },
            minLines = 2,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth()
        )
        state.problem?.let {
            Text(stringResource(it.textRes), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            AccountFixButton(it.accountProblem, onOpen, Modifier.fillMaxWidth())
        }
        Button(
            onClick = { reason?.let { onSend(it, details) } },
            enabled = reason != null && !state.isSending,
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text(stringResource(if (state.isSending) R.string.community_sending else R.string.community_report_send)) }
    }
}
