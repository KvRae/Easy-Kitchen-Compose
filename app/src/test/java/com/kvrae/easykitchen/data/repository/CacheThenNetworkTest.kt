package com.kvrae.easykitchen.data.repository

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class CacheThenNetworkTest {

    private val saved = listOf("saved")
    private val fresh = listOf("fresh")

    @Test
    fun `saved data arrives without waiting for the server`() = runTest {
        val server = CompletableDeferred<List<String>>()
        val updates = cacheThenNetwork({ saved }, { server.await() })

        assertEquals(saved, updates.first().getOrThrow())

        val all = async { updates.toList() }
        server.complete(fresh)
        assertEquals(listOf(saved, fresh), all.await().map { it.getOrThrow() })
    }

    @Test
    fun `without saved data the server's answer is the first value`() = runTest {
        val all = cacheThenNetwork({ emptyList() }, { fresh }).toList()
        assertEquals(listOf(fresh), all.map { it.getOrThrow() })
    }

    @Test
    fun `a failure is hidden when there is saved data`() = runTest {
        val all = cacheThenNetwork({ saved }, { throw Exception("timeout") }).toList()
        assertEquals(listOf(saved), all.map { it.getOrThrow() })
    }

    @Test
    fun `a failure is reported when there is nothing to show`() = runTest {
        val all = cacheThenNetwork<String>({ emptyList() }, { throw Exception("timeout") }).toList()
        assertEquals("timeout", all.single().exceptionOrNull()?.message)
    }

    @Test
    fun `one-shot callers with saved data never contact the server`() = runTest {
        var asked = false
        cacheThenNetwork({ saved }, { asked = true; fresh }).first()
        assertFalse(asked)
    }
}
