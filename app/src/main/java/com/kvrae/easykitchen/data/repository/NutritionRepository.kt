package com.kvrae.easykitchen.data.repository

import com.kvrae.easykitchen.data.local.dao.WaterLogDao
import com.kvrae.easykitchen.data.local.entity.WaterLog
import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kvrae.easykitchen.data.local.dao.FoodLogDao
import com.kvrae.easykitchen.data.local.entity.FoodLog
import com.kvrae.easykitchen.domain.model.ActivityLevel
import com.kvrae.easykitchen.domain.model.BodyGoal
import com.kvrae.easykitchen.domain.model.BodyProfile
import com.kvrae.easykitchen.domain.model.Sex
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/** What the user ate and drank, and the details their needs are worked out from. Both stay on the phone. */
interface NutritionRepository {
    fun observeFood(from: LocalDate, to: LocalDate): Flow<List<FoodLog>>
    suspend fun addFood(log: FoodLog): Long
    suspend fun updateFood(log: FoodLog)
    suspend fun deleteFood(id: Long)

    fun observeWater(from: LocalDate, to: LocalDate): Flow<List<WaterLog>>
    suspend fun addWater(log: WaterLog): Long
    suspend fun deleteWater(id: Long)

    /** Null until the user fills it in. */
    val profile: Flow<BodyProfile?>
    suspend fun saveProfile(profile: BodyProfile?)
}

/** Own file, so it survives signing out, like the diet and the journal. */
private val Context.bodyDataStore by preferencesDataStore("body_profile")

class NutritionRepositoryImpl(context: Context, private val dao: FoodLogDao, private val waterDao: WaterLogDao) : NutritionRepository {
    private val store = context.bodyDataStore

    override fun observeFood(from: LocalDate, to: LocalDate) = dao.observeRange(from.toString(), to.toString())
    override suspend fun addFood(log: FoodLog) = dao.insert(log)
    override suspend fun updateFood(log: FoodLog) = dao.update(log)
    override suspend fun deleteFood(id: Long) = dao.delete(id)

    override fun observeWater(from: LocalDate, to: LocalDate) = waterDao.observeRange(from.toString(), to.toString())
    override suspend fun addWater(log: WaterLog) = waterDao.insert(log)
    override suspend fun deleteWater(id: Long) = waterDao.delete(id)

    override val profile: Flow<BodyProfile?> = store.data.map(::read)

    override suspend fun saveProfile(profile: BodyProfile?) {
        store.edit { prefs ->
            prefs.clear()
            if (profile == null) return@edit
            prefs[SEX] = profile.sex.name
            prefs[BIRTH_YEAR] = profile.birthYear
            prefs[HEIGHT] = profile.heightCm
            prefs[WEIGHT] = profile.weightKg
            prefs[ACTIVITY] = profile.activity.name
            prefs[GOAL] = profile.goal.name
            profile.goalWeightKg?.let { prefs[GOAL_WEIGHT] = it }
        }
    }

    private fun read(prefs: Preferences): BodyProfile? {
        return BodyProfile(
            sex = Sex.entries.firstOrNull { it.name == prefs[SEX] } ?: return null,
            birthYear = prefs[BIRTH_YEAR] ?: return null,
            heightCm = prefs[HEIGHT] ?: return null,
            weightKg = prefs[WEIGHT] ?: return null,
            activity = ActivityLevel.entries.firstOrNull { it.name == prefs[ACTIVITY] } ?: return null,
            goal = BodyGoal.entries.firstOrNull { it.name == prefs[GOAL] } ?: return null,
            goalWeightKg = prefs[GOAL_WEIGHT],
        )
    }

    private companion object {
        val SEX = stringPreferencesKey("sex")
        val BIRTH_YEAR = intPreferencesKey("birth_year")
        val HEIGHT = doublePreferencesKey("height_cm")
        val WEIGHT = doublePreferencesKey("weight_kg")
        val ACTIVITY = stringPreferencesKey("activity")
        val GOAL = stringPreferencesKey("goal")
        val GOAL_WEIGHT = doublePreferencesKey("goal_weight_kg")
    }
}
