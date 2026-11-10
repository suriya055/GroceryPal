package com.grocerypal.core.engine.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Immutable value object representing monetary amounts with deterministic precision.
 *
 * Rules:
 * - Uses [BigDecimal] exclusively to eliminate floating-point inaccuracies.
 * - Standard internal calculation precision: 6 decimal places.
 * - Standard display / storage precision: 2 decimal places (or minor units e.g., cents, paise).
 * - Standard rounding rule: [RoundingMode.HALF_UP] (rounds towards 'nearest neighbor' unless both
 *   neighbors are equidistant, in which case round up).
 */
data class Money(
    val amount: BigDecimal,
    val currencyCode: String = DEFAULT_CURRENCY_CODE
) : Comparable<Money> {

    init {
        // Enforce normalized scale for internal representation
        require(amount.scale() >= 0) { "Money scale cannot be negative" }
    }

    /**
     * Add two monetary values. Currencies must match.
     */
    operator fun plus(other: Money): Money {
        requireSameCurrency(other)
        return Money(this.amount.add(other.amount), currencyCode)
    }

    /**
     * Subtract other money from this.
     */
    operator fun minus(other: Money): Money {
        requireSameCurrency(other)
        return Money(this.amount.subtract(other.amount), currencyCode)
    }

    /**
     * Multiply money by a scalar quantity or factor.
     * Intermediate math uses scale 6 with HALF_UP.
     */
    operator fun times(factor: BigDecimal): Money {
        val result = this.amount.multiply(factor).setScale(INTERNAL_SCALE, ROUNDING_RULE)
        return Money(result, currencyCode)
    }

    operator fun times(factor: Long): Money = this * BigDecimal.valueOf(factor)
    operator fun times(factor: Int): Money = this * BigDecimal.valueOf(factor.toLong())

    /**
     * Divide money by a divisor.
     * Division by zero throws ArithmeticException.
     */
    operator fun div(divisor: BigDecimal): Money {
        require(divisor.compareTo(BigDecimal.ZERO) != 0) { "Division by zero" }
        val result = this.amount.divide(divisor, INTERNAL_SCALE, ROUNDING_RULE)
        return Money(result, currencyCode)
    }

    operator fun div(divisor: Long): Money = this / BigDecimal.valueOf(divisor)
    operator fun div(divisor: Int): Money = this / BigDecimal.valueOf(divisor.toLong())

    override fun compareTo(other: Money): Int {
        requireSameCurrency(other)
        return this.amount.compareTo(other.amount)
    }

    /**
     * Formats to 2 decimal places using HALF_UP rounding.
     */
    fun roundToDisplay(): Money {
        return Money(this.amount.setScale(DISPLAY_SCALE, ROUNDING_RULE), currencyCode)
    }

    /**
     * Convert to integer minor units (e.g., $12.34 -> 1234 cents).
     */
    fun toMinorUnits(): Long {
        return roundToDisplay().amount
            .movePointRight(DISPLAY_SCALE)
            .setScale(0, ROUNDING_RULE)
            .longValueExact()
    }

    /**
     * Format as localized currency string with dynamic symbol resolved from [currencyCode].
     */
    fun format(locale: Locale = Locale.US, symbolOverride: String? = null): String {
        return com.grocerypal.core.engine.format.CurrencyFormatter.format(this, locale, symbolOverride)
    }

    private fun requireSameCurrency(other: Money) {
        require(this.currencyCode == other.currencyCode) {
            "Cannot operate on mismatched currencies: ${this.currencyCode} vs ${other.currencyCode}"
        }
    }

    companion object {
        const val DEFAULT_CURRENCY_CODE = "USD"
        const val DISPLAY_SCALE = 2
        const val INTERNAL_SCALE = 6
        val ROUNDING_RULE: RoundingMode = RoundingMode.HALF_UP

        val ZERO = Money(BigDecimal.ZERO.setScale(DISPLAY_SCALE, ROUNDING_RULE))

        fun zero(currencyCode: String = DEFAULT_CURRENCY_CODE): Money =
            Money(BigDecimal.ZERO.setScale(DISPLAY_SCALE, ROUNDING_RULE), currencyCode)

        fun of(amount: String, currencyCode: String = DEFAULT_CURRENCY_CODE): Money {
            val sanitized = amount.trim().replace(",", "")
            return Money(BigDecimal(sanitized).setScale(DISPLAY_SCALE, ROUNDING_RULE), currencyCode)
        }

        fun of(amount: BigDecimal, currencyCode: String = DEFAULT_CURRENCY_CODE): Money {
            return Money(amount, currencyCode)
        }

        fun fromMinorUnits(minorUnits: Long, currencyCode: String = DEFAULT_CURRENCY_CODE): Money {
            val amount = BigDecimal.valueOf(minorUnits)
                .movePointLeft(DISPLAY_SCALE)
                .setScale(DISPLAY_SCALE, ROUNDING_RULE)
            return Money(amount, currencyCode)
        }
    }
}
