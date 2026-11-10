package com.grocerypal.core.engine.format

import com.grocerypal.core.engine.model.Money
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Currency
import java.util.Locale

/**
 * Deterministic, locale-aware currency formatter.
 *
 * Rules:
 * - Dynamically resolves currency symbols from ISO-4217 currency codes (e.g. USD -> $, EUR -> €, GBP -> £, INR -> ₹).
 * - Avoids hardcoding any single currency symbol.
 * - Formats negative amounts with the minus sign in front of the symbol (e.g. -$0.50 rather than $-0.50).
 * - Formats amounts to 2 decimal places using HALF_UP rounding.
 * - Supports Indian digit grouping (e.g. 12,34,567.00) when currency is INR.
 * - Supports user-configured symbol overrides.
 */
object CurrencyFormatter {

    fun getSymbol(currencyCode: String, locale: Locale = Locale.getDefault()): String {
        return try {
            val currency = Currency.getInstance(currencyCode.uppercase(Locale.US))
            currency.getSymbol(locale)
        } catch (_: Exception) {
            currencyCode
        }
    }

    /**
     * Formats an amount with Indian numbering system digit grouping (Lakhs, Crores).
     * Grouping: 3 digits for hundreds, followed by 2 digits for thousands, lakhs, etc.
     * Example: 1234567.00 -> 12,34,567.00
     */
    fun formatIndianGrouping(absAmount: BigDecimal): String {
        val plain = absAmount.setScale(2, RoundingMode.HALF_UP).toPlainString()
        val parts = plain.split('.')
        val integerPart = parts[0]
        val fractionPart = if (parts.size > 1) parts[1] else "00"

        if (integerPart.length <= 3) {
            return "$integerPart.$fractionPart"
        }

        val last3 = integerPart.takeLast(3)
        var remaining = integerPart.dropLast(3)
        val chunks = mutableListOf<String>()
        while (remaining.length > 2) {
            chunks.add(0, remaining.takeLast(2))
            remaining = remaining.dropLast(2)
        }
        if (remaining.isNotEmpty()) {
            chunks.add(0, remaining)
        }
        chunks.add(last3)
        return "${chunks.joinToString(",")}.$fractionPart"
    }

    fun format(
        money: Money,
        locale: Locale = Locale.getDefault(),
        symbolOverride: String? = null
    ): String {
        val symbol = symbolOverride ?: getSymbol(money.currencyCode, locale)
        val roundedAmount = money.roundToDisplay().amount
        val isNegative = roundedAmount < BigDecimal.ZERO
        val absAmount = roundedAmount.abs()

        val formattedNumber = if (money.currencyCode.equals("INR", ignoreCase = true)) {
            formatIndianGrouping(absAmount)
        } else {
            val symbols = DecimalFormatSymbols(locale)
            val formatter = DecimalFormat("#,##0.00", symbols)
            formatter.format(absAmount)
        }

        return if (isNegative) "-$symbol$formattedNumber" else "$symbol$formattedNumber"
    }
}
