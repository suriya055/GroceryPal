package com.grocerypal.data.backup

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.grocerypal.data.local.GroceryPalDatabase
import com.grocerypal.data.local.entity.CategoryEntity
import com.grocerypal.data.local.entity.ListItemEntity
import com.grocerypal.data.local.entity.MealPlanEntryEntity
import com.grocerypal.data.local.entity.PantryItemEntity
import com.grocerypal.data.local.entity.RecipeEntity
import com.grocerypal.data.local.entity.RecipeIngredientEntity
import com.grocerypal.data.local.entity.ShoppingListEntity
import com.grocerypal.data.local.entity.ShoppingTripEntity
import com.grocerypal.data.local.entity.TripItemEntity
import com.grocerypal.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupRoundTripTest {

    private lateinit var db: GroceryPalDatabase
    private lateinit var backupManager: BackupManager
    private lateinit var preferencesRepository: UserPreferencesRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, GroceryPalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        preferencesRepository = com.grocerypal.data.preferences.UserPreferencesRepositoryImpl(context)
        backupManager = BackupManager(db, preferencesRepository)
    }

    @After
    fun tearDown() = runTest {
        preferencesRepository.updateDaysBeforeExpiry(3)
        preferencesRepository.updateDefaultCurrency("USD")
        preferencesRepository.updateRoundCashChangeInr(false)
        db.close()
    }

    @Test
    fun testBackupRoundTrip_Export_Wipe_Import_IdenticalData() = runTest {
        // 1. Seed comprehensive data into all database tables
        val list = ShoppingListEntity(
            id = "list-backup-1",
            name = "Party Groceries",
            colorHex = "#2E7D32",
            isArchived = false,
            taxMode = "TAX_EXCLUSIVE",
            taxRatePercent = "7.50",
            budgetMinorUnits = 10000L,
            currencyCode = "USD",
            createdAt = 1000L,
            updatedAt = 1000L
        )
        db.shoppingListDao().insertList(list)

        val item = ListItemEntity(
            id = "item-backup-1",
            listId = "list-backup-1",
            name = "Avocados",
            quantity = "4",
            quantityUnit = "PIECE",
            pricePerUnitMinorUnits = 150L,
            pricingUnit = "PIECE",
            categoryId = "cat_produce",
            categoryName = "Produce",
            notes = "For guacamole",
            isChecked = true,
            sortOrder = 1,
            createdAt = 1000L
        )
        db.listItemDao().insertItem(item)

        val pantry = PantryItemEntity(
            id = "pantry-backup-1",
            name = "Tortilla Chips",
            quantity = "2",
            quantityUnit = "PACK",
            categoryId = "cat_pantry",
            categoryName = "Pantry",
            expiryDateEpochMs = 1700000000000L,
            lowStockThreshold = "1",
            notes = "Lime flavor",
            createdAt = 1000L,
            updatedAt = 1000L
        )
        db.pantryItemDao().insertPantryItem(pantry)

        val recipe = RecipeEntity(
            id = "recipe-backup-1",
            name = "Guacamole Dip",
            servings = 4,
            instructions = "Mash avocados with lime and salt",
            prepTimeMinutes = 10,
            createdAt = 1000L,
            updatedAt = 1000L
        )
        db.recipeDao().insertRecipe(recipe)

        val ing = RecipeIngredientEntity(
            id = "ing-backup-1",
            recipeId = "recipe-backup-1",
            name = "Avocados",
            quantity = "4",
            quantityUnit = "PIECE",
            categoryId = "cat_produce",
            categoryName = "Produce"
        )
        db.recipeDao().insertIngredients(listOf(ing))

        val mealPlan = MealPlanEntryEntity(
            id = "mp-backup-1",
            dayOfWeek = 6, // Saturday
            mealType = "Snack",
            recipeId = "recipe-backup-1",
            servings = 4
        )
        db.mealPlanDao().insertEntry(mealPlan)

        val trip = ShoppingTripEntity(
            id = "trip-backup-1",
            originalListId = "list-backup-1",
            listName = "Party Groceries",
            storeName = "Costco",
            tripDateEpochMs = 1700000000000L,
            subtotalMinorUnits = 600L,
            discountMinorUnits = 0L,
            taxMinorUnits = 45L,
            grandTotalMinorUnits = 645L,
            currencyCode = "USD",
            itemCount = 1,
            priceMissingCount = 0,
            createdAt = 1000L
        )
        db.shoppingTripDao().insertTrip(trip)

        val tripItem = TripItemEntity(
            id = "titem-backup-1",
            tripId = "trip-backup-1",
            itemId = "item-backup-1",
            name = "Avocados",
            quantity = "4",
            quantityUnit = "PIECE",
            pricePerUnitMinorUnits = 150L,
            pricingUnit = "PIECE",
            lineTotalMinorUnits = 600L,
            categoryId = "cat_produce",
            categoryName = "Produce"
        )
        db.shoppingTripDao().insertTripItems(listOf(tripItem))

        // 2. Export to JSON
        val exportedJson = backupManager.exportToJson()
        assertNotNull(exportedJson)
        assertTrue(exportedJson.contains("Party Groceries"))
        assertTrue(exportedJson.contains("Guacamole Dip"))

        // 3. Validate preview & schema rejection
        val (preview, payload) = backupManager.parseAndValidateBackup(exportedJson)
        assertEquals(4, preview.schemaVersion)
        assertEquals(1, preview.listCount)
        assertEquals(1, preview.itemCount)
        assertEquals(1, preview.pantryItemCount)
        assertEquals(1, preview.recipeCount)
        assertEquals(1, preview.tripCount)

        // Test rejecting unknown schema version
        try {
            val badVersionJson = exportedJson.replace("\"schemaVersion\": 4", "\"schemaVersion\": 99")
            backupManager.parseAndValidateBackup(badVersionJson)
            fail("Must reject unknown schema version")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("Unsupported backup schema version: 99"))
        }

        // Test rejecting corrupted JSON document
        try {
            backupManager.parseAndValidateBackup("{ corrupted json content [")
            fail("Must reject corrupted JSON")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("Not a valid JSON document"))
        }

        // Assert database remains completely untouched after bad parse attempts
        assertEquals(1, db.shoppingListDao().getAllListsSync().size)
        assertEquals(1, db.pantryItemDao().getAllPantryItemsSync().size)
        assertEquals(1, db.recipeDao().getAllRecipesSync().size)
        assertEquals(1, db.shoppingTripDao().getAllTripsSync().size)

        // 4. Wipe Database
        db.shoppingTripDao().deleteAllTripItems()
        db.shoppingTripDao().deleteAllTrips()
        db.mealPlanDao().deleteAll()
        db.recipeDao().deleteAllIngredients()
        db.recipeDao().deleteAllRecipes()
        db.pantryItemDao().deleteAll()
        db.shoppingListDao().deleteListById("list-backup-1")

        // Assert tables are truly empty
        assertTrue(db.shoppingListDao().getAllListsSync().isEmpty())
        assertTrue(db.pantryItemDao().getAllPantryItemsSync().isEmpty())
        assertTrue(db.recipeDao().getAllRecipesSync().isEmpty())
        assertTrue(db.shoppingTripDao().getAllTripsSync().isEmpty())

        // 5. Restore from payload
        val restoreResult = backupManager.restoreBackup(payload)
        assertEquals(RestoreResult.Success, restoreResult)

        // 6. Verify restored entities match original data identically
        val restoredLists = db.shoppingListDao().getAllListsSync()
        assertEquals(1, restoredLists.size)
        assertEquals("Party Groceries", restoredLists[0].name)
        assertEquals("7.50", restoredLists[0].taxRatePercent)

        val restoredItems = db.listItemDao().getItemsForListSync(restoredLists[0].id)
        assertEquals(1, restoredItems.size)
        assertEquals("Avocados", restoredItems[0].name)
        assertEquals(150L, restoredItems[0].pricePerUnitMinorUnits)
        assertEquals(1, restoredItems[0].sortOrder)

        val restoredPantry = db.pantryItemDao().getAllPantryItemsSync()
        assertEquals(1, restoredPantry.size)
        assertEquals("Tortilla Chips", restoredPantry[0].name)

        val restoredRecipes = db.recipeDao().getAllRecipesSync()
        assertEquals(1, restoredRecipes.size)
        assertEquals("Guacamole Dip", restoredRecipes[0].name)

        val restoredTrips = db.shoppingTripDao().getAllTripsSync()
        assertEquals(1, restoredTrips.size)
        assertEquals("Costco", restoredTrips[0].storeName)
        assertEquals(645L, restoredTrips[0].grandTotalMinorUnits)

        // 7. Verify CSV spending report export
        val csv = backupManager.exportToCsv()
        assertTrue(csv.startsWith("Trip Date,Store Name,List Name,Item Name,Category,Quantity,Unit,Unit Price,Pricing Unit,Line Total,Currency"))
        assertTrue(csv.contains("Costco"))
        assertTrue(csv.contains("Avocados"))
    }

    @Test
    fun testExportToCsv_ExactHeaderRow_And_DataRow_WithCommaAndQuote() = runTest {
        val tripEpochMs = 1762770600000L
        val trip = ShoppingTripEntity(
            id = "trip-csv-test",
            originalListId = null,
            listName = "Weekly, \"Healthy\" Organic",
            storeName = "Trader Joe's, \"Uptown\"",
            tripDateEpochMs = tripEpochMs,
            subtotalMinorUnits = 998L,
            discountMinorUnits = 0L,
            taxMinorUnits = 0L,
            grandTotalMinorUnits = 998L,
            currencyCode = "USD",
            itemCount = 1,
            priceMissingCount = 0,
            createdAt = tripEpochMs
        )
        val tripItem = TripItemEntity(
            id = "ti-csv-test",
            tripId = "trip-csv-test",
            itemId = "item-csv-test",
            name = "Apples, \"Honeycrisp\" Organic",
            quantity = "2.5",
            quantityUnit = "KILOGRAM",
            pricePerUnitMinorUnits = 399L,
            pricingUnit = "KILOGRAM",
            lineTotalMinorUnits = 998L,
            categoryId = "c_produce",
            categoryName = "Produce, Fresh"
        )
        db.shoppingTripDao().insertTrip(trip)
        db.shoppingTripDao().insertTripItems(listOf(tripItem))

        val csv = backupManager.exportToCsv()
        val lines = csv.trim().lines()
        assertEquals(2, lines.size)
        // 1. Exact Header Row
        assertEquals("Trip Date,Store Name,List Name,Item Name,Category,Quantity,Unit,Unit Price,Pricing Unit,Line Total,Currency", lines[0])

        // 2. Exact Data Row with escaping
        val expectedDate = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(java.util.Date(tripEpochMs))
        val expectedDataRow = "\"$expectedDate\",\"Trader Joe's, \"\"Uptown\"\"\",\"Weekly, \"\"Healthy\"\" Organic\",\"Apples, \"\"Honeycrisp\"\" Organic\",\"Produce, Fresh\",2.5,KILOGRAM,3.99,KILOGRAM,9.98,USD"
        assertEquals(expectedDataRow, lines[1])
    }

    @Test
    fun testRestoreBackup_ExceptionMidImport_RollsBackDatabaseAndLeavesDataUnchanged() = runTest {
        // 1. Seed initial data into the database
        val initialList = ShoppingListEntity(
            id = "list-safe-1",
            name = "Safe Shopping List",
            colorHex = "#2E7D32",
            isArchived = false,
            taxMode = "TAX_EXCLUSIVE",
            taxRatePercent = "5.00",
            budgetMinorUnits = 5000L,
            currencyCode = "USD",
            createdAt = 5000L,
            updatedAt = 5000L
        )
        db.shoppingListDao().insertList(initialList)

        val initialItem = ListItemEntity(
            id = "item-safe-1",
            listId = "list-safe-1",
            name = "Organic Apples",
            quantity = "2",
            quantityUnit = "KG",
            pricePerUnitMinorUnits = 300L,
            pricingUnit = "KG",
            categoryId = "c1",
            categoryName = "Produce",
            notes = "Do not lose",
            isChecked = false,
            sortOrder = 0,
            createdAt = 5000L
        )
        db.listItemDao().insertItem(initialItem)

        // Verify initial state
        assertEquals(1, db.shoppingListDao().getAllListsSync().size)
        assertEquals(1, db.listItemDao().getItemsForListSync("list-safe-1").size)

        // Seed initial user settings
        preferencesRepository.updateDaysBeforeExpiry(2)
        preferencesRepository.updateDefaultCurrency("EUR")
        preferencesRepository.updateRoundCashChangeInr(true)
        val initialPrefs = preferencesRepository.userPreferencesFlow.first()
        assertEquals(2, initialPrefs.daysBeforeExpiryToNotify)
        assertEquals("EUR", initialPrefs.defaultCurrencyCode)
        assertTrue(initialPrefs.roundCashChangeInr)

        // 2. Construct a corrupted/fault-injecting payload:
        // Its shoppingLists has a new list "Incoming Uncommitted List",
        // but pantryItems throws an exception when iterated over mid-import!
        val faultInjectionPantryList = object : java.util.AbstractList<PantryItemEntity>() {
            override val size: Int = 1
            override fun get(index: Int): PantryItemEntity {
                throw IllegalStateException("Simulated mid-import corruption exception during table restore")
            }
        }

        val incomingList = ShoppingListEntity(
            id = "list-incoming",
            name = "Incoming Uncommitted List",
            colorHex = "#FF0000",
            isArchived = false,
            taxMode = "TAX_INCLUSIVE",
            taxRatePercent = "10.00",
            budgetMinorUnits = null,
            currencyCode = "USD",
            createdAt = 6000L,
            updatedAt = 6000L
        )

        val faultyPayload = BackupPayload(
            schemaVersion = BackupManager.CURRENT_SCHEMA_VERSION,
            exportedAtEpochMs = 6000L,
            shoppingLists = listOf(incomingList),
            listItems = emptyList(),
            pantryItems = faultInjectionPantryList,
            recipes = emptyList(),
            recipeIngredients = emptyList(),
            mealPlanEntries = emptyList(),
            shoppingTrips = emptyList(),
            tripItems = emptyList(),
            userPreferences = UserPreferencesBackup(
                daysBeforeExpiryToNotify = 10,
                defaultCurrencyCode = "GBP",
                roundCashChangeInr = false
            )
        )

        // 3. Attempt restore and verify it throws the exception
        var exceptionThrown = false
        try {
            backupManager.restoreBackup(faultyPayload)
        } catch (e: IllegalStateException) {
            exceptionThrown = true
            assertTrue(e.message!!.contains("Simulated mid-import corruption"))
        }
        assertTrue("Expected IllegalStateException to be thrown mid-import", exceptionThrown)

        // 4. Verify atomic rollback: the original database is completely untouched!
        val listsAfterRollback = db.shoppingListDao().getAllListsSync()
        assertEquals("Existing lists must remain intact after aborted transaction", 1, listsAfterRollback.size)
        assertEquals("list-safe-1", listsAfterRollback[0].id)
        assertEquals("Safe Shopping List", listsAfterRollback[0].name)

        val itemsAfterRollback = db.listItemDao().getItemsForListSync("list-safe-1")
        assertEquals("Existing items must remain intact after aborted transaction", 1, itemsAfterRollback.size)
        assertEquals("item-safe-1", itemsAfterRollback[0].id)
        assertEquals("Organic Apples", itemsAfterRollback[0].name)

        // 5. Verify saved settings: preferences must remain untouched after aborted transaction!
        val prefsAfterRollback = preferencesRepository.userPreferencesFlow.first()
        assertEquals("Saved daysBeforeExpiry must remain unchanged after aborted transaction", 2, prefsAfterRollback.daysBeforeExpiryToNotify)
        assertEquals("Saved defaultCurrency must remain unchanged after aborted transaction", "EUR", prefsAfterRollback.defaultCurrencyCode)
        assertTrue("Saved roundCashChangeInr must remain unchanged after aborted transaction", prefsAfterRollback.roundCashChangeInr)
    }
}
