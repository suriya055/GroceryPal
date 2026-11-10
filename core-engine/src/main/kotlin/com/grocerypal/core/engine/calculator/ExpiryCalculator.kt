package com.grocerypal.core.engine.calculator

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

enum class ExpiryUrgency {
    EXPIRED,
    EXPIRING_TODAY,
    EXPIRING_TOMORROW,
    EXPIRING_SOON,
    SAFE,
    NO_EXPIRY
}

data class ExpiryStatus(
    val urgency: ExpiryUrgency,
    val daysRemaining: Long?,
    val formattedLabel: String
)

/**
 * Deterministic expiry date calculation engine based on java.time calendar dates.
 */
object ExpiryCalculator {

    fun calculate(
        expiryEpochMs: Long?,
        currentEpochMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
        warningDaysThreshold: Int = 3
    ): ExpiryStatus {
        if (expiryEpochMs == null) {
            return ExpiryStatus(
                urgency = ExpiryUrgency.NO_EXPIRY,
                daysRemaining = null,
                formattedLabel = "No expiry date"
            )
        }

        val today = Instant.ofEpochMilli(currentEpochMs).atZone(zoneId).toLocalDate()
        val expiryDate = Instant.ofEpochMilli(expiryEpochMs).atZone(zoneId).toLocalDate()

        val daysDiff = ChronoUnit.DAYS.between(today, expiryDate)

        return when {
            daysDiff < 0 -> {
                val absDays = -daysDiff
                val label = if (absDays == 1L) "Expired yesterday" else "Expired $absDays days ago"
                ExpiryStatus(
                    urgency = ExpiryUrgency.EXPIRED,
                    daysRemaining = daysDiff,
                    formattedLabel = label
                )
            }
            daysDiff == 0L -> {
                ExpiryStatus(
                    urgency = ExpiryUrgency.EXPIRING_TODAY,
                    daysRemaining = 0L,
                    formattedLabel = "Expires today"
                )
            }
            daysDiff == 1L -> {
                ExpiryStatus(
                    urgency = ExpiryUrgency.EXPIRING_TOMORROW,
                    daysRemaining = 1L,
                    formattedLabel = "Expires tomorrow"
                )
            }
            daysDiff <= warningDaysThreshold -> {
                ExpiryStatus(
                    urgency = ExpiryUrgency.EXPIRING_SOON,
                    daysRemaining = daysDiff,
                    formattedLabel = "Expires in $daysDiff days"
                )
            }
            else -> {
                ExpiryStatus(
                    urgency = ExpiryUrgency.SAFE,
                    daysRemaining = daysDiff,
                    formattedLabel = "Expires in $daysDiff days"
                )
            }
        }
    }
}
