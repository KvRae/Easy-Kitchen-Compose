package com.kvrae.easykitchen

import android.graphics.Color
import android.os.Bundle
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

// AppCompatActivity so the in-app language (AppCompatDelegate) applies on every Android version.
class MainActivity : AppCompatActivity() {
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
                App()
            }
        }
    }
}
