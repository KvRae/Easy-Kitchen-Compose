package com.kvrae.easykitchen.presentation.miscellaneous.kit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * The app's one snackbar above every screen, so a message stays while the screen under it changes.
 * What can be undone is done at once and offers "Undo"; what can't be undone waits for the button.
 */
class AppSnackbar(val host: SnackbarHostState, private val scope: CoroutineScope) {
    private var current: Job? = null

    /** Replaces the message on screen. [onAction] runs even if the screen that asked is gone. */
    fun show(message: String, action: String? = null, onAction: suspend () -> Unit = {}): Job {
        current?.cancel()
        return scope.launch {
            val result = host.showSnackbar(
                message = message,
                actionLabel = action,
                withDismissAction = action != null,
                duration = if (action == null) SnackbarDuration.Short else SnackbarDuration.Long,
            )
            // On its own, so a new message can't stop an undo halfway
            if (result == SnackbarResult.ActionPerformed) scope.launch { onAction() }
        }.also { current = it }
    }
}

val LocalAppSnackbar = staticCompositionLocalOf<AppSnackbar> { error("No AppSnackbarHost above this screen") }

@Composable
fun AppSnackbarHost(content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val snackbar = remember { AppSnackbar(SnackbarHostState(), scope) }
    // Above the tabs, or above a screen's own buttons at the bottom
    val aboveBar = if (isShortWindow()) 56.dp else 88.dp
    CompositionLocalProvider(LocalAppSnackbar provides snackbar) {
        Box(Modifier.fillMaxSize()) {
            content()
            SnackbarHost(
                snackbar.host,
                Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                    .padding(bottom = aboveBar)
                    .widthIn(max = 600.dp)
            )
        }
    }
}
