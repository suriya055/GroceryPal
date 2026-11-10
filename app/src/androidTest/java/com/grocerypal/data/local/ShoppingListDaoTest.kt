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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShoppingListDaoTest {

    private lateinit var database: GroceryPalDatabase
    private lateinit var shoppingListDao: ShoppingListDao
    private lateinit var listItemDao: ListItemDao

    @Before
    fun initDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, GroceryPalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        shoppingListDao = database.shoppingListDao()
        listItemDao = database.listItemDao()
    }

    @After
    fun closeDb() {
        database.close()
    }

    @Test
    fun testInsertAndQueryActiveListSummaries() = runBlocking {
        val list = ShoppingListEntity(
            id = "list-dao-1",
            name = "Weekly Groceries",
            colorHex = "#2E7D32",
            isArchived = false,
            taxMode = "TAX_EXCLUSIVE",
            taxRatePercent = "8.00",
            budgetMinorUnits = 10000L,
            currencyCode = "USD"
        )
        shoppingListDao.insertList(list)

        val item1 = ListItemEntity(
            id = "item-1",
            listId = "list-dao-1",
            name = "Apples",
            quantity = "2",
            quantityUnit = "PIECE",
            pricePerUnitMinorUnits = 200L,
            pricingUnit = "PIECE",
            categoryId = "cat_produce",
            categoryName = "Produce",
            isChecked = false
        )
        val item2 = ListItemEntity(
            id = "item-2",
            listId = "list-dao-1",
            name = "Milk",
            quantity = "1",
            quantityUnit = "PIECE",
            pricePerUnitMinorUnits = 350L,
            pricingUnit = "PIECE",
            categoryId = "cat_dairy",
            categoryName = "Dairy & Eggs",
            isChecked = true
        )
        listItemDao.insertItem(item1)
        listItemDao.insertItem(item2)

        val summaries = shoppingListDao.getActiveListSummaries().first()
        assertEquals(1, summaries.size)
        assertEquals("Weekly Groceries", summaries[0].name)
        assertEquals(2, summaries[0].totalItems)
        assertEquals(1, summaries[0].checkedItems)
    }

    @Test
    fun testArchiveAndCascadeDelete() = runBlocking {
        val list = ShoppingListEntity(
            id = "list-dao-2",
            name = "Party List",
            colorHex = "#2E7D32",
            isArchived = false
        )
        shoppingListDao.insertList(list)

        val item = ListItemEntity(
            id = "item-party-1",
            listId = "list-dao-2",
            name = "Balloons",
            quantity = "10",
            quantityUnit = "PIECE",
            pricePerUnitMinorUnits = 100L,
            pricingUnit = "PIECE",
            categoryId = "cat_general",
            categoryName = "General"
        )
        listItemDao.insertItem(item)

        // Archive
        shoppingListDao.updateList(list.copy(isArchived = true))
        val active = shoppingListDao.getActiveListSummaries().first()
        val archived = shoppingListDao.getArchivedListSummaries().first()
        assertEquals(0, active.size)
        assertEquals(1, archived.size)

        // Delete list and verify CASCADE deletes its items
        shoppingListDao.deleteListById("list-dao-2")
        val deletedList = shoppingListDao.getListByIdSync("list-dao-2")
        val deletedItem = listItemDao.getItemById("item-party-1")
        assertNull(deletedList)
        assertNull(deletedItem)
    }

    @Test
    fun testQueryListSummaryByIdPopulatesCounts() = runBlocking {
        val list = ShoppingListEntity(
            id = "list-summary-single",
            name = "Single List Summary",
            colorHex = "#2E7D32",
            isArchived = false,
            taxMode = "TAX_EXCLUSIVE",
            taxRatePercent = "5.00",
            budgetMinorUnits = 5000L,
            currencyCode = "USD"
        )
        shoppingListDao.insertList(list)

        val item1 = ListItemEntity(
            id = "item-sum-1",
            listId = "list-summary-single",
            name = "Bread",
            quantity = "1",
            quantityUnit = "PIECE",
            pricePerUnitMinorUnits = 250L,
            pricingUnit = "PIECE",
            categoryId = "cat_bakery",
            categoryName = "Bakery",
            isChecked = true
        )
        val item2 = ListItemEntity(
            id = "item-sum-2",
            listId = "list-summary-single",
            name = "Butter",
            quantity = "1",
            quantityUnit = "PIECE",
            pricePerUnitMinorUnits = 400L,
            pricingUnit = "PIECE",
            categoryId = "cat_dairy",
            categoryName = "Dairy",
            isChecked = false
        )
        listItemDao.insertItem(item1)
        listItemDao.insertItem(item2)

        val summary = shoppingListDao.getListSummaryById("list-summary-single").first()
        assertNotNull(summary)
        assertEquals("Single List Summary", summary!!.name)
        // Hand-computed expected counts: 2 total items, 1 checked item
        assertEquals(2, summary.totalItems)
        assertEquals(1, summary.checkedItems)

        val summarySync = shoppingListDao.getListSummaryByIdSync("list-summary-single")
        assertNotNull(summarySync)
        assertEquals(2, summarySync!!.totalItems)
        assertEquals(1, summarySync.checkedItems)
    }
}
