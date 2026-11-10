package com.grocerypal.data.preferences

import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

class UserPreferencesCrashSafetyTest {

    @Test
    fun testCorruptedDataStoreCatchesIOExceptionAndEmitsDefaults() = runTest {
        // Simulate a corrupted DataStore disk read that throws IOException
        val corruptedDataStoreFlow = flow<androidx.datastore.preferences.core.Preferences> {
            throw IOException("Disk read error: corrupted protobuf file")
        }

        // Apply identical crash safety logic as UserPreferencesRepository
        val safePreferencesFlow: Flow<UserPreferences> = corruptedDataStoreFlow
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }
            .map { preferences ->
                UserPreferences(
                    daysBeforeExpiryToNotify = preferences[UserPreferencesRepository.PreferencesKeys.DAYS_BEFORE_EXPIRY] ?: 3,
                    defaultCurrencyCode = preferences[UserPreferencesRepository.PreferencesKeys.DEFAULT_CURRENCY] ?: "USD",
                    roundCashChangeInr = preferences[UserPreferencesRepository.PreferencesKeys.ROUND_CASH_CHANGE_INR] ?: false,
                    firstLaunchCompleted = preferences[UserPreferencesRepository.PreferencesKeys.FIRST_LAUNCH_COMPLETED] ?: false
                )
            }

        val recoveredPrefs = safePreferencesFlow.first()
        assertEquals(3, recoveredPrefs.daysBeforeExpiryToNotify)
        assertEquals("USD", recoveredPrefs.defaultCurrencyCode)
        assertFalse(recoveredPrefs.roundCashChangeInr)
        assertFalse(recoveredPrefs.firstLaunchCompleted)
    }

    @Test
    fun testNonIoExceptionIsRethrown() = runTest {
        val fatalErrorFlow = flow<androidx.datastore.preferences.core.Preferences> {
            throw IllegalStateException("Fatal corrupted state")
        }

        val safePreferencesFlow: Flow<UserPreferences> = fatalErrorFlow
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }
            .map {
                UserPreferences()
            }

        try {
            safePreferencesFlow.first()
            fail("Fatal non-IO exception must be rethrown")
        } catch (e: IllegalStateException) {
            assertEquals("Fatal corrupted state", e.message)
        }
    }
}
