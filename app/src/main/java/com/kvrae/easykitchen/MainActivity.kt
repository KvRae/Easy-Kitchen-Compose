package com.kvrae.easykitchen

import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Box
import com.kvrae.easykitchen.presentation.miscellaneous.kit.LanguageTransitionHost
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import android.graphics.Color
import android.content.Context
import android.content.res.Configuration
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
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        // By now AppCompat has applied the language chosen in the app
        val locales = baseContext.resources.configuration.locales
        val latin = Array(locales.size()) { locales[it].withLatinDigits() }
        applyOverrideConfiguration(Configuration().apply { setLocales(LocaleList(*latin)) })
        latin.firstOrNull()?.let(Locale::setDefault)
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
                        LanguageTransitionHost { App() }
                    }
                }
            }
        }
    }
}
