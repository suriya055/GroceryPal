package com.grocerypal.core.engine.calculator

enum class BarcodeType {
    EAN_13,
    UPC_A,
    EAN_8,
    CODE_128,
    UNKNOWN
}

data class BarcodeValidationResult(
    val isValid: Boolean,
    val type: BarcodeType,
    val rawCode: String,
    val sanitizedCode: String,
    val errorMessage: String? = null
)

/**
 * Pure Kotlin validator for standard retail product barcodes.
 *
 * Symbology Validation Specifications:
 * 1. EAN-13 (13 digits):
 *    - Validates strictly 13 numeric decimal digits.
 *    - Validates 13th digit against the GS1 Modulo-10 check digit algorithm
 *      (digits 1..12 weighted with alternating 1 and 3 multipliers).
 * 2. UPC-A (12 digits):
 *    - Validates strictly 12 numeric decimal digits.
 *    - Validates 12th digit against the GS1 Modulo-10 check digit algorithm
 *      (digits 1..11 weighted with alternating 3 and 1 multipliers).
 * 3. EAN-8 (8 digits):
 *    - Validates strictly 8 numeric decimal digits.
 *    - Validates 8th digit against the GS1 Modulo-10 check digit algorithm
 *      (digits 1..7 weighted with alternating 3 and 1 multipliers).
 * 4. Code-128:
 *    - Validates alphanumeric payload length (1..80 characters) and printable ASCII range (ASCII 32 to 126).
 *    - NOTE: Code-128 internal modulo-103 check characters are validated optically by the barcode scanner
 *      hardware / decoding engine (such as Google ML Kit) and are stripped from the decoded payload string.
 *      Therefore, this payload validator does NOT calculate or validate a check digit for Code-128.
 */
object BarcodeValidator {

    fun validate(rawCode: String): BarcodeValidationResult {
        val trimmed = rawCode.trim()
        if (trimmed.isBlank()) {
            return BarcodeValidationResult(
                isValid = false,
                type = BarcodeType.UNKNOWN,
                rawCode = rawCode,
                sanitizedCode = "",
                errorMessage = "Barcode cannot be empty"
            )
        }

        // Only digits for EAN / UPC
        val isAllDigits = trimmed.all { it.isDigit() }

        if (isAllDigits) {
            when (trimmed.length) {
                13 -> {
                    val isValid = validateEan13CheckDigit(trimmed)
                    return BarcodeValidationResult(
                        isValid = isValid,
                        type = BarcodeType.EAN_13,
                        rawCode = rawCode,
                        sanitizedCode = trimmed,
                        errorMessage = if (!isValid) "Invalid EAN-13 check digit" else null
                    )
                }
                12 -> {
                    val isValid = validateUpcACheckDigit(trimmed)
                    return BarcodeValidationResult(
                        isValid = isValid,
                        type = BarcodeType.UPC_A,
                        rawCode = rawCode,
                        sanitizedCode = trimmed,
                        errorMessage = if (!isValid) "Invalid UPC-A check digit" else null
                    )
                }
                8 -> {
                    val isValid = validateEan8CheckDigit(trimmed)
                    return BarcodeValidationResult(
                        isValid = isValid,
                        type = BarcodeType.EAN_8,
                        rawCode = rawCode,
                        sanitizedCode = trimmed,
                        errorMessage = if (!isValid) "Invalid EAN-8 check digit" else null
                    )
                }
            }
        }

        // Code-128 alphanumeric payload: Validates 1..80 printable ASCII characters.
        // Internal modulo-103 check character is verified by ML Kit at scan time and omitted from payload.
        if (trimmed.length in 1..80 && trimmed.all { it.code in 32..126 }) {
            return BarcodeValidationResult(
                isValid = true,
                type = BarcodeType.CODE_128,
                rawCode = rawCode,
                sanitizedCode = trimmed
            )
        }

        return BarcodeValidationResult(
            isValid = false,
            type = BarcodeType.UNKNOWN,
            rawCode = rawCode,
            sanitizedCode = trimmed,
            errorMessage = "Unsupported barcode format or invalid length"
        )
    }

    /**
     * EAN-13 check digit:
     * Digits 1..12: odd indices (1-based: 1, 3, 5, 7, 9, 11) have weight 1.
     * Even indices (2, 4, 6, 8, 10, 12) have weight 3.
     * Check digit = (10 - (sum % 10)) % 10
     */
    fun validateEan13CheckDigit(digits: String): Boolean {
        if (digits.length != 13 || !digits.all { it.isDigit() }) return false
        var sum = 0
        for (i in 0 until 12) {
            val d = digits[i] - '0'
            sum += if (i % 2 == 0) d else d * 3
        }
        val expectedCheck = (10 - (sum % 10)) % 10
        val actualCheck = digits[12] - '0'
        return expectedCheck == actualCheck
    }

    /**
     * UPC-A check digit:
     * Digits 1..11: odd indices (0, 2, 4, 6, 8, 10 in 0-based) have weight 3.
     * Even indices (1, 3, 5, 7, 9 in 0-based) have weight 1.
     * Check digit = (10 - (sum % 10)) % 10
     */
    fun validateUpcACheckDigit(digits: String): Boolean {
        if (digits.length != 12 || !digits.all { it.isDigit() }) return false
        var sum = 0
        for (i in 0 until 11) {
            val d = digits[i] - '0'
            sum += if (i % 2 == 0) d * 3 else d
        }
        val expectedCheck = (10 - (sum % 10)) % 10
        val actualCheck = digits[11] - '0'
        return expectedCheck == actualCheck
    }

    /**
     * EAN-8 check digit:
     * Digits 1..7: odd indices (0, 2, 4, 6 in 0-based) have weight 3.
     * Even indices (1, 3, 5 in 0-based) have weight 1.
     * Check digit = (10 - (sum % 10)) % 10
     */
    fun validateEan8CheckDigit(digits: String): Boolean {
        if (digits.length != 8 || !digits.all { it.isDigit() }) return false
        var sum = 0
        for (i in 0 until 7) {
            val d = digits[i] - '0'
            sum += if (i % 2 == 0) d * 3 else d
        }
        val expectedCheck = (10 - (sum % 10)) % 10
        val actualCheck = digits[7] - '0'
        return expectedCheck == actualCheck
    }
}
