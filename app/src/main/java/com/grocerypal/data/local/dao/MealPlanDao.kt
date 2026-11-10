package com.grocerypal.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.grocerypal.data.local.entity.MealPlanEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MealPlanDao {

    @Query("SELECT * FROM meal_plan_entries ORDER BY day_of_week ASC, meal_type ASC")
    fun getAllEntries(): Flow<List<MealPlanEntryEntity>>

    @Query("SELECT * FROM meal_plan_entries ORDER BY day_of_week ASC, meal_type ASC")
    suspend fun getAllEntriesSync(): List<MealPlanEntryEntity>

    @Query("SELECT * FROM meal_plan_entries WHERE day_of_week = :dayOfWeek ORDER BY meal_type ASC")
    fun getEntriesForDay(dayOfWeek: Int): Flow<List<MealPlanEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: MealPlanEntryEntity)

    @Query("DELETE FROM meal_plan_entries WHERE id = :id")
    suspend fun deleteEntryById(id: String)

    @Query("DELETE FROM meal_plan_entries")
    suspend fun clearAll()

    @Query("DELETE FROM meal_plan_entries")
    suspend fun deleteAll()
}
