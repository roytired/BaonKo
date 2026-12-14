package com.baonko.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.baonko.app.MainActivity
import com.baonko.app.R

/**
 * Manages the BaonKo notification channel and displays daily reminder notifications.
 */
object BaonNotificationHelper {

    const val CHANNEL_ID = "baonko_daily_reminder"
    private const val CHANNEL_NAME = "Daily Baon Reminders"
    private const val CHANNEL_DESCRIPTION = "Reminds you once every 24 hours to check and log your daily baon."
    private const val NOTIFICATION_ID = 1001

    /**
     * Creates the notification channel (safe to call multiple times on Android 8+).
     */
    fun ensureChannelExists(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = CHANNEL_DESCRIPTION
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    /**
     * Returns true if the app is allowed to post notifications on this device.
     */
    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Posts the daily reminder notification if permission has been granted.
     */
    fun showDailyReminderNotification(
        context: Context,
        userName: String,
        balanceText: String
    ): Boolean {
        ensureChannelExists(context)
        if (!hasNotificationPermission(context)) {
            return false
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_baon)
            .setContentTitle("Hello $userName, check your Baon!")
            .setContentText("Your baon today is $balanceText. Tap to log allowance or purchases.")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Your baon today is $balanceText. Tap to add baon or deduct purchases."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        return true
    }
}
