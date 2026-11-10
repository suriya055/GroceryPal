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
class Migration2To3Test {

    private val TEST_DB = "migration-test-2-3"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        GroceryPalDatabase::class.java.canonicalName!!,
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun testMigrate2To3PreservesDataAndCreatesRecipeTables() {
        // Create database in version 2
        var db = helper.createDatabase(TEST_DB, 2).apply {
            execSQL(
                "INSERT INTO shopping_lists (id, name, colorHex, isArchived, taxMode, taxRatePercent, budgetMinorUnits, currencyCode, createdAt, updatedAt) " +
                "VALUES ('list-2', 'Weekly Market', '#2E7D32', 0, 'TAX_EXCLUSIVE', '5.00', 4000, 'USD', 1000, 1000)"
            )
            execSQL(
                "INSERT INTO pantry_items (id, name, quantity, quantityUnit, categoryId, categoryName, expiryDateEpochMs, lowStockThreshold, notes, createdAt, updatedAt) " +
                "VALUES ('pantry-2', 'Cheddar', '1', 'PACK', 'cat_dairy', 'Dairy', 1700000000, '1', '', 2000, 2000)"
            )
            close()
        }

        // Run migration 2 -> 3
        db = helper.runMigrationsAndValidate(TEST_DB, 3, true, GroceryPalDatabase.MIGRATION_2_3)

        // Verify version 2 data preserved
        val listCursor = db.query("SELECT id, name FROM shopping_lists WHERE id = 'list-2'")
        assertTrue(listCursor.moveToFirst())
        assertEquals("Weekly Market", listCursor.getString(1))
        listCursor.close()

        val pantryCursor = db.query("SELECT id, name FROM pantry_items WHERE id = 'pantry-2'")
        assertTrue(pantryCursor.moveToFirst())
        assertEquals("Cheddar", pantryCursor.getString(1))
        pantryCursor.close()

        // Verify version 3 tables (recipes, recipe_ingredients, meal_plan_entries) exist and accept rows
        db.execSQL(
            "INSERT INTO recipes (id, name, servings, instructions, prep_time_minutes, created_at, updated_at) " +
            "VALUES ('rec-1', 'Pasta Carbonara', 4, 'Cook pasta', 25, 3000, 3000)"
        )
        val recipeCursor = db.query("SELECT id, name, servings FROM recipes WHERE id = 'rec-1'")
        assertTrue(recipeCursor.moveToFirst())
        assertEquals("rec-1", recipeCursor.getString(0))
        assertEquals("Pasta Carbonara", recipeCursor.getString(1))
        assertEquals(4, recipeCursor.getInt(2))
        recipeCursor.close()

        db.execSQL(
            "INSERT INTO recipe_ingredients (id, recipe_id, name, quantity, quantity_unit, category_id, category_name) " +
            "VALUES ('ing-1', 'rec-1', 'Spaghetti', '400', 'GRAM', 'cat_pantry', 'Pantry')"
        )
        val ingCursor = db.query("SELECT id, name, quantity FROM recipe_ingredients WHERE id = 'ing-1'")
        assertTrue(ingCursor.moveToFirst())
        assertEquals("Spaghetti", ingCursor.getString(1))
        assertEquals("400", ingCursor.getString(2))
        ingCursor.close()

        db.execSQL(
            "INSERT INTO meal_plan_entries (id, day_of_week, meal_type, recipe_id, servings) " +
            "VALUES ('mp-1', 1, 'DINNER', 'rec-1', 4)"
        )
        val mpCursor = db.query("SELECT id, day_of_week, meal_type FROM meal_plan_entries WHERE id = 'mp-1'")
        assertTrue(mpCursor.moveToFirst())
        assertEquals(1, mpCursor.getInt(1))
        assertEquals("DINNER", mpCursor.getString(2))
        mpCursor.close()
    }
}
