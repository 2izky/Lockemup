package com.lockemup.app.service

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.content.ContextCompat
import com.lockemup.app.data.LockemupPreferences
import com.lockemup.app.domain.LockemupStateHolder
import kotlin.math.ceil

/**
 * Foreground service that enforces the 10-minute cooldown lock overlay until expiration.
 * Switches smoothly between FULLSCREEN lock and compact floating EMERGENCY_PILL banner
 * while the user is using the Phone/Dialer app.
 */
class LockGuardService : Service() {

    private lateinit var prefs: LockemupPreferences
    private lateinit var overlayManager: LockOverlayManager
    private val handler = Handler(Looper.getMainLooper())

    private var lockUntilEpochMs: Long = 0L
    private var totalLockDurationMs: Long = 10 * 60 * 1000L
    private var inEmergencyMode: Boolean = false
    private var emergencyGraceUntilMs: Long = 0L

    private val tickRunnable = object : Runnable {
        override fun run() {
            val now = System.currentTimeMillis()
            val remaining = lockUntilEpochMs - now
            if (remaining <= 0L) {
                finishLock()
                return
            }

            if (inEmergencyMode) {
                if (overlayManager.currentMode != LockOverlayManager.Mode.EMERGENCY_PILL) {
                    overlayManager.showEmergencyBanner(totalLockDurationMs, remaining)
                } else {
                    overlayManager.updateCountdown(remaining)
                }
            } else {
                if (overlayManager.currentMode != LockOverlayManager.Mode.FULLSCREEN) {
                    overlayManager.showFullscreen(totalLockDurationMs, remaining)
                } else {
                    overlayManager.updateCountdown(remaining)
                }
            }

            val formatted = formatDuration(remaining)
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager?.notify(
                NotificationHelper.NOTIFICATION_ID_COOLDOWN,
                NotificationHelper.buildCooldownNotification(this@LockGuardService, formatted)
            )

            val currentSnapshot = LockemupStateHolder.snapshot.value
            LockemupStateHolder.updateSnapshot(
                currentSnapshot.copy(
                    lockUntilEpochMs = lockUntilEpochMs,
                    lockRemainingMs = remaining
                )
            )

            handler.postDelayed(this, 500L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = LockemupPreferences(this)
        overlayManager = LockOverlayManager(
            context = this,
            onEmergencyRequested = {
                val now = System.currentTimeMillis()
                inEmergencyMode = true
                // 2.5s grace window while Android launches the Phone/Dialer app
                emergencyGraceUntilMs = now + 2500L
                val remaining = (lockUntilEpochMs - now).coerceAtLeast(0L)
                if (remaining > 0L) {
                    overlayManager.showEmergencyBanner(totalLockDurationMs, remaining)
                }
            },
            onReturnToLockRequested = {
                val now = System.currentTimeMillis()
                inEmergencyMode = false
                emergencyGraceUntilMs = 0L
                val remaining = (lockUntilEpochMs - now).coerceAtLeast(0L)
                if (remaining > 0L) {
                    overlayManager.showFullscreen(totalLockDurationMs, remaining)
                } else {
                    finishLock()
                }
            }
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val now = System.currentTimeMillis()

        when (intent?.action) {
            ACTION_PAUSE_FOR_EMERGENCY -> {
                inEmergencyMode = true
                val remaining = (prefs.lockUntilEpochMs - now).coerceAtLeast(0L)
                if (remaining > 0L) {
                    overlayManager.showEmergencyBanner(totalLockDurationMs, remaining)
                }
                return START_STICKY
            }

            ACTION_RESUME_OVERLAY -> {
                // Don't snap back to fullscreen while Phone app is still launching
                if (inEmergencyMode && now < emergencyGraceUntilMs) {
                    return START_STICKY
                }
                inEmergencyMode = false
                lockUntilEpochMs = prefs.lockUntilEpochMs
                val remaining = lockUntilEpochMs - now
                if (remaining > 0L) {
                    overlayManager.showFullscreen(totalLockDurationMs, remaining)
                } else {
                    finishLock()
                }
                return START_STICKY
            }

            else -> {
                val requestedUntil = intent?.getLongExtra(EXTRA_LOCK_UNTIL_EPOCH_MS, 0L) ?: 0L
                val requestedDuration = intent?.getLongExtra(EXTRA_TOTAL_DURATION_MS, 0L) ?: 0L

                lockUntilEpochMs = maxOf(requestedUntil, prefs.lockUntilEpochMs)
                if (lockUntilEpochMs <= now) {
                    stopSelf()
                    return START_NOT_STICKY
                }

                prefs.lockUntilEpochMs = lockUntilEpochMs
                totalLockDurationMs = if (requestedDuration > 0L) {
                    requestedDuration
                } else {
                    (lockUntilEpochMs - now).coerceAtLeast(1000L)
                }
                inEmergencyMode = false
                emergencyGraceUntilMs = 0L

                startForegroundCompat(formatDuration(lockUntilEpochMs - now))
                overlayManager.showFullscreen(totalLockDurationMs, lockUntilEpochMs - now)

                handler.removeCallbacks(tickRunnable)
                handler.post(tickRunnable)
                return START_STICKY
            }
        }
    }

    private fun startForegroundCompat(remainingFormatted: String) {
        val notification = NotificationHelper.buildCooldownNotification(this, remainingFormatted)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NotificationHelper.NOTIFICATION_ID_COOLDOWN,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NotificationHelper.NOTIFICATION_ID_COOLDOWN, notification)
        }
    }

    private fun finishLock() {
        handler.removeCallbacks(tickRunnable)
        overlayManager.hide()
        prefs.clearLock()
        val current = LockemupStateHolder.snapshot.value
        LockemupStateHolder.updateSnapshot(
            current.copy(lockUntilEpochMs = 0L, lockRemainingMs = 0L)
        )
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacks(tickRunnable)
        overlayManager.hide()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun formatDuration(ms: Long): String {
        val totalSeconds = ceil(ms.coerceAtLeast(0L) / 1000.0).toLong()
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format("%02d:%02d", minutes, seconds)
    }

    companion object {
        const val ACTION_START_LOCK = "com.lockemup.app.ACTION_START_LOCK"
        const val ACTION_PAUSE_FOR_EMERGENCY = "com.lockemup.app.ACTION_PAUSE_FOR_EMERGENCY"
        const val ACTION_RESUME_OVERLAY = "com.lockemup.app.ACTION_RESUME_OVERLAY"

        const val EXTRA_LOCK_UNTIL_EPOCH_MS = "extra_lock_until_epoch_ms"
        const val EXTRA_TOTAL_DURATION_MS = "extra_total_duration_ms"

        fun startLock(context: Context, lockUntilEpochMs: Long, totalDurationMs: Long) {
            val intent = Intent(context, LockGuardService::class.java).apply {
                action = ACTION_START_LOCK
                putExtra(EXTRA_LOCK_UNTIL_EPOCH_MS, lockUntilEpochMs)
                putExtra(EXTRA_TOTAL_DURATION_MS, totalDurationMs)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun resumeOverlayAfterEmergency(context: Context) {
            val intent = Intent(context, LockGuardService::class.java).apply {
                action = ACTION_RESUME_OVERLAY
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Exception) {
                // Ignore if service not allowed to start
            }
        }
    }
}
