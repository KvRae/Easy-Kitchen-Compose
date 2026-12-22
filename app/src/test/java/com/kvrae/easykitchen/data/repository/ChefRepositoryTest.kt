package com.kvrae.easykitchen.data.repository

import com.kvrae.easykitchen.data.remote.datasource.AiRemoteDataSource
import com.kvrae.easykitchen.data.remote.dto.AiChatResponse
import com.kvrae.easykitchen.domain.model.AiException
import com.kvrae.easykitchen.domain.model.AiProblem
import com.kvrae.easykitchen.domain.model.AiQuota
import com.kvrae.easykitchen.domain.model.MessageLimitStatus.Allowed
import com.kvrae.easykitchen.domain.model.MessageLimitStatus.LimitReached
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChefRepositoryTest {
    private val remote = mockk<AiRemoteDataSource>()
    private val chef = ChefRepositoryImpl(remote)

    @Test
    fun `each answer updates the questions left`() = runTest {
        coEvery { remote.chat("Hi") } returns AiChatResponse("Hello", remaining = 3, limit = 5)
        assertEquals("Hello", chef.ask("Hi").getOrNull())
        assertEquals(Allowed(3, 5), chef.limit.value)

        coEvery { remote.chat("Hi") } returns AiChatResponse("Hello", remaining = 0, limit = 5)
        chef.ask("Hi")
        assertEquals(LimitReached(5), chef.limit.value)
    }

    @Test
    fun `a refused question updates the limit, and a new day lifts it`() = runTest {
        coEvery { remote.chat(any()) } throws AiException(AiProblem.DEVICE_LIMIT, AiQuota(0, 5))
        assertTrue(chef.ask("Hi").isFailure)
        assertEquals(LimitReached(5), chef.limit.value)

        coEvery { remote.chatQuota() } returns AiQuota(5, 5)
        chef.refreshLimit()
        assertEquals(Allowed(5, 5), chef.limit.value)
    }

    @Test
    fun `being offline leaves the limit as it was`() = runTest {
        coEvery { remote.chatQuota() } throws AiException(AiProblem.OFFLINE)
        coEvery { remote.chat(any()) } throws AiException(AiProblem.OFFLINE)
        chef.refreshLimit()
        assertTrue(chef.ask("Hi").isFailure)
        assertEquals(Allowed(5, 5), chef.limit.value)
    }
}
