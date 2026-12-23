package com.kvrae.easykitchen.presentation.miscellaneous.kit

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * One of the app's own line icons (`food_icon_*`), in one colour with a lighter second tone.
 * Inside a button pass `LocalContentColor.current`. Always next to a text, so it isn't read aloud.
 */
@Composable
fun FoodIcon(
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = MaterialTheme.colorScheme.primary,
) {
    Icon(painterResource(icon), contentDescription = null, modifier = modifier.size(size), tint = tint)
}
