package com.grocerypal.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.grocerypal.data.local.entity.ShoppingListEntity
import kotlinx.coroutines.flow.Flow

data class ShoppingListSummary(
    val id: String,
    val name: String,
    val colorHex: String,
    val isArchived: Boolean,
    val taxMode: String,
    val taxRatePercent: String,
    val budgetMinorUnits: Long?,
    val currencyCode: String,
    val createdAt: Long,
    val updatedAt: Long,
    val totalItems: Int,
    val checkedItems: Int
)

@Dao
interface ShoppingListDao {

    @Query(
        """
        SELECT 
            l.id, l.name, l.colorHex, l.isArchived, l.taxMode, l.taxRatePercent, 
            l.budgetMinorUnits, l.currencyCode, l.createdAt, l.updatedAt,
            COUNT(i.id) AS totalItems,
            COALESCE(SUM(CASE WHEN i.isChecked = 1 THEN 1 ELSE 0 END), 0) AS checkedItems
        FROM shopping_lists l
        LEFT JOIN list_items i ON l.id = i.listId
        WHERE l.isArchived = 0
        GROUP BY l.id
        ORDER BY l.updatedAt DESC
        """
    )
    fun getActiveListSummaries(): Flow<List<ShoppingListSummary>>

    @Query(
        """
        SELECT 
            l.id, l.name, l.colorHex, l.isArchived, l.taxMode, l.taxRatePercent, 
            l.budgetMinorUnits, l.currencyCode, l.createdAt, l.updatedAt,
            COUNT(i.id) AS totalItems,
            COALESCE(SUM(CASE WHEN i.isChecked = 1 THEN 1 ELSE 0 END), 0) AS checkedItems
        FROM shopping_lists l
        LEFT JOIN list_items i ON l.id = i.listId
        WHERE l.isArchived = 1
        GROUP BY l.id
        ORDER BY l.updatedAt DESC
        """
    )
    fun getArchivedListSummaries(): Flow<List<ShoppingListSummary>>

    @Query("SELECT * FROM shopping_lists")
    suspend fun getAllListsSync(): List<ShoppingListEntity>

    @Query("SELECT * FROM shopping_lists WHERE id = :id")
    fun getListById(id: String): Flow<ShoppingListEntity?>

    @Query("SELECT * FROM shopping_lists WHERE id = :id")
    suspend fun getListByIdSync(id: String): ShoppingListEntity?

    @Query(
        """
        SELECT 
            l.id, l.name, l.colorHex, l.isArchived, l.taxMode, l.taxRatePercent, 
            l.budgetMinorUnits, l.currencyCode, l.createdAt, l.updatedAt,
            COUNT(i.id) AS totalItems,
            COALESCE(SUM(CASE WHEN i.isChecked = 1 THEN 1 ELSE 0 END), 0) AS checkedItems
        FROM shopping_lists l
        LEFT JOIN list_items i ON l.id = i.listId
        WHERE l.id = :id
        GROUP BY l.id
        """
    )
    fun getListSummaryById(id: String): Flow<ShoppingListSummary?>

    @Query(
        """
        SELECT 
            l.id, l.name, l.colorHex, l.isArchived, l.taxMode, l.taxRatePercent, 
            l.budgetMinorUnits, l.currencyCode, l.createdAt, l.updatedAt,
            COUNT(i.id) AS totalItems,
            COALESCE(SUM(CASE WHEN i.isChecked = 1 THEN 1 ELSE 0 END), 0) AS checkedItems
        FROM shopping_lists l
        LEFT JOIN list_items i ON l.id = i.listId
        WHERE l.id = :id
        GROUP BY l.id
        """
    )
    suspend fun getListSummaryByIdSync(id: String): ShoppingListSummary?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertList(list: ShoppingListEntity)

    @Update
    suspend fun updateList(list: ShoppingListEntity)

    @Delete
    suspend fun deleteList(list: ShoppingListEntity)

    @Query("DELETE FROM shopping_lists WHERE id = :id")
    suspend fun deleteListById(id: String)

    @Query("UPDATE shopping_lists SET isArchived = :isArchived, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setArchived(id: String, isArchived: Boolean, updatedAt: Long = System.currentTimeMillis())
}
