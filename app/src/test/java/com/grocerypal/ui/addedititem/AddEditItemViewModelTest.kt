package com.grocerypal.ui.addedititem

import androidx.lifecycle.SavedStateHandle
import com.grocerypal.core.engine.model.Money
import com.grocerypal.core.engine.model.UnitOfMeasure
import com.grocerypal.domain.model.ListItem
import com.grocerypal.domain.model.ShoppingList
import com.grocerypal.ui.MainDispatcherRule
import com.grocerypal.ui.fake.FakeListItemRepository
import com.grocerypal.ui.fake.FakeShoppingListRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class AddEditItemViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var shoppingListRepo: FakeShoppingListRepository
    private lateinit var listItemRepo: FakeListItemRepository
    private lateinit var viewModel: AddEditItemViewModel

    private val testListId = "add-edit-list-1"

    @Before
    fun setUp() = runTest {
        shoppingListRepo = FakeShoppingListRepository()
        listItemRepo = FakeListItemRepository()

        val list = ShoppingList(
            id = testListId,
            name = "Groceries",
            currencyCode = "USD"
        )
        shoppingListRepo.createList(list)

        viewModel = AddEditItemViewModel(
            savedStateHandle = SavedStateHandle(mapOf("listId" to testListId)),
            listItemRepository = listItemRepo,
            shoppingListRepository = shoppingListRepo
        )
    }

    @Test
    fun testLiveCalculationPreview() {
        viewModel.name.value = "Organic Bananas"
        viewModel.quantity.value = "2.5"
        viewModel.quantityUnit.value = UnitOfMeasure.KILOGRAM
        viewModel.pricePerUnit.value = "2.00"
        viewModel.pricingUnit.value = UnitOfMeasure.KILOGRAM

        // 2.5 kg @ $2.00/kg = $5.00
        val preview = viewModel.calculateLivePreview()
        assertNotNull(preview)
        assertEquals(Money.of("5.00"), preview?.lineTotal)
    }

    @Test
    fun testDiscountPercentageInPreview() {
        viewModel.name.value = "Olive Oil"
        viewModel.quantity.value = "1"
        viewModel.pricePerUnit.value = "20.00"
        viewModel.discountType.value = DiscountTypeOption.PERCENTAGE
        viewModel.discountPercent.value = "15"

        // $20.00 with 15% discount -> Discount $3.00, Net $17.00
        val preview = viewModel.calculateLivePreview()
        assertNotNull(preview)
        assertEquals(Money.of("3.00"), preview?.discountAmount)
        assertEquals(Money.of("17.00"), preview?.lineTotal)
    }

    @Test
    fun testSaveItem() = runTest {
        viewModel.name.value = "Almond Milk"
        viewModel.quantity.value = "2"
        viewModel.quantityUnit.value = UnitOfMeasure.PIECE
        viewModel.pricePerUnit.value = "3.25"

        var completed = false
        viewModel.saveItem(onComplete = { completed = true })

        assertTrue(completed)
        assertTrue(viewModel.isSaved.value)

        val items = listItemRepo.getItemsForList(testListId).first()
        assertEquals(1, items.size)
        assertEquals("Almond Milk", items[0].name)
        assertEquals(BigDecimal("2"), items[0].quantity)
        assertEquals(Money.of("3.25"), items[0].pricePerUnit)
    }

    @Test
    fun testEditExistingItem_PreservesIsCheckedAndSortOrder() = runTest {
        val existingItem = ListItem(
            id = "item-preserve-1",
            listId = testListId,
            name = "Organic Whole Milk",
            quantity = BigDecimal("1"),
            quantityUnit = UnitOfMeasure.LITER,
            pricePerUnit = Money.of("4.50"),
            pricingUnit = UnitOfMeasure.LITER,
            categoryId = "cat_dairy",
            categoryName = "Dairy",
            notes = "Cold section",
            isChecked = true,
            sortOrder = 7,
            createdAt = 123456L
        )
        listItemRepo.saveItem(existingItem)

        // Instantiate ViewModel targeting this existing item
        val editViewModel = AddEditItemViewModel(
            savedStateHandle = SavedStateHandle(mapOf("listId" to testListId, "itemId" to "item-preserve-1")),
            listItemRepository = listItemRepo,
            shoppingListRepository = shoppingListRepo
        )

        // Modify only name and quantity
        editViewModel.name.value = "Organic Whole Milk (2-Pack)"
        editViewModel.quantity.value = "2"

        var completed = false
        editViewModel.saveItem(onComplete = { completed = true })
        assertTrue(completed)

        val updatedItems = listItemRepo.getItemsForList(testListId).first()
        assertEquals(1, updatedItems.size)
        val saved = updatedItems[0]
        assertEquals("item-preserve-1", saved.id)
        assertEquals("Organic Whole Milk (2-Pack)", saved.name)
        assertEquals(BigDecimal("2"), saved.quantity)
        assertEquals("Dairy", saved.categoryName)
        // Hand-computed expected values: isChecked and sortOrder must be preserved!
        assertTrue("isChecked must remain true after edit", saved.isChecked)
        assertEquals("sortOrder must remain 7 after edit", 7, saved.sortOrder)
        assertEquals("createdAt must remain preserved", 123456L, saved.createdAt)
    }
}
