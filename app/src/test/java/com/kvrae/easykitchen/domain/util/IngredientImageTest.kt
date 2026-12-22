package com.kvrae.easykitchen.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IngredientImageTest {
    private val base = "https://www.themealdb.com/images/ingredients/"

    @Test
    fun `picture names use lower case and underscores`() {
        assertEquals("${base}coconut_oil-medium.png", ingredientImageUrl("Coconut Oil"))
        assertEquals("${base}corn_on_the_cob-small.png", ingredientImageUrl(" Corn On  The Cob ", IngredientImageSize.SMALL))
    }

    @Test
    fun `no name means no picture`() {
        assertNull(ingredientImageUrl(null))
        assertNull(ingredientImageUrl("  "))
    }

    @Test
    fun `ingredients without a picture get a fitting illustration`() {
        val expected = mapOf(
            "Beef Tenderloin" to IngredientKind.MEAT,
            "Sour Pork Sausage" to IngredientKind.MEAT,
            "Coconut" to IngredientKind.FRUIT,
            "Longan" to IngredientKind.FRUIT,
            "Plantain" to IngredientKind.FRUIT,
            "Kaffir Lime Leaves" to IngredientKind.LEAF,
            "Pandan Leaves" to IngredientKind.LEAF,
            "Morning Glory" to IngredientKind.LEAF,
            "Kampot Pepper" to IngredientKind.SPICE,
            "Pickled Grape Leaves" to IngredientKind.JAR,
            "Pickled Scallion Heads" to IngredientKind.JAR,
            "Pickled Scallion Head Brine" to IngredientKind.JAR,
            "Sirop De Liège" to IngredientKind.JAR,
            "Rice Flour" to IngredientKind.GRAIN,
            "Sticky Rice Flour" to IngredientKind.GRAIN,
            "Tapioca" to IngredientKind.GRAIN,
            "Tempura Flour" to IngredientKind.GRAIN,
            "Wheat Flour" to IngredientKind.GRAIN,
            "Smoked Fish" to IngredientKind.FISH,
            "Baby shrimp" to IngredientKind.FISH,
            "Fish Sauce" to IngredientKind.JAR,
            "Feta Cheese" to IngredientKind.DAIRY,
            "Whipped cream" to IngredientKind.DAIRY,
            "Butternut Squash" to IngredientKind.OTHER,
            "Elbow macaroni" to IngredientKind.GRAIN,
            "Red kidney beans" to IngredientKind.GRAIN,
            "Coconut Milk" to IngredientKind.JAR,
            "Frozen strawberries" to IngredientKind.FRUIT,
            "Taro" to IngredientKind.OTHER
        )
        expected.forEach { (name, kind) -> assertEquals(name, kind, ingredientKind(name)) }
    }

    @Test
    fun `words are matched whole`() {
        assertEquals(IngredientKind.OTHER, ingredientKind("Champagne"))
        assertEquals(IngredientKind.OTHER, ingredientKind("Red Pepper"))
        assertEquals(IngredientKind.OTHER, ingredientKind(null))
        assertEquals(IngredientKind.FRUIT, ingredientKind("Strawberries, Cherries"))
    }
}
