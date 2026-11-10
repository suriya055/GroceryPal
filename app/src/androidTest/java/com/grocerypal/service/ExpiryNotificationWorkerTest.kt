package com.grocerypal.service

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.grocerypal.data.local.GroceryPalDatabase
import com.grocerypal.data.local.entity.PantryItemEntity
import com.grocerypal.data.preferences.UserPreferencesRepository
import com.grocerypal.data.preferences.UserPreferencesRepositoryImpl
import com.grocerypal.util.ExpirySelectionHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExpiryNotificationWorkerTest {

    private lateinit var context: Context
    private lateinit var database: GroceryPalDatabase
    private lateinit var preferencesRepo: UserPreferencesRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, GroceryPalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        preferencesRepo = UserPreferencesRepositoryImpl(context)
    }

    @After
    fun tearDown() = runTest {
        preferencesRepo.updateDaysBeforeExpiry(3) // Reset to default
        database.close()
    }

    @Test
    fun testWorkerStoredSettingChangesItemSelection() = runTest {
        val now = System.currentTimeMillis()
        val oneDayMs = 86_400_000L

        val pantryDao = database.pantryItemDao()
        pantryDao.insertPantryItem(
            PantryItemEntity("item-1d", "Milk", "1", "L", "c1", "Dairy", now + oneDayMs)
        )
        pantryDao.insertPantryItem(
            PantryItemEntity("item-4d", "Cheese", "1", "PACK", "c1", "Dairy", now + (4 * oneDayMs))
        )

        // 1. Set daysBeforeExpiry = 1 in DataStore
        preferencesRepo.updateDaysBeforeExpiry(1)
        val storedDays1 = preferencesRepo.userPreferencesFlow.first().daysBeforeExpiryToNotify
        assertEquals(1, storedDays1)

        val allItems = pantryDao.getExpiringPantryItemsSync(Long.MAX_VALUE)
        val selected1 = ExpirySelectionHelper.selectExpiringItems(allItems, now, storedDays1)
        // Only Milk (within 1 day) is selected
        assertEquals(1, selected1.size)
        assertEquals("Milk", selected1[0].name)

        // 2. Set daysBeforeExpiry = 5 in DataStore
        preferencesRepo.updateDaysBeforeExpiry(5)
        val storedDays5 = preferencesRepo.userPreferencesFlow.first().daysBeforeExpiryToNotify
        assertEquals(5, storedDays5)

        val selected5 = ExpirySelectionHelper.selectExpiringItems(allItems, now, storedDays5)
        // Both Milk and Cheese (within 5 days) are selected
        assertEquals(2, selected5.size)
        assertEquals("Milk", selected5[0].name)
        assertEquals("Cheese", selected5[1].name)
    }

    @Test
    fun testSchedulePeriodicCheckEnqueuesSingleUniqueWorkWithoutDuplicates() {
        val workManager = androidx.work.WorkManager.getInstance(context)

        // Trigger schedulePeriodicCheck multiple times as happens on multiple app launches
        ExpiryNotificationWorker.schedulePeriodicCheck(context)
        ExpiryNotificationWorker.schedulePeriodicCheck(context)
        ExpiryNotificationWorker.schedulePeriodicCheck(context)

        val workInfos = workManager.getWorkInfosForUniqueWork(ExpiryNotificationWorker.WORK_NAME).get()
        assertEquals("Exactly one unique periodic work item must be enqueued", 1, workInfos.size)
        val workInfo = workInfos[0]
        assertTrue(
            "Periodic work must be in active state (ENQUEUED, RUNNING, or BLOCKED)",
            workInfo.state == androidx.work.WorkInfo.State.ENQUEUED ||
                workInfo.state == androidx.work.WorkInfo.State.RUNNING ||
                workInfo.state == androidx.work.WorkInfo.State.BLOCKED
        )
    }
}
