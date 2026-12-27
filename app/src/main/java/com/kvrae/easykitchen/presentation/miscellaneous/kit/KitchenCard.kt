package com.kvrae.easykitchen.presentation.miscellaneous.kit

import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** White on the cream page, or a step lighter than the page in the dark. */
val kitchenCardColor: Color
    @Composable get() = with(MaterialTheme.colorScheme) { if (surface.luminance() > 0.5f) Color.White else surfaceVariant }

/** The surface of a card: plain, with a thin line around it. */
@Composable
fun Modifier.kitchenCard(shape: Shape = MaterialTheme.shapes.medium): Modifier = this
    .clip(shape)
    .background(kitchenCardColor)
    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), shape)

/** The app's one card. Put related rows in the same card, split by [CardDivider]. */
@Composable
fun KitchenCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .kitchenCard()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        content = content
    )
}

/**
 * One row of a [KitchenCard] whose rows are separate items of a lazy list, for lists that can get long.
 * Leave no space between the items: the rows join into one card, with a line between them.
 */
@Composable
fun Modifier.kitchenCardRow(isFirst: Boolean, isLast: Boolean): Modifier {
    val line = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val corner = 16.dp
    val top = if (isFirst) corner else 0.dp
    val bottom = if (isLast) corner else 0.dp
    return this
        .clip(RoundedCornerShape(top, top, bottom, bottom))
        .background(kitchenCardColor)
        .drawWithContent {
            drawContent()
            val width = 1.dp.toPx()
            val radius = corner.toPx()
            // The outline goes past the edges shared with other rows, where the clip hides it
            val from = if (isFirst) width / 2 else -radius * 2
            val to = if (isLast) size.height - width / 2 else size.height + radius * 2
            drawRoundRect(line, Offset(width / 2, from), Size(size.width - width, to - from), CornerRadius(radius), style = Stroke(width))
            if (!isLast) drawRect(line, Offset(0f, size.height - width), Size(size.width, width))
        }
}

@Composable
fun CardDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
}

/** A row in a [KitchenCard] that opens another screen. */
@Composable
fun CardRow(
    @DrawableRes icon: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    subtitleLines: Int = 2,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        FoodIcon(icon, size = 24.dp)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = subtitleColor, maxLines = subtitleLines, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * An action, for a row of two or three with equal widths. The icon is above the label, so longer
 * languages keep the tile's full width. Give the row `height(IntrinsicSize.Min)`.
 */
@Composable
fun RowScope.ActionTile(@DrawableRes icon: Int, label: String, onClick: () -> Unit) {
    KitchenCard(
        Modifier
            .weight(1f)
            .fillMaxHeight(),
        onClick = onClick
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FoodIcon(icon, size = 24.dp)
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
