package com.kvrae.easykitchen.presentation.nutrition

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.local.entity.FoodLog
import com.kvrae.easykitchen.domain.model.EatingTime
import com.kvrae.easykitchen.presentation.scan.DishField
import com.kvrae.easykitchen.presentation.scan.PortionChips
import kotlin.math.roundToInt

/** Changes food that is in the log: how much of it was eaten, when, and its name unless it's a recipe. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditFoodSheet(food: FoodLog, shownName: String, onDismiss: () -> Unit, onSave: (FoodLog) -> Unit) {
    var name by rememberSaveable(food.id) { mutableStateOf(food.name) }
    var time by rememberSaveable(food.id) { mutableStateOf(EatingTime.fromName(food.time)) }
    var portion by rememberSaveable(food.id) { mutableStateOf(1.0) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column {
                Text(shownName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    stringResource(R.string.kitchen_meal_calories, (food.calories * portion).roundToInt()),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column {
                Text(
                    stringResource(R.string.nutrition_edit_portion, food.calories.roundToInt()),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                PortionChips(portion, { portion = it })
            }
            Column {
                Text(stringResource(R.string.nutrition_eaten_at), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                EatingTimeChips(time) { time = it }
            }
            if (food.mealId == null) DishField(name, { name = it }, stringResource(R.string.nutrition_food_name))
            Button(
                onClick = { onSave(food.times(portion).copy(name = name.trim(), time = time.name)) },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text(stringResource(R.string.kitchen_save)) }
        }
    }
}
