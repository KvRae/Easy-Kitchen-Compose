package com.kvrae.easykitchen.domain.util

import com.kvrae.easykitchen.domain.model.FoodFlag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DietAnalyzerPerformanceTest {

    @Test
    fun `cached results match fresh ones and ignore spacing and case`() {
        val first = DietAnalyzer.flagsFor("Chicken  Stock")
        assertEquals(first, DietAnalyzer.flagsFor("chicken stock"))
        assertTrue(FoodFlag.MEAT in first)
        assertTrue(FoodFlag.MEAT !in DietAnalyzer.flagsFor("Vegetable Stock"))
        assertTrue(FoodFlag.ALCOHOL !in DietAnalyzer.flagsFor("Red Wine Vinegar"))
    }

    @Test
    fun `a full recipe list is analysed quickly`() {
        // ~300 recipes x 20 ingredients, all different names so nothing comes from the cache.
        val names = (0 until 6_000).map { "ingredient number $it with butter" }
        val start = System.nanoTime()
        names.forEach { DietAnalyzer.flagsFor(it) }
        val ms = (System.nanoTime() - start) / 1_000_000
        println("DietAnalyzer: 6000 ingredients in $ms ms")
        // Before the fix this took several seconds; generous bound to stay stable on CI.
        assertTrue("took $ms ms", ms < 2_000)
    }
}
