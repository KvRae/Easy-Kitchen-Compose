package com.kvrae.easykitchen.presentation.community

import com.kvrae.easykitchen.data.remote.datasource.CommunityRemoteDataSource
import com.kvrae.easykitchen.data.remote.dto.MySharedRecipes
import com.kvrae.easykitchen.data.remote.dto.ReportRequest
import com.kvrae.easykitchen.data.remote.dto.ShareRecipeRequest
import com.kvrae.easykitchen.data.remote.dto.SharedRecipe
import com.kvrae.easykitchen.data.repository.CommunityRepositoryImpl
import com.kvrae.easykitchen.domain.model.CommunityException
import com.kvrae.easykitchen.domain.model.CommunityProblem
import com.kvrae.easykitchen.domain.model.IngredientLine
import com.kvrae.easykitchen.domain.model.RecipeDraft
import com.kvrae.easykitchen.domain.model.ReportReason
import com.kvrae.easykitchen.domain.model.StepLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class CommunityViewModelsTest {
    @get:Rule val folder = TemporaryFolder()

    private class FakeServer : CommunityRemoteDataSource {
        var problem: CommunityProblem? = null
        val shared = mutableListOf<ShareRecipeRequest>()
        val removed = mutableListOf<String>()
        val reports = mutableListOf<ReportRequest>()
        var answers = listOf(emptyList<SharedRecipe>())
        var asked = 0

        private fun check() = problem?.let { throw CommunityException(it) }
        override suspend fun share(recipe: ShareRecipeRequest) { check(); shared += recipe }
        override suspend fun mine(): MySharedRecipes { check(); return MySharedRecipes("sami", answers[minOf(asked++, answers.lastIndex)]) }
        override suspend fun remove(id: String) { check(); removed += id }
        override suspend fun report(report: ReportRequest) { check(); reports += report }
    }

    private val server = FakeServer()
    private val repository by lazy { CommunityRepositoryImpl(server, folder.root.resolve("draft.json")) }
    private val brik = RecipeDraft("Brik", listOf(IngredientLine(0, "Egg", "1")), listOf(StepLine(0, "Fry.")))

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    /** The kept draft is read on another thread. */
    private fun form(name: String = "sami"): ShareRecipeViewModel = ShareRecipeViewModel(repository, flowOf(name)).also { waitFor { it.draft != null } }

    private fun waitFor(condition: () -> Boolean) = runBlocking {
        kotlinx.coroutines.withTimeout(5_000) { while (!condition()) kotlinx.coroutines.delay(5) }
    }

    @Test
    fun `an incomplete recipe is not sent`() {
        val form = form()
        assertFalse(form.showMissing)
        form.ask()
        assertTrue(form.showMissing)
        assertFalse(form.isAsking)
        assertTrue(server.shared.isEmpty())
    }

    @Test
    fun `nothing is shared until the user agrees`() {
        val form = form()
        form.edit { brik }
        form.confirm("en")
        form.ask()
        assertTrue(form.isAsking)
        form.cancel()
        form.confirm("en")
        assertFalse(form.isSending)
        assertTrue(server.shared.isEmpty())
        assertEquals(brik, form.draft)
    }

    @Test
    fun `a sent recipe leaves an empty form, also next time`() {
        val form = form()
        form.edit { brik }
        form.ask()
        form.confirm("fr")
        waitFor { !form.isSending }
        assertEquals("fr", server.shared.single().language)
        assertTrue(form.draft!!.isBlank)
        assertTrue(form().draft!!.isBlank)
        runBlocking { form.sent.first() }
    }

    @Test
    fun `a recipe that could not be sent is kept on the phone`() {
        server.problem = CommunityProblem.OFFLINE
        val form = form()
        form.edit { brik }
        form.ask()
        form.confirm("en")
        waitFor { !form.isSending }
        assertEquals(CommunityProblem.OFFLINE, form.problem)
        assertEquals(brik, form.draft)
        assertEquals(brik, form().draft)
        form.edit { it.copy(name = "Brik 2") }
        assertNull(form.problem)
    }

    @Test
    fun `leaving the form keeps the last words`() {
        val form = form()
        form.edit { brik }
        form.keepNow()
        waitFor { runBlocking { repository.draft() } == brik }
    }

    @Test
    fun `an email used as username is never shown in full`() = assertEquals("sami", form("sami@example.com").publicName)

    @Test
    fun `a corrected recipe takes the place of the refused one`() = runTest {
        repository.share(brik.copy(replaces = "old"), "en").getOrThrow()
        assertEquals(listOf("old"), server.removed)
    }

    @Test
    fun `starting to correct doesn't throw away corrections or another recipe`() = runTest {
        val refused = SharedRecipe("old", "Brik", "rejected")
        val list = SharedRecipesViewModel(repository)
        assertFalse(list.hasOtherDraft(refused))
        list.correct(refused)
        repository.keepDraft(repository.draft().copy(name = "Better brik"))
        assertFalse(list.hasOtherDraft(refused))
        list.correct(refused)
        assertEquals("Better brik", repository.draft().name)
        assertTrue(list.hasOtherDraft(SharedRecipe("other", "Soup", "rejected")))
    }

    @Test
    fun `follows a review until it is done`() = runTest {
        val waiting = SharedRecipe("1", "Brik", "waiting")
        server.answers = listOf(listOf(waiting), listOf(waiting), listOf(waiting.copy(status = "published")))
        val list = SharedRecipesViewModel(repository)
        list.follow()
        assertEquals(3, server.asked)
        assertEquals(30_000L, currentTime)
        assertTrue((list.state.value as SharedRecipesState.Success).recipes.single().isPublished)
    }

    @Test
    fun `losing the connection keeps the list, and a removed recipe disappears`() = runTest {
        server.answers = listOf(listOf(SharedRecipe("1", "Brik", "published"), SharedRecipe("2", "Soup", "published")))
        val list = SharedRecipesViewModel(repository)
        list.follow()
        server.problem = CommunityProblem.OFFLINE
        list.follow()
        assertEquals(CommunityProblem.OFFLINE, list.remove("1"))
        assertEquals(2, (list.state.value as SharedRecipesState.Success).recipes.size)
        // Already removed, for example on another phone
        server.problem = CommunityProblem.NOT_FOUND
        assertNull(list.remove("1"))
        assertEquals("2", (list.state.value as SharedRecipesState.Success).recipes.single().id)
    }

    @Test
    fun `a report is sent once, and a failed one can be sent again`() {
        val report = ReportRecipeViewModel(repository)
        var sent = 0
        server.problem = CommunityProblem.SIGNED_OUT
        report.send("1", ReportReason.UNSAFE, " nuts ") { sent++ }
        assertEquals(CommunityProblem.SIGNED_OUT, report.state.value.problem)
        server.problem = null
        report.send("1", ReportReason.UNSAFE, " nuts ") { sent++ }
        assertEquals(1, sent)
        assertEquals(ReportRequest("1", "unsafe", "nuts"), server.reports.single())
    }
}
