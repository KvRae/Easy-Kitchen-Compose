package com.kvrae.easykitchen.data.mapper

import com.kvrae.easykitchen.data.local.converters.MealTypeConverters
import com.kvrae.easykitchen.data.remote.datasource.utils.testMeal
import com.kvrae.easykitchen.data.remote.dto.RecipeCredit
import com.kvrae.easykitchen.data.remote.dto.asMealDetail
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MealCreditTest {
    private val credit = RecipeCredit(source = "Wikibooks Cookbook", license = "CC BY-SA 4.0", photoAuthor = "Jane", photoLicense = "CC BY 2.0")

    @Test
    fun `credit survives the cache and reaches the recipe page`() {
        val converters = MealTypeConverters()
        val cached = testMeal("Tajine").copy(credit = credit).toEntity()
        val restored = cached.copy(credit = converters.toCredit(converters.fromCredit(cached.credit)))
        assertEquals(credit, restored.toResponse().asMealDetail().credit)
    }

    @Test
    fun `recipes without a credit stay without one`() {
        val converters = MealTypeConverters()
        assertNull(converters.toCredit(converters.fromCredit(null)))
        assertNull(testMeal("Tajine").toEntity().toResponse().asMealDetail().credit)
    }

    @Test
    fun `lines name the author and licence`() {
        assertEquals("Wikibooks Cookbook, CC BY-SA 4.0", credit.recipeLine)
        assertEquals("Jane, CC BY 2.0", credit.photoLine)
        assertEquals("Wikibooks Cookbook, CC BY 2.0", credit.copy(photoAuthor = "").photoLine)
        assertNull(RecipeCredit().recipeLine)
        assertNull(RecipeCredit().photoLine)
    }

    @Test
    fun `the server's credit is read`() {
        val json = """{"source":"Public Domain Recipes","license":"Unlicense","photoAuthor":"","photoLicense":"Unlicense"}"""
        assertEquals("Public Domain Recipes, Unlicense", Json.decodeFromString<RecipeCredit>(json).photoLine)
    }
}
