package com.grocerypal.core.engine.calculator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BarcodeValidatorTest {

    @Test
    fun testValidEan13() {
        val result = BarcodeValidator.validate("4006381333931")
        assertTrue("Valid EAN-13 must pass validation", result.isValid)
        assertEquals(BarcodeType.EAN_13, result.type)
        assertEquals("4006381333931", result.sanitizedCode)
        assertNull(result.errorMessage)
    }

    @Test
    fun testInvalidEan13CheckDigit() {
        // Last digit modified from 1 to 2
        val result = BarcodeValidator.validate("4006381333932")
        assertFalse("Invalid check digit must fail validation", result.isValid)
        assertEquals(BarcodeType.EAN_13, result.type)
        assertEquals("Invalid EAN-13 check digit", result.errorMessage)
    }

    @Test
    fun testValidUpcA() {
        val result = BarcodeValidator.validate("012345678905")
        assertTrue("Valid UPC-A must pass validation", result.isValid)
        assertEquals(BarcodeType.UPC_A, result.type)
        assertEquals("012345678905", result.sanitizedCode)
        assertNull(result.errorMessage)
    }

    @Test
    fun testInvalidUpcACheckDigit() {
        // Last digit modified from 5 to 6
        val result = BarcodeValidator.validate("012345678906")
        assertFalse("Invalid UPC-A check digit must fail validation", result.isValid)
        assertEquals(BarcodeType.UPC_A, result.type)
        assertEquals("Invalid UPC-A check digit", result.errorMessage)
    }

    @Test
    fun testValidEan8() {
        val result = BarcodeValidator.validate("73513537")
        assertTrue("Valid EAN-8 must pass validation", result.isValid)
        assertEquals(BarcodeType.EAN_8, result.type)
        assertEquals("73513537", result.sanitizedCode)
        assertNull(result.errorMessage)
    }

    @Test
    fun testInvalidEan8CheckDigit() {
        val result = BarcodeValidator.validate("73513530")
        assertFalse("Invalid EAN-8 check digit must fail", result.isValid)
        assertEquals(BarcodeType.EAN_8, result.type)
        assertEquals("Invalid EAN-8 check digit", result.errorMessage)
    }

    @Test
    fun testCode128Alphanumeric() {
        val result = BarcodeValidator.validate("PROD-ABC-987")
        assertTrue("Alphanumeric Code-128 barcode must be accepted", result.isValid)
        assertEquals(BarcodeType.CODE_128, result.type)
        assertEquals("PROD-ABC-987", result.sanitizedCode)
    }

    @Test
    fun testEmptyAndMalformedBarcodes() {
        val emptyResult = BarcodeValidator.validate("   ")
        assertFalse(emptyResult.isValid)
        assertEquals("Barcode cannot be empty", emptyResult.errorMessage)

        val invalidChars = BarcodeValidator.validate("12345\u0000abc")
        assertFalse(invalidChars.isValid)
    }
}
