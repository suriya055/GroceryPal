package com.grocerypal.util

import com.grocerypal.data.local.entity.PantryItemEntity

object ExpirySelectionHelper {

    /**
     * Pure selection logic: filters items that have an expiry timestamp on or before
     * [currentEpochMs] + (daysBeforeExpiry * 86,400,000 ms), sorted by expiry ascending.
     */
    fun selectExpiringItems(
        items: List<PantryItemEntity>,
        currentEpochMs: Long,
        daysBeforeExpiry: Int
    ): List<PantryItemEntity> {
        val thresholdMs = currentEpochMs + (daysBeforeExpiry.toLong() * 86_400_000L)
        return items.filter { item ->
            item.expiryDateEpochMs != null && item.expiryDateEpochMs <= thresholdMs
        }.sortedBy { it.expiryDateEpochMs ?: Long.MAX_VALUE }
    }
}
