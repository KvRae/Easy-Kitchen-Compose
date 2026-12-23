package com.kvrae.easykitchen.data.session

import com.kvrae.easykitchen.data.remote.datasource.SessionRemoteDataSource
import com.kvrae.easykitchen.data.remote.dto.LoginResponse
import com.kvrae.easykitchen.data.remote.dto.RefreshResponse
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import java.io.IOException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MemorySessionStore(var saved: Session? = null) : SessionStore {
    override suspend fun load() = saved
    override suspend fun save(session: Session) { saved = session }
    override suspend fun clear() { saved = null }
}

/** Like the server: each refresh token works once. */
class FakeSessionServer(var valid: String? = "refresh-1") : SessionRemoteDataSource {
    var refreshes = 0
    var offline = false

    override suspend fun refresh(refreshToken: String): RefreshResponse? {
        delay(10)
        if (offline) throw IOException("offline")
        if (refreshToken != valid) return null
        refreshes++
        valid = "refresh-${refreshes + 1}"
        return RefreshResponse("access-${refreshes + 1}", valid!!, 900)
    }

    override suspend fun logout(refreshToken: String) { if (refreshToken == valid) valid = null }
}

private const val NOW = 1_000_000L

fun signedIn(server: SessionRemoteDataSource = FakeSessionServer()) =
    SessionManager(MemorySessionStore(Session("access-1", "refresh-1", NOW + 900_000)), server) { NOW }

class SessionManagerTest {
    private var time = NOW
    private val server = FakeSessionServer()
    private val store = MemorySessionStore()
    private val session = SessionManager(store, server) { time }
    private val login = LoginResponse(token = "access-1", refreshToken = "refresh-1", expiresIn = 900)
    private val used = mutableListOf<String>()

    /** Accepts every token except the ones in [rejected]. */
    private suspend fun SessionManager.call(vararg rejected: String) = authorized { token ->
        used += token
        HttpClient(MockEngine { respond("", if (token in rejected) HttpStatusCode.Unauthorized else HttpStatusCode.OK) })
            .get("https://example.com") { bearerAuth(token) }
    }

    private suspend fun signedOut(block: suspend () -> Unit) =
        assertTrue(runCatching { block() }.exceptionOrNull() is SignedOutException)

    @Test
    fun `the token is used until just before it expires, then renewed and saved`() = runTest {
        session.start(login, remember = true)
        session.call()
        time += 880_000
        session.call()
        assertEquals(listOf("access-1", "access-2"), used)
        assertEquals("refresh-2", store.saved!!.refreshToken)
    }

    @Test
    fun `requests at the same time renew it once`() = runTest {
        session.start(login, remember = true)
        time += 900_000
        List(5) { async { session.call() } }.awaitAll()
        assertEquals(1, server.refreshes)
        assertEquals(List(5) { "access-2" }, used)
    }

    @Test
    fun `a refused token is renewed and the request sent once more`() = runTest {
        session.start(login, remember = true)
        assertEquals(HttpStatusCode.OK, session.call("access-1").status)
        assertEquals(listOf("access-1", "access-2"), used)
        signedOut { session.call("access-2", "access-3") }
    }

    @Test
    fun `an ended session signs out, but being offline does not`() = runTest {
        session.start(login, remember = true)
        time += 900_000
        server.offline = true
        assertTrue(runCatching { session.call() }.exceptionOrNull() is IOException)
        assertEquals("refresh-1", store.saved!!.refreshToken)

        server.offline = false
        server.valid = null
        signedOut { session.call() }
        assertNull(store.saved)
    }

    @Test
    fun `it is only saved when asked, also after renewing`() = runTest {
        store.saved = Session("old", "old", 0)
        session.start(login, remember = false)
        time += 900_000
        session.call()
        assertNull(store.saved)
        assertEquals(listOf("access-2"), used)
    }

    @Test
    fun `it survives closing the app, and signing out ends it here and on the server`() = runTest {
        session.start(login, remember = true)
        val reopened = SessionManager(store, server) { time }
        reopened.call()
        reopened.endOnServer(reopened.end()!!)
        assertNull(store.saved)
        assertNull(server.valid)
        signedOut { reopened.call() }
        assertNull(reopened.end())
    }
}
