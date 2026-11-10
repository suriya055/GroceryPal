package com.grocerypal.data.repository

import com.grocerypal.core.engine.model.DiscountRule
import com.grocerypal.core.engine.model.Money
import com.grocerypal.core.engine.model.UnitOfMeasure
import com.grocerypal.data.local.dao.CategoryDao
import com.grocerypal.data.local.dao.ListItemDao
import com.grocerypal.data.local.dao.ShoppingListDao
import com.grocerypal.data.local.entity.ListItemEntity
import com.grocerypal.domain.model.Category
import com.grocerypal.domain.model.ListItem
import com.grocerypal.domain.repository.ListItemRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ListItemRepositoryImpl @Inject constructor(
    private val listItemDao: ListItemDao,
    private val categoryDao: CategoryDao,
    private val shoppingListDao: ShoppingListDao
) : ListItemRepository {

    override fun getItemsForList(listId: String): Flow<List<ListItem>> {
        return listItemDao.getItemsForList(listId).map { entities ->
            val listEntity = shoppingListDao.getListByIdSync(listId)
            val currencyCode = listEntity?.currencyCode ?: Money.DEFAULT_CURRENCY_CODE
            entities.map { toDomain(it, currencyCode) }
        }
    }

    override fun getAutocompleteItemNames(): Flow<List<String>> {
        return listItemDao.getDistinctItemNames()
    }

    override fun getCategories(): Flow<List<Category>> {
        return categoryDao.getAllCategories().map { list ->
            list.map { Category(id = it.id, name = it.name, iconName = it.iconName, isSystemDefault = it.isSystemDefault) }
        }
    }

    override suspend fun getItemById(id: String): ListItem? {
        val entity = listItemDao.getItemById(id) ?: return null
        val listEntity = shoppingListDao.getListByIdSync(entity.listId)
        val currencyCode = listEntity?.currencyCode ?: Money.DEFAULT_CURRENCY_CODE
        return toDomain(entity, currencyCode)
    }

    override suspend fun findItemNameByBarcode(code: String): String? {
        return listItemDao.findItemNameByBarcode(code.trim())
    }

    override suspend fun getLatestPriceForItemName(name: String, currencyCode: String): Money? {
        val minorUnits = listItemDao.getLatestPriceForItemName(name) ?: return null
        return Money.fromMinorUnits(minorUnits, currencyCode)
    }

    override suspend fun getLatestPriceRecord(
        name: String,
        excludeItemId: String?,
        currencyCode: String
    ): Pair<Money, UnitOfMeasure>? {
        val record = listItemDao.getLatestPriceRecordForItemName(name, excludeItemId) ?: return null
        val money = Money.fromMinorUnits(record.pricePerUnitMinorUnits, currencyCode)
        val unit = try {
            UnitOfMeasure.valueOf(record.pricingUnit)
        } catch (_: Exception) {
            UnitOfMeasure.PIECE
        }
        return Pair(money, unit)
    }

    override suspend fun saveItem(item: ListItem) {
        val (discountType, discountValue) = serializeDiscount(item.discount)
        val entity = ListItemEntity(
            id = item.id,
            listId = item.listId,
            name = item.name,
            quantity = item.quantity.toPlainString(),
            quantityUnit = item.quantityUnit.name,
            pricePerUnitMinorUnits = item.pricePerUnit?.toMinorUnits(),
            pricingUnit = item.pricingUnit.name,
            categoryId = item.categoryId,
            categoryName = item.categoryName,
            notes = item.notes,
            isChecked = item.isChecked,
            discountType = discountType,
            discountValue = discountValue,
            taxRateOverride = item.taxRateOverride?.toPlainString(),
            sortOrder = item.sortOrder,
            createdAt = item.createdAt
        )
        listItemDao.insertItem(entity)
    }

    override suspend fun setItemChecked(id: String, isChecked: Boolean) {
        listItemDao.setItemChecked(id, isChecked)
    }

    override suspend fun deleteItem(id: String) {
        listItemDao.deleteItemById(id)
    }

    override suspend fun updateItemSortOrder(id: String, sortOrder: Int) {
        listItemDao.updateItemSortOrder(id, sortOrder)
    }

    override suspend fun reorderItems(itemsInNewOrder: List<ListItem>) {
        itemsInNewOrder.forEachIndexed { index, item ->
            listItemDao.updateItemSortOrder(item.id, index)
        }
    }

    private fun toDomain(entity: ListItemEntity, currencyCode: String): ListItem {
        val unit = try {
            UnitOfMeasure.valueOf(entity.quantityUnit)
        } catch (_: Exception) {
            UnitOfMeasure.PIECE
        }
        val pricingUnit = try {
            UnitOfMeasure.valueOf(entity.pricingUnit)
        } catch (_: Exception) {
            unit
        }

        return ListItem(
            id = entity.id,
            listId = entity.listId,
            name = entity.name,
            quantity = try {
                BigDecimal(entity.quantity)
            } catch (_: Exception) {
                BigDecimal.ONE
            },
            quantityUnit = unit,
            pricePerUnit = entity.pricePerUnitMinorUnits?.let { Money.fromMinorUnits(it, currencyCode) },
            pricingUnit = pricingUnit,
            categoryId = entity.categoryId,
            categoryName = entity.categoryName,
            notes = entity.notes,
            isChecked = entity.isChecked,
            discount = deserializeDiscount(entity.discountType, entity.discountValue, currencyCode),
            taxRateOverride = entity.taxRateOverride?.let {
                try {
                    BigDecimal(it)
                } catch (_: Exception) {
                    null
                }
            },
            sortOrder = entity.sortOrder,
            createdAt = entity.createdAt
        )
    }

    private fun serializeDiscount(discount: DiscountRule): Pair<String, String> {
        return when (discount) {
            is DiscountRule.None -> Pair("NONE", "")
            is DiscountRule.Percentage -> Pair("PERCENTAGE", discount.percentage.toPlainString())
            is DiscountRule.FixedAmount -> Pair("FIXED", discount.amount.toMinorUnits().toString())
            is DiscountRule.BuyXGetYFree -> Pair("BUY_X_GET_Y", "${discount.buyQuantity},${discount.freeQuantity}")
            is DiscountRule.XForFixedPrice -> Pair("X_FOR_FIXED", "${discount.quantity},${discount.bundlePrice.toMinorUnits()}")
        }
    }

    private fun deserializeDiscount(type: String, value: String, currencyCode: String): DiscountRule {
        return try {
            when (type) {
                "PERCENTAGE" -> DiscountRule.Percentage(BigDecimal(value))
                "FIXED" -> DiscountRule.FixedAmount(Money.fromMinorUnits(value.toLong(), currencyCode))
                "BUY_X_GET_Y" -> {
                    val parts = value.split(",")
                    DiscountRule.BuyXGetYFree(parts[0].toInt(), parts[1].toInt())
                }
                "X_FOR_FIXED" -> {
                    val parts = value.split(",")
                    DiscountRule.XForFixedPrice(parts[0].toInt(), Money.fromMinorUnits(parts[1].toLong(), currencyCode))
                }
                else -> DiscountRule.None
            }
        } catch (_: Exception) {
            DiscountRule.None
        }
    }
}
