package com.kvrae.easykitchen.presentation.account

import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.remote.dto.CodeSentResponse
import com.kvrae.easykitchen.domain.model.AccountException
import com.kvrae.easykitchen.domain.model.AccountProblem
import com.kvrae.easykitchen.utils.UiText
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmailCodeFlowTest {
    private var codes = 0
    private var sendProblem: AccountProblem? = null
    private var confirmProblem: AccountProblem? = null
    private val confirmed = mutableListOf<Pair<String, String>>()

    private val flow = EmailCodeFlow(
        CoroutineScope(Dispatchers.Unconfined),
        sendCode = {
            sendProblem?.let { Result.failure(AccountException(it)) }
                ?: Result.success(CodeSentResponse("a@b.c", "token-${++codes}"))
        },
        confirmCode = { token, code ->
            confirmed += token to code
            confirmProblem?.let { Result.failure(AccountException(it)) } ?: Result.success(Unit)
        },
    )

    @Test
    fun `a wrong code can be corrected, and a new code replaces the old one`() {
        flow.send()
        assertEquals("a@b.c", flow.state.value.email)
        confirmProblem = AccountProblem.WRONG_CODE
        flow.confirm("111111")
        assertEquals(UiText.Res(R.string.account_error_wrong_code), flow.state.value.error)

        flow.send()
        assertNull(flow.state.value.error)
        confirmProblem = null
        flow.confirm("222222")
        assertTrue(flow.state.value.done)
        assertEquals(listOf("token-1" to "111111", "token-2" to "222222"), confirmed)
    }

    @Test
    fun `a failed sign-up stays on the details`() {
        sendProblem = AccountProblem.ACCOUNT_EXISTS
        flow.send()
        assertNull(flow.state.value.email)
        assertEquals(UiText.Res(R.string.account_error_exists), flow.state.value.error)
        assertTrue(!flow.state.value.busy)
    }

    @Test
    fun `an already confirmed email is done, and a lost session asks to sign in`() {
        sendProblem = AccountProblem.ALREADY_CONFIRMED
        flow.send()
        assertTrue(flow.state.value.done)
        assertNull(flow.state.value.error)

        flow.restart()
        sendProblem = AccountProblem.SIGNED_OUT
        flow.send()
        assertTrue(flow.state.value.signedOut)
    }

    @Test
    fun `tapping twice sends one code`() {
        val answer = CompletableDeferred<Result<CodeSentResponse>>()
        var sent = 0
        val slow = EmailCodeFlow(CoroutineScope(Dispatchers.Unconfined), { sent++; answer.await() }, { _, _ -> Result.success(Unit) })
        slow.send()
        slow.send()
        assertEquals(1, sent)
        assertTrue(slow.state.value.sending)
    }
}
