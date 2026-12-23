package com.kvrae.easykitchen.presentation.miscellaneous.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.presentation.miscellaneous.components.SlowServerHint
import com.valentinilk.shimmer.shimmer

/*
 * Grey shapes shown while a screen loads. Each has the size and place of the real content, so
 * nothing jumps when it arrives. One shimmer sweeps over the whole screen rather than one per card.
 */

internal val skeletonColor: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surfaceVariant

/** Enough cards to fill a tablet; the ones that don't fit are never drawn. */
private const val CARDS = 24

@Composable
private fun Block(modifier: Modifier, shape: Shape = MaterialTheme.shapes.large) {
    Box(modifier.clip(shape).background(skeletonColor))
}

/** Stands for a line of text; [width] is the part of the available width it takes. */
@Composable
private fun TextLine(width: Float, height: Dp = 14.dp, modifier: Modifier = Modifier) {
    Block(modifier.fillMaxWidth(width).height(height), CircleShape)
}

/** Holds a skeleton: the shimmer, "Loading" for screen readers, and the hint when the server is slow. */
@Composable
private fun Skeleton(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    val loading = stringResource(R.string.shell_loading)
    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SlowServerHint(waiting = true, modifier = Modifier.padding(horizontal = 32.dp, vertical = 12.dp))
        Column(
            Modifier
                .fillMaxSize()
                .clearAndSetSemantics { contentDescription = loading }
                .shimmer(),
            content = content
        )
    }
}

/** Two columns of recipe tiles: photo, title and area. */
@Composable
fun RecipeGridSkeleton(modifier: Modifier = Modifier) = Skeleton(modifier) {
    TextLine(0.4f, 22.dp, Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp))
    LazyVerticalGrid(
        columns = recipeColumns(),
        userScrollEnabled = false,
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        items(CARDS) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Block(Modifier.fillMaxWidth().aspectRatio(1f))
                TextLine(0.85f)
                TextLine(0.5f, 10.dp)
            }
        }
    }
}

/** Ingredient cards: round-cornered picture, name and the add button. */
@Composable
fun IngredientGridSkeleton(modifier: Modifier = Modifier) = Skeleton(modifier) {
    LazyVerticalGrid(columns = GridCells.Adaptive(150.dp), userScrollEnabled = false) {
        items(CARDS) {
            Column(
                Modifier
                    .padding(8.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(skeletonColor.copy(alpha = 0.35f))
                    .padding(14.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Block(Modifier.fillMaxWidth(0.6f).aspectRatio(1f), RoundedCornerShape(16.dp))
                TextLine(0.7f)
                Block(Modifier.size(48.dp), RoundedCornerShape(14.dp))
            }
        }
    }
}

/** Home: search, today's card, the two status cards, then rows of recipes. */
@Composable
fun HomeSkeleton(modifier: Modifier = Modifier) = Skeleton(modifier) {
    Column(
        // Not meant to be scrolled, but this lets it be taller than the screen
        Modifier.verticalScroll(rememberScrollState(), enabled = false).padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        val pad = Modifier.padding(horizontal = 16.dp).fillMaxWidth()
        Block(pad.height(56.dp), CircleShape)
        Block(pad.height(110.dp))
        Row(pad, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(2) { Block(Modifier.weight(1f).height(116.dp)) }
        }
        repeat(2) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(pad, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Block(Modifier.size(36.dp), MaterialTheme.shapes.small)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextLine(0.55f, 18.dp)
                        TextLine(0.35f, 10.dp)
                    }
                }
                LazyRow(
                    userScrollEnabled = false,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(8) { Block(Modifier.width(168.dp).height(224.dp)) }
                }
            }
        }
    }
}

/** A recipe's page: the big photo, a few facts, then its ingredients. */
@Composable
fun RecipePageSkeleton(photoHeight: Dp, modifier: Modifier = Modifier) = Skeleton(modifier) {
    Block(Modifier.fillMaxWidth().height(photoHeight), RoundedCornerShape(0.dp))
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(3) { Block(Modifier.weight(1f).height(64.dp)) }
        }
        TextLine(0.45f, 22.dp)
        PictureLines(rows = 8)
    }
}

/** A list of small round pictures, each with two lines of text. */
@Composable
fun RecipeListSkeleton(modifier: Modifier = Modifier) = Skeleton(modifier) { PictureLines(rows = 12) }

@Composable
private fun PictureLines(rows: Int) {
    Column(Modifier.verticalScroll(rememberScrollState(), enabled = false)) {
        repeat(rows) {
            Row(Modifier.padding(vertical = 8.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Block(Modifier.size(52.dp), CircleShape)
                Column(Modifier.padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextLine(0.7f)
                    TextLine(0.4f, 10.dp)
                }
            }
        }
    }
}
