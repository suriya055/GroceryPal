package com.grocerypal.data.repository

import com.grocerypal.core.engine.calculator.GroceryCalculationEngine
import com.grocerypal.core.engine.model.Money
import com.grocerypal.data.local.dao.ListItemDao
import com.grocerypal.data.local.dao.ShoppingListDao
import com.grocerypal.data.local.dao.ShoppingTripDao
import com.grocerypal.data.local.entity.ListItemEntity
import com.grocerypal.data.local.entity.ShoppingListEntity
import com.grocerypal.data.local.entity.ShoppingTripEntity
import com.grocerypal.data.local.entity.TripItemEntity
import com.grocerypal.domain.model.CategorySpend
import com.grocerypal.domain.model.ItemPriceHistoryPoint
import com.grocerypal.domain.model.MonthlySpend
import com.grocerypal.domain.model.ShoppingTrip
import com.grocerypal.domain.model.TripItem
import com.grocerypal.domain.repository.ShoppingTripRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ShoppingTripRepositoryImpl @Inject constructor(
    private val shoppingTripDao: ShoppingTripDao,
    private val shoppingListDao: ShoppingListDao,
    private val listItemDao: ListItemDao
) : ShoppingTripRepository {

    override suspend fun finishTrip(
        listId: String,
        storeName: String?,
        carryOverUnchecked: Boolean,
        newListName: String?
    ): String {
        val listEntity = shoppingListDao.getListByIdSync(listId) ?: return ""
        val allItems = listItemDao.getItemsForListSync(listId)
        val checkedItems = allItems.filter { it.isChecked }
        if (checkedItems.isEmpty()) return ""

        val listDomain = toShoppingListDomain(listEntity)
        val engineItems = checkedItems.map { toListItemDomain(it, listEntity.currencyCode).toEngineItem() }
        val calculationSummary = GroceryCalculationEngine.calculateList(
            items = engineItems,
            taxSetting = listDomain.taxSetting,
            budget = listDomain.budget
        )

        val tripId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()

        val tripItems = checkedItems.map { itemEntity ->
            val calc = calculationSummary.lineCalculations.firstOrNull { it.itemId == itemEntity.id }
            val calcLineTotal = calc?.lineTotal
            val lineTotalMinorUnits = if (calc != null && !calc.isPriceMissing && calcLineTotal != null) {
                calcLineTotal.toMinorUnits()
            } else null

            TripItemEntity(
                id = UUID.randomUUID().toString(),
                tripId = tripId,
                itemId = itemEntity.id,
                name = itemEntity.name,
                quantity = itemEntity.quantity,
                quantityUnit = itemEntity.quantityUnit,
                pricePerUnitMinorUnits = itemEntity.pricePerUnitMinorUnits,
                pricingUnit = itemEntity.pricingUnit,
                lineTotalMinorUnits = lineTotalMinorUnits,
                categoryId = itemEntity.categoryId,
                categoryName = itemEntity.categoryName
            )
        }

        val tripEntity = ShoppingTripEntity(
            id = tripId,
            originalListId = listId,
            listName = listEntity.name,
            storeName = storeName?.trim()?.ifBlank { null },
            tripDateEpochMs = now,
            subtotalMinorUnits = calculationSummary.subtotal.toMinorUnits(),
            discountMinorUnits = calculationSummary.totalDiscounts.toMinorUnits(),
            taxMinorUnits = calculationSummary.taxTotal.toMinorUnits(),
            grandTotalMinorUnits = calculationSummary.grandTotal.toMinorUnits(),
            currencyCode = listEntity.currencyCode,
            itemCount = checkedItems.size,
            priceMissingCount = calculationSummary.priceMissingCount,
            createdAt = now
        )

        shoppingTripDao.recordTripWithItems(tripEntity, tripItems)

        val uncheckedItems = allItems.filter { !it.isChecked }
        if (carryOverUnchecked && uncheckedItems.isNotEmpty()) {
            val carryOverListId = UUID.randomUUID().toString()
            val carryOverListName = newListName?.trim()?.ifBlank { null }
                ?: "${listEntity.name} (Remaining)"

            val carryOverListEntity = ShoppingListEntity(
                id = carryOverListId,
                name = carryOverListName,
                colorHex = listEntity.colorHex,
                isArchived = false,
                taxMode = listEntity.taxMode,
                taxRatePercent = listEntity.taxRatePercent,
                budgetMinorUnits = listEntity.budgetMinorUnits,
                currencyCode = listEntity.currencyCode,
                createdAt = now,
                updatedAt = now
            )
            shoppingListDao.insertList(carryOverListEntity)

            val newItemsForCarryOver = uncheckedItems.map { unchecked ->
                unchecked.copy(
                    id = UUID.randomUUID().toString(),
                    listId = carryOverListId,
                    createdAt = now
                )
            }
            listItemDao.insertItems(newItemsForCarryOver)

            // Archive the completed original list
            shoppingListDao.setArchived(listId, true)
        } else {
            // Delete checked items from current list
            checkedItems.forEach { checked ->
                listItemDao.deleteItem(checked)
            }
        }

        return tripId
    }

    override fun getAllTrips(): Flow<List<ShoppingTrip>> {
        return shoppingTripDao.getAllTrips().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getTripById(tripId: String): ShoppingTrip? {
        val tripEntity = shoppingTripDao.getTripById(tripId) ?: return null
        val itemEntities = shoppingTripDao.getItemsForTripSync(tripId)
        return tripEntity.toDomain(items = itemEntities.map { it.toDomain(tripEntity.currencyCode) })
    }

    override fun getMonthlySpending(): Flow<List<MonthlySpend>> {
        return shoppingTripDao.getMonthlySpending().map { rows ->
            rows.map { row ->
                MonthlySpend(
                    month = row.month,
                    total = Money.fromMinorUnits(row.totalMinorUnits, row.currencyCode)
                )
            }
        }
    }

    override fun getCategorySpending(): Flow<List<CategorySpend>> {
        return shoppingTripDao.getSpendingByCategory().map { rows ->
            rows.map { row ->
                CategorySpend(
                    categoryId = row.categoryId,
                    categoryName = row.categoryName,
                    total = Money.fromMinorUnits(row.totalMinorUnits, Money.DEFAULT_CURRENCY_CODE),
                    unpricedItemCount = row.unpricedItemCount
                )
            }
        }
    }

    override fun getPriceHistoryForItem(itemName: String): Flow<List<ItemPriceHistoryPoint>> {
        return shoppingTripDao.getPriceHistoryForItem(itemName).map { rows ->
            rows.map { row ->
                ItemPriceHistoryPoint(
                    tripDateEpochMs = row.tripDateEpochMs,
                    storeName = row.storeName,
                    pricePerUnit = Money.fromMinorUnits(row.pricePerUnitMinorUnits, row.currencyCode),
                    pricingUnit = row.pricingUnit
                )
            }
        }
    }

    override fun getTotalUnpricedItemsCount(): Flow<Int> {
        return shoppingTripDao.getTotalUnpricedItemsCount()
    }

    private fun ShoppingTripEntity.toDomain(items: List<TripItem> = emptyList()): ShoppingTrip {
        return ShoppingTrip(
            id = id,
            originalListId = originalListId,
            listName = listName,
            storeName = storeName,
            tripDateEpochMs = tripDateEpochMs,
            subtotal = Money.fromMinorUnits(subtotalMinorUnits, currencyCode),
            discount = Money.fromMinorUnits(discountMinorUnits, currencyCode),
            tax = Money.fromMinorUnits(taxMinorUnits, currencyCode),
            grandTotal = Money.fromMinorUnits(grandTotalMinorUnits, currencyCode),
            itemCount = itemCount,
            priceMissingCount = priceMissingCount,
            items = items,
            createdAt = createdAt
        )
    }

    private fun TripItemEntity.toDomain(currencyCode: String): TripItem {
        return TripItem(
            id = id,
            tripId = tripId,
            itemId = itemId,
            name = name,
            quantity = quantity,
            quantityUnit = quantityUnit,
            pricePerUnit = pricePerUnitMinorUnits?.let { Money.fromMinorUnits(it, currencyCode) },
            pricingUnit = pricingUnit,
            lineTotal = lineTotalMinorUnits?.let { Money.fromMinorUnits(it, currencyCode) },
            categoryId = categoryId,
            categoryName = categoryName
        )
    }

    private fun toShoppingListDomain(entity: ShoppingListEntity): com.grocerypal.domain.model.ShoppingList {
        return com.grocerypal.domain.model.ShoppingList(
            id = entity.id,
            name = entity.name,
            colorHex = entity.colorHex,
            isArchived = entity.isArchived,
            taxSetting = com.grocerypal.core.engine.model.TaxSetting(
                mode = try {
                    com.grocerypal.core.engine.model.TaxMode.valueOf(entity.taxMode)
                } catch (_: Exception) {
                    com.grocerypal.core.engine.model.TaxMode.TAX_EXCLUSIVE
                },
                defaultRatePercent = try {
                    java.math.BigDecimal(entity.taxRatePercent)
                } catch (_: Exception) {
                    java.math.BigDecimal.ZERO
                }
            ),
            budget = entity.budgetMinorUnits?.let { Money.fromMinorUnits(it, entity.currencyCode) },
            currencyCode = entity.currencyCode,
            createdAt = entity.createdAt,
            updatedAt = entity.updatedAt
        )
    }

    private fun toListItemDomain(entity: ListItemEntity, currencyCode: String): com.grocerypal.domain.model.ListItem {
        val unit = try {
            com.grocerypal.core.engine.model.UnitOfMeasure.valueOf(entity.quantityUnit)
        } catch (_: Exception) {
            com.grocerypal.core.engine.model.UnitOfMeasure.PIECE
        }
        val pricingUnit = try {
            com.grocerypal.core.engine.model.UnitOfMeasure.valueOf(entity.pricingUnit)
        } catch (_: Exception) {
            unit
        }
        return com.grocerypal.domain.model.ListItem(
            id = entity.id,
            listId = entity.listId,
            name = entity.name,
            quantity = try {
                java.math.BigDecimal(entity.quantity)
            } catch (_: Exception) {
                java.math.BigDecimal.ONE
            },
            quantityUnit = unit,
            pricePerUnit = entity.pricePerUnitMinorUnits?.let { Money.fromMinorUnits(it, currencyCode) },
            pricingUnit = pricingUnit,
            categoryId = entity.categoryId,
            categoryName = entity.categoryName,
            notes = entity.notes,
            isChecked = entity.isChecked,
            createdAt = entity.createdAt
        )
    }
}
