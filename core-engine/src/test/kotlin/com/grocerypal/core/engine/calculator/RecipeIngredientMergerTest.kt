package com.grocerypal.core.engine.calculator

import com.grocerypal.core.engine.model.UnitOfMeasure
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class RecipeIngredientMergerTest {

    @Test
    fun testConsolidateMultipleRecipeOccurrences() {
        val reqs = listOf(
            IngredientRequirement("Yellow Onions", BigDecimal("500"), UnitOfMeasure.GRAM),
            IngredientRequirement("yellow onions ", BigDecimal("250"), UnitOfMeasure.GRAM),
            IngredientRequirement("Garlic", BigDecimal("3"), UnitOfMeasure.PIECE)
        )

        val merged = RecipeIngredientMerger.mergeIngredients(
            ingredients = reqs,
            existingListItems = emptyList(),
            pantryItems = emptyList(),
            skipPantryItems = false
        )

        assertEquals(2, merged.size)
        val onion = merged.first { it.name.equals("Yellow Onions", ignoreCase = true) }
        assertEquals(BigDecimal("750"), onion.finalQuantity)
        assertEquals(UnitOfMeasure.GRAM, onion.unit)
    }

    @Test
    fun testSkipPantryItemsWhenSufficientStock() {
        val reqs = listOf(
            IngredientRequirement("Large Eggs", BigDecimal("2"), UnitOfMeasure.PIECE),
            IngredientRequirement("Olive Oil", BigDecimal("500"), UnitOfMeasure.MILLILITER)
        )

        val pantry = listOf(
            PantryItemSnapshot("p-eggs", "Large Eggs", BigDecimal("6"), UnitOfMeasure.PIECE), // 6 >= 2 -> Skip!
            PantryItemSnapshot("p-oil", "Olive Oil", BigDecimal("200"), UnitOfMeasure.MILLILITER) // 200 < 500 -> 300 needed!
        )

        val merged = RecipeIngredientMerger.mergeIngredients(
            ingredients = reqs,
            existingListItems = emptyList(),
            pantryItems = pantry,
            skipPantryItems = true
        )

        // Only Olive Oil should remain (Eggs skipped completely)
        assertEquals(1, merged.size)
        val oil = merged[0]
        assertEquals("Olive Oil", oil.name)
        assertEquals(BigDecimal("300"), oil.finalQuantity)
        assertEquals(UnitOfMeasure.MILLILITER, oil.unit)
        assertNull(oil.existingItemId)
    }

    @Test
    fun testMergeWithExistingShoppingListItemExactQuantities() {
        val reqs = listOf(
            IngredientRequirement("Whole Milk", BigDecimal("1.5"), UnitOfMeasure.LITER)
        )

        val existing = listOf(
            ExistingItemSnapshot("item-milk-1", "Whole Milk", BigDecimal("1.0"), UnitOfMeasure.LITER)
        )

        val merged = RecipeIngredientMerger.mergeIngredients(
            ingredients = reqs,
            existingListItems = existing,
            pantryItems = emptyList(),
            skipPantryItems = false
        )

        assertEquals(1, merged.size)
        val milk = merged[0]
        assertEquals("item-milk-1", milk.existingItemId)
        assertEquals("Whole Milk", milk.name)
        assertEquals(BigDecimal("2.5"), milk.finalQuantity)
        assertEquals(UnitOfMeasure.LITER, milk.unit)
    }

    @Test
    fun testMerge500gPlusHalfKgEquals1KgAndIncompatibleUnitsSeparated() {
        // 1. Prove 500 g + 0.5 kg = 1 kg:
        // Existing list has 0.5 kg Wheat Flour.
        // Recipe requirement is 500 g Wheat Flour.
        // Since both have dimension MASS: 500 g = 0.5 kg.
        // 0.5 kg (existing) + 0.5 kg (recipe) = 1 kg total.
        val existingFlour = listOf(
            ExistingItemSnapshot("flour-id", "Wheat Flour", BigDecimal("0.5"), UnitOfMeasure.KILOGRAM)
        )
        val reqFlour = listOf(
            IngredientRequirement("Wheat Flour", BigDecimal("500"), UnitOfMeasure.GRAM)
        )

        val mergedFlour = RecipeIngredientMerger.mergeIngredients(
            ingredients = reqFlour,
            existingListItems = existingFlour
        )

        assertEquals(1, mergedFlour.size)
        assertEquals("flour-id", mergedFlour[0].existingItemId)
        assertEquals(BigDecimal("1"), mergedFlour[0].finalQuantity)
        assertEquals(UnitOfMeasure.KILOGRAM, mergedFlour[0].unit)

        // 2. Prove incompatible units (g vs piece) are kept as separate lines:
        // e.g. "Honey Crisp Apples" 250 g and "Honey Crisp Apples" 2 pieces
        val mixedAppleReqs = listOf(
            IngredientRequirement("Honey Crisp Apples", BigDecimal("250"), UnitOfMeasure.GRAM),
            IngredientRequirement("Honey Crisp Apples", BigDecimal("2"), UnitOfMeasure.PIECE)
        )

        val mergedMixed = RecipeIngredientMerger.mergeIngredients(
            ingredients = mixedAppleReqs,
            existingListItems = emptyList()
        )

        // Both lines MUST be preserved independently; neither merged across dimensions nor dropped!
        assertEquals(2, mergedMixed.size)
        val massItem = mergedMixed.first { it.unit == UnitOfMeasure.GRAM }
        val countItem = mergedMixed.first { it.unit == UnitOfMeasure.PIECE }

        assertEquals(BigDecimal("250"), massItem.finalQuantity)
        assertEquals(BigDecimal("2"), countItem.finalQuantity)
        assertEquals("Honey Crisp Apples", massItem.name)
        assertEquals("Honey Crisp Apples", countItem.name)
    }
}
