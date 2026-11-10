package com.grocerypal.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.grocerypal.data.local.entity.ListItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ListItemDao {

    @Query(
        """
        SELECT * FROM list_items 
        WHERE listId = :listId 
        ORDER BY isChecked ASC, sortOrder ASC, createdAt DESC
        """
    )
    fun getItemsForList(listId: String): Flow<List<ListItemEntity>>

    @Query("SELECT * FROM list_items WHERE listId = :listId")
    suspend fun getItemsForListSync(listId: String): List<ListItemEntity>

    @Query("SELECT * FROM list_items WHERE id = :id")
    suspend fun getItemById(id: String): ListItemEntity?

    @Query("SELECT DISTINCT name FROM list_items ORDER BY name ASC")
    fun getDistinctItemNames(): Flow<List<String>>

    data class HistoricalPriceRecord(
        val pricePerUnitMinorUnits: Long,
        val pricingUnit: String
    )

    @Query(
        """
        SELECT pricePerUnitMinorUnits, pricingUnit FROM list_items 
        WHERE (:excludeItemId IS NULL OR id != :excludeItemId)
          AND LOWER(TRIM(name)) = LOWER(TRIM(:name)) 
          AND pricePerUnitMinorUnits IS NOT NULL 
        ORDER BY createdAt DESC LIMIT 1
        """
    )
    suspend fun getLatestPriceRecordForItemName(name: String, excludeItemId: String? = null): HistoricalPriceRecord?

    @Query(
        """
        SELECT pricePerUnitMinorUnits FROM list_items 
        WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name)) AND pricePerUnitMinorUnits IS NOT NULL 
        ORDER BY createdAt DESC LIMIT 1
        """
    )
    suspend fun getLatestPriceForItemName(name: String): Long?

    /**
     * Finds previous item name associated with a scanned barcode.
     * Barcode is stored inside the `notes` column formatted as "Barcode: <code>".
     * Known limits: Unindexed substring query; potential collision if notes contain coincident digits.
     */
    @Query(
        """
        SELECT name FROM list_items 
        WHERE notes LIKE '%' || :code || '%' 
        ORDER BY createdAt DESC LIMIT 1
        """
    )
    suspend fun findItemNameByBarcode(code: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: ListItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<ListItemEntity>)

    @Update
    suspend fun updateItem(item: ListItemEntity)

    @Update
    suspend fun updateItems(items: List<ListItemEntity>)

    @Query("UPDATE list_items SET sortOrder = :sortOrder WHERE id = :id")
    suspend fun updateItemSortOrder(id: String, sortOrder: Int)

    @Query("UPDATE list_items SET isChecked = :isChecked WHERE id = :id")
    suspend fun setItemChecked(id: String, isChecked: Boolean)

    @Delete
    suspend fun deleteItem(item: ListItemEntity)

    @Query("DELETE FROM list_items WHERE id = :id")
    suspend fun deleteItemById(id: String)
}
