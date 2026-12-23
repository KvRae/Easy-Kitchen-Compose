package com.kvrae.easykitchen.presentation.miscellaneous.kit

import android.content.res.Configuration
import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.app.LocaleManagerCompat
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.repository.RecipeTextsRepository
import com.kvrae.easykitchen.presentation.miscellaneous.components.EasyKitchenLogo
import com.kvrae.easykitchen.utils.AppLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.compose.koinInject

/** What is said while the app changes language. In the new language, so it can't come from the string resources. */
internal enum class LanguageGreeting(val language: String, val hello: String, val switching: String) {
    ENGLISH("en", "Hello!", "Switching to English"),
    FRENCH("fr", "Bonjour !", "Passage au français"),
    ARABIC("ar", "أهلًا وسهلًا!", "ننتقل إلى العربية");

    companion object {
        /** [phoneLanguages] decide when the app follows the phone; like the app's texts, it falls back to English. */
        fun of(language: AppLanguage, phoneLanguages: List<String>): LanguageGreeting {
            val wanted = language.tag?.let(::listOf) ?: phoneLanguages
            return wanted.firstNotNullOfOrNull { tag -> entries.firstOrNull { it.language == tag } } ?: ENGLISH
        }
    }
}

/** The language on screen. Static, so that a change redraws everything, also what only shows a date. */
private val LocalAppLanguage = staticCompositionLocalOf { "en" }

/** Shows [content] in the language of [configuration], and follows it when it changes. */
@Composable
fun ProvideLanguage(configuration: Configuration, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalAppLanguage provides configuration.locales[0].language,
        LocalConfiguration provides configuration,
        LocalLayoutDirection provides
            if (configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL) LayoutDirection.Rtl else LayoutDirection.Ltr,
        content = content
    )
}

/**
 * Changes the app language behind a greeting: it fades in, the recipes' translations are loaded and
 * the screens redrawn behind it, and it fades away once they are drawn. So nobody sees recipes in the
 * old language, or the layout turning around.
 */
class LanguageSwitcher internal constructor(
    private val scope: CoroutineScope,
    private val phoneLanguages: () -> List<String>,
    private val shownLanguage: () -> String,
    private val loadRecipeTexts: suspend (String) -> Unit,
) {
    internal var greeting by mutableStateOf<LanguageGreeting?>(null)
        private set
    internal val veil = Animatable(0f)

    /** The dots are gone before the screens are redrawn, which would make them stutter. */
    internal var isLoading by mutableStateOf(false)
        private set

    fun switchTo(language: AppLanguage) {
        if (greeting != null || language == AppLanguage.current()) return
        val next = LanguageGreeting.of(language, phoneLanguages())
        greeting = next
        isLoading = true
        scope.launch {
            veil.animateTo(1f, tween(FADE_IN_MS))
            whileGreeting { loadRecipeTexts(next.language) }
            isLoading = false
            delay(DOTS_FADE_MS.toLong())
            language.apply()
            // Android answers with a new configuration. It may be the language already on screen.
            withTimeoutOrNull(MAX_CHANGE_MS) { snapshotFlow { shownLanguage() }.first { it == next.language } }
            withTimeoutOrNull(MAX_SETTLE_MS) { awaitSmoothFrames() }
            veil.animateTo(0f, tween(FADE_OUT_MS))
            greeting = null
        }
    }

    /** The first frames in the new language are slow; a fade that starts during them would stutter. */
    private suspend fun awaitSmoothFrames() {
        var last = withFrameMillis { it }
        var smooth = 0
        while (smooth < SMOOTH_FRAMES) {
            val now = withFrameMillis { it }
            smooth = if (now - last <= SMOOTH_FRAME_MS) smooth + 1 else 0
            last = now
        }
    }

    internal companion object {
        const val FADE_IN_MS = 300
        const val FADE_OUT_MS = 450
        const val DOTS_FADE_MS = 150
        const val MIN_GREETING_MS = 600L
        const val MAX_LOADING_MS = 2_500L
        private const val MAX_CHANGE_MS = 1_200L
        private const val MAX_SETTLE_MS = 1_500L
        private const val SMOOTH_FRAMES = 4
        private const val SMOOTH_FRAME_MS = 34L

        /**
         * Runs [load] while the greeting is up: long enough to read it, but never held up by a slow
         * server. Texts that aren't there in time are loaded afterwards.
         */
        suspend fun whileGreeting(load: suspend () -> Unit) = coroutineScope {
            launch { delay(MIN_GREETING_MS) }
            withTimeoutOrNull(MAX_LOADING_MS) { load() }
            Unit
        }
    }
}

val LocalLanguageSwitcher = staticCompositionLocalOf<LanguageSwitcher> {
    error("LanguageTransitionHost is missing")
}

/** Wraps the app: provides [LocalLanguageSwitcher] and draws the greeting over everything. */
@Composable
fun LanguageTransitionHost(content: @Composable () -> Unit) {
    val context = LocalContext.current.applicationContext
    val recipeTexts = koinInject<RecipeTextsRepository>()
    val scope = rememberCoroutineScope()
    val shownLanguage = rememberUpdatedState(LocalAppLanguage.current)
    val switcher = remember {
        LanguageSwitcher(
            scope = scope,
            phoneLanguages = {
                val locales = LocaleManagerCompat.getSystemLocales(context)
                List(locales.size()) { locales[it]?.language.orEmpty() }
            },
            shownLanguage = { shownLanguage.value },
            loadRecipeTexts = recipeTexts::use,
        )
    }

    CompositionLocalProvider(LocalLanguageSwitcher provides switcher) {
        Box(Modifier.fillMaxSize()) {
            content()
            switcher.greeting?.let { Greeting(it, switcher.isLoading) { switcher.veil.value } }
        }
    }
}

@Composable
private fun Greeting(greeting: LanguageGreeting, isLoading: Boolean, visibility: () -> Float) {
    val background = MaterialTheme.colorScheme.background
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = visibility() }
            .background(background)
            // Swallow taps while the language changes
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } },
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier
                .padding(horizontal = 32.dp)
                .graphicsLayer {
                    val scale = 0.94f + 0.06f * visibility()
                    scaleX = scale
                    scaleY = scale
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            EasyKitchenLogo(size = 120.dp, onDark = background.luminance() < 0.5f)
            Spacer(Modifier.height(20.dp))
            Text(
                greeting.hello,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                greeting.switching,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
            Spacer(Modifier.height(24.dp))
            val dots by animateFloatAsState(if (isLoading) 1f else 0f, tween(LanguageSwitcher.DOTS_FADE_MS), label = "dots")
            // Keeps its place when hidden, so the greeting doesn't move
            Box(Modifier.height(10.dp).graphicsLayer { alpha = dots }) {
                if (isLoading || dots > 0f) LoadingDots()
            }
        }
    }
}

@Composable
private fun LoadingDots() {
    val transition = rememberInfiniteTransition(label = "dots")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(3) { index ->
            val strength = transition.animateFloat(
                initialValue = 0.3f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(450), RepeatMode.Reverse, StartOffset(index * 150)),
                label = "dot"
            )
            Box(
                Modifier
                    .size(10.dp)
                    .graphicsLayer { alpha = strength.value }
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
            )
        }
    }
}

/** True when the app shows a language other than English (the recipe library's language). */
@Composable
fun isShowingNonEnglish(): Boolean = LocalConfiguration.current.locales[0].language != "en"

/**
 * Explains that recipes are translated from an English library, so a new one may appear in English
 * at first. Shown next to the language choices.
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
