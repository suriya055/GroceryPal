package com.grocerypal.data.repository

import com.grocerypal.core.engine.model.UnitOfMeasure
import com.grocerypal.data.local.dao.ListItemDao
import com.grocerypal.data.local.dao.PantryItemDao
import com.grocerypal.data.local.entity.ListItemEntity
import com.grocerypal.data.local.entity.PantryItemEntity
import com.grocerypal.domain.model.PantryItem
import com.grocerypal.domain.repository.PantryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PantryRepositoryImpl @Inject constructor(
    private val pantryItemDao: PantryItemDao,
    private val listItemDao: ListItemDao
) : PantryRepository {

    override fun getAllPantryItems(): Flow<List<PantryItem>> {
        return pantryItemDao.getAllPantryItems().map { list -> list.map { toDomain(it) } }
    }

    override fun getLowStockPantryItems(): Flow<List<PantryItem>> {
        return pantryItemDao.getLowStockPantryItems().map { list -> list.map { toDomain(it) } }
    }

    override fun getExpiringPantryItems(warningDays: Int): Flow<List<PantryItem>> {
        val thresholdEpochMs = System.currentTimeMillis() + (warningDays.toLong() * 86_400_000L)
        return pantryItemDao.getExpiringPantryItems(thresholdEpochMs).map { list -> list.map { toDomain(it) } }
    }

    override suspend fun getPantryItemById(id: String): PantryItem? {
        val entity = pantryItemDao.getPantryItemById(id) ?: return null
        return toDomain(entity)
    }

    override suspend fun savePantryItem(item: PantryItem) {
        val entity = PantryItemEntity(
            id = item.id,
            name = item.name.trim(),
            quantity = item.quantity.toPlainString(),
            quantityUnit = item.quantityUnit.name,
            categoryId = item.categoryId,
            categoryName = item.categoryName,
            expiryDateEpochMs = item.expiryDateEpochMs,
            lowStockThreshold = item.lowStockThreshold?.toPlainString(),
            notes = item.notes,
            createdAt = item.createdAt,
            updatedAt = System.currentTimeMillis()
        )
        pantryItemDao.insertPantryItem(entity)
    }

    override suspend fun deletePantryItem(id: String) {
        pantryItemDao.deletePantryItemById(id)
    }

    override suspend fun addLowStockItemsToShoppingList(shoppingListId: String): Int {
        val lowStockEntities = pantryItemDao.getLowStockPantryItemsSync()
        if (lowStockEntities.isEmpty()) return 0

        val existingItems = listItemDao.getItemsForListSync(shoppingListId)
        val existingMap = existingItems.associateBy { "${it.name.trim().lowercase()}_${it.quantityUnit.trim().uppercase()}" }.toMutableMap()

        var itemsAddedOrUpdatedCount = 0
        val itemsToInsert = mutableListOf<ListItemEntity>()
        val itemsToUpdate = mutableListOf<ListItemEntity>()

        for (pantryEntity in lowStockEntities) {
            val pantryQty = try { BigDecimal(pantryEntity.quantity) } catch (_: Exception) { BigDecimal.ZERO }
            val threshold = try { BigDecimal(pantryEntity.lowStockThreshold ?: "1") } catch (_: Exception) { BigDecimal.ONE }
            val restockQty = if (threshold > pantryQty) threshold - pantryQty else BigDecimal.ONE

            val key = "${pantryEntity.name.trim().lowercase()}_${pantryEntity.quantityUnit.trim().uppercase()}"
            val existing = existingMap[key]

            if (existing != null) {
                // Merge quantity: existingQty + restockQty
                val currentQty = try { BigDecimal(existing.quantity) } catch (_: Exception) { BigDecimal.ZERO }
                val updatedQty = (currentQty + restockQty).stripTrailingZeros()
                val updatedEntity = existing.copy(
                    quantity = updatedQty.toPlainString(),
                    notes = if (existing.notes.isNotBlank()) existing.notes else "Auto-restocked from low-stock pantry item"
                )
                itemsToUpdate.add(updatedEntity)
                existingMap[key] = updatedEntity
                itemsAddedOrUpdatedCount++
            } else {
                val newEntity = ListItemEntity(
                    id = UUID.randomUUID().toString(),
                    listId = shoppingListId,
                    name = pantryEntity.name.trim(),
                    quantity = restockQty.stripTrailingZeros().toPlainString(),
                    quantityUnit = pantryEntity.quantityUnit,
                    pricePerUnitMinorUnits = null,
                    pricingUnit = pantryEntity.quantityUnit,
                    categoryId = pantryEntity.categoryId,
                    categoryName = pantryEntity.categoryName,
                    notes = "Auto-added from low-stock pantry item",
                    isChecked = false,
                    sortOrder = 0
                )
                itemsToInsert.add(newEntity)
                existingMap[key] = newEntity
                itemsAddedOrUpdatedCount++
            }
        }

        if (itemsToInsert.isNotEmpty()) {
            listItemDao.insertItems(itemsToInsert)
        }
        for (item in itemsToUpdate) {
            listItemDao.updateItem(item)
        }

        return itemsAddedOrUpdatedCount
    }

    private fun toDomain(entity: PantryItemEntity): PantryItem {
        val qty = try { BigDecimal(entity.quantity) } catch (_: Exception) { BigDecimal.ONE }
        val threshold = entity.lowStockThreshold?.let {
            try { BigDecimal(it) } catch (_: Exception) { null }
        }
        val unit = try {
            UnitOfMeasure.valueOf(entity.quantityUnit)
        } catch (_: Exception) {
            UnitOfMeasure.PIECE
        }

        return PantryItem(
            id = entity.id,
            name = entity.name,
            quantity = qty,
            quantityUnit = unit,
            categoryId = entity.categoryId,
            categoryName = entity.categoryName,
            expiryDateEpochMs = entity.expiryDateEpochMs,
            lowStockThreshold = threshold,
            notes = entity.notes,
            createdAt = entity.createdAt,
            updatedAt = entity.updatedAt
        )
    }
}
