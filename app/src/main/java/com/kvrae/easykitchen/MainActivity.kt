package com.kvrae.easykitchen

import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Box
import com.kvrae.easykitchen.presentation.miscellaneous.kit.LanguageTransitionHost
import com.kvrae.easykitchen.presentation.miscellaneous.kit.ProvideLanguage
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import android.graphics.Color
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Bundle
import android.os.LocaleList
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.kvrae.easykitchen.ui.theme.EasyKitchenTheme
import com.kvrae.easykitchen.utils.App
import com.kvrae.easykitchen.utils.ThemeMode
import com.kvrae.easykitchen.utils.UserPreferencesManager
import com.kvrae.easykitchen.utils.withLatinDigits
import java.util.Locale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

// AppCompatActivity so the in-app language (AppCompatDelegate) applies on every Android version.
class MainActivity : AppCompatActivity() {
    /** The app's texts in the current language. Null only while the activity is being attached. */
    private var localized: Resources? = null

    /** Changes with the language, which the activity handles without restarting (see the manifest). */
    private var configuration by mutableStateOf(Configuration())

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        // By now AppCompat has applied the language chosen in the app
        useLocales(baseContext.resources.configuration.locales)
    }

    override fun getResources(): Resources = localized ?: super.getResources()

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        useLocales(newConfig.locales)
        window.decorView.layoutDirection = configuration.layoutDirection
    }

    private fun useLocales(locales: LocaleList) {
        val latin = Array(locales.size()) { locales[it].withLatinDigits() }
        // Before the state below, because what it redraws formats dates in the default locale
        latin.firstOrNull()?.let(Locale::setDefault)
        val resources = baseContext
            .createConfigurationContext(Configuration().apply { setLocales(LocaleList(*latin)) })
            .resources
        localized = resources
        configuration = Configuration(resources.configuration)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = UserPreferencesManager(applicationContext)
        // Read once up front so the first frame already has the right colours (a tiny local file).
        val initialMode = runBlocking { prefs.themeMode.first() }
        setContent {
            val mode by prefs.themeMode.collectAsState(initial = initialMode)
            val dark = when (mode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // Status and navigation bar icons follow the app's theme, not only the phone's.
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                )
                onDispose {}
            }
            EasyKitchenTheme(darkTheme = dark) {
                // One Surface under every screen sets the default text and icon colour to
                // onSurface. Without it, any Text or Icon with no colour of its own (onboarding
                // titles, back arrows on login and sign-up) is drawn black, even in dark theme.
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    // On a phone held sideways the camera cutout and the button bar are at the sides.
                    // Clipped, or the closed side menu would peek out there.
                    Box(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).clipToBounds()) {
                        ProvideLanguage(configuration) { LanguageTransitionHost { App() } }
                    }
                }
            }
        }
    }
}
