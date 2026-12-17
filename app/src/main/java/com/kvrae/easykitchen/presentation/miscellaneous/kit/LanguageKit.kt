package com.kvrae.easykitchen.presentation.miscellaneous.kit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.utils.AppLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Survives the screen restart a language change causes (it lives in the process, not the
 * activity), so the new screen knows to fade in.
 */
private object LanguageTransition {
    @Volatile
    var fadeInOnStart = false
}

/**
 * Changes the app language behind a short fade: the screen dips to the background colour,
 * AppCompat switches the locale and restarts the screen, and the new one fades back in. Without
 * it the text and, for Arabic, the whole layout direction flip in one abrupt jump.
 */
class LanguageSwitcher internal constructor(
    private val scope: CoroutineScope,
    private val veil: Animatable<Float, AnimationVector1D>,
) {
    fun switchTo(language: AppLanguage) {
        if (language == AppLanguage.current()) return
        scope.launch {
            veil.animateTo(1f, tween(FADE_OUT_MS))
            LanguageTransition.fadeInOnStart = true
            language.apply()
            // Normally the screen restarts and this scope is gone. If it doesn't (the language
            // resolved to the one already shown), lift the veil again.
            delay(RESTART_GRACE_MS)
            LanguageTransition.fadeInOnStart = false
            veil.animateTo(0f, tween(FADE_IN_MS))
        }
    }

    private companion object {
        const val FADE_OUT_MS = 220
        const val FADE_IN_MS = 380
        const val RESTART_GRACE_MS = 1_200L
    }
}

val LocalLanguageSwitcher = staticCompositionLocalOf<LanguageSwitcher> {
    error("LanguageTransitionHost is missing")
}

/** Wraps the app: provides [LocalLanguageSwitcher] and draws the fade over everything. */
@Composable
fun LanguageTransitionHost(content: @Composable () -> Unit) {
    val veil = remember { Animatable(if (LanguageTransition.fadeInOnStart) 1f else 0f) }
    val scope = rememberCoroutineScope()
    val switcher = remember { LanguageSwitcher(scope, veil) }

    LaunchedEffect(Unit) {
        if (LanguageTransition.fadeInOnStart) {
            LanguageTransition.fadeInOnStart = false
            delay(60) // let the first frame in the new language settle
            veil.animateTo(0f, tween(380))
        }
    }

    CompositionLocalProvider(LocalLanguageSwitcher provides switcher) {
        Box(Modifier.fillMaxSize()) {
            content()
            if (veil.value > 0f) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = veil.value }
                        .background(MaterialTheme.colorScheme.background)
                        // Swallow taps while the screen is fading.
                        .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }
                )
            }
        }
    }
}

/** True when the app shows a language other than English (the recipe library's language). */
@Composable
fun isShowingNonEnglish(): Boolean = LocalConfiguration.current.locales[0].language != "en"

/**
 * Explains that recipes and most ingredient names stay in English: they come from an English
 * recipe library, and only the app itself is translated. Shown next to the language choices.
 */
@Composable
fun EnglishContentNote(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Text(
            stringResource(R.string.shell_language_content_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
