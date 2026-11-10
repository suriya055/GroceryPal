package com.grocerypal.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.grocerypal.data.local.dao.ListItemDao
import com.grocerypal.data.local.dao.PantryItemDao
import com.grocerypal.data.local.dao.ShoppingListDao
import com.grocerypal.data.local.entity.ListItemEntity
import com.grocerypal.data.local.entity.PantryItemEntity
import com.grocerypal.data.local.entity.ShoppingListEntity
import com.grocerypal.data.repository.PantryRepositoryImpl
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PantryLowStockToListTest {

    private lateinit var database: GroceryPalDatabase
    private lateinit var shoppingListDao: ShoppingListDao
    private lateinit var listItemDao: ListItemDao
    private lateinit var pantryItemDao: PantryItemDao
    private lateinit var pantryRepository: PantryRepositoryImpl

    private val testListId = "list-pantry-low-stock-test"

    @Before
    fun initDb() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, GroceryPalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        shoppingListDao = database.shoppingListDao()
        listItemDao = database.listItemDao()
        pantryItemDao = database.pantryItemDao()
        pantryRepository = PantryRepositoryImpl(pantryItemDao, listItemDao)

        shoppingListDao.insertList(
            ShoppingListEntity(
                id = testListId,
                name = "Weekend Groceries",
                colorHex = "#2E7D32"
            )
        )
    }

    @After
    fun closeDb() {
        database.close()
    }

    @Test
    fun testAddLowStockItemsToShoppingListExactQuantitiesAndNoDuplicates() = runBlocking {
        // Pre-condition: Shopping list already has 1.0 L of "Whole Milk"
        listItemDao.insertItem(
            ListItemEntity(
                id = "existing-milk",
                listId = testListId,
                name = "Whole Milk",
                quantity = "1",
                quantityUnit = "L",
                pricePerUnitMinorUnits = 350L,
                pricingUnit = "L",
                categoryId = "cat_dairy",
                categoryName = "Dairy",
                isChecked = false
            )
        )

        // Pantry item 1: "Whole Milk" (current: 0.5 L, threshold: 2.0 L -> needed restock: 1.5 L)
        // Same name and unit as existing list item -> MUST merge to 1.0 + 1.5 = 2.5 L (NO duplicate item)
        val pantryItem1 = PantryItemEntity(
            id = "p-milk",
            name = "Whole Milk",
            quantity = "0.5",
            quantityUnit = "L",
            categoryId = "cat_dairy",
            categoryName = "Dairy",
            lowStockThreshold = "2.0"
        )

        // Pantry item 2: "Eggs" (current: 2, threshold: 12 -> needed restock: 10 PIECE)
        // Does not exist in list -> MUST create new item with quantity 10 and unit PIECE
        val pantryItem2 = PantryItemEntity(
            id = "p-eggs",
            name = "Eggs",
            quantity = "2",
            quantityUnit = "PIECE",
            categoryId = "cat_dairy",
            categoryName = "Dairy",
            lowStockThreshold = "12"
        )

        // Pantry item 3: "Flour" (current: 5 kg, threshold: 2 kg -> NOT low stock)
        val pantryItem3 = PantryItemEntity(
            id = "p-flour",
            name = "Flour",
            quantity = "5",
            quantityUnit = "KG",
            categoryId = "cat_pantry",
            categoryName = "Pantry",
            lowStockThreshold = "2"
        )

        pantryItemDao.insertPantryItem(pantryItem1)
        pantryItemDao.insertPantryItem(pantryItem2)
        pantryItemDao.insertPantryItem(pantryItem3)

        // Execute action: add low-stock pantry items to list
        val count = pantryRepository.addLowStockItemsToShoppingList(testListId)
        assertEquals(2, count) // Milk and Eggs were processed

        // Verify shopping list contents
        val itemsInList = listItemDao.getItemsForListSync(testListId)

        // Exact item count assertion: MUST be exactly 2 (Milk merged, Eggs added, NO duplicate Milk)
        assertEquals(2, itemsInList.size)

        val milkItem = itemsInList.firstOrNull { it.name.equals("Whole Milk", ignoreCase = true) }
        val eggsItem = itemsInList.firstOrNull { it.name.equals("Eggs", ignoreCase = true) }

        // Assert Whole Milk merged accurately: 1.0 + 1.5 = 2.5 L
        assertEquals("2.5", milkItem?.quantity)
        assertEquals("L", milkItem?.quantityUnit)

        // Assert Eggs inserted accurately: 10 PIECE
        assertEquals("10", eggsItem?.quantity)
        assertEquals("PIECE", eggsItem?.quantityUnit)
    }
}
