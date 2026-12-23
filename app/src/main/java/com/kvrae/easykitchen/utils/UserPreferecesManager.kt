package com.kvrae.easykitchen.utils

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.dataStore by preferencesDataStore("user_preferences")

class UserPreferencesManager(context: Context) {
    private val dataStore = context.dataStore

    companion object {
        private val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        private val USERNAME = stringPreferencesKey("username")
        private val EMAIL = stringPreferencesKey("email")
        private val AI_DEVICE_ID = stringPreferencesKey("ai_device_id")
        private val IS_ONBOARDING_COMPLETED = booleanPreferencesKey("is_onboarding_completed")
        private val THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEEP_SCREEN_ON = booleanPreferencesKey("cook_keep_screen_on")
    }

    // Save login state
    suspend fun saveLoginState(isLoggedIn: Boolean) {
        dataStore.edit { preferences ->
            preferences[IS_LOGGED_IN] = isLoggedIn
        }
    }

    // Read login state
    val isLoggedIn: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[IS_LOGGED_IN] ?: false
    }

    // Save username
    suspend fun saveUsername(username: String) {
        dataStore.edit { preferences ->
            preferences[USERNAME] = username
        }
    }

    // Read username
    val username: Flow<String> = dataStore.data.map { preferences ->
        preferences[USERNAME] ?: ""
    }

    // Save email
    suspend fun saveEmail(email: String) {
        dataStore.edit { preferences ->
            preferences[EMAIL] = email
        }
    }

    // Read email
    val email: Flow<String> = dataStore.data.map { preferences ->
        preferences[EMAIL] ?: ""
    }

    // Clear all user data (logout). The AI device id belongs to the install, not the user.
    suspend fun clearUserData() {
        dataStore.edit { preferences ->
            val deviceId = preferences[AI_DEVICE_ID]
            preferences.clear()
            deviceId?.let { preferences[AI_DEVICE_ID] = it }
        }
    }

    /** A random id made on first use, so the server can count this device's AI requests. */
    suspend fun aiDeviceId(): String {
        val preferences = dataStore.edit { preferences ->
            if (preferences[AI_DEVICE_ID] == null) preferences[AI_DEVICE_ID] = UUID.randomUUID().toString()
        }
        return preferences[AI_DEVICE_ID]!!
    }

    // Onboarding completion tracking
    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { preferences ->
            preferences[IS_ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun isOnboardingCompleted(): Boolean {
        return dataStore.data.first()[IS_ONBOARDING_COMPLETED] ?: false
    }

    // App settings
    val themeMode: Flow<ThemeMode> = dataStore.data.map { preferences ->
        preferences[THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.name }
    }

    /** Whether cook mode keeps the display awake (on by default). */
    val keepScreenOnWhileCooking: Flow<Boolean> = dataStore.data.map { it[KEEP_SCREEN_ON] ?: true }

    suspend fun setKeepScreenOnWhileCooking(enabled: Boolean) {
        dataStore.edit { it[KEEP_SCREEN_ON] = enabled }
    }
}
