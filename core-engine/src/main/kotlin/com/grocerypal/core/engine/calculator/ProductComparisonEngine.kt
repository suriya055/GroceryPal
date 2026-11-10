package com.grocerypal.core.engine.calculator

import com.grocerypal.core.engine.converter.UnitConverter
import com.grocerypal.core.engine.model.Money
import com.grocerypal.core.engine.model.UnitDimension
import com.grocerypal.core.engine.model.UnitOfMeasure
import java.math.BigDecimal
import java.math.RoundingMode

class IncompatibleUnitDimensionException(message: String) : IllegalArgumentException(message)

data class ProductCandidate(
    val id: String,
    val name: String,
    val quantity: BigDecimal,
    val unit: UnitOfMeasure,
    val price: Money
) {
    init {
        require(quantity > BigDecimal.ZERO) { "Product quantity must be strictly > 0, got $quantity" }
        require(price.amount >= BigDecimal.ZERO) { "Product price cannot be negative, got ${price.amount}" }
    }
}

data class NormalizedProductResult(
    val candidate: ProductCandidate,
    val normalizedUnitPrice: Money,
    val standardBaselineQuantity: BigDecimal,
    val standardBaselineUnit: UnitOfMeasure,
    val isCheapest: Boolean,
    val differenceVsCheapest: Money,
    val percentageMoreExpensive: BigDecimal
)

data class ComparisonResult(
    val dimension: UnitDimension,
    val standardUnit: UnitOfMeasure,
    val standardQuantity: BigDecimal,
    val cheapestProductId: String,
    val products: List<NormalizedProductResult>
)

object ProductComparisonEngine {

    private const val CALC_SCALE = 6
    private val ROUNDING = RoundingMode.HALF_UP
    private val HUNDRED = BigDecimal("100")

    fun compare(
        candidates: List<ProductCandidate>,
        isMetric: Boolean = true
    ): ComparisonResult {
        require(candidates.size in 2..5) {
            "Comparison requires between 2 and 5 products, got: ${candidates.size}"
        }

        // Verify currency consistency
        val currency = candidates.first().price.currencyCode
        candidates.forEach { c ->
            require(c.price.currencyCode == currency) {
                "Cannot compare products with mismatched currencies: $currency vs ${c.price.currencyCode}"
            }
        }

        // Verify dimension consistency
        val targetDimension = candidates.first().unit.dimension
        for (c in candidates) {
            if (c.unit.dimension != targetDimension) {
                throw IncompatibleUnitDimensionException(
                    "Cannot compare products across incompatible unit dimensions: " +
                            "'${candidates.first().name}' is $targetDimension (${candidates.first().unit.symbol}) while " +
                            "'${c.name}' is ${c.unit.dimension} (${c.unit.symbol})."
                )
            }
        }

        // Determine standard baseline unit for comparison (e.g. 100g, 100ml, or 1 piece)
        val (stdQty, stdUnit) = UnitConverter.getStandardBaseUnit(targetDimension, isMetric)

        // Calculate normalized unit price for each product
        val normalizedPrices = candidates.map { candidate ->
            val convertedQty = UnitConverter.convert(
                quantity = candidate.quantity,
                sourceUnit = candidate.unit,
                targetUnit = stdUnit,
                scale = CALC_SCALE
            )
            // price per standard unit = (price / convertedQty) * stdQty
            val pricePerSingleUnit = candidate.price / convertedQty
            val normPrice = (pricePerSingleUnit * stdQty).roundToDisplay()
            Pair(candidate, normPrice)
        }

        // Find the cheapest product
        val cheapestPair = normalizedPrices.minByOrNull { it.second.amount }!!
        val cheapestId = cheapestPair.first.id
        val cheapestPrice = cheapestPair.second

        val results = normalizedPrices.map { (candidate, normPrice) ->
            val isCheapest = candidate.id == cheapestId
            val diff = (normPrice - cheapestPrice).roundToDisplay()
            val pctMoreExpensive = if (cheapestPrice.amount > BigDecimal.ZERO && !isCheapest) {
                diff.amount.divide(cheapestPrice.amount, CALC_SCALE, ROUNDING)
                    .multiply(HUNDRED)
                    .setScale(2, ROUNDING)
            } else {
                BigDecimal.ZERO.setScale(2, ROUNDING)
            }

            NormalizedProductResult(
                candidate = candidate,
                normalizedUnitPrice = normPrice,
                standardBaselineQuantity = stdQty,
                standardBaselineUnit = stdUnit,
                isCheapest = isCheapest,
                differenceVsCheapest = diff,
                percentageMoreExpensive = pctMoreExpensive
            )
        }

        return ComparisonResult(
            dimension = targetDimension,
            standardUnit = stdUnit,
            standardQuantity = stdQty,
            cheapestProductId = cheapestId,
            products = results
        )
    }
}
