package com.grocerypal.ui.insights

import com.grocerypal.ui.MainDispatcherRule
import com.grocerypal.ui.fake.FakeShoppingTripRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InsightsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: FakeShoppingTripRepository
    private lateinit var viewModel: InsightsViewModel

    @Before
    fun setUp() {
        repository = FakeShoppingTripRepository()
        viewModel = InsightsViewModel(repository)
    }

    @Test
    fun testInitialState() = runTest {
        assertEquals("", viewModel.selectedItemName.value)
        assertEquals(0, viewModel.totalUnpricedCount.value)
        assertEquals(emptyList<String>(), viewModel.allPurchasedItemNames.value)
    }

    @Test
    fun testSelectItemForHistory() = runTest {
        viewModel.selectItemForHistory("Avocados")
        assertEquals("Avocados", viewModel.selectedItemName.value)
    }
}
