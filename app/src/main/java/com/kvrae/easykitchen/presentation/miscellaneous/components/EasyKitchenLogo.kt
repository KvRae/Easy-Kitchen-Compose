package com.kvrae.easykitchen.presentation.miscellaneous.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kvrae.easykitchen.R

/** Brand mark only: chef hat over a phone. */
@Composable
fun EasyKitchenMark(modifier: Modifier = Modifier, height: Dp = 64.dp) {
    Image(
        painter = painterResource(R.drawable.ic_logo_mark),
        contentDescription = "Easy Kitchen logo",
        modifier = modifier.height(height)
    )
}

/** Brand mark + "Easy Kitchen" wordmark. Follows the current theme unless colors are given. */
@Composable
fun EasyKitchenLogo(
    modifier: Modifier = Modifier,
    markHeight: Dp = 64.dp,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    val fontSize = (markHeight.value * 0.42f).sp
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(markHeight * 0.2f)
    ) {
        EasyKitchenMark(height = markHeight)
        Column {
            Text(
                text = "Easy",
                style = MaterialTheme.typography.headlineMedium,
                fontSize = fontSize,
                lineHeight = fontSize * 1.05f,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
            Text(
                text = "Kitchen",
                style = MaterialTheme.typography.headlineMedium,
                fontSize = fontSize,
                lineHeight = fontSize * 1.05f,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
        }
    }
}
