package com.kvrae.easykitchen.presentation.miscellaneous.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.kvrae.easykitchen.R
import kotlinx.coroutines.delay

/** Responses normally arrive well within this time; a longer wait means the server was asleep. */
private const val SLOW_AFTER_MILLIS = 4_000L

/** Explains a long wait: appears once [waiting] has been true for a few seconds. */
@Composable
fun SlowServerHint(
    waiting: Boolean,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    var isSlow by remember { mutableStateOf(false) }
    LaunchedEffect(waiting) {
        isSlow = false
        if (waiting) {
            delay(SLOW_AFTER_MILLIS)
            isSlow = true
        }
    }
    AnimatedVisibility(visible = isSlow, enter = fadeIn(), modifier = modifier) {
        Text(
            text = stringResource(R.string.shell_server_waking_up),
            style = MaterialTheme.typography.bodyMedium,
            color = color,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}
