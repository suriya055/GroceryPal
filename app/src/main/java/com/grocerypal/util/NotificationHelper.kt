package com.grocerypal.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

object NotificationHelper {

    const val CHANNEL_EXPIRY_ID = "grocerypal_expiry_channel"
    private const val CHANNEL_EXPIRY_NAME = "Pantry Expiry Alerts"
    private const val CHANNEL_EXPIRY_DESC = "Notifications for items in your pantry approaching their expiration date"

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(CHANNEL_EXPIRY_ID, CHANNEL_EXPIRY_NAME, importance).apply {
                description = CHANNEL_EXPIRY_DESC
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
}
