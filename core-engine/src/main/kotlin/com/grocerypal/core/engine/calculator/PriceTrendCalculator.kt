package com.grocerypal.core.engine.calculator

import com.grocerypal.core.engine.converter.UnitConverter
import com.grocerypal.core.engine.model.Money
import com.grocerypal.core.engine.model.UnitOfMeasure
import java.math.BigDecimal
import java.math.RoundingMode

enum class PriceTrendDirection {
    INCREASE,
    DECREASE,
    UNCHANGED
}

data class PriceTrendResult(
    val currentPrice: Money,
    val previousPrice: Money,
    val difference: Money,
    val percentageChange: BigDecimal,
    val direction: PriceTrendDirection,
    val formattedSummary: String,
    val comparisonUnit: UnitOfMeasure? = null
)

object PriceTrendCalculator {

    private const val CALC_SCALE = 6
    private val ROUNDING = RoundingMode.HALF_UP
    private val HUNDRED = BigDecimal("100")

    /**
     * Computes price trend across unit dimensions, normalizing prices to standard
     * reference units (e.g. per 1 kg for weight, per 1 L for volume) so that small-denomination
     * differences (e.g. per gram or per ml) are never obscured as "+$0.00/g".
     *
     * - If units belong to incompatible dimensions (e.g. kg and pc): returns null as prices cannot be compared.
     * - If compatible: normalizes both prices to [comparisonUnit] (e.g. kg, L, or piece).
     */
    fun computeWithUnits(
        currentPrice: Money,
        currentUnit: UnitOfMeasure,
        previousPrice: Money,
        previousUnit: UnitOfMeasure,
        isMetric: Boolean = true
    ): PriceTrendResult? {
        require(currentPrice.currencyCode == previousPrice.currencyCode) {
            "Currency mismatch: ${currentPrice.currencyCode} vs ${previousPrice.currencyCode}"
        }

        if (currentUnit.dimension != previousUnit.dimension) {
            return null
        }

        val targetNormalizedUnit = when (currentUnit.dimension) {
            com.grocerypal.core.engine.model.UnitDimension.WEIGHT -> {
                if (isMetric) UnitOfMeasure.KILOGRAM else UnitOfMeasure.POUND
            }
            com.grocerypal.core.engine.model.UnitDimension.VOLUME -> {
                if (isMetric) UnitOfMeasure.LITER else UnitOfMeasure.GALLON
            }
            com.grocerypal.core.engine.model.UnitDimension.COUNT -> currentUnit
        }

        val normalizedCurrentAmount = UnitConverter.convertPricePerUnit(
            price = currentPrice.amount,
            fromUnit = currentUnit,
            toUnit = targetNormalizedUnit,
            scale = CALC_SCALE
        )
        val normalizedPreviousAmount = UnitConverter.convertPricePerUnit(
            price = previousPrice.amount,
            fromUnit = previousUnit,
            toUnit = targetNormalizedUnit,
            scale = CALC_SCALE
        )

        val normCurrent = Money(normalizedCurrentAmount, currentPrice.currencyCode)
        val normPrevious = Money(normalizedPreviousAmount, previousPrice.currencyCode)

        return compute(normCurrent, normPrevious, comparisonUnit = targetNormalizedUnit)
    }

    fun compute(
        currentPrice: Money,
        previousPrice: Money,
        comparisonUnit: UnitOfMeasure? = null
    ): PriceTrendResult {
        require(currentPrice.currencyCode == previousPrice.currencyCode) {
            "Currency mismatch: ${currentPrice.currencyCode} vs ${previousPrice.currencyCode}"
        }

        val rawDiff = currentPrice.amount.subtract(previousPrice.amount)
        val diff = (currentPrice - previousPrice).roundToDisplay()
        val cmp = currentPrice.compareTo(previousPrice)

        val direction = when {
            cmp > 0 -> PriceTrendDirection.INCREASE
            cmp < 0 -> PriceTrendDirection.DECREASE
            else -> PriceTrendDirection.UNCHANGED
        }

        val pctChange = if (previousPrice.amount > BigDecimal.ZERO) {
            rawDiff.divide(previousPrice.amount, CALC_SCALE, ROUNDING)
                .multiply(HUNDRED)
                .setScale(2, ROUNDING)
        } else {
            BigDecimal.ZERO.setScale(2, ROUNDING)
        }

        val unitSuffix = if (comparisonUnit != null) "/${comparisonUnit.symbol}" else ""

        val summary = when (direction) {
            PriceTrendDirection.INCREASE -> "+${diff.format()}$unitSuffix (+${pctChange.toPlainString()}%) vs last purchase"
            PriceTrendDirection.DECREASE -> "${diff.format()}$unitSuffix (${pctChange.toPlainString()}%) vs last purchase"
            PriceTrendDirection.UNCHANGED -> "No price change vs last purchase"
        }

        return PriceTrendResult(
            currentPrice = currentPrice.roundToDisplay(),
            previousPrice = previousPrice.roundToDisplay(),
            difference = diff,
            percentageChange = pctChange,
            direction = direction,
            formattedSummary = summary,
            comparisonUnit = comparisonUnit
        )
    }
}
