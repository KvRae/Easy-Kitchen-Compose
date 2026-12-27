package com.kvrae.easykitchen.presentation.miscellaneous.kit

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.kvrae.easykitchen.ui.theme.surfaceDark
import com.kvrae.easykitchen.ui.theme.surfaceLight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShimmerColorsTest {

    private fun contrast(a: Color, b: Color): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }

    @Test
    fun `each theme gets its own colours`() {
        assertEquals(ShimmerColors.Dark, ShimmerColors.on(surfaceDark))
        assertEquals(ShimmerColors.Light, ShimmerColors.on(surfaceLight))
    }

    @Test
    fun `shapes stand out from the screen and the light stands out from the shapes`() {
        for (surface in listOf(surfaceDark, surfaceLight)) {
            val colors = ShimmerColors.on(surface)
            assertTrue(contrast(colors.base, surface) > 1.3f)
            assertTrue(contrast(colors.highlight, colors.base) > 1.3f)
        }
    }
}
