package com.kvrae.easykitchen.presentation.miscellaneous.kit

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * One of the app's own colour icons (`food_icon_*`). For what people cook with and look forward to;
 * back, search, close and other tools use Material's icons. Always next to a text, so it isn't read aloud.
 */
@Composable
fun FoodIcon(@DrawableRes icon: Int, modifier: Modifier = Modifier, size: Dp = 24.dp) {
    Image(painterResource(icon), contentDescription = null, modifier = modifier.size(size))
}

/** On a button in the main colour, where the icon's own reds would disappear: on a cream plate. */
@Composable
fun FoodIconOnButton(@DrawableRes icon: Int, modifier: Modifier = Modifier, size: Dp = 32.dp) {
    Box(modifier.size(size).background(Color(0xFFFFF4E0), CircleShape), contentAlignment = Alignment.Center) {
        FoodIcon(icon, size = size * 0.72f)
    }
}
