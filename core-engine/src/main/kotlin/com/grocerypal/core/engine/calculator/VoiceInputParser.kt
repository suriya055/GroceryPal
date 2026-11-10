package com.grocerypal.core.engine.calculator

import com.grocerypal.core.engine.model.UnitOfMeasure
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

/**
 * Parsed item result from deterministic voice transcript processing.
 * All prices remain null (user input only, no invented prices).
 */
data class ParsedVoiceItem(
    val name: String,
    val quantity: BigDecimal,
    val unit: UnitOfMeasure
)

/**
 * Deterministic parser for spoken grocery list voice inputs.
 *
 * Handles:
 * - Quantities as digits ("2", "1.5", "0.5") and words ("one", "two", "half a kilo", "dozen", "half a dozen").
 * - Standard units (kg, g, l, ml, piece, pack, bunch, etc.).
 * - Delimiters including commas, semicolons, newlines, and conjunctions ("and", "then").
 * - Compound phrases without quantities ("macaroni and cheese" when prefixed by "1 pack of").
 * - Noise words removal ("of", "a", "an", "some").
 */
object VoiceInputParser {

    private val NUMBER_WORDS = mapOf(
        "zero" to BigDecimal.ZERO,
        "one" to BigDecimal.ONE,
        "two" to BigDecimal("2"),
        "three" to BigDecimal("3"),
        "four" to BigDecimal("4"),
        "five" to BigDecimal("5"),
        "six" to BigDecimal("6"),
        "seven" to BigDecimal("7"),
        "eight" to BigDecimal("8"),
        "nine" to BigDecimal("9"),
        "ten" to BigDecimal("10"),
        "eleven" to BigDecimal("11"),
        "twelve" to BigDecimal("12"),
        "thirteen" to BigDecimal("13"),
        "fourteen" to BigDecimal("14"),
        "fifteen" to BigDecimal("15"),
        "sixteen" to BigDecimal("16"),
        "seventeen" to BigDecimal("17"),
        "eighteen" to BigDecimal("18"),
        "nineteen" to BigDecimal("19"),
        "twenty" to BigDecimal("20"),
        "thirty" to BigDecimal("30"),
        "forty" to BigDecimal("40"),
        "fifty" to BigDecimal("50"),
        "hundred" to BigDecimal("100"),
        "half" to BigDecimal("0.5"),
        "quarter" to BigDecimal("0.25")
    )

    private val UNIT_WORDS = mapOf(
        "kg" to UnitOfMeasure.KILOGRAM,
        "kgs" to UnitOfMeasure.KILOGRAM,
        "kilo" to UnitOfMeasure.KILOGRAM,
        "kilos" to UnitOfMeasure.KILOGRAM,
        "kilogram" to UnitOfMeasure.KILOGRAM,
        "kilograms" to UnitOfMeasure.KILOGRAM,

        "g" to UnitOfMeasure.GRAM,
        "gm" to UnitOfMeasure.GRAM,
        "gms" to UnitOfMeasure.GRAM,
        "gram" to UnitOfMeasure.GRAM,
        "grams" to UnitOfMeasure.GRAM,

        "l" to UnitOfMeasure.LITER,
        "lt" to UnitOfMeasure.LITER,
        "ltr" to UnitOfMeasure.LITER,
        "ltrs" to UnitOfMeasure.LITER,
        "liter" to UnitOfMeasure.LITER,
        "liters" to UnitOfMeasure.LITER,
        "litre" to UnitOfMeasure.LITER,
        "litres" to UnitOfMeasure.LITER,

        "ml" to UnitOfMeasure.MILLILITER,
        "mls" to UnitOfMeasure.MILLILITER,
        "milliliter" to UnitOfMeasure.MILLILITER,
        "milliliters" to UnitOfMeasure.MILLILITER,
        "millilitre" to UnitOfMeasure.MILLILITER,
        "millilitres" to UnitOfMeasure.MILLILITER,

        "oz" to UnitOfMeasure.OUNCE,
        "ounce" to UnitOfMeasure.OUNCE,
        "ounces" to UnitOfMeasure.OUNCE,

        "lb" to UnitOfMeasure.POUND,
        "lbs" to UnitOfMeasure.POUND,
        "pound" to UnitOfMeasure.POUND,
        "pounds" to UnitOfMeasure.POUND,

        "pack" to UnitOfMeasure.PACK,
        "packs" to UnitOfMeasure.PACK,
        "packet" to UnitOfMeasure.PACK,
        "packets" to UnitOfMeasure.PACK,
        "pkt" to UnitOfMeasure.PACK,
        "pkts" to UnitOfMeasure.PACK,
        "pk" to UnitOfMeasure.PACK,
        "pkg" to UnitOfMeasure.PACK,

        "bunch" to UnitOfMeasure.BUNCH,
        "bunches" to UnitOfMeasure.BUNCH,
        "bn" to UnitOfMeasure.BUNCH,

        "piece" to UnitOfMeasure.PIECE,
        "pieces" to UnitOfMeasure.PIECE,
        "pc" to UnitOfMeasure.PIECE,
        "pcs" to UnitOfMeasure.PIECE,
        "box" to UnitOfMeasure.PIECE,
        "boxes" to UnitOfMeasure.PIECE,
        "bottle" to UnitOfMeasure.PIECE,
        "bottles" to UnitOfMeasure.PIECE,
        "can" to UnitOfMeasure.PIECE,
        "cans" to UnitOfMeasure.PIECE
    )

    /**
     * Parses a spoken transcript into a list of structured [ParsedVoiceItem]s.
     */
    fun parse(transcript: String): List<ParsedVoiceItem> {
        val raw = transcript.trim()
        if (raw.isBlank()) return emptyList()

        val clauses = splitIntoClauses(raw)
        return clauses.mapNotNull { parseSingleClause(it) }
    }

    private fun splitIntoClauses(input: String): List<String> {
        // Initial split by standard punctuation: commas, semicolons, newlines
        val rawSplits = input.split(Regex("[,;\n]+")).map { it.trim() }.filter { it.isNotBlank() }

        val result = mutableListOf<String>()
        for (split in rawSplits) {
            // Check for " and " or " then "
            val andTokens = split.split(Regex("\\s+(?:and|then)\\s+", RegexOption.IGNORE_CASE))
            if (andTokens.size > 1) {
                // If every part or subsequent part has quantity indicators, or if original didn't start with quantity, split them
                var shouldSplit = true
                for (i in 1 until andTokens.size) {
                    val token = andTokens[i].trim()
                    if (!startsWithQuantityIndicator(token) && startsWithQuantityIndicator(andTokens[0])) {
                        // E.g. "1 pack of macaroni" and "cheese" -> probably "macaroni and cheese"
                        shouldSplit = false
                        break
                    }
                }
                if (shouldSplit) {
                    andTokens.forEach { token ->
                        val trimmed = token.trim()
                        if (trimmed.isNotBlank()) result.add(trimmed)
                    }
                } else {
                    result.add(split)
                }
            } else {
                result.add(split)
            }
        }
        return result
    }

    private fun startsWithQuantityIndicator(text: String): Boolean {
        val lower = text.lowercase(Locale.ROOT).trim()
        if (lower.startsWith("a ") || lower.startsWith("an ")) {
            val afterArticle = lower.substringAfter(" ").trim()
            if (afterArticle.startsWith("dozen") || afterArticle.startsWith("kilo") || 
                afterArticle.startsWith("liter") || afterArticle.startsWith("litre") ||
                afterArticle.startsWith("pack") || afterArticle.startsWith("bottle") ||
                afterArticle.startsWith("can") || afterArticle.startsWith("box")) {
                return true
            }
        }
        val firstWord = lower.split(Regex("\\s+")).firstOrNull() ?: return false
        if (firstWord.toDoubleOrNull() != null) return true
        if (NUMBER_WORDS.containsKey(firstWord)) return true
        if (firstWord == "dozen") return true
        return false
    }

    private fun parseSingleClause(clause: String): ParsedVoiceItem? {
        var text = clause.trim()
        if (text.isBlank()) return null

        // Strip leading conjunctions (e.g. from ", and three packs...")
        text = text.replaceFirst(Regex("^(?:and|then|also)\\s+", RegexOption.IGNORE_CASE), "").trim()
        if (text.isBlank()) return null

        var quantity = BigDecimal.ONE
        var unit = UnitOfMeasure.PIECE
        var quantityFound = false
        var unitFound = false

        var lower = text.lowercase(Locale.ROOT)

        // Check compound special prefixes first
        if (lower.startsWith("half a dozen") || lower.startsWith("half dozen")) {
            quantity = BigDecimal("6")
            unit = UnitOfMeasure.PIECE
            quantityFound = true
            text = text.substring(if (lower.startsWith("half a dozen")) 12 else 10).trim()
        } else if (lower.startsWith("a dozen") || lower.startsWith("one dozen") || lower == "dozen" || lower.startsWith("dozen ")) {
            quantity = BigDecimal("12")
            unit = UnitOfMeasure.PIECE
            quantityFound = true
            val prefixLen = when {
                lower.startsWith("a dozen") -> 7
                lower.startsWith("one dozen") -> 9
                else -> 5
            }
            text = text.substring(prefixLen).trim()
        } else if (lower.startsWith("half a kilo") || lower.startsWith("half kilo")) {
            quantity = BigDecimal("0.5")
            unit = UnitOfMeasure.KILOGRAM
            quantityFound = true
            unitFound = true
            val len = if (lower.startsWith("half a kilo")) 11 else 9
            text = text.substring(len).trim()
        } else if (lower.startsWith("half a liter") || lower.startsWith("half a litre") || lower.startsWith("half liter") || lower.startsWith("half litre")) {
            quantity = BigDecimal("0.5")
            unit = UnitOfMeasure.LITER
            quantityFound = true
            unitFound = true
            val len = when {
                lower.startsWith("half a liter") || lower.startsWith("half a litre") -> 12
                else -> 10
            }
            text = text.substring(len).trim()
        } else if (lower.startsWith("quarter kilo") || lower.startsWith("quarter of a kilo")) {
            quantity = BigDecimal("0.25")
            unit = UnitOfMeasure.KILOGRAM
            quantityFound = true
            unitFound = true
            val len = if (lower.startsWith("quarter kilo")) 12 else 17
            text = text.substring(len).trim()
        }

        // Clean leading "of" or articles if special prefix was stripped
        text = cleanLeadingFillers(text)
        lower = text.lowercase(Locale.ROOT)

        // Parse prefix quantity and unit if not already resolved
        val tokens = text.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return null

        var tokenIndex = 0

        if (!quantityFound) {
            val firstToken = tokens[tokenIndex].lowercase(Locale.ROOT)
            val numericVal = firstToken.toBigDecimalOrNull()
            if (numericVal != null) {
                quantity = numericVal
                quantityFound = true
                tokenIndex++
            } else if (NUMBER_WORDS.containsKey(firstToken)) {
                quantity = NUMBER_WORDS.getValue(firstToken)
                quantityFound = true
                tokenIndex++
            } else if (firstToken == "a" || firstToken == "an") {
                // Check if followed by unit or item
                if (tokens.size > 1) {
                    val nextToken = tokens[1].lowercase(Locale.ROOT)
                    if (UNIT_WORDS.containsKey(nextToken) || nextToken == "dozen" || nextToken == "kilo") {
                        quantity = BigDecimal.ONE
                        quantityFound = true
                        tokenIndex++
                    }
                }
            }
        }

        if (!unitFound && tokenIndex < tokens.size) {
            val potentialUnit = tokens[tokenIndex].lowercase(Locale.ROOT)
            if (UNIT_WORDS.containsKey(potentialUnit)) {
                unit = UNIT_WORDS.getValue(potentialUnit)
                unitFound = true
                tokenIndex++
            }
        }

        val remainingTokens = tokens.subList(tokenIndex, tokens.size).toMutableList()

        // Also check if quantity & unit are at the end: e.g. "Apples 2 kg"
        if (!quantityFound && remainingTokens.size >= 2) {
            val lastToken = remainingTokens.last().lowercase(Locale.ROOT)
            val secondLastToken = remainingTokens[remainingTokens.size - 2].lowercase(Locale.ROOT)
            if (UNIT_WORDS.containsKey(lastToken)) {
                val num = secondLastToken.toBigDecimalOrNull() ?: NUMBER_WORDS[secondLastToken]
                if (num != null) {
                    quantity = num
                    unit = UNIT_WORDS.getValue(lastToken)
                    remainingTokens.removeAt(remainingTokens.size - 1)
                    remainingTokens.removeAt(remainingTokens.size - 1)
                }
            }
        }

        // Clean name
        var rawName = remainingTokens.joinToString(" ")
        rawName = cleanLeadingFillers(rawName)
        if (rawName.isBlank()) return null

        val capitalizedName = capitalizeWords(rawName)

        return ParsedVoiceItem(
            name = capitalizedName,
            quantity = quantity.setScale(3, RoundingMode.HALF_UP).stripTrailingZeros(),
            unit = unit
        )
    }

    private fun cleanLeadingFillers(input: String): String {
        var str = input.trim()
        val fillers = listOf("of a", "of an", "of the", "of", "some", "a", "an")
        for (filler in fillers) {
            val prefix = "$filler "
            if (str.lowercase(Locale.ROOT).startsWith(prefix)) {
                str = str.substring(prefix.length).trim()
            }
        }
        return str
    }

    private fun capitalizeWords(input: String): String {
        return input.split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
            }
    }
}
