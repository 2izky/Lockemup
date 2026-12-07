package com.lockemup.app.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import com.lockemup.app.data.LockemupPreferences
import com.lockemup.app.domain.DoomScrollConfig
import com.lockemup.app.domain.DoomScrollTracker
import com.lockemup.app.domain.LockemupStateHolder
import com.lockemup.app.domain.TrackerAction
import kotlin.math.ceil

/**
 * AccessibilityService that monitors scroll gestures and foreground target apps
 * to detect continuous doom scrolling (default: 15 minutes) and trigger a 10-minute cooldown lock.
 *
 * Privacy: canRetrieveWindowContent is false; this service never inspects screen text or passwords.
 */
class DoomScrollAccessibilityService : AccessibilityService() {

    private lateinit var prefs: LockemupPreferences
    private val tracker = DoomScrollTracker()
    private val handler = Handler(Looper.getMainLooper())

    private var lastScrollEventTimeMs: Long = 0L
    private var defaultDialerPackage: String? = null

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val now = System.currentTimeMillis()
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    tracker.onScreenOff(now)
                    publishSnapshot(now)
                }

                Intent.ACTION_SCREEN_ON -> {
                    tracker.onScreenOn(now)
                    if (prefs.isCurrentlyLocked(now)) {
                        LockGuardService.resumeOverlayAfterEmergency(this@DoomScrollAccessibilityService)
                    }
                    publishSnapshot(now)
                }
            }
        }
    }

    private val tickRunnable = object : Runnable {
        override fun run() {
            val now = System.currentTimeMillis()
            syncConfigFromPrefs(now)

            if (prefs.isProtectionEnabled) {
                val action = tracker.onTick(now)
                handleTrackerAction(action, now)
            } else {
                tracker.resetSession()
            }

            publishSnapshot(now)
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = LockemupPreferences(this)
        defaultDialerPackage = packageManager
            .resolveActivity(Intent(Intent.ACTION_DIAL), 0)
            ?.activityInfo?.packageName
        LockemupStateHolder.setAccessibilityRunning(true)

        val now = System.currentTimeMillis()
        syncConfigFromPrefs(now)

        // If a lock was already active when the service connected, ensure overlay is up
        if (prefs.isCurrentlyLocked(now)) {
            val remaining = prefs.lockUntilEpochMs - now
            LockGuardService.startLock(this, prefs.lockUntilEpochMs, remaining)
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        registerReceiver(screenReceiver, filter)

        handler.removeCallbacks(tickRunnable)
        handler.post(tickRunnable)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        val now = System.currentTimeMillis()

        syncConfigFromPrefs(now)

        // Enforce active cooldown lock and prevent Settings bypass (while allowing Phone/Dialer)
        if (prefs.isCurrentlyLocked(now)) {
            if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
                if (pkg == SYSTEM_UI_PACKAGE || pkg == packageName) return
                if (!isEmergencyAllowedPackage(pkg)) {
                    if (pkg == SETTINGS_PACKAGE) {
                        performGlobalAction(GLOBAL_ACTION_HOME)
                    }
                    LockGuardService.resumeOverlayAfterEmergency(this)
                }
            }
            return
        }

        if (!prefs.isProtectionEnabled) {
            return
        }

        val isTargetApp = prefs.targetPackages.contains(pkg)

        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                // Ignore transient system UI popups (like volume bar / notification shade)
                if (pkg == SYSTEM_UI_PACKAGE) return
                val action = tracker.onForegroundAppChanged(pkg, isTargetApp, now)
                handleTrackerAction(action, now)
                publishSnapshot(now)
            }

            AccessibilityEvent.TYPE_VIEW_SCROLLED -> {
                if (!isTargetApp) return
                // Debounce rapid scroll events (count at most once per 400ms)
                if (now - lastScrollEventTimeMs < SCROLL_DEBOUNCE_MS) return
                lastScrollEventTimeMs = now

                val action = tracker.onScrollEvent(pkg, isTargetApp = true, nowMs = now)
                handleTrackerAction(action, now)
                publishSnapshot(now)
            }

            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                // Some video feeds (e.g. TikTok/Reels custom ViewPagers) emit content-changed
                // with scroll deltas rather than standard TYPE_VIEW_SCROLLED.
                if (!isTargetApp) return
                if ((event.contentChangeTypes and AccessibilityEvent.CONTENT_CHANGE_TYPE_SUBTREE) != 0) {
                    // Do not over-count passive UI updates; only keep foreground package synced
                    val snap = tracker.snapshot(now)
                    if (!snap.isTracking) {
                        tracker.onForegroundAppChanged(pkg, isTargetApp = true, nowMs = now)
                    }
                }
            }
        }
    }

    override fun onInterrupt() {
        // Required override
    }

    override fun onDestroy() {
        handler.removeCallbacks(tickRunnable)
        try {
            unregisterReceiver(screenReceiver)
        } catch (_: IllegalArgumentException) {
            // Receiver was not registered
        }
        LockemupStateHolder.setAccessibilityRunning(false)
        super.onDestroy()
    }

    private fun syncConfigFromPrefs(nowMs: Long) {
        tracker.updateConfig(
            DoomScrollConfig(
                doomScrollLimitMs = prefs.doomScrollLimitMinutes * 60 * 1000L,
                lockDurationMs = prefs.lockDurationMinutes * 60 * 1000L
            )
        )
        tracker.restoreLock(prefs.lockUntilEpochMs, nowMs)
    }

    private fun handleTrackerAction(action: TrackerAction, nowMs: Long) {
        when (action) {
            is TrackerAction.None -> Unit
            is TrackerAction.WarnUser -> {
                val mins = ceil(action.remainingMs / 60_000.0).toInt().coerceAtLeast(1)
                NotificationHelper.showWarningNotification(this, mins)
            }

            is TrackerAction.TriggerLock -> {
                val durationMs = (action.lockUntilEpochMs - nowMs).coerceAtLeast(1000L)
                prefs.lockUntilEpochMs = action.lockUntilEpochMs
                prefs.incrementLockCount()
                performGlobalAction(GLOBAL_ACTION_HOME)
                LockGuardService.startLock(this, action.lockUntilEpochMs, durationMs)
            }
        }
    }

    private fun publishSnapshot(nowMs: Long) {
        LockemupStateHolder.updateSnapshot(tracker.snapshot(nowMs))
    }

    private fun isEmergencyAllowedPackage(packageName: String): Boolean {
        return packageName == defaultDialerPackage ||
            packageName in EMERGENCY_PACKAGES ||
            packageName.contains("dialer", ignoreCase = true) ||
            packageName.contains("incallui", ignoreCase = true) ||
            packageName.contains("telecom", ignoreCase = true) ||
            packageName.contains("telephony", ignoreCase = true)
    }

    companion object {
        private const val SCROLL_DEBOUNCE_MS = 400L
        private const val SYSTEM_UI_PACKAGE = "com.android.systemui"
        private const val SETTINGS_PACKAGE = "com.android.settings"

        private val EMERGENCY_PACKAGES = setOf(
            "com.android.dialer",
            "com.google.android.dialer",
            "com.samsung.android.dialer",
            "com.samsung.android.app.contacts",
            "com.samsung.android.incallui",
            "com.samsung.android.app.telephonyui",
            "com.android.contacts",
            "com.android.phone",
            "com.android.emergency",
            "com.android.server.telecom",
            "com.android.incallui"
        )
    }
}
