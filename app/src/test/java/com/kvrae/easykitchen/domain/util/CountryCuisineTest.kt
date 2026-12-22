package com.kvrae.easykitchen.domain.util

import org.junit.Assert.assertEquals
import org.junit.Test

class CountryCuisineTest {
    @Test
    fun `maps countries to catalogue cuisines`() {
        assertEquals("Tunisian", cuisineForCountryCode("TN"))
        assertEquals("Algerian", cuisineForCountryCode("DZ"))
        assertEquals("Saudi Arabian", cuisineForCountryCode("sa"))
        assertEquals("American", cuisineForCountryCode("US"))
    }

    @Test
    fun `countries without recipes are unknown`() {
        assertEquals(UNKNOWN_CUISINE, cuisineForCountryCode("IS"))
        assertEquals(UNKNOWN_CUISINE, cuisineForCountryCode(""))
        assertEquals(UNKNOWN_CUISINE, cuisineForCountryCode(null))
    }
}
