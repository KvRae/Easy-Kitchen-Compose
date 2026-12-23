package com.kvrae.easykitchen.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TypedNumberTest {
    @Test
    fun `reads commas, points and Arabic digits`() {
        assertEquals(72.5, "72,5".toTypedNumber()!!, 0.0)
        assertEquals(72.5, " 72.5 ".toTypedNumber()!!, 0.0)
        assertEquals(72.5, "٧٢٫٥".toTypedNumber()!!, 0.0)
    }

    @Test
    fun `anything else isn't a number`() {
        listOf("", ".", "abc", "-5", "1.2.3", "1e5", "NaN").forEach { assertNull(it, it.toTypedNumber()) }
    }
}
