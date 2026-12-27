package com.kvrae.easykitchen.presentation.community

import com.kvrae.easykitchen.data.remote.dto.AiRecipe
import com.kvrae.easykitchen.data.remote.dto.SharedIngredient
import com.kvrae.easykitchen.data.repository.ChefRepository
import com.kvrae.easykitchen.domain.model.AiException
import com.kvrae.easykitchen.domain.model.AiProblem
import com.kvrae.easykitchen.domain.model.MealFood
import com.kvrae.easykitchen.domain.model.MessageLimitStatus
import com.kvrae.easykitchen.domain.model.Nutrition
import com.kvrae.easykitchen.domain.model.ScanConfidence
import com.kvrae.easykitchen.domain.usecases.FillRecipeUseCase
import com.kvrae.easykitchen.domain.usecases.StartRecipeDraftUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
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
        val photos = mutableListOf<ByteArray?>()
        val removed = mutableListOf<String>()
        val reports = mutableListOf<ReportRequest>()
        var answers = listOf(emptyList<SharedRecipe>())
        var asked = 0

        private fun check() = problem?.let { throw CommunityException(it) }
        override suspend fun share(recipe: ShareRecipeRequest, photo: ByteArray?) { check(); shared += recipe; photos += photo }
        override suspend fun mine(): MySharedRecipes { check(); return MySharedRecipes("sami", answers[minOf(asked++, answers.lastIndex)]) }
        override suspend fun remove(id: String) { check(); removed += id }
        override suspend fun report(report: ReportRequest) { check(); reports += report }
    }

    private val server = FakeServer()
    private val repository by lazy { CommunityRepositoryImpl(server, folder.root.resolve("draft.json")) }
    private class FakeChef : ChefRepository {
        var answer: Result<AiRecipe> = Result.success(AiRecipe("Other name", listOf(SharedIngredient("Egg", "4"), SharedIngredient("Malsouka", "٤")), listOf("Fold.", "Fry."), 4, 20))
        val wait = CompletableDeferred<Unit>()
        override val limit = MutableStateFlow<MessageLimitStatus>(MessageLimitStatus.Allowed(5, 5))
        override suspend fun refreshLimit() {}
        override suspend fun ask(prompt: String) = error("Not used")
        override suspend fun fillRecipe(draft: RecipeDraft, language: String): Result<RecipeDraft> {
            wait.await()
            return answer.map(draft::filledWith)
        }
    }

    private val chef = FakeChef()
    private val brik = RecipeDraft("Brik", listOf(IngredientLine(0, "Egg", "1")), listOf(StepLine(0, "Fry.")))

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    /** The kept draft is read on another thread. */
    private fun form(name: String = "sami"): ShareRecipeViewModel = ShareRecipeViewModel(repository, FillRecipeUseCase(chef), flowOf(name)).also { waitFor { it.draft != null } }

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
    fun `the AI completes the recipe, and that can be undone`() {
        val form = form()
        form.fill("en")
        assertFalse(form.isFilling)
        form.edit { it.copy(name = "Brik", servings = "2") }
        val before = form.draft!!
        form.fill("en")
        waitFor { form.isFilling }
        // Typing meanwhile would be lost
        form.edit { it.copy(name = "x") }
        chef.wait.complete(Unit)
        waitFor { !form.isFilling }
        val filled = form.draft!!
        assertEquals(listOf("Brik", "2", "20"), listOf(filled.name, filled.servings, filled.minutes))
        assertEquals(listOf("4", "4"), filled.ingredients.map { it.measure })
        assertTrue(filled.missing.isEmpty())
        // Filled in, but not shared
        assertTrue(server.shared.isEmpty())
        runBlocking { form.undoFill(form.filled.first()) }
        assertEquals(before, form.draft)
        assertEquals(before, form().draft)
    }

    @Test
    fun `the user's photo is sent with the recipe and then deleted from the phone`() {
        val kept = folder.root.resolve("recipe_photos")
        val form = form()
        form.edit { brik }
        form.addPhoto(byteArrayOf(1))
        waitFor { form.draft?.photo != null }
        form.addPhoto(byteArrayOf(2))
        waitFor { form.draft?.photo?.let { java.io.File(it).readBytes().single() } == 2.toByte() }
        // Undoing the AI's text keeps the photo
        form.keepNow()
        waitFor { kept.listFiles()!!.size == 1 }
        runBlocking { form.undoFill(brik) }
        assertEquals(brik.copy(photo = form.draft!!.photo), form.draft)
        assertTrue(form.draft!!.photo != null)
        form.ask()
        form.confirm("en")
        waitFor { !form.isSending }
        assertEquals(listOf<Byte>(2), server.photos.single()!!.toList())
        assertEquals(0, kept.listFiles()!!.size)
    }

    @Test
    fun `a removed photo is not sent`() {
        val form = form()
        form.edit { brik }
        form.addPhoto(byteArrayOf(1))
        waitFor { form.draft?.photo != null }
        form.removePhoto()
        form.ask()
        form.confirm("en")
        waitFor { !form.isSending }
        assertEquals(listOf(null), server.photos)
    }

    @Test
    fun `when the AI can't help, what was typed stays`() {
        chef.answer = Result.failure(AiException(AiProblem.SHARED_LIMIT))
        chef.wait.complete(Unit)
        val form = form()
        form.edit { brik }
        form.fill("en")
        waitFor { !form.isFilling && form.fillError != null }
        assertEquals(brik, form.draft)
        assertEquals(AiProblem.SHARED_LIMIT, form.fillProblem)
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
    fun `opening the form doesn't throw away changes or another recipe`() = runTest {
        val start = StartRecipeDraftUseCase(repository)
        val refused = RecipeDraft.from(SharedRecipe("old", "Brik", "rejected"))
        assertTrue(start(refused))
        repository.keepDraft(repository.draft().copy(name = "Better brik"))
        assertTrue(start(refused))
        assertEquals("Better brik", repository.draft().name)

        val scanned = RecipeDraft.from("Lablabi", listOf(MealFood("Chickpeas", 149.6, Nutrition(), ScanConfidence.HIGH)))
        assertFalse(start(scanned))
        assertEquals("Better brik", repository.draft().name)
        assertTrue(start(scanned, byteArrayOf(7), replace = true))
        val photo = repository.draft().photo!!
        assertEquals(scanned.copy(photo = photo), repository.draft())
        assertEquals(listOf<Byte>(7), java.io.File(photo).readBytes().toList())
        assertEquals(IngredientLine(0, "Chickpeas", "150 g"), scanned.ingredients.single())
        assertEquals(setOf(RecipeDraft.Missing.STEPS), scanned.missing)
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
