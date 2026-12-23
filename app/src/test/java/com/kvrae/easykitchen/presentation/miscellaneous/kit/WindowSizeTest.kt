package com.kvrae.easykitchen.presentation.miscellaneous.kit

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WindowSizeTest {
    @Test
    fun `an upright phone keeps its bottom tabs and full size bars`() {
        assertFalse(WindowSize.isShort(800))
        assertFalse(WindowSize.tabsOnSide(width = 360, height = 800))
    }

    @Test
    fun `a phone on its side gets side tabs and compact bars`() {
        assertTrue(WindowSize.isShort(360))
        assertTrue(WindowSize.tabsOnSide(width = 800, height = 360))
    }

    @Test
    fun `half of a split screen is compact but too narrow for side tabs`() {
        assertTrue(WindowSize.isShort(390))
        assertFalse(WindowSize.tabsOnSide(width = 360, height = 390))
    }

    @Test
    fun `a tablet on its side has room for the normal bars`() {
        assertFalse(WindowSize.isShort(800))
        assertFalse(WindowSize.tabsOnSide(width = 1280, height = 800))
    }
}
