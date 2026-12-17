package com.kvrae.easykitchen.presentation.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.launch

class OnboardingViewModel(
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {

    /**
     * Remembers that the tour was seen, so the app opens on login next time; [onDone] runs once
     * it is saved (leaving the screen first would cancel the write).
     */
    fun completeOnboarding(onDone: () -> Unit) {
        viewModelScope.launch {
            runCatching { userPreferencesRepository.setOnboardingCompleted(true) }
            onDone()
        }
    }
}
