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
class Migration1To2Test {

    private val TEST_DB = "migration-test"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        GroceryPalDatabase::class.java.canonicalName!!,
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun testMigrate1To2() {
        // Create database in version 1
        var db = helper.createDatabase(TEST_DB, 1).apply {
            execSQL(
                "INSERT INTO shopping_lists (id, name, colorHex, isArchived, taxMode, taxRatePercent, budgetMinorUnits, currencyCode, createdAt, updatedAt) " +
                "VALUES ('list-1', 'Groceries', '#2E7D32', 0, 'TAX_EXCLUSIVE', '8.00', 5000, 'USD', 1000, 1000)"
            )
            close()
        }

        // Re-open and execute migration 1 to 2
        db = helper.runMigrationsAndValidate(TEST_DB, 2, true, GroceryPalDatabase.MIGRATION_1_2)

        // Verify version 1 data was preserved without data loss
        val cursor = db.query("SELECT id, name FROM shopping_lists WHERE id = 'list-1'")
        assertTrue(cursor.moveToFirst())
        assertEquals("list-1", cursor.getString(0))
        assertEquals("Groceries", cursor.getString(1))
        cursor.close()

        // Verify newly created pantry_items table functions properly
        db.execSQL(
            "INSERT INTO pantry_items (id, name, quantity, quantityUnit, categoryId, categoryName, expiryDateEpochMs, lowStockThreshold, notes, createdAt, updatedAt) " +
            "VALUES ('pantry-1', 'Oat Milk', '2', 'LITER', 'cat_dairy', 'Dairy', 1700000000, '1', '', 2000, 2000)"
        )
        val pantryCursor = db.query("SELECT id, name, quantity FROM pantry_items WHERE id = 'pantry-1'")
        assertTrue(pantryCursor.moveToFirst())
        assertEquals("pantry-1", pantryCursor.getString(0))
        assertEquals("Oat Milk", pantryCursor.getString(1))
        assertEquals("2", pantryCursor.getString(2))
        pantryCursor.close()
    }
}
