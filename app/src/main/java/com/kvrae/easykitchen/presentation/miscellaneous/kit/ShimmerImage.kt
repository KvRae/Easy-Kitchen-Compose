package com.kvrae.easykitchen.presentation.miscellaneous.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage

/**
 * A picture from the internet: a shimmer while it loads, then the picture fades in.
 * If it can't be loaded, [alternative] is tried.
 * [fallback] is shown when there is no picture or it can't be loaded.
 */
@Composable
fun ShimmerImage(
    model: Any?,
    fallback: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alternative: Any? = null,
) {
    // Pictures already in memory go straight to Success, so they never flash a shimmer
    var isLoading by remember(model) { mutableStateOf(false) }
    var useAlternative by remember(model) { mutableStateOf(false) }
    Box(modifier) {
        if (isLoading) {
            Box(
                Modifier
                    .matchParentSize()
                    .loadingShimmer()
                    .background(shimmerColors.base)
            )
        }
        AsyncImage(
            model = if (useAlternative) alternative else model,
            error = fallback,
            onLoading = { isLoading = true },
            onSuccess = { isLoading = false },
            onError = {
                if (!useAlternative && alternative != null && alternative != model) useAlternative = true
                else isLoading = false
            },
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = Modifier.fillMaxSize()
        )
    }
}
