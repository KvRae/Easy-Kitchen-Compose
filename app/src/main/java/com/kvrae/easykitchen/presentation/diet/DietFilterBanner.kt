package com.kvrae.easykitchen.presentation.diet

import com.kvrae.easykitchen.presentation.miscellaneous.kit.isShortWindow
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kvrae.easykitchen.R

/** Shows that recipes are filtered by the diet profile, with a switch to show everything. */
@Composable
fun DietFilterBanner(
    summary: String,
    enabled: Boolean,
    hiddenCount: Int,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val short = isShortWindow()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = if (short) 2.dp else 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
            .padding(start = 12.dp, end = 8.dp, top = if (short) 0.dp else 6.dp, bottom = if (short) 0.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Eco, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(10.dp))
        val title: @Composable (Modifier) -> Unit = { textModifier ->
            Text(
                text = stringResource(if (enabled) R.string.recipes_diet_matching else R.string.recipes_diet_showing_all),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                modifier = textModifier
            )
        }
        val details: @Composable (Modifier) -> Unit = { textModifier ->
            Text(
                text = if (enabled && hiddenCount > 0) {
                    pluralStringResource(R.plurals.recipes_diet_hidden, hiddenCount, summary, hiddenCount)
                } else summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = textModifier
            )
        }
        if (short) {
            Row(Modifier.weight(1f)) {
                title(Modifier.alignByBaseline())
                Spacer(Modifier.size(10.dp))
                details(Modifier.weight(1f).alignByBaseline())
            }
        } else {
            Column(Modifier.weight(1f)) {
                title(Modifier)
                details(Modifier)
            }
        }
        Switch(checked = enabled, onCheckedChange = onToggle)
    }
}
