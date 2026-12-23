package com.kvrae.easykitchen.presentation.miscellaneous.kit

import com.kvrae.easykitchen.utils.AppLanguage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LanguageSwitcherTest {

    @Test
    fun `every language of the app has its own greeting`() {
        for (language in AppLanguage.entries.filter { it.tag != null }) {
            assertEquals(language.tag, LanguageGreeting.of(language, listOf("de")).language)
        }
    }

    @Test
    fun `following the phone greets in its first language the app has`() {
        assertEquals(LanguageGreeting.ARABIC, LanguageGreeting.of(AppLanguage.SYSTEM, listOf("de", "ar", "fr")))
        assertEquals(LanguageGreeting.ENGLISH, LanguageGreeting.of(AppLanguage.SYSTEM, listOf("de")))
        assertEquals(LanguageGreeting.ENGLISH, LanguageGreeting.of(AppLanguage.SYSTEM, emptyList()))
    }

    @Test
    fun `the greeting stays long enough to read when the recipes are already there`() = runTest {
        LanguageSwitcher.whileGreeting {}
        assertEquals(LanguageSwitcher.MIN_GREETING_MS, currentTime)
    }

    @Test
    fun `the greeting waits for the recipes`() = runTest {
        var loaded = false
        LanguageSwitcher.whileGreeting { delay(1_500); loaded = true }
        assertTrue(loaded)
        assertEquals(1_500, currentTime)
    }

    @Test
    fun `a sleeping server doesn't hold the language change up`() = runTest {
        LanguageSwitcher.whileGreeting { awaitCancellation() }
        assertEquals(LanguageSwitcher.MAX_LOADING_MS, currentTime)
    }
}
