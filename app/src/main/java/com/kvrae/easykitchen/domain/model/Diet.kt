package com.kvrae.easykitchen.domain.model

import androidx.annotation.StringRes
import com.kvrae.easykitchen.R

/** [label] is English (chef prompt, tests); show [labelRes] in the UI. */
enum class DietType(val label: String, @StringRes val labelRes: Int) {
    NONE("No preference", R.string.kitchen_diet_type_none),
    VEGETARIAN("Vegetarian", R.string.kitchen_diet_type_vegetarian),
    PESCATARIAN("Pescatarian", R.string.kitchen_diet_type_pescatarian),
    VEGAN("Vegan", R.string.kitchen_diet_type_vegan),
}

/** Something a recipe can contain, detected from its ingredient list. */
enum class FoodFlag(val label: String, @StringRes val labelRes: Int) {
    MEAT("Meat", R.string.kitchen_food_flag_meat),
    PORK("Pork", R.string.kitchen_food_flag_pork),
    FISH("Fish", R.string.kitchen_food_flag_fish),
    SHELLFISH("Shellfish", R.string.kitchen_food_flag_shellfish),
    DAIRY("Dairy", R.string.kitchen_food_flag_dairy),
    EGGS("Eggs", R.string.kitchen_food_flag_eggs),
    GLUTEN("Gluten", R.string.kitchen_food_flag_gluten),
    NUTS("Tree nuts", R.string.kitchen_food_flag_nuts),
    PEANUTS("Peanuts", R.string.kitchen_food_flag_peanuts),
    SOY("Soy", R.string.kitchen_food_flag_soy),
    SESAME("Sesame", R.string.kitchen_food_flag_sesame),
    ALCOHOL("Alcohol", R.string.kitchen_food_flag_alcohol),
    HONEY("Honey", R.string.kitchen_food_flag_honey),
}

/** Allergies and things the user wants to avoid, on top of their diet. */
enum class Avoid(val label: String, val flag: FoodFlag) {
    GLUTEN("Gluten", FoodFlag.GLUTEN),
    DAIRY("Dairy", FoodFlag.DAIRY),
    EGGS("Eggs", FoodFlag.EGGS),
    NUTS("Tree nuts", FoodFlag.NUTS),
    PEANUTS("Peanuts", FoodFlag.PEANUTS),
    FISH("Fish", FoodFlag.FISH),
    SHELLFISH("Shellfish", FoodFlag.SHELLFISH),
    SOY("Soy", FoodFlag.SOY),
    SESAME("Sesame", FoodFlag.SESAME),
    PORK("Pork", FoodFlag.PORK),
    ALCOHOL("Alcohol", FoodFlag.ALCOHOL);

    /** Display name; same wording as the matching [FoodFlag]. */
    @get:StringRes
    val labelRes: Int get() = flag.labelRes
}

data class DietProfile(
    val diet: DietType = DietType.NONE,
    val avoid: Set<Avoid> = emptySet(),
) {
    val isActive: Boolean get() = diet != DietType.NONE || avoid.isNotEmpty()

    /** Flags a recipe must not contain for this profile. */
    val excludedFlags: Set<FoodFlag>
        get() = avoid.map { it.flag }.toSet() + when (diet) {
            DietType.NONE -> emptySet()
            DietType.PESCATARIAN -> setOf(FoodFlag.MEAT, FoodFlag.PORK)
            DietType.VEGETARIAN -> setOf(FoodFlag.MEAT, FoodFlag.PORK, FoodFlag.FISH, FoodFlag.SHELLFISH)
            DietType.VEGAN -> setOf(
                FoodFlag.MEAT, FoodFlag.PORK, FoodFlag.FISH, FoodFlag.SHELLFISH,
                FoodFlag.DAIRY, FoodFlag.EGGS, FoodFlag.HONEY
            )
        }

    /** Short human summary, e.g. "Vegetarian · no gluten, nuts". */
    fun summary(): String = listOfNotNull(
        diet.label.takeIf { diet != DietType.NONE },
        avoid.takeIf { it.isNotEmpty() }?.joinToString(", ", prefix = "no ") { it.label.lowercase() }
    ).joinToString(" · ")
}

/** Result of checking one recipe against a [DietProfile]. */
data class DietCheck(
    val flags: Set<FoodFlag>,
    /** Flags that break the profile, with the ingredients that triggered them. */
    val conflicts: Map<FoodFlag, List<String>>,
) {
    val isCompatible: Boolean get() = conflicts.isEmpty()
}
