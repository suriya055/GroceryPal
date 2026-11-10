package com.grocerypal.ui.listdetail

import androidx.lifecycle.SavedStateHandle
import com.grocerypal.core.engine.model.Money
import com.grocerypal.core.engine.model.UnitOfMeasure
import com.grocerypal.domain.model.ListItem
import com.grocerypal.domain.model.ShoppingList
import com.grocerypal.ui.MainDispatcherRule
import com.grocerypal.ui.fake.FakeListItemRepository
import com.grocerypal.ui.fake.FakeShoppingListRepository
import com.grocerypal.ui.fake.FakeShoppingTripRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class ListDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var shoppingListRepo: FakeShoppingListRepository
    private lateinit var listItemRepo: FakeListItemRepository
    private lateinit var shoppingTripRepo: FakeShoppingTripRepository
    private lateinit var viewModel: ListDetailViewModel

    private val testListId = "list-detail-1"

    @Before
    fun setUp() = runTest {
        shoppingListRepo = FakeShoppingListRepository()
        listItemRepo = FakeListItemRepository()
        shoppingTripRepo = FakeShoppingTripRepository()

        val list = ShoppingList(
            id = testListId,
            name = "Weekly Groceries",
            currencyCode = "USD"
        )
        shoppingListRepo.createList(list)

        viewModel = ListDetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf("listId" to testListId)),
            shoppingListRepository = shoppingListRepo,
            listItemRepository = listItemRepo,
            shoppingTripRepository = shoppingTripRepo
        )
    }

    @Test
    fun testStoreModeToggle() {
        assertFalse(viewModel.isStoreMode.value)
        viewModel.toggleStoreMode()
        assertTrue(viewModel.isStoreMode.value)
        viewModel.toggleStoreMode()
        assertFalse(viewModel.isStoreMode.value)
    }

    @Test
    fun testItemsAndCalculationSummary() = runTest {
        val item1 = ListItem(
            id = "item-1",
            listId = testListId,
            name = "Apples",
            quantity = BigDecimal("2"),
            quantityUnit = UnitOfMeasure.PIECE,
            pricePerUnit = Money.of("1.50"),
            isChecked = false
        )
        val item2 = ListItem(
            id = "item-2",
            listId = testListId,
            name = "Milk",
            quantity = BigDecimal("1"),
            quantityUnit = UnitOfMeasure.PIECE,
            pricePerUnit = Money.of("3.00"),
            isChecked = true
        )

        listItemRepo.saveItem(item1)
        listItemRepo.saveItem(item2)

        val items = listItemRepo.getItemsForList(testListId).first()
        assertEquals(2, items.size)

        // Item 1: 2 * 1.50 = 3.00 (unchecked -> remaining)
        // Item 2: 1 * 3.00 = 3.00 (checked -> actual)
        // Grand Total = 6.00
        val summary = viewModel.calculationSummary.first { it != null }
        assertNotNull(summary)
        assertEquals(Money.of("6.00"), summary?.grandTotal)
        assertEquals(Money.of("3.00"), summary?.actualTotal)
        assertEquals(Money.of("3.00"), summary?.remainingTotal)
    }

    @Test
    fun testDeleteItemAndUndo() = runTest {
        val item = ListItem(
            id = "item-del",
            listId = testListId,
            name = "Cereal",
            quantity = BigDecimal.ONE,
            quantityUnit = UnitOfMeasure.PIECE,
            pricePerUnit = Money.of("4.50")
        )
        listItemRepo.saveItem(item)
        assertEquals(1, listItemRepo.getItemsForList(testListId).first().size)

        viewModel.deleteItem(item)
        assertEquals(0, listItemRepo.getItemsForList(testListId).first().size)

        viewModel.undoDelete()
        val restored = listItemRepo.getItemsForList(testListId).first()
        assertEquals(1, restored.size)
        assertEquals("Cereal", restored[0].name)
    }

    @Test
    fun testReorderItemsPersistsSortOrder() = runTest {
        val item1 = ListItem(
            id = "item-a",
            listId = testListId,
            name = "Apples",
            quantity = BigDecimal.ONE,
            quantityUnit = UnitOfMeasure.PIECE,
            sortOrder = 0
        )
        val item2 = ListItem(
            id = "item-b",
            listId = testListId,
            name = "Bananas",
            quantity = BigDecimal.ONE,
            quantityUnit = UnitOfMeasure.PIECE,
            sortOrder = 1
        )
        val item3 = ListItem(
            id = "item-c",
            listId = testListId,
            name = "Cherries",
            quantity = BigDecimal.ONE,
            quantityUnit = UnitOfMeasure.PIECE,
            sortOrder = 2
        )

        listItemRepo.saveItem(item1)
        listItemRepo.saveItem(item2)
        listItemRepo.saveItem(item3)

        val initial = listItemRepo.getItemsForList(testListId).first()
        assertEquals("Apples", initial[0].name)
        assertEquals("Bananas", initial[1].name)
        assertEquals("Cherries", initial[2].name)

        // Move Apples from index 0 to index 2
        listItemRepo.reorderItems(listOf(initial[1], initial[2], initial[0]))

        val reordered = listItemRepo.getItemsForList(testListId).first()
        assertEquals("Bananas", reordered[0].name)
        assertEquals(0, reordered[0].sortOrder)
        assertEquals("Cherries", reordered[1].name)
        assertEquals(1, reordered[1].sortOrder)
        assertEquals("Apples", reordered[2].name)
        assertEquals(2, reordered[2].sortOrder)
    }

    @Test
    fun testFinishTripCallsRepository() = runTest {
        var finishedTripId: String? = null
        viewModel.finishTrip(
            storeName = "Whole Foods",
            carryOverUnchecked = true
        ) { tripId ->
            finishedTripId = tripId
        }

        assertNotNull(finishedTripId)
        assertTrue(finishedTripId!!.startsWith("trip-"))
        assertEquals(finishedTripId, shoppingTripRepo.lastFinishedTripId)
        assertEquals("Whole Foods", shoppingTripRepo.lastFinishedStoreName)
        assertEquals(true, shoppingTripRepo.lastCarryOverUnchecked)
    }
}
