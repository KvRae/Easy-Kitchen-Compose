package com.kvrae.easykitchen.presentation.miscellaneous.kit

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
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
fun mealPlaceholder(name: String?): Painter = painterResource(mealPlaceholderRes(name))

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

@Composable
fun ingredientPlaceholder(name: String?): Painter = painterResource(ingredientPlaceholderRes(name))
