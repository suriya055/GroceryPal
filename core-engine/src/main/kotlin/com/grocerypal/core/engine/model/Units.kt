package com.grocerypal.core.engine.model

/**
 * Physical dimension category for units.
 */
enum class UnitDimension {
    WEIGHT,
    VOLUME,
    COUNT
}

/**
 * Standard units of measure supported by GroceryPal.
 */
enum class UnitOfMeasure(
    val symbol: String,
    val displayName: String,
    val dimension: UnitDimension,
    val isMetric: Boolean
) {
    // Weight units
    GRAM("g", "Gram", UnitDimension.WEIGHT, isMetric = true),
    KILOGRAM("kg", "Kilogram", UnitDimension.WEIGHT, isMetric = true),
    OUNCE("oz", "Ounce", UnitDimension.WEIGHT, isMetric = false),
    POUND("lb", "Pound", UnitDimension.WEIGHT, isMetric = false),

    // Volume units
    MILLILITER("ml", "Milliliter", UnitDimension.VOLUME, isMetric = true),
    LITER("L", "Liter", UnitDimension.VOLUME, isMetric = true),
    FLUID_OUNCE("fl oz", "Fluid Ounce", UnitDimension.VOLUME, isMetric = false),
    GALLON("gal", "Gallon", UnitDimension.VOLUME, isMetric = false),

    // Discrete items
    PIECE("pc", "Piece", UnitDimension.COUNT, isMetric = false),
    PACK("pk", "Pack", UnitDimension.COUNT, isMetric = false),
    BUNCH("bn", "Bunch", UnitDimension.COUNT, isMetric = false);

    companion object {
        fun fromSymbol(symbol: String): UnitOfMeasure {
            return entries.firstOrNull {
                it.symbol.equals(symbol.trim(), ignoreCase = true) ||
                        it.name.equals(symbol.trim(), ignoreCase = true)
            } ?: PIECE
        }
    }
}
