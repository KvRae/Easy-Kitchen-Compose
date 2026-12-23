package com.kvrae.easykitchen.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MeasureScalerTest {

    @Test
    fun `parses common quantity forms`() {
        assertEquals(1.5, MeasureScaler.parse("1 1/2")!!, 1e-9)
        assertEquals(0.5, MeasureScaler.parse("1/2")!!, 1e-9)
        assertEquals(0.5, MeasureScaler.parse("½")!!, 1e-9)
        assertEquals(2.25, MeasureScaler.parse("2¼")!!, 1e-9)
        assertEquals(1.5, MeasureScaler.parse("1,5")!!, 1e-9)
        assertNull(MeasureScaler.parse("1/0"))
        assertNull(MeasureScaler.parse("pinch"))
    }

    @Test
    fun `formats with kitchen fractions`() {
        assertEquals("1½", MeasureScaler.format(1.5))
        assertEquals("⅓", MeasureScaler.format(1.0 / 3))
        assertEquals("2¾", MeasureScaler.format(2.75))
        assertEquals("3", MeasureScaler.format(2.97))
        assertEquals("1.1", MeasureScaler.format(1.1))
        assertEquals("800", MeasureScaler.format(800.0))
    }

    @Test
    fun `factor one only tidies the measure`() {
        assertEquals("1½", MeasureScaler.scale("1 1/2", 1.0))
        assertEquals("2 tbs", MeasureScaler.scale("2 tbs", 1.0))
        assertEquals("½ cup", MeasureScaler.scale("1/2 cup", 1.0))
        assertEquals("To taste", MeasureScaler.scale("To taste", 1.0))
        assertEquals("10, chopped", MeasureScaler.scale("10, chopped", 1.0))
        assertEquals("", MeasureScaler.scale(" ", 1.0))
    }

    @Test
    fun `scales quantities and keeps units`() {
        assertEquals("3 tsp", MeasureScaler.scale("1 1/2 tsp", 2.0))
        assertEquals("800g", MeasureScaler.scale("400g", 2.0))
        assertEquals("1 can", MeasureScaler.scale("2 can", 0.5))
        assertEquals("4–6 cloves", MeasureScaler.scale("2-3 cloves", 2.0))
        assertEquals("¾ cup", MeasureScaler.scale("1½ cup", 0.5))
        assertEquals("Pinch", MeasureScaler.scale("Pinch", 3.0))
        assertEquals("1 lb chicken", MeasureScaler.scale("2 lb chicken", 0.5))
    }
}
