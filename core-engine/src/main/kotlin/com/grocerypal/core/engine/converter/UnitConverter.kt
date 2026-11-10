package com.grocerypal.core.engine.converter

import com.grocerypal.core.engine.model.UnitDimension
import com.grocerypal.core.engine.model.UnitOfMeasure
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Deterministic unit conversion engine based on international standards.
 * All conversions use [BigDecimal] with an intermediate scale of 10 and [RoundingMode.HALF_UP].
 */
object UnitConverter {

    private const val CONVERSION_SCALE = 10
    private val ROUNDING = RoundingMode.HALF_UP

    // Weight conversion factors to Base Unit: GRAM
    private val FACTOR_G = BigDecimal.ONE
    private val FACTOR_KG = BigDecimal("1000")
    // 1 lb = 453.59237 g (international avoirdupois pound)
    private val FACTOR_LB = BigDecimal("453.59237")
    // 1 oz = 453.59237 / 16 = 28.349523125 g
    private val FACTOR_OZ = BigDecimal("28.349523125")

    // Volume conversion factors to Base Unit: MILLILITER
    private val FACTOR_ML = BigDecimal.ONE
    private val FACTOR_L = BigDecimal("1000")
    // 1 US Gallon = 3785.411784 ml
    private val FACTOR_GAL = BigDecimal("3785.411784")
    // 1 US Fluid Ounce = 3785.411784 / 128 = 29.5735295625 ml
    private val FACTOR_FL_OZ = BigDecimal("29.5735295625")

    /**
     * Convert a quantity from [sourceUnit] to [targetUnit].
     *
     * @throws IllegalArgumentException if units belong to incompatible dimensions.
     */
    fun convert(
        quantity: BigDecimal,
        sourceUnit: UnitOfMeasure,
        targetUnit: UnitOfMeasure,
        scale: Int = 4
    ): BigDecimal {
        if (sourceUnit == targetUnit) {
            return quantity.setScale(scale, ROUNDING)
        }

        require(sourceUnit.dimension == targetUnit.dimension) {
            "Cannot convert incompatible unit dimensions: ${sourceUnit.dimension} (${sourceUnit.symbol}) to ${targetUnit.dimension} (${targetUnit.symbol})"
        }

        val baseFactor = getFactorToBase(sourceUnit)
        val targetFactor = getFactorToBase(targetUnit)

        // quantity * baseFactor / targetFactor
        val inBaseUnits = quantity.multiply(baseFactor)
        return inBaseUnits.divide(targetFactor, scale, ROUNDING)
    }

    /**
     * Converts a unit price from [fromUnit] to [toUnit].
     * For example, if 1 kg costs $10.00, then 1 g costs $10.00 * (1 / 1000) = $0.01.
     * Price(toUnit) = Price(fromUnit) * (FactorToBase(toUnit) / FactorToBase(fromUnit))
     */
    fun convertPricePerUnit(
        price: BigDecimal,
        fromUnit: UnitOfMeasure,
        toUnit: UnitOfMeasure,
        scale: Int = 4
    ): BigDecimal {
        if (fromUnit == toUnit) return price.setScale(scale, ROUNDING)
        require(fromUnit.dimension == toUnit.dimension) {
            "Cannot convert unit price between incompatible unit dimensions: ${fromUnit.dimension} and ${toUnit.dimension}"
        }
        val fromFactor = getFactorToBase(fromUnit)
        val toFactor = getFactorToBase(toUnit)
        return price.multiply(toFactor).divide(fromFactor, scale, ROUNDING)
    }

    private fun getFactorToBase(unit: UnitOfMeasure): BigDecimal {
        return when (unit) {
            UnitOfMeasure.GRAM -> FACTOR_G
            UnitOfMeasure.KILOGRAM -> FACTOR_KG
            UnitOfMeasure.POUND -> FACTOR_LB
            UnitOfMeasure.OUNCE -> FACTOR_OZ

            UnitOfMeasure.MILLILITER -> FACTOR_ML
            UnitOfMeasure.LITER -> FACTOR_L
            UnitOfMeasure.GALLON -> FACTOR_GAL
            UnitOfMeasure.FLUID_OUNCE -> FACTOR_FL_OZ

            UnitOfMeasure.PIECE,
            UnitOfMeasure.PACK,
            UnitOfMeasure.BUNCH -> BigDecimal.ONE
        }
    }

    /**
     * Resolves the standard baseline comparison unit for a given dimension:
     * - WEIGHT -> 100g or 1kg (default 100g for metric, 1 lb for imperial)
     * - VOLUME -> 100ml or 1L (default 100ml for metric, 1 fl oz for imperial)
     * - COUNT -> 1 Piece
     */
    fun getStandardBaseUnit(dimension: UnitDimension, isMetric: Boolean): Pair<BigDecimal, UnitOfMeasure> {
        return when (dimension) {
            UnitDimension.WEIGHT -> {
                if (isMetric) Pair(BigDecimal("100"), UnitOfMeasure.GRAM)
                else Pair(BigDecimal.ONE, UnitOfMeasure.POUND)
            }
            UnitDimension.VOLUME -> {
                if (isMetric) Pair(BigDecimal("100"), UnitOfMeasure.MILLILITER)
                else Pair(BigDecimal.ONE, UnitOfMeasure.FLUID_OUNCE)
            }
            UnitDimension.COUNT -> Pair(BigDecimal.ONE, UnitOfMeasure.PIECE)
        }
    }
}
