package com.grocerypal.core.engine.format

import com.grocerypal.core.engine.model.Money
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.util.Locale

class CurrencyFormatterTest {

    @Test
    fun testIndianDigitGroupingLakhsAndCrores() {
        val oneLakh = Money(BigDecimal("100000.00"), "INR")
        val formattedOneLakh = CurrencyFormatter.format(oneLakh, Locale.US, symbolOverride = "₹")
        assertEquals("₹1,00,000.00", formattedOneLakh)

        val twelveLakhs = Money(BigDecimal("1234567.00"), "INR")
        val formattedTwelveLakhs = CurrencyFormatter.format(twelveLakhs, Locale.US, symbolOverride = "₹")
        assertEquals("₹12,34,567.00", formattedTwelveLakhs)

        val oneCrore = Money(BigDecimal("10000000.00"), "INR")
        val formattedOneCrore = CurrencyFormatter.format(oneCrore, Locale.US, symbolOverride = "₹")
        assertEquals("₹1,00,00,000.00", formattedOneCrore)

        val fiftyThousand = Money(BigDecimal("50000.00"), "INR")
        val formattedFiftyThousand = CurrencyFormatter.format(fiftyThousand, Locale.US, symbolOverride = "₹")
        assertEquals("₹50,000.00", formattedFiftyThousand)

        val smallAmount = Money(BigDecimal("999.00"), "INR")
        val formattedSmall = CurrencyFormatter.format(smallAmount, Locale.US, symbolOverride = "₹")
        assertEquals("₹999.00", formattedSmall)
    }

    @Test
    fun testNegativeIndianGrouping() {
        val negativeLakh = Money(BigDecimal("-1234567.00"), "INR")
        val formatted = CurrencyFormatter.format(negativeLakh, Locale.US, symbolOverride = "₹")
        assertEquals("-₹12,34,567.00", formatted)
    }

    @Test
    fun testStandardUSDGrouping() {
        val million = Money(BigDecimal("1234567.89"), "USD")
        val formatted = CurrencyFormatter.format(million, Locale.US, symbolOverride = "$")
        assertEquals("$1,234,567.89", formatted)

        val negativeUSD = Money(BigDecimal("-49.99"), "USD")
        val formattedNeg = CurrencyFormatter.format(negativeUSD, Locale.US, symbolOverride = "$")
        assertEquals("-$49.99", formattedNeg)
    }
}
