package com.ronansat.mobile.mqtt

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
import com.ronansat.mobile.R
import com.ronansat.mobile.ui.MainActivity
import com.ronansat.mobile.util.AppForegroundTracker

/**
 * Posts a background-only notification for countdown messages when the student has granted
 * POST_NOTIFICATIONS and enabled live notifications in Settings.
 * Syllabus: Ch13 IoT
 * Syllabus: Ch11 Internet (runtime permissions)
 */
object LiveRoomNotifier {

    private const val NOTIFICATION_ID = 4301

    fun post(context: Context, message: LiveMessage) {
        if (AppForegroundTracker.isForeground.value) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return

        createChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_IMMUTABLE else 0
        val pendingIntent = PendingIntent.getActivity(context, 0, intent, flags)
        val notification = NotificationCompat.Builder(context, context.getString(R.string.live_notification_channel))
            .setSmallIcon(R.drawable.ic_live)
            .setContentTitle(context.getString(R.string.live_notification_title))
            .setContentText(message.text)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            context.getString(R.string.live_notification_channel),
            context.getString(R.string.live_notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        )
        val manager = context.getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannel(channel)
    }
}
