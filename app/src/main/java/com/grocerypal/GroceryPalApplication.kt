package com.grocerypal

import android.app.Application
import com.grocerypal.service.ExpiryNotificationWorker
import com.grocerypal.util.NotificationHelper
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class GroceryPalApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannels(this)
        ExpiryNotificationWorker.schedulePeriodicCheck(this)
    }
}
