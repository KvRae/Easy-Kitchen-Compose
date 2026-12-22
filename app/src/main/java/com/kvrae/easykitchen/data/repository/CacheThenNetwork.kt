package com.kvrae.easykitchen.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Emits the saved data at once (when there is any), then the server's data when it arrives.
 * The server can take about a minute to answer after being idle, so nobody should wait for it
 * when there is something to show. A failure is only emitted when there is no saved data.
 */
internal fun <T> cacheThenNetwork(
    readCache: suspend () -> List<T>,
    fetchAndSave: suspend () -> List<T>,
): Flow<Result<List<T>>> = flow {
    val cached = readCache()
    if (cached.isNotEmpty()) emit(Result.success(cached))

    val fresh = try {
        Result.success(fetchAndSave())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
    if (fresh.isSuccess || cached.isEmpty()) emit(fresh)
}
