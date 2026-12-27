package com.kvrae.easykitchen.data.repository

import com.kvrae.easykitchen.domain.model.RecipeDraft
import com.kvrae.easykitchen.data.remote.datasource.AiRemoteDataSource
import com.kvrae.easykitchen.domain.model.AiException
import com.kvrae.easykitchen.domain.model.AiQuota
import com.kvrae.easykitchen.domain.model.CHEF_MESSAGES_PER_DAY
import com.kvrae.easykitchen.domain.model.MessageLimitStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The AI chef, shared by the Chef tab and cook mode. The server counts the questions. */
interface ChefRepository {
    /** Questions left today, as last heard from the server. */
    val limit: StateFlow<MessageLimitStatus>

    /** Asks the server how many are left; without an answer, [limit] stays as it was. */
    suspend fun refreshLimit()

    /** Failures are [AiException]s. */
    suspend fun ask(prompt: String): Result<String>

    /** The [draft] with what was missing, in [language]. Counts as a question. Failures are [AiException]s. */
    suspend fun fillRecipe(draft: RecipeDraft, language: String): Result<RecipeDraft>
}

class ChefRepositoryImpl(private val remote: AiRemoteDataSource) : ChefRepository {
    private val _limit = MutableStateFlow<MessageLimitStatus>(
        MessageLimitStatus.Allowed(remaining = CHEF_MESSAGES_PER_DAY, maxPerDay = CHEF_MESSAGES_PER_DAY)
    )
    override val limit: StateFlow<MessageLimitStatus> = _limit.asStateFlow()

    override suspend fun refreshLimit() {
        try {
            update(remote.chatQuota())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // The server checks the limit again with every question
        }
    }

    override suspend fun ask(prompt: String): Result<String> = counted {
        val answer = remote.chat(prompt)
        update(AiQuota(answer.remaining, answer.limit))
        answer.reply
    }

    override suspend fun fillRecipe(draft: RecipeDraft, language: String): Result<RecipeDraft> = counted {
        val answer = remote.fillRecipe(draft.toAiRequest(language))
        update(AiQuota(answer.remaining, answer.limit))
        draft.filledWith(answer.recipe)
    }

    private suspend fun <T> counted(request: suspend () -> T): Result<T> = try {
        Result.success(request())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        (e as? AiException)?.quota?.let(::update)
        Result.failure(e)
    }

    private fun update(quota: AiQuota) {
        _limit.value =
            if (quota.remaining > 0) MessageLimitStatus.Allowed(quota.remaining, quota.limit)
            else MessageLimitStatus.LimitReached(quota.limit)
    }
}
