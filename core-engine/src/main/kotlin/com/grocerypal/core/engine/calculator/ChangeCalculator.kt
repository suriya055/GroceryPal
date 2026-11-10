package com.grocerypal.core.engine.calculator

import com.grocerypal.core.engine.model.Money
import java.math.BigDecimal
import java.math.RoundingMode

data class Denomination(
    val minorUnits: Long,
    val label: String
)

data class DenominationCount(
    val denomination: Money,
    val count: Int,
    val label: String
)

data class ChangeResult(
    val amountPaid: Money,
    val totalDue: Money,
    val changeDue: Money,
    val isUnderpaid: Boolean,
    val shortfall: Money,
    val denominationBreakdown: List<DenominationCount>
)

object ChangeCalculator {

    /**
     * Built-in denomination configurations per currency.
     * NOTICE: Denomination lists are reference configurations. Always verify against the central bank's current list
     * (e.g., Federal Reserve for USD, Reserve Bank of India for INR, European Central Bank for EUR).
     */
    val DEFAULT_DENOMINATIONS: Map<String, List<Denomination>> = mapOf(
        "USD" to listOf(
            Denomination(10000L, "$100 Bill"),
            Denomination(5000L, "$50 Bill"),
            Denomination(2000L, "$20 Bill"),
            Denomination(1000L, "$10 Bill"),
            Denomination(500L, "$5 Bill"),
            Denomination(100L, "$1 Bill / Coin"),
            Denomination(25L, "25¢ Quarter"),
            Denomination(10L, "10¢ Dime"),
            Denomination(5L, "5¢ Nickel"),
            Denomination(1L, "1¢ Penny")
        ),
        // Reserve Bank of India (RBI) circulating currency; verify against the central bank's current list.
        "INR" to listOf(
            Denomination(50000L, "₹500 Note"),
            Denomination(20000L, "₹200 Note"),
            Denomination(10000L, "₹100 Note"),
            Denomination(5000L, "₹50 Note"),
            Denomination(2000L, "₹20 Note"),
            Denomination(1000L, "₹10 Note / Coin"),
            Denomination(500L, "₹5 Coin / Note"),
            Denomination(200L, "₹2 Coin"),
            Denomination(100L, "₹1 Coin"),
            Denomination(50L, "50p Coin")
        )
    )

    /**
     * Calculates change due and greedy denomination breakdown.
     *
     * @param amountPaid Money tendered by customer.
     * @param totalDue Money owed for transaction.
     * @param customDenominations Optional custom denomination list.
     * @param roundToNearestWhole When true, applies deterministic HALF-UP rounding to the nearest whole currency unit:
     *   - Fractions >= 0.50 round UP to the next integer unit (e.g., ₹6.60 -> ₹7.00).
     *   - Fractions < 0.50 round DOWN to the lower integer unit (e.g., ₹6.40 -> ₹6.00).
     *   - When currency is INR, sub-rupee coins (< 100 paise) are omitted from the physical cash denomination breakdown.
     */
    fun calculate(
        amountPaid: Money,
        totalDue: Money,
        customDenominations: List<Denomination>? = null,
        roundToNearestWhole: Boolean = false
    ): ChangeResult {
        require(amountPaid.currencyCode == totalDue.currencyCode) {
            "Currency mismatch: ${amountPaid.currencyCode} vs ${totalDue.currencyCode}"
        }

        val currency = amountPaid.currencyCode.uppercase()
        val isUnderpaid = amountPaid < totalDue

        if (isUnderpaid) {
            val shortfall = (totalDue - amountPaid).roundToDisplay()
            return ChangeResult(
                amountPaid = amountPaid,
                totalDue = totalDue,
                changeDue = Money.zero(currency),
                isUnderpaid = true,
                shortfall = shortfall,
                denominationBreakdown = emptyList()
            )
        }

        val rawDifference = amountPaid - totalDue
        val changeDue = if (roundToNearestWhole) {
            val roundedAmount = rawDifference.amount.setScale(0, RoundingMode.HALF_UP).setScale(2, RoundingMode.UNNECESSARY)
            Money(roundedAmount, currency)
        } else {
            rawDifference.roundToDisplay()
        }
        var remainingCents = changeDue.toMinorUnits()

        val rawDenoms = customDenominations
            ?: DEFAULT_DENOMINATIONS[currency]
            ?: DEFAULT_DENOMINATIONS["USD"]
            ?: emptyList()

        val denoms = if (roundToNearestWhole && currency == "INR") {
            rawDenoms.filter { it.minorUnits >= 100L }
        } else {
            rawDenoms
        }

        val breakdown = mutableListOf<DenominationCount>()
        for (denom in denoms) {
            if (remainingCents <= 0) break
            val count = (remainingCents / denom.minorUnits).toInt()
            if (count > 0) {
                breakdown.add(
                    DenominationCount(
                        denomination = Money.fromMinorUnits(denom.minorUnits, currency),
                        count = count,
                        label = denom.label
                    )
                )
                remainingCents %= denom.minorUnits
            }
        }

        return ChangeResult(
            amountPaid = amountPaid,
            totalDue = totalDue,
            changeDue = changeDue,
            isUnderpaid = false,
            shortfall = Money.zero(currency),
            denominationBreakdown = breakdown
        )
    }

    /**
     * Generates quick-cash suggestions tailored to currency steps.
     * E.g. For USD: $5, $10, $20, $50, $100.
     * For INR: ₹10, ₹50, ₹100, ₹200, ₹500.
     */
    fun getSuggestedAmounts(totalDue: Money): List<Money> {
        val totalAmount = totalDue.amount
        val currency = totalDue.currencyCode.uppercase()
        if (totalAmount <= BigDecimal.ZERO) return emptyList()

        val suggestions = linkedSetOf<Money>()
        suggestions.add(totalDue) // Exact

        // Next whole unit
        val nextWhole = totalAmount.setScale(0, RoundingMode.CEILING)
        if (nextWhole > totalAmount) {
            suggestions.add(Money(nextWhole.setScale(2, RoundingMode.UNNECESSARY), currency))
        }

        val steps = if (currency == "INR") {
            listOf(10L, 50L, 100L, 200L, 500L)
        } else {
            listOf(5L, 10L, 20L, 50L, 100L)
        }

        val wholeTotal = totalAmount.setScale(0, RoundingMode.CEILING).longValueExact()

        for (step in steps) {
            val roundedUp = ((wholeTotal + step - 1) / step) * step
            if (roundedUp >= wholeTotal) {
                suggestions.add(Money(BigDecimal.valueOf(roundedUp).setScale(2, RoundingMode.UNNECESSARY), currency))
            }
        }

        return suggestions.toList()
    }
}
