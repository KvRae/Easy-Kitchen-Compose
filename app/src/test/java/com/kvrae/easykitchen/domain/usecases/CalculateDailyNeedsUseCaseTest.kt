package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.domain.model.ActivityLevel
import com.kvrae.easykitchen.domain.model.BodyGoal
import com.kvrae.easykitchen.domain.model.BodyProfile
import com.kvrae.easykitchen.domain.model.GoalWeightProblem
import com.kvrae.easykitchen.domain.model.NeedsNote
import com.kvrae.easykitchen.domain.model.Sex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculateDailyNeedsUseCaseTest {
    private val calculate = CalculateDailyNeedsUseCase()
    private val man = BodyProfile(Sex.MALE, 1996, 180.0, 80.0, ActivityLevel.MODERATE, BodyGoal.MAINTAIN)
    private fun needs(profile: BodyProfile) = calculate(profile, 2026)!!

    @Test
    fun `resting energy follows Mifflin-St Jeor`() {
        // 10 x 80 + 6.25 x 180 - 5 x 30 + 5
        assertEquals(1780.0, needs(man).restingCalories, 0.01)
        assertEquals(1614.0, needs(man.copy(sex = Sex.FEMALE)).restingCalories, 0.01)
        assertEquals(1780 * 1.55, needs(man).maintenanceCalories, 0.01)
    }

    @Test
    fun `the goal changes the calories`() {
        val keep = needs(man).targets.calories
        assertEquals(keep * 0.85, needs(man.copy(goal = BodyGoal.LOSE)).targets.calories, 0.01)
        assertEquals(keep * 1.10, needs(man.copy(goal = BodyGoal.GAIN)).targets.calories, 0.01)
    }

    @Test
    fun `protein, carbs and fat add up to the calories`() {
        for (goal in BodyGoal.entries) for (sex in Sex.entries) for (weight in listOf(40.0, 80.0, 180.0)) for (activity in ActivityLevel.entries) {
            val t = needs(man.copy(goal = goal, sex = sex, weightKg = weight, activity = activity)).targets
            assertEquals(t.calories, t.protein * 4 + t.carbs * 4 + t.fat * 9, 0.01)
            assertTrue(t.carbs * 4 >= t.calories * 0.39)
        }
    }

    @Test
    fun `an underweight person isn't told to lose weight`() {
        val needs = needs(man.copy(weightKg = 55.0, goal = BodyGoal.LOSE))
        assertEquals(NeedsNote.UNDERWEIGHT, needs.note)
        assertEquals(needs.maintenanceCalories, needs.targets.calories, 0.01)
    }

    @Test
    fun `losing weight never goes below the minimum or the resting energy`() {
        val small = BodyProfile(Sex.FEMALE, 1956, 150.0, 45.0, ActivityLevel.LIGHT, BodyGoal.LOSE)
        val needs = needs(small)
        assertEquals(NeedsNote.MINIMUM, needs.note)
        assertEquals(minOf(1200.0, needs.maintenanceCalories), needs.targets.calories, 0.01)

        for (weight in 45..200 step 5) for (activity in ActivityLevel.entries) for (sex in Sex.entries) {
            val n = needs(man.copy(sex = sex, weightKg = weight.toDouble(), activity = activity, goal = BodyGoal.LOSE))
            assertTrue(n.targets.calories >= n.restingCalories - 0.01)
        }
    }

    @Test
    fun `only adults with a possible height and weight get an answer`() {
        assertNull(calculate(man.copy(birthYear = 2009), 2026))
        assertNotNull(calculate(man.copy(birthYear = 2008), 2026))
        assertNull(calculate(man.copy(heightCm = 1.8), 2026))
        assertNull(calculate(man.copy(weightKg = 0.0), 2026))
    }

    @Test
    fun `building muscle asks for more protein`() {
        val muscle = needs(man.copy(goal = BodyGoal.BUILD_MUSCLE)).targets
        assertEquals(160.0, muscle.protein, 0.01)
        assertTrue(muscle.protein > needs(man.copy(goal = BodyGoal.GAIN)).targets.protein)
    }

    @Test
    fun `a goal weight gives an estimate of the time it takes`() {
        // 15% of 2759 kcal is 414 a day, so 0.376 kg a week
        assertEquals(14, needs(man.copy(goal = BodyGoal.LOSE, goalWeightKg = 75.0)).weeksToGoal)
        assertNull(needs(man.copy(goal = BodyGoal.LOSE)).weeksToGoal)
        assertNull(needs(man.copy(goalWeightKg = 75.0)).weeksToGoal)
    }

    @Test
    fun `a goal weight must be healthy and go the right way`() {
        fun problem(goal: BodyGoal, kg: Double) = needs(man.copy(goal = goal, goalWeightKg = kg)).also { assertNull(it.weeksToGoal) }.goalWeightProblem
        assertEquals(GoalWeightProblem.TOO_LOW, problem(BodyGoal.LOSE, 55.0))
        assertEquals(GoalWeightProblem.NOT_BELOW, problem(BodyGoal.LOSE, 85.0))
        assertEquals(GoalWeightProblem.TOO_HIGH, problem(BodyGoal.GAIN, 95.0))
        assertEquals(GoalWeightProblem.NOT_ABOVE, problem(BodyGoal.GAIN, 70.0))
    }
}
