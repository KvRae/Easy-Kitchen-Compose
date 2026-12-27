package com.kvrae.easykitchen.presentation.miscellaneous.kit

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp

/** How much room the app's window gives a screen. Sizes are in dp. */
object WindowSize {
    private const val COMPACT_HEIGHT = 480
    private const val WIDE = 600

    /** A phone held sideways, or a short split-screen window: bars and big pictures shrink. */
    fun isShort(height: Int) = height < COMPACT_HEIGHT

    /** Short but wide enough to give up some width: the tabs move from the bottom to the side. */
    fun tabsOnSide(width: Int, height: Int) = isShort(height) && width >= WIDE

    fun isWide(width: Int) = width >= WIDE
}

@Composable
@ReadOnlyComposable
fun isShortWindow(): Boolean = WindowSize.isShort(LocalConfiguration.current.screenHeightDp)

@Composable
@ReadOnlyComposable
fun tabsOnSide(): Boolean = LocalConfiguration.current.let { WindowSize.tabsOnSide(it.screenWidthDp, it.screenHeightDp) }

/** Two recipes side by side on a phone held upright, as many as fit on anything wider. */
@Composable
@ReadOnlyComposable
fun recipeColumns(): GridCells =
    if (WindowSize.isWide(LocalConfiguration.current.screenWidthDp)) GridCells.Adaptive(140.dp) else GridCells.Fixed(2)
