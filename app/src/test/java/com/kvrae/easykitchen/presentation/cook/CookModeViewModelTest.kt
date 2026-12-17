package com.kvrae.easykitchen.presentation.cook

import com.kvrae.easykitchen.data.remote.dto.MealDetail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CookModeViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private var clock = 0L
    private lateinit var vm: CookModeViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        clock = 0L
        vm = CookModeViewModel(now = { clock }, tickMillis = 1_000L)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `load parses steps and their timers`() {
        vm.load(MealDetail(id = "1", instructions = "Boil water.\nCook pasta for 10 minutes."))
        assertEquals(2, vm.steps.value.size)
        assertEquals(600, vm.steps.value[1].timers.single().seconds)
    }

    @Test
    fun `timer counts down and fires once`() = runTest(dispatcher) {
        val fired = mutableListOf<CookTimer>()
        backgroundScope.launch { vm.finished.collect { fired += it } }

        vm.startTimer("Pasta", 3)
        clock = 1_500; vm.tick()
        assertEquals(1_500, vm.timers.value.single().remainingMillis)

        clock = 3_000; vm.tick()
        runCurrent()
        val timer = vm.timers.value.single()
        assertTrue(timer.isFinished)
        assertFalse(timer.isRunning)
        assertEquals(1, fired.size)

        clock = 5_000; vm.tick()
        runCurrent()
        assertEquals(1, fired.size)
    }

    @Test
    fun `pause freezes remaining time and resume continues`() {
        vm.startTimer("Rice", 60)
        val id = vm.timers.value.single().id

        clock = 10_000; vm.pause(id)
        clock = 40_000; vm.tick()
        assertEquals(50_000, vm.timers.value.single().remainingMillis)

        vm.resume(id)
        clock = 45_000; vm.tick()
        assertEquals(45_000, vm.timers.value.single().remainingMillis)
    }

    @Test
    fun `plus one minute revives a finished timer`() {
        vm.startTimer("Eggs", 1)
        val id = vm.timers.value.single().id
        clock = 2_000; vm.tick()
        assertTrue(vm.timers.value.single().isFinished)

        vm.addMinute(id)
        val timer = vm.timers.value.single()
        assertTrue(timer.isRunning)
        assertEquals(60_000, timer.remainingMillis)
    }

    @Test
    fun `ticker runs on its own until timers finish`() = runTest(dispatcher) {
        vm.startTimer("Toast", 2)
        clock = 2_000
        advanceTimeBy(1_500)
        assertTrue(vm.timers.value.single().isFinished)
    }

    @Test
    fun `cancel removes the timer`() {
        vm.startTimer("Tea", 120)
        vm.cancel(vm.timers.value.single().id)
        assertTrue(vm.timers.value.isEmpty())
    }

    @Test
    fun `clock format`() {
        assertEquals("0:05", formatClock(4_200))
        assertEquals("12:00", formatClock(720_000))
        assertEquals("1:30:00", formatClock(5_400_000))
        assertEquals("0:00", formatClock(-10))
    }
}
