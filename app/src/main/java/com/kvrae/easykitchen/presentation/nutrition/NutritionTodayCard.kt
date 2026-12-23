package com.kvrae.easykitchen.presentation.nutrition

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.presentation.miscellaneous.kit.IconBadge
import org.koin.androidx.compose.koinViewModel
import kotlin.math.roundToInt

/** Today's calories on Home, opening My nutrition, and the drinks, which can be added here. */
@Composable
fun NutritionTodayCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<NutritionViewModel>()
    val state by viewModel.state.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.onShown()
        onPauseOrDispose { }
    }
    val eaten = state.summary.total.nutrition.calories
    val target = state.targets?.calories
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CaloriesRow(eaten, target, onClick)
        WaterCard(state.water, viewModel::addWater, viewModel::removeLastWater)
    }
}

@Composable
private fun CaloriesRow(eaten: Double, target: Double?, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(R.drawable.food_icon_nutrition)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.nutrition_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                when {
                    target != null -> stringResource(R.string.nutrition_home_today, eaten.roundToInt(), target.roundToInt())
                    eaten > 0 -> stringResource(R.string.nutrition_home_calories, eaten.roundToInt())
                    else -> stringResource(R.string.nutrition_subtitle)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (target != null) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (eaten / target).toFloat().coerceIn(0f, 1f) },
                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                    drawStopIndicator = {},
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .clearAndSetSemantics {}
                )
            }
        }
    }
}
