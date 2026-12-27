package com.kvrae.easykitchen.data.repository

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.emptyFlow
import com.kvrae.easykitchen.data.local.CatalogueVersion
import com.kvrae.easykitchen.data.local.dao.MealDao
import com.kvrae.easykitchen.data.mapper.toEntity
import com.kvrae.easykitchen.data.mapper.toResponse
import com.kvrae.easykitchen.data.remote.datasource.MealRemoteDataSource
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

interface MealRepository {
    /**
     * Saved meals first, then the server's if they have changed. Without saved meals, the first few
     * from the server and then all of them. A failure is only emitted when no meals are saved.
     */
    fun observeMeals(): Flow<Result<List<MealResponse>>>

    /** Each time new or changed meals have come from the server. */
    val downloads: Flow<Unit> get() = emptyFlow()

    /** All meals: the saved ones when there are any, otherwise the server's. */
    suspend fun getMeals(): Result<List<MealResponse>> = observeMeals().first()
}

class MealRepositoryImpl(
    private val remoteDataSource: MealRemoteDataSource,
    private val localDataSource: MealDao,
    private val recipeInfo: RecipeInfoRepository,
    private val version: CatalogueVersion,
    // Reading and converting every recipe would make the screen stutter on the main thread
    private val background: CoroutineDispatcher = Dispatchers.IO,
) : MealRepository {

    private val _downloads = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    override val downloads: Flow<Unit> = _downloads.asSharedFlow()

    override fun observeMeals(): Flow<Result<List<MealResponse>>> = flow {
        val saved = readSaved()
        if (saved.isNotEmpty()) {
            emit(Result.success(saved))
            update(hasSaved = true).getOrNull()?.let { emit(Result.success(it)) }
            return@flow
        }
        coroutineScope {
            // Together, so that a slow or failed first page never delays the full list
            val firstPage = async { attempt { remoteDataSource.getFirstMeals(FIRST_PAGE) }.getOrNull() }
            val all = async { updateOrSaved() }
            val preview = select {
                all.onAwait { null }
                firstPage.onAwait { it }
            }
            if (!preview.isNullOrEmpty()) emit(Result.success(preview))
            firstPage.cancel()
            emit(all.await())
        }
    }.flowOn(background)

    override suspend fun getMeals(): Result<List<MealResponse>> = withContext(background) {
        val saved = readSaved()
        if (saved.isNotEmpty()) Result.success(saved) else updateOrSaved()
    }

    private suspend fun readSaved() = localDataSource.getAllMeals().map { it.toResponse() }

    private suspend fun updateOrSaved(): Result<List<MealResponse>> =
        update(hasSaved = false).mapCatching { it ?: readSaved() }

    private val updating = Mutex()

    @Volatile
    private var updates = 0
    private var lastUpdate: Result<List<MealResponse>?> = Result.success(null)

    /**
     * Downloads and saves the recipes, or gives null when the saved ones are still the newest.
     * Screens that ask during a download get its result instead of starting another.
     */
    private suspend fun update(hasSaved: Boolean): Result<List<MealResponse>?> {
        val seen = updates
        return updating.withLock {
            if (updates == seen) {
                lastUpdate = attempt { download(hasSaved) }
                updates++
            }
            lastUpdate
        }
    }

    private suspend fun download(hasSaved: Boolean): List<MealResponse>? {
        val download = remoteDataSource.getMeals(if (hasSaved) version.read() else null) ?: return null
        // No version until everything is saved: the worst that can happen is downloading it again
        version.save(null)
        localDataSource.replaceAll(download.meals.map { it.toEntity() })
        if (recipeInfo.saveFromServer(download.meals)) version.save(download.version)
        _downloads.tryEmit(Unit)
        return download.meals
    }

    private suspend fun <T> attempt(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    companion object {
        const val FIRST_PAGE = 40
    }
}
