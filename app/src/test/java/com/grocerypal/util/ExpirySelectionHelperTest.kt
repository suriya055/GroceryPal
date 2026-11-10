package com.grocerypal.util

import com.grocerypal.data.local.entity.PantryItemEntity
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import java.time.LocalDate
import java.time.ZoneId

/**
 * Parameterized unit test verifying pantry item selection across horizons:
 * Horizons: [0, 1, 2, 3, 5] days
 * Tested Items:
 *   1. Expired (-1 day)  : "Expired Milk"
 *   2. Today (0 days)    : "Today Bread"
 *   3. Tomorrow (+1 day) : "Tomorrow Eggs"
 *   4. In 3 days (+3 days): "In 3 Days Yogurt"
 *   5. In 6 days (+6 days): "In 6 Days Cheese"
 *   + Item with no expiry date (null)
 *
 * EXPECTED SELECTION TABLE:
 * +---------+---------------+------------+----------------+-----------------+-----------------+----------------------------------------------------------------------+
 * | Horizon | Expired (-1d) | Today (0d) | Tomorrow (+1d) | In 3 days (+3d) | In 6 days (+6d) | Expected Selected Item Names                                         |
 * +---------+---------------+------------+----------------+-----------------+-----------------+----------------------------------------------------------------------+
 * |    0    |      YES      |    YES     |       NO       |       NO        |       NO        | ["Expired Milk", "Today Bread"]                                      |
 * |    1    |      YES      |    YES     |      YES       |       NO        |       NO        | ["Expired Milk", "Today Bread", "Tomorrow Eggs"]                     |
 * |    2    |      YES      |    YES     |      YES       |       NO        |       NO        | ["Expired Milk", "Today Bread", "Tomorrow Eggs"]                     |
 * |    3    |      YES      |    YES     |      YES       |      YES        |       NO        | ["Expired Milk", "Today Bread", "Tomorrow Eggs", "In 3 Days Yogurt"] |
 * |    5    |      YES      |    YES     |      YES       |      YES        |       NO        | ["Expired Milk", "Today Bread", "Tomorrow Eggs", "In 3 Days Yogurt"] |
 * +---------+---------------+------------+----------------+-----------------+-----------------+----------------------------------------------------------------------+
 */
@RunWith(Parameterized::class)
class ExpirySelectionHelperTest(
    private val horizonDays: Int,
    private val expectedNames: List<String>
) {

    companion object {
        private val TEST_ZONE: ZoneId = ZoneId.of("UTC")
        private val TODAY_DATE: LocalDate = LocalDate.of(2026, 11, 10)
        // Base now: 2026-11-10 10:00:00 UTC
        private val BASE_NOW_MS: Long = TODAY_DATE.atTime(10, 0).atZone(TEST_ZONE).toInstant().toEpochMilli()

        private val itemExpired = PantryItemEntity(
            id = "p-expired",
            name = "Expired Milk",
            quantity = "1",
            quantityUnit = "L",
            categoryId = "c1",
            categoryName = "Dairy",
            expiryDateEpochMs = TODAY_DATE.minusDays(1).atTime(12, 0).atZone(TEST_ZONE).toInstant().toEpochMilli()
        )

        private val itemToday = PantryItemEntity(
            id = "p-today",
            name = "Today Bread",
            quantity = "1",
            quantityUnit = "PIECE",
            categoryId = "c2",
            categoryName = "Bakery",
            expiryDateEpochMs = TODAY_DATE.atTime(23, 30).atZone(TEST_ZONE).toInstant().toEpochMilli() // late today
        )

        private val itemTomorrow = PantryItemEntity(
            id = "p-tomorrow",
            name = "Tomorrow Eggs",
            quantity = "12",
            quantityUnit = "PIECE",
            categoryId = "c1",
            categoryName = "Dairy",
            expiryDateEpochMs = TODAY_DATE.plusDays(1).atTime(8, 0).atZone(TEST_ZONE).toInstant().toEpochMilli()
        )

        private val itemIn3Days = PantryItemEntity(
            id = "p-3d",
            name = "In 3 Days Yogurt",
            quantity = "2",
            quantityUnit = "PACK",
            categoryId = "c1",
            categoryName = "Dairy",
            expiryDateEpochMs = TODAY_DATE.plusDays(3).atTime(14, 0).atZone(TEST_ZONE).toInstant().toEpochMilli()
        )

        private val itemIn6Days = PantryItemEntity(
            id = "p-6d",
            name = "In 6 Days Cheese",
            quantity = "1",
            quantityUnit = "PACK",
            categoryId = "c1",
            categoryName = "Dairy",
            expiryDateEpochMs = TODAY_DATE.plusDays(6).atTime(18, 0).atZone(TEST_ZONE).toInstant().toEpochMilli()
        )

        private val itemNoExpiry = PantryItemEntity(
            id = "p-no-exp",
            name = "Canned Beans",
            quantity = "4",
            quantityUnit = "PIECE",
            categoryId = "c3",
            categoryName = "Pantry",
            expiryDateEpochMs = null
        )

        val testItems = listOf(
            itemIn6Days,
            itemTomorrow,
            itemNoExpiry,
            itemExpired,
            itemToday,
            itemIn3Days
        )

        @JvmStatic
        @Parameterized.Parameters(name = "Horizon {0} days -> {1}")
        fun data(): Collection<Array<Any>> = listOf(
            arrayOf(0, listOf("Expired Milk", "Today Bread")),
            arrayOf(1, listOf("Expired Milk", "Today Bread", "Tomorrow Eggs")),
            arrayOf(2, listOf("Expired Milk", "Today Bread", "Tomorrow Eggs")),
            arrayOf(3, listOf("Expired Milk", "Today Bread", "Tomorrow Eggs", "In 3 Days Yogurt")),
            arrayOf(5, listOf("Expired Milk", "Today Bread", "Tomorrow Eggs", "In 3 Days Yogurt"))
        )
    }

    @Test
    fun testSelectExpiringItemsParameterized() {
        val selected = ExpirySelectionHelper.selectExpiringItems(
            items = testItems,
            currentEpochMs = BASE_NOW_MS,
            daysBeforeExpiry = horizonDays,
            zoneId = TEST_ZONE
        )
        val selectedNames = selected.map { it.name }
        assertEquals(expectedNames, selectedNames)
    }
}
