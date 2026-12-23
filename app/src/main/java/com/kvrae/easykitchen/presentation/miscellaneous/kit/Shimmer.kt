package com.kvrae.easykitchen.presentation.miscellaneous.kit

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.valentinilk.shimmer.ShimmerBounds
import com.valentinilk.shimmer.defaultShimmerTheme
import com.valentinilk.shimmer.rememberShimmer
import com.valentinilk.shimmer.shimmer

/** [base] fills a shape that is loading; a band of [highlight] sweeps over it. Both are opaque. */
internal data class ShimmerColors(val base: Color, val highlight: Color) {
    companion object {
        val Light = ShimmerColors(base = Color(0xFFEAD6C9), highlight = Color(0xFFFFF6EF))
        val Dark = ShimmerColors(base = Color(0xFF3D302A), highlight = Color(0xFF6B574D))

        /** Follows the app's own theme, which can differ from the phone's. */
        fun on(surface: Color) = if (surface.luminance() < 0.5f) Dark else Light
    }
}

internal val shimmerColors: ShimmerColors
    @Composable @ReadOnlyComposable get() = ShimmerColors.on(MaterialTheme.colorScheme.surface)

/** The band of light, drawn only over what the content paints, not over the gaps between shapes. */
@Composable
internal fun Modifier.loadingShimmer(): Modifier {
    val highlight = shimmerColors.highlight
    val theme = remember(highlight) {
        val clear = highlight.copy(alpha = 0f)
        defaultShimmerTheme.copy(
            // No pause: many pictures load in less time than the library's default one
            animationSpec = infiniteRepeatable(tween(1_200, easing = LinearEasing), RepeatMode.Restart),
            blendMode = BlendMode.SrcAtop,
            shaderColors = listOf(clear, highlight, clear),
            shaderColorStops = listOf(0f, 0.5f, 1f),
            shimmerWidth = 240.dp,
        )
    }
    return shimmer(rememberShimmer(ShimmerBounds.View, theme))
}
