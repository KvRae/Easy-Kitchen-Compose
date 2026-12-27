package com.kvrae.easykitchen.presentation.journal

import java.time.LocalTime
import com.kvrae.easykitchen.presentation.nutrition.EatingTimeChips
import com.kvrae.easykitchen.domain.model.EatingTime
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.kvrae.easykitchen.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate

private val SERVINGS = listOf(0.0 to "0", 0.5 to "½", 1.0 to "1", 1.5 to "1½", 2.0 to "2")

/** "I cooked this": when, how it went (optional stars) and a note. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogCookedDialog(
    mealName: String,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSave: (LocalDate, Int?, String?, Double, EatingTime) -> Unit,
    /** Null hides the question of how much was eaten. */
    caloriesPerServing: Int? = null,
    dismissLabel: String = stringResource(R.string.kitchen_cancel),
) {
    var day by remember { mutableStateOf(today) }
    var rating by remember { mutableStateOf<Int?>(null) }
    var note by remember { mutableStateOf("") }
    var servings by remember { mutableStateOf(1.0) }
    var time by remember { mutableStateOf(EatingTime.mealAtHour(LocalTime.now().hour)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        icon = { Icon(Icons.Rounded.Celebration, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text(stringResource(R.string.kitchen_journal_you_cooked_it), fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(mealName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        today to stringResource(R.string.kitchen_today),
                        today.minusDays(1) to stringResource(R.string.kitchen_yesterday),
                        today.minusDays(2) to stringResource(R.string.kitchen_two_days_ago),
                    )
                        .forEach { (date, label) ->
                            FilterChip(selected = day == date, onClick = { day = date }, label = { Text(label) })
                        }
                }
                Column {
                    Text(stringResource(R.string.kitchen_journal_how_was_it), style = MaterialTheme.typography.labelLarge)
                    Row {
                        (1..5).forEach { star ->
                            IconButton(onClick = { rating = if (rating == star) null else star }) {
                                Icon(
                                    if ((rating ?: 0) >= star) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = pluralStringResource(R.plurals.kitchen_journal_stars, star, star),
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }
                }
                if (caloriesPerServing != null) Column {
                    Text(stringResource(R.string.nutrition_servings_eaten), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SERVINGS.forEach { (amount, label) ->
                            FilterChip(selected = servings == amount, onClick = { servings = amount }, label = { Text(label) })
                        }
                    }
                    if (servings > 0) EatingTimeChips(time) { time = it }
                    if (servings > 0) Text(
                        stringResource(R.string.nutrition_servings_hint, (servings * caloriesPerServing).roundToInt()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 280) note = it },
                    label = { Text(stringResource(R.string.kitchen_journal_note_label)) },
                    placeholder = { Text(stringResource(R.string.kitchen_journal_note_placeholder)) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = { Button(onClick = { onSave(day, rating, note, if (caloriesPerServing != null) servings else 0.0, time) }) { Text(stringResource(R.string.kitchen_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(dismissLabel) } }
    )
}
