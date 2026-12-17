package com.kvrae.easykitchen.presentation.planner

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.kvrae.easykitchen.R
import androidx.compose.ui.unit.dp
import com.kvrae.easykitchen.domain.model.MealSlot
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** Lets the user pick one of the next 7 days and a meal slot. */
@Composable
fun AddToPlanDialog(
    mealName: String,
    today: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate, MealSlot) -> Unit,
) {
    val days = remember(today) { (0L..6L).map { today.plusDays(it) } }
    var selectedDay by remember { mutableStateOf(today) }
    var selectedSlot by remember { mutableStateOf(MealSlot.DINNER) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text(stringResource(R.string.kitchen_plan_add_title), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = mealName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(stringResource(R.string.kitchen_plan_day), style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    days.forEach { day ->
                        FilterChip(
                            selected = day == selectedDay,
                            onClick = { selectedDay = day },
                            label = { Text(day.shortLabel(today)) }
                        )
                    }
                }
                Text(stringResource(R.string.kitchen_plan_meal), style = MaterialTheme.typography.labelLarge)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    MealSlot.entries.forEachIndexed { index, slot ->
                        SegmentedButton(
                            selected = slot == selectedSlot,
                            onClick = { selectedSlot = slot },
                            shape = SegmentedButtonDefaults.itemShape(index, MealSlot.entries.size),
                            label = { Text(stringResource(slot.labelRes), maxLines = 1) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selectedDay, selectedSlot) }) { Text(stringResource(R.string.kitchen_add)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.kitchen_cancel)) }
        }
    )
}

@Composable
internal fun LocalDate.shortLabel(today: LocalDate): String = when (this) {
    today -> stringResource(R.string.kitchen_today)
    today.plusDays(1) -> stringResource(R.string.kitchen_tomorrow)
    else -> "${dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())} $dayOfMonth"
}
