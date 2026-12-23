package com.kvrae.easykitchen.presentation.scan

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

private val PORTIONS = listOf(0.5 to "½", 1.0 to "1", 1.5 to "1½", 2.0 to "2")

/** The estimated calories and nutrients of a photographed meal, for the foods and portion chosen. */
@Composable
fun MealNutritionContent(
    state: ScanState.Meal,
    onPortion: (Double) -> Unit,
    onTime: (EatingTime) -> Unit,
    onToggleFood: (Int) -> Unit,
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item(key = "saved") {
            Text(
                stringResource(if (state.isSaved) R.string.nutrition_scan_saved else R.string.nutrition_scan_not_saved),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        item(key = "total") { TotalCard(state.meal.dish, state.total) }
        item(key = "portion") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.kitchen_meal_portion),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PORTIONS.forEach { (portion, label) ->
                        FilterChip(
                            selected = state.portion == portion,
                            onClick = { onPortion(portion) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }
        item(key = "time") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.nutrition_eaten_at), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                EatingTimeChips(state.time, onTime)
            }
        }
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
        item(key = "note") {
            Text(
                stringResource(R.string.kitchen_meal_estimate_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TotalCard(dish: String, total: Nutrition) {
    val proteinColor = MaterialTheme.colorScheme.primary
    val carbsColor = MaterialTheme.colorScheme.tertiary
    val fatColor = MaterialTheme.colorScheme.secondary
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            if (dish.isNotBlank()) {
                Text(dish, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                stringResource(R.string.kitchen_meal_calories, total.calories.roundToInt()),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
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
