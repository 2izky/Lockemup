package com.lockemup.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.lockemup.app.MainActivity

object NotificationHelper {
    const val CHANNEL_COOLDOWN = "lockemup_cooldown_channel"
    const val CHANNEL_WARNING = "lockemup_warning_channel"

    const val NOTIFICATION_ID_COOLDOWN = 1001
    const val NOTIFICATION_ID_WARNING = 1002

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return

            val cooldownChannel = NotificationChannel(
                CHANNEL_COOLDOWN,
                "Mode Kunci Istirahat",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Menampilkan sisa waktu kunci layar selama istirahat 10 menit."
                setShowBadge(false)
            }

            val warningChannel = NotificationChannel(
                CHANNEL_WARNING,
                "Peringatan Doom Scrolling",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Memberi peringatan sebelum HP dikunci otomatis."
            }

            manager.createNotificationChannel(cooldownChannel)
            manager.createNotificationChannel(warningChannel)
        }
    }

    fun buildCooldownNotification(context: Context, remainingFormatted: String): Notification {
        ensureChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_COOLDOWN)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("Lockemup: HP sedang dikunci")
            .setContentText("Sisa waktu istirahat: $remainingFormatted")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    fun showWarningNotification(context: Context, remainingMinutes: Int) {
        ensureChannels(context)
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val minuteLabel = if (remainingMinutes <= 1) "kurang dari 1 menit" else "$remainingMinutes menit"

        val notification = NotificationCompat.Builder(context, CHANNEL_WARNING)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Terdeteksi Doom Scrolling!")
            .setContentText("Istirahat yuk — $minuteLabel lagi HP akan dikunci otomatis.")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        try {
            manager.notify(NOTIFICATION_ID_WARNING, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS permission not granted on Android 13+
        }
    }
}
