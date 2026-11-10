package com.grocerypal.domain.repository

import com.grocerypal.domain.model.CategorySpend
import com.grocerypal.domain.model.ItemPriceHistoryPoint
import com.grocerypal.domain.model.MonthlySpend
import com.grocerypal.domain.model.ShoppingTrip
import kotlinx.coroutines.flow.Flow

interface ShoppingTripRepository {

    suspend fun finishTrip(
        listId: String,
        storeName: String?,
        carryOverUnchecked: Boolean,
        newListName: String? = null
    ): String

    fun getAllTrips(): Flow<List<ShoppingTrip>>

    suspend fun getTripById(tripId: String): ShoppingTrip?

    fun getMonthlySpending(): Flow<List<MonthlySpend>>

    fun getCategorySpending(): Flow<List<CategorySpend>>

    fun getPriceHistoryForItem(itemName: String): Flow<List<ItemPriceHistoryPoint>>

    fun getTotalUnpricedItemsCount(): Flow<Int>
}
