package com.kvrae.easykitchen.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kvrae.easykitchen.domain.model.Avoid
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.model.DietType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface DietProfileRepository {
    val profile: Flow<DietProfile>
    suspend fun save(profile: DietProfile)
}

/**
 * Own DataStore file (not user_preferences), so the profile survives logout's
 * clearUserData(), like the pantry and meal plan do.
 */
private val Context.dietDataStore by preferencesDataStore("diet_profile")

class DietProfileRepositoryImpl(context: Context) : DietProfileRepository {
    private val store = context.dietDataStore

    override val profile: Flow<DietProfile> = store.data.map { prefs ->
        DietProfile(
            diet = prefs[DIET]?.let { name -> DietType.entries.firstOrNull { it.name == name } } ?: DietType.NONE,
            avoid = prefs[AVOID].orEmpty().mapNotNull { name -> Avoid.entries.firstOrNull { it.name == name } }.toSet(),
        )
    }

    override suspend fun save(profile: DietProfile) {
        store.edit { prefs ->
            prefs[DIET] = profile.diet.name
            prefs[AVOID] = profile.avoid.map { it.name }.toSet()
        }
    }

    private companion object {
        val DIET = stringPreferencesKey("diet")
        val AVOID = stringSetPreferencesKey("avoid")
    }
}
