package com.grocerypal.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, sdk = [34])
class BackupManagerTest {

    @Test
    fun testCsvHeaderAndRowFormatting_EscapingCommasAndQuotes() {
        val expectedHeader = "Trip Date,Store Name,List Name,Item Name,Category,Quantity,Unit,Unit Price,Pricing Unit,Line Total,Currency"
        assertEquals(expectedHeader, BackupManager.CSV_HEADER)

        // Item with both comma and double quotes in name
        val formattedRow = BackupManager.formatCsvRow(
            dateStr = "2026-11-10 10:30",
            storeName = "Trader Joe's, \"Uptown\"",
            listName = "Weekly, \"Healthy\"",
            itemName = "Apples, \"Honeycrisp\" Organic",
            categoryName = "Produce, Fresh",
            quantity = "2.5",
            quantityUnit = "KILOGRAM",
            unitPrice = "3.99",
            pricingUnit = "KILOGRAM",
            lineTotal = "9.98",
            currency = "USD"
        )

        val expectedRow = "\"2026-11-10 10:30\",\"Trader Joe's, \"\"Uptown\"\"\",\"Weekly, \"\"Healthy\"\"\",\"Apples, \"\"Honeycrisp\"\" Organic\",\"Produce, Fresh\",2.5,KILOGRAM,3.99,KILOGRAM,9.98,USD"
        assertEquals(expectedRow, formattedRow)
    }

    @Test
    fun testImportRejectsUnknownSchemaVersion() {
        val jsonWithFutureVersion = """
            {
              "app": "GroceryPal",
              "schemaVersion": 99,
              "exportedAtEpochMs": 1700000000000,
              "shoppingLists": []
            }
        """.trimIndent()

        val exception = assertThrows(IllegalArgumentException::class.java) {
            BackupManager.parseAndValidateBackup(jsonWithFutureVersion)
        }

        assertTrue(
            "Exception message must mention unsupported schema version",
            exception.message!!.contains("Unsupported backup schema version: 99")
        )
    }

    @Test
    fun testImportRejectsCorruptedJson() {
        val corruptedJson = """{ "app": "GroceryPal", "schemaVersion": """

        val exception = assertThrows(IllegalArgumentException::class.java) {
            BackupManager.parseAndValidateBackup(corruptedJson)
        }

        assertTrue(
            "Exception message must mention not a valid JSON document",
            exception.message!!.contains("Not a valid JSON document")
        )
    }

    @Test
    fun testSettingsIncludedInBackupParsing() {
        val jsonWithSettings = """
            {
              "app": "GroceryPal",
              "schemaVersion": 4,
              "exportedAtEpochMs": 1700000000000,
              "shoppingLists": [],
              "userPreferences": {
                "daysBeforeExpiryToNotify": 5,
                "defaultCurrencyCode": "INR",
                "roundCashChangeInr": true
              }
            }
        """.trimIndent()

        val (preview, payload) = BackupManager.parseAndValidateBackup(jsonWithSettings)
        assertTrue("Preview must indicate settings are included", preview.includesSettings)
        org.junit.Assert.assertNotNull(payload.userPreferences)
        assertEquals(5, payload.userPreferences!!.daysBeforeExpiryToNotify)
        assertEquals("INR", payload.userPreferences!!.defaultCurrencyCode)
        assertEquals(true, payload.userPreferences!!.roundCashChangeInr)
    }

    @Test
    fun testBackupWithoutSettingsParsesSafely() {
        val jsonWithoutSettings = """
            {
              "app": "GroceryPal",
              "schemaVersion": 4,
              "exportedAtEpochMs": 1700000000000,
              "shoppingLists": []
            }
        """.trimIndent()

        val (preview, payload) = BackupManager.parseAndValidateBackup(jsonWithoutSettings)
        org.junit.Assert.assertFalse("Preview must indicate settings are not included", preview.includesSettings)
        org.junit.Assert.assertNull(payload.userPreferences)
    }
}
