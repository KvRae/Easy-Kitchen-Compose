package com.kvrae.easykitchen.presentation.nutrition

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.easykitchen.domain.model.EatingTime

/** Breakfast, lunch, dinner or snack. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EatingTimeChips(selected: EatingTime, onSelect: (EatingTime) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EatingTime.entries.forEach { time ->
            FilterChip(selected = selected == time, onClick = { onSelect(time) }, label = { Text(stringResource(time.labelRes)) })
        }
    }
}
