package com.kvrae.easykitchen.presentation.miscellaneous.kit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.kvrae.easykitchen.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

/** A small label on a recipe card, e.g. "Ready to cook" or "Uses milk". */
data class CardBadge(val text: String, val icon: ImageVector? = null, val strong: Boolean = false)

/** Clickable that also gives the card a soft squish while pressed. */
@Composable
private fun Modifier.pressable(onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.96f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "press"
    )
    return this
        .scale(scale)
        .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
}

/** Icon in a soft square: the one icon holder for section titles and cards. */
@Composable
fun IconBadge(icon: ImageVector, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(36.dp)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
    }
}

/** Section title used across Home and Meals: icon in a soft square, serif title, optional action. */
@Composable
fun SectionHeader(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            subtitle?.let {
                Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (actionLabel != null && onAction != null) {
            // Shifted by the button's own padding, so its text ends at the content edge
            TextButton(onClick = onAction, modifier = Modifier.offset(x = 12.dp)) { Text(actionLabel, fontWeight = FontWeight.SemiBold) }
        }
    }
}

/** Heart that pops when a recipe is saved. */
@Composable
fun SaveButton(isSaved: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val pop = remember { Animatable(1f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(isSaved) {
        if (first) {
            first = false
            return@LaunchedEffect
        }
        if (isSaved) {
            pop.snapTo(0.6f)
            pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMedium))
        }
    }
    Box(
        modifier = modifier
            .size(36.dp)
            .scale(pop.value)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.32f))
            .clickable(role = Role.Button, onClickLabel = stringResource(if (isSaved) R.string.shell_remove_from_saved else R.string.shell_save_recipe), onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            if (isSaved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = stringResource(if (isSaved) R.string.shell_saved else R.string.shell_save),
            tint = if (isSaved) MaterialTheme.colorScheme.primary else Color.White,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun Badge(badge: CardBadge, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(if (badge.strong) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.45f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val tint = if (badge.strong) MaterialTheme.colorScheme.onPrimary else Color.White
        badge.icon?.let { Icon(it, contentDescription = null, tint = tint, modifier = Modifier.size(12.dp)) }
        Text(badge.text, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = tint, maxLines = 1)
    }
}

/**
 * Tall photo card for horizontal rows: the photo fills the card, the title sits on a soft
 * gradient, with an optional badge and save heart.
 */
@Composable
fun RecipeCard(
    title: String?,
    image: String?,
    meta: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 168.dp,
    height: Dp = 224.dp,
    badge: CardBadge? = null,
    isSaved: Boolean? = null,
    onToggleSave: (() -> Unit)? = null,
) {
    val name = LocalRecipeTexts.current.meal(title)
    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .pressable(onClick)
            .clip(MaterialTheme.shapes.large)
    ) {
        AsyncImage(
            model = image,
            placeholder = mealPlaceholder(title),
            error = mealPlaceholder(title),
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.82f)))
        )
        Row(
            Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            badge?.let { Badge(it) }
            Spacer(Modifier.weight(1f))
            if (isSaved != null && onToggleSave != null) SaveButton(isSaved, onToggleSave)
        }
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp)
        ) {
            Text(
                name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            meta?.takeIf { it.isNotBlank() }?.let {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(Icons.Rounded.Place, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(12.dp))
                    Text(it, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** Grid tile for the Meals tab: square photo with badge and heart, title and meta underneath. */
@Composable
fun RecipeTile(
    title: String?,
    image: String?,
    area: String?,
    category: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: CardBadge? = null,
    isSaved: Boolean = false,
    onToggleSave: () -> Unit,
) {
    val texts = LocalRecipeTexts.current
    val name = texts.meal(title)
    Column(modifier = modifier.pressable(onClick)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(MaterialTheme.shapes.large)
        ) {
            AsyncImage(
                model = image,
                placeholder = mealPlaceholder(title),
                error = mealPlaceholder(title),
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                badge?.let { Badge(it) }
                Spacer(Modifier.weight(1f))
                SaveButton(isSaved, onToggleSave)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        val meta = listOfNotNull(
            area?.takeIf { it.isNotBlank() && !it.equals("Unknown", ignoreCase = true) }?.let(texts::area),
            category?.takeIf { it.isNotBlank() }?.let(texts::category)
        ).joinToString(" · ")
        if (meta.isNotEmpty()) {
            Row(
                Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(Icons.Rounded.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
