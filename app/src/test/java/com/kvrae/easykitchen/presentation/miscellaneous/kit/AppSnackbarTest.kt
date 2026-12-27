package com.kvrae.easykitchen.presentation.miscellaneous.kit

import androidx.compose.material3.SnackbarHostState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppSnackbarTest {

    private val host = SnackbarHostState()
    private val shown get() = host.currentSnackbarData

    @Test
    fun `the action runs only when its button is tapped`() = runTest(UnconfinedTestDispatcher()) {
        val snackbar = AppSnackbar(host, backgroundScope)
        var left = 0

        snackbar.show("Leave?", "Leave") { left++ }
        assertEquals("Leave", shown?.visuals?.actionLabel)
        shown?.dismiss()
        assertEquals(0, left)

        snackbar.show("Leave?", "Leave") { left++ }
        shown?.performAction()
        assertEquals(1, left)
    }

    @Test
    fun `a new message replaces the old one without running its action`() = runTest(UnconfinedTestDispatcher()) {
        val snackbar = AppSnackbar(host, backgroundScope)
        var undone = false

        snackbar.show("Pantry emptied", "Undo") { undone = true }
        snackbar.show("Saved")

        assertEquals("Saved", shown?.visuals?.message)
        assertFalse(undone)
    }

    @Test
    fun `a new message doesn't stop an undo that has started`() = runTest(UnconfinedTestDispatcher()) {
        val snackbar = AppSnackbar(host, backgroundScope)
        val database = kotlinx.coroutines.CompletableDeferred<Unit>()
        var undone = false

        snackbar.show("Pantry emptied", "Undo") {
            database.await()
            undone = true
        }
        shown?.performAction()
        snackbar.show("Saved")
        database.complete(Unit)

        assertTrue(undone)
    }

    @Test
    fun `a question goes away with the screen that asked it`() = runTest(UnconfinedTestDispatcher()) {
        val question = AppSnackbar(host, backgroundScope).show("Leave?", "Leave")
        question.cancel()
        assertNull(shown)
    }
}
