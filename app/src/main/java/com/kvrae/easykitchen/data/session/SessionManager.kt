package com.kvrae.easykitchen.data.session

import com.kvrae.easykitchen.data.remote.datasource.SessionRemoteDataSource
import com.kvrae.easykitchen.data.remote.dto.LoginResponse
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import java.io.IOException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Nobody is signed in, or the server no longer accepts the session. */
class SignedOutException : Exception("Not signed in")

/** The signed-in account's tokens. Access tokens last minutes, so they are renewed when needed. */
class SessionManager(
    private val store: SessionStore,
    private val remote: SessionRemoteDataSource,
    private val now: () -> Long = System::currentTimeMillis,
) {
    // A refresh token works once: two renewals at the same time would end the session
    private val mutex = Mutex()
    private var loaded = false
    private var session: Session? = null
    private var remembered = true

    /** [remember]: stay signed in after the app is closed. */
    suspend fun start(response: LoginResponse, remember: Boolean) = mutex.withLock {
        remembered = remember
        if (!remember) store.clear()
        keep(response.token, response.refreshToken, response.expiresIn)
    }

    /** Signs out on this phone and returns the refresh token, for [endOnServer]. */
    suspend fun end(): String? = mutex.withLock {
        val ended = current()
        session = null
        store.clear()
        ended?.refreshToken
    }

    /** The phone is already signed out, so a failure only leaves a session that expires by itself. */
    suspend fun endOnServer(refreshToken: String) {
        try {
            remote.logout(refreshToken)
        } catch (e: IOException) {
            // Offline
        }
    }

    /** Sends a request with the account's token, once more with a new one if the server refuses it. */
    suspend fun authorized(send: suspend (token: String) -> HttpResponse): HttpResponse {
        val token = accessToken()
        val response = send(token)
        if (response.status != HttpStatusCode.Unauthorized) return response
        val second = send(accessToken(rejected = token))
        if (second.status == HttpStatusCode.Unauthorized) throw SignedOutException()
        return second
    }

    private suspend fun accessToken(rejected: String? = null): String = mutex.withLock {
        val current = current() ?: throw SignedOutException()
        if (current.accessToken != rejected && now() < current.expiresAtMillis - EARLY_MILLIS) {
            return@withLock current.accessToken
        }
        // Stopping between the server's answer and saving it would lose the new refresh token
        withContext(NonCancellable) {
            val renewed = remote.refresh(current.refreshToken)
            if (renewed == null) {
                session = null
                store.clear()
                throw SignedOutException()
            }
            keep(renewed.token, renewed.refreshToken, renewed.expiresIn)
            renewed.token
        }
    }

    private suspend fun current(): Session? {
        if (!loaded) {
            session = session ?: store.load()
            loaded = true
        }
        return session
    }

    private suspend fun keep(token: String, refreshToken: String, expiresInSeconds: Long) {
        val new = Session(token, refreshToken, now() + expiresInSeconds * 1000)
        session = new
        loaded = true
        if (remembered) store.save(new)
    }

    private companion object {
        const val EARLY_MILLIS = 30_000L
    }
}
