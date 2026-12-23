package com.kvrae.easykitchen.presentation.nutrition

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.Icons
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.kvrae.easykitchen.domain.model.WaterSummary
import com.kvrae.easykitchen.presentation.miscellaneous.kit.FoodIcon
import com.kvrae.easykitchen.presentation.miscellaneous.kit.CardRow
import com.kvrae.easykitchen.presentation.miscellaneous.kit.CardDivider
import com.kvrae.easykitchen.presentation.miscellaneous.kit.KitchenCard
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.kvrae.easykitchen.R
import org.koin.androidx.compose.koinViewModel
import kotlin.math.roundToInt

/** Today's calories, opening My nutrition, and today's drinks, which can be added here. */
@Composable
fun NutritionTodayCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<NutritionViewModel>()
    val state by viewModel.state.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.onShown()
        onPauseOrDispose { }
    }
    NutritionToday(
        eaten = state.summary.total.nutrition.calories,
        target = state.targets?.calories,
        water = state.water,
        onClick = onClick,
        onAddDrink = { viewModel.addWater(GLASS_ML) },
        onRemoveDrink = viewModel::removeLastWater,
        modifier = modifier
    )
}

private const val GLASS_ML = 250

@Composable
internal fun NutritionToday(
    eaten: Double,
    target: Double?,
    water: WaterSummary,
    onClick: () -> Unit,
    onAddDrink: () -> Unit,
    onRemoveDrink: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    KitchenCard(modifier) {
        CardRow(
            icon = R.drawable.food_icon_nutrition,
            title = stringResource(R.string.nutrition_title),
            subtitle = when {
                target != null -> stringResource(R.string.nutrition_home_today, eaten.roundToInt(), target.roundToInt())
                eaten > 0 -> stringResource(R.string.nutrition_home_calories, eaten.roundToInt())
                else -> stringResource(R.string.nutrition_subtitle)
            },
            onClick = onClick
        )
        if (target != null) TodayBar(eaten / target, colors.primary)
        CardDivider()
        Row(
            Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FoodIcon(R.drawable.food_icon_water, size = 24.dp)
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 16.dp)
                    .semantics(mergeDescendants = true) {}
            ) {
                Text(stringResource(R.string.nutrition_drinks_short), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    stringResource(R.string.nutrition_drinks_of, litres(water.ml), litres(water.targetMl)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
            if (water.ml > 0) IconButton(onClick = onRemoveDrink) {
                Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.nutrition_drinks_remove), tint = colors.onSurfaceVariant)
            }
            TextButton(onClick = onAddDrink) {
                Text(stringResource(R.string.nutrition_drinks_add, GLASS_ML), fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
        TodayBar(water.ml.toDouble() / water.targetMl, colors.tertiary)
    }
}

/** Progress towards a target, under its row and in line with its text. The row says it in words. */
@Composable
private fun TodayBar(share: Double, color: Color) {
    LinearProgressIndicator(
        progress = { share.toFloat().coerceIn(0f, 1f) },
        color = color,
        trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        drawStopIndicator = {},
        modifier = Modifier
            .padding(start = 56.dp, end = 16.dp, bottom = 16.dp)
            .fillMaxWidth()
            .height(6.dp)
            .clip(CircleShape)
            .clearAndSetSemantics {}
    )
}
