package com.kvrae.easykitchen.presentation.miscellaneous.kit

import androidx.annotation.DrawableRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.domain.util.IngredientKind
import com.kvrae.easykitchen.domain.util.ingredientKind

private val mealPlaceholders = listOf(
    R.drawable.placeholder_meal_bowl,
    R.drawable.placeholder_meal_pot,
    R.drawable.placeholder_meal_cloche
)

/** The illustration for a recipe without a picture. A recipe always gets the same one. */
@DrawableRes
fun mealPlaceholderRes(name: String?): Int =
    mealPlaceholders[Math.floorMod(name.orEmpty().trim().lowercase().hashCode(), mealPlaceholders.size)]

@Composable
fun mealPlaceholder(name: String?): Painter =
    placeholder(mealPlaceholderRes(name), MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), share = 0.5f)

@DrawableRes
fun ingredientPlaceholderRes(name: String?): Int = when (ingredientKind(name)) {
    IngredientKind.JAR -> R.drawable.placeholder_ingredient_jar
    IngredientKind.GRAIN -> R.drawable.placeholder_ingredient_grain
    IngredientKind.LEAF -> R.drawable.placeholder_ingredient_leaf
    IngredientKind.MEAT -> R.drawable.placeholder_ingredient_meat
    IngredientKind.FISH -> R.drawable.placeholder_ingredient_fish
    IngredientKind.DAIRY -> R.drawable.placeholder_ingredient_cheese
    IngredientKind.SPICE -> R.drawable.placeholder_ingredient_spice
    IngredientKind.FRUIT -> R.drawable.placeholder_ingredient_fruit
    IngredientKind.OTHER -> R.drawable.placeholder_ingredient_basket
}

/** On a card filled with the primary colour, pass another [tint]. */
@Composable
fun ingredientPlaceholder(name: String?, tint: Color = MaterialTheme.colorScheme.primary): Painter =
    placeholder(ingredientPlaceholderRes(name), tint, Color.Transparent, share = 0.75f)

@Composable
private fun placeholder(@DrawableRes icon: Int, tint: Color, background: Color, share: Float): Painter {
    val drawing = painterResource(icon)
    return remember(drawing, tint, background, share) { PlaceholderPainter(drawing, tint, background, share) }
}

/** Fills any shape with [background] and draws the icon in the middle, [share] of the shorter side. */
private class PlaceholderPainter(
    private val icon: Painter,
    private val tint: Color,
    private val background: Color,
    private val share: Float,
) : Painter() {
    override val intrinsicSize = Size.Unspecified

    override fun DrawScope.onDraw() {
        drawRect(background)
        val side = size.minDimension * share
        translate((size.width - side) / 2, (size.height - side) / 2) {
            with(icon) { draw(Size(side, side), colorFilter = ColorFilter.tint(tint)) }
        }
    }
}
