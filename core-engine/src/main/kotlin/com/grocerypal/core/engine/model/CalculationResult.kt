package com.grocerypal.core.engine.model

import java.math.BigDecimal

/**
 * Result of calculating a single line item.
 */
data class LineItemCalculation(
    val itemId: String,
    val isPriceMissing: Boolean,
    val convertedQuantityInPricingUnit: BigDecimal,
    val grossLinePrice: Money?,
    val discountAmount: Money,
    val netBeforeTax: Money?,
    val taxAmount: Money,
    val lineTotal: Money?,
    val effectivePricePerStandardUnit: Money?,
    val unroundedTaxAmount: BigDecimal = BigDecimal.ZERO
)

/**
 * Budget alert thresholds.
 */
enum class BudgetAlertLevel {
    /**
     * Spent is strictly below 80% of budget.
     */
    SAFE,

    /**
     * Spent is at or above 80% but strictly below 100% of budget.
     */
    WARNING_80,

    /**
     * Spent has reached or exceeded 100% of budget.
     */
    EXCEEDED_100
}

/**
 * Budget evaluation status.
 */
data class BudgetStatus(
    val budget: Money,
    val spent: Money,
    val remaining: Money,
    val percentUsed: BigDecimal,
    val alertLevel: BudgetAlertLevel
)

/**
 * Spending breakdown per category.
 */
data class CategoryShare(
    val categoryName: String,
    val totalAmount: Money,
    val percentageOfTotal: BigDecimal
)

/**
 * Bill split allocation for a single participant.
 */
data class ParticipantShare(
    val participantIndex: Int,
    val shareAmount: Money
)

/**
 * Result of bill splitting among N people.
 */
data class BillSplitResult(
    val totalAmount: Money,
    val participantCount: Int,
    val baseSharePerPerson: Money,
    val participantShares: List<ParticipantShare>,
    val remainderMinorUnits: Int
)

/**
 * Aggregate summary calculation for an entire shopping list.
 */
data class ListCalculationSummary(
    val subtotal: Money,
    val totalDiscounts: Money,
    val taxTotal: Money,
    val grandTotal: Money,
    val estimatedTotal: Money,
    val actualTotal: Money,
    val remainingTotal: Money,
    val priceMissingCount: Int,
    val categoryShares: Map<String, CategoryShare>,
    val budgetStatus: BudgetStatus?,
    val lineCalculations: List<LineItemCalculation>
)
