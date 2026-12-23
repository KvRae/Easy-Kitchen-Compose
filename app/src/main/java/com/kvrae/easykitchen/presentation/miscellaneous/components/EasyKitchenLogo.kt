package com.kvrae.easykitchen.presentation.miscellaneous.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kvrae.easykitchen.R

/**
 * The "Easy Kitchen" wordmark with the chef-hat phone.
 * Dark text on light surfaces, white on dark ones; pass [onDark] to force the white version.
 */
@Composable
fun EasyKitchenLogo(
    modifier: Modifier = Modifier,
    size: Dp = 160.dp,
    onDark: Boolean = isSystemInDarkTheme(),
) {
    Image(
        painter = painterResource(if (onDark) R.drawable.logo_light else R.drawable.logo_dark),
        contentDescription = stringResource(R.string.shell_logo),
        modifier = modifier.size(size)
    )
}
