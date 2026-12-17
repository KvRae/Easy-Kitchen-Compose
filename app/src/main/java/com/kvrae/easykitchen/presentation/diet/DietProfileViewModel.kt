package com.kvrae.easykitchen.presentation.diet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.domain.model.Avoid
import com.kvrae.easykitchen.domain.model.DietProfile
import com.kvrae.easykitchen.domain.model.DietType
import com.kvrae.easykitchen.domain.usecases.ObserveDietProfileUseCase
import com.kvrae.easykitchen.domain.usecases.SaveDietProfileUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DietProfileViewModel(
    observeDietProfile: ObserveDietProfileUseCase,
    private val saveDietProfile: SaveDietProfileUseCase,
) : ViewModel() {

    val profile: StateFlow<DietProfile> = observeDietProfile()
        .stateIn(viewModelScope, SharingStarted.Eagerly, DietProfile())

    fun setDiet(diet: DietType) = save(profile.value.copy(diet = diet))

    fun toggleAvoid(avoid: Avoid) {
        val current = profile.value.avoid
        save(profile.value.copy(avoid = if (avoid in current) current - avoid else current + avoid))
    }

    fun setHalal(enabled: Boolean) {
        val halal = setOf(Avoid.PORK, Avoid.ALCOHOL)
        val current = profile.value.avoid
        save(profile.value.copy(avoid = if (enabled) current + halal else current - halal))
    }

    fun reset() = save(DietProfile())

    private fun save(profile: DietProfile) {
        viewModelScope.launch { saveDietProfile(profile) }
    }
}
