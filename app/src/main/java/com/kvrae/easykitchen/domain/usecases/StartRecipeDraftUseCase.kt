package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.data.repository.CommunityRepository
import com.kvrae.easykitchen.domain.model.RecipeDraft

/** Puts a recipe in the form for sharing, which keeps one recipe at a time. */
class StartRecipeDraftUseCase(private val community: CommunityRepository) {
    /** False, and nothing changes, when that would throw away another recipe and [replace] is false. */
    suspend operator fun invoke(draft: RecipeDraft, replace: Boolean = false): Boolean {
        val kept = community.draft()
        if (!kept.isBlank) {
            // Already started: what the user has changed since then stays
            if (kept.isSameAs(draft)) return true
            if (!replace) return false
        }
        community.keepDraft(draft)
        return true
    }
}
