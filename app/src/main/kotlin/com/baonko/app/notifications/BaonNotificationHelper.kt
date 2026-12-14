package com.baonko.app.notifications

import android.Manifest
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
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
     * Returns true if the runtime POST_NOTIFICATIONS permission is granted (or not required on < API 33).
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
     * Returns true if runtime permission is granted, app notifications are enabled,
     * and our reminder channel is not muted by the user.
     */
    fun canPostNotifications(context: Context): Boolean {
        ensureChannelExists(context)
        if (!hasNotificationPermission(context)) {
            return false
        }
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            return false
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = manager.getNotificationChannel(CHANNEL_ID)
        return channel?.importance != NotificationManager.IMPORTANCE_NONE
    }

    /**
     * Opens the system notification settings screen for this app.
     */
    fun openNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            // Ignore on devices without a matching settings handler
        }
    }

    /**
     * Posts the daily reminder notification if permission has been granted and notifications are enabled.
     */
    fun showDailyReminderNotification(
        context: Context,
        userName: String,
        balanceText: String
    ): Boolean {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        if (!canPostNotifications(context)) {
            return false
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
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

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
