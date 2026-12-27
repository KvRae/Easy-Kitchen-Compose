package com.kvrae.easykitchen.data.repository

import java.util.UUID
import kotlinx.coroutines.NonCancellable
import com.kvrae.easykitchen.data.remote.datasource.CommunityRemoteDataSource
import com.kvrae.easykitchen.data.remote.dto.MySharedRecipes
import com.kvrae.easykitchen.data.remote.dto.ReportRequest
import com.kvrae.easykitchen.domain.model.CommunityException
import com.kvrae.easykitchen.domain.model.CommunityProblem
import com.kvrae.easykitchen.domain.model.RecipeDraft
import com.kvrae.easykitchen.domain.model.ReportReason
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Recipes the user shares with everyone, and reports about recipes. Failures are [CommunityException]s. */
interface CommunityRepository {
    /** Sends the recipe for review, in place of the refused one it corrects. */
    suspend fun share(draft: RecipeDraft, language: String): Result<Unit>
    suspend fun mine(): Result<MySharedRecipes>
    suspend fun remove(id: String): Result<Unit>
    suspend fun report(recipeId: String, reason: ReportReason, details: String): Result<Unit>

    /** The recipe being written is kept on the phone until it is sent. */
    suspend fun draft(): RecipeDraft
    suspend fun keepDraft(draft: RecipeDraft)

    /** Saves a photo for the recipe being written and gives its path, or null when the phone is full. */
    suspend fun keepPhoto(jpeg: ByteArray): String?
}

class CommunityRepositoryImpl(
    private val remote: CommunityRemoteDataSource,
    private val draftFile: File,
) : CommunityRepository {
    private val json = Json { ignoreUnknownKeys = true }
    private val fileLock = Mutex()
    private val photos = File(draftFile.parentFile, "recipe_photos")

    override suspend fun share(draft: RecipeDraft, language: String): Result<Unit> = result {
        remote.share(draft.toRequest(language), draft.photo?.let { readPhoto(it) })
        draft.replaces?.let { old ->
            try {
                remote.remove(old)
            } catch (_: CommunityException) {
                // The new recipe is sent, and the old one can still be removed from the list
            }
        }
    }

    override suspend fun mine() = result { remote.mine() }

    override suspend fun remove(id: String) = result {
        try {
            remote.remove(id)
        } catch (e: CommunityException) {
            // Already removed is what was asked for
            if (e.problem != CommunityProblem.NOT_FOUND) throw e
        }
    }

    override suspend fun report(recipeId: String, reason: ReportReason, details: String) =
        result { remote.report(ReportRequest(recipeId, reason.code, details.trim())) }

    override suspend fun draft(): RecipeDraft = file {
        try {
            json.decodeFromString<RecipeDraft>(draftFile.readText())
        } catch (_: IOException) {
            RecipeDraft()
        } catch (_: SerializationException) {
            RecipeDraft()
        }
    }

    override suspend fun keepDraft(draft: RecipeDraft): Unit = file {
        try {
            if (draft.isBlank) draftFile.delete() else draftFile.writeText(json.encodeToString(draft))
            // Only the photo of this draft is still needed
            photos.listFiles()?.filter { it.path != draft.photo }?.forEach { it.delete() }
            Unit
        } catch (_: IOException) {
            // The phone is full: the text stays on the screen
        }
    }

    override suspend fun keepPhoto(jpeg: ByteArray): String? = file {
        try {
            photos.mkdirs()
            // Another name each time, because the screen keeps pictures by their path
            File(photos, "${UUID.randomUUID()}.jpg").apply { writeBytes(jpeg) }.path
        } catch (_: IOException) {
            null
        }
    }

    private suspend fun readPhoto(path: String): ByteArray? = file {
        try {
            File(path).readBytes()
        } catch (_: IOException) {
            null
        }
    }

    /** Finishes even when the screen that asked is gone, so that the last words are kept. */
    private suspend fun <T> file(work: () -> T): T = withContext(NonCancellable + Dispatchers.IO) { fileLock.withLock { work() } }

    private suspend fun <T> result(work: suspend () -> T): Result<T> = try {
        Result.success(work())
    } catch (e: CommunityException) {
        Result.failure(e)
    }
}
