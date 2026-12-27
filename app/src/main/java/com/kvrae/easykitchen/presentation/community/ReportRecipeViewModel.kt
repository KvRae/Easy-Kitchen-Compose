package com.kvrae.easykitchen.presentation.community

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.data.repository.CommunityRepository
import com.kvrae.easykitchen.domain.model.CommunityProblem
import com.kvrae.easykitchen.domain.model.ReportReason
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class ReportState(val isSending: Boolean = false, val problem: CommunityProblem? = null)

class ReportRecipeViewModel(private val community: CommunityRepository) : ViewModel() {
    private val _state = MutableStateFlow(ReportState())
    val state: StateFlow<ReportState> = _state

    fun open() {
        _state.value = ReportState()
    }

    fun send(recipeId: String, reason: ReportReason, details: String, onSent: () -> Unit) {
        if (_state.value.isSending) return
        _state.value = ReportState(isSending = true)
        viewModelScope.launch {
            val problem = community.report(recipeId, reason, details).exceptionOrNull()?.communityProblem
            _state.value = ReportState(problem = problem)
            if (problem == null) onSent()
        }
    }
}
