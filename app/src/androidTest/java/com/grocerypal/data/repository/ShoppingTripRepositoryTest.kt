package com.grocerypal.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.grocerypal.data.local.GroceryPalDatabase
import com.grocerypal.data.local.dao.ListItemDao
import com.grocerypal.data.local.dao.ShoppingListDao
import com.grocerypal.data.local.dao.ShoppingTripDao
import com.grocerypal.data.local.entity.ListItemEntity
import com.grocerypal.data.local.entity.ShoppingListEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShoppingTripRepositoryTest {

    private lateinit var database: GroceryPalDatabase
    private lateinit var shoppingListDao: ShoppingListDao
    private lateinit var listItemDao: ListItemDao
    private lateinit var tripDao: ShoppingTripDao
    private lateinit var tripRepository: ShoppingTripRepositoryImpl

    private val testListId = "list-finish-trip-test"

    @Before
    fun setUp() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, GroceryPalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        shoppingListDao = database.shoppingListDao()
        listItemDao = database.listItemDao()
        tripDao = database.shoppingTripDao()
        tripRepository = ShoppingTripRepositoryImpl(tripDao, shoppingListDao, listItemDao)

        // Seed initial shopping list: 5.00% exclusive tax, USD
        shoppingListDao.insertList(
            ShoppingListEntity(
                id = testListId,
                name = "Weekly Groceries",
                colorHex = "#4CAF50",
                taxMode = "TAX_EXCLUSIVE",
                taxRatePercent = "5.00",
                currencyCode = "USD"
            )
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    /**
     * Hand-Calculated Arithmetic:
     * List: "Weekly Groceries" with 5.00% tax.
     *
     * Item 1 (Checked, Priced):
     *   Organic Milk, 2 L @ $3.50/L
     *   Line Subtotal = 2 * 3.50 = $7.00 (700 cents)
     *   Line Tax = 7.00 * 0.05 = $0.35 (35 cents)
     *   Line Total = $7.35 (735 cents)
     *
     * Item 2 (Checked, Unpriced):
     *   Avocados, 3 PIECE, price = null
     *   Line Total = null (Unpriced)
     *
     * Item 3 (Unchecked, Priced):
     *   Whole Wheat Bread, 1 PIECE @ $4.25
     *   (Remains unbought, must be carried over to new list)
     *
     * Trip Expected Totals:
     *   Checked Items = 2 (Milk, Avocados)
     *   Unpriced Items = 1 (Avocados)
     *   Subtotal = 700 minor units ($7.00)
     *   Discount = 0 minor units ($0.00)
     *   Tax = 35 minor units ($0.35)
     *   Grand Total = 735 minor units ($7.35)
     *
     * Carry-Over:
     *   Original list marked archived = true.
     *   New carry-over list created with 1 item: "Whole Wheat Bread", quantity 1, unit PIECE.
     */
    @Test
    fun testFinishTrip_HandCalculatedTotals_UnpricedCount_And_CarryOver() = runTest {
        // 1. Seed the 3 items
        listItemDao.insertItems(
            listOf(
                ListItemEntity(
                    id = "item-milk",
                    listId = testListId,
                    name = "Organic Milk",
                    quantity = "2",
                    quantityUnit = "LITER",
                    pricePerUnitMinorUnits = 350L, // $3.50
                    pricingUnit = "LITER",
                    categoryId = "c_dairy",
                    categoryName = "Dairy",
                    isChecked = true,
                    sortOrder = 0
                ),
                ListItemEntity(
                    id = "item-avocado",
                    listId = testListId,
                    name = "Avocados",
                    quantity = "3",
                    quantityUnit = "PIECE",
                    pricePerUnitMinorUnits = null, // UNPRICED
                    pricingUnit = "PIECE",
                    categoryId = "c_produce",
                    categoryName = "Produce",
                    isChecked = true,
                    sortOrder = 1
                ),
                ListItemEntity(
                    id = "item-bread",
                    listId = testListId,
                    name = "Whole Wheat Bread",
                    quantity = "1",
                    quantityUnit = "PIECE",
                    pricePerUnitMinorUnits = 425L, // $4.25
                    pricingUnit = "PIECE",
                    categoryId = "c_bakery",
                    categoryName = "Bakery",
                    isChecked = false, // UNCHECKED
                    sortOrder = 2
                )
            )
        )

        // 2. Execute finishTrip with carry-over enabled
        val tripId = tripRepository.finishTrip(
            listId = testListId,
            storeName = "Trader Joe's",
            carryOverUnchecked = true,
            newListName = "Weekly Groceries (Remaining)"
        )
        assertTrue("Trip ID must not be empty", tripId.isNotBlank())

        // 3. Verify Trip Entity and Hand-Computed Totals
        val trip = tripRepository.getTripById(tripId)
        assertNotNull("Recorded trip must exist", trip)
        assertEquals("Weekly Groceries", trip!!.listName)
        assertEquals("Trader Joe's", trip.storeName)
        assertEquals("USD", trip.grandTotal.currencyCode)
        assertEquals(2, trip.itemCount) // 2 checked items
        assertEquals(1, trip.priceMissingCount) // 1 unpriced item
        assertEquals(700L, trip.subtotal.toMinorUnits()) // $7.00 subtotal
        assertEquals(0L, trip.discount.toMinorUnits())
        assertEquals(35L, trip.tax.toMinorUnits()) // $0.35 tax
        assertEquals(735L, trip.grandTotal.toMinorUnits()) // $7.35 grand total

        // 4. Verify Trip Items
        assertEquals(2, trip.items.size)
        val milkTripItem = trip.items.first { it.name == "Organic Milk" }
        assertEquals(735L, milkTripItem.lineTotal?.toMinorUnits()) // $7.35 line total (subtotal 700 + tax 35)

        val avocadoTripItem = trip.items.first { it.name == "Avocados" }
        assertEquals(null, avocadoTripItem.lineTotal)

        // 5. Verify Carry-Over List and Archive status of original list
        val originalList = shoppingListDao.getListByIdSync(testListId)
        assertNotNull(originalList)
        assertTrue("Original list must be archived after finishing trip", originalList!!.isArchived)

        val activeLists = shoppingListDao.getActiveListSummaries().first()
        assertEquals("Should have 1 active carry-over list", 1, activeLists.size)
        val carryOverList = activeLists[0]
        assertEquals("Weekly Groceries (Remaining)", carryOverList.name)

        // Unchecked bread carried over to new list
        val carryOverItems = listItemDao.getItemsForListSync(carryOverList.id)
        assertEquals(1, carryOverItems.size)
        val carriedBread = carryOverItems[0]
        assertEquals("Whole Wheat Bread", carriedBread.name)
        assertEquals("1", carriedBread.quantity)
        assertEquals("PIECE", carriedBread.quantityUnit)
        assertEquals(425L, carriedBread.pricePerUnitMinorUnits)
        assertEquals(false, carriedBread.isChecked)
    }

    /**
     * Hand-Calculated Insights Arithmetic:
     *
     * Months:
     *   Month 1: October 2026 (timestamp 1792065600000L -> 2026-10-15 UTC)
     *   Month 2: November 2026 (timestamp 1793880000000L -> 2026-11-05 UTC)
     *
     * Trip 1 (October 2026):
     *   Produce: "Apples", line total $15.50 (1550 cents)
     *   Dairy: "Milk", line total $6.25 (625 cents)
     *   Trip 1 Grand Total = 1550 + 625 = 2175 cents ($21.75)
     *
     * Trip 2 (November 2026):
     *   Produce: "Bananas", line total $4.50 (450 cents)
     *   Produce (Unpriced): "Organic Kale", line total NULL (pricePerUnitMinorUnits = null)
     *   Dairy: "Cheddar Cheese", line total $8.75 (875 cents)
     *   Trip 2 Grand Total = 450 + 875 = 1325 cents ($13.25)
     *
     * Expected Monthly Totals:
     *   2026-11: 1325 cents ($13.25)
     *   2026-10: 2175 cents ($21.75)
     *
     * Expected Category Totals:
     *   Produce (c_produce):
     *     Priced sum: 1550 + 450 = 2000 cents ($20.00)
     *     Unpriced item count: 1 (Organic Kale)
     *   Dairy (c_dairy):
     *     Priced sum: 625 + 875 = 1500 cents ($15.00)
     *     Unpriced item count: 0
     *
     * Total Unpriced Count across all trips: 1
     */
    @Test
    fun testInsights_MonthlyTotalAndCategorySpending_HandComputed() = runTest {
        val octDateEpochMs = 1792065600000L // 2026-10-15 12:00:00 UTC
        val novDateEpochMs = 1793880000000L // 2026-11-05 12:00:00 UTC

        // 1. Insert Trip 1 (October 2026)
        val trip1 = com.grocerypal.data.local.entity.ShoppingTripEntity(
            id = "trip-oct",
            originalListId = "list-1",
            listName = "Oct Market",
            storeName = "Trader Joe's",
            tripDateEpochMs = octDateEpochMs,
            subtotalMinorUnits = 2175L,
            discountMinorUnits = 0L,
            taxMinorUnits = 0L,
            grandTotalMinorUnits = 2175L,
            currencyCode = "USD",
            itemCount = 2,
            priceMissingCount = 0,
            createdAt = octDateEpochMs
        )
        val trip1Items = listOf(
            com.grocerypal.data.local.entity.TripItemEntity(
                id = "t1-item1",
                tripId = "trip-oct",
                itemId = "i1",
                name = "Apples",
                quantity = "1",
                quantityUnit = "KILOGRAM",
                pricePerUnitMinorUnits = 1550L,
                pricingUnit = "KILOGRAM",
                lineTotalMinorUnits = 1550L,
                categoryId = "c_produce",
                categoryName = "Produce"
            ),
            com.grocerypal.data.local.entity.TripItemEntity(
                id = "t1-item2",
                tripId = "trip-oct",
                itemId = "i2",
                name = "Milk",
                quantity = "1",
                quantityUnit = "LITER",
                pricePerUnitMinorUnits = 625L,
                pricingUnit = "LITER",
                lineTotalMinorUnits = 625L,
                categoryId = "c_dairy",
                categoryName = "Dairy"
            )
        )
        tripDao.recordTripWithItems(trip1, trip1Items)

        // 2. Insert Trip 2 (November 2026) with 1 unpriced item
        val trip2 = com.grocerypal.data.local.entity.ShoppingTripEntity(
            id = "trip-nov",
            originalListId = "list-2",
            listName = "Nov Market",
            storeName = "Whole Foods",
            tripDateEpochMs = novDateEpochMs,
            subtotalMinorUnits = 1325L,
            discountMinorUnits = 0L,
            taxMinorUnits = 0L,
            grandTotalMinorUnits = 1325L,
            currencyCode = "USD",
            itemCount = 3,
            priceMissingCount = 1,
            createdAt = novDateEpochMs
        )
        val trip2Items = listOf(
            com.grocerypal.data.local.entity.TripItemEntity(
                id = "t2-item1",
                tripId = "trip-nov",
                itemId = "i3",
                name = "Bananas",
                quantity = "1",
                quantityUnit = "BUNCH",
                pricePerUnitMinorUnits = 450L,
                pricingUnit = "BUNCH",
                lineTotalMinorUnits = 450L,
                categoryId = "c_produce",
                categoryName = "Produce"
            ),
            com.grocerypal.data.local.entity.TripItemEntity(
                id = "t2-item2",
                tripId = "trip-nov",
                itemId = "i4",
                name = "Organic Kale",
                quantity = "1",
                quantityUnit = "BUNCH",
                pricePerUnitMinorUnits = null, // UNPRICED
                pricingUnit = "BUNCH",
                lineTotalMinorUnits = null,    // UNPRICED
                categoryId = "c_produce",
                categoryName = "Produce"
            ),
            com.grocerypal.data.local.entity.TripItemEntity(
                id = "t2-item3",
                tripId = "trip-nov",
                itemId = "i5",
                name = "Cheddar Cheese",
                quantity = "1",
                quantityUnit = "PACK",
                pricePerUnitMinorUnits = 875L,
                pricingUnit = "PACK",
                lineTotalMinorUnits = 875L,
                categoryId = "c_dairy",
                categoryName = "Dairy"
            )
        )
        tripDao.recordTripWithItems(trip2, trip2Items)

        // 3. Verify Monthly Spending Flow
        val monthlySpending = tripRepository.getMonthlySpending().first()
        assertEquals(2, monthlySpending.size)
        // Ordered desc by month: 2026-11 first, 2026-10 second
        assertEquals("2026-11", monthlySpending[0].month)
        assertEquals(1325L, monthlySpending[0].total.toMinorUnits()) // $13.25

        assertEquals("2026-10", monthlySpending[1].month)
        assertEquals(2175L, monthlySpending[1].total.toMinorUnits()) // $21.75

        // 4. Verify Category Spending Flow
        val categorySpending = tripRepository.getCategorySpending().first()
        assertEquals(2, categorySpending.size)

        // Produce: 1550 + 450 = 2000 cents ($20.00), 1 unpriced item
        val produce = categorySpending.first { it.categoryId == "c_produce" }
        assertEquals("Produce", produce.categoryName)
        assertEquals(2000L, produce.total.toMinorUnits())
        assertEquals(1, produce.unpricedItemCount)

        // Dairy: 625 + 875 = 1500 cents ($15.00), 0 unpriced items
        val dairy = categorySpending.first { it.categoryId == "c_dairy" }
        assertEquals("Dairy", dairy.categoryName)
        assertEquals(1500L, dairy.total.toMinorUnits())
        assertEquals(0, dairy.unpricedItemCount)

        // 5. Verify Total Unpriced Items Count Flow
        val totalUnpriced = tripRepository.getTotalUnpricedItemsCount().first()
        assertEquals(1, totalUnpriced)
    }
}
