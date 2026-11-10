package com.grocerypal.core.engine.calculator

import com.grocerypal.core.engine.converter.UnitConverter
import com.grocerypal.core.engine.model.UnitOfMeasure
import java.math.BigDecimal
import java.math.RoundingMode

data class IngredientRequirement(
    val name: String,
    val quantity: BigDecimal,
    val unit: UnitOfMeasure,
    val categoryId: String = "cat_pantry",
    val categoryName: String = "Pantry"
)

data class ExistingItemSnapshot(
    val id: String,
    val name: String,
    val quantity: BigDecimal,
    val unit: UnitOfMeasure
)

data class PantryItemSnapshot(
    val id: String,
    val name: String,
    val quantity: BigDecimal,
    val unit: UnitOfMeasure
)

data class MergedListItemResult(
    val existingItemId: String?, // null if this should be inserted as new
    val name: String,
    val finalQuantity: BigDecimal,
    val unit: UnitOfMeasure,
    val categoryId: String,
    val categoryName: String
)

object RecipeIngredientMerger {

    private const val CALC_SCALE = 4
    private val ROUNDING = RoundingMode.HALF_UP

    private fun normalizeScale(bd: BigDecimal): BigDecimal {
        val stripped = bd.stripTrailingZeros()
        return if (stripped.scale() < 0) stripped.setScale(0) else stripped
    }

    /**
     * Consolidates ingredient requirements against current pantry inventory (optional)
     * and existing shopping list items.
     *
     * 1. Aggregates multiple occurrences of the same ingredient across recipes.
     * 2. If [skipPantryItems] is true, checks available pantry stock:
     *    - If pantry quantity >= needed quantity: skips the ingredient entirely.
     *    - If 0 < pantry quantity < needed quantity: subtracts pantry stock and adds remainder.
     * 3. Checks existing shopping list items:
     *    - If item already in list with matching unit dimension: merges quantities (converting to target unit).
     *    - If item not in list: creates a new item requirement.
     */
    fun mergeIngredients(
        ingredients: List<IngredientRequirement>,
        existingListItems: List<ExistingItemSnapshot>,
        pantryItems: List<PantryItemSnapshot> = emptyList(),
        skipPantryItems: Boolean = false
    ): List<MergedListItemResult> {
        // Step 1: Consolidate identical ingredients in requirements
        val consolidatedRequirements = mutableListOf<IngredientRequirement>()
        for (ing in ingredients) {
            val key = ing.name.trim().lowercase()
            val existingIdx = consolidatedRequirements.indexOfFirst {
                it.name.trim().lowercase() == key && it.unit.dimension == ing.unit.dimension
            }
            if (existingIdx >= 0) {
                val existing = consolidatedRequirements[existingIdx]
                val convertedIngQty = UnitConverter.convert(ing.quantity, ing.unit, existing.unit, scale = CALC_SCALE)
                val newQty = normalizeScale(existing.quantity + convertedIngQty)
                consolidatedRequirements[existingIdx] = existing.copy(quantity = newQty)
            } else {
                consolidatedRequirements.add(ing.copy(name = ing.name.trim(), quantity = normalizeScale(ing.quantity)))
            }
        }

        // Step 2: Deduct pantry items if enabled
        val netRequirements = mutableListOf<IngredientRequirement>()
        for (req in consolidatedRequirements) {
            var neededQty = req.quantity
            if (skipPantryItems) {
                val matchingPantry = pantryItems.firstOrNull {
                    it.name.trim().equals(req.name, ignoreCase = true) &&
                    it.unit.dimension == req.unit.dimension
                }
                if (matchingPantry != null && matchingPantry.quantity > BigDecimal.ZERO) {
                    val convertedPantryQty = UnitConverter.convert(matchingPantry.quantity, matchingPantry.unit, req.unit, scale = CALC_SCALE)
                    neededQty = if (convertedPantryQty >= neededQty) {
                        BigDecimal.ZERO
                    } else {
                        normalizeScale(neededQty.subtract(convertedPantryQty))
                    }
                }
            }

            if (neededQty > BigDecimal.ZERO) {
                netRequirements.add(req.copy(quantity = neededQty))
            }
        }

        // Step 3: Merge with existing shopping list items
        val result = mutableListOf<MergedListItemResult>()
        for (req in netRequirements) {
            val matchingExisting = existingListItems.firstOrNull {
                it.name.trim().equals(req.name, ignoreCase = true) &&
                it.unit.dimension == req.unit.dimension
            }

            if (matchingExisting != null) {
                // Merge into existing item in the existing item's unit
                val convertedReqQty = UnitConverter.convert(req.quantity, req.unit, matchingExisting.unit, scale = CALC_SCALE)
                val finalQty = normalizeScale(matchingExisting.quantity + convertedReqQty)
                result.add(
                    MergedListItemResult(
                        existingItemId = matchingExisting.id,
                        name = matchingExisting.name,
                        finalQuantity = finalQty,
                        unit = matchingExisting.unit,
                        categoryId = req.categoryId,
                        categoryName = req.categoryName
                    )
                )
            } else {
                result.add(
                    MergedListItemResult(
                        existingItemId = null,
                        name = req.name,
                        finalQuantity = req.quantity,
                        unit = req.unit,
                        categoryId = req.categoryId,
                        categoryName = req.categoryName
                    )
                )
            }
        }

        return result
    }
}
