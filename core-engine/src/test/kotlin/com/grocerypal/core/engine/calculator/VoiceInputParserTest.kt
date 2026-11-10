package com.grocerypal.core.engine.calculator

import com.grocerypal.core.engine.model.UnitOfMeasure
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class VoiceInputParserTest {

    @Test
    fun testParse_CommaAndConjunctionSeparatedList() {
        // Voice phrase: "2 kilos of apples, 500 grams of flour, and three packs of pasta"
        // Expected:
        // 1. Apples: quantity 2 kg
        // 2. Flour: quantity 500 g
        // 3. Pasta: quantity 3 pk
        val transcript = "2 kilos of apples, 500 grams of flour, and three packs of pasta"
        val items = VoiceInputParser.parse(transcript)

        assertEquals(3, items.size)

        assertEquals("Apples", items[0].name)
        assertEquals(0, BigDecimal("2").compareTo(items[0].quantity))
        assertEquals(UnitOfMeasure.KILOGRAM, items[0].unit)

        assertEquals("Flour", items[1].name)
        assertEquals(0, BigDecimal("500").compareTo(items[1].quantity))
        assertEquals(UnitOfMeasure.GRAM, items[1].unit)

        assertEquals("Pasta", items[2].name)
        assertEquals(0, BigDecimal("3").compareTo(items[2].quantity))
        assertEquals(UnitOfMeasure.PACK, items[2].unit)
    }

    @Test
    fun testParse_SpecialNumberPhrases() {
        // Special voice phrases:
        // "dozen eggs" -> 12 pc Eggs
        // "half a dozen oranges" -> 6 pc Oranges
        // "half a kilo of sugar" -> 0.5 kg Sugar
        // "quarter kilo of cheese" -> 0.25 kg Cheese
        val transcript = "dozen eggs, half a dozen oranges, half a kilo of sugar, and quarter kilo of cheese"
        val items = VoiceInputParser.parse(transcript)

        assertEquals(4, items.size)

        assertEquals("Eggs", items[0].name)
        assertEquals(0, BigDecimal("12").compareTo(items[0].quantity))
        assertEquals(UnitOfMeasure.PIECE, items[0].unit)

        assertEquals("Oranges", items[1].name)
        assertEquals(0, BigDecimal("6").compareTo(items[1].quantity))
        assertEquals(UnitOfMeasure.PIECE, items[1].unit)

        assertEquals("Sugar", items[2].name)
        assertEquals(0, BigDecimal("0.5").compareTo(items[2].quantity))
        assertEquals(UnitOfMeasure.KILOGRAM, items[2].unit)

        assertEquals("Cheese", items[3].name)
        assertEquals(0, BigDecimal("0.25").compareTo(items[3].quantity))
        assertEquals(UnitOfMeasure.KILOGRAM, items[3].unit)
    }

    @Test
    fun testParse_SimpleItemsWithoutExplicitQuantityDefaultToOnePiece() {
        // Voice phrase: "milk, bread, butter"
        // Expected:
        // Each has quantity = 1, unit = PIECE
        val transcript = "milk, bread, butter"
        val items = VoiceInputParser.parse(transcript)

        assertEquals(3, items.size)

        assertEquals("Milk", items[0].name)
        assertEquals(0, BigDecimal.ONE.compareTo(items[0].quantity))
        assertEquals(UnitOfMeasure.PIECE, items[0].unit)

        assertEquals("Bread", items[1].name)
        assertEquals(0, BigDecimal.ONE.compareTo(items[1].quantity))
        assertEquals(UnitOfMeasure.PIECE, items[1].unit)

        assertEquals("Butter", items[2].name)
        assertEquals(0, BigDecimal.ONE.compareTo(items[2].quantity))
        assertEquals(UnitOfMeasure.PIECE, items[2].unit)
    }

    @Test
    fun testParse_CompoundNounWithAndNotSplitWhenPrefixedWithQuantity() {
        // "1 pack of macaroni and cheese"
        // Should NOT split on "and" because "cheese" has no quantity and original starts with "1 pack of"
        val transcript = "1 pack of macaroni and cheese"
        val items = VoiceInputParser.parse(transcript)

        assertEquals(1, items.size)
        assertEquals("Macaroni And Cheese", items[0].name)
        assertEquals(0, BigDecimal.ONE.compareTo(items[0].quantity))
        assertEquals(UnitOfMeasure.PACK, items[0].unit)
    }

    @Test
    fun testParse_SuffixQuantityAndUnit() {
        // Spoken as "Apples 2 kg"
        val transcript = "Apples 2 kg"
        val items = VoiceInputParser.parse(transcript)

        assertEquals(1, items.size)
        assertEquals("Apples", items[0].name)
        assertEquals(0, BigDecimal("2").compareTo(items[0].quantity))
        assertEquals(UnitOfMeasure.KILOGRAM, items[0].unit)
    }

    @Test
    fun testParse_LiquidVolumesAndBottles() {
        // "1.5 l olive oil, 2 bottles of water"
        val transcript = "1.5 l olive oil, 2 bottles of water"
        val items = VoiceInputParser.parse(transcript)

        assertEquals(2, items.size)

        assertEquals("Olive Oil", items[0].name)
        assertEquals(0, BigDecimal("1.5").compareTo(items[0].quantity))
        assertEquals(UnitOfMeasure.LITER, items[0].unit)

        assertEquals("Water", items[1].name)
        assertEquals(0, BigDecimal("2").compareTo(items[1].quantity))
        assertEquals(UnitOfMeasure.PIECE, items[1].unit)
    }

    @Test
    fun testParse_BlankInputReturnsEmptyList() {
        assertTrue(VoiceInputParser.parse("").isEmpty())
        assertTrue(VoiceInputParser.parse("   \n\t ").isEmpty())
    }
}
