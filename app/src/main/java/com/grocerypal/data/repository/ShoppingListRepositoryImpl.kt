package com.grocerypal.data.repository

import com.grocerypal.core.engine.model.Money
import com.grocerypal.core.engine.model.TaxMode
import com.grocerypal.core.engine.model.TaxSetting
import com.grocerypal.data.local.dao.ListItemDao
import com.grocerypal.data.local.dao.ShoppingListDao
import com.grocerypal.data.local.entity.ShoppingListEntity
import com.grocerypal.domain.model.ShoppingList
import com.grocerypal.domain.repository.ShoppingListRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ShoppingListRepositoryImpl @Inject constructor(
    private val shoppingListDao: ShoppingListDao,
    private val listItemDao: ListItemDao
) : ShoppingListRepository {

    override fun getActiveLists(): Flow<List<ShoppingList>> {
        return shoppingListDao.getActiveListSummaries().map { summaries ->
            summaries.map { summary ->
                ShoppingList(
                    id = summary.id,
                    name = summary.name,
                    colorHex = summary.colorHex,
                    isArchived = summary.isArchived,
                    taxSetting = TaxSetting(
                        mode = TaxMode.valueOf(summary.taxMode),
                        defaultRatePercent = BigDecimal(summary.taxRatePercent)
                    ),
                    budget = summary.budgetMinorUnits?.let {
                        Money.fromMinorUnits(it, summary.currencyCode)
                    },
                    currencyCode = summary.currencyCode,
                    itemCount = summary.totalItems,
                    checkedItemCount = summary.checkedItems,
                    createdAt = summary.createdAt,
                    updatedAt = summary.updatedAt
                )
            }
        }
    }

    override fun getArchivedLists(): Flow<List<ShoppingList>> {
        return shoppingListDao.getArchivedListSummaries().map { summaries ->
            summaries.map { summary ->
                ShoppingList(
                    id = summary.id,
                    name = summary.name,
                    colorHex = summary.colorHex,
                    isArchived = summary.isArchived,
                    taxSetting = TaxSetting(
                        mode = TaxMode.valueOf(summary.taxMode),
                        defaultRatePercent = BigDecimal(summary.taxRatePercent)
                    ),
                    budget = summary.budgetMinorUnits?.let {
                        Money.fromMinorUnits(it, summary.currencyCode)
                    },
                    currencyCode = summary.currencyCode,
                    itemCount = summary.totalItems,
                    checkedItemCount = summary.checkedItems,
                    createdAt = summary.createdAt,
                    updatedAt = summary.updatedAt
                )
            }
        }
    }

    override fun getListById(id: String): Flow<ShoppingList?> {
        return shoppingListDao.getListSummaryById(id).map { summary ->
            summary?.let { toDomain(it) }
        }
    }

    override suspend fun getListByIdSync(id: String): ShoppingList? {
        return shoppingListDao.getListSummaryByIdSync(id)?.let { toDomain(it) }
    }

    override suspend fun createList(list: ShoppingList) {
        shoppingListDao.insertList(toEntity(list))
    }

    override suspend fun updateList(list: ShoppingList) {
        shoppingListDao.updateList(toEntity(list.copy(updatedAt = System.currentTimeMillis())))
    }

    override suspend fun deleteList(id: String) {
        shoppingListDao.deleteListById(id)
    }

    override suspend fun duplicateList(id: String, newName: String) {
        val original = shoppingListDao.getListByIdSync(id) ?: return
        val newListId = UUID.randomUUID().toString()
        val duplicatedList = original.copy(
            id = newListId,
            name = newName,
            isArchived = false,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        shoppingListDao.insertList(duplicatedList)

        // Copy all items from original to duplicated list
        val originalItems = listItemDao.getItemsForList(id).firstOrNull() ?: emptyList()
        val duplicatedItems = originalItems.map { item ->
            item.copy(
                id = UUID.randomUUID().toString(),
                listId = newListId,
                isChecked = false, // Reset checked status on duplicate
                createdAt = System.currentTimeMillis()
            )
        }
        if (duplicatedItems.isNotEmpty()) {
            listItemDao.insertItems(duplicatedItems)
        }
    }

    override suspend fun setArchived(id: String, isArchived: Boolean) {
        val original = shoppingListDao.getListByIdSync(id) ?: return
        shoppingListDao.updateList(original.copy(isArchived = isArchived, updatedAt = System.currentTimeMillis()))
    }

    private fun toDomain(summary: com.grocerypal.data.local.dao.ShoppingListSummary): ShoppingList {
        return ShoppingList(
            id = summary.id,
            name = summary.name,
            colorHex = summary.colorHex,
            isArchived = summary.isArchived,
            taxSetting = TaxSetting(
                mode = try {
                    TaxMode.valueOf(summary.taxMode)
                } catch (_: Exception) {
                    TaxMode.TAX_EXCLUSIVE
                },
                defaultRatePercent = try {
                    BigDecimal(summary.taxRatePercent)
                } catch (_: Exception) {
                    BigDecimal.ZERO
                }
            ),
            budget = summary.budgetMinorUnits?.let { Money.fromMinorUnits(it, summary.currencyCode) },
            currencyCode = summary.currencyCode,
            itemCount = summary.totalItems,
            checkedItemCount = summary.checkedItems,
            createdAt = summary.createdAt,
            updatedAt = summary.updatedAt
        )
    }

    private fun toDomain(entity: ShoppingListEntity): ShoppingList {
        return ShoppingList(
            id = entity.id,
            name = entity.name,
            colorHex = entity.colorHex,
            isArchived = entity.isArchived,
            taxSetting = TaxSetting(
                mode = try {
                    TaxMode.valueOf(entity.taxMode)
                } catch (_: Exception) {
                    TaxMode.TAX_EXCLUSIVE
                },
                defaultRatePercent = try {
                    BigDecimal(entity.taxRatePercent)
                } catch (_: Exception) {
                    BigDecimal.ZERO
                }
            ),
            budget = entity.budgetMinorUnits?.let { Money.fromMinorUnits(it, entity.currencyCode) },
            currencyCode = entity.currencyCode,
            itemCount = 0,
            checkedItemCount = 0,
            createdAt = entity.createdAt,
            updatedAt = entity.updatedAt
        )
    }

    private fun toEntity(domain: ShoppingList): ShoppingListEntity {
        return ShoppingListEntity(
            id = domain.id,
            name = domain.name,
            colorHex = domain.colorHex,
            isArchived = domain.isArchived,
            taxMode = domain.taxSetting.mode.name,
            taxRatePercent = domain.taxSetting.defaultRatePercent.toPlainString(),
            budgetMinorUnits = domain.budget?.toMinorUnits(),
            currencyCode = domain.currencyCode,
            createdAt = domain.createdAt,
            updatedAt = domain.updatedAt
        )
    }
}
