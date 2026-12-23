package com.kvrae.easykitchen.domain.model

import com.kvrae.easykitchen.domain.util.MeasureScaler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeTextsTest {

    private val french = RecipeTexts(
        language = "fr",
        meals = mapOf("chicken pie" to "Tourte au poulet", "crepes" to "Crêpes"),
        ingredients = mapOf("eggs" to "Œufs"),
        measures = mapOf("# cups" to "# tasses", "# cup (# ml)" to "# tasse (# ml)", "#-# cloves" to "#-# gousses", "juice of #" to "jus de #", "# broken" to "cassé"),
        areas = mapOf("tunisian" to "Tunisienne"),
        categories = mapOf("chicken" to "Poulet"),
        steps = mapOf("1" to listOf("Mélanger.", "Cuire.")),
    )
    private val arabic = RecipeTexts("ar", meals = mapOf("chicken pie" to "فطيرة الدجاج بالقشدة"), ingredients = mapOf("eggs" to "بيض", "pomegranate" to "رمّان أحمر"))

    @Test
    fun `texts are found whatever the case and spaces`() {
        assertEquals("Tourte au poulet", french.meal(" Chicken  PIE"))
        assertEquals("Tunisienne", french.area("Tunisian"))
    }

    @Test
    fun `texts without a translation stay in English`() {
        assertEquals("Bakewell tart", french.meal("Bakewell tart"))
        assertEquals("3 sheets", french.measure("3 sheets"))
        assertEquals("", french.meal(null as String?))
        assertEquals("Eggs", RecipeTexts.English.ingredient("Eggs"))
    }

    @Test
    fun `measures keep every number in its place`() {
        assertEquals("2 tasses", french.measure("2 Cups"))
        assertEquals("1 1/2 tasses", french.measure("1 1/2 cups"))
        assertEquals("1½ tasses", french.measure("1½ cups"))
        assertEquals("1 tasse (240 ml)", french.measure("1 cup (240 ml)"))
        assertEquals("jus de ½", french.measure("Juice of ½"))
    }

    @Test
    fun `a translated measure can still be scaled`() {
        assertEquals("3 tasses", MeasureScaler.scale(french.measure("1 1/2 cups"), 2.0))
        assertEquals("4–6 gousses", MeasureScaler.scale(french.measure("2-3 cloves"), 2.0))
    }

    @Test
    fun `a measure translation that lost a number is not used`() {
        assertEquals("2 broken", french.measure("2 broken"))
    }

    @Test
    fun `steps are only translated when there are as many as in English`() {
        assertEquals(listOf("Mélanger.", "Cuire."), french.steps("1", listOf("Mix.", "Bake.")))
        assertEquals(listOf("Mix.", "Rest.", "Bake."), french.steps("1", listOf("Mix.", "Rest.", "Bake.")))
        assertEquals(listOf("Mix."), french.steps("2", listOf("Mix.")))
    }

    @Test
    fun `search works in both languages, with or without accents`() {
        assertTrue(french.matchesMeal("poulet", "Chicken Pie", "British", "Chicken"))
        assertTrue(french.matchesMeal("chicken", "Chicken Pie", "British", "Chicken"))
        assertTrue(french.matchesMeal("crepe", "Crepes", null, null))
        assertTrue(french.matchesIngredient("oeuf", "Eggs"))
        assertTrue(french.matchesMeal("tunisienne", "Brik", "Tunisian", null))
        assertFalse(french.matchesMeal("boeuf", "Chicken Pie", "British", "Chicken"))
    }

    @Test
    fun `Arabic search ignores vowel marks and letter variants`() {
        assertTrue(arabic.matchesMeal("دجاج", "Chicken Pie", null, null))
        assertTrue(arabic.matchesMeal("القشده", "Chicken Pie", null, null))
        assertTrue(arabic.matchesIngredient("رمان احمر", "Pomegranate"))
    }
}
