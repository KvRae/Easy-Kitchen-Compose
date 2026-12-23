package com.kvrae.easykitchen.presentation.nutrition

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.local.entity.FoodLog
import com.kvrae.easykitchen.domain.model.EatingTime
import com.kvrae.easykitchen.domain.util.toTypedNumber
import java.time.LocalDate
import java.time.LocalTime

private const val MAX_CALORIES = 5000.0
private const val MAX_GRAMS = 1000.0

/** Adds a food by hand, e.g. from a label. Only the name and the calories are needed. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddFoodSheet(date: LocalDate, onDismiss: () -> Unit, onAdd: (FoodLog) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var calories by rememberSaveable { mutableStateOf("") }
    var protein by rememberSaveable { mutableStateOf("") }
    var carbs by rememberSaveable { mutableStateOf("") }
    var fat by rememberSaveable { mutableStateOf("") }
    var fibre by rememberSaveable { mutableStateOf("") }
    var sugar by rememberSaveable { mutableStateOf("") }
    var time by rememberSaveable { mutableStateOf(EatingTime.atHour(LocalTime.now().hour)) }

    val kcal = calories.toTypedNumber()?.takeIf { it > 0 && it <= MAX_CALORIES }
    fun isValid(grams: String) = grams.isBlank() || grams.toTypedNumber()?.let { it <= MAX_GRAMS } == true
    val nutrientsAreValid = listOf(protein, carbs, fat, fibre, sugar).all(::isValid)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.nutrition_add_food), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            EatingTimeChips(time) { time = it }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(80) },
                label = { Text(stringResource(R.string.nutrition_food_name)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
            NumberField(R.string.nutrition_calories_kcal, calories, isError = calories.isNotBlank() && kcal == null, Modifier.fillMaxWidth()) { calories = it }
            Text(stringResource(R.string.nutrition_optional), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(R.string.kitchen_meal_protein, protein, !isValid(protein), Modifier.weight(1f)) { protein = it }
                NumberField(R.string.kitchen_meal_carbs, carbs, !isValid(carbs), Modifier.weight(1f)) { carbs = it }
                NumberField(R.string.kitchen_meal_fat, fat, !isValid(fat), Modifier.weight(1f)) { fat = it }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(R.string.nutrition_fibre, fibre, !isValid(fibre), Modifier.weight(1f)) { fibre = it }
                NumberField(R.string.nutrition_sugar, sugar, !isValid(sugar), Modifier.weight(1f)) { sugar = it }
            }
            Button(
                onClick = {
                    onAdd(
                        FoodLog(
                            date = date.toString(), time = time.name, name = name.trim(), calories = kcal ?: return@Button,
                            protein = protein.toTypedNumber(), carbs = carbs.toTypedNumber(), fat = fat.toTypedNumber(),
                            fibre = fibre.toTypedNumber(), sugar = sugar.toTypedNumber(),
                        )
                    )
                },
                enabled = name.isNotBlank() && kcal != null && nutrientsAreValid,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text(stringResource(R.string.kitchen_add)) }
        }
    }
}

@Composable
internal fun NumberField(label: Int, value: String, isError: Boolean, modifier: Modifier = Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.take(6)) },
        label = { Text(stringResource(label), maxLines = 1) },
        isError = isError,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
    )
}
