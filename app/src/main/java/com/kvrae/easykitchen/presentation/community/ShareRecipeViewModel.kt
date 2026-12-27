package com.kvrae.easykitchen.presentation.community

import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.domain.model.AiException
import com.kvrae.easykitchen.domain.model.AiProblem
import com.kvrae.easykitchen.domain.usecases.FillRecipeUseCase
import com.kvrae.easykitchen.utils.UiText
import com.kvrae.easykitchen.utils.aiErrorText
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
    private val fillRecipe: FillRecipeUseCase,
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
    /** The AI is completing the recipe, and the fields wait for it. */
    var isFilling by mutableStateOf(false)
        private set
    var fillError by mutableStateOf<UiText?>(null)
        private set
    /** For the button that solves a problem with the account. */
    var fillProblem by mutableStateOf<AiProblem?>(null)
        private set
    /** Whether the user is being asked if everyone may see the recipe. */
    var isAsking by mutableStateOf(false)
        private set
    /** The name that others will see, like the server makes it. */
    var publicName by mutableStateOf("")
        private set

    private val _sent = Channel<Unit>(Channel.CONFLATED)
    val sent: Flow<Unit> = _sent.receiveAsFlow()

    private val _filled = Channel<RecipeDraft>(Channel.CONFLATED)
    /** The recipe as it was before the AI completed it, for [undoFill]. */
    val filled: Flow<RecipeDraft> = _filled.receiveAsFlow()

    private val _photoErrors = Channel<Unit>(Channel.CONFLATED)
    val photoErrors: Flow<Unit> = _photoErrors.receiveAsFlow()

    private var keeping: Job? = null

    init {
        viewModelScope.launch { draft = community.draft() }
        viewModelScope.launch { username.collect { publicName = it.substringBefore('@').trim() } }
    }

    fun edit(change: (RecipeDraft) -> RecipeDraft) {
        val current = draft ?: return
        if (isSending || isFilling) return
        val changed = change(current)
        draft = changed
        problem = null
        keeping?.cancel()
        keeping = viewModelScope.launch {
            delay(KEEP_AFTER_MILLIS)
            community.keepDraft(changed)
        }
    }

    /** Adds the user's own photo, a JPEG. Everyone will see it once the recipe is accepted. */
    fun addPhoto(jpeg: ByteArray) {
        viewModelScope.launch {
            val path = community.keepPhoto(jpeg)
            if (path == null) photoFailed() else edit { it.copy(photo = path) }
        }
    }

    fun removePhoto() = edit { it.copy(photo = null) }

    fun photoFailed() {
        _photoErrors.trySend(Unit)
    }

    /** Lets the AI add what is missing. */
    fun fill(language: String) {
        val current = draft ?: return
        if (isSending || isFilling || !current.canFill) return
        isFilling = true
        fillError = null
        fillProblem = null
        keeping?.cancel()
        viewModelScope.launch {
            // In case the app is closed meanwhile
            community.keepDraft(current)
            fillRecipe(current, language)
                .onSuccess {
                    draft = it
                    problem = null
                    community.keepDraft(it)
                    _filled.send(current)
                }
                .onFailure {
                    fillProblem = (it as? AiException)?.problem
                    fillError = if (fillProblem == AiProblem.BLOCKED) UiText.Res(R.string.community_fill_not_a_dish)
                    else aiErrorText(it, limitReached = R.plurals.account_chat_limit_reached)
                }
            isFilling = false
        }
    }

    /** Also works after the screen is gone, unless the recipe has been sent. */
    suspend fun undoFill(before: RecipeDraft) {
        val kept = community.draft()
        if (kept.isBlank || !kept.isSameAs(before)) return
        // Another photo may have been chosen since then
        val restored = before.copy(photo = kept.photo)
        edit { restored }
        community.keepDraft(restored)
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
        if (isSending || isFilling) return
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
