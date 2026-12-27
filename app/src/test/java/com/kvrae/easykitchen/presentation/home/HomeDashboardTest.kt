package com.kvrae.easykitchen.presentation.home

import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.data.local.entity.PantryItem
import com.kvrae.easykitchen.data.local.entity.PlannedMeal
import com.kvrae.easykitchen.domain.model.MealSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class HomeDashboardTest {

    private val today = LocalDate.parse("2026-12-17")

    private fun planned(slot: MealSlot, name: String) =
        PlannedMeal(date = "2026-12-17", slot = slot.name, mealId = name, name = name)

    @Test
    fun `use soon lists items expiring within two days, soonest first`() {
        val pantry = listOf(
            PantryItem(key = "milk", name = "Milk", expiresOn = "2026-12-19"),
            PantryItem(key = "rice", name = "Rice", expiresOn = "2027-02-01"),
            PantryItem(key = "eggs", name = "Eggs"),
            PantryItem(key = "yogurt", name = "Yogurt", expiresOn = "2026-12-16"),
            PantryItem(key = "bad", name = "Bad date", expiresOn = "soon"),
        )
        assertEquals(listOf("Yogurt", "Milk"), HomeDashboard.useSoon(pantry, today))
    }

    @Test
    fun `next planned meal follows the time of day`() {
        val plan = listOf(planned(MealSlot.DINNER, "Curry"), planned(MealSlot.BREAKFAST, "Pancakes"))
        assertEquals("Pancakes", HomeDashboard.nextPlanned(plan, hour = 8)!!.name)
        assertEquals("Curry", HomeDashboard.nextPlanned(plan, hour = 13)!!.name)
        assertEquals("Curry", HomeDashboard.nextPlanned(plan, hour = 23)!!.name)
        // Only breakfast planned and it's evening: still show it rather than nothing.
        assertEquals("Pancakes", HomeDashboard.nextPlanned(listOf(planned(MealSlot.BREAKFAST, "Pancakes")), hour = 19)!!.name)
        assertNull(HomeDashboard.nextPlanned(emptyList(), hour = 12))
    }

    @Test
    fun `greets with a short name, never a whole email address`() {
        assertEquals("Sam", HomeGreeting.displayName(" sam "))
        assertEquals("Sam", HomeGreeting.displayName("sam taylor-johnson"))
        assertEquals("Sam", HomeGreeting.displayName("sam.taylor@example.com"))
        assertEquals("S.taylor", HomeGreeting.displayName("s.taylor@example.com"))
        assertEquals("", HomeGreeting.displayName("  "))
    }

    @Test
    fun `greeting changes through the day`() {
        assertEquals(R.string.shell_greeting_morning, HomeGreeting.forHour(7))
        assertEquals(R.string.shell_greeting_afternoon, HomeGreeting.forHour(14))
        assertEquals(R.string.shell_greeting_evening, HomeGreeting.forHour(20))
        assertEquals(R.string.shell_greeting_late, HomeGreeting.forHour(2))
    }
}

class HomeDashboardPicksTest {

    private fun meal(id: String, vararg ingredients: String): com.kvrae.easykitchen.data.remote.dto.MealResponse {
        val i = ingredients.toList() + List(20 - ingredients.size) { null }
        return com.kvrae.easykitchen.data.remote.dto.MealResponse(
            idResponse = id, strArea = null, strCategory = null, strImageSource = null,
            strIngredient1 = i[0], strIngredient2 = i[1], strIngredient3 = i[2], strIngredient4 = i[3],
            strIngredient5 = i[4], strIngredient6 = i[5], strIngredient7 = i[6], strIngredient8 = i[7],
            strIngredient9 = i[8], strIngredient10 = i[9], strIngredient11 = i[10], strIngredient12 = i[11],
            strIngredient13 = i[12], strIngredient14 = i[13], strIngredient15 = i[14], strIngredient16 = i[15],
            strIngredient17 = i[16], strIngredient18 = i[17], strIngredient19 = i[18], strIngredient20 = i[19],
            strInstructions = null, strMeal = "Meal $id", strMealThumb = null,
            strMeasure1 = null, strMeasure2 = null, strMeasure3 = null, strMeasure4 = null, strMeasure5 = null,
            strMeasure6 = null, strMeasure7 = null, strMeasure8 = null, strMeasure9 = null, strMeasure10 = null,
            strMeasure11 = null, strMeasure12 = null, strMeasure13 = null, strMeasure14 = null, strMeasure15 = null,
            strMeasure16 = null, strMeasure17 = null, strMeasure18 = null, strMeasure19 = null, strMeasure20 = null,
            strSource = null, strYoutube = null,
        )
    }

    private fun match(id: String, missing: Int, vararg ingredients: String) =
        com.kvrae.easykitchen.domain.model.MealMatch(meal(id, *ingredients), haveCount = 1, missing = List(missing) { "x$it" })

    @Test
    fun `recipes using expiring items come first, even with more shopping`() {
        val result = com.kvrae.easykitchen.domain.model.PantryMatchResult(
            readyToCook = listOf(match("ready", 0, "Rice")),
            almostThere = listOf(match("almost", 1, "Rice", "Beans")),
            moreIdeas = listOf(match("milky", 4, "Milk", "Flour"), match("far", 5, "Beef")),
        )
        val picks = HomeDashboard.pantryPicks(result, useSoon = listOf("Milk"))
        assertEquals(listOf("milky", "ready", "almost"), picks.map { it.match.meal.idResponse })
        assertEquals(listOf("Milk"), picks.first().usesSoon)
    }

    @Test
    fun `cook again keeps liked recipes, best rated first`() {
        fun log(id: String, day: String, rating: Int? = null) =
            com.kvrae.easykitchen.data.local.entity.CookLog(mealId = id, mealName = id, cookedOn = day, rating = rating)
        val meals = listOf(meal("a"), meal("b"), meal("c"), meal("d"))
        val logs = listOf(
            log("a", "2026-12-01", 4),
            log("b", "2026-12-02", 5),
            log("c", "2026-12-03"), log("c", "2026-12-10"),   // cooked twice, no rating
            log("d", "2026-12-04", 2),                          // didn't like it
            log("gone", "2026-12-05", 5),                       // not in the current list
        )
        assertEquals(listOf("b", "a", "c"), HomeDashboard.cookAgain(logs, meals).map { it.idResponse })
    }
}

class HomeDashboardDistinctRowsTest {
    private fun m(id: String) = com.kvrae.easykitchen.data.remote.dto.MealResponse(
        idResponse = id, strArea = null, strCategory = null, strImageSource = null,
        strIngredient1 = null, strIngredient2 = null, strIngredient3 = null, strIngredient4 = null,
        strIngredient5 = null, strIngredient6 = null, strIngredient7 = null, strIngredient8 = null,
        strIngredient9 = null, strIngredient10 = null, strIngredient11 = null, strIngredient12 = null,
        strIngredient13 = null, strIngredient14 = null, strIngredient15 = null, strIngredient16 = null,
        strIngredient17 = null, strIngredient18 = null, strIngredient19 = null, strIngredient20 = null,
        strInstructions = null, strMeal = id, strMealThumb = null,
        strMeasure1 = null, strMeasure2 = null, strMeasure3 = null, strMeasure4 = null, strMeasure5 = null,
        strMeasure6 = null, strMeasure7 = null, strMeasure8 = null, strMeasure9 = null, strMeasure10 = null,
        strMeasure11 = null, strMeasure12 = null, strMeasure13 = null, strMeasure14 = null, strMeasure15 = null,
        strMeasure16 = null, strMeasure17 = null, strMeasure18 = null, strMeasure19 = null, strMeasure20 = null,
        strSource = null, strYoutube = null,
    )

    @Test
    fun `the community row has the newest shared recipes`() {
        fun shared(id: String) = m(id).copy(credit = com.kvrae.easykitchen.data.remote.dto.RecipeCredit(author = "sami"))
        assertEquals(listOf("6b31", "6a10"), HomeDashboard.community(listOf(shared("6a10"), m("6c00"), shared("6b31"))).map { it.idResponse })
        assertEquals(HomeDashboard.MAX_COMMUNITY, HomeDashboard.community(List(15) { shared("id$it") }).size)
        assertEquals(emptyList<Any>(), HomeDashboard.community(listOf(m("a"))))
    }

    @Test
    fun `each recipe is kept only in the first row it appears in`() {
        val rows = HomeDashboard.distinctRows(
            listOf(listOf(m("a"), m("b")), listOf(m("b"), m("c")), listOf(m("a"), m("c"), m("d"))),
            alreadyShown = setOf("x", "d")
        )
        assertEquals(listOf(listOf("a", "b"), listOf("c"), emptyList()), rows.map { r -> r.map { it.idResponse } })
    }
}
