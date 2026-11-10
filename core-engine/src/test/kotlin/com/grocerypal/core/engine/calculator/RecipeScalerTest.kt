package com.grocerypal.core.engine.calculator

import com.grocerypal.core.engine.model.UnitOfMeasure
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class RecipeScalerTest {

    @Test
    fun testScaleRecipeServingsExactMath() {
        // Base: 4 servings, Target: 6 servings (1.5x scale)
        // 500 g flour -> 750 g
        val flourScaled = RecipeScaler.scaleQuantity(
            quantity = BigDecimal("500"),
            baseServings = 4,
            targetServings = 6
        )
        assertEquals(BigDecimal("750"), flourScaled)

        // 2 eggs -> 3 eggs
        val eggsScaled = RecipeScaler.scaleQuantity(
            quantity = BigDecimal("2"),
            baseServings = 4,
            targetServings = 6
        )
        assertEquals(BigDecimal("3"), eggsScaled)

        // 1.5 L milk -> 2.25 L
        val milkScaled = RecipeScaler.scaleQuantity(
            quantity = BigDecimal("1.5"),
            baseServings = 4,
            targetServings = 6
        )
        assertEquals(BigDecimal("2.25"), milkScaled)
    }

    @Test
    fun testScaleDownServingsExactMath() {
        // Base: 4 servings, Target: 2 servings (0.5x scale)
        // 350 g sugar -> 175 g
        val sugarScaled = RecipeScaler.scaleQuantity(
            quantity = BigDecimal("350"),
            baseServings = 4,
            targetServings = 2
        )
        assertEquals(BigDecimal("175"), sugarScaled)
    }

    @Test
    fun testSameServingsReturnsExactQuantity() {
        val qty = BigDecimal("1.375")
        val scaled = RecipeScaler.scaleQuantity(
            quantity = qty,
            baseServings = 4,
            targetServings = 4
        )
        assertEquals(qty, scaled)
    }

    @Test
    fun testCountableUnitsRule_EggsAndPiecesRoundUpForPurchasing() {
        // 1. "3 eggs from 4 to 6 servings":
        // 3 * (6 / 4) = 3 * 1.5 = 4.5
        // Exact: 4.5 eggs. Countable -> round up to next whole egg = 5 eggs.
        val scaled3Eggs = RecipeScaler.scaleIngredient(
            quantity = BigDecimal("3"),
            unit = UnitOfMeasure.PIECE,
            baseServings = 4,
            targetServings = 6
        )
        assertTrue(scaled3Eggs.isCountable)
        assertEquals(BigDecimal("4.5"), scaled3Eggs.exactQuantity)
        assertEquals(BigDecimal("5"), scaled3Eggs.purchasableQuantity)

        // 2. "1 egg from 4 to 1 serving":
        // 1 * (1 / 4) = 0.25
        // Exact: 0.25 egg. Countable -> round up to 1 egg.
        val scaled1Egg = RecipeScaler.scaleIngredient(
            quantity = BigDecimal("1"),
            unit = UnitOfMeasure.PIECE,
            baseServings = 4,
            targetServings = 1
        )
        assertTrue(scaled1Egg.isCountable)
        assertEquals(BigDecimal("0.25"), scaled1Egg.exactQuantity)
        assertEquals(BigDecimal("1"), scaled1Egg.purchasableQuantity)

        // 3. "250 g from 4 to 3 servings":
        // 250 * (3 / 4) = 250 * 0.75 = 187.5 g
        // Continuous unit -> exact = purchasable = 187.5 g.
        val scaledFlour = RecipeScaler.scaleIngredient(
            quantity = BigDecimal("250"),
            unit = UnitOfMeasure.GRAM,
            baseServings = 4,
            targetServings = 3
        )
        assertEquals(false, scaledFlour.isCountable)
        assertEquals(BigDecimal("187.5"), scaledFlour.exactQuantity)
        assertEquals(BigDecimal("187.5"), scaledFlour.purchasableQuantity)
    }
}
