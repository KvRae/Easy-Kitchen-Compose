package com.kvrae.easykitchen.presentation.miscellaneous.kit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.kvrae.easykitchen.domain.util.cardPhotoUrl

/**
 * A recipe's photo. Cards use the smaller version. With [large], the smaller one, which the phone
 * usually has from a card, is shown until the full photo arrives, and stays when it can't, e.g. offline.
 */
@Composable
fun RecipePhoto(
    url: String?,
    title: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    large: Boolean = false,
) {
    val small = cardPhotoUrl(url)
    Box(modifier) {
        ShimmerImage(
            model = small,
            alternative = url,
            fallback = mealPlaceholder(title),
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize()
        )
        if (large && url != small) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
