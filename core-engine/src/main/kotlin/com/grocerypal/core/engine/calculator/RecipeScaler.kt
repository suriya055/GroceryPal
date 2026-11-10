package com.grocerypal.core.engine.calculator

import com.grocerypal.core.engine.model.UnitOfMeasure
import java.math.BigDecimal
import java.math.RoundingMode

data class ScaledIngredient(
    val exactQuantity: BigDecimal,
    val purchasableQuantity: BigDecimal,
    val isCountable: Boolean
)

object RecipeScaler {

    private const val CALC_SCALE = 4
    private val ROUNDING = RoundingMode.HALF_UP

    /**
     * Determines whether a unit is discrete/countable (cannot be bought or counted fractionally in retail,
     * e.g. eggs, pieces, packs, bunches).
     */
    fun isCountableUnit(unit: UnitOfMeasure): Boolean {
        return unit.dimension == com.grocerypal.core.engine.model.UnitDimension.COUNT
    }

    /**
     * Scales an ingredient quantity from [baseServings] to [targetServings].
     *
     * Rule for Continuous Units (e.g. Grams, Millilitres, Kilograms):
     * - The scaled quantity is computed exactly to 4 decimal places with [RoundingMode.HALF_UP],
     *   stripping trailing zeros.
     *
     * Rule for Countable/Discrete Units (e.g. Eggs, Pieces, Cans):
     * - [exactQuantity] is the exact mathematical proportion (e.g. 4.5 eggs, 0.25 piece).
     * - [purchasableQuantity] is rounded UP to the next whole integer ([RoundingMode.CEILING]),
     *   because retail purchases require discrete whole units (e.g. 5 eggs, 1 piece).
     * - The UI presents the exact scaled requirement alongside the rounded purchase count when they differ.
     */
    fun scaleIngredient(
        quantity: BigDecimal,
        unit: UnitOfMeasure,
        baseServings: Int,
        targetServings: Int
    ): ScaledIngredient {
        require(quantity >= BigDecimal.ZERO) { "Quantity cannot be negative: $quantity" }
        require(baseServings > 0) { "Base servings must be positive: $baseServings" }
        require(targetServings > 0) { "Target servings must be positive: $targetServings" }

        val exact = scaleQuantity(quantity, baseServings, targetServings)
        val countable = isCountableUnit(unit)

        val purchasable = if (countable && exact > BigDecimal.ZERO) {
            exact.setScale(0, RoundingMode.CEILING)
        } else {
            exact
        }

        return ScaledIngredient(
            exactQuantity = exact,
            purchasableQuantity = purchasable,
            isCountable = countable
        )
    }

    fun scaleQuantity(
        quantity: BigDecimal,
        baseServings: Int,
        targetServings: Int
    ): BigDecimal {
        require(quantity >= BigDecimal.ZERO) { "Quantity cannot be negative: $quantity" }
        require(baseServings > 0) { "Base servings must be positive: $baseServings" }
        require(targetServings > 0) { "Target servings must be positive: $targetServings" }

        if (baseServings == targetServings || quantity.compareTo(BigDecimal.ZERO) == 0) {
            val stripped = quantity.stripTrailingZeros()
            return if (stripped.scale() < 0) stripped.setScale(0) else stripped
        }

        val targetBd = BigDecimal.valueOf(targetServings.toLong())
        val baseBd = BigDecimal.valueOf(baseServings.toLong())

        val scaled = quantity.multiply(targetBd).divide(baseBd, CALC_SCALE, ROUNDING)
        val stripped = scaled.stripTrailingZeros()
        return if (stripped.scale() < 0) stripped.setScale(0) else stripped
    }
}
