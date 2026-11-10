package com.grocerypal.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Migration3To4Test {

    private val TEST_DB = "migration-test-3-4"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        GroceryPalDatabase::class.java.canonicalName!!,
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun testMigrate3To4PreservesDataAndCreatesTripTables() {
        // Create database in version 3
        var db = helper.createDatabase(TEST_DB, 3).apply {
            execSQL(
                "INSERT INTO shopping_lists (id, name, colorHex, isArchived, taxMode, taxRatePercent, budgetMinorUnits, currencyCode, createdAt, updatedAt) " +
                "VALUES ('list-3', 'Fresh Market', '#2E7D32', 0, 'TAX_EXCLUSIVE', '6.00', 5000, 'USD', 1000, 1000)"
            )
            execSQL(
                "INSERT INTO recipes (id, name, servings, instructions, prep_time_minutes, created_at, updated_at) " +
                "VALUES ('rec-3', 'Tomato Soup', 2, 'Simmer tomatoes', 20, 2000, 2000)"
            )
            execSQL(
                "INSERT INTO meal_plan_entries (id, day_of_week, meal_type, recipe_id, servings) " +
                "VALUES ('mp-3', 1, 'Lunch', 'rec-3', 2)"
            )
            close()
        }

        // Run migration 3 -> 4
        db = helper.runMigrationsAndValidate(TEST_DB, 4, true, GroceryPalDatabase.MIGRATION_3_4)

        // Verify version 3 data preserved
        val listCursor = db.query("SELECT id, name FROM shopping_lists WHERE id = 'list-3'")
        assertTrue(listCursor.moveToFirst())
        assertEquals("Fresh Market", listCursor.getString(1))
        listCursor.close()

        val recipeCursor = db.query("SELECT id, name FROM recipes WHERE id = 'rec-3'")
        assertTrue(recipeCursor.moveToFirst())
        assertEquals("Tomato Soup", recipeCursor.getString(1))
        recipeCursor.close()

        val mpCursor = db.query("SELECT id, recipe_id FROM meal_plan_entries WHERE id = 'mp-3'")
        assertTrue(mpCursor.moveToFirst())
        assertEquals("rec-3", mpCursor.getString(1))
        mpCursor.close()

        // Verify version 4 tables (shopping_trips and trip_items) exist and accept rows
        db.execSQL(
            "INSERT INTO shopping_trips (id, originalListId, listName, storeName, tripDateEpochMs, subtotalMinorUnits, discountMinorUnits, taxMinorUnits, grandTotalMinorUnits, currencyCode, itemCount, priceMissingCount, createdAt) " +
            "VALUES ('trip-1', 'list-3', 'Fresh Market', 'Whole Foods', 1700000000000, 4500, 500, 265, 4265, 'USD', 2, 0, 1700000000000)"
        )
        val tripCursor = db.query("SELECT id, storeName, grandTotalMinorUnits FROM shopping_trips WHERE id = 'trip-1'")
        assertTrue(tripCursor.moveToFirst())
        assertEquals("trip-1", tripCursor.getString(0))
        assertEquals("Whole Foods", tripCursor.getString(1))
        assertEquals(4265L, tripCursor.getLong(2))
        tripCursor.close()

        db.execSQL(
            "INSERT INTO trip_items (id, tripId, itemId, name, quantity, quantityUnit, pricePerUnitMinorUnits, pricingUnit, lineTotalMinorUnits, categoryId, categoryName) " +
            "VALUES ('titem-1', 'trip-1', 'item-orig', 'Organic Milk', '1', 'LITER', 450, 'LITER', 450, 'cat_dairy', 'Dairy')"
        )
        val itemCursor = db.query("SELECT id, name, lineTotalMinorUnits FROM trip_items WHERE id = 'titem-1'")
        assertTrue(itemCursor.moveToFirst())
        assertEquals("Organic Milk", itemCursor.getString(1))
        assertEquals(450L, itemCursor.getLong(2))
        itemCursor.close()
    }
}
