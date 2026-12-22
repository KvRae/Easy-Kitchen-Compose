package com.kvrae.easykitchen.domain.util

import com.kvrae.easykitchen.utils.INGREDIENT_IMAGE_URL
import java.util.Locale

/** TheMealDB's picture sizes. The medium one is large enough for cards and exists for more ingredients than the original. */
enum class IngredientImageSize(val suffix: String) { SMALL("-small"), MEDIUM("-medium") }

/** TheMealDB names its files in lower case with underscores. Names with spaces only work for some ingredients. */
fun ingredientImageUrl(name: String?, size: IngredientImageSize = IngredientImageSize.MEDIUM): String? {
    val file = name?.trim()?.lowercase(Locale.ROOT)?.replace(Regex("\\s+"), "_")
    return if (file.isNullOrEmpty()) null else "$INGREDIENT_IMAGE_URL$file${size.suffix}.png"
}

/** What to draw for an ingredient that has no picture. */
enum class IngredientKind { JAR, GRAIN, LEAF, MEAT, SPICE, FRUIT, OTHER }

private val keywords = listOf(
    // The first match wins: "rice vinegar" is a jar, "pickled grape leaves" too
    IngredientKind.JAR to "pickled pickle brine syrup sirop sauce paste oil vinegar molasses honey jam chutney ketchup mustard mayonnaise stock",
    IngredientKind.LEAF to "leaf leave herb mint basil parsley coriander cilantro dill thyme sage oregano rosemary tarragon chive spinach lettuce cabbage kale glory",
    IngredientKind.GRAIN to "flour rice tapioca oat semolina cornmeal couscous quinoa bulgur barley bean lentil starch sugar",
    IngredientKind.MEAT to "beef pork lamb veal goat chicken duck turkey sausage ham bacon steak mince tenderloin brisket chorizo",
    IngredientKind.SPICE to "peppercorn powder spice cumin cinnamon paprika turmeric nutmeg cardamom salt masala seed",
    IngredientKind.FRUIT to "coconut longan plantain banana lime lemon orange apple pear mango berry cherry grape peach plum apricot fig date melon pineapple papaya"
).map { (kind, words) -> kind to words.split(' ').toSet() }

fun ingredientKind(name: String?): IngredientKind {
    val words = name.orEmpty().lowercase(Locale.ROOT).split(Regex("[^\\p{L}]+")).filter { it.isNotEmpty() }
    // A single ground pepper ("Kampot Pepper") is a spice, unlike "Red Pepper" or "Bell Peppers"
    val vegetablePepper = setOf("red", "green", "yellow", "orange", "bell", "sweet", "romano")
    if (words.lastOrNull() == "pepper" && words.none { it in vegetablePepper }) return IngredientKind.SPICE
    if (words.any { it == "pepper" || it == "peppers" }) return IngredientKind.OTHER
    val forms = words.flatMap { listOf(it, it.removeSuffix("s"), it.removeSuffix("es"), it.replace(Regex("ies$"), "y")) }.toSet()
    return keywords.firstOrNull { (_, set) -> forms.any { it in set } }?.first ?: IngredientKind.OTHER
}
