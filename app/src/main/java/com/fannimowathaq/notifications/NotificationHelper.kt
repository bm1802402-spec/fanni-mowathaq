package com.fannimowathaq.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.fannimowathaq.MainActivity
import com.fannimowathaq.R
import android.app.PendingIntent
import android.content.Intent

const val BOOKINGS_CHANNEL_ID = "fanni_mowathaq_bookings"

object NotificationHelper {

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                BOOKINGS_CHANNEL_ID,
                "تحديثات الطلبات",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات حالة الحجوزات والطلبات الجديدة"
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    fun show(context: Context, title: String, body: String, notificationId: Int = System.currentTimeMillis().toInt()) {
        ensureChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, BOOKINGS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        NotificationManagerCompat.from(context).apply {
            // Caller must already hold POST_NOTIFICATIONS permission on Android 13+;
            // MainActivity requests it on launch before any notification is shown.
            try {
                notify(notificationId, notification)
            } catch (e: SecurityException) {
                // Permission not granted yet — silently skip rather than crash.
            }
        }
    }
}
