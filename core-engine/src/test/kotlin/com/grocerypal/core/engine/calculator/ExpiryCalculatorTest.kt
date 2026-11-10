package com.grocerypal.core.engine.calculator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ExpiryCalculatorTest {

    private val utcZone = ZoneId.of("UTC")
    private val baseDate = LocalDate.of(2026, 11, 10)
    private val currentEpochMs = baseDate.atStartOfDay(utcZone).toInstant().toEpochMilli()

    @Test
    fun testExpiredYesterday() {
        val yesterday = baseDate.minusDays(1)
        val expiryMs = yesterday.atStartOfDay(utcZone).toInstant().toEpochMilli()

        val status = ExpiryCalculator.calculate(
            expiryEpochMs = expiryMs,
            currentEpochMs = currentEpochMs,
            zoneId = utcZone
        )

        assertEquals(ExpiryUrgency.EXPIRED, status.urgency)
        assertEquals(-1L, status.daysRemaining)
        assertEquals("Expired yesterday", status.formattedLabel)
    }

    @Test
    fun testExpiredMultipleDaysAgo() {
        val fiveDaysAgo = baseDate.minusDays(5)
        val expiryMs = fiveDaysAgo.atStartOfDay(utcZone).toInstant().toEpochMilli()

        val status = ExpiryCalculator.calculate(
            expiryEpochMs = expiryMs,
            currentEpochMs = currentEpochMs,
            zoneId = utcZone
        )

        assertEquals(ExpiryUrgency.EXPIRED, status.urgency)
        assertEquals(-5L, status.daysRemaining)
        assertEquals("Expired 5 days ago", status.formattedLabel)
    }

    @Test
    fun testExpiresToday() {
        val todayExpiryMs = baseDate.atTime(18, 0).atZone(utcZone).toInstant().toEpochMilli()

        val status = ExpiryCalculator.calculate(
            expiryEpochMs = todayExpiryMs,
            currentEpochMs = currentEpochMs,
            zoneId = utcZone
        )

        assertEquals(ExpiryUrgency.EXPIRING_TODAY, status.urgency)
        assertEquals(0L, status.daysRemaining)
        assertEquals("Expires today", status.formattedLabel)
    }

    @Test
    fun testExpiresTomorrow() {
        val tomorrow = baseDate.plusDays(1)
        val tomorrowExpiryMs = tomorrow.atStartOfDay(utcZone).toInstant().toEpochMilli()

        val status = ExpiryCalculator.calculate(
            expiryEpochMs = tomorrowExpiryMs,
            currentEpochMs = currentEpochMs,
            zoneId = utcZone
        )

        assertEquals(ExpiryUrgency.EXPIRING_TOMORROW, status.urgency)
        assertEquals(1L, status.daysRemaining)
        assertEquals("Expires tomorrow", status.formattedLabel)
    }

    @Test
    fun testExpiresSoonWithinWarningThreshold() {
        val inThreeDays = baseDate.plusDays(3)
        val expiryMs = inThreeDays.atStartOfDay(utcZone).toInstant().toEpochMilli()

        val status = ExpiryCalculator.calculate(
            expiryEpochMs = expiryMs,
            currentEpochMs = currentEpochMs,
            zoneId = utcZone,
            warningDaysThreshold = 3
        )

        assertEquals(ExpiryUrgency.EXPIRING_SOON, status.urgency)
        assertEquals(3L, status.daysRemaining)
        assertEquals("Expires in 3 days", status.formattedLabel)
    }

    @Test
    fun testSafeBeyondWarningThreshold() {
        val inTenDays = baseDate.plusDays(10)
        val expiryMs = inTenDays.atStartOfDay(utcZone).toInstant().toEpochMilli()

        val status = ExpiryCalculator.calculate(
            expiryEpochMs = expiryMs,
            currentEpochMs = currentEpochMs,
            zoneId = utcZone,
            warningDaysThreshold = 3
        )

        assertEquals(ExpiryUrgency.SAFE, status.urgency)
        assertEquals(10L, status.daysRemaining)
        assertEquals("Expires in 10 days", status.formattedLabel)
    }

    @Test
    fun testNoExpiryDate() {
        val status = ExpiryCalculator.calculate(
            expiryEpochMs = null,
            currentEpochMs = currentEpochMs,
            zoneId = utcZone
        )

        assertEquals(ExpiryUrgency.NO_EXPIRY, status.urgency)
        assertNull(status.daysRemaining)
        assertEquals("No expiry date", status.formattedLabel)
    }
}
