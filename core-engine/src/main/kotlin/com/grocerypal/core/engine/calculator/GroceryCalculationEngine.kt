package com.grocerypal.core.engine.calculator

import com.grocerypal.core.engine.converter.UnitConverter
import com.grocerypal.core.engine.model.BillSplitResult
import com.grocerypal.core.engine.model.BudgetAlertLevel
import com.grocerypal.core.engine.model.BudgetStatus
import com.grocerypal.core.engine.model.CategoryShare
import com.grocerypal.core.engine.model.DiscountRule
import com.grocerypal.core.engine.model.EngineItem
import com.grocerypal.core.engine.model.LineItemCalculation
import com.grocerypal.core.engine.model.ListCalculationSummary
import com.grocerypal.core.engine.model.Money
import com.grocerypal.core.engine.model.ParticipantShare
import com.grocerypal.core.engine.model.TaxMode
import com.grocerypal.core.engine.model.TaxRoundingStrategy
import com.grocerypal.core.engine.model.TaxSetting
import com.grocerypal.core.engine.model.UnitDimension
import com.grocerypal.core.engine.model.UnitOfMeasure
import java.math.BigDecimal
import java.math.RoundingMode

data class ItemizedBillItem(
    val id: String,
    val name: String,
    val amount: Money,
    val assignedParticipantIds: List<String> = emptyList() // If empty, treated as shared equally by all
)

data class ParticipantItemizedShare(
    val participantId: String,
    val participantName: String,
    val itemBreakdown: List<Pair<String, Money>>, // (Item Name, Allocated Share)
    val totalShare: Money
)

data class ItemizedBillResult(
    val grandTotal: Money,
    val participantShares: List<ParticipantItemizedShare>
)

/**
 * Pure Kotlin calculation engine for grocery items, shopping lists, taxes, discounts,
 * budget tracking, unit conversions, and bill splitting.
 */
object GroceryCalculationEngine {

    private val HUNDRED = BigDecimal("100")
    private val EIGHTY = BigDecimal("80")
    private const val SCALE_INTERMEDIATE = 6
    private val ROUNDING = RoundingMode.HALF_UP

    /**
     * Calculate line item pricing, unit conversion, discount, and tax.
     */
    fun calculateLineItem(
        item: EngineItem,
        taxSetting: TaxSetting = TaxSetting(),
        isMetric: Boolean = true
    ): LineItemCalculation {
        if (item.pricePerUnit == null) {
            return LineItemCalculation(
                itemId = item.id,
                isPriceMissing = true,
                convertedQuantityInPricingUnit = item.quantity,
                grossLinePrice = null,
                discountAmount = Money.zero(item.pricePerUnit?.currencyCode ?: Money.DEFAULT_CURRENCY_CODE),
                netBeforeTax = null,
                taxAmount = Money.zero(item.pricePerUnit?.currencyCode ?: Money.DEFAULT_CURRENCY_CODE),
                lineTotal = null,
                effectivePricePerStandardUnit = null,
                unroundedTaxAmount = BigDecimal.ZERO
            )
        }

        val currency = item.pricePerUnit.currencyCode

        // 1. Convert quantity into pricing units if they differ
        val convertedQty = if (item.quantityUnit == item.pricingUnit) {
            item.quantity
        } else {
            UnitConverter.convert(
                quantity = item.quantity,
                sourceUnit = item.quantityUnit,
                targetUnit = item.pricingUnit,
                scale = SCALE_INTERMEDIATE
            )
        }

        // 2. Gross line price = convertedQty * unitPrice
        val grossLinePrice = (item.pricePerUnit * convertedQty).roundToDisplay()

        // 3. Discount calculation
        val discountAmount = computeDiscount(
            gross = grossLinePrice,
            unitPrice = item.pricePerUnit,
            quantity = item.quantity,
            quantityUnit = item.quantityUnit,
            discountRule = item.discount
        ).roundToDisplay()

        val postDiscount = (grossLinePrice - discountAmount).let {
            if (it.amount < BigDecimal.ZERO) Money.zero(currency) else it
        }

        // 4. Tax calculation (effective rate = item override if present, else list default)
        val effectiveTaxPercent = item.taxRateOverride ?: taxSetting.defaultRatePercent
        val taxAmount: Money
        val unroundedTax: BigDecimal
        val netBeforeTax: Money
        val lineTotal: Money

        when (taxSetting.mode) {
            TaxMode.TAX_EXCLUSIVE -> {
                netBeforeTax = postDiscount
                if (effectiveTaxPercent.compareTo(BigDecimal.ZERO) > 0) {
                    val taxMultiplier = effectiveTaxPercent.divide(HUNDRED, SCALE_INTERMEDIATE, ROUNDING)
                    unroundedTax = netBeforeTax.amount.multiply(taxMultiplier)
                    taxAmount = (netBeforeTax * taxMultiplier).roundToDisplay()
                } else {
                    unroundedTax = BigDecimal.ZERO
                    taxAmount = Money.zero(currency)
                }
                lineTotal = netBeforeTax + taxAmount
            }
            TaxMode.TAX_INCLUSIVE -> {
                lineTotal = postDiscount
                if (effectiveTaxPercent.compareTo(BigDecimal.ZERO) > 0) {
                    val rateOverOneHundredPlusRate = effectiveTaxPercent.divide(
                        HUNDRED.add(effectiveTaxPercent),
                        SCALE_INTERMEDIATE,
                        ROUNDING
                    )
                    unroundedTax = lineTotal.amount.multiply(rateOverOneHundredPlusRate)
                    taxAmount = (lineTotal * rateOverOneHundredPlusRate).roundToDisplay()
                } else {
                    unroundedTax = BigDecimal.ZERO
                    taxAmount = Money.zero(currency)
                }
                netBeforeTax = lineTotal - taxAmount
            }
        }

        // 5. Effective price per standard base unit (e.g. per 100g or per 1L)
        val effectivePricePerStandard = computeStandardUnitPrice(
            lineTotal = lineTotal,
            quantity = item.quantity,
            quantityUnit = item.quantityUnit,
            isMetric = isMetric
        )

        return LineItemCalculation(
            itemId = item.id,
            isPriceMissing = false,
            convertedQuantityInPricingUnit = convertedQty,
            grossLinePrice = grossLinePrice,
            discountAmount = discountAmount,
            netBeforeTax = netBeforeTax,
            taxAmount = taxAmount,
            lineTotal = lineTotal,
            effectivePricePerStandardUnit = effectivePricePerStandard,
            unroundedTaxAmount = unroundedTax
        )
    }

    /**
     * Calculate entire shopping list summary, including subtotal, taxes, discounts,
     * category breakdown, and budget warnings.
     */
    fun calculateList(
        items: List<EngineItem>,
        taxSetting: TaxSetting = TaxSetting(),
        listDiscount: DiscountRule = DiscountRule.None,
        budget: Money? = null,
        isMetric: Boolean = true
    ): ListCalculationSummary {
        val currency = items.firstOrNull { it.pricePerUnit != null }?.pricePerUnit?.currencyCode
            ?: budget?.currencyCode
            ?: Money.DEFAULT_CURRENCY_CODE

        val lineCalcs = items.map { item ->
            calculateLineItem(item, taxSetting, isMetric)
        }

        var subtotal = Money.zero(currency)
        var itemDiscounts = Money.zero(currency)
        var perLineTaxTotal = Money.zero(currency)
        var unroundedTaxSum = BigDecimal.ZERO
        var checkedSubtotal = Money.zero(currency)
        var uncheckedSubtotal = Money.zero(currency)
        var checkedPerLineTax = Money.zero(currency)
        var uncheckedPerLineTax = Money.zero(currency)
        var checkedUnroundedTax = BigDecimal.ZERO
        var uncheckedUnroundedTax = BigDecimal.ZERO
        var priceMissingCount = 0

        val categoryTotals = mutableMapOf<String, Money>()

        for (i in items.indices) {
            val item = items[i]
            val calc = lineCalcs[i]

            if (calc.isPriceMissing || calc.lineTotal == null || calc.netBeforeTax == null) {
                priceMissingCount++
                continue
            }

            subtotal += calc.netBeforeTax
            itemDiscounts += calc.discountAmount
            perLineTaxTotal += calc.taxAmount
            unroundedTaxSum = unroundedTaxSum.add(calc.unroundedTaxAmount)

            if (item.isChecked) {
                checkedSubtotal += calc.netBeforeTax
                checkedPerLineTax += calc.taxAmount
                checkedUnroundedTax = checkedUnroundedTax.add(calc.unroundedTaxAmount)
            } else {
                uncheckedSubtotal += calc.netBeforeTax
                uncheckedPerLineTax += calc.taxAmount
                uncheckedUnroundedTax = uncheckedUnroundedTax.add(calc.unroundedTaxAmount)
            }

            val currentCatTotal = categoryTotals.getOrDefault(item.category, Money.zero(currency))
            categoryTotals[item.category] = currentCatTotal + calc.lineTotal
        }

        // Determine tax total according to configured strategy
        val finalTaxTotal: Money
        val pricedGrandTotal: Money
        val estimatedTotal: Money
        val actualTotal: Money
        val remainingTotal: Money

        when (taxSetting.roundingStrategy) {
            TaxRoundingStrategy.PER_LINE -> {
                finalTaxTotal = perLineTaxTotal
                pricedGrandTotal = subtotal + finalTaxTotal
                estimatedTotal = pricedGrandTotal
                actualTotal = checkedSubtotal + checkedPerLineTax
                remainingTotal = uncheckedSubtotal + uncheckedPerLineTax
            }
            TaxRoundingStrategy.ON_TOTAL -> {
                finalTaxTotal = Money(unroundedTaxSum, currency).roundToDisplay()
                val checkedTax = Money(checkedUnroundedTax, currency).roundToDisplay()
                val uncheckedTax = Money(uncheckedUnroundedTax, currency).roundToDisplay()
                pricedGrandTotal = subtotal + finalTaxTotal
                estimatedTotal = pricedGrandTotal
                actualTotal = checkedSubtotal + checkedTax
                remainingTotal = uncheckedSubtotal + uncheckedTax
            }
        }

        // Apply list-level coupon / discount
        val listLevelDiscountAmount = computeDiscount(
            gross = pricedGrandTotal,
            unitPrice = pricedGrandTotal,
            quantity = BigDecimal.ONE,
            quantityUnit = UnitOfMeasure.PIECE,
            discountRule = listDiscount
        ).roundToDisplay()

        val totalDiscounts = itemDiscounts + listLevelDiscountAmount
        val finalGrandTotal = (pricedGrandTotal - listLevelDiscountAmount).let {
            if (it.amount < BigDecimal.ZERO) Money.zero(currency) else it
        }

        // Category shares
        val categoryShares = categoryTotals.mapValues { (catName, total) ->
            val percentage = if (finalGrandTotal.amount.compareTo(BigDecimal.ZERO) > 0) {
                total.amount.divide(finalGrandTotal.amount, SCALE_INTERMEDIATE, ROUNDING)
                    .multiply(HUNDRED)
                    .setScale(2, ROUNDING)
            } else {
                BigDecimal.ZERO.setScale(2, ROUNDING)
            }
            CategoryShare(
                categoryName = catName,
                totalAmount = total,
                percentageOfTotal = percentage
            )
        }

        // Budget evaluation
        val budgetStatus = budget?.let { b ->
            val remaining = b - finalGrandTotal
            val percentUsed = if (b.amount.compareTo(BigDecimal.ZERO) > 0) {
                finalGrandTotal.amount.divide(b.amount, SCALE_INTERMEDIATE, ROUNDING)
                    .multiply(HUNDRED)
                    .setScale(2, ROUNDING)
            } else {
                BigDecimal.ZERO.setScale(2, ROUNDING)
            }

            val alertLevel = when {
                percentUsed.compareTo(HUNDRED) >= 0 -> BudgetAlertLevel.EXCEEDED_100
                percentUsed.compareTo(EIGHTY) >= 0 -> BudgetAlertLevel.WARNING_80
                else -> BudgetAlertLevel.SAFE
            }

            BudgetStatus(
                budget = b,
                spent = finalGrandTotal,
                remaining = remaining,
                percentUsed = percentUsed,
                alertLevel = alertLevel
            )
        }

        return ListCalculationSummary(
            subtotal = subtotal.roundToDisplay(),
            totalDiscounts = totalDiscounts.roundToDisplay(),
            taxTotal = finalTaxTotal.roundToDisplay(),
            grandTotal = finalGrandTotal.roundToDisplay(),
            estimatedTotal = estimatedTotal.roundToDisplay(),
            actualTotal = actualTotal.roundToDisplay(),
            remainingTotal = remainingTotal.roundToDisplay(),
            priceMissingCount = priceMissingCount,
            categoryShares = categoryShares,
            budgetStatus = budgetStatus,
            lineCalculations = lineCalcs
        )
    }

    /**
     * Bill splitter algorithm:
     * Splits total amount evenly among [participantCount] people down to the minor currency unit.
     */
    fun splitBill(total: Money, participantCount: Int): BillSplitResult {
        require(participantCount > 0) { "Participant count must be at least 1, got $participantCount" }

        val totalMinorUnits = total.toMinorUnits()
        val baseMinorPerPerson = totalMinorUnits / participantCount
        val remainderMinorUnits = (totalMinorUnits % participantCount).toInt()

        val shares = (0 until participantCount).map { index ->
            val minorUnitsForPerson = if (index < remainderMinorUnits) {
                baseMinorPerPerson + 1
            } else {
                baseMinorPerPerson
            }
            ParticipantShare(
                participantIndex = index + 1,
                shareAmount = Money.fromMinorUnits(minorUnitsForPerson, total.currencyCode)
            )
        }

        return BillSplitResult(
            totalAmount = total,
            participantCount = participantCount,
            baseSharePerPerson = Money.fromMinorUnits(baseMinorPerPerson, total.currencyCode),
            participantShares = shares,
            remainderMinorUnits = remainderMinorUnits
        )
    }

    /**
     * Itemized bill splitter with proportional list discount and tax allocation
     * using the Largest-Remainder Method (Hare-Niemeyer method).
     *
     * ALLOCATION RULE:
     * 1. Subtotal = sum of all item raw amounts (S).
     * 2. For each item i with amount A_i, its proportion of the subtotal is:
     *       share_i = A_i / S
     * 3. List-level discount (D) reduces the subtotal to:
     *       S_net = max(0, S - D)
     * 4. Total tax (T) on the discounted subtotal is computed and rounded to display:
     *       T = roundToDisplay(S_net * (taxRatePercent / 100))
     * 5. Grand Total (G) to distribute = S_net + T.
     * 6. Each item's unrounded target share in minor units (cents) is:
     *       target_cents_i = (G_cents * A_i_cents) / S_cents
     * 7. Compute floor quotient q_i = floor(target_cents_i) and remainder rem_i = numerator % denominator.
     * 8. Sum base cents: sum_q = sum(q_i).
     *    Surplus pennies to distribute: R = G_cents - sum_q.
     * 9. Rank items by rem_i in descending order (with original index as tie-breaker).
     *    The top R items receive +1 cent (q_i + 1).
     * 10. For items assigned to multiple participants, the item's allocated total is split
     *     among the assigned participants using the deterministic penny rule (splitBill).
     *
     * GUARANTEE: The sum of all participant shares strictly equals the grand total (G).
     */
    fun splitItemizedBill(
        items: List<ItemizedBillItem>,
        participants: List<Pair<String, String>>, // List of (id, name)
        listDiscount: Money? = null,
        taxRatePercent: BigDecimal = BigDecimal.ZERO
    ): ItemizedBillResult {
        require(participants.isNotEmpty()) { "Must have at least one participant" }
        if (items.isEmpty()) {
            return ItemizedBillResult(
                grandTotal = Money.zero(),
                participantShares = participants.map { (pId, pName) ->
                    ParticipantItemizedShare(pId, pName, emptyList(), Money.zero())
                }
            )
        }

        val currency = items.first().amount.currencyCode
        val allParticipantIds = participants.map { it.first }

        // 1. Compute raw subtotal
        val subtotal = items.fold(Money.zero(currency)) { acc, item -> acc + item.amount }
        val subtotalMinorUnits = subtotal.toMinorUnits()

        if (subtotalMinorUnits <= 0L) {
            return ItemizedBillResult(
                grandTotal = Money.zero(currency),
                participantShares = participants.map { (pId, pName) ->
                    ParticipantItemizedShare(pId, pName, emptyList(), Money.zero(currency))
                }
            )
        }

        // 2. Compute discounted subtotal and total tax
        val effectiveDiscount = listDiscount ?: Money.zero(currency)
        val discountedSubtotal = if (effectiveDiscount.amount > subtotal.amount) {
            Money.zero(currency)
        } else {
            subtotal - effectiveDiscount
        }

        val taxAmount = if (taxRatePercent > BigDecimal.ZERO && discountedSubtotal.amount > BigDecimal.ZERO) {
            val taxFactor = taxRatePercent.divide(HUNDRED, SCALE_INTERMEDIATE, ROUNDING)
            (discountedSubtotal * taxFactor).roundToDisplay()
        } else {
            Money.zero(currency)
        }

        val grandTotal = (discountedSubtotal + taxAmount).roundToDisplay()
        val grandTotalMinorUnits = grandTotal.toMinorUnits()

        // 3. Proportional allocation via Largest-Remainder Method
        data class ItemRemainder(
            val index: Int,
            val item: ItemizedBillItem,
            val baseCents: Long,
            val remainderNumerator: Long
        )

        var totalBaseCents = 0L
        val itemRemainders = items.mapIndexed { index, item ->
            val itemMinorUnits = item.amount.toMinorUnits()
            val totalNumerator = grandTotalMinorUnits * itemMinorUnits
            val baseCents = totalNumerator / subtotalMinorUnits
            val rem = totalNumerator % subtotalMinorUnits
            totalBaseCents += baseCents
            ItemRemainder(index, item, baseCents, rem)
        }

        val surplusCents = (grandTotalMinorUnits - totalBaseCents).toInt()
        val sortedByRemainder = itemRemainders.sortedWith(
            compareByDescending<ItemRemainder> { it.remainderNumerator }
                .thenBy { it.index }
        )

        val finalItemCents = LongArray(items.size)
        for (i in sortedByRemainder.indices) {
            val itemRem = sortedByRemainder[i]
            val bonus = if (i < surplusCents) 1L else 0L
            finalItemCents[itemRem.index] = itemRem.baseCents + bonus
        }

        // 4. Distribute each item's allocated cents to its assigned participants
        val participantSharesMap = participants.associate { it.first to mutableListOf<Pair<String, Money>>() }.toMutableMap()

        for (idx in items.indices) {
            val item = items[idx]
            val itemTotalMoney = Money.fromMinorUnits(finalItemCents[idx], currency)
            val targetIds = if (item.assignedParticipantIds.isEmpty()) {
                allParticipantIds
            } else {
                item.assignedParticipantIds
            }

            val split = splitBill(itemTotalMoney, targetIds.size)
            for (pIdx in targetIds.indices) {
                val pId = targetIds[pIdx]
                val share = split.participantShares[pIdx].shareAmount
                participantSharesMap[pId]?.add(Pair(item.name, share))
            }
        }

        val resultShares = participants.map { (pId, pName) ->
            val list = participantSharesMap[pId] ?: emptyList()
            val total = list.fold(Money.zero(currency)) { acc, pair -> acc + pair.second }
            ParticipantItemizedShare(
                participantId = pId,
                participantName = pName,
                itemBreakdown = list,
                totalShare = total
            )
        }

        return ItemizedBillResult(
            grandTotal = grandTotal,
            participantShares = resultShares
        )
    }

    fun calculateChange(amountPaid: Money, totalDue: Money): Money {
        return (amountPaid - totalDue).roundToDisplay()
    }

    fun calculateStandardUnitPrice(
        price: Money,
        quantity: BigDecimal,
        unit: UnitOfMeasure,
        isMetric: Boolean = true
    ): Money {
        require(quantity > BigDecimal.ZERO) { "Quantity must be > 0" }
        val (standardQuantity, standardUnit) = UnitConverter.getStandardBaseUnit(unit.dimension, isMetric)
        val convertedQuantity = UnitConverter.convert(quantity, unit, standardUnit, scale = SCALE_INTERMEDIATE)
        val pricePerSingleUnit = price / convertedQuantity
        return (pricePerSingleUnit * standardQuantity).roundToDisplay()
    }

    private fun computeDiscount(
        gross: Money,
        unitPrice: Money,
        quantity: BigDecimal,
        quantityUnit: UnitOfMeasure,
        discountRule: DiscountRule
    ): Money {
        return when (discountRule) {
            is DiscountRule.None -> Money.zero(gross.currencyCode)
            is DiscountRule.Percentage -> {
                val factor = discountRule.percentage.divide(HUNDRED, SCALE_INTERMEDIATE, ROUNDING)
                gross * factor
            }
            is DiscountRule.FixedAmount -> {
                if (discountRule.amount.amount > gross.amount) gross else discountRule.amount
            }
            is DiscountRule.BuyXGetYFree -> {
                val totalQtyInt = quantity.toInt()
                val bundleSize = discountRule.buyQuantity + discountRule.freeQuantity
                val completeBundles = totalQtyInt / bundleSize
                val freeItems = completeBundles * discountRule.freeQuantity
                unitPrice * BigDecimal.valueOf(freeItems.toLong())
            }
            is DiscountRule.XForFixedPrice -> {
                val totalQtyInt = quantity.toInt()
                val completeBundles = totalQtyInt / discountRule.quantity
                val regularPriceForBundledItems = unitPrice * (completeBundles * discountRule.quantity)
                val promoPriceForBundledItems = discountRule.bundlePrice * completeBundles
                if (regularPriceForBundledItems > promoPriceForBundledItems) {
                    regularPriceForBundledItems - promoPriceForBundledItems
                } else {
                    Money.zero(gross.currencyCode)
                }
            }
        }
    }

    private fun computeStandardUnitPrice(
        lineTotal: Money,
        quantity: BigDecimal,
        quantityUnit: UnitOfMeasure,
        isMetric: Boolean
    ): Money? {
        if (quantityUnit.dimension == UnitDimension.COUNT) return null
        return try {
            val (stdQty, stdUnit) = UnitConverter.getStandardBaseUnit(quantityUnit.dimension, isMetric)
            val converted = UnitConverter.convert(quantity, quantityUnit, stdUnit, scale = SCALE_INTERMEDIATE)
            val perSingle = lineTotal / converted
            (perSingle * stdQty).roundToDisplay()
        } catch (_: Exception) {
            null
        }
    }
}
