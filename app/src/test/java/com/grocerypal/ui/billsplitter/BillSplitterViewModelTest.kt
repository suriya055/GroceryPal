package com.grocerypal.ui.billsplitter

import androidx.lifecycle.SavedStateHandle
import com.grocerypal.core.engine.model.Money
import com.grocerypal.core.engine.model.TaxMode
import com.grocerypal.core.engine.model.TaxSetting
import com.grocerypal.core.engine.model.UnitOfMeasure
import com.grocerypal.domain.model.ListItem
import com.grocerypal.domain.model.ShoppingList
import com.grocerypal.ui.MainDispatcherRule
import com.grocerypal.ui.fake.FakeListItemRepository
import com.grocerypal.ui.fake.FakeShoppingListRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class BillSplitterViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var shoppingListRepo: FakeShoppingListRepository
    private lateinit var listItemRepo: FakeListItemRepository
    private lateinit var viewModel: BillSplitterViewModel

    private val testList = ShoppingList(
        id = "test-split-list",
        name = "Group Grocery Run",
        currencyCode = "USD",
        taxSetting = TaxSetting(TaxMode.TAX_EXCLUSIVE, BigDecimal("6.625"))
    )

    @Before
    fun setUp() = runTest {
        shoppingListRepo = FakeShoppingListRepository()
        listItemRepo = FakeListItemRepository()

        shoppingListRepo.createList(testList)

        // Seed 3 items:
        // Item 1: $8.00 (1 unit @ $8.00)
        // Item 2: $12.00 (1 unit @ $12.00)
        // Item 3: $7.50 (1 unit @ $7.50)
        listItemRepo.saveItem(
            ListItem(
                id = "item-1",
                listId = testList.id,
                name = "Item 1",
                quantity = BigDecimal.ONE,
                quantityUnit = UnitOfMeasure.PIECE,
                pricePerUnit = Money.of("8.00"),
                pricingUnit = UnitOfMeasure.PIECE,
                categoryId = "cat_general",
                categoryName = "General",
                isChecked = true
            )
        )
        listItemRepo.saveItem(
            ListItem(
                id = "item-2",
                listId = testList.id,
                name = "Item 2",
                quantity = BigDecimal.ONE,
                quantityUnit = UnitOfMeasure.PIECE,
                pricePerUnit = Money.of("12.00"),
                pricingUnit = UnitOfMeasure.PIECE,
                categoryId = "cat_general",
                categoryName = "General",
                isChecked = true
            )
        )
        listItemRepo.saveItem(
            ListItem(
                id = "item-3",
                listId = testList.id,
                name = "Item 3",
                quantity = BigDecimal.ONE,
                quantityUnit = UnitOfMeasure.PIECE,
                pricePerUnit = Money.of("7.50"),
                pricingUnit = UnitOfMeasure.PIECE,
                categoryId = "cat_general",
                categoryName = "General",
                isChecked = true
            )
        )

        val savedStateHandle = SavedStateHandle(mapOf("listId" to testList.id))
        viewModel = BillSplitterViewModel(
            savedStateHandle = savedStateHandle,
            shoppingListRepository = shoppingListRepo,
            listItemRepository = listItemRepo
        )
    }

    @Test
    fun testItemizedBillSplit_ProportionalAllocationWithLargestRemainder() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.items.collect()
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.itemizedSplitResult.collect()
        }

        // Configure participants:
        // Currently viewModel defaults to Person 1 and Person 2.
        // Add Person 3:
        viewModel.addParticipant("Person 3")
        val participants = viewModel.participants.value
        assertEquals(3, participants.size)
        val p1 = participants[0]
        val p2 = participants[1]
        val p3 = participants[2]

        // Assign Item 1 ($8.00) -> Person 1
        // Assign Item 2 ($12.00) -> Person 2
        // Assign Item 3 ($7.50) -> Person 3
        viewModel.toggleItemAssignment("item-1", p1.id)
        viewModel.toggleItemAssignment("item-2", p2.id)
        viewModel.toggleItemAssignment("item-3", p3.id)

        // Set List-level discount to $4.00:
        viewModel.setListDiscount("4.00")

        /**
         * Hand-Calculated Arithmetic:
         * Items: $8.00 + $12.00 + $7.50 = $27.50 subtotal
         * List discount = $4.00 -> Discounted subtotal = $23.50
         * Tax (6.625%): 23.50 * 0.06625 = 1.556875 -> rounds HALF_UP to $1.56
         * Grand Total: 23.50 + 1.56 = $25.06 (2506 cents)
         *
         * Shares proportional to item subtotal:
         * Person 1 (8.00 / 27.50): 2506 * (80/275) = 729.01818 cents -> base 729, rem 0.01818
         * Person 2 (12.00 / 27.50): 2506 * (120/275) = 1093.52727 cents -> base 1093, rem 0.52727 (Largest remainder!)
         * Person 3 (7.50 / 27.50): 2506 * (75/275) = 683.45455 cents -> base 683, rem 0.45455
         *
         * Sum of bases: 729 + 1093 + 683 = 2505 cents.
         * Remainder shortfall = 2506 - 2505 = 1 cent surplus to allocate.
         * Largest remainder is Person 2 (0.52727), who receives +1 cent -> 1094 cents ($10.94).
         *
         * Expected Final Shares:
         * Person 1 = $7.29
         * Person 2 = $10.94
         * Person 3 = $6.83
         * Total = $7.29 + $10.94 + $6.83 = $25.06 exactly.
         */
        val result = viewModel.itemizedSplitResult.value
        assertNotNull(result)
        assertEquals(Money.of("25.06", "USD"), result!!.grandTotal)

        val shareMap = result.participantShares.associate { it.participantName to it.totalShare }
        assertEquals(Money.of("7.29", "USD"), shareMap["Person 1"])
        assertEquals(Money.of("10.94", "USD"), shareMap["Person 2"])
        assertEquals(Money.of("6.83", "USD"), shareMap["Person 3"])

        // Sum of shares must equal grand total to the penny
        val totalAllocated = result.participantShares.fold(Money.zero("USD")) { acc, s -> acc + s.totalShare }
        assertEquals(result.grandTotal, totalAllocated)
    }
}
