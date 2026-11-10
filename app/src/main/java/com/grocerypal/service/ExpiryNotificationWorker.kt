package com.grocerypal.service

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.grocerypal.MainActivity
import com.grocerypal.data.local.GroceryPalDatabase
import com.grocerypal.data.preferences.dataStore
import com.grocerypal.util.NotificationHelper
import kotlinx.coroutines.flow.firstOrNull
import java.util.concurrent.TimeUnit

class ExpiryNotificationWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        // Respect Android 13+ POST_NOTIFICATIONS permission
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permissionCheck = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            )
            if (permissionCheck != PackageManager.PERMISSION_GRANTED) {
                // Permission not granted by user, gracefully succeed without posting
                return Result.success()
            }
        }

        val db = GroceryPalDatabase.build(context)
        val pantryDao = db.pantryItemDao()

        // Read configured days before expiry from DataStore (default 3)
        val prefs = context.dataStore.data.firstOrNull()
        val daysBeforeExpiry = prefs?.get(androidx.datastore.preferences.core.intPreferencesKey("days_before_expiry")) ?: 3

        val now = System.currentTimeMillis()
        val allItemsWithExpiry = pantryDao.getExpiringPantryItemsSync(Long.MAX_VALUE)
        val expiringItems = com.grocerypal.util.ExpirySelectionHelper.selectExpiringItems(
            items = allItemsWithExpiry,
            currentEpochMs = now,
            daysBeforeExpiry = daysBeforeExpiry
        )

        if (expiringItems.isNotEmpty()) {
            NotificationHelper.createNotificationChannels(context)

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val title = if (expiringItems.size == 1) {
                "Pantry Alert: 1 item expiring soon"
            } else {
                "Pantry Alert: ${expiringItems.size} items expiring soon"
            }

            val itemNames = expiringItems.take(3).joinToString(", ") { it.name }
            val contentText = if (expiringItems.size > 3) {
                "$itemNames, and ${expiringItems.size - 3} more"
            } else {
                itemNames
            }

            val builder = NotificationCompat.Builder(context, NotificationHelper.CHANNEL_EXPIRY_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(contentText)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)

            try {
                NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
            } catch (_: SecurityException) {
                // Graceful fallback if permission was revoked between check and notify
            }
        }

        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "grocerypal_pantry_expiry_check"
        private const val NOTIFICATION_ID = 1001

        fun schedulePeriodicCheck(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .build()

            val workRequest = PeriodicWorkRequestBuilder<ExpiryNotificationWorker>(
                24, TimeUnit.HOURS
            ).setConstraints(constraints).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )
        }
    }
}
