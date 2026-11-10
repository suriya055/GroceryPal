package com.grocerypal.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.grocerypal.data.local.dao.ListItemDao
import com.grocerypal.data.local.dao.ShoppingListDao
import com.grocerypal.data.local.entity.ListItemEntity
import com.grocerypal.data.local.entity.ShoppingListEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ListItemDaoTest {

    private lateinit var database: GroceryPalDatabase
    private lateinit var shoppingListDao: ShoppingListDao
    private lateinit var listItemDao: ListItemDao

    private val testListId = "list-items-test-1"

    @Before
    fun initDb() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, GroceryPalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        shoppingListDao = database.shoppingListDao()
        listItemDao = database.listItemDao()

        shoppingListDao.insertList(
            ShoppingListEntity(
                id = testListId,
                name = "Test Shopping List",
                colorHex = "#2E7D32"
            )
        )
    }

    @After
    fun closeDb() {
        database.close()
    }

    @Test
    fun testCheckedItemsMoveToBottom() = runBlocking {
        val item1 = ListItemEntity(
            id = "item-checked",
            listId = testListId,
            name = "Apples",
            quantity = "1",
            quantityUnit = "KG",
            pricePerUnitMinorUnits = 300L,
            pricingUnit = "KG",
            categoryId = "cat_produce",
            categoryName = "Produce",
            isChecked = true,
            createdAt = 1000L
        )
        val item2 = ListItemEntity(
            id = "item-unchecked",
            listId = testListId,
            name = "Bananas",
            quantity = "1",
            quantityUnit = "KG",
            pricePerUnitMinorUnits = 150L,
            pricingUnit = "KG",
            categoryId = "cat_produce",
            categoryName = "Produce",
            isChecked = false,
            createdAt = 2000L
        )
        listItemDao.insertItem(item1)
        listItemDao.insertItem(item2)

        val items = listItemDao.getItemsForList(testListId).first()
        assertEquals(2, items.size)
        // Unchecked items MUST come first
        assertEquals("Bananas", items[0].name)
        assertEquals(false, items[0].isChecked)
        assertEquals("Apples", items[1].name)
        assertEquals(true, items[1].isChecked)
    }

    @Test
    fun testGetLatestPriceForItemName() = runBlocking {
        val olderItem = ListItemEntity(
            id = "item-old-milk",
            listId = testListId,
            name = "Whole Milk",
            quantity = "1",
            quantityUnit = "L",
            pricePerUnitMinorUnits = 350L, // $3.50
            pricingUnit = "L",
            categoryId = "cat_dairy",
            categoryName = "Dairy & Eggs",
            createdAt = 1000L
        )
        val newerItem = ListItemEntity(
            id = "item-new-milk",
            listId = testListId,
            name = "whole milk ", // with whitespace and different casing
            quantity = "1",
            quantityUnit = "L",
            pricePerUnitMinorUnits = 385L, // $3.85
            pricingUnit = "L",
            categoryId = "cat_dairy",
            categoryName = "Dairy & Eggs",
            createdAt = 5000L
        )
        listItemDao.insertItem(olderItem)
        listItemDao.insertItem(newerItem)

        val latestPrice = listItemDao.getLatestPriceForItemName("Whole Milk")
        assertNotNull(latestPrice)
        assertEquals(385L, latestPrice)
    }

    @Test
    fun testAutocompleteItemNames() = runBlocking {
        val itemA = ListItemEntity(
            id = "item-a",
            listId = testListId,
            name = "Avocados",
            quantity = "2",
            quantityUnit = "PIECE",
            pricePerUnitMinorUnits = 200L,
            pricingUnit = "PIECE",
            categoryId = "cat_produce",
            categoryName = "Produce"
        )
        val itemB = ListItemEntity(
            id = "item-b",
            listId = testListId,
            name = "Avocados", // duplicate name
            quantity = "4",
            quantityUnit = "PIECE",
            pricePerUnitMinorUnits = 200L,
            pricingUnit = "PIECE",
            categoryId = "cat_produce",
            categoryName = "Produce"
        )
        val itemC = ListItemEntity(
            id = "item-c",
            listId = testListId,
            name = "Bread",
            quantity = "1",
            quantityUnit = "PIECE",
            pricePerUnitMinorUnits = 250L,
            pricingUnit = "PIECE",
            categoryId = "cat_bakery",
            categoryName = "Bakery"
        )
        listItemDao.insertItem(itemA)
        listItemDao.insertItem(itemB)
        listItemDao.insertItem(itemC)

        val names = listItemDao.getDistinctItemNames().first()
        assertEquals(2, names.size)
        assertTrue(names.contains("Avocados"))
        assertTrue(names.contains("Bread"))
    }

    @Test
    fun testHistoricalPriceLookupExcludesEditedItemAndMatchesCaseInsensitiveAndTrimmed() = runBlocking {
        // 1. Insert historical purchase: "Oat Milk" at $4.25/L at timestamp 1000L
        val historicalItem = ListItemEntity(
            id = "item-hist-oat-milk",
            listId = testListId,
            name = "Oat Milk",
            quantity = "1",
            quantityUnit = "L",
            pricePerUnitMinorUnits = 425L,
            pricingUnit = "L",
            categoryId = "cat_dairy",
            categoryName = "Dairy & Eggs",
            createdAt = 1000L
        )
        // 2. Insert item currently being edited: "  oat milk  " at $5.50/L at timestamp 2000L
        val currentlyEditedItem = ListItemEntity(
            id = "item-currently-edited",
            listId = testListId,
            name = "  oat milk  ",
            quantity = "1",
            quantityUnit = "L",
            pricePerUnitMinorUnits = 550L,
            pricingUnit = "L",
            categoryId = "cat_dairy",
            categoryName = "Dairy & Eggs",
            createdAt = 2000L
        )
        listItemDao.insertItem(historicalItem)
        listItemDao.insertItem(currentlyEditedItem)

        // Query with uppercase and untrimmed name: "  OAT MILK  "
        // Exclude currently edited item id ("item-currently-edited")
        val record = listItemDao.getLatestPriceRecordForItemName(
            name = "  OAT MILK  ",
            excludeItemId = "item-currently-edited"
        )

        // Must match historical item ($4.25/L), ignoring currentlyEditedItem ($5.50/L)
        assertNotNull(record)
        assertEquals(425L, record?.pricePerUnitMinorUnits)
        assertEquals("L", record?.pricingUnit)
    }

    @Test
    fun testReorderMoveItem3ToPosition1PersistsSortOrder() = runBlocking {
        val item1 = ListItemEntity(
            id = "item-pos-0",
            listId = testListId,
            name = "Apples",
            quantity = "1",
            quantityUnit = "PIECE",
            pricePerUnitMinorUnits = null,
            pricingUnit = "PIECE",
            categoryId = "cat_general",
            categoryName = "General",
            sortOrder = 0,
            isChecked = false
        )
        val item2 = ListItemEntity(
            id = "item-pos-1",
            listId = testListId,
            name = "Bananas",
            quantity = "1",
            quantityUnit = "PIECE",
            pricePerUnitMinorUnits = null,
            pricingUnit = "PIECE",
            categoryId = "cat_general",
            categoryName = "General",
            sortOrder = 1,
            isChecked = false
        )
        val item3 = ListItemEntity(
            id = "item-pos-2",
            listId = testListId,
            name = "Cherries",
            quantity = "1",
            quantityUnit = "PIECE",
            pricePerUnitMinorUnits = null,
            pricingUnit = "PIECE",
            categoryId = "cat_general",
            categoryName = "General",
            sortOrder = 2,
            isChecked = false
        )
        listItemDao.insertItems(listOf(item1, item2, item3))

        // Initial check: Apples (0), Bananas (1), Cherries (2)
        val initialItems = listItemDao.getItemsForList(testListId).first()
        assertEquals(3, initialItems.size)
        assertEquals("Apples", initialItems[0].name)
        assertEquals(0, initialItems[0].sortOrder)
        assertEquals("Bananas", initialItems[1].name)
        assertEquals(1, initialItems[1].sortOrder)
        assertEquals("Cherries", initialItems[2].name)
        assertEquals(2, initialItems[2].sortOrder)

        // Move Item 3 (Cherries) to position 1 (index 0)
        // New desired order: [Cherries (0), Apples (1), Bananas (2)]
        listItemDao.updateItemSortOrder("item-pos-2", 0)
        listItemDao.updateItemSortOrder("item-pos-0", 1)
        listItemDao.updateItemSortOrder("item-pos-1", 2)

        // Fetch persisted items and verify new sortOrder values
        val reorderedItems = listItemDao.getItemsForList(testListId).first()
        assertEquals(3, reorderedItems.size)

        assertEquals("Cherries", reorderedItems[0].name)
        assertEquals(0, reorderedItems[0].sortOrder)

        assertEquals("Apples", reorderedItems[1].name)
        assertEquals(1, reorderedItems[1].sortOrder)

        assertEquals("Bananas", reorderedItems[2].name)
        assertEquals(2, reorderedItems[2].sortOrder)
    }

    @Test
    fun testFindItemNameByBarcode() = runBlocking {
        val barcodeItem = ListItemEntity(
            id = "item-barcode-1",
            listId = testListId,
            name = "Greek Yogurt Organic",
            quantity = "2",
            quantityUnit = "PIECE",
            pricePerUnitMinorUnits = 350L,
            pricingUnit = "PIECE",
            categoryId = "cat_dairy",
            categoryName = "Dairy & Eggs",
            notes = "Barcode: 012345678905\nOrganic pasture raised",
            createdAt = 1500L
        )
        listItemDao.insertItem(barcodeItem)

        val foundName = listItemDao.findItemNameByBarcode("012345678905")
        assertEquals("Greek Yogurt Organic", foundName)

        val notFound = listItemDao.findItemNameByBarcode("999999999999")
        org.junit.Assert.assertNull(notFound)
    }
}
