package com.grocerypal.util

import com.grocerypal.data.local.entity.PantryItemEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpirySelectionHelperTest {

    /**
     * Comprehensive test verifying pantry items selected for notification across horizons 0, 1, 2, 3, and 5 days.
     *
     * Selection formula:
     *   cutoffEpochMs = currentEpochMs + (daysBeforeExpiry * 86_400_000L)
     *   item matches iff: item.expiryDateEpochMs != null && item.expiryDateEpochMs <= cutoffEpochMs
     *
     * Test Case Setup:
     * - Already Expired: "Expired Milk" (baseNow - 1 day) -> included in ALL horizons (0, 1, 2, 3, 5).
     * - Expiring Today: "Salmon Fillet" (baseNow) -> included in ALL horizons (0, 1, 2, 3, 5).
     * - Expiring Tomorrow: "Fresh Bread" (baseNow + 1 day) -> included in horizons 1, 2, 3, 5; excluded from 0.
     * - Expiring in 2 Days: "Ripe Avocado" (baseNow + 2 days) -> included in horizons 2, 3, 5; excluded from 0, 1.
     * - Expiring in 3 Days: "Greek Yogurt" (baseNow + 3 days) -> included in horizons 3, 5; excluded from 0, 1, 2.
     * - Expiring in 5 Days: "Cheddar Cheese" (baseNow + 5 days) -> included in horizon 5; excluded from 0, 1, 2, 3.
     * - Expiring in 7 Days: "Eggs Dozen" (baseNow + 7 days) -> excluded from all tested horizons (0, 1, 2, 3, 5).
     * - No Expiry Date: "Canned Black Beans" (null) -> always excluded.
     */
    @Test
    fun testSelectExpiringItemsCoversHorizons0_1_2_3_5Days() {
        // Base now timestamp
        val baseNow = 1_700_000_000_000L
        val oneDayMs = 86_400_000L

        val itemExpiredYesterday = PantryItemEntity(
            id = "item-expired",
            name = "Expired Milk",
            quantity = "1",
            quantityUnit = "L",
            categoryId = "c1",
            categoryName = "Dairy",
            expiryDateEpochMs = baseNow - oneDayMs
        )
        val itemExpiringToday = PantryItemEntity(
            id = "item-today",
            name = "Salmon Fillet",
            quantity = "1",
            quantityUnit = "PIECE",
            categoryId = "c2",
            categoryName = "Meat",
            expiryDateEpochMs = baseNow
        )
        val itemExpiringTomorrow = PantryItemEntity(
            id = "item-tomorrow",
            name = "Fresh Bread",
            quantity = "1",
            quantityUnit = "PIECE",
            categoryId = "c3",
            categoryName = "Bakery",
            expiryDateEpochMs = baseNow + oneDayMs
        )
        val itemExpiringIn2Days = PantryItemEntity(
            id = "item-2d",
            name = "Ripe Avocado",
            quantity = "2",
            quantityUnit = "PIECE",
            categoryId = "c4",
            categoryName = "Produce",
            expiryDateEpochMs = baseNow + (2L * oneDayMs)
        )
        val itemExpiringIn3Days = PantryItemEntity(
            id = "item-3d",
            name = "Greek Yogurt",
            quantity = "2",
            quantityUnit = "PACK",
            categoryId = "c1",
            categoryName = "Dairy",
            expiryDateEpochMs = baseNow + (3L * oneDayMs)
        )
        val itemExpiringIn5Days = PantryItemEntity(
            id = "item-5d",
            name = "Cheddar Cheese",
            quantity = "1",
            quantityUnit = "PACK",
            categoryId = "c1",
            categoryName = "Dairy",
            expiryDateEpochMs = baseNow + (5L * oneDayMs)
        )
        val itemExpiringIn7Days = PantryItemEntity(
            id = "item-7d",
            name = "Eggs Dozen",
            quantity = "1",
            quantityUnit = "PACK",
            categoryId = "c1",
            categoryName = "Dairy",
            expiryDateEpochMs = baseNow + (7L * oneDayMs)
        )
        val itemNoExpiry = PantryItemEntity(
            id = "item-no-exp",
            name = "Canned Black Beans",
            quantity = "4",
            quantityUnit = "PIECE",
            categoryId = "c5",
            categoryName = "Pantry",
            expiryDateEpochMs = null
        )

        val allItems = listOf(
            itemExpiringIn5Days,
            itemExpiringTomorrow,
            itemNoExpiry,
            itemExpiredYesterday,
            itemExpiringIn7Days,
            itemExpiringToday,
            itemExpiringIn3Days,
            itemExpiringIn2Days
        )

        // 1. Horizon 0 days: only items on or before today (Expired Milk, Salmon Fillet)
        val res0 = ExpirySelectionHelper.selectExpiringItems(allItems, baseNow, daysBeforeExpiry = 0)
        assertEquals(2, res0.size)
        assertEquals("Expired Milk", res0[0].name)
        assertEquals("Salmon Fillet", res0[1].name)

        // 2. Horizon 1 day: Expired + Today + Tomorrow (Fresh Bread)
        val res1 = ExpirySelectionHelper.selectExpiringItems(allItems, baseNow, daysBeforeExpiry = 1)
        assertEquals(3, res1.size)
        assertEquals("Expired Milk", res1[0].name)
        assertEquals("Salmon Fillet", res1[1].name)
        assertEquals("Fresh Bread", res1[2].name)

        // 3. Horizon 2 days: Expired + Today + Tomorrow + 2 Days (Ripe Avocado)
        val res2 = ExpirySelectionHelper.selectExpiringItems(allItems, baseNow, daysBeforeExpiry = 2)
        assertEquals(4, res2.size)
        assertEquals("Expired Milk", res2[0].name)
        assertEquals("Salmon Fillet", res2[1].name)
        assertEquals("Fresh Bread", res2[2].name)
        assertEquals("Ripe Avocado", res2[3].name)

        // 4. Horizon 3 days: + Greek Yogurt
        val res3 = ExpirySelectionHelper.selectExpiringItems(allItems, baseNow, daysBeforeExpiry = 3)
        assertEquals(5, res3.size)
        assertEquals("Expired Milk", res3[0].name)
        assertEquals("Salmon Fillet", res3[1].name)
        assertEquals("Fresh Bread", res3[2].name)
        assertEquals("Ripe Avocado", res3[3].name)
        assertEquals("Greek Yogurt", res3[4].name)

        // 5. Horizon 5 days: + Cheddar Cheese (Eggs at 7 days and Canned Beans excluded)
        val res5 = ExpirySelectionHelper.selectExpiringItems(allItems, baseNow, daysBeforeExpiry = 5)
        assertEquals(6, res5.size)
        assertEquals("Expired Milk", res5[0].name)
        assertEquals("Salmon Fillet", res5[1].name)
        assertEquals("Fresh Bread", res5[2].name)
        assertEquals("Ripe Avocado", res5[3].name)
        assertEquals("Greek Yogurt", res5[4].name)
        assertEquals("Cheddar Cheese", res5[5].name)
    }

    @Test
    fun testStoredDaysBeforeExpirySettingChangesItemSelection() {
        val baseNow = 1_700_000_000_000L
        val oneDayMs = 86_400_000L

        val items = listOf(
            PantryItemEntity("p1", "Yogurt", "1", "PACK", "cat", "Cat", baseNow + (2 * oneDayMs)), // Expiring in 2 days
            PantryItemEntity("p2", "Cheese", "1", "PACK", "cat", "Cat", baseNow + (4 * oneDayMs)), // Expiring in 4 days
            PantryItemEntity("p3", "Bread", "1", "PACK", "cat", "Cat", baseNow + (1 * oneDayMs))   // Expiring in 1 day
        )

        // Setting = 1 day -> only Bread selected
        val selected1 = ExpirySelectionHelper.selectExpiringItems(items, baseNow, daysBeforeExpiry = 1)
        assertEquals(1, selected1.size)
        assertEquals("Bread", selected1[0].name)

        // Setting = 3 days -> Bread and Yogurt selected
        val selected3 = ExpirySelectionHelper.selectExpiringItems(items, baseNow, daysBeforeExpiry = 3)
        assertEquals(2, selected3.size)
        assertEquals("Bread", selected3[0].name)
        assertEquals("Yogurt", selected3[1].name)

        // Setting = 5 days -> All 3 items selected
        val selected5 = ExpirySelectionHelper.selectExpiringItems(items, baseNow, daysBeforeExpiry = 5)
        assertEquals(3, selected5.size)
        assertEquals("Bread", selected5[0].name)
        assertEquals("Yogurt", selected5[1].name)
        assertEquals("Cheese", selected5[2].name)
    }
}
