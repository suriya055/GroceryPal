package com.grocerypal.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.grocerypal.data.local.entity.ShoppingTripEntity
import com.grocerypal.data.local.entity.TripItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ShoppingTripDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrip(trip: ShoppingTripEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTripItems(items: List<TripItemEntity>)

    @Query("SELECT * FROM shopping_trips ORDER BY tripDateEpochMs DESC")
    fun getAllTrips(): Flow<List<ShoppingTripEntity>>

    @Query("SELECT * FROM shopping_trips ORDER BY tripDateEpochMs DESC")
    suspend fun getAllTripsSync(): List<ShoppingTripEntity>

    @Query("SELECT * FROM shopping_trips WHERE id = :tripId")
    suspend fun getTripById(tripId: String): ShoppingTripEntity?

    @Query("SELECT * FROM trip_items WHERE tripId = :tripId")
    fun getItemsForTrip(tripId: String): Flow<List<TripItemEntity>>

    @Query("SELECT * FROM trip_items WHERE tripId = :tripId")
    suspend fun getItemsForTripSync(tripId: String): List<TripItemEntity>

    @Query("SELECT * FROM trip_items")
    suspend fun getAllTripItemsSync(): List<TripItemEntity>

    data class MonthlySpendRow(
        val month: String,
        val totalMinorUnits: Long,
        val currencyCode: String
    )

    @Query(
        """
        SELECT 
            strftime('%Y-%m', datetime(tripDateEpochMs / 1000, 'unixepoch')) AS month,
            SUM(grandTotalMinorUnits) AS totalMinorUnits,
            currencyCode
        FROM shopping_trips
        GROUP BY month, currencyCode
        ORDER BY month DESC
        """
    )
    fun getMonthlySpending(): Flow<List<MonthlySpendRow>>

    data class CategorySpendRow(
        val categoryId: String,
        val categoryName: String,
        val totalMinorUnits: Long,
        val unpricedItemCount: Int
    )

    @Query(
        """
        SELECT 
            categoryId,
            categoryName,
            COALESCE(SUM(lineTotalMinorUnits), 0) AS totalMinorUnits,
            SUM(CASE WHEN lineTotalMinorUnits IS NULL THEN 1 ELSE 0 END) AS unpricedItemCount
        FROM trip_items
        GROUP BY categoryId, categoryName
        ORDER BY totalMinorUnits DESC
        """
    )
    fun getSpendingByCategory(): Flow<List<CategorySpendRow>>

    data class ItemPriceHistoryRow(
        val tripDateEpochMs: Long,
        val storeName: String?,
        val pricePerUnitMinorUnits: Long,
        val pricingUnit: String,
        val currencyCode: String
    )

    @Query(
        """
        SELECT 
            st.tripDateEpochMs,
            st.storeName,
            ti.pricePerUnitMinorUnits,
            ti.pricingUnit,
            st.currencyCode
        FROM trip_items ti
        JOIN shopping_trips st ON ti.tripId = st.id
        WHERE LOWER(TRIM(ti.name)) = LOWER(TRIM(:itemName))
          AND ti.pricePerUnitMinorUnits IS NOT NULL
        ORDER BY st.tripDateEpochMs ASC
        """
    )
    fun getPriceHistoryForItem(itemName: String): Flow<List<ItemPriceHistoryRow>>

    @Query(
        """
        SELECT COUNT(*) FROM trip_items 
        WHERE pricePerUnitMinorUnits IS NULL
        """
    )
    fun getTotalUnpricedItemsCount(): Flow<Int>

    @Transaction
    suspend fun recordTripWithItems(trip: ShoppingTripEntity, items: List<TripItemEntity>) {
        insertTrip(trip)
        if (items.isNotEmpty()) {
            insertTripItems(items)
        }
    }

    @Query("DELETE FROM shopping_trips")
    suspend fun deleteAllTrips()

    @Query("DELETE FROM trip_items")
    suspend fun deleteAllTripItems()
}
