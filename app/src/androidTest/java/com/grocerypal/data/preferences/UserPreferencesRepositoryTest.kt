package com.grocerypal.data.preferences

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserPreferencesRepositoryTest {

    private lateinit var repository: UserPreferencesRepository

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        repository = UserPreferencesRepositoryImpl(context)
    }

    @Test
    fun testUpdateAndReadUserPreferences() = runTest {
        // 1. Update days before expiry to 5
        repository.updateDaysBeforeExpiry(5)
        // 2. Update default currency to INR
        repository.updateDefaultCurrency("INR")
        // 3. Update round cash change to true
        repository.updateRoundCashChangeInr(true)
        // 4. Update first launch completed to true
        repository.setFirstLaunchCompleted(true)

        val prefs = repository.userPreferencesFlow.first()
        assertEquals(5, prefs.daysBeforeExpiryToNotify)
        assertEquals("INR", prefs.defaultCurrencyCode)
        assertTrue(prefs.roundCashChangeInr)
        assertTrue(prefs.firstLaunchCompleted)

        // Reset to default for test isolation
        repository.updateDaysBeforeExpiry(3)
        repository.updateDefaultCurrency("USD")
        repository.updateRoundCashChangeInr(false)
        repository.setFirstLaunchCompleted(false)
    }
}
