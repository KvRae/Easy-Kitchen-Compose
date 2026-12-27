package com.kvrae.easykitchen.presentation.scan

import com.kvrae.easykitchen.presentation.miscellaneous.kit.CardRow
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import com.kvrae.easykitchen.domain.util.toTypedNumber
import com.kvrae.easykitchen.presentation.nutrition.NumberField
import com.kvrae.easykitchen.presentation.miscellaneous.kit.kitchenCard
import com.kvrae.easykitchen.presentation.miscellaneous.kit.CardDivider
import com.kvrae.easykitchen.presentation.miscellaneous.kit.KitchenCard
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.kvrae.easykitchen.presentation.nutrition.EatingTimeChips
import com.kvrae.easykitchen.domain.model.EatingTime
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.domain.model.MealFood
import com.kvrae.easykitchen.domain.model.Nutrition
import com.kvrae.easykitchen.domain.model.ScanConfidence
import kotlin.math.roundToInt

/** Parts of what is on the photo. Also used to change food that is already in the log. */
internal val PORTIONS = listOf(
    0.25 to R.string.kitchen_portion_quarter,
    0.5 to R.string.kitchen_portion_half,
    0.75 to R.string.kitchen_portion_three_quarters,
    1.0 to R.string.kitchen_portion_all,
    2.0 to R.string.kitchen_portion_double,
)
private const val MAX_GRAMS = 5000.0
private const val MAX_DISH = 80

/** The estimated calories and nutrients of a photographed meal. First what only the user knows: which dish, and how much of it. */
@Composable
fun MealNutritionContent(
    state: ScanState.Meal,
    onPortion: (Double) -> Unit,
    onTime: (EatingTime) -> Unit,
    onToggleFood: (Int) -> Unit,
    onRename: (String) -> Unit,
    onCorrect: (String) -> Unit,
    onShare: () -> Unit,
) {
    var correcting by rememberSaveable { mutableStateOf(false) }
    var weighing by rememberSaveable { mutableStateOf(false) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item(key = "dish") { DishCard(state, onWrongDish = { correcting = true }, onPortion = onPortion, onOtherAmount = { weighing = true }) }
        item(key = "saved") {
            Text(
                stringResource(if (state.isSaved) R.string.nutrition_scan_saved else R.string.nutrition_scan_not_saved),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        item(key = "time") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.nutrition_eaten_at), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                EatingTimeChips(state.time, onTime)
            }
        }
        item(key = "total") { TotalCard(state.total) }
        item(key = "foods") {
            Column {
                Text(
                    stringResource(R.string.kitchen_meal_foods),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    stringResource(R.string.kitchen_scan_untick),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        itemsIndexed(state.meal.foods) { index, food ->
            FoodRow(food, state.portion, included = index !in state.excluded, onToggle = { onToggleFood(index) })
        }
        item(key = "share") {
            KitchenCard {
                CardRow(
                    icon = R.drawable.food_icon_share_recipe,
                    title = stringResource(R.string.community_share_meal),
                    subtitle = stringResource(R.string.community_share_meal_hint),
                    onClick = onShare
                )
            }
        }
        item(key = "note") {
            Text(
                stringResource(R.string.kitchen_meal_estimate_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (correcting) DishDialog(
        current = state.meal.dish,
        onDismiss = { correcting = false },
        onRename = { correcting = false; onRename(it) },
        onCorrect = { correcting = false; onCorrect(it) }
    )
    if (weighing) GramsDialog(
        current = state.wholeGrams * state.portion,
        onDismiss = { weighing = false },
        onGrams = { weighing = false; onPortion(it / state.wholeGrams) }
    )
}

@Composable
private fun DishCard(state: ScanState.Meal, onWrongDish: () -> Unit, onPortion: (Double) -> Unit, onOtherAmount: () -> Unit) {
    KitchenCard {
        Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(state.meal.dish.ifBlank { stringResource(R.string.nutrition_scanned_meal) }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    stringResource(R.string.kitchen_meal_calories, state.total.calories.roundToInt()) + " · " +
                        stringResource(R.string.kitchen_meal_grams, (state.wholeGrams * state.portion).roundToInt()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onWrongDish, enabled = !state.isCorrecting) { Text(stringResource(R.string.kitchen_meal_wrong_dish), fontWeight = FontWeight.SemiBold) }
        }
        if (state.isCorrecting) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(
                stringResource(R.string.kitchen_meal_analyzing),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(16.dp).semantics { liveRegion = LiveRegionMode.Polite }
            )
        } else {
            CardDivider()
            Column(Modifier.padding(16.dp)) {
                Text(stringResource(R.string.kitchen_meal_portion), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                PortionChips(state.portion, onPortion) {
                    val isOther = PORTIONS.none { it.first == state.portion }
                    FilterChip(
                        selected = isOther,
                        enabled = state.wholeGrams > 0,
                        onClick = onOtherAmount,
                        label = {
                            Text(
                                if (isOther) stringResource(R.string.kitchen_meal_grams, (state.wholeGrams * state.portion).roundToInt())
                                else stringResource(R.string.kitchen_portion_other)
                            )
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PortionChips(portion: Double, onPortion: (Double) -> Unit, more: @Composable () -> Unit = {}) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PORTIONS.forEach { (part, label) ->
            FilterChip(selected = portion == part, onClick = { onPortion(part) }, label = { Text(stringResource(label)) })
        }
        more()
    }
}

@Composable
internal fun DishField(value: String, onChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.take(MAX_DISH)) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun DishDialog(current: String, onDismiss: () -> Unit, onRename: (String) -> Unit, onCorrect: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.kitchen_meal_what_is_it)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (current.isNotBlank()) Text(stringResource(R.string.kitchen_meal_we_thought, current))
                DishField(name, { name = it }, stringResource(R.string.kitchen_meal_dish))
                Text(stringResource(R.string.kitchen_meal_again_hint), style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = { onCorrect(name) }, enabled = name.isNotBlank()) { Text(stringResource(R.string.kitchen_meal_estimate_again)) } },
        dismissButton = { TextButton(onClick = { onRename(name) }, enabled = name.isNotBlank()) { Text(stringResource(R.string.kitchen_meal_only_rename)) } }
    )
}

@Composable
private fun GramsDialog(current: Double, onDismiss: () -> Unit, onGrams: (Double) -> Unit) {
    var text by rememberSaveable { mutableStateOf(current.roundToInt().toString()) }
    val grams = text.toTypedNumber()?.takeIf { it > 0 && it <= MAX_GRAMS }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.kitchen_meal_portion)) },
        text = { NumberField(R.string.kitchen_portion_grams, text, isError = text.isNotBlank() && grams == null, Modifier.fillMaxWidth()) { text = it } },
        confirmButton = { TextButton(onClick = { grams?.let(onGrams) }, enabled = grams != null) { Text(stringResource(R.string.kitchen_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.kitchen_cancel)) } }
    )
}

@Composable
private fun TotalCard(total: Nutrition) {
    val proteinColor = MaterialTheme.colorScheme.primary
    val carbsColor = MaterialTheme.colorScheme.tertiary
    val fatColor = MaterialTheme.colorScheme.secondary
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .kitchenCard()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        total.energyShares()?.let { (protein, carbs, fat) ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                listOf(protein to proteinColor, carbs to carbsColor, fat to fatColor).forEach { (share, color) ->
                    if (share > 0f) {
                        Box(
                            Modifier
                                .weight(share)
                                .fillMaxHeight()
                                .background(color)
                        )
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Nutrient(stringResource(R.string.kitchen_meal_protein), total.protein, proteinColor, Modifier.weight(1f))
            Nutrient(stringResource(R.string.kitchen_meal_carbs), total.carbs, carbsColor, Modifier.weight(1f))
            Nutrient(stringResource(R.string.kitchen_meal_fat), total.fat, fatColor, Modifier.weight(1f))
        }
        Text(
            stringResource(R.string.kitchen_meal_fibre_sugar, total.fibre.roundToInt(), total.sugar.roundToInt()),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun Nutrient(label: String, grams: Double, color: Color, modifier: Modifier = Modifier) {
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            stringResource(R.string.kitchen_meal_grams, grams.roundToInt()),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun FoodRow(food: MealFood, portion: Double, included: Boolean, onToggle: () -> Unit) {
    val nutrition = food.nutrition * portion
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Checkbox, onClick = onToggle)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = included, onCheckedChange = null, modifier = Modifier.padding(12.dp))
        Column(Modifier.weight(1f)) {
            Text(food.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            val amount = stringResource(R.string.kitchen_meal_grams, (food.grams * portion).roundToInt())
            val notSure = stringResource(R.string.kitchen_scan_not_sure)
            Text(
                if (food.confidence == ScanConfidence.LOW) "$amount · $notSure" else amount,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                stringResource(
                    R.string.kitchen_meal_food_nutrients,
                    nutrition.protein.roundToInt(), nutrition.carbs.roundToInt(), nutrition.fat.roundToInt()
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            stringResource(R.string.kitchen_meal_calories, nutrition.calories.roundToInt()),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}
