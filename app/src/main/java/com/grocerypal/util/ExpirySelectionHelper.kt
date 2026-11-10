package com.grocerypal.util

import com.grocerypal.data.local.entity.PantryItemEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object ExpirySelectionHelper {

    /**
     * Pure selection logic: filters pantry items that have an expiry calendar date on or before
     * [currentEpochMs] calendar date + [daysBeforeExpiry] days, in the specified [zoneId].
     *
     * Compares calendar dates (java.time.LocalDate) in the user's time zone rather than raw 24-hour
     * millisecond blocks. Items are sorted by expiry timestamp ascending.
     */
    fun selectExpiringItems(
        items: List<PantryItemEntity>,
        currentEpochMs: Long,
        daysBeforeExpiry: Int,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<PantryItemEntity> {
        val today = Instant.ofEpochMilli(currentEpochMs).atZone(zoneId).toLocalDate()
        val horizonThresholdDate = today.plusDays(daysBeforeExpiry.toLong())

        return items.filter { item ->
            val expiryMs = item.expiryDateEpochMs
            if (expiryMs != null) {
                val itemExpiryDate = Instant.ofEpochMilli(expiryMs).atZone(zoneId).toLocalDate()
                !itemExpiryDate.isAfter(horizonThresholdDate)
            } else {
                false
            }
        }.sortedBy { it.expiryDateEpochMs ?: Long.MAX_VALUE }
    }
}
