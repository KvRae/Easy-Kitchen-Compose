package com.kvrae.easykitchen.presentation.scan

import com.kvrae.easykitchen.data.local.entity.PantryItem
import com.kvrae.easykitchen.data.repository.FoodScanRepository
import com.kvrae.easykitchen.data.repository.PantryRepository
import com.kvrae.easykitchen.domain.model.DetectedFood
import com.kvrae.easykitchen.domain.model.ScanConfidence
import com.kvrae.easykitchen.domain.model.ScanSource
import com.kvrae.easykitchen.domain.usecases.MoveBoughtToPantryUseCase
import com.kvrae.easykitchen.domain.usecases.ObservePantryUseCase
import com.kvrae.easykitchen.domain.usecases.PrepareScanCandidatesUseCase
import com.kvrae.easykitchen.domain.usecases.ScanFoodUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FoodScanViewModelTest {

    private val scanRepo = mockk<FoodScanRepository>()
    private val pantryRepo = mockk<PantryRepository>(relaxed = true) {
        every { observePantry() } returns flowOf(listOf(PantryItem(key = "milk", name = "Milk")))
    }

    private fun vm() = FoodScanViewModel(
        ScanFoodUseCase(scanRepo),
        PrepareScanCandidatesUseCase(),
        ObservePantryUseCase(pantryRepo),
        MoveBoughtToPantryUseCase(pantryRepo),
    )

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `scan, untick, and add the rest to the pantry`() {
        coEvery { scanRepo.scan(any(), ScanSource.FRIDGE) } returns Result.success(
            listOf(
                DetectedFood("Eggs", ScanConfidence.HIGH),
                DetectedFood("Butter", ScanConfidence.HIGH),
                DetectedFood("Milk", ScanConfidence.HIGH),
            )
        )
        val vm = vm()

        vm.analyze(byteArrayOf(1), ScanSource.FRIDGE, listOf("Eggs", "Butter", "Milk"))
        val review = vm.state.value as ScanState.Review
        assertEquals(2, review.selectedCount) // Milk is already in the pantry

        vm.toggle("Butter")
        vm.addSelected()

        coVerify(exactly = 1) { pantryRepo.moveBoughtToPantry(match { it.single().name == "Eggs" }) }
        assertEquals(ScanState.Added(1), vm.state.value)
    }

    @Test
    fun `nothing found is an error, and retry resends the same photo`() {
        coEvery { scanRepo.scan(any(), any()) } returns Result.success(emptyList())
        val vm = vm()

        vm.analyze(byteArrayOf(7), ScanSource.FRIDGE, emptyList())
        assertTrue(vm.state.value is ScanState.Error)

        vm.retry()
        coVerify(exactly = 2) { scanRepo.scan(match { it.contentEquals(byteArrayOf(7)) }, ScanSource.FRIDGE) }
    }

    @Test
    fun `failure message is shown`() {
        coEvery { scanRepo.scan(any(), any()) } returns Result.failure(Exception("Too many scans right now."))
        val vm = vm()
        vm.analyze(byteArrayOf(1), ScanSource.FRIDGE, emptyList())
        assertEquals(
            ScanState.Error(com.kvrae.easykitchen.utils.UiText.Raw("Too many scans right now.")),
            vm.state.value
        )
    }

    @Test
    fun `receipt scans use the receipt source`() {
        coEvery { scanRepo.scan(any(), ScanSource.RECEIPT) } returns Result.success(
            listOf(DetectedFood("Chicken Breast", ScanConfidence.HIGH))
        )
        val vm = vm()
        vm.analyze(byteArrayOf(2), ScanSource.RECEIPT, emptyList())
        assertEquals(1, (vm.state.value as ScanState.Review).selectedCount)
        coVerify { scanRepo.scan(any(), ScanSource.RECEIPT) }
    }
}
