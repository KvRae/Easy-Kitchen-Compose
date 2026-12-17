package com.kvrae.easykitchen.domain.model

enum class DietType(val label: String) {
    NONE("No preference"),
    VEGETARIAN("Vegetarian"),
    PESCATARIAN("Pescatarian"),
    VEGAN("Vegan"),
}

/** Something a recipe can contain, detected from its ingredient list. */
enum class FoodFlag(val label: String) {
    MEAT("Meat"),
    PORK("Pork"),
    FISH("Fish"),
    SHELLFISH("Shellfish"),
    DAIRY("Dairy"),
    EGGS("Eggs"),
    GLUTEN("Gluten"),
    NUTS("Tree nuts"),
    PEANUTS("Peanuts"),
    SOY("Soy"),
    SESAME("Sesame"),
    ALCOHOL("Alcohol"),
    HONEY("Honey"),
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
    ALCOHOL("Alcohol", FoodFlag.ALCOHOL),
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
