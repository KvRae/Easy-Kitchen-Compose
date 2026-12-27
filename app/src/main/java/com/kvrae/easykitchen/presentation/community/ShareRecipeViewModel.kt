package com.kvrae.easykitchen.presentation.community

import kotlinx.coroutines.CoroutineStart
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.easykitchen.data.repository.CommunityRepository
import com.kvrae.easykitchen.domain.model.CommunityProblem
import com.kvrae.easykitchen.domain.model.RecipeDraft
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** The form for sharing a recipe. What is typed is kept on the phone until it has been sent. */
class ShareRecipeViewModel(
    private val community: CommunityRepository,
    username: Flow<String>,
) : ViewModel() {
    /** Null until the kept draft has been read. Compose state, because text fields need their text back at once. */
    var draft by mutableStateOf<RecipeDraft?>(null)
        private set
    var isSending by mutableStateOf(false)
        private set
    var problem by mutableStateOf<CommunityProblem?>(null)
        private set
    /** Turns on after the first try to send, so that an empty form doesn't start with errors. */
    var showMissing by mutableStateOf(false)
        private set
    /** Whether the user is being asked if everyone may see the recipe. */
    var isAsking by mutableStateOf(false)
        private set
    /** The name that others will see, like the server makes it. */
    var publicName by mutableStateOf("")
        private set

    private val _sent = Channel<Unit>(Channel.CONFLATED)
    val sent: Flow<Unit> = _sent.receiveAsFlow()

    private var keeping: Job? = null

    init {
        viewModelScope.launch { draft = community.draft() }
        viewModelScope.launch { username.collect { publicName = it.substringBefore('@').trim() } }
    }

    fun edit(change: (RecipeDraft) -> RecipeDraft) {
        val current = draft ?: return
        if (isSending) return
        val changed = change(current)
        draft = changed
        problem = null
        keeping?.cancel()
        keeping = viewModelScope.launch {
            delay(KEEP_AFTER_MILLIS)
            community.keepDraft(changed)
        }
    }

    /** Called when the screen goes away, because the last letters may not be kept yet. */
    fun keepNow() {
        val current = draft ?: return
        keeping?.cancel()
        // Started at once, because the scope may be ending
        keeping = viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) { community.keepDraft(current) }
    }

    /** Nothing is sent until the user has also answered [confirm]. */
    fun ask() {
        val current = draft ?: return
        if (isSending) return
        if (current.missing.isEmpty()) isAsking = true else showMissing = true
    }

    fun cancel() {
        isAsking = false
    }

    fun confirm(language: String) {
        val current = draft ?: return
        if (!isAsking || isSending) return
        isAsking = false
        isSending = true
        problem = null
        keeping?.cancel()
        viewModelScope.launch {
            community.share(current, language)
                .onSuccess {
                    draft = RecipeDraft()
                    showMissing = false
                    community.keepDraft(RecipeDraft())
                    _sent.send(Unit)
                }
                .onFailure {
                    problem = it.communityProblem
                    community.keepDraft(current)
                }
            isSending = false
        }
    }

    private companion object {
        const val KEEP_AFTER_MILLIS = 400L
    }
}
