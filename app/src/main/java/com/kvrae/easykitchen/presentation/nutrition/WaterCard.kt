package com.kvrae.easykitchen.presentation.nutrition

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.domain.model.WaterSummary
import com.kvrae.easykitchen.presentation.miscellaneous.kit.IconBadge
import java.text.NumberFormat

private val DRINKS_ML = listOf(250, 500)

/** Litres with up to two decimals: 0.75, 1.5, 2. */
@Composable
internal fun litres(ml: Int): String =
    NumberFormat.getNumberInstance().apply { maximumFractionDigits = 2 }.format(ml / 1000.0)

/** Drinks of a day next to the target, with buttons to add a glass or a bottle. */
@Composable
fun WaterCard(water: WaterSummary, onAdd: (ml: Int) -> Unit, onRemoveLast: () -> Unit, modifier: Modifier = Modifier, showHint: Boolean = false) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(R.drawable.food_icon_water)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                Text(stringResource(R.string.nutrition_drinks), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    stringResource(R.string.nutrition_drinks_of, litres(water.ml), litres(water.targetMl)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (water.ml > 0) IconButton(onClick = onRemoveLast) {
                Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.nutrition_drinks_remove), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        LinearProgressIndicator(
            progress = { (water.ml.toFloat() / water.targetMl).coerceIn(0f, 1f) },
            trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
            drawStopIndicator = {},
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .clearAndSetSemantics {}
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DRINKS_ML.forEach { ml ->
                FilledTonalButton(onClick = { onAdd(ml) }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.nutrition_drinks_add, ml), maxLines = 1)
                }
            }
        }
        if (showHint) Text(
            stringResource(R.string.nutrition_drinks_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
