package com.grocerypal.ui.pantry

import com.grocerypal.core.engine.model.UnitOfMeasure
import com.grocerypal.domain.model.Category
import com.grocerypal.domain.model.PantryItem
import com.grocerypal.domain.model.ShoppingList
import com.grocerypal.ui.MainDispatcherRule
import com.grocerypal.ui.fake.FakeListItemRepository
import com.grocerypal.ui.fake.FakePantryRepository
import com.grocerypal.ui.fake.FakeShoppingListRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class PantryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var pantryRepository: FakePantryRepository
    private lateinit var listItemRepository: FakeListItemRepository
    private lateinit var shoppingListRepository: FakeShoppingListRepository
    private lateinit var viewModel: PantryViewModel

    @Before
    fun setUp() = runTest {
        pantryRepository = FakePantryRepository()
        listItemRepository = FakeListItemRepository()
        shoppingListRepository = FakeShoppingListRepository()

        shoppingListRepository.createList(ShoppingList(id = "list-1", name = "Weekly Groceries"))

        viewModel = PantryViewModel(
            pantryRepository = pantryRepository,
            listItemRepository = listItemRepository,
            shoppingListRepository = shoppingListRepository
        )
    }

    @Test
    fun testSavePantryItemUpdatesListAndMessage() = runTest {
        viewModel.savePantryItem(
            id = "pantry-milk",
            name = "Organic Whole Milk",
            quantity = "2",
            unit = UnitOfMeasure.LITER,
            categoryId = "cat_dairy",
            categoryName = "Dairy & Eggs",
            expiryEpochMs = System.currentTimeMillis() + 86_400_000L,
            lowStockThreshold = "1",
            notes = "Refrigerate"
        )
        advanceUntilIdle()

        val items = pantryRepository.getAllPantryItems().first()
        assertEquals(1, items.size)
        assertEquals("Organic Whole Milk", items[0].name)
        assertEquals(BigDecimal("2"), items[0].quantity)
        assertEquals("Saved Organic Whole Milk", viewModel.userMessage.value)
    }

    @Test
    fun testPantryFilterExpiringSoonAndLowStock() = runTest {
        val now = System.currentTimeMillis()
        val item1 = PantryItem(
            id = "p1",
            name = "Yogurt",
            quantity = BigDecimal("0.5"),
            quantityUnit = UnitOfMeasure.LITER,
            categoryId = "cat_dairy",
            categoryName = "Dairy",
            expiryDateEpochMs = now + 86_400_000L, // 1 day ahead (expiring soon)
            lowStockThreshold = BigDecimal("1.0") // 0.5 <= 1.0 (low stock)
        )
        val item2 = PantryItem(
            id = "p2",
            name = "Cheese",
            quantity = BigDecimal("5.0"),
            quantityUnit = UnitOfMeasure.KILOGRAM,
            categoryId = "cat_dairy",
            categoryName = "Dairy",
            expiryDateEpochMs = now + (20L * 86_400_000L), // 20 days ahead (fresh)
            lowStockThreshold = BigDecimal("1.0") // not low stock
        )
        pantryRepository.savePantryItem(item1)
        pantryRepository.savePantryItem(item2)

        // Launch background collection so SharingStarted.WhileSubscribed starts upstream emissions
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.filteredItems.collect()
        }
        advanceUntilIdle()

        // 1. ALL filter
        viewModel.setFilter(PantryFilter.ALL)
        advanceUntilIdle()
        assertEquals(2, viewModel.filteredItems.value.size)

        // 2. LOW_STOCK filter
        viewModel.setFilter(PantryFilter.LOW_STOCK)
        advanceUntilIdle()
        assertEquals(1, viewModel.filteredItems.value.size)
        assertEquals("Yogurt", viewModel.filteredItems.value[0].name)

        // 3. EXPIRING_SOON filter
        viewModel.setFilter(PantryFilter.EXPIRING_SOON)
        advanceUntilIdle()
        assertEquals(1, viewModel.filteredItems.value.size)
        assertEquals("Yogurt", viewModel.filteredItems.value[0].name)
    }

    @Test
    fun testAddLowStockItemsToShoppingList() = runTest {
        val lowStockItem = PantryItem(
            id = "p-butter",
            name = "Butter",
            quantity = BigDecimal("0.25"),
            quantityUnit = UnitOfMeasure.KILOGRAM,
            categoryId = "cat_dairy",
            categoryName = "Dairy",
            expiryDateEpochMs = null,
            lowStockThreshold = BigDecimal("1.0")
        )
        pantryRepository.savePantryItem(lowStockItem)
        advanceUntilIdle()

        viewModel.addLowStockItemsToShoppingList("list-1")
        advanceUntilIdle()

        assertEquals(1, pantryRepository.addedToShoppingListCount)
        assertEquals("Added 1 low-stock item(s) to shopping list", viewModel.userMessage.value)
    }
}
