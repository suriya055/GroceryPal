package com.grocerypal.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.grocerypal.data.local.entity.PantryItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PantryItemDao {

    @Query("SELECT * FROM pantry_items ORDER BY updatedAt DESC")
    fun getAllPantryItems(): Flow<List<PantryItemEntity>>

    @Query("SELECT * FROM pantry_items ORDER BY updatedAt DESC")
    suspend fun getAllPantryItemsSync(): List<PantryItemEntity>

    @Query("SELECT * FROM pantry_items WHERE id = :id")
    suspend fun getPantryItemById(id: String): PantryItemEntity?

    @Query(
        """
        SELECT * FROM pantry_items 
        WHERE expiryDateEpochMs IS NOT NULL AND expiryDateEpochMs <= :thresholdEpochMs 
        ORDER BY expiryDateEpochMs ASC
        """
    )
    fun getExpiringPantryItems(thresholdEpochMs: Long): Flow<List<PantryItemEntity>>

    @Query(
        """
        SELECT * FROM pantry_items 
        WHERE expiryDateEpochMs IS NOT NULL AND expiryDateEpochMs <= :thresholdEpochMs 
        ORDER BY expiryDateEpochMs ASC
        """
    )
    suspend fun getExpiringPantryItemsSync(thresholdEpochMs: Long): List<PantryItemEntity>

    @Query(
        """
        SELECT * FROM pantry_items 
        WHERE lowStockThreshold IS NOT NULL AND CAST(quantity AS REAL) <= CAST(lowStockThreshold AS REAL)
        ORDER BY name ASC
        """
    )
    fun getLowStockPantryItems(): Flow<List<PantryItemEntity>>

    @Query(
        """
        SELECT * FROM pantry_items 
        WHERE lowStockThreshold IS NOT NULL AND CAST(quantity AS REAL) <= CAST(lowStockThreshold AS REAL)
        ORDER BY name ASC
        """
    )
    suspend fun getLowStockPantryItemsSync(): List<PantryItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPantryItem(item: PantryItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPantryItems(items: List<PantryItemEntity>)

    @Update
    suspend fun updatePantryItem(item: PantryItemEntity)

    @Delete
    suspend fun deletePantryItem(item: PantryItemEntity)

    @Query("DELETE FROM pantry_items WHERE id = :id")
    suspend fun deletePantryItemById(id: String)

    @Query("DELETE FROM pantry_items")
    suspend fun deleteAll()
}
